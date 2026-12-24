package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.FaceDeviceBlock;
import com.goodoldtimes.portalgun.GrabHolding;
import com.goodoldtimes.portalgun.GrabbedBlockEntity;
import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.goodoldtimes.portalgun.PelletEntity;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunActions;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.PortalGunEnergy;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalGunGear;
import com.goodoldtimes.portalgun.PortalGunGrab;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.PortalGunSounds;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.PortalProjectileEntity;
import com.goodoldtimes.portalgun.RadioEntity;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.MoonRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the grab key, the grabbed block and the moon portal. */
public class PortalGunGrabGameTests {
	private static final List<SoundEvent> GRAB_SOUNDS = List.of(PortalGunSounds.GRAB_START, PortalGunSounds.GRAB_STOP, PortalGunSounds.GRAB_FAIL);

	/** A lifted block leaves its cell at once and is a block again on the floor below, with no item. */
	@GameTest(maxTicks = 60)
	public void grabbedBlockFallsAndBecomesABlockAgain(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 5, 3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 5, 3)));
		helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 5, 3));
		check(helper, grabbed.state().is(Blocks.GOLD_BLOCK), "it carries " + grabbed.state());
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3));
			check(helper, grabbed.isRemoved(), "the entity is still there");
			check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
		});
	}

	/** A chest holding a stack, turned to the side, lands with both and nothing is spilled on the way. */
	@GameTest(maxTicks = 60)
	public void grabbedChestKeepsItsContents(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		BlockPos start = new BlockPos(3, 4, 3);
		helper.setBlock(start, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
		Direction facing = helper.getBlockState(start).getValue(ChestBlock.FACING);
		helper.getBlockEntity(start, ChestBlockEntity.class).setItem(4, new ItemStack(Items.DIAMOND, 7));
		GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(start));
		check(helper, items(helper).isEmpty(), "the chest spilled when lifted: " + items(helper));
		helper.succeedWhen(() -> {
			BlockPos landed = new BlockPos(3, 2, 3);
			helper.assertBlockPresent(Blocks.CHEST, landed);
			ItemStack stack = helper.getBlockEntity(landed, ChestBlockEntity.class).getItem(4);
			check(helper, stack.is(Items.DIAMOND) && stack.getCount() == 7, "the chest holds " + stack);
			check(helper, helper.getBlockState(landed).getValue(ChestBlock.FACING) == facing, "the chest turned");
			check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
		});
	}

	/** A flower that comes down on stone cannot stay there: one item, no flower. */
	@GameTest(maxTicks = 60)
	public void grabbedBlockThatCannotBePlacedDropsItsItem(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.DIRT);
		helper.setBlock(new BlockPos(3, 3, 3), Blocks.POPPY);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 3, 3)));
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
		helper.succeedWhen(() -> {
			check(helper, grabbed.isRemoved(), "the entity is still there");
			List<ItemEntity> items = items(helper);
			check(helper, items.size() == 1 && items.get(0).getItem().is(Items.POPPY) && items.get(0).getItem().getCount() == 1, "items " + items);
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
		});
	}

	/**
	 * Above the top of the world nothing can be placed: a chest that meets something there drops its item
	 * and its contents beside it.
	 */
	@GameTest(maxTicks = 40)
	public void refusedLandingLosesNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = new BlockPos(3, 3, 3);
		helper.setBlock(start, Blocks.CHEST);
		helper.getBlockEntity(start, ChestBlockEntity.class).setItem(4, new ItemStack(Items.DIAMOND, 7));
		GrabbedBlockEntity chest = GrabbedBlockEntity.lift(level, helper.absolutePos(start));
		Vec3 above = helper.absoluteVec(new Vec3(3.5, 0.0, 3.5)).with(Direction.Axis.Y, level.getMaxY() + 4.0);
		// What it meets: another block out of its place, held still.
		helper.setBlock(start, Blocks.STONE);
		GrabbedBlockEntity below = GrabbedBlockEntity.lift(level, helper.absolutePos(start));
		below.setPulled(true);
		below.setPos(above.subtract(0.0, 1.0, 0.0));
		chest.setPos(above);
		AABB around = new AABB(above, above).inflate(6.0);
		helper.succeedWhen(() -> {
			check(helper, chest.isRemoved(), "the chest still flies");
			List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, around);
			int chests = items.stream().filter(item -> item.getItem().is(Items.CHEST)).mapToInt(item -> item.getItem().getCount()).sum();
			int diamonds = items.stream().filter(item -> item.getItem().is(Items.DIAMOND)).mapToInt(item -> item.getItem().getCount()).sum();
			check(helper, chests == 1 && diamonds == 7, "items " + items);
			items.forEach(Entity::discard);
			below.discard();
		});
	}

	/** A block that comes down into a cell with a block that does not stop it takes its place, and that one drops. */
	@GameTest(maxTicks = 60)
	public void grabbedBlockReplacesWhatWasThere(GameTestHelper helper) {
		floor(helper, Blocks.GRASS_BLOCK);
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.POPPY);
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 4, 3)));
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3));
			List<ItemEntity> items = items(helper);
			check(helper, items.size() == 1 && items.get(0).getItem().is(Items.POPPY), "items " + items);
		});
	}

	/** At two blocks a tick it stays in the cell against the face of the wall it meets. */
	@GameTest(maxTicks = 20)
	public void fastGrabbedBlockStopsAtTheFaceItHits(GameTestHelper helper) {
		helper.setBlock(new BlockPos(6, 3, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(2, 3, 3), Blocks.GOLD_BLOCK);
		BlockPos wall = helper.absolutePos(new BlockPos(6, 3, 3));
		BlockPos start = helper.absolutePos(new BlockPos(2, 3, 3));
		GrabbedBlockEntity.lift(helper.getLevel(), start)
				.setDeltaMovement((wall.getX() - start.getX()) / 2.0, 0.0, (wall.getZ() - start.getZ()) / 2.0);
		helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(5, 3, 3)));
	}

	/** A waterlogged slab leaves its water behind, is carried dry and is waterlogged again when it lands in water. */
	@GameTest(maxTicks = 60)
	public void waterloggedBlockLeavesTheWaterAndTakesItAgain(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		BlockPos landing = new BlockPos(3, 2, 3);
		BlockPos start = new BlockPos(3, 5, 3);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(landing.relative(side), Blocks.STONE);
			helper.setBlock(start.relative(side), Blocks.STONE);
		}
		helper.setBlock(start.below(), Blocks.STONE);
		helper.setBlock(start, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(start));
		helper.assertBlockPresent(Blocks.WATER, start);
		check(helper, !grabbed.state().getValue(SlabBlock.WATERLOGGED), "it carries the water");
		helper.setBlock(start, Blocks.AIR);
		helper.setBlock(start.below(), Blocks.AIR);
		helper.setBlock(landing, Blocks.WATER);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.STONE_SLAB, landing);
			check(helper, helper.getBlockState(landing).getValue(SlabBlock.WATERLOGGED), "the slab landed dry");
		});
	}

	/** In a cell a piston is moving it stays an entity; once the cell is free it becomes a block there. */
	@GameTest(maxTicks = 60)
	public void cellMovedByAPistonDoesNotStopIt(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		BlockPos cell = new BlockPos(3, 2, 3);
		helper.setBlock(cell, Blocks.MOVING_PISTON);
		helper.setBlock(cell.above(2), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(cell.above(2)));
		helper.runAfterDelay(20, () -> {
			helper.assertBlockPresent(Blocks.MOVING_PISTON, cell);
			check(helper, !grabbed.isRemoved() && grabbed.blockPosition().equals(helper.absolutePos(cell)), "it is at " + grabbed.position());
			helper.setBlock(cell, Blocks.AIR);
			helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.GOLD_BLOCK, cell));
		});
	}

	/** Pulled, it neither falls nor becomes a block; let go, it does both. */
	@GameTest(maxTicks = 60)
	public void pulledBlockOnlyMovesWithItsSpeed(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 4, 3)));
		grabbed.setPulled(true);
		double height = grabbed.getY();
		helper.runAfterDelay(10, () -> {
			check(helper, grabbed.isPulled() && !grabbed.isRemoved() && grabbed.getY() == height, "pulled, it is at " + grabbed.position());
			grabbed.setPulled(false);
			helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3)));
		});
	}

	/**
	 * An indicator, a launch plate and a chest with a stack each leave their cell without an item and are
	 * carried once; the plate's other half goes with it. The key lifts none of the three: this is the
	 * lift itself.
	 */
	@GameTest(maxTicks = 40)
	public void liftedDevicesLeaveNoItemBehind(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		BlockPos indicator = new BlockPos(1, 2, 1);
		helper.setBlock(indicator.north(), Blocks.STONE);
		use(helper, new ItemStack(PortalGunFixtures.SIGNAL_INDICATOR_ITEM), indicator.north(), Direction.SOUTH);
		BlockPos plate = new BlockPos(4, 4, 5);
		helper.setBlock(plate.south(), Blocks.STONE);
		helper.setBlock(plate.south().below(), Blocks.STONE);
		use(helper, new ItemStack(PortalGunFixtures.LAUNCH_PLATE_ITEM), plate.south(), Direction.NORTH);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, plate.below());
		BlockPos chest = new BlockPos(6, 3, 2);
		helper.setBlock(chest, Blocks.CHEST);
		helper.getBlockEntity(chest, ChestBlockEntity.class).setItem(4, new ItemStack(Items.DIAMOND, 7));
		List<GrabbedBlockEntity> lifted = new ArrayList<>();
		for (BlockPos cell : List.of(indicator, plate, chest)) {
			Block block = helper.getBlockState(cell).getBlock();
			check(helper, !block.defaultBlockState().isAir(), "nothing was placed at " + cell);
			GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(cell));
			grabbed.setPulled(true);
			check(helper, grabbed.state().is(block), "it carries " + grabbed.state() + ", not " + block);
			lifted.add(grabbed);
		}
		helper.runAfterDelay(5, () -> {
			for (BlockPos cell : List.of(indicator, plate, plate.below(), chest)) {
				helper.assertBlockPresent(Blocks.AIR, cell);
			}
			check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
			check(helper, helper.getLevel().getEntitiesOfClass(GrabbedBlockEntity.class, inside(helper)).size() == 3, "not carried once each");
			lifted.forEach(Entity::discard);
			helper.succeed();
		});
	}

	/** A lever lifted from a block switches off the lamp on the block's other side: the neighbours are told. */
	@GameTest(maxTicks = 40)
	public void liftedLeverStopsPowering(GameTestHelper helper) {
		BlockPos stone = new BlockPos(3, 3, 3);
		helper.setBlock(stone, Blocks.STONE);
		helper.setBlock(stone.below(), Blocks.REDSTONE_LAMP);
		helper.setBlock(stone.above(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		helper.pullLever(stone.above());
		check(helper, helper.getBlockState(stone.below()).getValue(RedstoneLampBlock.LIT), "the lever did not light the lamp");
		GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(stone.above())).discard();
		helper.succeedWhen(() -> check(helper, !helper.getBlockState(stone.below()).getValue(RedstoneLampBlock.LIT), "the lamp is still lit"));
	}

	/** A use of {@code stack} by a survival player on {@code face} of the block at {@code clicked}. */
	private static void use(GameTestHelper helper, ItemStack stack, BlockPos clicked, Direction face) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(clicked);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
	}

	/** The entity's own save and load keep the block's state and the contents; a plain block saves no block entity. */
	@GameTest
	public void grabbedBlockDataSurvivesSaving(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = new BlockPos(3, 3, 3);
		helper.setBlock(start, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
		helper.getBlockEntity(start, ChestBlockEntity.class).setItem(0, new ItemStack(Items.EMERALD, 3));
		GrabbedBlockEntity chest = GrabbedBlockEntity.lift(level, helper.absolutePos(start));
		CompoundTag saved = save(level, chest);
		check(helper, saved.contains("state") && saved.toString().contains("minecraft:emerald"), "saved " + saved);
		check(helper, saved.contains("block_entity"), "saved " + saved);
		GrabbedBlockEntity loaded = new GrabbedBlockEntity(PortalGunGrab.GRABBED_BLOCK, level);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		check(helper, loaded.state() == chest.state(), "loaded " + loaded.state());
		check(helper, save(level, loaded).equals(saved), "saved again " + save(level, loaded) + ", not " + saved);
		chest.discard();

		helper.setBlock(start, Blocks.STONE);
		GrabbedBlockEntity stone = GrabbedBlockEntity.lift(level, helper.absolutePos(start));
		check(helper, !save(level, stone).contains("block_entity"), "a stone saved a block entity");
		stone.discard();
		helper.succeed();
	}

	/**
	 * A block flying in front of a player with the gun is caught by the key, floats to the point three
	 * blocks along the look, follows a turn and falls when the key lets it go.
	 */
	@GameTest(maxTicks = 100)
	public void grabKeyCatchesAFlyingBlockAndHoldsItInFront(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		check(helper, GrabHolding.holderOf(grabbed) == player && GrabHolding.isHeld(grabbed), "not held");
		helper.runAfterDelay(10, () -> guarded(helper, player, () -> {
			check(helper, farFromHoldPoint(player, grabbed) < 0.5, "held at " + centre(grabbed) + ", " + farFromHoldPoint(player, grabbed) + " off");
			player.setXRot(-20.0F);
			helper.runAfterDelay(10, () -> guarded(helper, player, () -> {
				check(helper, farFromHoldPoint(player, grabbed) < 0.5, "after the turn " + farFromHoldPoint(player, grabbed) + " off");
				toggle(helper, player);
				check(helper, !GrabHolding.isHeld(grabbed), "still held after the second press");
				remove(helper, player);
				helper.succeedWhen(() -> {
					check(helper, grabbed.isRemoved(), "it did not land");
					check(helper, blocks(helper, Blocks.GOLD_BLOCK) == 1, "gold blocks " + blocks(helper, Blocks.GOLD_BLOCK));
				});
			}));
		}));
	}

	/** Farther than three blocks from its place, what is held jumps to the eyes of its holder and goes on from there. */
	@GameTest(maxTicks = 40)
	public void heldBlockFarAwayJumpsToThePlayer(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		Vec3 away = player.getLookAngle().scale(-3.0);
		grabbed.setPos(grabbed.position().add(away.x, 2.0, away.z));
		helper.runAfterDelay(10, () -> guarded(helper, player, () -> {
			check(helper, GrabHolding.isHeld(grabbed) && farFromHoldPoint(player, grabbed) < 0.5, farFromHoldPoint(player, grabbed) + " off");
			grabbed.discard();
			remove(helper, player);
			helper.succeed();
		}));
	}

	/** With the options of the pack a stone stays where it is, and the key only plays its failure sound. */
	@GameTest
	public void packOptionsRefuseAStoneBlock(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		BlockPos stone = inFront(helper, player, Blocks.STONE);
		guarded(helper, player, () -> {
			List<SoundEvent> sounds = heard(player, () -> toggle(helper, player));
			check(helper, GrabHolding.heldBy(player) == null, "holds " + GrabHolding.heldBy(player));
			check(helper, helper.getLevel().getBlockState(stone).is(Blocks.STONE), "the stone left");
			check(helper, sounds.equals(List.of(PortalGunSounds.GRAB_FAIL)), "sounds " + sounds);
		});
		remove(helper, player);
		helper.succeed();
	}

	/**
	 * With the whitelist off the key lifts a stone into the player's hold, but neither a block of this
	 * mod nor bedrock nor a stone named by the list, and nothing without the gun.
	 */
	@GameTest
	public void withTheWhitelistOffAStoneBlockIsLifted(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		GrabHolding.Options anyBlock = new GrabHolding.Options(0, false, Set.of());
		guarded(helper, player, () -> {
			check(helper, !lifts(helper, player, Blocks.BEDROCK, anyBlock), "bedrock was lifted");
			check(helper, !lifts(helper, player, PortalGunFixtures.DISSOLVING_FIELD_EMITTER, anyBlock), "a block of this mod was lifted");
			check(helper, !lifts(helper, player, Blocks.STONE, new GrabHolding.Options(0, false, Set.of("minecraft:stone"))), "a listed stone was lifted");
			ItemStack gun = player.getMainHandItem();
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			check(helper, !lifts(helper, player, Blocks.STONE, anyBlock), "a stone was lifted without the gun");
			player.setItemInHand(InteractionHand.MAIN_HAND, gun);
			check(helper, lifts(helper, player, Blocks.GLASS, anyBlock), "glass was not lifted");
			check(helper, lifts(helper, player, Blocks.STONE, anyBlock), "the stone was not lifted");
		});
		remove(helper, player);
		helper.succeed();
	}

	/**
	 * The key takes no block its player could not break: none in adventure mode, none where the player
	 * may not interact, and no command block without the rights to it. Each refusal has the failure sound.
	 */
	@GameTest
	public void liftingAsksTheGameForPermission(GameTestHelper helper) {
		GrabHolding.Options anyBlock = new GrabHolding.Options(0, false, Set.of());
		ServerPlayer witness = holder(helper);
		// Behind the others, out of their sight.
		witness.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 0.2)));
		List<SoundEvent> sounds = listen(witness);
		guarded(helper, witness, () -> {
			checkRefused(helper, stranger(helper, GameType.ADVENTURE, true), Blocks.STONE, anyBlock, sounds);
			checkRefused(helper, stranger(helper, GameType.SURVIVAL, false), Blocks.STONE, anyBlock, sounds);
			checkRefused(helper, stranger(helper, GameType.SURVIVAL, true), Blocks.COMMAND_BLOCK, anyBlock, sounds);
			check(helper, lifts(helper, stranger(helper, GameType.SURVIVAL, true), Blocks.STONE, anyBlock), "a survival player lifted no stone");
		});
		remove(helper, witness);
		helper.succeed();
	}

	private static void checkRefused(GameTestHelper helper, ServerPlayer player, Block block, GrabHolding.Options options, List<SoundEvent> sounds) {
		sounds.clear();
		check(helper, !lifts(helper, player, block, options), player.gameMode() + " lifted " + block);
		check(helper, sounds.equals(List.of(PortalGunSounds.GRAB_FAIL)), player.gameMode() + " and " + block + ": sounds " + sounds);
	}

	/** A player out of the server's list, in {@code mode}, with a gun and the sight of {@link #holder}. */
	private static ServerPlayer stranger(GameTestHelper helper, GameType mode, boolean mayInteract) {
		return stranger(helper, mode, mayInteract, "stranger");
	}

	private static ServerPlayer stranger(GameTestHelper helper, GameType mode, boolean mayInteract, String name) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), name), ClientInformation.createDefault()) {
			@Override
			public GameType gameMode() {
				return mode;
			}

			@Override
			public boolean mayInteract(ServerLevel where, BlockPos pos) {
				return mayInteract;
			}
		};
		mode.updatePlayerAbilities(player.getAbilities());
		// A connection that sends nowhere.
		listen(player);
		equip(helper, player);
		return player;
	}

	/** The gun out of the main hand lets go without a sound at the end of the tick. */
	@GameTest
	public void losingTheGunReleases(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		guarded(helper, player, () -> check(helper, GrabHolding.isHeld(grabbed), "not held"));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		List<SoundEvent> sounds = listen(player);
		helper.runAfterDelay(2, () -> guarded(helper, player, () -> {
			check(helper, !GrabHolding.isHeld(grabbed), "still held without the gun");
			check(helper, sounds.isEmpty(), "sounds " + sounds);
			grabbed.discard();
			remove(helper, player);
			helper.succeed();
		}));
	}

	/** What is held vanishing lets go with the stop sound, with the gun in hand. */
	@GameTest
	public void heldBlockGoneReleasesWithTheStopSound(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		List<SoundEvent> sounds = listen(player);
		grabbed.discard();
		helper.runAfterDelay(2, () -> guarded(helper, player, () -> {
			check(helper, GrabHolding.heldBy(player) == null, "still held");
			check(helper, sounds.equals(List.of(PortalGunSounds.GRAB_STOP)), "sounds " + sounds);
			remove(helper, player);
			helper.succeed();
		}));
	}

	/** A block the player starts to ride is let go with the stop sound; a player who dies lets go in silence. */
	@GameTest
	public void ridingReleasesWithTheStopSoundAndDeathWithout(GameTestHelper helper) {
		ServerPlayer rider = holder(helper);
		GrabbedBlockEntity ridden = flying(helper, rider);
		toggle(helper, rider);
		List<SoundEvent> sounds = listen(rider);
		rider.startRiding(ridden, true, false);
		helper.runAfterDelay(2, () -> guarded(helper, rider, () -> {
			check(helper, GrabHolding.heldBy(rider) == null, "a player holds what it rides");
			check(helper, sounds.equals(List.of(PortalGunSounds.GRAB_STOP)), "sounds when riding " + sounds);
			rider.stopRiding();
			ridden.discard();
			rider.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 1.5)));
			look(helper, rider);
			GrabbedBlockEntity grabbed = flying(helper, rider);
			toggle(helper, rider);
			check(helper, GrabHolding.isHeld(grabbed), "not caught the second time");
			sounds.clear();
			rider.setHealth(0.0F);
			helper.runAfterDelay(2, () -> guarded(helper, rider, () -> {
				check(helper, !GrabHolding.isHeld(grabbed), "a dead player still holds");
				check(helper, !sounds.contains(PortalGunSounds.GRAB_STOP), "sounds when dying " + sounds);
				grabbed.discard();
				remove(helper, rider);
				helper.succeed();
			}));
		}));
	}

	/** A held block saved in mid-flight and loaded again is held by nobody: it falls and lands. */
	@GameTest(maxTicks = 60)
	public void heldBlockLoadedAgainFallsAndLands(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper, Blocks.STONE);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		helper.runAfterDelay(5, () -> guarded(helper, player, () -> {
			check(helper, GrabHolding.isHeld(grabbed), "not held");
			CompoundTag saved = save(level, grabbed);
			grabbed.discard();
			remove(helper, player);
			GrabbedBlockEntity loaded = new GrabbedBlockEntity(PortalGunGrab.GRABBED_BLOCK, level);
			loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
			check(helper, level.addFreshEntity(loaded) && !GrabHolding.isHeld(loaded), "the loaded one is held or was refused");
			helper.succeedWhen(() -> {
				check(helper, loaded.isRemoved() && blocks(helper, Blocks.GOLD_BLOCK) == 1, "gold blocks " + blocks(helper, Blocks.GOLD_BLOCK));
				check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
			});
		}));
	}

	/** A player who disconnects lets go at once, and the block falls and lands. */
	@GameTest(maxTicks = 60)
	public void disconnectingReleases(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		guarded(helper, player, () -> check(helper, GrabHolding.isHeld(grabbed), "not held"));
		// The event the game fires when a connection closes; the mock player has none that could.
		ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(player.connection, helper.getLevel().getServer());
		boolean held = GrabHolding.isHeld(grabbed);
		remove(helper, player);
		check(helper, !held, "still held by who left");
		helper.succeedWhen(() -> check(helper, grabbed.isRemoved() && blocks(helper, Blocks.GOLD_BLOCK) == 1, "it did not land"));
	}

	/** A player who goes to another dimension lets go without a sound, and the block stays and lands. */
	@GameTest(maxTicks = 60)
	public void changingDimensionReleases(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		toggle(helper, player);
		List<SoundEvent> sounds = listen(player);
		guarded(helper, player, () -> {
			check(helper, GrabHolding.isHeld(grabbed), "not held");
			ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
			player.teleportTo(nether, 0.5, 100.0, 0.5, Set.of(), 0.0F, 0.0F, false);
			check(helper, player.level() == nether, "the player is in " + player.level());
		});
		helper.runAfterDelay(2, () -> {
			boolean held = GrabHolding.isHeld(grabbed);
			remove(helper, player);
			check(helper, !held, "still held from another dimension");
			check(helper, sounds.isEmpty(), "sounds " + sounds);
			helper.succeedWhen(() -> check(helper, grabbed.isRemoved() && blocks(helper, Blocks.GOLD_BLOCK) == 1, "it did not land"));
		});
	}

	/** The drop byte lets go and catches nothing; an unknown byte does nothing. */
	@GameTest
	public void dropByteOnlyLetsGo(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		guarded(helper, player, () -> {
			send(helper, player, GrabHolding.GrabPayload.DROP);
			check(helper, !GrabHolding.isHeld(grabbed), "the drop byte caught the block");
			toggle(helper, player);
			send(helper, player, (byte) 7);
			check(helper, GrabHolding.isHeld(grabbed), "byte 7 let go");
			List<SoundEvent> sounds = heard(player, () -> send(helper, player, GrabHolding.GrabPayload.DROP));
			check(helper, !GrabHolding.isHeld(grabbed), "the drop byte did not let go");
			check(helper, sounds.equals(List.of(PortalGunSounds.GRAB_STOP)), "sounds " + sounds);
		});
		grabbed.discard();
		remove(helper, player);
		helper.succeed();
	}

	/**
	 * Blue fire with a block held: 0.2 away from the player and 0.2 up are added to its speed, it is let
	 * go with the stop sound, no shot leaves and the gun keeps its last colour. A gun that only fires
	 * orange throws too.
	 */
	@GameTest
	public void blueFireThrowsTheHeldBlock(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		player.getMainHandItem().set(PortalGun.SINGLE, GunRule.Single.ORANGE);
		player.getMainHandItem().set(PortalGun.LAST, PortalColour.ORANGE);
		GrabbedBlockEntity grabbed = flying(helper, player);
		guarded(helper, player, () -> {
			toggle(helper, player);
			Vec3 before = grabbed.getDeltaMovement();
			Vec3 away = grabbed.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
			List<SoundEvent> sounds = heard(player, () -> fire(helper, player, PortalColour.BLUE));
			Vec3 gained = grabbed.getDeltaMovement().subtract(before);
			check(helper, gained.distanceTo(away.scale(0.2).add(0.0, 0.2, 0.0)) < 1.0E-9, "it gained " + gained + ", away is " + away);
			check(helper, !GrabHolding.isHeld(grabbed), "still held");
			checkNoShot(helper, player, sounds);
			check(helper, PortalGunItem.last(player.getMainHandItem()) == PortalColour.ORANGE, "the gun's last colour changed");
		});
		grabbed.discard();
		remove(helper, player);
		helper.succeed();
	}

	/** Orange fire with a block held lets it go as it moves, with the stop sound, and no shot leaves; the next one is a shot. */
	@GameTest
	public void orangeFireOnlyDropsIt(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity grabbed = flying(helper, player);
		guarded(helper, player, () -> {
			toggle(helper, player);
			Vec3 before = grabbed.getDeltaMovement();
			List<SoundEvent> sounds = heard(player, () -> fire(helper, player, PortalColour.ORANGE));
			check(helper, grabbed.getDeltaMovement().equals(before), "its speed went from " + before + " to " + grabbed.getDeltaMovement());
			check(helper, !GrabHolding.isHeld(grabbed), "still held");
			checkNoShot(helper, player, sounds);
			check(helper, PortalGunItem.last(player.getMainHandItem()) == PortalColour.BLUE, "the gun's last colour changed");
			fire(helper, player, PortalColour.ORANGE);
			List<PortalProjectileEntity> shots = shots(helper, player);
			shots.forEach(Entity::discard);
			check(helper, shots.size() == 1, "shots with nothing held " + shots.size());
		});
		grabbed.discard();
		remove(helper, player);
		helper.succeed();
	}

	/** The sun is half a turn from noon at midnight: the fraction the moon's rule reads is the original's. */
	@GameTest
	public void midnightSunAngleIsHalfATurn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		float[] angle = new float[1];
		atTime(level, ClockTimeMarkers.MIDNIGHT, () -> angle[0] = level.environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE));
		check(helper, Math.abs(angle[0] - 180.0F) < 0.1F, "the sun is at " + angle[0] + " at midnight");
		helper.succeed();
	}

	/**
	 * Blue fired straight up at midnight is a shot like any other and, when the countdown ends and not
	 * before, the blue portal of the pair is a moon portal the orange one is linked to.
	 */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void shotAtTheMoonOpensAMoonPortalAfterTheCountdown(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ServerPlayer player = moonShooter(helper, "moonCountdown");
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "moonCountdown");
		PortalNetwork.Opened orange = ground(helper, network, key, PortalColour.ORANGE);
		atTime(level, ClockTimeMarkers.MIDNIGHT, () -> fire(helper, player, PortalColour.BLUE));
		check(helper, shots(helper, player).size() == 1, "no shot left");
		helper.runAfterDelay(MoonRule.COUNTDOWN - 2, () -> {
			check(helper, network.mask(key) == PortalColour.ORANGE.bit(), "open before the countdown ended: mask " + network.mask(key));
			helper.runAfterDelay(4, () -> {
				int mask = network.mask(key);
				boolean linked = network.moonLinked(orange.first()) && network.moonLinked(orange.second());
				network.closeKey(level, key);
				check(helper, mask == 3 && linked, "mask " + mask + ", linked to the moon: " + linked);
				helper.succeed();
			});
		});
	}

	/** A second shot at the moon during the countdown does not restart it: the portal opens when the first one ends. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void secondShotDoesNotRestartTheCountdown(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ServerPlayer player = moonShooter(helper, "moonTwice");
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "moonTwice");
		ground(helper, network, key, PortalColour.ORANGE);
		atTime(level, ClockTimeMarkers.MIDNIGHT, () -> fire(helper, player, PortalColour.BLUE));
		int later = 20;
		helper.runAfterDelay(later, () -> {
			atTime(level, ClockTimeMarkers.MIDNIGHT, () -> fire(helper, player, PortalColour.BLUE));
			check(helper, shots(helper, player).size() >= 1, "no second shot left");
			helper.runAfterDelay(MoonRule.COUNTDOWN - later + 2, () -> {
				int mask = network.mask(key);
				network.closeKey(level, key);
				check(helper, mask == 3, "not open when the first countdown ended: mask " + mask);
				helper.succeed();
			});
		});
	}

	/** The gun's reset between the shot and the opening: no moon portal opens. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void resetDuringTheCountdownForgetsTheMoonPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ServerPlayer player = moonShooter(helper, "moonReset");
		atTime(level, ClockTimeMarkers.MIDNIGHT, () -> fire(helper, player, PortalColour.BLUE));
		PortalGunActions.reset(new PortalGunActions.ResetPayload(), context(helper, player));
		checkNothingOpens(helper, network, new ChannelKey(PortalChannel.SELF, "moonReset"));
	}

	/** A player who leaves before the countdown ends opens no moon portal. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void leavingDuringTheCountdownForgetsTheMoonPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = moonShooter(helper, "moonLeaver");
		atTime(level, ClockTimeMarkers.MIDNIGHT, () -> fire(helper, player, PortalColour.BLUE));
		PortalGunActions.onDisconnect(player.connection, level.getServer());
		checkNothingOpens(helper, PortalNetwork.of(level), new ChannelKey(PortalChannel.SELF, "moonLeaver"));
	}

	/** The same shot at noon is only a shot. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void daytimeShotOpensNoMoonPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = moonShooter(helper, "moonAtNoon");
		atTime(level, ClockTimeMarkers.NOON, () -> fire(helper, player, PortalColour.BLUE));
		checkNothingOpens(helper, PortalNetwork.of(level), new ChannelKey(PortalChannel.SELF, "moonAtNoon"));
	}

	/** Water between the eyes and the moon hides it. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void shotThroughWaterOpensNoMoonPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = moonShooter(helper, "moonUnderWater");
		BlockPos above = BlockPos.containing(player.getEyePosition()).above(2);
		level.setBlock(above, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
		atTime(level, ClockTimeMarkers.MIDNIGHT, () -> fire(helper, player, PortalColour.BLUE));
		level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		checkNothingOpens(helper, PortalNetwork.of(level), new ChannelKey(PortalChannel.SELF, "moonUnderWater"));
	}

	private static void checkNothingOpens(GameTestHelper helper, PortalNetwork network, ChannelKey key) {
		helper.runAfterDelay(MoonRule.COUNTDOWN + 5, () -> {
			int mask = network.mask(key);
			network.closeKey(helper.getLevel(), key);
			check(helper, mask == 0, "a portal opened: mask " + mask);
			helper.succeed();
		});
	}

	/**
	 * A moon portal takes the place of the pair's portal of its colour and links the other one: that
	 * one is marked so on its two cells, also for the client, and leads nowhere. A new portal of the
	 * moon portal's colour, or closing that colour, ends it.
	 */
	@GameTest
	public void moonPortalLinksTheOtherColour(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "moonPortalLinksTheOtherColour");
		PortalNetwork.Opened orange = ground(helper, network, key, PortalColour.ORANGE);
		PortalNetwork.Opened blue = wallPortal(helper, network, key, PortalColour.BLUE, new BlockPos(6, 3, 6));
		check(helper, network.linkOf(orange.first()).isPresent() && !network.moonLinked(orange.first()), "not linked to the blue portal");

		network.openMoon(level, key, PortalColour.BLUE);
		check(helper, level.getBlockState(blue.first()).isAir() && level.getBlockState(blue.second()).isAir(), "the blue portal stayed");
		check(helper, network.mask(key) == 3, "mask " + network.mask(key));
		for (BlockPos cell : List.of(orange.first(), orange.second())) {
			check(helper, network.moonLinked(cell) && network.linkOf(cell).isEmpty(), cell + " is not linked to the moon");
			PortalBlockEntity entity = (PortalBlockEntity) level.getBlockEntity(cell);
			check(helper, entity.linked() && entity.moonLink(), cell + " is not marked");
			CompoundTag tag = entity.getUpdateTag(level.registryAccess());
			PortalBlockEntity client = new PortalBlockEntity(cell, entity.getBlockState());
			client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
			check(helper, client.moonLink(), "the client does not know: " + tag);
		}

		blue = wallPortal(helper, network, key, PortalColour.BLUE, new BlockPos(6, 3, 6));
		check(helper, !network.moonLinked(orange.first()) && network.linkOf(orange.first()).isPresent(), "still linked to the moon");
		check(helper, !((PortalBlockEntity) level.getBlockEntity(orange.first())).moonLink(), "still marked");
		network.openMoon(level, key, PortalColour.BLUE);
		network.closeColour(level, key, PortalColour.BLUE);
		check(helper, network.mask(key) == PortalColour.ORANGE.bit() && !network.moonLinked(orange.first()), "the moon portal stayed");
		check(helper, !((PortalBlockEntity) level.getBlockEntity(orange.first())).linked(), "still marked linked");
		network.closeKey(level, key);
		helper.succeed();
	}

	/** Saved data with no {@code moon} field is of portals with cells; a moon portal comes back as one. */
	@GameTest
	public void networkSavedWithoutTheMoonFieldStillDecodes(GameTestHelper helper) throws Exception {
		String entry = "{channel:\"self\",player:\"old\",colour:\"blue\",cell:[I;1,2,3],top_cell:[I;1,3,3],set:2,type:3}";
		PortalNetwork old = PortalNetwork.TYPE.codec().parse(NbtOps.INSTANCE, TagParser.parseCompoundFully("{portals:[" + entry + "]}")).getOrThrow();
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "old");
		check(helper, old.mask(key) == PortalColour.BLUE.bit() && !old.moonLinked(new BlockPos(1, 2, 3)), "mask " + old.mask(key));

		PortalNetwork network = new PortalNetwork();
		network.openMoon(helper.getLevel(), key, PortalColour.ORANGE);
		PortalNetwork loaded = PortalNetwork.TYPE.codec().parse(NbtOps.INSTANCE,
				PortalNetwork.TYPE.codec().encodeStart(NbtOps.INSTANCE, network).getOrThrow()).getOrThrow();
		check(helper, loaded.mask(key) == PortalColour.ORANGE.bit(), "mask " + loaded.mask(key));
		check(helper, loaded.linkOf(BlockPos.ZERO).isEmpty() && !loaded.moonLinked(BlockPos.ZERO), "the moon portal has a cell");
		PortalNetwork.Opened blue = ground(helper, loaded, key, PortalColour.BLUE);
		check(helper, loaded.moonLinked(blue.first()), "a new portal does not link to the loaded one");
		loaded.closeKey(helper.getLevel(), key);
		helper.succeed();
	}

	/** Restoring brings back the moon portal and its link, and ends one that was not open then. */
	@GameTest
	public void snapshotAndRestoreKeepTheMoonLink(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = new PortalNetwork();
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "snapshotAndRestoreKeepTheMoonLink");
		PortalNetwork.Opened orange = ground(helper, network, key, PortalColour.ORANGE);
		PortalNetwork.Snapshot without = network.snapshot();
		network.openMoon(level, key, PortalColour.BLUE);
		PortalNetwork.Snapshot with = network.snapshot();

		network.restore(level, without);
		check(helper, network.mask(key) == PortalColour.ORANGE.bit() && !network.moonLinked(orange.first()), "a later moon portal stayed");
		network.restore(level, with);
		check(helper, network.mask(key) == 3 && network.moonLinked(orange.first()) && network.moonLinked(orange.second()), "mask " + network.mask(key));
		check(helper, ((PortalBlockEntity) level.getBlockEntity(orange.second())).moonLink(), "the cell is not marked");
		network.closeKey(level, key);
		network.restore(level, with);
		check(helper, network.moonLinked(orange.first()), "not linked after both had closed");
		network.closeKey(level, key);
		helper.succeed();
	}

	/**
	 * A chest in front of a moon-linked portal is lifted, once and with no item, by the pull; bedrock,
	 * water and a flower beside it stay.
	 */
	@GameTest(maxTicks = 1500)
	public void moonLinkedPortalLiftsABlockInFront(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonLifts");
		BlockPos chest = new BlockPos(3, 5, 4);
		helper.setBlock(chest, Blocks.CHEST);
		helper.setBlock(new BlockPos(5, 2, 4), Blocks.BEDROCK);
		helper.setBlock(new BlockPos(1, 1, 4), Blocks.GRASS_BLOCK);
		helper.setBlock(new BlockPos(1, 2, 4), Blocks.POPPY);
		whenLifted(helper, chest, grabbed -> {
			boolean pulled = grabbed.isPulled();
			network.closeKey(helper.getLevel(), key);
			grabbed.discard();
			check(helper, grabbed.state().is(Blocks.CHEST) && pulled, "it carries " + grabbed.state() + ", pulled " + pulled);
			helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(5, 2, 4));
			helper.assertBlockPresent(Blocks.POPPY, new BlockPos(1, 2, 4));
			check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
			helper.succeed();
		});
	}

	/**
	 * Cells whose chunk was not loaded when the moon portal opened were never told: loaded again with
	 * the data they had before, they take the network's word, pull and carry the link.
	 */
	@GameTest(maxTicks = 1500)
	public void cellsLoadedAfterTheMoonPortalOpenedPullToo(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "moonLoadedLater");
		PortalNetwork.Opened ground = ground(helper, network, key, PortalColour.ORANGE);
		List<BlockPos> cells = List.of(ground.first(), ground.second());
		List<CompoundTag> before = cells.stream()
				.map(cell -> helper.getLevel().getBlockEntity(cell).saveWithFullMetadata(helper.getLevel().registryAccess())).toList();
		network.openMoon(helper.getLevel(), key, PortalColour.BLUE);
		for (int i = 0; i < cells.size(); i++) {
			BlockPos cell = cells.get(i);
			PortalBlockEntity loaded = new PortalBlockEntity(cell, helper.getLevel().getBlockState(cell));
			loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), before.get(i)));
			helper.getLevel().setBlockEntity(loaded);
			check(helper, !loaded.moonLink(), "the data saved before has the moon link");
		}
		BlockPos chest = new BlockPos(3, 5, 4);
		helper.setBlock(chest, Blocks.CHEST);
		whenLifted(helper, chest, grabbed -> {
			boolean pulled = grabbed.isPulled();
			boolean linked = cells.stream()
					.allMatch(cell -> helper.getLevel().getBlockEntity(cell) instanceof PortalBlockEntity portal && portal.moonLink());
			network.closeKey(helper.getLevel(), key);
			grabbed.discard();
			check(helper, pulled && linked, "pulled " + pulled + ", cells linked " + linked);
			helper.succeed();
		});
	}

	/** A cow four blocks from the portal comes nearer by more than it could by itself. */
	@GameTest(maxTicks = 600)
	public void pulledCowMovesTowardThePortal(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonCow");
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(6, 2, 6));
		Vec3 centre = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 2, 4)));
		double start = cow.position().distanceTo(centre);
		helper.succeedWhen(() -> {
			check(helper, cow.position().distanceTo(centre) < start - 1.5, "the cow is at " + cow.position());
			network.closeKey(helper.getLevel(), key);
			cow.discard();
		});
	}

	/** Closing either portal, here the one on the moon, lets go: the block falls and is a block again. */
	@GameTest(maxTicks = 1500)
	public void closingThePortalLetsPulledBlocksLand(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonCloses");
		BlockPos gold = new BlockPos(3, 6, 4);
		helper.setBlock(gold, Blocks.GOLD_BLOCK);
		whenLifted(helper, gold, grabbed -> {
			network.closeColour(helper.getLevel(), key, PortalColour.BLUE);
			boolean pulled = grabbed.isPulled();
			network.closeKey(helper.getLevel(), key);
			check(helper, !pulled, "still pulled");
			helper.succeedWhen(() -> {
				check(helper, grabbed.isRemoved() && blocks(helper, Blocks.GOLD_BLOCK) == 1, "gold blocks " + blocks(helper, Blocks.GOLD_BLOCK));
				check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
			});
		});
	}

	/** A pulled block taken beyond 7.5 blocks of the cell is not let go: it stays pulled. */
	@GameTest(maxTicks = 1500)
	public void blockTakenBeyondTheRadiusStaysPulled(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonTooFar");
		BlockPos gold = new BlockPos(3, 6, 4);
		helper.setBlock(gold, Blocks.GOLD_BLOCK);
		whenLifted(helper, gold, grabbed -> {
			boolean pulled = grabbed.isPulled();
			grabbed.setPos(helper.absoluteVec(new Vec3(3.5, 2.5 + MoonRule.RADIUS + 2.0, 4.5)));
			helper.runAfterDelay(2, () -> {
				boolean after = grabbed.isPulled();
				network.closeKey(helper.getLevel(), key);
				grabbed.discard();
				check(helper, pulled && after, "pulled before " + pulled + ", after " + after);
				helper.succeed();
			});
		});
	}

	/**
	 * A portal on a wall pulls only what is on its side: the chest before it goes, and 100 ticks later the
	 * gold behind it is still there.
	 */
	@GameTest(maxTicks = 1600)
	public void blockBehindThePortalIsLeftAlone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "moonBehind");
		wallPortal(helper, network, key, PortalColour.ORANGE, new BlockPos(3, 3, 4));
		network.openMoon(level, key, PortalColour.BLUE);
		BlockPos front = new BlockPos(3, 3, 1);
		helper.setBlock(front, Blocks.CHEST);
		for (int x = 1; x < 6; x++) {
			helper.setBlock(new BlockPos(x, 5, 5), Blocks.GOLD_BLOCK);
		}
		whenLifted(helper, front, grabbed -> helper.runAfterDelay(100, () -> {
			network.closeKey(level, key);
			grabbed.discard();
			check(helper, blocks(helper, Blocks.GOLD_BLOCK) == 5, "gold blocks " + blocks(helper, Blocks.GOLD_BLOCK));
			helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 3, 4));
			helper.succeed();
		}));
	}

	/** A vent the pull takes gives no item, and its cube goes with it. */
	@GameTest(maxTicks = 1500)
	public void pulledVentGivesNoItemAndItsCubesGo(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		BlockPos vent = new BlockPos(3, 5, 4);
		helper.setBlock(vent.above(), Blocks.BEDROCK);
		use(helper, new ItemStack(PortalGunCubes.WEIGHT_CUBE_VENT), vent.above(), Direction.DOWN);
		helper.assertBlockPresent(PortalGunCubes.CUBE_VENT, vent);
		helper.runAfterDelay(5, () -> {
			check(helper, cubes(helper) == 1, "the vent holds " + cubes(helper) + " cubes");
			ChannelKey key = moonLinkedGround(helper, network, "moonVent");
			whenLifted(helper, vent, grabbed -> helper.runAfterDelay(3, () -> {
				network.closeKey(helper.getLevel(), key);
				grabbed.discard();
				check(helper, cubes(helper) == 0, "cubes left: " + cubes(helper));
				check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
				helper.succeed();
			}));
		});
	}

	/** A launcher the pull takes and lets go stands again with the data it had, and no item is left. */
	@GameTest(maxTicks = 1500)
	public void pulledLauncherComesBackWhole(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = moonLinkedGround(helper, network, "moonLauncher");
		BlockPos at = new BlockPos(5, 2, 4);
		helper.setBlock(at, PortalGunEnergy.PELLET_LAUNCHER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.UP));
		CompoundTag before = data(helper, at);
		before.putInt("release_timer", 1234567);
		level.getBlockEntity(helper.absolutePos(at)).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), before));
		whenLifted(helper, at, grabbed -> {
			CompoundTag carried = save(level, grabbed);
			network.closeKey(level, key);
			check(helper, carried.toString().contains("release_timer"), "it carries " + carried);
			helper.succeedWhen(() -> {
				check(helper, grabbed.isRemoved(), "it did not land");
				List<BlockPos> found = new ArrayList<>();
				helper.forEveryBlockInStructure(pos -> {
					if (helper.getBlockState(pos).is(PortalGunEnergy.PELLET_LAUNCHER)) {
						found.add(pos.immutable());
					}
				});
				check(helper, found.size() == 1 && data(helper, found.getFirst()).getIntOr("release_timer", 0) > 1000000, "launchers at " + found);
				check(helper, items(helper).isEmpty(), "items dropped: " + items(helper));
			});
		});
	}

	/** The barriers and command blocks next to the portal, which no player can break, all leave their cells. */
	@GameTest(maxTicks = 1500)
	public void barrierAndCommandBlockAreLifted(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonBarrier");
		// The nearest cells are met by the rays of many picks.
		List<BlockPos> barriers = List.of(new BlockPos(3, 3, 4), new BlockPos(4, 3, 4), new BlockPos(4, 2, 4));
		List<BlockPos> commands = List.of(new BlockPos(3, 3, 5), new BlockPos(4, 3, 5), new BlockPos(4, 2, 5));
		barriers.forEach(pos -> helper.setBlock(pos, Blocks.BARRIER));
		commands.forEach(pos -> helper.setBlock(pos, Blocks.COMMAND_BLOCK));
		helper.succeedWhen(() -> {
			barriers.forEach(pos -> helper.assertBlockNotPresent(Blocks.BARRIER, pos));
			commands.forEach(pos -> helper.assertBlockNotPresent(Blocks.COMMAND_BLOCK, pos));
			network.closeKey(helper.getLevel(), key);
			helper.getLevel().getEntitiesOfClass(GrabbedBlockEntity.class, inside(helper)).forEach(Entity::discard);
		});
	}

	/** An end portal frame, which no player can break, is lifted like any block, as in the original. */
	@GameTest(maxTicks = 1500)
	public void endPortalFrameIsLifted(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonFrame");
		BlockPos frame = new BlockPos(3, 4, 4);
		helper.setBlock(frame, Blocks.END_PORTAL_FRAME);
		whenLifted(helper, frame, grabbed -> {
			network.closeKey(helper.getLevel(), key);
			grabbed.discard();
			check(helper, grabbed.state().is(Blocks.END_PORTAL_FRAME), "it carries " + grabbed.state());
			helper.succeed();
		});
	}

	/** A cow two blocks from the portal is pulled in and is gone, with nothing dropped. */
	@GameTest(maxTicks = 800)
	public void cowReachingTheMoonPortalIsRemoved(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonCowIn");
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 2, 4));
		helper.succeedWhen(() -> {
			check(helper, cow.isRemoved(), "the cow is at " + cow.position());
			network.closeKey(helper.getLevel(), key);
			check(helper, !cow.isDeadOrDying() && items(helper).isEmpty(), "it died or dropped " + items(helper));
		});
	}

	/** A pellet that reaches the portal is gone and its launcher is not told: no refire delay starts. */
	@GameTest(maxTicks = 60)
	public void pelletReachingTheMoonPortalDoesNotRefireItsLauncher(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = moonLinkedGround(helper, network, "moonPellet");
		// Out of the pull: behind the floor.
		BlockPos launcher = new BlockPos(3, 0, 4);
		helper.setBlock(launcher, PortalGunEnergy.PELLET_LAUNCHER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.DOWN));
		PelletEntity pellet = PelletEntity.launch(level, helper.absolutePos(new BlockPos(3, 4, 4)), Direction.DOWN, helper.absolutePos(launcher));
		helper.succeedWhen(() -> {
			check(helper, pellet.isRemoved(), "the pellet is at " + pellet.position());
			network.closeKey(level, key);
			int refire = data(helper, launcher).getIntOr("release_timer", -1);
			check(helper, refire == 0 && pellet.bounces() == 0, "refire " + refire + ", bounces " + pellet.bounces());
		});
	}

	/** A pedestal standing in the portal and a block a player holds in it stay. */
	@GameTest(maxTicks = 60)
	public void pedestalAndHeldBlockStayInTheMoonPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity held = flying(helper, player);
		toggle(helper, player);
		ChannelKey key = moonLinkedGround(helper, network, "moonStay");
		GunPedestalEntity pedestal = helper.spawn(PortalGunGear.PEDESTAL, new Vec3(3.5, 2.0, 4.5));
		held.setPos(helper.absoluteVec(new Vec3(3.5, 2.1, 5.5)));
		helper.runAfterDelay(2, () -> {
			boolean stayed = !held.isRemoved() && GrabHolding.isHeld(held);
			held.discard();
			remove(helper, player);
			helper.runAfterDelay(30, () -> {
				network.closeKey(level, key);
				check(helper, stayed, "the held block went");
				check(helper, !pedestal.isRemoved(), "the pedestal went");
				pedestal.discard();
				helper.succeed();
			});
		});
	}

	/**
	 * The radio was a creature in 1.2.5, its position at its feet: one standing on a block beside the cell
	 * has its feet 0.92 from the cell's centre and its middle 1.05, and arrives; one on the floor across
	 * the cell has its feet 1.05 away and its middle 0.97, and stays. Neither is centred enough to pass.
	 */
	@GameTest(maxTicks = 20)
	public void radioIsMeasuredFromItsFeetByTheMoonPull(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "moonRadioFeet");
		PortalNetwork.Opened opened = ground(helper, network, key, PortalColour.ORANGE);
		check(helper, opened.first().equals(helper.absolutePos(new BlockPos(3, 2, 4))) && opened.second().equals(opened.first().south()),
				"the portal's cells are " + opened.first() + " and " + opened.second());
		network.openMoon(level, key, PortalColour.BLUE);
		helper.setBlock(new BlockPos(4, 2, 3), Blocks.STONE);
		RadioEntity raised = helper.spawn(PortalGunCubes.TEST_RADIO, new Vec3(4.05, 3.0, 3.95));
		RadioEntity onTheFloor = helper.spawn(PortalGunCubes.TEST_RADIO, new Vec3(2.85, 2.0, 3.85));
		helper.runAfterDelay(1, () -> {
			boolean raisedGone = raised.isRemoved();
			boolean floorStayed = !onTheFloor.isRemoved();
			network.closeKey(level, key);
			raised.discard();
			onTheFloor.discard();
			check(helper, raisedGone, "the radio whose feet are near the centre stayed at " + raised.position());
			check(helper, floorStayed, "the radio whose middle is near the centre went");
			helper.succeed();
		});
	}

	/** A player in the portal dies of the blow and is 400 blocks up, the fall distance far below zero. */
	@GameTest(maxTicks = 40)
	public void playerReachingItIsLiftedAndHurt(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonPlayer");
		ServerPlayer player = arriving(helper, 100);
		double height = player.getY();
		helper.runAfterDelay(3, () -> guarded(helper, player, () -> {
			int mask = network.mask(key);
			network.closeKey(helper.getLevel(), key);
			check(helper, player.isDeadOrDying(), "health " + player.getHealth());
			check(helper, Math.abs(player.getY() - height - MoonRule.PLAYER_LIFT) < 5.0, "from " + height + " to " + player.getY());
			check(helper, player.fallDistance < MoonRule.PLAYER_FALL_DISTANCE + 5.0, "fall distance " + player.fallDistance);
			check(helper, mask == 3, "the moon portal closed, with the respawn point far away: mask " + mask);
			remove(helper, player);
			helper.succeed();
		}));
	}

	/** A player nothing can hurt that much goes up with the one point of health left; the moon portal stays. */
	@GameTest(maxTicks = 40)
	public void protectedPlayerSurvivesTheMoonPortal(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonSurvivor");
		ServerPlayer player = arriving(helper, 0);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 4));
		double height = player.getY();
		helper.runAfterDelay(3, () -> guarded(helper, player, () -> {
			int mask = network.mask(key);
			network.closeKey(helper.getLevel(), key);
			check(helper, player.isAlive() && player.getHealth() == 1.0F, "health " + player.getHealth());
			check(helper, player.getY() > height + MoonRule.PLAYER_LIFT - 5.0, "at " + player.getY());
			check(helper, mask == 3, "mask " + mask);
			remove(helper, player);
			helper.succeed();
		}));
	}

	/** A creative player takes no damage, as in 1.2.5, and keeps the one point of health it was left with. */
	@GameTest(maxTicks = 40)
	public void creativePlayerIsLeftWithOneHealth(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonCreative");
		ServerPlayer player = arriving(helper, 0);
		player.getAbilities().invulnerable = true;
		double height = player.getY();
		helper.runAfterDelay(3, () -> guarded(helper, player, () -> {
			network.closeKey(helper.getLevel(), key);
			check(helper, player.isAlive() && player.getHealth() == 1.0F, "health " + player.getHealth());
			check(helper, player.getY() > height + MoonRule.PLAYER_LIFT - 5.0, "at " + player.getY());
			remove(helper, player);
			helper.succeed();
		}));
	}

	/**
	 * A player who dies of it and would come back within eight blocks of the portal closes the moon
	 * portal. The other one stays, unlinked.
	 */
	@GameTest(maxTicks = 40)
	public void moonPortalClosesWhenTheDeadPlayersRespawnPointIsBesideIt(GameTestHelper helper) {
		PortalNetwork network = PortalNetwork.of(helper.getLevel());
		ChannelKey key = moonLinkedGround(helper, network, "moonRespawn");
		ServerPlayer player = arriving(helper, 5);
		helper.runAfterDelay(3, () -> guarded(helper, player, () -> {
			int mask = network.mask(key);
			network.closeKey(helper.getLevel(), key);
			check(helper, player.isDeadOrDying(), "health " + player.getHealth());
			check(helper, mask == PortalColour.ORANGE.bit(), "mask " + mask);
			remove(helper, player);
			helper.succeed();
		}));
	}

	/** Without a respawn point of their own, the world's counts: within eight blocks it closes the moon portal too. */
	@GameTest(maxTicks = 40)
	public void moonPortalClosesWhenTheWorldsSpawnIsBesideIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = moonLinkedGround(helper, network, "moonWorldSpawn");
		ServerPlayer player = arriving(helper, 0);
		player.setRespawnPosition(null, false);
		LevelData.RespawnData before = level.getRespawnData();
		level.setRespawnData(LevelData.RespawnData.of(level.dimension(), helper.absolutePos(new BlockPos(3, 7, 4)), 0.0F, 0.0F));
		helper.runAfterDelay(3, () -> {
			level.setRespawnData(before);
			guarded(helper, player, () -> {
				int mask = network.mask(key);
				network.closeKey(level, key);
				check(helper, player.isDeadOrDying(), "health " + player.getHealth());
				check(helper, mask == PortalColour.ORANGE.bit(), "mask " + mask);
				remove(helper, player);
				helper.succeed();
			});
		});
	}

	/** A player damage can reach, in the portal of {@link #ground}, whose respawn point is {@code away} blocks above it. */
	private static ServerPlayer arriving(GameTestHelper helper, int away) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().invulnerable = false;
		// Nothing hurts a player whose client has not said it is ready.
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		BlockPos respawn = helper.absolutePos(new BlockPos(3, 2, 4)).above(away);
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(player.level().dimension(), respawn, 0.0F, 0.0F), true), false);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 4.5)));
		return player;
	}

	/** One item in all from a launch plate whose top cell is lifted alone and refused where it lands. */
	@GameTest(maxTicks = 60)
	public void topOfAPlateRefusedGivesOneItem(GameTestHelper helper) {
		BlockPos top = plate(helper);
		refusedHalfGivesOneItem(helper, top, PortalGunFixtures.LAUNCH_PLATE_ITEM);
	}

	/** The same for the other cell: the item came from the top one, which went when this one was lifted. */
	@GameTest(maxTicks = 60)
	public void bottomOfAPlateRefusedGivesOneItem(GameTestHelper helper) {
		BlockPos top = plate(helper);
		refusedHalfGivesOneItem(helper, top.below(), PortalGunFixtures.LAUNCH_PLATE_ITEM);
	}

	/** One item in all from a door whose upper half is lifted alone. */
	@GameTest(maxTicks = 60)
	public void upperHalfOfADoorRefusedGivesOneItem(GameTestHelper helper) {
		refusedHalfGivesOneItem(helper, door(helper).above(), Items.OAK_DOOR);
	}

	/** And from one whose lower half is. */
	@GameTest(maxTicks = 60)
	public void lowerHalfOfADoorRefusedGivesOneItem(GameTestHelper helper) {
		refusedHalfGivesOneItem(helper, door(helper), Items.OAK_DOOR);
	}

	/** A launch plate on a wall; returns its top cell. */
	private static BlockPos plate(GameTestHelper helper) {
		BlockPos cell = new BlockPos(4, 4, 4);
		helper.setBlock(cell.south(), Blocks.STONE);
		helper.setBlock(cell.south().below(), Blocks.STONE);
		use(helper, new ItemStack(PortalGunFixtures.LAUNCH_PLATE_ITEM), cell.south(), Direction.NORTH);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, cell);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, cell.below());
		CompoundTag data = data(helper, cell);
		check(helper, data.getBooleanOr("top", false) != data(helper, cell.below()).getBooleanOr("top", false), "two tops: " + data);
		return data.getBooleanOr("top", false) ? cell : cell.below();
	}

	/** A door on the floor; returns its lower half. */
	private static BlockPos door(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		BlockPos lower = new BlockPos(4, 2, 4);
		helper.setBlock(lower, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		helper.setBlock(lower.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		return lower;
	}

	/** Lifts the block at {@code half} alone and lets it meet something above the top of the world, where nothing can be placed. */
	private static void refusedHalfGivesOneItem(GameTestHelper helper, BlockPos half, Item item) {
		ServerLevel level = helper.getLevel();
		GrabbedBlockEntity lifted = GrabbedBlockEntity.lift(level, helper.absolutePos(half));
		lifted.setPulled(true);
		BlockPos stone = new BlockPos(1, 6, 1);
		helper.setBlock(stone, Blocks.STONE);
		GrabbedBlockEntity below = GrabbedBlockEntity.lift(level, helper.absolutePos(stone));
		below.setPulled(true);
		Vec3 above = helper.absoluteVec(new Vec3(3.5, 0.0, 3.5)).with(Direction.Axis.Y, level.getMaxY() + 4.0);
		below.setPos(above.subtract(0.0, 1.0, 0.0));
		lifted.setPos(above);
		// The other half has gone by now.
		helper.runAfterDelay(5, () -> {
			lifted.setPulled(false);
			helper.runAfterDelay(10, () -> {
				check(helper, lifted.isRemoved(), "it still flies");
				List<ItemEntity> items = new ArrayList<>(items(helper));
				items.addAll(level.getEntitiesOfClass(ItemEntity.class, new AABB(above, above).inflate(8.0)));
				int count = items.stream().filter(found -> found.getItem().is(item)).mapToInt(found -> found.getItem().getCount()).sum();
				items.forEach(Entity::discard);
				below.discard();
				check(helper, count == 1 && items.size() == 1, "items " + items);
				helper.succeed();
			});
		});
	}

	private static CompoundTag data(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getBlockEntity(helper.absolutePos(pos)).saveWithoutMetadata(helper.getLevel().registryAccess());
	}

	private static int cubes(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(CubeEntity.class, inside(helper)).size();
	}

	/** An orange portal on the floor, {@link #ground}, linked to a blue one on the moon. */
	private static ChannelKey moonLinkedGround(GameTestHelper helper, PortalNetwork network, String name) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, name);
		ground(helper, network, key, PortalColour.ORANGE);
		network.openMoon(helper.getLevel(), key, PortalColour.BLUE);
		return key;
	}

	/** Waits for the block at {@code pos} to leave its cell and gives, a tick later, the entity that carries it. */
	private static void whenLifted(GameTestHelper helper, BlockPos pos, Consumer<GrabbedBlockEntity> then) {
		Block block = helper.getBlockState(pos).getBlock();
		List<GrabbedBlockEntity> flying = new ArrayList<>();
		helper.startSequence().thenWaitUntil(() -> check(helper, !helper.getBlockState(pos).is(block), block + " is still in its cell"))
				.thenExecute(() -> {
					helper.getLevel().getEntitiesOfClass(GrabbedBlockEntity.class, inside(helper)).stream()
							.filter(grabbed -> grabbed.state().is(block)).forEach(flying::add);
					check(helper, flying.size() == 1, block + " left its cell, carried by " + flying);
					// Out of the sequence, so that what follows may start another.
					helper.runAfterDelay(1, () -> then.accept(flying.getFirst()));
				});
	}

	/** With the look on a pedestal neither colour leaves the gun; with the pedestal gone both do, and one out of reach does not matter. */
	@GameTest(maxTicks = 40)
	public void noShotWhileLookingAtAPedestal(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		ServerPlayer player = holder(helper);
		GunPedestalEntity pedestal = helper.spawn(PortalGunGear.PEDESTAL, new Vec3(3.5, 2.0, 3.5));
		Vec3 way = pedestal.getBoundingBox().getCenter().subtract(player.getEyePosition());
		player.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
		guarded(helper, player, () -> {
			fire(helper, player, PortalColour.BLUE);
			fire(helper, player, PortalColour.ORANGE);
			check(helper, shots(helper, player).isEmpty(), "a shot left with the look on the pedestal");
			check(helper, PortalGunItem.last(player.getMainHandItem()) == PortalColour.BLUE, "the gun's last colour changed");
			pedestal.setPos(pedestal.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(3.5)));
			fire(helper, player, PortalColour.ORANGE);
			List<PortalProjectileEntity> shots = shots(helper, player);
			shots.forEach(Entity::discard);
			check(helper, shots.size() == 1, "shots with the pedestal out of reach: " + shots.size());
		});
		pedestal.discard();
		remove(helper, player);
		helper.succeed();
	}

	/** A floor cell with a pedestal in its middle takes no portal, and takes one when the pedestal is gone. */
	@GameTest
	public void floorBesideAPedestalTakesNoPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "floorBesideAPedestalTakesNoPortal");
		floor(helper, Blocks.STONE);
		GunPedestalEntity pedestal = helper.spawn(PortalGunGear.PEDESTAL, new Vec3(3.5, 2.0, 4.5));
		BlockPos hit = helper.absolutePos(new BlockPos(3, 1, 4));
		check(helper, network.open(level, key, PortalColour.BLUE, hit, Direction.UP, 0.0F).isEmpty(), "a portal opened under the pedestal");
		pedestal.discard();
		check(helper, network.open(level, key, PortalColour.BLUE, hit, Direction.UP, 0.0F).isPresent(), "no portal without the pedestal");
		network.closeKey(level, key);
		helper.succeed();
	}

	/** A shot that flies into a dissolving field ends there: no portal on the wall behind. */
	@GameTest(maxTicks = 40)
	public void shotDiesInADissolvingField(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PortalNetwork network = PortalNetwork.of(level);
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "shotDiesInADissolvingField");
		for (int x = 2; x < 5; x++) {
			for (int y = 1; y < 5; y++) {
				helper.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
			}
		}
		BlockPos field = new BlockPos(3, 3, 3);
		// Not told to its neighbours: a lone cell of a field goes at the first change.
		level.setBlock(helper.absolutePos(field), PortalGunFixtures.DISSOLVING_FIELD.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		Vec3 from = helper.absoluteVec(new Vec3(3.5, 3.5, 1.5));
		Vec3 speed = helper.absoluteVec(new Vec3(3.5, 3.5, 2.5)).subtract(from);
		PortalProjectileEntity shot = PortalProjectileEntity.launch(level, from, speed, key, PortalColour.BLUE);
		helper.runAfterDelay(10, () -> {
			helper.assertBlockPresent(PortalGunFixtures.DISSOLVING_FIELD, field);
			helper.setBlock(field, Blocks.AIR);
			check(helper, shot.isRemoved() && network.mask(key) == 0, "mask " + network.mask(key));
			Vec3 end = helper.absoluteVec(new Vec3(3.5, 3.5, 3.5));
			check(helper, shot.position().distanceTo(end) < 1.0, "it ended at " + shot.position());
			PortalProjectileEntity.launch(level, from, speed, key, PortalColour.BLUE);
			helper.runAfterDelay(10, () -> {
				int mask = network.mask(key);
				network.closeKey(level, key);
				check(helper, mask == PortalColour.BLUE.bit(), "without the field: mask " + mask);
				helper.succeed();
			});
		});
	}

	/**
	 * Runs {@code action} with the level's clock at {@code marker} and puts it back within the same tick:
	 * the clock is everyone's.
	 */
	private static void atTime(ServerLevel level, ResourceKey<ClockTimeMarker> marker, Runnable action) {
		Holder<WorldClock> clock = level.dimensionType().defaultClock().orElseThrow();
		long before = level.clockManager().getInstance(clock).totalTicks();
		level.clockManager().moveToTimeMarker(clock, marker);
		level.environmentAttributes().invalidateTickCache();
		try {
			action.run();
		} finally {
			level.clockManager().setTotalTicks(clock, before);
			level.environmentAttributes().invalidateTickCache();
		}
	}

	/** A player with a gun of their own pair, {@code name}, looking straight up. */
	private static ServerPlayer moonShooter(GameTestHelper helper, String name) {
		ServerPlayer player = stranger(helper, GameType.SURVIVAL, true, name);
		player.getMainHandItem().set(PortalGun.CHANNEL, PortalChannel.SELF);
		player.setXRot(-90.0F);
		return player;
	}

	/** A portal on a floor of two stones at height 1, its first cell at (3, 2, 4). */
	private static PortalNetwork.Opened ground(GameTestHelper helper, PortalNetwork network, ChannelKey key, PortalColour colour) {
		floor(helper, Blocks.STONE);
		return network.open(helper.getLevel(), key, colour, helper.absolutePos(new BlockPos(3, 1, 4)), Direction.UP, 0.0F).orElseThrow();
	}

	/** A portal on the north side of a wall of two stones, the upper one at {@code hit}. */
	private static PortalNetwork.Opened wallPortal(GameTestHelper helper, PortalNetwork network, ChannelKey key, PortalColour colour, BlockPos hit) {
		helper.setBlock(hit, Blocks.STONE);
		helper.setBlock(hit.below(), Blocks.STONE);
		Optional<PortalNetwork.Opened> opened = network.open(helper.getLevel(), key, colour, helper.absolutePos(hit), Direction.NORTH, 0.0F);
		return opened.orElseThrow(() -> helper.assertionException(Component.literal("no portal on the wall")));
	}

	private static void fire(GameTestHelper helper, ServerPlayer player, PortalColour colour) {
		PortalGunActions.fire(new PortalGunActions.FirePayload(colour), context(helper, player));
	}

	private static List<PortalProjectileEntity> shots(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(PortalProjectileEntity.class, player.getBoundingBox().inflate(4.0));
	}

	private static void checkNoShot(GameTestHelper helper, ServerPlayer player, List<SoundEvent> sounds) {
		check(helper, shots(helper, player).isEmpty(), "a shot left");
		check(helper, sounds.equals(List.of(PortalGunSounds.GRAB_STOP)), "sounds " + sounds);
	}

	/** A player inside the structure with a gun, looking level along it. */
	private static ServerPlayer holder(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		equip(helper, player);
		return player;
	}

	private static void equip(GameTestHelper helper, ServerPlayer player) {
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 1.5)));
		look(helper, player);
		player.setNoGravity(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalGun.PORTAL_GUN));
	}

	/** Turns the player to the structure's +z. */
	private static void look(GameTestHelper helper, ServerPlayer player) {
		Vec3 way = helper.absoluteVec(new Vec3(3.5, 2.0, 7.5)).subtract(helper.absoluteVec(new Vec3(3.5, 2.0, 1.5)));
		player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
		player.setXRot(0.0F);
		// The look of a living thing goes by its head, which follows the body only on its next tick.
		player.setYHeadRot(player.getYRot());
	}

	/** A gold block out of its place, two blocks before the player's eyes. */
	private static GrabbedBlockEntity flying(GameTestHelper helper, ServerPlayer player) {
		return GrabbedBlockEntity.lift(helper.getLevel(), inFront(helper, player, Blocks.GOLD_BLOCK));
	}

	/** Puts {@code block} in the cell two blocks along the player's look and returns the cell. */
	private static BlockPos inFront(GameTestHelper helper, ServerPlayer player, Block block) {
		BlockPos cell = BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(2.0)));
		helper.getLevel().setBlock(cell, block.defaultBlockState(), Block.UPDATE_ALL);
		return cell;
	}

	/** Whether the key lifts {@code block} from in front of the player under {@code options}; leaves nothing behind. */
	private static boolean lifts(GameTestHelper helper, ServerPlayer player, Block block, GrabHolding.Options options) {
		BlockPos cell = inFront(helper, player, block);
		GrabHolding.setOptionsForTest(options);
		try {
			toggle(helper, player);
		} finally {
			GrabHolding.setOptionsForTest(null);
		}
		boolean gone = helper.getLevel().getBlockState(cell).isAir();
		helper.getLevel().setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		Entity held = GrabHolding.heldBy(player);
		if (held == null) {
			check(helper, !gone, block + " left its cell, held by nobody");
			return false;
		}
		check(helper, gone && held instanceof GrabbedBlockEntity grabbed && grabbed.state().is(block), "holds " + held);
		toggle(helper, player);
		held.discard();
		return true;
	}

	private static Vec3 centre(Entity entity) {
		return entity.getBoundingBox().getCenter();
	}

	private static double farFromHoldPoint(ServerPlayer player, Entity entity) {
		return centre(entity).distanceTo(player.getEyePosition().add(player.getLookAngle().scale(3.0)));
	}

	private static int blocks(GameTestHelper helper, Block block) {
		int[] count = {0};
		helper.forEveryBlockInStructure(pos -> count[0] += helper.getBlockState(pos).is(block) ? 1 : 0);
		return count[0];
	}

	private static void toggle(GameTestHelper helper, ServerPlayer player) {
		send(helper, player, GrabHolding.GrabPayload.TOGGLE);
	}

	private static void send(GameTestHelper helper, ServerPlayer player, byte action) {
		GrabHolding.grab(new GrabHolding.GrabPayload(action), context(helper, player));
	}

	/** The grab sounds sent to the player while {@code action} runs. */
	private static List<SoundEvent> heard(ServerPlayer player, Runnable action) {
		List<SoundEvent> sounds = listen(player);
		action.run();
		return List.copyOf(sounds);
	}

	/** From now on, every grab sound sent to the player is added to the list; the player keeps its listener until it is removed. */
	private static List<SoundEvent> listen(ServerPlayer player) {
		List<SoundEvent> sounds = new ArrayList<>();
		new ServerGamePacketListenerImpl(player.level().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
				CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
			@Override
			public void send(Packet<?> packet) {
				if (packet instanceof ClientboundSoundPacket heard && GRAB_SOUNDS.contains(heard.getSound().value())
						&& new Vec3(heard.getX(), heard.getY(), heard.getZ()).distanceTo(player.position()) < 2.0) {
					sounds.add(heard.getSound().value());
				}
			}
		};
		return sounds;
	}

	/** Runs {@code checks}; a failure takes the player out of the server before the test ends. */
	private static void guarded(GameTestHelper helper, ServerPlayer player, Runnable checks) {
		try {
			checks.run();
		} catch (RuntimeException e) {
			remove(helper, player);
			throw e;
		}
	}

	private static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** What a receiver gets from a connection, without one. */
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

	private static CompoundTag save(ServerLevel level, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	/** A floor of {@code block} at height 1. */
	private static void floor(GameTestHelper helper, Block block) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), block);
			}
		}
	}

	/** The items lying inside the structure. */
	private static List<ItemEntity> items(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, inside(helper));
	}

	private static AABB inside(GameTestHelper helper) {
		return new AABB(helper.absolutePos(BlockPos.ZERO)).minmax(new AABB(helper.absolutePos(new BlockPos(7, 7, 7))));
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
