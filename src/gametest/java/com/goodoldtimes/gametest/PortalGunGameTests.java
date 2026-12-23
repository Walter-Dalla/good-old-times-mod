package com.goodoldtimes.gametest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.portalgun.PortalBlock;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalGunActions;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.PortalGunSounds;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.PortalProjectileEntity;
import com.goodoldtimes.portalgun.PortalSpawnerPayloads;
import com.goodoldtimes.portalgun.PortalTravel;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.SpawnerRule;
import com.goodoldtimes.portalgun.rule.TravelRule;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun. */
public class PortalGunGameTests {
	/** Portals open below height 0, down to the world's bottom: a flat world's ground is down there. */
	@GameTest
	public void portalOpensBelowHeightZero(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "portalOpensBelowHeightZero");
		BlockPos hit = helper.absolutePos(new BlockPos(1, 1, 1)).atY(-30);
		BlockPos ahead = hit.south();
		// The test world is solid down there: the portal's two cells are dug out.
		List<BlockPos> dug = List.of(hit.above(), ahead.above());
		List<BlockState> before = dug.stream().map(level::getBlockState).toList();
		dug.forEach(cell -> level.removeBlock(cell, false));
		BlockState hitBefore = level.getBlockState(hit);
		BlockState aheadBefore = level.getBlockState(ahead);
		level.setBlockAndUpdate(hit, Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(ahead, Blocks.STONE.defaultBlockState());
		Optional<PortalNetwork.Opened> opened = PortalNetwork.of(level).open(level, key, PortalColour.BLUE, hit, Direction.UP, 0.0F);
		PortalNetwork.of(level).closeKey(level, key);
		level.setBlockAndUpdate(hit, hitBefore);
		level.setBlockAndUpdate(ahead, aheadBefore);
		for (int i = 0; i < dug.size(); i++) {
			level.setBlockAndUpdate(dug.get(i), before.get(i));
		}
		check(helper, opened.isPresent(), "no portal on a floor at height " + hit.getY() + ", world bottom " + level.getMinY());
		helper.succeed();
	}

	/**
	 * A single blue gun in slot 5 and a single orange gun in slot 2: one inventory tick leaves a
	 * plain gun of the default channel that last fired blue in slot 2, and slot 5 empty.
	 */
	@GameTest
	public void singleGunsMergeInTheInventory(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(5, single(PortalColour.BLUE));
		player.getInventory().setItem(2, single(PortalColour.ORANGE));
		player.getInventory().tick();
		ItemStack merged = player.getInventory().getItem(2);
		check(helper, merged.is(PortalGun.PORTAL_GUN), "slot 2 holds " + merged);
		check(helper, PortalGunItem.channel(merged) == PortalChannel.DEF, "merged channel " + PortalGunItem.channel(merged));
		check(helper, PortalGunItem.single(merged) == GunRule.Single.NONE, "merged gun is single " + PortalGunItem.single(merged));
		check(helper, PortalGunItem.last(merged) == PortalColour.BLUE, "merged last colour " + PortalGunItem.last(merged));
		check(helper, player.getInventory().getItem(5).isEmpty(), "slot 5 holds " + player.getInventory().getItem(5));
		helper.succeed();
	}

	/** A single blue gun with no orange one beside it stays as it is. */
	@GameTest
	public void oneSingleGunStaysAsItIs(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(3, single(PortalColour.BLUE));
		player.getInventory().tick();
		ItemStack gun = player.getInventory().getItem(3);
		check(helper, gun.is(PortalGun.PORTAL_GUN), "slot 3 holds " + gun);
		check(helper, PortalGunItem.single(gun) == GunRule.Single.BLUE, "the gun became single " + PortalGunItem.single(gun));
		check(helper, PortalGunItem.last(gun) == PortalColour.BLUE, "last colour " + PortalGunItem.last(gun));
		helper.succeed();
	}

