package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.CableBlockEntity;
import com.goodoldtimes.ic2.CfPackItem;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.LuminatorBlock;
import com.goodoldtimes.ic2.PainterItem;
import com.goodoldtimes.ic2.SprayerItem;
import com.goodoldtimes.ic2.ToolboxItem;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.explosion.PointExplosionRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** In-world checks of the IndustrialCraft 2 foam area. */
public class Ic2FoamGameTests {
	/** Sand in hand turns the foam into a light grey wall at once and takes one sand. */
	@GameTest
	public void foamHardensWithSandAtOnce(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND, 2));
		helper.useBlock(foam, player);
		assertWall(helper, foam);
		check(helper, player.getMainHandItem().getCount() == 1, "sand left " + player.getMainHandItem().getCount());
		helper.succeed();
	}

	/** Random ticks given to the foam each game tick in {@link #foamHardensInLight}. */
	private static final int TRIES_PER_TICK = 100;

	/** Beside a glowstone the foam's random ticks harden it into a light grey wall. */
	@GameTest
	public void foamHardensInLight(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam.east(), Blocks.GLOWSTONE);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(foam);
		helper.succeedWhen(() -> {
			// With light 15 one try hardens 91 times in 1000: 100 tries a tick fail all with odds below 1 in 10^4.
			for (int i = 0; i < TRIES_PER_TICK && helper.getBlockState(foam).is(Ic2Foam.CONSTRUCTION_FOAM); i++) {
				helper.getBlockState(foam).randomTick(level, absolute, level.getRandom());
			}
			assertWall(helper, foam);
		});
	}

	/**
	 * A failed draw (the highest, 999, above any light x 6) leaves the foam soft and schedules the
	 * next try {@code 500} ticks later.
	 */
	@GameTest
	public void failedHardeningRetriesLater(GameTestHelper helper) {
		BlockPos foam = new BlockPos(2, 1, 2);
		helper.setBlock(foam, Ic2Foam.CONSTRUCTION_FOAM);
		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(foam);
		check(helper, !level.getBlockTicks().hasScheduledTick(absolute, Ic2Foam.CONSTRUCTION_FOAM), "a tick before any try");
		helper.getBlockState(foam).randomTick(level, absolute, new HighestDraw());
		check(helper, helper.getBlockState(foam).is(Ic2Foam.CONSTRUCTION_FOAM), "a failed draw hardened the foam");
		check(helper, level.getBlockTicks().hasScheduledTick(absolute, Ic2Foam.CONSTRUCTION_FOAM), "no retry scheduled");
		helper.succeed();
	}

	/** The wall drops nothing, not even to a Silk Touch pickaxe; the foam drops nothing either. */
	@GameTest
	public void wallDropsNothingEvenWithSilkTouch(GameTestHelper helper) {
		BlockPos wall = new BlockPos(2, 1, 2);
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM_WALL);
		ServerLevel level = helper.getLevel();
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos absolute = helper.absolutePos(wall);
		check(helper, Block.getDrops(helper.getBlockState(wall), level, absolute, null, player, pickaxe).isEmpty(), "the wall dropped with Silk Touch");
		check(helper, Block.getDrops(helper.getBlockState(wall), level, absolute, null, player, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(),
				"the wall dropped");
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM);
		check(helper, Block.getDrops(helper.getBlockState(wall), level, absolute, null, player, pickaxe).isEmpty(), "the foam dropped");
		helper.succeed();
	}

	/** A random source whose bounded draws are always the highest value. */
	private static final class HighestDraw extends SingleThreadedRandomSource {
		HighestDraw() {
			super(0L);
		}

		@Override
		public int nextInt(int bound) {
			return bound - 1;
		}
	}

	/**
	 * A 3 x 3 x 3 hollow in stone, sprayed through its south wall by a player looking north: 13 of
	 * its 27 cells become foam and the sprayer takes 100 damage. A sprayer past 1501 refuses.
	 */
	@GameTest
	public void sprayerFillsThirteenBlocksOfAHollow(GameTestHelper helper) {
		for (int x = 0; x <= 4; x++) {
			for (int y = 1; y <= 5; y++) {
				for (int z = 0; z <= 4; z++) {
					boolean inside = x >= 1 && x <= 3 && y >= 2 && y <= 4 && z >= 1 && z <= 3;
					helper.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR : Blocks.STONE);
				}
			}
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(180.0F);
		player.setXRot(0.0F);
		BlockPos wall = new BlockPos(2, 3, 4);

		ItemStack spent = new ItemStack(Ic2Foam.CF_SPRAYER);
		spent.setDamageValue(SprayerItem.LAST_SPRAY + 1);
		check(helper, spray(helper, player, spent, wall, Direction.NORTH) == InteractionResult.FAIL, "a spent sprayer sprayed");
		check(helper, foamIn(helper) == 0, "a spent sprayer left foam");

		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		InteractionResult result = spray(helper, player, sprayer, wall, Direction.NORTH);
		check(helper, result.consumesAction(), "spray result " + result);
		check(helper, foamIn(helper) == 13, "foam cells " + foamIn(helper));
		check(helper, helper.getBlockState(new BlockPos(2, 3, 3)).is(Ic2Foam.CONSTRUCTION_FOAM), "the cell behind the wall is not foam");
		check(helper, sprayer.getDamageValue() == 100, "damage " + sprayer.getDamageValue());
		helper.succeed();
	}

	/**
	 * Sixteen wooden scaffolds on stone: a spray on one turns 13 of them into foam, each dropping
	 * itself, and leaves 3 standing.
	 */
	@GameTest
	public void sprayerTurnsScaffoldsIntoFoam(GameTestHelper helper) {
		for (int x = 0; x < 4; x++) {
			for (int z = 0; z < 4; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				helper.setBlock(new BlockPos(x, 1, z), Ic2Construction.SCAFFOLD);
			}
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setXRot(90.0F);
		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		check(helper, spray(helper, player, sprayer, new BlockPos(0, 1, 0), Direction.UP).consumesAction(), "the spray failed");
		int foam = 0;
		int scaffolds = 0;
		for (int x = 0; x < 4; x++) {
			for (int z = 0; z < 4; z++) {
				BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
				foam += state.is(Ic2Foam.CONSTRUCTION_FOAM) ? 1 : 0;
				scaffolds += state.is(Ic2Construction.SCAFFOLD) ? 1 : 0;
			}
		}
		check(helper, foam == 13 && scaffolds == 3, "foam " + foam + ", scaffolds " + scaffolds);
		int dropped = 0;
		for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(Vec3.atCenterOf(helper.absolutePos(new BlockPos(-1, 0, -1))), Vec3.atCenterOf(helper.absolutePos(new BlockPos(5, 3, 5)))))) {
			dropped += item.getItem().is(Ic2Construction.SCAFFOLD_ITEM) ? item.getItem().getCount() : 0;
		}
		check(helper, dropped == 13, "scaffolds dropped " + dropped);
		check(helper, sprayer.getDamageValue() == 100, "damage " + sprayer.getDamageValue());
		helper.succeed();
	}

	/**
	 * A worn CF pack pays the spray of an empty sprayer: the pack takes one damage and the sprayer
	 * none. A pack at 259 has nothing left and the empty sprayer refuses.
	 */
	@GameTest
	public void wornCfPackPaysTheSpray(GameTestHelper helper) {
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setXRot(90.0F);
		ItemStack pack = new ItemStack(Ic2Foam.CF_PACK);
		player.setItemSlot(EquipmentSlot.CHEST, pack);
		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		sprayer.setDamageValue(SprayerItem.EMPTY);
		check(helper, spray(helper, player, sprayer, new BlockPos(2, 1, 2), Direction.UP).consumesAction(), "the paid spray failed");
		check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).is(Ic2Foam.CONSTRUCTION_FOAM), "no foam above the stone");
		check(helper, pack.getDamageValue() == 1, "pack damage " + pack.getDamageValue());
		check(helper, sprayer.getDamageValue() == SprayerItem.EMPTY, "sprayer damage " + sprayer.getDamageValue());

		helper.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
		pack.setDamageValue(CfPackItem.MAX_DAMAGE - 1);
		check(helper, spray(helper, player, sprayer, new BlockPos(2, 1, 2), Direction.UP) == InteractionResult.FAIL, "an empty pack paid");
		check(helper, pack.getDamageValue() == CfPackItem.MAX_DAMAGE - 1, "empty pack damage " + pack.getDamageValue());
		check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).isAir(), "foam without foam");
		helper.succeed();
	}

	/** Ticks for packets to cross a short line of cables. */
	private static final int EU_TICKS = 10;

	/**
	 * A BatBox, two cables and a BatBox in a row: a red and a blue cable neither grow arms to each
	 * other nor carry energy; once both are red the energy flows. An uncoloured cable links with
	 * any colour; black takes the paint off, and a cable already of the colour refuses it.
	 */
	@GameTest(maxTicks = 40)
	public void cablesOfDifferentColoursDoNotConnect(GameTestHelper helper) {
		BlockPos source = new BlockPos(1, 2, 2);
		BlockPos first = source.east();
		BlockPos second = source.east(2);
		storage(helper, source, Direction.EAST, 3200);
		CableBlock copper = cable(helper, first);
		cable(helper, second);
		EuStorageBlockEntity receiver = storage(helper, source.east(3), Direction.UP, 0);
		ServerLevel level = helper.getLevel();
		check(helper, copper.paint(level, helper.absolutePos(first), DyeColor.RED), "red refused");
		check(helper, !copper.paint(level, helper.absolutePos(first), DyeColor.RED), "red taken twice");
		check(helper, copper.paint(level, helper.absolutePos(second), DyeColor.BLUE), "blue refused");
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					check(helper, !helper.getBlockState(first).getValue(CableBlock.CONNECTED.get(Direction.EAST)), "red reaches blue");
					check(helper, !helper.getBlockState(second).getValue(CableBlock.CONNECTED.get(Direction.WEST)), "blue reaches red");
					check(helper, helper.getBlockState(first).getValue(CableBlock.CONNECTED.get(Direction.WEST)), "red lost the BatBox");
				})
				.thenExecuteAfter(EU_TICKS, () -> {
					check(helper, receiver.buffer().energy() == 0, "energy crossed red to blue: " + receiver.buffer().energy());
					check(helper, copper.paint(level, helper.absolutePos(second), DyeColor.RED), "repaint refused");
				})
				.thenExecuteAfter(EU_TICKS, () -> {
					check(helper, helper.getBlockState(first).getValue(CableBlock.CONNECTED.get(Direction.EAST)), "two reds apart");
					check(helper, receiver.buffer().energy() > 0, "nothing crossed two reds");
					check(helper, copper.paint(level, helper.absolutePos(second), DyeColor.BLACK), "black refused");
					check(helper, helper.getBlockState(second).getValue(CableBlock.COLOR) == CableBlock.Color.NONE, "black left a colour");
					check(helper, !copper.paint(level, helper.absolutePos(second), DyeColor.BLACK), "black on an uncoloured cable");
				})
				.thenExecuteAfter(1, () -> check(helper, helper.getBlockState(first).getValue(CableBlock.CONNECTED.get(Direction.EAST)),
						"red apart from an uncoloured cable"))
				.thenSucceed();
	}

	/**
	 * A cable state saved before the colour existed (no {@code color} in its properties) loads
	 * uncoloured; a bare cable and the detector refuse paint; the cutter keeps the paint.
	 */
	@GameTest
	public void savedCableWithoutColourLoadsUncoloured(GameTestHelper helper) {
		// The game's own save form of a red cable with a north arm, with the colour taken out of it.
		CompoundTag saved = NbtUtils.writeBlockState(Ic2.cableBlock(CableType.COPPER_CABLE).defaultBlockState()
				.setValue(CableBlock.COLOR, CableBlock.Color.RED).setValue(CableBlock.CONNECTED.get(Direction.NORTH), true));
		boolean hadColour = false;
		for (String key : saved.keySet()) {
			if (saved.get(key) instanceof CompoundTag properties && properties.contains(CableBlock.COLOR.getName())) {
				properties.remove(CableBlock.COLOR.getName());
				hadColour = true;
			}
		}
		check(helper, hadColour, "no colour in the saved form " + saved);
		BlockState loaded = NbtUtils.readBlockState(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), saved);
		check(helper, loaded.is(Ic2.cableBlock(CableType.COPPER_CABLE)), "loaded " + loaded);
		check(helper, loaded.getValue(CableBlock.COLOR) == CableBlock.Color.NONE, "colour " + loaded.getValue(CableBlock.COLOR));
		check(helper, loaded.getValue(CableBlock.CONNECTED.get(Direction.NORTH)), "the saved arm was lost");

		ServerLevel level = helper.getLevel();
		BlockPos pos = new BlockPos(2, 1, 2);
		helper.setBlock(pos, Ic2.cableBlock(CableType.GOLD_CABLE));
		check(helper, !Ic2.cableBlock(CableType.GOLD_CABLE).paint(level, helper.absolutePos(pos), DyeColor.RED), "bare gold took paint");
		helper.setBlock(pos, Ic2.cableBlock(CableType.EU_DETECTOR_CABLE));
		check(helper, !Ic2.cableBlock(CableType.EU_DETECTOR_CABLE).paint(level, helper.absolutePos(pos), DyeColor.RED), "detector took paint");

		helper.setBlock(pos, Ic2.cableBlock(CableType.INSULATED_GOLD_CABLE));
		check(helper, Ic2.cableBlock(CableType.INSULATED_GOLD_CABLE).paint(level, helper.absolutePos(pos), DyeColor.LIME), "lime refused");
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Tools.CUTTER));
		helper.getBlockState(pos).attack(level, helper.absolutePos(pos), player);
		helper.assertBlockPresent(Ic2.cableBlock(CableType.GOLD_CABLE), pos);
		check(helper, helper.getBlockState(pos).getValue(CableBlock.COLOR) == CableBlock.Color.LIME, "the cutter took the paint off");
		helper.succeed();
	}

	/**
	 * A red painter turns a light grey foam wall red for one use and refuses it then; it turns
	 * white wool red, and refuses stone.
	 */
	@GameTest
	public void painterColoursTheFoamWall(GameTestHelper helper) {
		BlockPos wall = new BlockPos(2, 1, 2);
		BlockPos wool = new BlockPos(4, 1, 2);
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM_WALL);
		helper.setBlock(wool, Blocks.WOOL.white());
		helper.setBlock(new BlockPos(0, 1, 2), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack painter = new ItemStack(Ic2Foam.painter(DyeColor.RED));
		check(helper, spray(helper, player, painter, wall, Direction.UP).consumesAction(), "the wall refused red");
		check(helper, helper.getBlockState(wall).getValue(FoamWallBlock.COLOR) == DyeColor.RED, "wall " + helper.getBlockState(wall));
		check(helper, painter.getDamageValue() == 1, "damage " + painter.getDamageValue());
		check(helper, !spray(helper, player, painter, wall, Direction.UP).consumesAction(), "a red wall took red");
		check(helper, spray(helper, player, painter, wool, Direction.UP).consumesAction(), "the wool refused red");
		helper.assertBlockPresent(Blocks.WOOL.red(), wool);
		check(helper, !spray(helper, player, painter, new BlockPos(0, 1, 2), Direction.UP).consumesAction(), "stone took paint");
		check(helper, painter.getDamageValue() == 2, "damage " + painter.getDamageValue());
		helper.succeed();
	}

	/**
	 * At its last use a red painter with the refill mode on eats a red dye from the inventory and is
	 * new again; with the mode off it becomes a blank painter.
	 */
	@GameTest
	public void painterRefillsFromADye(GameTestHelper helper) {
		BlockPos wall = new BlockPos(2, 1, 2);
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM_WALL);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(20, new ItemStack(Items.DYE.red(), 2));
		ItemStack painter = new ItemStack(Ic2Foam.painter(DyeColor.RED));
		painter.setDamageValue(PainterItem.USES - 1);
		painter.set(PainterItem.REFILL, true);
		check(helper, spray(helper, player, painter, wall, Direction.UP).consumesAction(), "the last use refused");
		check(helper, painter.getDamageValue() == 0, "not refilled: damage " + painter.getDamageValue());
		check(helper, player.getInventory().getItem(20).getCount() == 1, "dye left " + player.getInventory().getItem(20).getCount());
		check(helper, player.getMainHandItem() == painter, "the painter left the hand");

		ItemStack blue = new ItemStack(Ic2Foam.painter(DyeColor.BLUE));
		blue.setDamageValue(PainterItem.USES - 1);
		check(helper, spray(helper, player, blue, wall, Direction.UP).consumesAction(), "the last blue use refused");
		check(helper, player.getMainHandItem().is(Ic2Foam.PAINTER), "not blank: " + player.getMainHandItem());
		check(helper, player.getInventory().getItem(20).getCount() == 1, "a red dye refilled blue");
		helper.succeed();
	}

	/**
	 * A spray that starts on a red cable covers it with soft, light grey foam: the outline is a whole
	 * block, the collision still the cable's, the red kept under the foam. Sand hardens it: a whole
	 * block, hardness 3 (15 times slower to dig than 0.2), blast resistance 90 for the IC2 explosion;
	 * a blue painter colours the foam, not the cable. Broken, it drops only the cable.
	 */
	@GameTest
	public void sprayerFoamsACableAndSandHardensIt(GameTestHelper helper) {
		for (int x = 1; x <= 3; x++) {
			for (int z = 1; z <= 3; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		BlockPos at = new BlockPos(2, 2, 2);
		CableBlock copper = cable(helper, at);
		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(at);
		copper.paint(level, absolute, DyeColor.RED);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setXRot(90.0F);
		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		check(helper, spray(helper, player, sprayer, at.below(), Direction.UP).consumesAction(), "the spray failed");
		BlockState soft = helper.getBlockState(at);
		check(helper, soft.is(copper) && soft.getValue(CableBlock.FOAM) == CableBlock.Foam.SOFT, "not soft foam: " + soft);
		check(helper, soft.getValue(CableBlock.COLOR) == CableBlock.Color.LIGHT_GRAY, "foam colour " + soft.getValue(CableBlock.COLOR));
		check(helper, CableBlock.cableColor(level, absolute, soft) == CableBlock.Color.RED, "the red under the foam was lost");
		check(helper, soft.getShape(level, absolute).equals(Shapes.block()), "soft outline is not a block");
		check(helper, !soft.getCollisionShape(level, absolute).equals(Shapes.block()), "soft foam collides as a block");
		check(helper, helper.getBlockState(at.east()).is(Ic2Foam.CONSTRUCTION_FOAM), "the spray did not spread past the cable");
		check(helper, sprayer.getDamageValue() == SprayerItem.SPRAY_COST, "damage " + sprayer.getDamageValue());

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND, 2));
		helper.useBlock(at, player);
		BlockState hard = helper.getBlockState(at);
		check(helper, hard.getValue(CableBlock.FOAM) == CableBlock.Foam.HARD, "sand left " + hard);
		check(helper, player.getMainHandItem().getCount() == 1, "sand left " + player.getMainHandItem().getCount());
		check(helper, hard.getCollisionShape(level, absolute).equals(Shapes.block()), "hard foam does not collide as a block");
		check(helper, copper.explosionResistance(hard) == CableBlock.HARD_FOAM_RESISTANCE, "resistance " + copper.explosionResistance(hard));
		float plain = copper.defaultBlockState().getDestroyProgress(player, level, absolute);
		float covered = hard.getDestroyProgress(player, level, absolute);
		check(helper, Math.abs(plain / covered - 15.0F) < 0.01F, "dig " + plain + " against " + covered);

		check(helper, spray(helper, player, new ItemStack(Ic2Foam.painter(DyeColor.BLUE)), at, Direction.UP).consumesAction(), "blue refused");
		check(helper, helper.getBlockState(at).getValue(CableBlock.COLOR) == CableBlock.Color.BLUE, "foam not blue");
		check(helper, CableBlock.cableColor(level, absolute, helper.getBlockState(at)) == CableBlock.Color.RED, "the painter reached the cable");
		List<ItemStack> drops = Block.getDrops(helper.getBlockState(at), level, absolute, level.getBlockEntity(absolute), player, ItemStack.EMPTY);
		check(helper, drops.size() == 1 && drops.get(0).is(Ic2.cableItem(CableType.COPPER_CABLE)) && drops.get(0).getCount() == 1, "drops " + drops);
		helper.succeed();
	}

	/**
	 * A red cable under hard blue foam still carries the BatBox's energy to a red cable beside it:
	 * the links follow the red kept under the foam. The cutter keeps foam and kept colour.
	 */
	@GameTest(maxTicks = 40)
	public void hardFoamedCableStillCarriesEu(GameTestHelper helper) {
		BlockPos source = new BlockPos(1, 2, 2);
		BlockPos covered = source.east();
		BlockPos bare = source.east(2);
		storage(helper, source, Direction.EAST, 3200);
		CableBlock copper = cable(helper, covered);
		cable(helper, bare);
		EuStorageBlockEntity receiver = storage(helper, source.east(3), Direction.UP, 0);
		ServerLevel level = helper.getLevel();
		copper.paint(level, helper.absolutePos(covered), DyeColor.RED);
		copper.paint(level, helper.absolutePos(bare), DyeColor.RED);
		check(helper, CableBlock.foam(level, helper.absolutePos(covered)), "no foam");
		check(helper, CableBlock.harden(level, helper.absolutePos(covered)), "no hardening");
		copper.paint(level, helper.absolutePos(covered), DyeColor.BLUE);
		helper.startSequence()
				.thenExecuteAfter(EU_TICKS, () -> {
					check(helper, helper.getBlockState(bare).getValue(CableBlock.CONNECTED.get(Direction.WEST)), "red apart from the covered red");
					check(helper, receiver.buffer().energy() > 0, "nothing crossed the hard foam");
					Player player = helper.makeMockPlayer(GameType.SURVIVAL);
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Tools.CUTTER));
					helper.getBlockState(covered).attack(level, helper.absolutePos(covered), player);
					BlockState stripped = helper.getBlockState(covered);
					check(helper, stripped.is(Ic2.cableBlock(CableType.UNINSULATED_COPPER_CABLE)), "not stripped: " + stripped);
					check(helper, stripped.getValue(CableBlock.FOAM) == CableBlock.Foam.HARD, "the cutter took the foam");
					check(helper, stripped.getValue(CableBlock.COLOR) == CableBlock.Color.BLUE, "the cutter took the foam colour");
					check(helper, CableBlock.cableColor(level, helper.absolutePos(covered), stripped) == CableBlock.Color.RED, "the cutter lost the red");
				})
				.thenSucceed();
	}

	/**
	 * A size 1 point explosion (it takes blocks of resistance up to 10) beside a cable under hard
	 * foam and a plain cable: the plain one goes, the covered one (90) stays.
	 */
	@GameTest
	public void hardFoamedCableResistsTheIc2Explosion(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos raw = helper.absolutePos(new BlockPos(4, 2, 4));
		// world coordinates: a negative x or z moves the point explosion's centre one block down
		BlockPos centre = new BlockPos(PointExplosionRule.centre(raw.getX()), raw.getY(), PointExplosionRule.centre(raw.getZ()));
		CableBlock copper = Ic2.cableBlock(CableType.COPPER_CABLE);
		level.setBlockAndUpdate(centre.east(), copper.defaultBlockState());
		level.setBlockAndUpdate(centre.west(), copper.defaultBlockState());
		CableBlock.foam(level, centre.east());
		CableBlock.harden(level, centre.east());
		Ic2Explosives.explodePoint(level, raw, 1.0F, 1.0F, 0.8F);
		check(helper, level.getBlockState(centre.east()).is(copper), "the covered cable was blown away");
		check(helper, level.getBlockState(centre.west()).isAir(), "the plain cable stood");
		helper.succeed();
	}

	/**
	 * 1.95b's cables resist blasts with 6 without hard foam and 90 under it; the block's own
	 * resistance is 6 and the hardness of a plain cable stays 0.2.
	 */
	@GameTest
	public void cableBlastResistanceIsSix(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		CableBlock copper = cable(helper, at);
		BlockState plain = copper.defaultBlockState();
		BlockState soft = plain.setValue(CableBlock.FOAM, CableBlock.Foam.SOFT);
		BlockState hard = plain.setValue(CableBlock.FOAM, CableBlock.Foam.HARD);
		check(helper, plain.getBlock().getExplosionResistance() == 6.0F, "block resistance " + plain.getBlock().getExplosionResistance());
		check(helper, soft.getBlock().getExplosionResistance() == 6.0F, "soft block resistance " + soft.getBlock().getExplosionResistance());
		check(helper, copper.explosionResistance(plain) == 6.0F, "plain resistance " + copper.explosionResistance(plain));
		check(helper, copper.explosionResistance(soft) == 6.0F, "soft resistance " + copper.explosionResistance(soft));
		check(helper, copper.explosionResistance(hard) == CableBlock.HARD_FOAM_RESISTANCE, "hard resistance " + copper.explosionResistance(hard));
		float hardness = plain.getDestroySpeed(helper.getLevel(), helper.absolutePos(at));
		check(helper, hardness == 0.2F, "hardness " + hardness);
		helper.succeed();
	}

	/**
	 * With foam, soft or hard, a cable is a normal cube for the rules, as in 1.95b: it carries
	 * redstone through it and a lever holds on its side. Without foam it is neither. Two rows of a
	 * redstone block, dust, cable and lamp: the lamp behind the soft-foamed cable lights, the one
	 * behind the bare cable does not.
	 */
	@GameTest
	public void foamedCableIsANormalCube(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CableBlock copper = Ic2.cableBlock(CableType.COPPER_CABLE);
		CableBlock.Foam[] foams = {CableBlock.Foam.NONE, CableBlock.Foam.SOFT, CableBlock.Foam.HARD};
		boolean[] expected = {false, true, true};
		for (int i = 0; i < foams.length; i++) {
			BlockPos at = new BlockPos(6, 2, 1 + 2 * i);
			helper.setBlock(at, copper.defaultBlockState().setValue(CableBlock.FOAM, foams[i]));
			BlockPos absolute = helper.absolutePos(at);
			BlockState state = level.getBlockState(absolute);
			check(helper, state.isRedstoneConductor(level, absolute) == expected[i], foams[i] + " conductor " + !expected[i]);
			check(helper, state.isFaceSturdy(level, absolute, Direction.EAST) == expected[i], foams[i] + " sturdy side " + !expected[i]);
			if (foams[i] == CableBlock.Foam.SOFT) {
				check(helper, !state.isSuffocating(level, absolute), "soft foam suffocates");
			}
		}

		BlockPos bare = row(helper, 1, copper.defaultBlockState());
		BlockPos soft = row(helper, 4, copper.defaultBlockState().setValue(CableBlock.FOAM, CableBlock.Foam.SOFT));
		BlockPos lever = soft.south();
		helper.setBlock(lever, Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.WALL)
				.setValue(LeverBlock.FACING, Direction.SOUTH));
		// The foam changes colour: the lever beside it is asked again whether it still holds.
		copper.paint(level, helper.absolutePos(soft), DyeColor.BLUE);
		helper.startSequence()
				.thenExecuteAfter(4, () -> {
					check(helper, helper.getBlockState(lever).is(Blocks.LEVER), "the lever fell off the soft-foamed cable");
					check(helper, helper.getBlockState(soft.east()).getValue(RedstoneLampBlock.LIT), "no power through the soft-foamed cable");
					check(helper, !helper.getBlockState(bare.east()).getValue(RedstoneLampBlock.LIT), "power through the bare cable");
				})
				.thenSucceed();
	}

	/** Soft foam is a normal cube for redstone and for a lever, as in 1.95b, and is still walked through. */
	@GameTest
	public void softFoamIsANormalCube(GameTestHelper helper) {
		BlockState foam = Ic2Foam.CONSTRUCTION_FOAM.defaultBlockState();
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		check(helper, foam.getCollisionShape(helper.getLevel(), at).isEmpty(), "soft foam stops a player");
		check(helper, !foam.isSuffocating(helper.getLevel(), at), "soft foam suffocates");
		assertNormalCube(helper, foam);
	}

	/** The hardened foam carries redstone and holds a lever. */
	@GameTest
	public void hardFoamIsANormalCube(GameTestHelper helper) {
		assertNormalCube(helper, Ic2Foam.CONSTRUCTION_FOAM_WALL.defaultBlockState());
	}

	/** Dust on one side of {@code block} lights a lamp on the other side, and a lever on a third side stays; ends the test. */
	private static void assertNormalCube(GameTestHelper helper, BlockState block) {
		BlockPos lever = new BlockPos(2, 2, 3);
		helper.setBlock(lever, Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.WALL)
				.setValue(LeverBlock.FACING, Direction.SOUTH));
		// The block comes after the lever: placing it asks the lever whether it holds.
		BlockPos at = row(helper, 2, block);
		helper.startSequence()
				.thenExecuteAfter(4, () -> {
					check(helper, helper.getBlockState(lever).is(Blocks.LEVER), "the lever fell off " + block);
					check(helper, helper.getBlockState(at.east()).getValue(RedstoneLampBlock.LIT), "no power through " + block);
				})
				.thenSucceed();
	}

	/**
	 * The game's explosion (a TNT-strength blast of 4 touching the cable) reads the cable's
	 * resistance per state, as 1.2.5 with Forge did: a bare cable (6) goes, one under hard foam (90)
	 * stays. Each case sits in its own corner of the structure.
	 */
	@GameTest
	public void gameExplosionMeetsHardFoam(GameTestHelper helper) {
		CableBlock copper = Ic2.cableBlock(CableType.COPPER_CABLE);
		BlockPos bare = new BlockPos(1, 2, 1);
		BlockPos covered = new BlockPos(6, 2, 6);
		helper.setBlock(bare, copper.defaultBlockState());
		helper.setBlock(covered, copper.defaultBlockState().setValue(CableBlock.FOAM, CableBlock.Foam.HARD));
		blast(helper, bare.east());
		check(helper, helper.getBlockState(bare).isAir(), "the bare cable stood: " + helper.getBlockState(bare));
		blast(helper, covered.west());
		check(helper, helper.getBlockState(covered).is(copper), "the hard-foamed cable was blown away");
		check(helper, helper.getBlockState(covered).getValue(CableBlock.FOAM) == CableBlock.Foam.HARD, "the foam went");
		helper.succeed();
	}

	/** A game explosion of strength 4 (a TNT's) at the centre of {@code pos} (relative). */
	private static void blast(GameTestHelper helper, BlockPos pos) {
		Vec3 centre = Vec3.atCenterOf(helper.absolutePos(pos));
		helper.getLevel().explode(null, centre.x, centre.y, centre.z, 4.0F, Level.ExplosionInteraction.TNT);
	}

	/**
	 * Builds along x at {@code z}, on stone: a redstone block, dust pointing east, {@code cable}
	 * and a lamp; returns the cable's (relative) position.
	 */
	private static BlockPos row(GameTestHelper helper, int z, BlockState cable) {
		for (int x = 0; x <= 4; x++) {
			helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
		}
		BlockPos at = new BlockPos(2, 2, z);
		helper.setBlock(at.west(2), Blocks.REDSTONE_BLOCK);
		helper.setBlock(at, cable);
		helper.setBlock(at.east(), Blocks.REDSTONE_LAMP);
		helper.setBlock(at.west(), Blocks.REDSTONE_WIRE.defaultBlockState()
				.setValue(RedstoneWireBlock.EAST, RedstoneSide.SIDE)
				.setValue(RedstoneWireBlock.WEST, RedstoneSide.SIDE));
		return at;
	}

	/**
	 * A sprayer and one pellet anywhere in the grid: each damage of 1.95b's table, 1601 down to 201
	 * by 100, comes out 200 lower; a full sprayer, one at 101 and one at 1600 are not refilled, nor a
	 * sprayer with two pellets.
	 */
	@GameTest
	public void sprayerRefillsFromOnePelletInTheCraftingGrid(GameTestHelper helper) {
		for (int damage = SprayerItem.EMPTY; damage >= 201; damage -= 100) {
			ItemStack result = craft(helper, damage, 0, 7);
			check(helper, result.is(Ic2Foam.CF_SPRAYER) && result.getCount() == 1 && result.getDamageValue() == damage - 200,
					"from " + damage + ": " + result + " damage " + result.getDamageValue());
		}
		for (int damage : new int[] {0, 101, 1600}) {
			check(helper, craft(helper, damage, 4, 2).isEmpty(), "refilled from " + damage);
		}
		check(helper, craft(helper, SprayerItem.EMPTY, 4, 2, 6).isEmpty(), "two pellets refilled");
		helper.succeed();
	}

	/** Eight pellets around an empty sprayer fill it to damage 1; around a sprayer at 1501 they do nothing. */
	@GameTest
	public void eightPelletsFillAnEmptySprayer(GameTestHelper helper) {
		ItemStack full = craft(helper, SprayerItem.EMPTY, 4, 0, 1, 2, 3, 5, 6, 7, 8);
		check(helper, full.is(Ic2Foam.CF_SPRAYER) && full.getDamageValue() == 1, "ring gives " + full + " damage " + full.getDamageValue());
		check(helper, craft(helper, SprayerItem.LAST_SPRAY, 4, 0, 1, 2, 3, 5, 6, 7, 8).isEmpty(), "a sprayer with foam took the ring");
		check(helper, craft(helper, SprayerItem.EMPTY, 0, 1, 2, 3, 4, 5, 6, 7, 8).isEmpty(), "the sprayer in a corner took the ring");
		helper.succeed();
	}

	/** What the crafting grid makes of a sprayer of {@code damage} in slot {@code sprayerSlot} and a pellet in each of {@code pelletSlots}. */
	private static ItemStack craft(GameTestHelper helper, int damage, int sprayerSlot, int... pelletSlots) {
		List<ItemStack> grid = new ArrayList<>();
		for (int i = 0; i < 9; i++) {
			grid.add(ItemStack.EMPTY);
		}
		ItemStack sprayer = new ItemStack(Ic2Foam.CF_SPRAYER);
		sprayer.setDamageValue(damage);
		grid.set(sprayerSlot, sprayer);
		for (int slot : pelletSlots) {
			grid.set(slot, new ItemStack(Ic2Foam.CF_PELLET));
		}
		CraftingInput input = CraftingInput.of(3, 3, grid);
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	/**
	 * A cable draws an arm to an EU node only through a face the node takes or gives energy by: a
	 * node that, like the luminator, takes energy from a cable only on its back (west here) links
	 * there and not on its front; a BatBox, which takes on five faces and gives on the sixth, links
	 * on all of them.
	 */
	@GameTest
	public void cableArmFollowsTheFacesANodeUses(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		cable(helper, at);
		EuNode cable = helper.getBlockEntity(at, CableBlockEntity.class);
		EuNode backOnly = new EuNode() {
			@Override
			public boolean emitsTo(EuSide side, EuNode receiver) {
				return false;
			}

			@Override
			public boolean acceptsFrom(EuSide side, EuNode emitter) {
				return side == EuSide.WEST && emitter instanceof CableBlockEntity;
			}
		};
		check(helper, CableBlock.linksToNode(backOnly, EuSide.WEST, cable), "no arm to the back");
		check(helper, !CableBlock.linksToNode(backOnly, EuSide.EAST, cable), "an arm to the front");
		check(helper, !CableBlock.linksToNode(backOnly, EuSide.WEST, backOnly), "a node that is no cable linked");
		EuStorageBlockEntity batBox = storage(helper, at.east(), Direction.EAST, 0);
		for (EuSide side : EuSide.values()) {
			check(helper, CableBlock.linksToNode(batBox, side, cable), "no BatBox arm on " + side);
		}
		helper.runAfterDelay(2, () -> {
			check(helper, helper.getBlockState(at).getValue(CableBlock.CONNECTED.get(Direction.EAST)), "no arm to the BatBox's front");
			helper.succeed();
		});
	}

	/** A luminator on a cable: the cable behind it reaches it, a cable beside it draws no arm to it. */
	@GameTest
	public void cableArmReachesOnlyTheLuminatorsBack(GameTestHelper helper) {
		BlockPos behind = new BlockPos(2, 1, 2);
		BlockPos lamp = behind.above();
		BlockPos beside = lamp.east();
		cable(helper, behind);
		cable(helper, beside);
		helper.setBlock(lamp, Ic2Devices.LUMINATOR.defaultBlockState().setValue(LuminatorBlock.FACING, Direction.UP)
				.setValue(LuminatorBlock.FULL_COVER, true));
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Ic2Devices.LUMINATOR, lamp);
			check(helper, helper.getBlockState(behind).getValue(CableBlock.CONNECTED.get(Direction.UP)),
					"no arm from the cable behind the lamp");
			check(helper, !helper.getBlockState(beside).getValue(CableBlock.CONNECTED.get(Direction.WEST)),
					"an arm from the cable beside the lamp");
			helper.succeed();
		});
	}

	/**
	 * With the IC2 mode key held, a right-click that paints nothing (in the air or on stone) turns
	 * the refill mode over, as 1.95b used the item whenever the click on a block did nothing; a
	 * click that paints a foam wall does not.
	 */
	@GameTest
	public void painterModeKeyTogglesRefillWhenNothingIsPainted(GameTestHelper helper) {
		BlockPos stone = new BlockPos(2, 1, 2);
		BlockPos wall = new BlockPos(4, 1, 2);
		helper.setBlock(stone, Blocks.STONE);
		helper.setBlock(wall, Ic2Foam.CONSTRUCTION_FOAM_WALL);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH), new ServerPlayNetworking.Context() {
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
				// the receiver answers nothing
				return null;
			}
		});
		ItemStack painter = new ItemStack(Ic2Foam.painter(DyeColor.RED));
		check(helper, rightClick(helper, player, painter, stone), "stone: no toggle");
		check(helper, painter.getOrDefault(PainterItem.REFILL, false), "stone: refill still off");
		player.setItemInHand(InteractionHand.MAIN_HAND, painter);
		check(helper, painter.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "air: no toggle");
		check(helper, !painter.getOrDefault(PainterItem.REFILL, false), "air: refill still on");
		check(helper, !rightClick(helper, player, painter, wall), "painting the wall toggled the mode");
		check(helper, !painter.getOrDefault(PainterItem.REFILL, false), "painting turned the refill on");
		Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** A right-click on the top of {@code pos} as the game does it: the item's use when its use on the block passes. True when the use ran. */
	private static boolean rightClick(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
		if (spray(helper, player, stack, pos, Direction.UP) != InteractionResult.PASS) {
			return false;
		}
		return stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction();
	}

	/** Places a cable of insulated copper; returns its block. */
	private static CableBlock cable(GameTestHelper helper, BlockPos pos) {
		CableBlock block = Ic2.cableBlock(CableType.COPPER_CABLE);
		helper.setBlock(pos, block);
		return block;
	}

	/** Places a BatBox facing {@code facing} with {@code energy}. */
	private static EuStorageBlockEntity storage(GameTestHelper helper, BlockPos pos, Direction facing, int energy) {
		helper.setBlock(pos, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, facing));
		EuStorageBlockEntity storage = helper.getBlockEntity(pos, EuStorageBlockEntity.class);
		storage.buffer().setEnergy(energy);
		return storage;
	}

	/** Uses {@code stack} on the {@code face} of {@code pos} (relative) as {@code player}. */
	static InteractionResult spray(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = helper.absolutePos(pos);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).relative(face, 0.5), face, absolute, false);
		return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}

	/** Foam cells inside the hollow of {@link #sprayerFillsThirteenBlocksOfAHollow}. */
	private static int foamIn(GameTestHelper helper) {
		int count = 0;
		for (int x = 1; x <= 3; x++) {
			for (int y = 2; y <= 4; y++) {
				for (int z = 1; z <= 3; z++) {
					count += helper.getBlockState(new BlockPos(x, y, z)).is(Ic2Foam.CONSTRUCTION_FOAM) ? 1 : 0;
				}
			}
		}
		return count;
	}

	private static void assertWall(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		check(helper, state.is(Ic2Foam.CONSTRUCTION_FOAM_WALL), "not a wall: " + state);
		check(helper, state.getValue(FoamWallBlock.COLOR) == DyeColor.LIGHT_GRAY, "wall colour " + state.getValue(FoamWallBlock.COLOR));
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}

	/**
	 * A toolbox in the selected hotbar slot packs the pickaxe (one to a stack), the scaffold and
	 * the copper cable (it says it fits), in that order, and leaves the cobblestone, the fuel can
	 * and the second toolbox (they say they do not fit); its name becomes the pickaxe's. Used again
	 * with only one hotbar slot empty, the pickaxe goes there and the other two fall at the player.
	 */
	@GameTest
	public void toolboxPacksTheHotbarAndGivesItBack(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		ItemStack toolbox = new ItemStack(Ic2Foam.TOOLBOX);
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		ItemStack[] hotbar = {toolbox, pickaxe, new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Ic2Construction.SCAFFOLD_ITEM, 10),
				new ItemStack(Ic2Armor.FUEL_CAN), new ItemStack(Ic2.cableItem(CableType.COPPER_CABLE), 5), new ItemStack(Ic2Foam.TOOLBOX),
				ItemStack.EMPTY, ItemStack.EMPTY};
		for (int i = 0; i < hotbar.length; i++) {
			inventory.setItem((selected + i) % hotbar.length, hotbar[i]);
		}
		ServerLevel level = helper.getLevel();
		Ic2Foam.TOOLBOX.use(level, player, InteractionHand.MAIN_HAND);

		List<ItemStack> stored = ToolboxItem.contents(toolbox);
		check(helper, stored.size() == 3 && stored.get(0).is(Items.DIAMOND_PICKAXE) && stored.get(1).is(Ic2Construction.SCAFFOLD_ITEM)
				&& stored.get(1).getCount() == 10 && stored.get(2).is(Ic2.cableItem(CableType.COPPER_CABLE)) && stored.get(2).getCount() == 5,
				"stored " + stored);
		for (int i : new int[] {1, 3, 5}) {
			check(helper, inventory.getItem((selected + i) % hotbar.length).isEmpty(), "hotbar slot " + i + " kept its stack");
		}
		check(helper, inventory.getItem((selected + 2) % hotbar.length).is(Items.COBBLESTONE)
				&& inventory.getItem((selected + 4) % hotbar.length).is(Ic2Armor.FUEL_CAN)
				&& inventory.getItem((selected + 6) % hotbar.length).is(Ic2Foam.TOOLBOX), "a stack that does not fit was packed");
		check(helper, toolbox.getHoverName().equals(new ItemStack(Items.DIAMOND_PICKAXE).getHoverName()), "name " + toolbox.getHoverName());

		for (int i : new int[] {1, 3, 5, 7}) {
			inventory.setItem((selected + i) % hotbar.length, new ItemStack(Items.DIRT));
		}
		Ic2Foam.TOOLBOX.use(level, player, InteractionHand.MAIN_HAND);
		check(helper, ToolboxItem.contents(toolbox).isEmpty(), "the toolbox still holds " + ToolboxItem.contents(toolbox));
		check(helper, inventory.getItem((selected + 8) % hotbar.length).is(Items.DIAMOND_PICKAXE),
				"the last empty slot holds " + inventory.getItem((selected + 8) % hotbar.length));
		List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0));
		check(helper, dropped.stream().anyMatch(item -> item.getItem().is(Ic2Construction.SCAFFOLD_ITEM) && item.getItem().getCount() == 10)
				&& dropped.stream().anyMatch(item -> item.getItem().is(Ic2.cableItem(CableType.COPPER_CABLE))), "dropped " + dropped);
		helper.succeed();
	}
}
