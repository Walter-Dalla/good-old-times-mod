package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.PhilosophersStoneItem;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the Philosopher's Stone of Equivalent Exchange 2, and of the extra key on a Klein star. */
public class Ee2StoneGameTests {
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos TO = new BlockPos(5, 5, 5);
	private static final BlockPos TOP = new BlockPos(3, 5, 3);

	@GameTest
	public void aCubeOfDirtBecomesSandByTheCharge(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		int[] sand = new int[2];
		for (int charge = 0; charge < 2; charge++) {
			fill(helper, FROM, TO, Blocks.DIRT);
			useOn(helper, player, stone(charge), TOP, Direction.UP);
			sand[charge] = count(helper, FROM, TO, Blocks.SAND);
			check(helper, count(helper, FROM, TO, Blocks.DIRT) == 125 - sand[charge], "something else than sand at charge " + charge);
		}
		check(helper, count(helper, new BlockPos(2, 3, 2), new BlockPos(4, 5, 4), Blocks.SAND) == 27, "the cube is not below the clicked face");
		leave(player);
		check(helper, sand[0] == 1 && sand[1] == 27, "sand " + sand[0] + " and " + sand[1]);
		helper.succeed();
	}

	@GameTest
	public void sneakingMakesCobblestoneAndAnotherBlockStays(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		fill(helper, FROM, TO, Blocks.DIRT);
		helper.setBlock(new BlockPos(3, 4, 3), Blocks.OAK_PLANKS);
		helper.setBlock(new BlockPos(2, 5, 3), Blocks.COARSE_DIRT);
		player.setShiftKeyDown(true);
		useOn(helper, player, stone(1), TOP, Direction.UP);
		leave(player);
		check(helper, count(helper, FROM, TO, Blocks.COBBLESTONE) == 25, "cobblestone: " + count(helper, FROM, TO, Blocks.COBBLESTONE));
		helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(3, 4, 3));
		helper.assertBlockPresent(Blocks.COARSE_DIRT, new BlockPos(2, 5, 3));
		helper.succeed();
	}

	/** The stone never ticks in an inventory here: past its time it works at once. */
	@GameTest(maxTicks = 40)
	public void theSecondUseWaitsTenTicks(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockPos first = new BlockPos(1, 1, 1);
		BlockPos second = new BlockPos(3, 1, 1);
		helper.setBlock(first, Blocks.NETHERRACK);
		helper.setBlock(second, Blocks.NETHERRACK);
		ItemStack stone = stone(0);
		useOn(helper, player, stone, first, Direction.UP);
		useOn(helper, player, stone, second, Direction.UP);
		helper.assertBlockPresent(Blocks.COBBLESTONE, first);
		helper.assertBlockPresent(Blocks.NETHERRACK, second);
		helper.runAfterDelay(9, () -> {
			useOn(helper, player, stone, second, Direction.UP);
			helper.assertBlockPresent(Blocks.NETHERRACK, second);
		});
		helper.runAfterDelay(10, () -> {
			useOn(helper, player, stone, second, Direction.UP);
			leave(player);
			helper.assertBlockPresent(Blocks.COBBLESTONE, second);
			helper.succeed();
		});
	}

	/** A game time further away than one cooldown was written in another world. */
	@GameTest
	public void aReadyTimeOfAnotherWorldDoesNotCount(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(FROM, Blocks.NETHERRACK);
		ItemStack stone = stone(0);
		stone.set(Ee2Stone.READY, helper.getLevel().getGameTime() + 1000);
		useOn(helper, player, stone, FROM, Direction.UP);
		leave(player);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FROM);
		helper.succeed();
	}

	/** The inventory tick clears the cooldown, and neither that nor the charge bobs the hand or stops the digging. */
	@GameTest(maxTicks = 40)
	public void theCooldownEndsWithoutMovingTheHand(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(FROM, Blocks.NETHERRACK);
		ItemStack stone = stone(0);
		useOn(helper, player, stone, FROM, Direction.UP);
		ItemStack used = stone.copy();
		stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		check(helper, stone.has(Ee2Stone.READY), "the cooldown ended at once");
		helper.runAfterDelay(10, () -> {
			stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
			leave(player);
			check(helper, ItemStack.matches(stone, stone(0)), "left on the stone: " + stone.getComponentsPatch());
			ItemStack named = stone.copy();
			named.set(DataComponents.CUSTOM_NAME, Component.literal("Other"));
			PhilosophersStoneItem item = Ee2Stone.PHILOSOPHERS_STONE;
			for (ItemStack before : List.of(used, stone(1))) {
				check(helper, !item.allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, before, stone), "the hand bobs");
				check(helper, item.allowContinuingBlockBreaking(player, before, stone), "the digging stops");
			}
			check(helper, item.allowComponentsUpdateAnimation(player, InteractionHand.MAIN_HAND, stone, named), "another stone does not bob");
			check(helper, !item.allowContinuingBlockBreaking(player, stone, named), "another stone goes on digging");
			helper.succeed();
		});
	}

	@GameTest
	public void theChargeRisesInTheInventory(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		ItemStack stone = stone(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, stone);
		for (int press = 0; press < 5; press++) {
			Ee2Power.handle(player, Ee2Power.KEY_CHARGE);
		}
		for (int tick = 0; tick < 60; tick++) {
			stone.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
		}
		int width = stone.getBarWidth();
		leave(player);
		check(helper, ChargeRule.level(stone) == 4, "charge " + ChargeRule.level(stone));
		check(helper, width == 13 && stone(0).getBarWidth() == 0 && stone(0).isBarVisible(), "bar of " + width);
		helper.succeed();
	}

	@GameTest
	public void aLogAndALeafChangeAlone(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockState log = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1);
		BlockPos logs = new BlockPos(1, 1, 1);
		BlockPos crown = new BlockPos(1, 2, 1);
		for (int x = 0; x < 3; x++) {
			helper.setBlock(logs.east(x), log);
			helper.setBlock(crown.east(x), leaves);
		}
		useOn(helper, player, stone(4), logs.east(), Direction.UP);
		useOn(helper, player, stone(4), crown.east(), Direction.UP);
		leave(player);
		check(helper, helper.getBlockState(logs.east()) == Blocks.SPRUCE_LOG.withPropertiesOf(log), "the log is " + helper.getBlockState(logs.east()));
		BlockState leaf = helper.getBlockState(crown.east());
		check(helper, leaf.is(Blocks.OAK_LEAVES) && !leaf.getValue(LeavesBlock.PERSISTENT) && leaf.getValue(LeavesBlock.DISTANCE) == 1, "the leaves are " + leaf);
		check(helper, count(helper, logs, logs.east(2), Blocks.OAK_LOG) == 2 && count(helper, crown, crown.east(2), Blocks.JUNGLE_LEAVES) == 2,
				"the neighbours changed");
		helper.succeed();
	}

	/** A leaf placed far from any trunk stays; beside one, it no longer counts as placed. */
	@GameTest
	public void aPlacedLeafWithoutATrunkDoesNotVanish(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockState placed = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		BlockPos hedge = new BlockPos(1, 1, 1);
		BlockPos wild = new BlockPos(1, 4, 1);
		BlockPos crown = new BlockPos(5, 1, 5);
		helper.setBlock(hedge, placed);
		helper.setBlock(wild, placed.setValue(LeavesBlock.PERSISTENT, false));
		helper.setBlock(crown.below(), Blocks.OAK_LOG);
		helper.setBlock(crown, placed.setValue(LeavesBlock.DISTANCE, 1));
		for (BlockPos pos : List.of(hedge, wild, crown)) {
			useOn(helper, player, stone(0), pos, Direction.UP);
			helper.assertBlockPresent(Blocks.SPRUCE_LEAVES, pos);
			helper.randomTick(pos);
		}
		leave(player);
		check(helper, helper.getBlockState(hedge).is(Blocks.SPRUCE_LEAVES), "the hedge vanished");
		check(helper, helper.getBlockState(wild).isAir(), "a leaf nobody placed stayed without a trunk");
		BlockState leaf = helper.getBlockState(crown);
		check(helper, leaf.is(Blocks.SPRUCE_LEAVES) && !leaf.getValue(LeavesBlock.PERSISTENT), "beside the trunk: " + leaf);
		helper.succeed();
	}

	/** Neither the plant nor its soil falls while the two change. */
	@GameTest
	public void aPlantChangesWithItsSoil(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		BlockPos soil = new BlockPos(2, 1, 2);
		BlockPos plant = soil.above();
		helper.setBlock(soil, Blocks.SAND);
		helper.setBlock(plant, Blocks.DEAD_BUSH);
		List<String> seen = new ArrayList<>();
		for (BlockPos clicked : List.of(soil, soil, plant, plant)) {
			useOn(helper, player, stone(0), clicked, Direction.NORTH);
			seen.add(helper.getBlockState(soil).getBlock().getDescriptionId() + " " + helper.getBlockState(plant).getBlock().getDescriptionId());
		}
		leave(player);
		String green = "block.minecraft.grass_block block.minecraft.short_grass";
		String dry = "block.minecraft.sand block.minecraft.dead_bush";
		check(helper, seen.equals(List.of(green, dry, green, dry)), "seen " + seen);
		helper.assertEntityNotPresent(EntityTypes.ITEM);
		helper.succeed();
	}

	@GameTest
	public void theTopOfASnowLayerCountsForTheBlockBelow(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		helper.setBlock(FROM, Blocks.STONE);
		helper.setBlock(FROM.above(), Blocks.SNOW);
		useOn(helper, player, stone(0), FROM.above(), Direction.UP);
		leave(player);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FROM);
		helper.succeed();
	}

	@GameTest
	public void whoMayNotBuildChangesNothing(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getAbilities().mayBuild = false;
		helper.setBlock(FROM, Blocks.DIRT);
		Ee2Stone.PHILOSOPHERS_STONE.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stone(0), hit(helper, FROM, Direction.UP)));
		leave(player);
		helper.assertBlockPresent(Blocks.DIRT, FROM);
		helper.succeed();
	}

	/** In adventure mode the stone may only touch what has planks to the south: the clicked block, not the one beside it. */
	@GameTest
	public void aPlantAndItsSoilChangeTogetherOrNotAtAll(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.getAbilities().mayBuild = false;
		BlockPos soil = new BlockPos(2, 1, 2);
		BlockPos plant = soil.above();
		for (BlockPos clicked : List.of(soil, plant)) {
			helper.setBlock(soil, Blocks.GRASS_BLOCK);
			helper.setBlock(plant, Blocks.SHORT_GRASS);
			helper.setBlock(soil.south(), clicked == soil ? Blocks.OAK_PLANKS : Blocks.STONE);
			helper.setBlock(plant.south(), clicked == plant ? Blocks.OAK_PLANKS : Blocks.STONE);
			ItemStack stone = stone(0);
			stone.set(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(List.of(
					BlockPredicate.Builder.block().of(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), Blocks.OAK_PLANKS).build())));
			Ee2Stone.PHILOSOPHERS_STONE.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stone, hit(helper, clicked, Direction.NORTH)));
			check(helper, stone.has(Ee2Stone.READY), "the stone was not used on " + clicked);
			helper.assertBlockPresent(Blocks.GRASS_BLOCK, soil);
			helper.assertBlockPresent(Blocks.SHORT_GRASS, plant);
		}
		leave(player);
		helper.succeed();
	}

	/** A pool of three by three, one of its blocks covered. */
	@GameTest
	public void aUseInTheAirFreezesWaterWithAirAbove(GameTestHelper helper) {
		int[] changed = new int[2];
		for (int charge = 0; charge < 2; charge++) {
			changed[charge] = hardened(helper, Blocks.WATER, Blocks.ICE, charge, true);
		}
		helper.assertBlockPresent(Blocks.WATER, new BlockPos(2, 1, 2));
		check(helper, changed[0] == 1 && changed[1] == 8, "ice " + changed[0] + " and " + changed[1]);
		helper.succeed();
	}

	@GameTest
	public void aUseInTheAirHardensLava(GameTestHelper helper) {
		int changed = hardened(helper, Blocks.LAVA, Blocks.OBSIDIAN, 1, true);
		// Nothing hot stays behind.
		fill(helper, new BlockPos(2, 1, 2), new BlockPos(4, 1, 4), Blocks.STONE);
		check(helper, changed == 8, "obsidian " + changed);
		helper.succeed();
	}

	@GameTest
	public void whoMayNotBuildFreezesNothing(GameTestHelper helper) {
		int changed = hardened(helper, Blocks.WATER, Blocks.ICE, 1, false);
		check(helper, changed == 0, "ice " + changed);
		helper.succeed();
	}

	@GameTest
	public void theToggleGoesRoundTheModesAndSaysSo(GameTestHelper helper) {
		Listener player = new Listener(helper);
		ItemStack stone = stone(0);
		List<Integer> modes = new ArrayList<>();
		for (int press = 0; press < 3; press++) {
			Ee2Stone.PHILOSOPHERS_STONE.onToggle(stone, helper.getLevel(), player);
			modes.add(stone.get(Ee2Components.MODE));
		}
		check(helper, modes.equals(List.of(1, 2, 0)), "modes " + modes);
		String key = "message.good-old-times.ee2.stone_mode.";
		check(helper, player.heard.equals(List.of(key + "line []", key + "panel []", key + "cube []")), "heard " + player.heard);
		helper.succeed();
	}

	@GameTest
	public void theModeShapesTheArea(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		int[] sand = new int[3];
		for (int mode = 1; mode < 3; mode++) {
			fill(helper, FROM, TO, Blocks.DIRT);
			ItemStack stone = stone(1);
			stone.set(Ee2Components.MODE, mode);
			useOn(helper, player, stone, TOP, Direction.UP);
			sand[mode] = count(helper, FROM, TO, Blocks.SAND);
		}
		leave(player);
		check(helper, sand[1] == 18 && sand[2] == 9, "line " + sand[1] + ", panel " + sand[2]);
		helper.succeed();
	}

	@GameTest
	public void theExtraKeyTellsWhatAKleinStarHolds(GameTestHelper helper) {
		Listener player = new Listener(helper);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		Ee2Klein.KLEIN_STAR_EIN.onExtra(star, helper.getLevel(), player);
		KleinStarItem.setPoints(star, 1234);
		Ee2Klein.KLEIN_STAR_EIN.onExtra(star, helper.getLevel(), player);
		String key = "message.good-old-times.ee2.klein_points ";
		check(helper, player.heard.equals(List.of(key + "[0]", key + "[1234]")), "heard " + player.heard);
		helper.succeed();
	}

	/** As the original: what comes back is a new stone, without the charge and the mode. */
	@GameTest
	public void craftingGivesANewStoneBack(GameTestHelper helper) {
		ItemStack stone = stone(3);
		stone.set(Ee2Components.MODE, 2);
		ItemStackTemplate left = stone.getCraftingRemainder();
		check(helper, left != null && ItemStack.matches(left.create(), stone(0)), "left " + left);
		check(helper, !stone.isDamageableItem(), "the stone wears, so repair recipes take it");
		helper.succeed();
	}

	/** The original asks whether water evaporates in the dimension. */
	@GameTest
	public void waterEvaporatesInTheNetherAlone(GameTestHelper helper) {
		for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.NETHER, Level.END)) {
			boolean evaporates = helper.getLevel().getServer().getLevel(dimension).environmentAttributes()
					.getValue(EnvironmentAttributes.WATER_EVAPORATES, new BlockPos(0, 64, 0));
			check(helper, evaporates == (dimension == Level.NETHER), dimension + " " + evaporates);
		}
		helper.succeed();
	}

	/** How many blocks of the pool become {@code hard} at a use looking down on its middle. */
	private static int hardened(GameTestHelper helper, Block liquid, Block hard, int charge, boolean mayBuild) {
		fill(helper, FROM, new BlockPos(5, 1, 5), Blocks.STONE);
		BlockPos corner = new BlockPos(2, 1, 2);
		BlockPos end = new BlockPos(4, 1, 4);
		fill(helper, corner, end, liquid);
		helper.setBlock(corner.above(), Blocks.STONE);
		ServerPlayer player = join(helper);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 3.0, 3.5)), 0.0F, 90.0F);
		player.getAbilities().mayBuild = mayBuild;
		ItemStack stone = stone(charge);
		player.setItemInHand(InteractionHand.MAIN_HAND, stone);
		player.gameMode.useItem(player, helper.getLevel(), stone, InteractionHand.MAIN_HAND);
		leave(player);
		return count(helper, corner, end, hard);
	}

	/** A player outside the world who writes down what the chat says to them: the key and its values. */
	private static final class Listener extends ServerPlayer {
		private final List<String> heard = new ArrayList<>();

		private Listener(GameTestHelper helper) {
			super(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "listener"), ClientInformation.createDefault());
		}

		@Override
		public void sendSystemMessage(Component message) {
			TranslatableContents text = (TranslatableContents) message.getContents();
			heard.add(text.getKey() + " " + List.of(text.getArgs()));
		}
	}

	private static ItemStack stone(int charge) {
		ItemStack stack = new ItemStack(Ee2Stone.PHILOSOPHERS_STONE);
		if (charge > 0) {
			stack.set(Ee2Components.CHARGE, charge);
		}
		return stack;
	}

	private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stone, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stone);
		player.gameMode.useItemOn(player, helper.getLevel(), stone, InteractionHand.MAIN_HAND, hit(helper, pos, face));
	}

	private static BlockHitResult hit(GameTestHelper helper, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		return new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
	}

	private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
	}

	private static int count(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			if (helper.getBlockState(pos).is(block)) {
				count++;
			}
		}
		return count;
	}

	/** A player in creative, standing in the structure. */
	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 6.0, 3.5)));
		return player;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