	/**
	 * The recipes match a gun that only has its item defaults (no component patch): a fresh gun and
	 * light blue dye give the {@code coop_a} gun that last fired blue; a fresh gun with orange as its
	 * last colour and a porkchop give the orange {@code self} gun; the furnace turns a fresh gun into
	 * the single blue gun. A dyed gun is no input of a second dye.
	 */
	@GameTest
	public void recipesMatchAGunWithItsDefaults(GameTestHelper helper) {
		ItemStack fresh = new ItemStack(PortalGun.PORTAL_GUN);
		check(helper, fresh.getComponentsPatch().isEmpty(), "a fresh gun has a patch " + fresh.getComponentsPatch());
		ItemStack coopA = craft(helper, fresh, new ItemStack(Items.DYE.pick(DyeColor.LIGHT_BLUE)));
		checkGun(helper, coopA, PortalChannel.COOP_A, GunRule.Single.NONE, PortalColour.BLUE, "fresh gun + light blue dye");
		ItemStack orange = new ItemStack(PortalGun.PORTAL_GUN);
		orange.set(PortalGun.LAST, PortalColour.ORANGE);
		checkGun(helper, craft(helper, orange, new ItemStack(Items.PORKCHOP)), PortalChannel.SELF, GunRule.Single.NONE, PortalColour.ORANGE,
				"orange gun + porkchop");
		check(helper, craft(helper, coopA, new ItemStack(Items.DYE.pick(DyeColor.YELLOW))).isEmpty(), "a dyed gun took a second dye");
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(PortalGun.PORTAL_GUN));
		ItemStack smelted = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		checkGun(helper, smelted, PortalChannel.DEF, GunRule.Single.BLUE, PortalColour.BLUE, "fresh gun in the furnace");
		helper.succeed();
	}

	/** The merge runs while the player holds something that is not a gun. */
	@GameTest
	public void singleGunsMergeWhileAnotherItemIsHeld(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setSelectedSlot(0);
		player.getInventory().setItem(0, new ItemStack(Items.STICK));
		player.getInventory().setItem(20, single(PortalColour.ORANGE));
		player.getInventory().setItem(12, single(PortalColour.BLUE));
		player.getInventory().tick();
		check(helper, player.getMainHandItem().is(Items.STICK), "held item " + player.getMainHandItem());
		checkGun(helper, player.getInventory().getItem(12), PortalChannel.DEF, GunRule.Single.NONE, PortalColour.BLUE, "slot 12");
		check(helper, player.getInventory().getItem(20).isEmpty(), "slot 20 holds " + player.getInventory().getItem(20));
		helper.succeed();
	}

	/** A change of the held gun's components never asks for the equip animation again. */
	@GameTest
	public void aComponentChangeDoesNotReplayTheEquipAnimation(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack before = new ItemStack(PortalGun.PORTAL_GUN);
		ItemStack after = before.copy();
		after.set(PortalGun.LAST, PortalColour.ORANGE);
		check(helper, !PortalGun.PORTAL_GUN.allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, before, after),
				"the gun asked for the equip animation");
		helper.succeed();
	}

	/**
	 * A portal cell keeps every field the renderer needs: written on the server, the update tag
	 * loaded into a fresh entity gives them back. A portal block with no data goes away on its
	 * first server tick.
	 */
	@GameTest
	public void portalBlockKeepsItsData(GameTestHelper helper) {
		BlockPos cell = new BlockPos(1, 2, 1);
		BlockPos bare = new BlockPos(4, 2, 4);
		helper.setBlock(cell, PortalGun.PORTAL);
		helper.setBlock(bare, PortalGun.PORTAL);
		PortalBlockEntity server = helper.getBlockEntity(cell, PortalBlockEntity.class);
		BlockPos pair = helper.absolutePos(cell.above());
		server.setup(new ChannelKey(PortalChannel.SELF, "Steve"), PortalColour.ORANGE, new PortalPlane(PortalPlane.WALL, 3, false), pair, true);
		CompoundTag tag = server.getUpdateTag(helper.getLevel().registryAccess());
		PortalBlockEntity client = new PortalBlockEntity(server.getBlockPos(), server.getBlockState());
		client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, client.hasData(), "no data from " + tag);
		check(helper, client.key().equals(new ChannelKey(PortalChannel.SELF, "Steve")), "key " + client.key());
		check(helper, client.colour() == PortalColour.ORANGE, "colour " + client.colour());
		check(helper, client.plane().equals(new PortalPlane(PortalPlane.WALL, 3, false)), "plane " + client.plane());
		check(helper, pair.equals(client.pair()), "pair " + client.pair());
		check(helper, client.linked(), "not linked");
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Blocks.AIR, bare);
			helper.assertBlockPresent(PortalGun.PORTAL, cell);
			helper.succeed();
		});
	}

	/**
	 * A blue and an orange portal of one key link to each other: each cell answers the other
	 * portal's cells and plane, the mask has both bits and every cell is marked linked.
	 */
	@GameTest
	public void twoColoursLink(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "twoColoursLink");
		wall(helper, 1, 3, Blocks.STONE);
		wall(helper, 5, 3, Blocks.STONE);
		PortalNetwork.Opened blue = open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).orElseThrow();
		PortalNetwork.Opened orange = open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
		check(helper, blue.first().equals(helper.absolutePos(new BlockPos(1, 2, 2))) && blue.firstPlane().top(), "blue opened at " + blue);
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		PortalNetwork.Target fromBlue = network.linkOf(blue.first()).orElseThrow(() -> helper.assertionException(Component.literal("blue unlinked")));
		check(helper, fromBlue.cell().equals(helper.absolutePos(new BlockPos(5, 1, 2))) && fromBlue.topCell().equals(orange.first()),
				"blue links to " + fromBlue);
		check(helper, fromBlue.set() == PortalPlane.WALL && fromBlue.type() == 3, "orange plane " + fromBlue);
		PortalNetwork.Target fromOrange = network.linkOf(orange.second()).orElseThrow(() -> helper.assertionException(Component.literal("orange unlinked")));
		check(helper, fromOrange.cell().equals(blue.second()) && fromOrange.topCell().equals(blue.first()), "orange links to " + fromOrange);
		check(helper, network.mask(key) == 3, "mask " + network.mask(key));
		for (BlockPos cell : List.of(blue.first(), blue.second(), orange.first(), orange.second())) {
			PortalBlockEntity entity = (PortalBlockEntity) helper.getLevel().getBlockEntity(cell);
			check(helper, entity != null && entity.linked(), "cell " + cell + " not linked");
		}
		network.closeKey(helper.getLevel(), key);
		helper.succeed();
	}

	/** A second blue portal of the same key closes the first one: its two cells become air. */
	@GameTest
	public void sameColourMovesThePortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "sameColourMovesThePortal");
		wall(helper, 1, 3, Blocks.STONE);
		wall(helper, 5, 3, Blocks.STONE);
		PortalNetwork.Opened first = open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).orElseThrow();
		PortalNetwork.Opened second = open(helper, key, PortalColour.BLUE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
		ServerLevel level = helper.getLevel();
		check(helper, level.getBlockState(first.first()).isAir() && level.getBlockState(first.second()).isAir(), "the first portal stayed");
		check(helper, level.getBlockState(second.first()).is(PortalGun.PORTAL) && level.getBlockState(second.second()).is(PortalGun.PORTAL),
				"the second portal is missing");
		check(helper, PortalNetwork.of(level).mask(key) == 1, "mask " + PortalNetwork.of(level).mask(key));
		PortalNetwork.of(level).closeKey(level, key);
		helper.succeed();
	}

	/** A shot of another key on an open portal closes it and opens its own portal there. */
	@GameTest
	public void otherChannelShotClosesThePortal(GameTestHelper helper) {
		ChannelKey mine = new ChannelKey(PortalChannel.SELF, "otherChannelShotClosesThePortal");
		ChannelKey other = new ChannelKey(PortalChannel.COOP_B, "");
		wall(helper, 2, 3, Blocks.STONE);
		PortalNetwork.Opened blue = open(helper, mine, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
		PortalNetwork.Opened orange = open(helper, other, PortalColour.ORANGE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		check(helper, network.mask(mine) == 0, "the first portal is still open: mask " + network.mask(mine));
		check(helper, network.mask(other) == 2, "the new portal: mask " + network.mask(other));
		check(helper, orange.first().equals(blue.first()), "the new portal opened at " + orange.first() + ", not " + blue.first());
		PortalBlockEntity entity = (PortalBlockEntity) helper.getLevel().getBlockEntity(orange.first());
		check(helper, entity != null && entity.key().equals(other) && entity.colour() == PortalColour.ORANGE, "the cell holds " + entity);
		network.closeKey(helper.getLevel(), other);
		helper.succeed();
	}

	/**
	 * Stone and glowstone take a portal; glass and leaves do not, nor a cell holding water; the top
	 * of an upper slab takes a floor portal.
	 */
	@GameTest
	public void portalNeedsASolidSupport(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "portalNeedsASolidSupport");
		wall(helper, 0, 3, Blocks.STONE);
		wall(helper, 1, 3, Blocks.GLASS);
		helper.setBlock(new BlockPos(2, 1, 3), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		helper.setBlock(new BlockPos(2, 2, 3), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		wall(helper, 3, 3, Blocks.GLOWSTONE);
		wall(helper, 4, 3, Blocks.STONE);
		helper.setBlock(new BlockPos(4, 2, 2), Blocks.WATER);
		helper.setBlock(new BlockPos(6, 1, 1), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		helper.setBlock(new BlockPos(6, 1, 2), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		check(helper, open(helper, key, PortalColour.BLUE, new BlockPos(0, 2, 3), Direction.NORTH).isPresent(), "stone took no portal");
		check(helper, open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).isEmpty(), "glass took a portal");
		check(helper, open(helper, key, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).isEmpty(), "leaves took a portal");
		check(helper, open(helper, key, PortalColour.BLUE, new BlockPos(3, 2, 3), Direction.NORTH).isPresent(), "glowstone took no portal");
		check(helper, open(helper, key, PortalColour.BLUE, new BlockPos(4, 2, 3), Direction.NORTH).isEmpty(), "a cell of water took a portal");
		// A flight toward +z: the floor portal takes the cell above the slab and the one ahead of it.
		Optional<PortalNetwork.Opened> slab = open(helper, key, PortalColour.ORANGE, new BlockPos(6, 1, 1), Direction.UP, 0.0F);
		check(helper, slab.isPresent() && slab.get().second().equals(helper.absolutePos(new BlockPos(6, 2, 2))), "upper slab gave " + slab);
		PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
		helper.setBlock(new BlockPos(4, 2, 2), Blocks.AIR);
		helper.succeed();
	}

	/**
	 * The network goes through its codec unchanged, also when read back from a file with the saved
	 * type's data fixer (none); each dimension has its own network.
	 */
	@GameTest
	public void networkSurvivesItsCodec(GameTestHelper helper) throws Exception {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "networkSurvivesItsCodec");
		wall(helper, 1, 3, Blocks.STONE);
		wall(helper, 5, 3, Blocks.STONE);
		open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).orElseThrow();
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		check(helper, PortalNetwork.of(level) == network, "a second network in one dimension");
		ServerLevel nether = level.getServer().getLevel(Level.NETHER);
		check(helper, nether == null || PortalNetwork.of(nether) != network, "the nether shares the overworld's network");
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());
		Tag saved = PortalNetwork.TYPE.codec().encodeStart(ops, network).getOrThrow();
		check(helper, saved.toString().contains("networkSurvivesItsCodec"), "the key is not saved: " + saved);
		PortalNetwork back = PortalNetwork.TYPE.codec().parse(ops, saved).getOrThrow();
		check(helper, PortalNetwork.TYPE.codec().encodeStart(ops, back).getOrThrow().equals(saved), "the codec changed the network");
		Path file = Files.createTempFile("portals", ".dat");
		try {
			CompoundTag root = new CompoundTag();
			root.put("data", saved);
			NbtIo.write(NbtUtils.addCurrentDataVersion(root), file);
			CompoundTag read = level.getDataStorage().readTagFromDisk(file, PortalNetwork.TYPE.dataFixType(),
					SharedConstants.getCurrentVersion().dataVersion().version());
			PortalNetwork fromDisk = PortalNetwork.TYPE.codec().parse(ops, read.get("data")).getOrThrow();
			check(helper, PortalNetwork.TYPE.codec().encodeStart(ops, fromDisk).getOrThrow().equals(saved), "the file changed the network");
		} finally {
			Files.deleteIfExists(file);
		}
		network.closeKey(level, key);
		helper.succeed();
	}

	/** The stone behind the top cell of a wall portal goes away: both cells close. */
	@GameTest
	public void breakingTheSupportClosesBothCells(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "breakingTheSupportClosesBothCells");
		wall(helper, 2, 3, Blocks.STONE);
		PortalNetwork.Opened portal = open(helper, key, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
		helper.setBlock(new BlockPos(2, 2, 3), Blocks.AIR);
		ServerLevel level = helper.getLevel();
		check(helper, level.getBlockState(portal.first()).isAir() && level.getBlockState(portal.second()).isAir(), "a cell stayed");
		check(helper, PortalNetwork.of(level).mask(key) == 0, "mask " + PortalNetwork.of(level).mask(key));
		helper.succeed();
	}

	/** One cell of a portal removed by a command: the other one closes too. */
	@GameTest
	public void removingOneCellClosesTheOther(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "removingOneCellClosesTheOther");
		wall(helper, 2, 3, Blocks.STONE);
		PortalNetwork.Opened portal = open(helper, key, PortalColour.ORANGE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
		ServerLevel level = helper.getLevel();
		level.setBlock(portal.second(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		check(helper, level.getBlockState(portal.first()).isAir(), "the other cell stayed");
		check(helper, PortalNetwork.of(level).mask(key) == 0, "mask " + PortalNetwork.of(level).mask(key));
		helper.succeed();
	}

	/**
	 * Sand above the place a portal opens falls when it opens; gravel set above an open portal
	 * falls at once, although the portal would hold up a block that only checks the cell below.
	 */
	@GameTest
	public void sandAboveAPortalFalls(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "sandAboveAPortalFalls");
		ServerLevel level = helper.getLevel();
		wall(helper, 1, 3, Blocks.STONE);
		wall(helper, 5, 3, Blocks.STONE);
		helper.setBlock(new BlockPos(1, 3, 2), Blocks.SAND);
		PortalNetwork.Opened first = open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).orElseThrow();
		check(helper, first.first().equals(helper.absolutePos(new BlockPos(1, 2, 2))), "the portal opened at " + first);
		check(helper, level.getBlockState(helper.absolutePos(new BlockPos(1, 3, 2))).isAir(), "the sand did not fall when the portal opened");
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
		helper.setBlock(new BlockPos(5, 3, 2), Blocks.GRAVEL);
		check(helper, level.getBlockState(helper.absolutePos(new BlockPos(5, 3, 2))).isAir(), "the gravel did not fall");
		check(helper, helper.getEntities(EntityTypes.FALLING_BLOCK).size() >= 2, "falling blocks " + helper.getEntities(EntityTypes.FALLING_BLOCK));
		helper.killAllEntitiesOfClass(FallingBlockEntity.class);
		PortalNetwork.of(level).closeKey(level, key);
		helper.succeed();
	}

	/** A shot at a stone wall opens a wall portal of two cells in front of the face it hits, and ends. */
	@GameTest
	public void projectileOpensTwoCells(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "projectileOpensTwoCells");
		wall(helper, 3, 5, Blocks.STONE);
		shoot(helper, key, PortalColour.BLUE);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 2, 4));
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 1, 4));
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 1, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			check(helper, helper.getEntities(PortalGun.PORTAL_PROJECTILE).isEmpty(), "the shot did not end");
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/** Iron bars on the way do not stop the shot: the portal opens on the wall behind them. */
	@GameTest
	public void ironBarsLetTheProjectilePass(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "ironBarsLetTheProjectilePass");
		wall(helper, 3, 5, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 2, 2), Blocks.IRON_BARS);
		shoot(helper, key, PortalColour.ORANGE);
		helper.runAfterDelay(4, () -> {
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 2, 4));
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 1, 4));
			helper.assertBlockPresent(Blocks.IRON_BARS, new BlockPos(3, 2, 2));
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 2, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/** A shot at glass opens nothing and ends there. */
	@GameTest
	public void glassGetsNoPortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "glassGetsNoPortal");
		wall(helper, 3, 5, Blocks.GLASS);
		shoot(helper, key, PortalColour.BLUE);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 4));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 4));
			helper.assertBlockPresent(Blocks.GLASS, new BlockPos(3, 2, 5));
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 0, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			check(helper, helper.getEntities(PortalGun.PORTAL_PROJECTILE).isEmpty(), "the shot did not end");
			helper.succeed();
		});
	}

	/** A shot from {@code (3.5, 2.5, 0.5)} toward +z at the gun's speed. */
	private static void shoot(GameTestHelper helper, ChannelKey key, PortalColour colour) {
		PortalProjectileEntity.launch(helper.getLevel(), helper.absoluteVec(new Vec3(3.5, 2.5, 0.5)), new Vec3(0.0, 0.0, 5.0), key, colour);
	}

	/** The fire payload with a gun in the main hand shoots a shot of that colour, and the gun remembers the colour. */
	@GameTest
	public void firePayloadShootsTheColour(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		standInside(helper, player);
		try {
			ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
			gun.set(PortalGun.CHANNEL, PortalChannel.SELF);
			player.setItemInHand(InteractionHand.MAIN_HAND, gun);
			PortalGunActions.fire(new PortalGunActions.FirePayload(PortalColour.ORANGE), context(helper, player));
			List<PortalProjectileEntity> shots = shotsNear(helper, player);
			check(helper, shots.size() == 1 && shots.get(0).colour() == PortalColour.ORANGE, "shots " + shots);
			check(helper, PortalGunItem.last(player.getMainHandItem()) == PortalColour.ORANGE, "last colour " + PortalGunItem.last(player.getMainHandItem()));
		} finally {
			shotsNear(helper, player).forEach(PortalProjectileEntity::discard);
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** A single blue gun does not fire orange: no shot, and its last colour stays blue; it fires blue. */
	@GameTest
	public void singleGunRefusesTheOtherColour(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		standInside(helper, player);
		try {
			player.setItemInHand(InteractionHand.MAIN_HAND, single(PortalColour.BLUE));
			PortalGunActions.fire(new PortalGunActions.FirePayload(PortalColour.ORANGE), context(helper, player));
			check(helper, shotsNear(helper, player).isEmpty(), "the single blue gun fired orange");
			check(helper, PortalGunItem.last(player.getMainHandItem()) == PortalColour.BLUE, "last colour " + PortalGunItem.last(player.getMainHandItem()));
			PortalGunActions.fire(new PortalGunActions.FirePayload(PortalColour.BLUE), context(helper, player));
			check(helper, shotsNear(helper, player).size() == 1, "the single blue gun did not fire blue");
		} finally {
			shotsNear(helper, player).forEach(PortalProjectileEntity::discard);
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** The reset payload closes both portals of the pair of the gun in the main hand. */
	@GameTest
	public void resetPayloadClosesTheChannel(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
			gun.set(PortalGun.CHANNEL, PortalChannel.SELF);
			player.setItemInHand(InteractionHand.MAIN_HAND, gun);
			ChannelKey key = PortalGunItem.key(gun, player);
			check(helper, key.equals(new ChannelKey(PortalChannel.SELF, player.getName().getString())), "key " + key);
			wall(helper, 1, 3, Blocks.STONE);
			wall(helper, 5, 3, Blocks.STONE);
			PortalNetwork.Opened blue = open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).orElseThrow();
			PortalNetwork.Opened orange = open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
			PortalGunActions.reset(new PortalGunActions.ResetPayload(), context(helper, player));
			ServerLevel level = helper.getLevel();
			check(helper, PortalNetwork.of(level).mask(key) == 0, "mask " + PortalNetwork.of(level).mask(key));
			for (BlockPos cell : List.of(blue.first(), blue.second(), orange.first(), orange.second())) {
				check(helper, level.getBlockState(cell).isAir(), "cell " + cell + " stayed");
			}
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A dead player neither fires nor resets and a spectator may not use the gun; a living player
	 * fires once per server tick, however many payloads come.
	 */
	@GameTest
	public void deadOrSpectatingPlayerCannotFire(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		standInside(helper, player);
		try {
			ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
			gun.set(PortalGun.CHANNEL, PortalChannel.SELF);
			player.setItemInHand(InteractionHand.MAIN_HAND, gun);
			ChannelKey key = PortalGunItem.key(gun, player);
			wall(helper, 2, 3, Blocks.STONE);
			open(helper, key, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
			ServerLevel level = helper.getLevel();

			// The mock server player is pinned to creative: the spectator test goes through the guard itself.
			check(helper, !PortalGunActions.canAct(helper.makeMockPlayer(GameType.SPECTATOR)), "a spectator may use the gun");
			check(helper, PortalGunActions.canAct(helper.makeMockPlayer(GameType.SURVIVAL)), "a survival player may not use the gun");

			player.setHealth(0.0F);
			PortalGunActions.fire(new PortalGunActions.FirePayload(PortalColour.ORANGE), context(helper, player));
			PortalGunActions.reset(new PortalGunActions.ResetPayload(), context(helper, player));
			check(helper, shotsNear(helper, player).isEmpty(), "a dead player fired");
			check(helper, PortalNetwork.of(level).mask(key) == 1, "a dead player reset: mask " + PortalNetwork.of(level).mask(key));

			player.setHealth(20.0F);
			PortalGunActions.fire(new PortalGunActions.FirePayload(PortalColour.ORANGE), context(helper, player));
			PortalGunActions.fire(new PortalGunActions.FirePayload(PortalColour.BLUE), context(helper, player));
			check(helper, shotsNear(helper, player).size() == 1, "shots in one tick " + shotsNear(helper, player).size());
			check(helper, PortalGunItem.last(player.getMainHandItem()) == PortalColour.ORANGE, "the second shot of the tick changed the gun");
			PortalNetwork.of(level).closeKey(level, key);
		} finally {
			shotsNear(helper, player).forEach(PortalProjectileEntity::discard);
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * The open-portals mask goes to a player the first time, not again while nothing changes, again
	 * when the mask, the pair or the dimension changes, and again after the player leaves.
	 */
	@GameTest
	public void openPortalsMaskIsSentOnChange(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			ChannelKey key = new ChannelKey(PortalChannel.SELF, "openPortalsMaskIsSentOnChange");
			ChannelKey other = new ChannelKey(PortalChannel.COOP_A, "");
			check(helper, PortalGunActions.markSent(player.getUUID(), Level.OVERWORLD, key, 0), "nothing sent the first time");
			check(helper, !PortalGunActions.markSent(player.getUUID(), Level.OVERWORLD, key, 0), "sent again with nothing changed");
			check(helper, PortalGunActions.markSent(player.getUUID(), Level.OVERWORLD, key, 1), "not sent when the mask changed");
			check(helper, PortalGunActions.markSent(player.getUUID(), Level.OVERWORLD, other, 1), "not sent when the pair changed");
			check(helper, PortalGunActions.markSent(player.getUUID(), Level.NETHER, other, 1), "not sent when the dimension changed");
			check(helper, !PortalGunActions.markSent(player.getUUID(), Level.NETHER, other, 1), "sent again in the nether");
			PortalGunActions.onDisconnect(player.connection, helper.getLevel().getServer());
			check(helper, PortalGunActions.markSent(player.getUUID(), Level.NETHER, other, 1), "not sent again after leaving");
		} finally {
			PortalGunActions.onDisconnect(player.connection, helper.getLevel().getServer());
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** A fire payload whose colour index names no colour decodes without error and fires nothing. */
	@GameTest
	public void fireWithAnUnknownColourIsIgnored(GameTestHelper helper) {
		ByteBuf buffer = Unpooled.buffer();
		ByteBufCodecs.VAR_INT.encode(buffer, 7);
		PortalGunActions.FirePayload payload = PortalGunActions.FirePayload.CODEC.decode(buffer);
		check(helper, payload.colour() == null, "index 7 decoded to " + payload.colour());
		ByteBuf orange = Unpooled.buffer();
		PortalGunActions.FirePayload.CODEC.encode(orange, new PortalGunActions.FirePayload(PortalColour.ORANGE));
		check(helper, PortalGunActions.FirePayload.CODEC.decode(orange).colour() == PortalColour.ORANGE, "orange does not go through the codec");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalGun.PORTAL_GUN));
			PortalGunActions.fire(payload, context(helper, player));
			check(helper, shotsNear(helper, player).isEmpty(), "a payload with no colour fired");
		} finally {
			shotsNear(helper, player).forEach(PortalProjectileEntity::discard);
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * Two floor portals: an item falling half a block a tick just above the blue one leaves the
	 * orange one going up, at the height and the speed the travel rule gives; an item dropped from
	 * higher up comes out of the orange one moving up on its own ticks.
	 */
	@GameTest
	public void itemFallsThroughFloorPortals(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "itemFallsThroughFloorPortals");
		ServerLevel level = helper.getLevel();
		floorPad(helper, 2, 2);
		floorPad(helper, 5, 5);
		PortalNetwork.Opened blue = open(helper, key, PortalColour.BLUE, new BlockPos(2, 1, 2), Direction.UP).orElseThrow();
		PortalNetwork.Opened orange = open(helper, key, PortalColour.ORANGE, new BlockPos(5, 1, 5), Direction.UP).orElseThrow();
		BlockPos cell = linkCell(blue);
		BlockPos exitCell = linkCell(orange);

		ItemEntity item = new ItemEntity(level, cell.getX() + 0.5, cell.getY() + 0.3, cell.getZ() + 0.5, new ItemStack(Items.STONE));
		item.setDeltaMovement(0.0, -0.5, 0.0);
		level.addFreshEntity(item);
		TravelRule.Exit expected = expectedExit(helper, cell, item, item.getDeltaMovement(), 0.125F);
		PortalBlockEntity portal = (PortalBlockEntity) level.getBlockEntity(cell);
		PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), portal);
		check(helper, item.position().distanceTo(new Vec3(expected.x(), expected.feetY(), expected.z())) < 1.0E-9,
				"the item is at " + item.position() + ", not at " + expected);
		check(helper, item.getDeltaMovement().equals(new Vec3(expected.vx(), expected.vy(), expected.vz())),
				"the item moves " + item.getDeltaMovement() + ", not as " + expected);
		check(helper, expected.vy() > 0.0 && Math.floor(expected.x()) == exitCell.getX() && Math.floor(expected.z()) == exitCell.getZ(),
				"the rule sends the item to " + expected + ", not up out of " + exitCell);
		item.discard();

		ItemEntity dropped = new ItemEntity(level, cell.getX() + 0.5, cell.getY() + 2.0, cell.getZ() + 0.5, new ItemStack(Items.DIRT), 0.0, 0.0,
				0.0);
		level.addFreshEntity(dropped);
		helper.succeedWhen(() -> {
			check(helper, Math.floor(dropped.getX()) == exitCell.getX() && Math.floor(dropped.getZ()) == exitCell.getZ()
					&& dropped.getDeltaMovement().y > 0.0, "the dropped item is at " + dropped.position() + " moving " + dropped.getDeltaMovement());
			dropped.discard();
			PortalNetwork.of(level).closeKey(level, key);
		});
	}

	/** Two wall portals facing the same way: a pig pushed into the blue one stands in front of the orange one. */
	@GameTest
	public void mobCrossesWallPortals(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "mobCrossesWallPortals");
		ServerLevel level = helper.getLevel();
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 4; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		wall(helper, 1, 4, Blocks.STONE);
		wall(helper, 5, 4, Blocks.STONE);
		open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 4), Direction.NORTH).orElseThrow();
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 4), Direction.NORTH).orElseThrow();
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 2.5));
		pig.setDeltaMovement(0.0, 0.0, 1.0);
		Vec3 front = helper.absoluteVec(new Vec3(5.5, 1.0, 3.0));
		helper.succeedWhen(() -> {
			check(helper, Math.abs(pig.getX() - front.x) < 0.1 && pig.getZ() < front.z + 1.0 && pig.getZ() > front.z - 2.0
					&& Math.abs(pig.getY() - front.y) < 0.1, "the pig is at " + pig.position());
			pig.discard();
			PortalNetwork.of(level).closeKey(level, key);
		});
	}

	/**
	 * A player whose client reports a fall of half a block a tick just above a floor portal stands at
	 * the linked floor portal after the portal's tick, and both its speed on the server and the
	 * movement the server reads for it are the travel rule's exit.
	 */
	@GameTest
	public void mockPlayerKeepsItsSpeed(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "mockPlayerKeepsItsSpeed");
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		TravelRule.Exit expected;
		try {
			floorPad(helper, 2, 2);
			floorPad(helper, 5, 5);
			BlockPos cell = linkCell(open(helper, key, PortalColour.BLUE, new BlockPos(2, 1, 2), Direction.UP).orElseThrow());
			open(helper, key, PortalColour.ORANGE, new BlockPos(5, 1, 5), Direction.UP).orElseThrow();
			player.setPos(cell.getX() + 0.5, cell.getY() + 0.3, cell.getZ() + 0.5);
			player.setOnGround(false);
			player.setKnownMovement(new Vec3(0.0, -0.5, 0.0));
			expected = expectedExit(helper, cell, player, player.getKnownMovement(), 1.62F);
			check(helper, !expected.jump(), "the rule makes the player jump: " + expected);
		} catch (RuntimeException e) {
			level.getServer().getPlayerList().remove(player);
			throw e;
		}
		Vec3 speed = new Vec3(expected.vx(), expected.vy(), expected.vz());
		helper.runAfterDelay(2, () -> {
			try {
				check(helper, player.position().distanceTo(new Vec3(expected.x(), expected.feetY(), expected.z())) < 1.0E-9,
						"the player is at " + player.position() + ", not at " + expected);
				check(helper, player.getDeltaMovement().equals(speed), "the player moves " + player.getDeltaMovement() + ", not " + speed);
				check(helper, player.getKnownMovement().equals(speed), "the server reads " + player.getKnownMovement() + ", not " + speed);
			} finally {
				PortalNetwork.of(level).closeKey(level, key);
				level.getServer().getPlayerList().remove(player);
			}
			helper.succeed();
		});
	}

	/**
	 * A painting hung in a linked wall portal's lower cell and a resting portal gun shot in its
	 * upper cell both touch the portal and would pass by the rule, and both stay where they are.
	 */
	@GameTest
	public void paintingAndProjectileStay(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "paintingAndProjectileStay");
		ServerLevel level = helper.getLevel();
		wall(helper, 1, 4, Blocks.STONE);
		wall(helper, 5, 4, Blocks.STONE);
		PortalNetwork.Opened blue = open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 4), Direction.NORTH).orElseThrow();
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 4), Direction.NORTH).orElseThrow();
		BlockPos lower = linkCell(blue);
		BlockPos upper = lower.above();
		Painting painting = new Painting(level, lower, Direction.NORTH,
				level.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).getOrThrow(PaintingVariants.KEBAB));
		level.addFreshEntity(painting);
		PortalProjectileEntity shot = PortalProjectileEntity.launch(level, Vec3.atCenterOf(upper), Vec3.ZERO, key, PortalColour.BLUE);
		AABB size = shot.getBoundingBox();
		shot.setPos(upper.getX() + 0.5, upper.getY() + 0.5, upper.getZ() + 1.0 - size.getZsize() / 2.0);
		Vec3 paintingAt = painting.position();
		Vec3 shotAt = shot.position();
		expectedExit(helper, lower, painting, painting.getDeltaMovement(), 0.0F);
		expectedExit(helper, upper, shot, shot.getDeltaMovement(), 0.0F);
		helper.runAfterDelay(3, () -> {
			check(helper, !painting.isRemoved() && painting.position().equals(paintingAt), "the painting went to " + painting.position());
			check(helper, !shot.isRemoved() && shot.position().equals(shotAt), "the shot went to " + shot.position());
			painting.discard();
			shot.discard();
			PortalNetwork.of(level).closeKey(level, key);
			helper.succeed();
		});
	}

	/**
	 * An item thrown up out of a floor portal keeps its fall distance while it rises, is remembered
	 * by the cell it came out of, and has its fall distance cleared on that cell's tick once it no
	 * longer rises; after that the cell forgets it.
	 */
	@GameTest
	public void fallDistanceIsClearedAfterRising(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "fallDistanceIsClearedAfterRising");
		ServerLevel level = helper.getLevel();
		floorPad(helper, 2, 2);
		floorPad(helper, 5, 5);
		BlockPos cell = linkCell(open(helper, key, PortalColour.BLUE, new BlockPos(2, 1, 2), Direction.UP).orElseThrow());
		BlockPos exitCell = linkCell(open(helper, key, PortalColour.ORANGE, new BlockPos(5, 1, 5), Direction.UP).orElseThrow());
		ItemEntity item = new ItemEntity(level, cell.getX() + 0.5, cell.getY() + 0.3, cell.getZ() + 0.5, new ItemStack(Items.STONE));
		item.setDeltaMovement(0.0, -0.5, 0.0);
		level.addFreshEntity(item);
		TravelRule.Exit expected = expectedExit(helper, cell, item, item.getDeltaMovement(), 0.125F);
		check(helper, expected.rising() && !expected.clearFall(), "the rule does not throw the item up: " + expected);
		PortalBlockEntity in = (PortalBlockEntity) level.getBlockEntity(cell);
		PortalBlockEntity out = (PortalBlockEntity) level.getBlockEntity(exitCell);
		PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), in);
		check(helper, out.remembers(item), "the exit cell does not remember the item");

		item.fallDistance = 10.0;
		PortalBlockEntity.serverTick(level, exitCell, level.getBlockState(exitCell), out);
		check(helper, item.fallDistance == 10.0 && out.remembers(item), "cleared while rising: fall " + item.fallDistance);

		item.setDeltaMovement(0.0, 0.0, 0.0);
		PortalBlockEntity.serverTick(level, exitCell, level.getBlockState(exitCell), out);
		check(helper, item.fallDistance == 0.0, "not cleared once it stopped rising: fall " + item.fallDistance);
		check(helper, !out.remembers(item), "the exit cell still remembers the item");

		item.fallDistance = 10.0;
		PortalBlockEntity.serverTick(level, exitCell, level.getBlockState(exitCell), out);
		check(helper, item.fallDistance == 10.0, "cleared after it was forgotten: fall " + item.fallDistance);
		item.discard();
		PortalNetwork.of(level).closeKey(level, key);
		helper.succeed();
	}

	/**
	 * A wall portal linked to a floor portal: a pig and a player stepping slowly into the wall come
	 * out of the floor at the rule's place and, since the rule says jump, with a jump's upward speed
	 * above the rule's own; for the player that jumped speed is also what the server reads for it.
	 */
	@GameTest
	public void livingJumpsOutOfAFloorPortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "livingJumpsOutOfAFloorPortal");
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			helper.setBlock(new BlockPos(1, 0, 3), Blocks.STONE);
			wall(helper, 1, 4, Blocks.STONE);
			floorPad(helper, 5, 1);
			BlockPos cell = linkCell(open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 4), Direction.NORTH).orElseThrow());
			open(helper, key, PortalColour.ORANGE, new BlockPos(5, 1, 1), Direction.UP).orElseThrow();
			PortalBlockEntity portal = (PortalBlockEntity) level.getBlockEntity(cell);

			Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 2.5));
			pig.setPos(cell.getX() + 0.5, cell.getY(), cell.getZ() + 1.0 - pig.getBbWidth() / 2.0);
			pig.setDeltaMovement(0.0, 0.0, 0.02);
			pig.setOnGround(true);
			TravelRule.Exit pigExit = expectedExit(helper, cell, pig, pig.getDeltaMovement(), 0.0F);
			check(helper, pigExit.jump(), "the rule does not make the pig jump: " + pigExit);
			PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), portal);
			check(helper, pig.position().distanceTo(new Vec3(pigExit.x(), pigExit.feetY(), pigExit.z())) < 1.0E-9,
					"the pig is at " + pig.position() + ", not at " + pigExit);
			check(helper, pig.getDeltaMovement().y > pigExit.vy() + 0.3, "the pig did not jump: " + pig.getDeltaMovement() + " after " + pigExit);
			pig.discard();

			player.setPos(cell.getX() + 0.5, cell.getY(), cell.getZ() + 1.0 - player.getBbWidth() / 2.0);
			player.setOnGround(true);
			player.setKnownMovement(new Vec3(0.0, 0.0, 0.02));
			TravelRule.Exit playerExit = expectedExit(helper, cell, player, player.getKnownMovement(), 1.62F);
			check(helper, playerExit.jump(), "the rule does not make the player jump: " + playerExit);
			PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), portal);
			check(helper, player.position().distanceTo(new Vec3(playerExit.x(), playerExit.feetY(), playerExit.z())) < 1.0E-9,
					"the player is at " + player.position() + ", not at " + playerExit);
			check(helper, player.getDeltaMovement().y > playerExit.vy() + 0.3,
					"the player did not jump: " + player.getDeltaMovement() + " after " + playerExit);
			check(helper, player.getKnownMovement().equals(player.getDeltaMovement()),
					"the server reads " + player.getKnownMovement() + ", not the jumped " + player.getDeltaMovement());
		} finally {
			PortalNetwork.of(level).closeKey(level, key);
			level.getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A chicken riding a pig, resting centred on a floor portal while the pig stands beside it,
	 * would pass by the rule and stays where it is: its vehicle carries it. A spectator never
	 * travels, a survival player and the pig may.
	 */
	@GameTest
	public void passengerAndSpectatorStay(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "passengerAndSpectatorStay");
		ServerLevel level = helper.getLevel();
		floorPad(helper, 2, 2);
		floorPad(helper, 5, 5);
		PortalNetwork.Opened blue = open(helper, key, PortalColour.BLUE, new BlockPos(2, 1, 2), Direction.UP).orElseThrow();
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 1, 5), Direction.UP).orElseThrow();
		BlockPos cell = linkCell(blue);
		BlockPos other = cell.equals(blue.first()) ? blue.second() : blue.first();
		BlockPos beside = cell.offset(cell.subtract(other));
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, Vec3.ZERO);
		pig.setPos(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
		Chicken chicken = helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, Vec3.ZERO);
		check(helper, chicken.startRiding(pig, true, false), "the chicken does not ride the pig");
		chicken.setPos(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
		chicken.setDeltaMovement(Vec3.ZERO);
		expectedExit(helper, cell, chicken, chicken.getDeltaMovement(), 0.0F);
		Vec3 chickenAt = chicken.position();
		PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), (PortalBlockEntity) level.getBlockEntity(cell));
		check(helper, chicken.position().equals(chickenAt) && chicken.getVehicle() == pig, "the chicken went to " + chicken.position());
		check(helper, !PortalTravel.travels(chicken) && PortalTravel.travels(pig), "a passenger travels, or its vehicle does not");
		check(helper, !PortalTravel.travels(helper.makeMockPlayer(GameType.SPECTATOR)), "a spectator travels");
		check(helper, PortalTravel.travels(helper.makeMockPlayer(GameType.SURVIVAL)), "a survival player does not travel");
		chicken.discard();
		pig.discard();
		PortalNetwork.of(level).closeKey(level, key);
		helper.succeed();
	}

	/**
	 * An item crossing floor portals plays the enter sound where it enters and then the exit sound
	 * where it leaves, both at volume 0.1 and normal pitch, as a player nearby hears them.
	 */
	@GameTest
	public void enterAndExitSoundsPlay(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "enterAndExitSoundsPlay");
		ServerLevel level = helper.getLevel();
		ServerPlayer listener = helper.makeMockServerPlayerInLevel();
		ServerGamePacketListenerImpl connection = listener.connection;
		List<Packet<?>> sent = new ArrayList<>();
		try {
			BlockPos listenerAt = helper.absolutePos(new BlockPos(0, 2, 7));
			listener.setPos(listenerAt.getX() + 0.5, listenerAt.getY(), listenerAt.getZ() + 0.5);
			new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), listener,
					CommonListenerCookie.createInitial(listener.getGameProfile(), false)) {
				@Override
				public void send(Packet<?> packet) {
					sent.add(packet);
				}
			};
			floorPad(helper, 2, 2);
			floorPad(helper, 5, 5);
			BlockPos cell = linkCell(open(helper, key, PortalColour.BLUE, new BlockPos(2, 1, 2), Direction.UP).orElseThrow());
			open(helper, key, PortalColour.ORANGE, new BlockPos(5, 1, 5), Direction.UP).orElseThrow();
			ItemEntity item = new ItemEntity(level, cell.getX() + 0.5, cell.getY() + 0.3, cell.getZ() + 0.5, new ItemStack(Items.STONE));
			item.setDeltaMovement(0.0, -0.5, 0.0);
			level.addFreshEntity(item);
			Vec3 entered = item.position();
			TravelRule.Exit expected = expectedExit(helper, cell, item, item.getDeltaMovement(), 0.125F);
			sent.clear();
			PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), (PortalBlockEntity) level.getBlockEntity(cell));
			item.discard();
			List<ClientboundSoundPacket> sounds = sent.stream().filter(ClientboundSoundPacket.class::isInstance)
					.map(ClientboundSoundPacket.class::cast).toList();
			check(helper, sounds.size() == 2, "sounds heard: " + sounds.size());
			checkSound(helper, sounds.get(0), PortalGunSounds.ENTER, PortalGunSounds.VOLUME_ENTER, entered);
			checkSound(helper, sounds.get(1), PortalGunSounds.EXIT, PortalGunSounds.VOLUME_EXIT, new Vec3(expected.x(), expected.feetY(), expected.z()));
		} finally {
			listener.connection = connection;
			PortalNetwork.of(level).closeKey(level, key);
			level.getServer().getPlayerList().remove(listener);
		}
		helper.succeed();
	}

	private static void checkSound(GameTestHelper helper, ClientboundSoundPacket packet, SoundEvent sound, float volume, Vec3 at) {
		check(helper, packet.getSound().value() == sound, "sound " + packet.getSound() + ", not " + sound);
		check(helper, packet.getVolume() == volume && packet.getPitch() == 1.0F, "volume " + packet.getVolume() + ", pitch " + packet.getPitch());
		// Within a block: the packet loses the half block near world x 12 000 000, where gametests run; the portals are three blocks apart.
		check(helper, new Vec3(packet.getX(), packet.getY(), packet.getZ()).distanceTo(at) < 1.0,
				"played at " + packet.getX() + " " + packet.getY() + " " + packet.getZ() + ", not at " + at);
	}

	/** Stone under {@code (x, 1, z)} and its eight neighbours, for a floor portal. */
	private static void floorPad(GameTestHelper helper, int x, int z) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(new BlockPos(x + dx, 1, z + dz), Blocks.STONE);
			}
		}
	}

	/** The cell of an opened portal that owns its link (the one that is not the top cell). */
	private static BlockPos linkCell(PortalNetwork.Opened opened) {
		return opened.firstPlane().top() ? opened.second() : opened.first();
	}

	/** What the travel rule gives for {@code entity} entering {@code cell} with {@code speed}. */
	private static TravelRule.Exit expectedExit(GameTestHelper helper, BlockPos cell, Entity entity, Vec3 speed, float legacyOffset) {
		PortalBlockEntity portal = (PortalBlockEntity) helper.getLevel().getBlockEntity(cell);
		PortalNetwork.Target target = PortalNetwork.of(helper.getLevel()).linkOf(cell)
				.orElseThrow(() -> helper.assertionException(Component.literal(cell + " is not linked")));
		AABB box = entity.getBoundingBox();
		TravelRule.Body body = new TravelRule.Body(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, speed.x, speed.y, speed.z);
		check(helper, TravelRule.passes(portal.plane(), cell.getX(), cell.getY(), cell.getZ(), body), entity + " does not pass " + cell);
		return TravelRule.exit(new TravelRule.Entry(portal.plane(), travelCell(cell), new PortalPlane(target.set(), target.type(), false),
				travelCell(target.cell()), travelCell(target.topCell()), body, entity.getY(), entity.getYRot(), legacyOffset,
				entity instanceof LivingEntity, entity.onGround(), false));
	}

	private static TravelRule.Cell travelCell(BlockPos pos) {
		return new TravelRule.Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Closing one colour leaves the other portal of the pair open, with no link. */
	@GameTest
	public void closeColourLeavesTheOtherPortalOpen(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "closeColourLeavesTheOtherPortalOpen");
		wall(helper, 1, 3, Blocks.STONE);
		wall(helper, 5, 3, Blocks.STONE);
		PortalNetwork.Opened blue = open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 3), Direction.NORTH).orElseThrow();
		PortalNetwork.Opened orange = open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		network.closeColour(level, key, PortalColour.BLUE);
		check(helper, level.getBlockState(blue.first()).isAir() && level.getBlockState(blue.second()).isAir(), "the blue portal stayed");
		check(helper, level.getBlockState(orange.first()).is(PortalGun.PORTAL) && level.getBlockState(orange.second()).is(PortalGun.PORTAL),
				"the orange portal closed too");
		check(helper, network.mask(key) == 2, "mask " + network.mask(key));
		check(helper, network.linkOf(orange.first()).isEmpty(), "the orange portal is still linked");
		check(helper, level.getBlockEntity(orange.first()) instanceof PortalBlockEntity entity && !entity.linked(), "the orange cell is marked linked");
		network.closeColour(level, key, PortalColour.BLUE);
		check(helper, network.mask(key) == 2, "closing a colour that is not open changed the mask to " + network.mask(key));
		network.closeKey(level, key);
		helper.succeed();
	}

	/** A shot straight down crosses short grass: the portal opens on the stone below and takes the plant's cell. */
	@GameTest
	public void shotThroughShortGrassOpensOnTheFloor(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "shotThroughShortGrassOpensOnTheFloor");
		BlockPos plant = new BlockPos(3, 2, 3);
		for (int x = 2; x <= 4; x++) {
			for (int z = 2; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		helper.getLevel().setBlock(helper.absolutePos(plant), Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		helper.assertBlockPresent(Blocks.SHORT_GRASS, plant);
		PortalProjectileEntity.launch(helper.getLevel(), helper.absoluteVec(new Vec3(3.5, 5.5, 3.5)), new Vec3(0.0, -5.0, 0.0), key, PortalColour.BLUE);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(PortalGun.PORTAL, plant);
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 1, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			check(helper, helper.getEntities(PortalGun.PORTAL_PROJECTILE).isEmpty(), "the shot did not end");
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/** A shot crosses a vine on a wall: the portal opens on the stone behind and takes the vine's cell. */
	@GameTest
	public void shotThroughVineOpensOnTheWall(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "shotThroughVineOpensOnTheWall");
		BlockPos vine = new BlockPos(3, 2, 4);
		wall(helper, 3, 5, Blocks.STONE);
		helper.setBlock(vine, Blocks.VINE.defaultBlockState().setValue(VineBlock.SOUTH, true));
		helper.assertBlockPresent(Blocks.VINE, vine);
		shoot(helper, key, PortalColour.ORANGE);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(PortalGun.PORTAL, vine);
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 1, 4));
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 2, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			check(helper, helper.getEntities(PortalGun.PORTAL_PROJECTILE).isEmpty(), "the shot did not end");
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/**
	 * A floor portal opens on upper slabs, which are no opaque cubes: opening does not close it, the
	 * next change beside it does.
	 */
	@GameTest
	public void floorPortalOnSlabsClosesAtTheNextChange(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "floorPortalOnSlabsClosesAtTheNextChange");
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		helper.setBlock(new BlockPos(3, 1, 4), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		open(helper, key, PortalColour.BLUE, new BlockPos(3, 1, 3), Direction.UP, 0.0F).orElseThrow();
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 2, 3));
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 2, 4));
			helper.setBlock(new BlockPos(4, 2, 3), Blocks.STONE);
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 4));
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 0, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			helper.succeed();
		});
	}

	/** Reopening a colour right beside its old portal on upper slabs: the old cells go, the new portal stays. */
	@GameTest
	public void reopeningBesideTheOldPortalOnSlabsStays(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "reopeningBesideTheOldPortalOnSlabsStays");
		for (int z = 1; z <= 4; z++) {
			helper.setBlock(new BlockPos(3, 1, z), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		}
		open(helper, key, PortalColour.BLUE, new BlockPos(3, 1, 1), Direction.UP, 0.0F).orElseThrow();
		open(helper, key, PortalColour.BLUE, new BlockPos(3, 1, 3), Direction.UP, 0.0F).orElseThrow();
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 1));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 2));
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 2, 3));
			helper.assertBlockPresent(PortalGun.PORTAL, new BlockPos(3, 2, 4));
			check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 1, "mask " + PortalNetwork.of(helper.getLevel()).mask(key));
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/**
	 * Opening a portal tells the blocks beside both cells: a lit lamp with no power goes out when it
	 * gets a neighbour update, and one away from the portal stays lit.
	 */
	@GameTest
	public void openingTellsTheBlocksBesideTheCells(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "openingTellsTheBlocksBesideTheCells");
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(3, 1, 4), Blocks.STONE);
		BlockPos besideFirst = new BlockPos(4, 2, 3);
		BlockPos besideSecond = new BlockPos(2, 2, 4);
		BlockPos away = new BlockPos(6, 2, 6);
		for (BlockPos lamp : List.of(besideFirst, besideSecond, away)) {
			helper.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));
		}
		open(helper, key, PortalColour.BLUE, new BlockPos(3, 1, 3), Direction.UP, 0.0F).orElseThrow();
		helper.runAfterDelay(8, () -> {
			helper.assertBlockProperty(besideFirst, RedstoneLampBlock.LIT, false);
			helper.assertBlockProperty(besideSecond, RedstoneLampBlock.LIT, false);
			helper.assertBlockProperty(away, RedstoneLampBlock.LIT, true);
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/**
	 * A spawner used on a wall takes the clicked cell as its top and the one below, for one item: no
	 * portal, no light, no collision, only a plate against the wall to aim at. A second spawner does
	 * not fit there, and breaking one cell takes both and gives the item back.
	 */
	@GameTest
	public void spawnerTakesTwoCellsAndStaysInvisible(GameTestHelper helper) {
		wall(helper, 2, 3, Blocks.STONE);
		BlockPos top = new BlockPos(2, 2, 2);
		BlockPos bottom = new BlockPos(2, 1, 2);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack stack = new ItemStack(PortalGun.PORTAL_SPAWNER, 3);
		check(helper, useItem(helper, player, stack, new BlockPos(2, 2, 3), Direction.NORTH).consumesAction(), "the spawner was not placed");
		check(helper, stack.getCount() == 2, "the stack holds " + stack.getCount());
		check(helper, !useItem(helper, player, stack, new BlockPos(2, 2, 3), Direction.NORTH).consumesAction(), "a second spawner took the cells");
		check(helper, stack.getCount() == 2, "the refused spawner left " + stack.getCount());
		helper.runAfterDelay(3, () -> {
			ServerLevel level = helper.getLevel();
			for (BlockPos cell : List.of(top, bottom)) {
				checkEmptySpawnerCell(helper, cell);
				BlockPos at = helper.absolutePos(cell);
				BlockState state = level.getBlockState(at);
				check(helper, state.getLightEmission() == 0, "light " + state.getLightEmission());
				check(helper, state.getCollisionShape(level, at).isEmpty(), "the cell has a collision");
				AABB plate = state.getShape(level, at).bounds();
				check(helper, Math.abs(plate.minZ - 0.9) < 1.0E-6 && plate.maxZ == 1.0 && plate.getXsize() == 1.0 && plate.getYsize() == 1.0,
						"the plate is " + plate);
			}
			PortalPlane plane = helper.getBlockEntity(top, PortalBlockEntity.class).spawner().plane();
			check(helper, plane.equals(new PortalPlane(PortalPlane.WALL, 3, true)), "the top cell's plane is " + plane);
			level.destroyBlock(helper.absolutePos(bottom), true);
			helper.assertBlockPresent(Blocks.AIR, top);
			helper.assertBlockPresent(Blocks.AIR, bottom);
			helper.assertItemEntityCountIs(PortalGun.PORTAL_SPAWNER, top, 2.0, 1);
			helper.succeed();
		});
	}

	/**
	 * On a floor the second cell is ahead of the player and is the top; with a block there the one
	 * behind is taken and the first cell is the top. With both sides taken nothing is placed.
	 */
	@GameTest
	public void spawnerUsesTheOtherSideWhenTheFirstIsTaken(GameTestHelper helper) {
		for (int x = 1; x <= 5; x += 2) {
			for (int z = 2; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		helper.setBlock(new BlockPos(3, 2, 4), Blocks.STONE);
		helper.setBlock(new BlockPos(5, 2, 4), Blocks.STONE);
		helper.setBlock(new BlockPos(5, 2, 2), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		// Toward +z.
		player.setYRot(0.0F);
		ItemStack stack = new ItemStack(PortalGun.PORTAL_SPAWNER, 3);
		useItem(helper, player, stack, new BlockPos(1, 1, 3), Direction.UP);
		checkEmptySpawnerCell(helper, new BlockPos(1, 2, 3));
		checkEmptySpawnerCell(helper, new BlockPos(1, 2, 4));
		check(helper, helper.getBlockEntity(new BlockPos(1, 2, 4), PortalBlockEntity.class).spawner().plane()
				.equals(new PortalPlane(PortalPlane.FLOOR, 3, true)), "the cell ahead is not the top");
		useItem(helper, player, stack, new BlockPos(3, 1, 3), Direction.UP);
		checkEmptySpawnerCell(helper, new BlockPos(3, 2, 3));
		checkEmptySpawnerCell(helper, new BlockPos(3, 2, 2));
		check(helper, helper.getBlockEntity(new BlockPos(3, 2, 3), PortalBlockEntity.class).spawner().plane()
				.equals(new PortalPlane(PortalPlane.FLOOR, 3, true)), "the clicked cell is not the top");
		check(helper, !useItem(helper, player, stack, new BlockPos(5, 1, 3), Direction.UP).consumesAction(), "a spawner fitted in one cell");
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, 2, 3));
		check(helper, stack.getCount() == 1, "the stack holds " + stack.getCount());
		helper.succeed();
	}

	/**
	 * A spawner's cell keeps its data through the update tag, under its saved names. A cell saved
	 * before spawners existed reads as no spawner, and its block, saved without {@code open}, as open.
	 */
	@GameTest
	public void spawnerDataSurvivesSaving(GameTestHelper helper) {
		wall(helper, 2, 3, Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		useItem(helper, player, new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(2, 2, 3), Direction.NORTH);
		PortalBlockEntity server = helper.getBlockEntity(new BlockPos(2, 2, 2), PortalBlockEntity.class);
		PortalBlockEntity.Spawner expected = new PortalBlockEntity.Spawner(new PortalPlane(PortalPlane.WALL, 3, true),
				new SpawnerRule.Choice(PortalColour.BLUE, PortalChannel.DEF), player.getName().getString(), true, false);
		check(helper, expected.equals(server.spawner()), "a fresh spawner is " + server.spawner());
		CompoundTag tag = server.getUpdateTag(helper.getLevel().registryAccess());
		for (String name : List.of("spawner", "spawner_colour", "spawner_channel", "spawner_player", "spawner_set", "spawner_type", "spawner_top",
				"spawner_close", "powered", "pair")) {
			check(helper, tag.contains(name), name + " is missing in " + tag);
		}
		// Every value away from its default.
		tag.putString("spawner_colour", "orange");
		tag.putString("spawner_channel", "self");
		tag.putString("spawner_player", "Steve");
		tag.putBoolean("spawner_close", false);
		tag.putBoolean("powered", true);
		PortalBlockEntity read = load(helper, server, load(helper, server, tag).getUpdateTag(helper.getLevel().registryAccess()));
		check(helper, new PortalBlockEntity.Spawner(expected.plane(), new SpawnerRule.Choice(PortalColour.ORANGE, PortalChannel.SELF), "Steve", false, true)
				.equals(read.spawner()), "read back " + read.spawner());
		check(helper, read.spawner().key().equals(new ChannelKey(PortalChannel.SELF, "Steve")), "key " + read.spawner().key());
		check(helper, !read.hasData() && helper.absolutePos(new BlockPos(2, 1, 2)).equals(read.pair()), "pair " + read.pair());

		PortalBlockEntity shot = new PortalBlockEntity(server.getBlockPos(), PortalGun.PORTAL.defaultBlockState());
		shot.setup(new ChannelKey(PortalChannel.COOP_A, ""), PortalColour.ORANGE, new PortalPlane(PortalPlane.WALL, 3, true), read.pair(), false);
		CompoundTag old = shot.getUpdateTag(helper.getLevel().registryAccess());
		check(helper, old.keySet().equals(Set.of("channel", "player", "colour", "set", "type", "top", "pair", "linked")), "a plain portal saves " + old);
		PortalBlockEntity plain = load(helper, server, old);
		check(helper, plain.hasData() && plain.spawner() == null, "a plain portal reads as a spawner " + plain.spawner());
		// What a chunk saved before the property existed holds.
		CompoundTag block = NbtUtils.writeBlockState(PortalGun.PORTAL.defaultBlockState().setValue(PortalBlock.OPEN, false));
		check(helper, block.contains("properties"), "the property is not saved: " + block);
		block.remove("properties");
		BlockState state = BlockState.CODEC.parse(NbtOps.INSTANCE, block).getOrThrow();
		check(helper, state.is(PortalGun.PORTAL) && state.getValue(PortalBlock.OPEN), "a block saved without the property is " + state);
		helper.succeed();
	}

	/**
	 * A shot portal on a spawner's two cells is an ordinary portal; when it closes the cells are the
	 * empty spawner's again.
	 */
	@GameTest
	public void spawnerOutlivesAShotPortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "spawnerOutlivesAShotPortal");
		wall(helper, 2, 3, Blocks.STONE);
		BlockPos top = new BlockPos(2, 2, 2);
		BlockPos bottom = new BlockPos(2, 1, 2);
		useItem(helper, helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(2, 2, 3), Direction.NORTH);
		open(helper, key, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
		for (BlockPos cell : List.of(top, bottom)) {
			PortalBlockEntity entity = helper.getBlockEntity(cell, PortalBlockEntity.class);
			check(helper, entity.hasData() && entity.spawner() != null, "no portal or no spawner at " + cell);
			helper.assertBlockProperty(cell, PortalBlock.OPEN, true);
			check(helper, helper.getBlockState(cell).getShape(helper.getLevel(), helper.absolutePos(cell)).isEmpty(), "the open portal can be aimed at");
		}
		PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
		checkEmptySpawnerCell(helper, top);
		checkEmptySpawnerCell(helper, bottom);
		helper.succeed();
	}

	/**
	 * A shot portal shares only the top cell of a spawner. Breaking the spawner's other cell leaves
	 * the portal open, takes the mark off and drops nothing. The support of a spawner going away
	 * ends it and drops the item.
	 */
	@GameTest
	public void spawnerUnderPartOfAPortalOnlyLosesItsMark(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "spawnerUnderPartOfAPortalOnlyLosesItsMark");
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(new BlockPos(1, y, 3), Blocks.STONE);
			helper.setBlock(new BlockPos(6, y, 3), Blocks.STONE);
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos shared = new BlockPos(1, 2, 2);
		useItem(helper, player, new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(1, 2, 3), Direction.NORTH);
		open(helper, key, PortalColour.BLUE, new BlockPos(1, 3, 3), Direction.NORTH).orElseThrow();
		PortalBlockEntity entity = helper.getBlockEntity(shared, PortalBlockEntity.class);
		check(helper, entity.hasData() && entity.spawner() != null && helper.absolutePos(shared.above()).equals(entity.pair()), "pair " + entity.pair());
		helper.getLevel().destroyBlock(helper.absolutePos(shared.below()), true);
		check(helper, PortalNetwork.of(helper.getLevel()).mask(key) == 1, "the portal closed");
		check(helper, entity.hasData() && entity.spawner() == null, "the mark stayed");
		helper.assertItemEntityCountIs(PortalGun.PORTAL_SPAWNER, shared, 2.0, 0);
		PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
		helper.assertBlockPresent(Blocks.AIR, shared);

		useItem(helper, player, new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(6, 2, 3), Direction.NORTH);
		helper.setBlock(new BlockPos(6, 1, 3), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 2, 2));
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 1, 2));
		helper.assertItemEntityCountIs(PortalGun.PORTAL_SPAWNER, new BlockPos(6, 2, 2), 2.0, 1);
		helper.succeed();
	}

	/**
	 * A signal beside either cell opens the spawner's portal on its two cells, in place of one of
	 * another pair a player shot there; with the signal still on, a closed portal does not open again.
	 */
	@GameTest(maxTicks = 60)
	public void redstoneOpensTheSpawnersPortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "redstoneOpensTheSpawnersPortal");
		ChannelKey shot = new ChannelKey(PortalChannel.SELF, "redstoneOpensTheSpawnersPortal shot");
		BlockPos top = new BlockPos(2, 2, 2);
		BlockPos bottom = new BlockPos(2, 1, 2);
		spawner(helper, 2, key, PortalColour.ORANGE, true);
		open(helper, shot, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		helper.runAfterDelay(3, () -> {
			check(helper, network.mask(shot) == 1 && network.mask(key) == 0, "without a signal: shot " + network.mask(shot) + ", own " + network.mask(key));
			helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(6, () -> {
			check(helper, network.mask(shot) == 0 && network.mask(key) == 2, "with a signal: shot " + network.mask(shot) + ", own " + network.mask(key));
			for (BlockPos cell : List.of(top, bottom)) {
				PortalBlockEntity entity = helper.getBlockEntity(cell, PortalBlockEntity.class);
				check(helper, entity.hasData() && entity.key().equals(key) && entity.colour() == PortalColour.ORANGE, "the cell holds " + entity.key());
				check(helper, entity.plane().equals(new PortalPlane(PortalPlane.WALL, 3, cell.equals(top))), "plane " + entity.plane());
				check(helper, entity.spawner() != null && entity.spawner().powered(), "spawner " + entity.spawner());
				helper.assertBlockProperty(cell, PortalBlock.OPEN, true);
			}
			network.closeKey(helper.getLevel(), key);
		});
		helper.runAfterDelay(9, () -> {
			checkEmptySpawnerCell(helper, top);
			helper.setBlock(new BlockPos(3, 1, 2), Blocks.AIR);
		});
		// The other cell takes the signal too.
		helper.runAfterDelay(12, () -> helper.setBlock(new BlockPos(1, 2, 2), Blocks.REDSTONE_BLOCK));
		helper.runAfterDelay(15, () -> {
			check(helper, network.mask(key) == 2, "the second signal: mask " + network.mask(key));
			network.closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/** The portal stays while a signal reaches one of the cells and closes when the last one ends; the spawner stays. */
	@GameTest(maxTicks = 60)
	public void cuttingPowerClosesItWhenTheOptionIsOn(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "cuttingPowerClosesItWhenTheOptionIsOn");
		spawner(helper, 2, key, PortalColour.BLUE, true);
		helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
		helper.setBlock(new BlockPos(3, 2, 2), Blocks.REDSTONE_BLOCK);
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		helper.runAfterDelay(3, () -> {
			check(helper, network.mask(key) == 1, "with a signal: mask " + network.mask(key));
			helper.setBlock(new BlockPos(3, 1, 2), Blocks.AIR);
		});
		helper.runAfterDelay(6, () -> {
			check(helper, network.mask(key) == 1, "with one signal left: mask " + network.mask(key));
			helper.setBlock(new BlockPos(3, 2, 2), Blocks.AIR);
		});
		helper.runAfterDelay(9, () -> {
			check(helper, network.mask(key) == 0, "without a signal: mask " + network.mask(key));
			checkEmptySpawnerCell(helper, new BlockPos(2, 2, 2));
			checkEmptySpawnerCell(helper, new BlockPos(2, 1, 2));
			helper.succeed();
		});
	}

	/** With the option off the portal stays open without a signal. */
	@GameTest(maxTicks = 60)
	public void cuttingPowerKeepsItWhenTheOptionIsOff(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "cuttingPowerKeepsItWhenTheOptionIsOff");
		spawner(helper, 2, key, PortalColour.BLUE, false);
		helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		helper.runAfterDelay(3, () -> {
			check(helper, network.mask(key) == 1, "with a signal: mask " + network.mask(key));
			helper.setBlock(new BlockPos(3, 1, 2), Blocks.AIR);
		});
		helper.runAfterDelay(6, () -> {
			check(helper, network.mask(key) == 1, "without a signal: mask " + network.mask(key));
			check(helper, !helper.getBlockEntity(new BlockPos(2, 1, 2), PortalBlockEntity.class).spawner().powered(), "the spawner is still powered");
			network.closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/** The spawner's portal links with a shot one of the other colour of its pair; a portal of another pair is not its own to close. */
	@GameTest(maxTicks = 60)
	public void spawnerPortalLinksWithAShotPortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "spawnerPortalLinksWithAShotPortal");
		ChannelKey stranger = new ChannelKey(PortalChannel.SELF, "spawnerPortalLinksWithAShotPortal stranger");
		spawner(helper, 2, key, PortalColour.BLUE, true);
		wall(helper, 6, 3, Blocks.STONE);
		PortalNetwork.Opened shot = open(helper, key, PortalColour.ORANGE, new BlockPos(6, 2, 3), Direction.NORTH).orElseThrow();
		helper.setBlock(new BlockPos(3, 1, 2), Blocks.REDSTONE_BLOCK);
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		BlockPos top = helper.absolutePos(new BlockPos(2, 2, 2));
		helper.runAfterDelay(3, () -> {
			check(helper, network.linkOf(top).map(PortalNetwork.Target::topCell).equals(Optional.of(shot.first())), "the spawner's links to " + network.linkOf(top));
			check(helper, network.linkOf(shot.first()).map(PortalNetwork.Target::topCell).equals(Optional.of(top)), "the shot's links to " + network.linkOf(shot.first()));
			open(helper, stranger, PortalColour.BLUE, new BlockPos(2, 2, 3), Direction.NORTH).orElseThrow();
			helper.setBlock(new BlockPos(3, 1, 2), Blocks.AIR);
		});
		helper.runAfterDelay(6, () -> {
			check(helper, network.mask(stranger) == 1, "the end of the signal closed another pair's portal");
			network.closeKey(helper.getLevel(), stranger);
			network.closeKey(helper.getLevel(), key);
			helper.succeed();
		});
	}

	/**
	 * An answer of the screen writes the option and the choice on both cells, whichever cell it names;
	 * the {@code self} channel takes the name of the player who answered. Button -1 changes the option only.
	 */
	@GameTest
	public void spawnerAnswerSetsBothCells(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		standInside(helper, player);
		try {
			spawner(helper, 2, new ChannelKey(PortalChannel.SELF, "somebody else"), PortalColour.BLUE, true);
			BlockPos top = new BlockPos(2, 2, 2);
			BlockPos bottom = new BlockPos(2, 1, 2);
			PortalSpawnerPayloads.set(overTheWire(new PortalSpawnerPayloads.Set(helper.absolutePos(bottom), false, 7)), context(helper, player));
			checkSpawner(helper, top, PortalColour.ORANGE, PortalChannel.SELF, false);
			checkSpawner(helper, bottom, PortalColour.ORANGE, PortalChannel.SELF, false);
			String name = player.getName().getString();
			check(helper, helper.getBlockEntity(top, PortalBlockEntity.class).spawner().key().equals(new ChannelKey(PortalChannel.SELF, name)),
					"the pair is " + helper.getBlockEntity(top, PortalBlockEntity.class).spawner().key());
			PortalSpawnerPayloads.set(overTheWire(new PortalSpawnerPayloads.Set(helper.absolutePos(top), true, PortalSpawnerPayloads.OPTION_ONLY)),
					context(helper, player));
			checkSpawner(helper, top, PortalColour.ORANGE, PortalChannel.SELF, true);
			checkSpawner(helper, bottom, PortalColour.ORANGE, PortalChannel.SELF, true);
			PortalSpawnerPayloads.set(new PortalSpawnerPayloads.Set(helper.absolutePos(top), true, 1), context(helper, player));
			checkSpawner(helper, bottom, PortalColour.BLUE, PortalChannel.COOP_A, true);

			PortalSpawnerPayloads.Open open = new PortalSpawnerPayloads.Open(helper.absolutePos(top), false, PortalColour.ORANGE, PortalChannel.COOP_B);
			ByteBuf buffer = Unpooled.buffer();
			PortalSpawnerPayloads.Open.CODEC.encode(buffer, open);
			check(helper, PortalSpawnerPayloads.Open.CODEC.decode(buffer).equals(open) && !buffer.isReadable(), "the opening message changed on the wire");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** A player in adventure mode changes nothing; the same answer in survival is written. */
	@GameTest
	public void spawnerAnswerFromAnAdventurePlayerIsIgnored(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		standInside(helper, player);
		try {
			spawner(helper, 2, new ChannelKey(PortalChannel.SELF, "spawnerAnswerFromAnAdventurePlayerIsIgnored"), PortalColour.BLUE, true);
			BlockPos top = new BlockPos(2, 2, 2);
			PortalSpawnerPayloads.Set answer = new PortalSpawnerPayloads.Set(helper.absolutePos(top), false, 4);
			player.setGameMode(GameType.ADVENTURE);
			PortalSpawnerPayloads.set(answer, context(helper, player));
			checkSpawner(helper, top, PortalColour.BLUE, PortalChannel.SELF, true);
			player.setGameMode(GameType.SURVIVAL);
			PortalSpawnerPayloads.set(answer, context(helper, player));
			checkSpawner(helper, top, PortalColour.ORANGE, PortalChannel.DEF, false);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * Answers from more than 8 blocks away, from a dead player, with an unknown button or about a
	 * portal that is no spawner change nothing.
	 */
	@GameTest
	public void spawnerAnswerFromFarAwayIsIgnored(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "spawnerAnswerFromFarAwayIsIgnored");
		try {
			spawner(helper, 2, key, PortalColour.BLUE, true);
			BlockPos top = new BlockPos(2, 2, 2);
			PortalSpawnerPayloads.Set answer = new PortalSpawnerPayloads.Set(helper.absolutePos(top), false, 4);
			player.snapTo(Vec3.atCenterOf(helper.absolutePos(top)).add(0.0, 8.1, 0.0));
			PortalSpawnerPayloads.set(answer, context(helper, player));
			checkSpawner(helper, top, PortalColour.BLUE, PortalChannel.SELF, true);
			standInside(helper, player);
			for (int button : new int[] {-2, SpawnerRule.CHOICES}) {
				PortalSpawnerPayloads.set(new PortalSpawnerPayloads.Set(helper.absolutePos(top), false, button), context(helper, player));
				checkSpawner(helper, top, PortalColour.BLUE, PortalChannel.SELF, true);
			}
			wall(helper, 5, 3, Blocks.STONE);
			PortalNetwork.Opened plain = open(helper, key, PortalColour.BLUE, new BlockPos(5, 2, 3), Direction.NORTH).orElseThrow();
			PortalSpawnerPayloads.set(new PortalSpawnerPayloads.Set(plain.first(), false, 4), context(helper, player));
			check(helper, helper.getLevel().getBlockEntity(plain.first()) instanceof PortalBlockEntity cell && cell.spawner() == null,
					"a plain portal became a spawner");
			PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
			player.setHealth(0.0F);
			PortalSpawnerPayloads.set(answer, context(helper, player));
			checkSpawner(helper, top, PortalColour.BLUE, PortalChannel.SELF, true);
			player.setHealth(20.0F);
			player.snapTo(Vec3.atCenterOf(helper.absolutePos(top)).add(0.0, 7.9, 0.0));
			PortalSpawnerPayloads.set(answer, context(helper, player));
			checkSpawner(helper, top, PortalColour.ORANGE, PortalChannel.DEF, false);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A snapshot of two linked portals, one on a spawner's cells, brings back exactly those two after
	 * the pair was reset and another portal opened; the spawner's cells are the spawner's all along. A
	 * portal whose wall is gone by then stays closed. The test has a network of its own: restoring the
	 * dimension's would close the portals of the tests beside it.
	 */
	@GameTest
	public void networkSnapshotRestoresClosedPortals(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "networkSnapshotRestoresClosedPortals");
		ChannelKey later = new ChannelKey(PortalChannel.SELF, "networkSnapshotRestoresClosedPortals later");
		ServerLevel level = helper.getLevel();
		PortalNetwork network = new PortalNetwork();
		spawner(helper, 1, key, PortalColour.BLUE, true);
		wall(helper, 4, 3, Blocks.STONE);
		wall(helper, 6, 3, Blocks.STONE);
		PortalNetwork.Opened blue = network.open(level, key, PortalColour.BLUE, helper.absolutePos(new BlockPos(1, 2, 3)), Direction.NORTH, 0.0F).orElseThrow();
		PortalNetwork.Opened orange = network.open(level, key, PortalColour.ORANGE, helper.absolutePos(new BlockPos(4, 2, 3)), Direction.NORTH, 0.0F).orElseThrow();
		PortalNetwork.Snapshot snapshot = network.snapshot();

		network.closeKey(level, key);
		check(helper, network.mask(key) == 0, "the pair is still open: mask " + network.mask(key));
		PortalNetwork.Opened other = network.open(level, later, PortalColour.BLUE, helper.absolutePos(new BlockPos(6, 2, 3)), Direction.NORTH, 0.0F).orElseThrow();
		network.restore(level, snapshot);
		check(helper, network.mask(later) == 0, "the later portal is still open");
		check(helper, level.getBlockState(other.first()).isAir() && level.getBlockState(other.second()).isAir(), "the later portal's cells stayed");
		check(helper, network.mask(key) == 3, "mask " + network.mask(key));
		check(helper, network.linkOf(blue.first()).map(PortalNetwork.Target::topCell).equals(Optional.of(orange.first())), "blue links to " + network.linkOf(blue.first()));
		check(helper, network.linkOf(orange.first()).map(PortalNetwork.Target::cell).equals(Optional.of(blue.second())), "orange links to " + network.linkOf(orange.first()));
		for (BlockPos cell : List.of(blue.first(), blue.second(), orange.first(), orange.second())) {
			PortalBlockEntity entity = (PortalBlockEntity) level.getBlockEntity(cell);
			check(helper, entity != null && entity.hasData() && entity.linked(), "the cell " + cell + " is not linked");
			check(helper, entity.plane().equals(new PortalPlane(PortalPlane.WALL, 3, cell.equals(blue.first()) || cell.equals(orange.first()))),
					"plane " + entity.plane());
			check(helper, (entity.spawner() != null) == (cell.getX() == blue.first().getX()), "spawner " + entity.spawner() + " at " + cell);
		}

		network.closeKey(level, key);
		wall(helper, 4, 3, Blocks.AIR);
		network.restore(level, snapshot);
		check(helper, network.mask(key) == 1, "without the orange wall: mask " + network.mask(key));
		check(helper, network.linkOf(blue.first()).isEmpty(), "the blue portal is linked to nothing that stands");
		network.closeKey(level, key);
		checkEmptySpawnerCell(helper, new BlockPos(1, 2, 2));
		helper.succeed();
	}

	private static PortalSpawnerPayloads.Set overTheWire(PortalSpawnerPayloads.Set payload) {
		ByteBuf buffer = Unpooled.buffer();
		PortalSpawnerPayloads.Set.CODEC.encode(buffer, payload);
		return PortalSpawnerPayloads.Set.CODEC.decode(buffer);
	}

	private static void checkSpawner(GameTestHelper helper, BlockPos cell, PortalColour colour, PortalChannel channel, boolean closeWhenCut) {
		PortalBlockEntity.Spawner spawner = helper.getBlockEntity(cell, PortalBlockEntity.class).spawner();
		check(helper, spawner != null && spawner.choice().equals(new SpawnerRule.Choice(colour, channel)) && spawner.closeWhenCut() == closeWhenCut,
				"the spawner at " + cell + " is " + spawner);
	}

	/** A spawner on a wall of stone at {@code (x, 1..2, 3)}, its cells at {@code z = 2}, set to a portal of {@code key}. */
	private static void spawner(GameTestHelper helper, int x, ChannelKey key, PortalColour colour, boolean closeWhenCut) {
		wall(helper, x, 3, Blocks.STONE);
		useItem(helper, helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(x, 2, 3), Direction.NORTH);
		for (int y = 1; y <= 2; y++) {
			PortalBlockEntity cell = helper.getBlockEntity(new BlockPos(x, y, 2), PortalBlockEntity.class);
			CompoundTag tag = cell.getUpdateTag(helper.getLevel().registryAccess());
			tag.putString("spawner_colour", colour.serialName());
			tag.putString("spawner_channel", key.channel().serialName());
			tag.putString("spawner_player", key.player());
			tag.putBoolean("spawner_close", closeWhenCut);
			cell.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		}
	}

	/** A block a player places on an empty spawner's cell takes it, either of the two; the other cell goes and one item drops. */
	@GameTest
	public void spawnerGivesWayToAPlacedBlock(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int x : new int[] {1, 6}) {
			wall(helper, x, 3, Blocks.STONE);
			useItem(helper, player, new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(x, 2, 3), Direction.NORTH);
			BlockPos top = new BlockPos(x, 2, 2);
			BlockPos bottom = new BlockPos(x, 1, 2);
			BlockPos taken = x == 1 ? top : bottom;
			// The player aims at the cell's plate.
			check(helper, useItem(helper, player, new ItemStack(Items.STONE), taken, Direction.NORTH).consumesAction(), "no stone on " + taken);
			helper.assertBlockPresent(Blocks.STONE, taken);
			helper.assertBlockPresent(Blocks.AIR, taken.equals(top) ? bottom : top);
			helper.assertItemEntityCountIs(PortalGun.PORTAL_SPAWNER, taken, 2.0, 1);
		}
		helper.succeed();
	}

	/** Breaking the top cell of an empty spawner or the bottom one takes both and drops one item. */
	@GameTest
	public void breakingEitherSpawnerCellDropsOneItem(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (int x : new int[] {1, 6}) {
			wall(helper, x, 3, Blocks.STONE);
			useItem(helper, player, new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(x, 2, 3), Direction.NORTH);
			BlockPos broken = new BlockPos(x, x == 1 ? 2 : 1, 2);
			helper.getLevel().destroyBlock(helper.absolutePos(broken), true, player);
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 2));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, 2));
			helper.assertItemEntityCountIs(PortalGun.PORTAL_SPAWNER, broken, 2.0, 1);
		}
		helper.succeed();
	}

	/** A floor spawner ends, with one item, when the block under either of its cells goes. */
	@GameTest
	public void floorSpawnerEndsWithItsSupport(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		// Toward +z: the top cell is the one at z = 4.
		player.setYRot(0.0F);
		for (int x : new int[] {1, 6}) {
			helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 1, 4), Blocks.STONE);
			useItem(helper, player, new ItemStack(PortalGun.PORTAL_SPAWNER), new BlockPos(x, 1, 3), Direction.UP);
			checkEmptySpawnerCell(helper, new BlockPos(x, 2, 3));
			checkEmptySpawnerCell(helper, new BlockPos(x, 2, 4));
			helper.setBlock(new BlockPos(x, 1, x == 1 ? 3 : 4), Blocks.GLASS);
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 3));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 4));
			helper.assertItemEntityCountIs(PortalGun.PORTAL_SPAWNER, new BlockPos(x, 2, 3), 2.0, 1);
		}
		helper.succeed();
	}

	/**
	 * Both cells of a spawner, and a portal with none of the spawner's keys, as a chunk saves them:
	 * the block entities read back in their place hold the same, and the spawner still opens.
	 */
	@GameTest(maxTicks = 40)
	public void spawnerCellsSurviveTheChunk(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "spawnerCellsSurviveTheChunk");
		ServerLevel level = helper.getLevel();
		spawner(helper, 1, key, PortalColour.ORANGE, false);
		for (int y = 1; y <= 2; y++) {
			BlockPos cell = new BlockPos(1, y, 2);
			PortalBlockEntity before = helper.getBlockEntity(cell, PortalBlockEntity.class);
			PortalBlockEntity after = reload(helper, before);
			check(helper, after != before && before.spawner().equals(after.spawner()), "the cell " + cell + " reads back " + after.spawner());
			check(helper, before.pair().equals(after.pair()), "pair " + after.pair());
			checkEmptySpawnerCell(helper, cell);
		}
		wall(helper, 6, 3, Blocks.STONE);
		PortalNetwork.Opened plain = open(helper, key, PortalColour.BLUE, new BlockPos(6, 2, 3), Direction.NORTH).orElseThrow();
		for (BlockPos cell : List.of(plain.first(), plain.second())) {
			PortalBlockEntity before = (PortalBlockEntity) level.getBlockEntity(cell);
			CompoundTag tag = before.saveWithFullMetadata(level.registryAccess());
			check(helper, tag.keySet().stream().noneMatch(name -> name.startsWith("spawner") || name.equals("powered")), "a plain portal saves " + tag);
			PortalBlockEntity after = reload(helper, before);
			check(helper, after.hasData() && after.spawner() == null && after.key().equals(key) && after.colour() == PortalColour.BLUE
					&& after.plane().equals(before.plane()) && before.pair().equals(after.pair()), "the portal reads back "
					+ after.saveWithFullMetadata(level.registryAccess()));
		}
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(3, () -> {
			PortalNetwork network = PortalNetwork.of(level);
			check(helper, network.mask(key) == 3, "with a signal: mask " + network.mask(key));
			check(helper, network.linkOf(plain.first()).map(PortalNetwork.Target::topCell).equals(Optional.of(helper.absolutePos(new BlockPos(1, 2, 2)))),
					"the plain portal links to " + network.linkOf(plain.first()));
			network.closeKey(level, key);
			helper.succeed();
		});
	}

	/** Saves {@code entity} as a chunk does and puts the one read back in its place. */
	private static PortalBlockEntity reload(GameTestHelper helper, PortalBlockEntity entity) {
		ServerLevel level = helper.getLevel();
		CompoundTag tag = entity.saveWithFullMetadata(level.registryAccess());
		level.setBlockEntity(BlockEntity.loadStatic(entity.getBlockPos(), entity.getBlockState(), tag, level.registryAccess()));
		return (PortalBlockEntity) level.getBlockEntity(entity.getBlockPos());
	}

	/** Uses {@code stack}, a spawner or any other item, on {@code face} of the block at {@code clicked}. */
	private static InteractionResult useItem(GameTestHelper helper, Player player, ItemStack stack, BlockPos clicked, Direction face) {
		BlockPos at = helper.absolutePos(clicked);
		return stack.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(Vec3.atCenterOf(at), face, at, false)));
	}

	private static void checkEmptySpawnerCell(GameTestHelper helper, BlockPos cell) {
		helper.assertBlockPresent(PortalGun.PORTAL, cell);
		helper.assertBlockProperty(cell, PortalBlock.OPEN, false);
		PortalBlockEntity entity = helper.getBlockEntity(cell, PortalBlockEntity.class);
		check(helper, entity.spawner() != null && !entity.hasData(), "the cell " + cell + " is no empty spawner");
	}

	/** A second block entity in the place of {@code entity}, read from {@code tag}. */
	private static PortalBlockEntity load(GameTestHelper helper, PortalBlockEntity entity, CompoundTag tag) {
		PortalBlockEntity read = new PortalBlockEntity(entity.getBlockPos(), entity.getBlockState());
		read.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return read;
	}

	/** A mock server player joins at the world origin, where the first ticks may not find a new entity yet: the test moves it into its own structure. */
	private static void standInside(GameTestHelper helper, ServerPlayer player) {
		player.snapTo(helper.absoluteVec(new Vec3(5.5, 2.0, 5.5)));
	}

	private static List<PortalProjectileEntity> shotsNear(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(PortalProjectileEntity.class, player.getBoundingBox().inflate(4.0));
	}

	/** What the receiver gets from a connection, without one. */
	private static ServerPlayNetworking.Context context(GameTestHelper helper, ServerPlayer player) {
		return new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return helper.getLevel().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receivers answer nothing
				return null;
			}
		};
	}

	/** A column of {@code block} at {@code (x, 1, z)} and {@code (x, 2, z)}. */
	private static void wall(GameTestHelper helper, int x, int z, Block block) {
		helper.setBlock(new BlockPos(x, 1, z), block);
		helper.setBlock(new BlockPos(x, 2, z), block);
	}

	private static Optional<PortalNetwork.Opened> open(GameTestHelper helper, ChannelKey key, PortalColour colour, BlockPos hit, Direction face) {
		return open(helper, key, colour, hit, face, 0.0F);
	}

	private static Optional<PortalNetwork.Opened> open(GameTestHelper helper, ChannelKey key, PortalColour colour, BlockPos hit, Direction face,
			float yaw) {
		return PortalNetwork.of(helper.getLevel()).open(helper.getLevel(), key, colour, helper.absolutePos(hit), face, yaw);
	}

	private static ItemStack craft(GameTestHelper helper, ItemStack gun, ItemStack extra) {
		CraftingInput input = CraftingInput.of(2, 1, List.of(gun, extra));
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static void checkGun(GameTestHelper helper, ItemStack stack, PortalChannel channel, GunRule.Single single, PortalColour last,
			String what) {
		check(helper, stack.is(PortalGun.PORTAL_GUN), what + " gave " + stack);
		check(helper, PortalGunItem.channel(stack) == channel, what + ": channel " + PortalGunItem.channel(stack));
		check(helper, PortalGunItem.single(stack) == single, what + ": single " + PortalGunItem.single(stack));
		check(helper, PortalGunItem.last(stack) == last, what + ": last colour " + PortalGunItem.last(stack));
	}

	/** The single gun of {@code colour}, as the furnace makes it. */
	private static ItemStack single(PortalColour colour) {
		ItemStack stack = new ItemStack(PortalGun.PORTAL_GUN);
		stack.set(PortalGun.SINGLE, GunRule.Single.of(colour));
		stack.set(PortalGun.LAST, colour);
		return stack;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
