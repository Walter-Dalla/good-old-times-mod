package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Tools;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;
import com.goodoldtimes.ee2.tool.MatterToolItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.item.v1.EnchantingContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the tools of Equivalent Exchange 2. */
public class Ee2ToolGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);

	/** A player of the test with a charged and fuelled tool in the hand; leaves the server when closed. */
	private static final class Wielder implements AutoCloseable {
		private final GameTestHelper helper;
		private final ServerPlayer player;
		private final ItemStack tool;

		Wielder(GameTestHelper helper, Item tool, int charge, int fuel) {
			this.helper = helper;
			this.tool = new ItemStack(tool);
			this.tool.set(Ee2Components.CHARGE, charge);
			PowerPayer.setFuel(this.tool, fuel);
			player = helper.makeMockServerPlayerInLevel();
			player.setGameMode(GameType.SURVIVAL);
			at(3.5, 5.0, 3.5);
			player.setItemInHand(InteractionHand.MAIN_HAND, this.tool);
		}

		/** Stands the player there, looking south. */
		Wielder at(double x, double y, double z) {
			player.snapTo(helper.absoluteVec(new Vec3(x, y, z)), 0.0F, 0.0F);
			return this;
		}

		InteractionResult click(BlockPos pos, Direction face) {
			BlockPos absolute = helper.absolutePos(pos);
			return player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false));
		}

		InteractionResult air() {
			return player.gameMode.useItem(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND);
		}

		/** The use key on a block, as the client sends it: each hand on the block and then in the air, until one of them works. */
		void useKey(BlockPos pos) {
			BlockPos absolute = helper.absolutePos(pos);
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
			for (InteractionHand hand : InteractionHand.values()) {
				ItemStack held = player.getItemInHand(hand);
				if (player.gameMode.useItemOn(player, helper.getLevel(), held, hand, hit).consumesAction()
						|| !held.isEmpty() && player.gameMode.useItem(player, helper.getLevel(), held, hand).consumesAction()) {
					return;
				}
			}
		}

		void release() {
			((MatterToolItem) tool.getItem()).onRelease(tool, helper.getLevel(), player);
		}

		void extra() {
			((MatterToolItem) tool.getItem()).onExtra(tool, helper.getLevel(), player);
		}

		void mine(BlockPos pos) {
			player.gameMode.destroyBlock(helper.absolutePos(pos));
		}

		int fuel() {
			return PowerPayer.fuel(tool);
		}

		PowerState modes() {
			return PowerState.of(player.getUUID());
		}

		@Override
		public void close() {
			PowerState.forget(player.getUUID());
			player.level().getServer().getPlayerList().remove(player);
		}
	}

	@GameTest
	public void aPickaxeTakesTheVeinOfTheOreClickedForFree(GameTestHelper helper) {
		// Two branches from the clicked ore, a piece apart and an ore of another kind.
		fill(helper, Blocks.COAL_ORE, MIDDLE, MIDDLE.west(), MIDDLE.east(), MIDDLE.east(3));
		fill(helper, Blocks.IRON_ORE, MIDDLE.above());
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_PICKAXE, 1, 0)) {
			wielder.click(MIDDLE, Direction.UP);
			assertAir(helper, MIDDLE, MIDDLE.west(), MIDDLE.east());
			assertStands(helper, Blocks.COAL_ORE, MIDDLE.east(3));
			assertStands(helper, Blocks.IRON_ORE, MIDDLE.above());
			check(helper, wielder.fuel() == 0, "fuel " + wielder.fuel());
			// The second branch is a ball of its own, and both lie at the head.
			List<ItemEntity> balls = balls(helper);
			check(helper, balls.size() == 2 && count(helper, Items.COAL) == 3, "balls " + contents(helper));
			check(helper, balls.stream().allMatch(ball -> Math.abs(ball.getY() - helper.absolutePos(new BlockPos(3, 6, 3)).getY()) < 2.0), "not at the head");
		}
		helper.succeed();
	}

	@GameTest
	public void aPickaxeWithoutChargeOrOffAnOreTakesNoVein(GameTestHelper helper) {
		fill(helper, Blocks.COAL_ORE, MIDDLE);
		fill(helper, Blocks.STONE, MIDDLE.above());
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_PICKAXE, 0, 9)) {
			check(helper, !wielder.click(MIDDLE, Direction.UP).consumesAction(), "a click without charge");
			wielder.at(3.5, 3.0, 3.5).air();
			wielder.release();
			assertStands(helper, Blocks.COAL_ORE, MIDDLE);
			wielder.tool.set(Ee2Components.CHARGE, 3);
			check(helper, wielder.click(MIDDLE.above(), Direction.UP).consumesAction(), "a click on stone goes on to the air");
			assertStands(helper, Blocks.COAL_ORE, MIDDLE);
			assertStands(helper, Blocks.STONE, MIDDLE.above());
		}
		helper.succeed();
	}

	@GameTest
	public void aPickaxeInTheAirTakesEveryVeinNearTheHead(GameTestHelper helper) {
		for (boolean release : new boolean[] {false, true}) {
			// The head is in (3, 4, 3): one vein begins two cells away and goes on, another is of another ore, the last is too far.
			BlockPos head = new BlockPos(3, 4, 3);
			fill(helper, Blocks.COAL_ORE, head.west(2), head.west(3));
			fill(helper, Blocks.GOLD_ORE, head.offset(2, 2, 2));
			fill(helper, Blocks.IRON_ORE, head.south(3));
			try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_PICKAXE, 1, 0).at(3.5, 3.0, 3.5)) {
				if (release) {
					wielder.release();
				} else {
					wielder.air();
				}
				assertAir(helper, head.west(2), head.west(3), head.offset(2, 2, 2));
				assertStands(helper, Blocks.IRON_ORE, head.south(3));
				check(helper, balls(helper).size() == 2, "balls " + contents(helper));
				balls(helper).forEach(ItemEntity::discard);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void theMiningModesFollowTheLook(GameTestHelper helper) {
		BlockPos[][] taken = {{}, {MIDDLE.above(), MIDDLE.below()}, {MIDDLE.west(), MIDDLE.east()}, {MIDDLE.south(), MIDDLE.south(2)}};
		for (Item tool : List.of(Ee2Tools.DARK_MATTER_PICKAXE, Ee2Tools.RED_MATTER_SHOVEL)) {
			Block block = tool == Ee2Tools.DARK_MATTER_PICKAXE ? Blocks.STONE : Blocks.DIRT;
			try (Wielder wielder = new Wielder(helper, tool, 0, 0)) {
				for (int mode = 0; mode < taken.length; mode++) {
					wielder.extra();
					check(helper, wielder.modes().get(Mode.TOOL) == mode, "mode " + wielder.modes().get(Mode.TOOL) + " after press " + mode);
					cube(helper, MIDDLE, 2, block);
					wielder.mine(MIDDLE);
					assertAir(helper, MIDDLE);
					assertAir(helper, taken[mode]);
					check(helper, standing(helper, MIDDLE, 2, block) == 124 - taken[mode].length, "mode " + mode + " leaves " + standing(helper, MIDDLE, 2, block));
				}
			}
		}
		helper.succeed();
	}

	@GameTest
	public void aShovelTakesASquareThatAsksForFuelAndSpendsNone(GameTestHelper helper) {
		cube(helper, MIDDLE, 2, Blocks.DIRT);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_SHOVEL, 1, 0)) {
			wielder.click(MIDDLE, Direction.UP);
			check(helper, standing(helper, MIDDLE, 2, Blocks.DIRT) == 125, "dug without fuel");
			PowerPayer.setFuel(wielder.tool, 1);
			wielder.click(MIDDLE, Direction.UP);
			for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))) {
				assertAir(helper, pos);
			}
			check(helper, standing(helper, MIDDLE, 2, Blocks.DIRT) == 116 && wielder.fuel() == 1, "fuel " + wielder.fuel());
			check(helper, balls(helper).size() == 1 && count(helper, Items.DIRT) == 9, "balls " + contents(helper));
		}
		helper.succeed();
	}

	@GameTest
	public void aShovelTakesAVeinOfGravelAtAUnitABlock(GameTestHelper helper) {
		// Held up, so that no gravel falls. The vein goes on from the lowest x first.
		for (int x = 1; x <= 5; x++) {
			fill(helper, Blocks.STONE, new BlockPos(x, 2, 3));
			fill(helper, Blocks.GRAVEL, new BlockPos(x, 3, 3));
		}
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_SHOVEL, 1, 3)) {
			wielder.click(MIDDLE, Direction.UP);
			assertAir(helper, MIDDLE, MIDDLE.west(), MIDDLE.west(2));
			assertStands(helper, Blocks.GRAVEL, MIDDLE.east());
			assertStands(helper, Blocks.GRAVEL, MIDDLE.east(2));
			check(helper, wielder.fuel() == 0, "fuel " + wielder.fuel());
			check(helper, balls(helper).size() == 1, "balls " + contents(helper));
		}
		helper.succeed();
	}

	@GameTest
	public void aHammerTakesABoxInOrderUntilTheFuelEnds(GameTestHelper helper) {
		cube(helper, MIDDLE, 2, Blocks.STONE);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_HAMMER, 1, 4)) {
			wielder.click(MIDDLE, Direction.UP);
			// x, then y from two below the face, then z.
			assertAir(helper, MIDDLE.offset(-1, -2, -1), MIDDLE.offset(-1, -2, 0), MIDDLE.offset(-1, -2, 1), MIDDLE.offset(-1, -1, -1));
			check(helper, standing(helper, MIDDLE, 2, Blocks.STONE) == 121 && wielder.fuel() == 0,
					"left " + standing(helper, MIDDLE, 2, Blocks.STONE) + ", fuel " + wielder.fuel());
			PowerPayer.setFuel(wielder.tool, 40);
			wielder.click(MIDDLE, Direction.UP);
			check(helper, standing(helper, MIDDLE, 2, Blocks.STONE) == 98 && wielder.fuel() == 17,
					"left " + standing(helper, MIDDLE, 2, Blocks.STONE) + ", fuel " + wielder.fuel());
			check(helper, count(helper, Items.COBBLESTONE) == 27, "balls " + contents(helper));
		}
		helper.succeed();
	}

	@GameTest
	public void aHammerInItsModeBreaksThreeByThreeForFree(GameTestHelper helper) {
		cube(helper, MIDDLE, 2, Blocks.STONE);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_HAMMER, 0, 0)) {
			wielder.extra();
			wielder.mine(MIDDLE);
			check(helper, standing(helper, MIDDLE, 2, Blocks.STONE) == 124, "with the mode off");
			fill(helper, Blocks.STONE, MIDDLE);
			wielder.extra();
			wielder.mine(MIDDLE);
			for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, -1, 0), MIDDLE.offset(1, 1, 0))) {
				assertAir(helper, pos);
			}
			check(helper, standing(helper, MIDDLE, 2, Blocks.STONE) == 116, "left " + standing(helper, MIDDLE, 2, Blocks.STONE));
			check(helper, wielder.click(MIDDLE.south(), Direction.NORTH) == InteractionResult.PASS, "a click without charge");
		}
		helper.succeed();
	}

	@GameTest
	public void theDiggingSpeedFollowsTheCharge(GameTestHelper helper) {
		speed(helper, Ee2Tools.DARK_MATTER_PICKAXE, Blocks.STONE, 12, 24, 36);
		speed(helper, Ee2Tools.RED_MATTER_PICKAXE, Blocks.STONE, 16, 32, 48, 64);
		speed(helper, Ee2Tools.RED_MATTER_PICKAXE, Blocks.DIRT, 2, 2, 2, 2);
		speed(helper, Ee2Tools.DARK_MATTER_PICKAXE, Ee2Materials.DARK_MATTER_BLOCK, 1_200_000);
		speed(helper, Ee2Tools.DARK_MATTER_PICKAXE, Ee2Materials.RED_MATTER_BLOCK, 12);
		speed(helper, Ee2Tools.RED_MATTER_PICKAXE, Ee2Materials.RED_MATTER_BLOCK, 1_200_000);
		speed(helper, Ee2Tools.DARK_MATTER_SHOVEL, Blocks.SAND, 14, 14, 14);
		speed(helper, Ee2Tools.RED_MATTER_SHOVEL, Blocks.SAND, 18, 18);
		speed(helper, Ee2Tools.DARK_MATTER_HAMMER, Blocks.STONE, 14, 30, 30);
		speed(helper, Ee2Tools.RED_MATTER_HAMMER, Blocks.STONE, 14, 30, 30, 30);
		speed(helper, Ee2Tools.DARK_MATTER_AXE, Blocks.OAK_LOG, 14, 16, 18);
		speed(helper, Ee2Tools.RED_MATTER_AXE, Blocks.OAK_LOG, 18, 20, 22, 24);
		speed(helper, Ee2Tools.DARK_MATTER_HOE, Blocks.GRASS_BLOCK, 14, 18, 22);
		speed(helper, Ee2Tools.RED_MATTER_HOE, Blocks.DIRT, 18, 22, 26, 30);
		speed(helper, Ee2Tools.RED_MATTER_HOE, Blocks.SAND, 2);
		speed(helper, Ee2Tools.DARK_MATTER_SWORD, Blocks.COBWEB, 15, 15);
		speed(helper, Ee2Tools.RED_MATTER_SWORD, Blocks.STONE, 1.5F);
		speed(helper, Ee2Tools.DARK_MATTER_SHEARS, Blocks.OAK_LEAVES, 15, 15);
		speed(helper, Ee2Tools.RED_MATTER_SHEARS, Blocks.WOOL.red(), 5);
		speed(helper, Ee2Tools.RED_KATAR, Blocks.VINE, 15, 15);
		speed(helper, Ee2Tools.RED_KATAR, Blocks.DIRT, 18, 22, 26, 30, 34);
		speed(helper, Ee2Tools.RED_KATAR, Blocks.OAK_LOG, 18, 20, 22, 24, 26);
		speed(helper, Ee2Tools.RED_KATAR, Blocks.STONE, 2);
		speed(helper, Ee2Tools.RED_MORNING_STAR, Blocks.STONE, 16, 32, 48, 64, 80);
		speed(helper, Ee2Tools.RED_MORNING_STAR, Blocks.DIRT, 18, 22, 26, 30, 34);
		speed(helper, Ee2Tools.RED_MORNING_STAR, Blocks.OAK_LOG, 2, 6, 10, 14, 18);
		helper.succeed();
	}

	private static void speed(GameTestHelper helper, Item tool, Block block, float... byCharge) {
		for (int charge = 0; charge < byCharge.length; charge++) {
			ItemStack stack = new ItemStack(tool);
			stack.set(Ee2Components.CHARGE, charge);
			float speed = stack.getDestroySpeed(block.defaultBlockState());
			check(helper, speed == byCharge[charge], tool + " on " + block + " with charge " + charge + ": " + speed);
		}
	}

	@GameTest
	public void aToolNeverWearsAndTakesNoEnchantment(GameTestHelper helper) {
		fill(helper, Blocks.STONE, MIDDLE);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_PICKAXE, 0, 0)) {
			wielder.mine(MIDDLE);
			check(helper, !wielder.tool.isDamageableItem() && !wielder.tool.isEnchantable(), "it wears or the table takes it");
			var efficiency = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
			check(helper, !wielder.tool.canBeEnchantedWith(efficiency, EnchantingContext.ACCEPTABLE), "an anvil takes it");
			check(helper, wielder.tool.isBarVisible() && wielder.tool.getBarWidth() == 0, "the bar without charge");
			wielder.tool.set(Ee2Components.CHARGE, 2);
			check(helper, wielder.tool.getBarWidth() == Item.MAX_BAR_WIDTH - 1, "the bar at full charge");
		}
		helper.succeed();
	}

	@GameTest
	public void anAxeFellsFromTheTopDownAndLeavesAreFree(GameTestHelper helper) {
		// Around the block clicked the axe reaches from two below to three above.
		for (int y = 1; y <= 6; y++) {
			fill(helper, Blocks.OAK_LOG, new BlockPos(3, y, 3));
		}
		fill(helper, Blocks.OAK_LEAVES, new BlockPos(2, 6, 3), new BlockPos(4, 1, 3));
		fill(helper, Blocks.OAK_LOG, new BlockPos(5, 3, 3));
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_AXE, 1, 2).at(3.5, 10.0, 3.5)) {
			wielder.click(MIDDLE, Direction.UP);
			assertAir(helper, new BlockPos(3, 6, 3), new BlockPos(3, 5, 3), new BlockPos(2, 6, 3));
			for (int y = 1; y <= 4; y++) {
				assertStands(helper, Blocks.OAK_LOG, new BlockPos(3, y, 3));
			}
			// The leaves that come after the fuel is gone stay.
			assertStands(helper, Blocks.OAK_LEAVES, new BlockPos(4, 1, 3));
			check(helper, wielder.fuel() == 0 && balls(helper).size() == 1, "fuel " + wielder.fuel() + ", balls " + contents(helper));
			PowerPayer.setFuel(wielder.tool, 9);
			wielder.click(MIDDLE, Direction.UP);
			assertAir(helper, MIDDLE, new BlockPos(3, 1, 3), new BlockPos(4, 1, 3));
			assertStands(helper, Blocks.OAK_LOG, new BlockPos(5, 3, 3));
			check(helper, wielder.fuel() == 5 && count(helper, Items.OAK_LOG) == 6, "fuel " + wielder.fuel() + ", balls " + contents(helper));
		}
		helper.succeed();
	}

	@GameTest
	public void anAxeInTheAirOrReleasedFellsAroundTheHead(GameTestHelper helper) {
		for (int turn = 0; turn < 3; turn++) {
			fill(helper, Blocks.OAK_LOG, new BlockPos(3, 1, 3), new BlockPos(3, 6, 4));
			try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_AXE, turn == 2 ? 0 : 1, 9)) {
				// The head is in (3, 6, 3).
				if (turn == 0) {
					wielder.release();
				} else {
					wielder.air();
				}
				assertStands(helper, Blocks.OAK_LOG, new BlockPos(3, 1, 3));
				helper.assertBlockPresent(turn == 2 ? Blocks.OAK_LOG : Blocks.AIR, new BlockPos(3, 6, 4));
				check(helper, wielder.fuel() == (turn == 2 ? 9 : 8), "fuel " + wielder.fuel());
			}
		}
		helper.succeed();
	}

	@GameTest
	public void aHoeWithoutChargeTillsOneBlockForFree(GameTestHelper helper) {
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_HOE, 0, 0)) {
			// Dirt even from below and covered, grass only from above or a side and open.
			fill(helper, Blocks.DIRT, MIDDLE);
			fill(helper, Blocks.STONE, MIDDLE.above());
			wielder.click(MIDDLE, Direction.DOWN);
			assertStands(helper, Blocks.FARMLAND, MIDDLE);
			fill(helper, Blocks.GRASS_BLOCK, MIDDLE);
			wielder.click(MIDDLE, Direction.NORTH);
			assertStands(helper, Blocks.GRASS_BLOCK, MIDDLE);
			fill(helper, Blocks.AIR, MIDDLE.above());
			wielder.click(MIDDLE, Direction.DOWN);
			assertStands(helper, Blocks.GRASS_BLOCK, MIDDLE);
			wielder.click(MIDDLE, Direction.UP);
			assertStands(helper, Blocks.FARMLAND, MIDDLE);
			check(helper, wielder.fuel() == 0, "fuel " + wielder.fuel());
		}
		helper.succeed();
	}

	@GameTest
	public void aHoeTillsASquareAndOnlyTheClickTillsUnderThePlantsItClears(GameTestHelper helper) {
		for (boolean click : new boolean[] {true, false}) {
			for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, 0, -2), MIDDLE.offset(2, 0, 2))) {
				fill(helper, Blocks.GRASS_BLOCK, pos);
			}
			fill(helper, Blocks.POPPY, MIDDLE.above());
			// Standing on the ground, two blocks below the head; the click is from far above, where the air use finds nothing.
			try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_HOE, 1, 30).at(3.5, click ? 7.0 : 4.0, 3.5)) {
				if (click) {
					// On the plant it means the ground below it.
					wielder.click(MIDDLE.above(), Direction.UP);
				} else {
					wielder.release();
				}
				assertAir(helper, MIDDLE.above());
				helper.assertBlockPresent(click ? Blocks.FARMLAND : Blocks.GRASS_BLOCK, MIDDLE);
				check(helper, standing(helper, MIDDLE, 2, Blocks.FARMLAND) == (click ? 25 : 24), "tilled " + standing(helper, MIDDLE, 2, Blocks.FARMLAND));
				check(helper, wielder.fuel() == (click ? 5 : 6), "fuel " + wielder.fuel());
				check(helper, dropped(helper).stream().anyMatch(item -> item.getItem().is(Items.POPPY)), "the flower is lost");
			}
			dropped(helper).forEach(ItemEntity::discard);
		}
		helper.succeed();
	}

	@GameTest
	public void aHoeTillsInOrderUntilTheFuelEnds(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, 0, -2), MIDDLE.offset(2, 0, 2))) {
			fill(helper, Blocks.DIRT, pos);
		}
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_HOE, 1, 3).at(3.5, 7.0, 3.5)) {
			wielder.click(MIDDLE, Direction.UP);
			for (int z = -2; z <= 0; z++) {
				assertStands(helper, Blocks.FARMLAND, MIDDLE.offset(-2, 0, z));
			}
			check(helper, standing(helper, MIDDLE, 2, Blocks.FARMLAND) == 3 && wielder.fuel() == 0, "fuel " + wielder.fuel());
		}
		helper.succeed();
	}

	@GameTest
	public void aSwordStrikesAsFarAsTheLevelsPaidWithTheDamageOfTheCharge(GameTestHelper helper) {
		// Charge 2 paid in full reaches 4 blocks, one level of it 2.67: the ravager's side is 3.2 away.
		check(helper, struck(helper, Ee2Tools.DARK_MATTER_SWORD, 2, 40, 8, EntityTypes.RAVAGER, false) == 16.0F, "paid in full");
		check(helper, struck(helper, Ee2Tools.DARK_MATTER_SWORD, 2, 31, 15, EntityTypes.RAVAGER, false) == 0.0F, "one level paid");
		check(helper, struck(helper, Ee2Tools.RED_MATTER_SWORD, 3, 15, 15, EntityTypes.RAVAGER, true) == 0.0F, "nothing paid");
		check(helper, struck(helper, Ee2Tools.RED_MATTER_SWORD, 3, 48, 0, EntityTypes.RAVAGER, false) == 20.0F, "the red one");
		// What is no monster is struck only in the other mode, which the dark one follows too.
		check(helper, struck(helper, Ee2Tools.DARK_MATTER_SWORD, 2, 32, 0, EntityTypes.IRON_GOLEM, false) == 0.0F, "a golem in the first mode");
		check(helper, struck(helper, Ee2Tools.DARK_MATTER_SWORD, 2, 32, 0, EntityTypes.IRON_GOLEM, true) == 16.0F, "a golem in the second mode");
		helper.succeed();
	}

	/** The health a mob 4.2 blocks from the player loses to a release that leaves {@code fuelLeft}. */
	private static float struck(GameTestHelper helper, Item sword, int charge, int fuel, int fuelLeft, EntityType<? extends Mob> type, boolean everyone) {
		Mob mob = helper.spawnWithNoFreeWill(type, new Vec3(5.7, 3.0, 3.5));
		try (Wielder wielder = new Wielder(helper, sword, charge, fuel).at(1.5, 3.0, 3.5)) {
			wielder.modes().next(Mode.SWORD);
			if (everyone) {
				wielder.modes().next(Mode.SWORD);
			}
			wielder.release();
			check(helper, wielder.fuel() == fuelLeft, "fuel " + wielder.fuel() + " of " + fuel);
			return mob.getMaxHealth() - mob.getHealth();
		} finally {
			mob.discard();
		}
	}

	@GameTest
	public void onlyTheRedSwordChangesTheMode(GameTestHelper helper) {
		try (Wielder dark = new Wielder(helper, Ee2Tools.DARK_MATTER_SWORD, 0, 0); Wielder red = new Wielder(helper, Ee2Tools.RED_MATTER_SWORD, 0, 0)) {
			for (Wielder wielder : List.of(dark, red)) {
				wielder.extra();
				wielder.extra();
			}
			check(helper, !dark.modes().isOn(Mode.SWORD) && red.modes().isOn(Mode.SWORD), "modes");
		}
		helper.succeed();
	}

	@GameTest
	public void aSwordTakesACobwebWhole(GameTestHelper helper) {
		fill(helper, Blocks.COBWEB, MIDDLE);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_SWORD, 0, 0)) {
			wielder.mine(MIDDLE);
			check(helper, dropped(helper).stream().filter(item -> item.getItem().is(Items.COBWEB)).count() == 1, "no cobweb");
			check(helper, dropped(helper).stream().filter(item -> item.getItem().is(Items.STRING)).count() == 1, "no string");
		}
		helper.succeed();
	}

	@GameTest
	public void aSwordBlocksWhatArmourStopsFromEverySide(GameTestHelper helper) {
		blocks(helper, Ee2Tools.DARK_MATTER_SWORD);
		blocks(helper, Ee2Tools.RED_MATTER_SWORD);
		helper.succeed();
	}

	@GameTest
	public void aChargedSwordBlocksWhenTheClickLandsOnABlock(GameTestHelper helper) {
		fill(helper, Blocks.STONE, MIDDLE);
		for (Item weapon : List.of(Ee2Tools.DARK_MATTER_SWORD, Ee2Tools.RED_MATTER_SWORD, Ee2Tools.RED_KATAR)) {
			for (int charge = 0; charge <= 2; charge++) {
				try (Wielder wielder = new Wielder(helper, weapon, charge, 0)) {
					ServerPlayer player = wielder.player;
					// Before an item in the other hand, which stays as it is.
					player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
					wielder.useKey(MIDDLE);
					check(helper, player.isBlocking() && player.getUsedItemHand() == InteractionHand.MAIN_HAND, weapon + " with charge " + charge);
					assertAir(helper, MIDDLE.above());
					player.stopUsingItem();
					// In the other hand itself, behind an item that does nothing.
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
					player.setItemInHand(InteractionHand.OFF_HAND, wielder.tool);
					wielder.useKey(MIDDLE);
					check(helper, player.isBlocking() && player.getUsedItemHand() == InteractionHand.OFF_HAND, weapon + " in the other hand, charge " + charge);
				}
			}
		}
		// A katar's click that worked blocks as well.
		fill(helper, Blocks.OAK_LOG, MIDDLE);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_KATAR, 1, 9)) {
			wielder.useKey(MIDDLE);
			assertAir(helper, MIDDLE);
			check(helper, wielder.player.isBlocking(), "a katar after felling");
		}
		helper.succeed();
	}

	/** Of a blow of 11, (1 + 11) / 2 is left. */
	private static void blocks(GameTestHelper helper, Item sword) {
		try (Wielder wielder = new Wielder(helper, sword, 0, 0); Wielder enemy = new Wielder(helper, Items.STICK, 0, 0)) {
			ServerPlayer player = wielder.player;
			// Nothing hurts a player whose client is still loading the world.
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			DamageSources sources = helper.getLevel().damageSources();
			enemy.at(3.5, 5.0, 1.5);
			loses(helper, player, sources.playerAttack(enemy.player), 11.0F, "a blow before blocking");
			wielder.air();
			check(helper, player.isBlocking(), "not blocking");
			loses(helper, player, sources.playerAttack(enemy.player), 6.0F, "a blow from behind");
			enemy.at(3.5, 5.0, 5.5);
			loses(helper, player, sources.playerAttack(enemy.player), 6.0F, "a blow from the front");
			enemy.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
			loses(helper, player, sources.playerAttack(enemy.player), 6.0F, "a blow with an axe");
			loses(helper, player, sources.cactus(), 6.0F, "a cactus");
			loses(helper, player, sources.fall(), 11.0F, "a fall");
			check(helper, player.isBlocking() && !player.getCooldowns().isOnCooldown(wielder.tool), "the blows stopped it");
		}
	}

	/** Checks what a blow of 11 takes from {@code player}. */
	private static void loses(GameTestHelper helper, ServerPlayer player, DamageSource source, float expected, String blow) {
		player.setHealth(player.getMaxHealth());
		player.damageCooldownTime = 0;
		player.hurtServer(helper.getLevel(), source, 11.0F);
		float lost = player.getMaxHealth() - player.getHealth();
		check(helper, lost == expected, blow + " takes " + lost);
	}

	@GameTest
	public void shearsInTheAirTakePlantsWholeInOrderUntilTheFuelEnds(GameTestHelper helper) {
		for (Item shears : List.of(Ee2Tools.DARK_MATTER_SHEARS, Ee2Tools.RED_MATTER_SHEARS)) {
			// The head is in (3, 6, 3), the reach 3 blocks.
			fill(helper, Blocks.SPRUCE_LEAVES, new BlockPos(1, 6, 3));
			fill(helper, Blocks.COBWEB, new BlockPos(2, 4, 3));
			fill(helper, Blocks.FERN, new BlockPos(5, 6, 3));
			fill(helper, Blocks.VINE, new BlockPos(3, 2, 3));
			try (Wielder wielder = new Wielder(helper, shears, 1, 2)) {
				wielder.air();
				assertAir(helper, new BlockPos(1, 6, 3), new BlockPos(2, 4, 3));
				assertStands(helper, Blocks.FERN, new BlockPos(5, 6, 3));
				assertStands(helper, Blocks.VINE, new BlockPos(3, 2, 3));
				check(helper, wielder.fuel() == 0 && count(helper, Items.SPRUCE_LEAVES) == 1 && count(helper, Items.COBWEB) == 1,
						"fuel " + wielder.fuel() + ", balls " + contents(helper));
			}
			dropped(helper).forEach(ItemEntity::discard);
		}
		helper.succeed();
	}

	@GameTest
	public void aClickOfTheShearsWorksOnlyWithoutFuelAndLeavesADebt(GameTestHelper helper) {
		for (boolean red : new boolean[] {false, true}) {
			cube(helper, MIDDLE, 1, Blocks.COBWEB);
			// From far above, where the use in the air that follows finds nothing.
			try (Wielder wielder = new Wielder(helper, red ? Ee2Tools.RED_MATTER_SHEARS : Ee2Tools.DARK_MATTER_SHEARS, 1, 1).at(3.5, 12.0, 3.5)) {
				wielder.click(MIDDLE, Direction.UP);
				check(helper, standing(helper, MIDDLE, 1, Blocks.COBWEB) == 27 && wielder.fuel() == 1, "it works with fuel");
				PowerPayer.setFuel(wielder.tool, 0);
				wielder.click(MIDDLE, Direction.UP);
				check(helper, standing(helper, MIDDLE, 1, Blocks.COBWEB) == 0 && wielder.fuel() == -27, "fuel " + wielder.fuel());
				check(helper, count(helper, red ? Items.STRING : Items.COBWEB) == 27 && contents(helper).stream().distinct().count() == 1, "balls " + contents(helper));
			}
			dropped(helper).forEach(ItemEntity::discard);
		}
		helper.succeed();
	}

	@GameTest
	public void aPlantMinedWithShearsFallsWholeButTheyForgetItsKind(GameTestHelper helper) {
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_SHEARS, 0, 0)) {
			mines(helper, wielder, Blocks.SPRUCE_LEAVES, Items.OAK_LEAVES);
			mines(helper, wielder, Blocks.FERN, Items.DEAD_BUSH);
			mines(helper, wielder, Blocks.VINE, Items.VINE);
			mines(helper, wielder, Blocks.COBWEB, Items.COBWEB);
		}
		helper.succeed();
	}

	/** Checks that {@code block}, mined, gives one {@code whole}, whatever else it gives, and not itself if that is another. */
	private static void mines(GameTestHelper helper, Wielder wielder, Block block, Item whole) {
		fill(helper, Blocks.STONE, MIDDLE.north());
		fill(helper, block, MIDDLE);
		wielder.mine(MIDDLE);
		List<ItemStack> given = dropped(helper).stream().map(ItemEntity::getItem).toList();
		check(helper, given.stream().filter(stack -> stack.is(whole)).count() == 1, block + " gives " + given);
		check(helper, whole == block.asItem() || given.stream().noneMatch(stack -> stack.is(block.asItem())), block + " gives " + given);
		dropped(helper).forEach(ItemEntity::discard);
	}

	@GameTest
	public void shearsHitASheepForItsWool(GameTestHelper helper) {
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_SHEARS, 0, 0).at(2.5, 3.0, 1.5)) {
			Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new Vec3(3.5, 3.0, 3.5));
			sheep.setColor(DyeColor.LIME);
			wielder.player.attack(sheep);
			check(helper, sheep.isSheared() && sheep.getHealth() == sheep.getMaxHealth(), "health " + sheep.getHealth());
			int wool = fallen(helper, Items.WOOL.pick(DyeColor.LIME));
			check(helper, wool == 3 || wool == 4, wool + " wool");
			// A second hit finds no wool, a charge without fuel shears nothing, and 10 units pay a level.
			sheep.damageCooldownTime = 0;
			wielder.player.attack(sheep);
			check(helper, fallen(helper, Items.WOOL.pick(DyeColor.LIME)) == wool, "wool from a sheared sheep");
			sheep.setSheared(false);
			wielder.tool.set(Ee2Components.CHARGE, 2);
			PowerPayer.setFuel(wielder.tool, 9);
			sheep.damageCooldownTime = 0;
			wielder.player.attack(sheep);
			check(helper, !sheep.isSheared() && wielder.fuel() == 9, "sheared without fuel");
			PowerPayer.setFuel(wielder.tool, 15);
			sheep.damageCooldownTime = 0;
			wielder.player.attack(sheep);
			check(helper, sheep.isSheared() && wielder.fuel() == 5, "fuel " + wielder.fuel());
		}
		helper.succeed();
	}

	@GameTest
	public void shearsMayBringOneMoreSheepOfTheSameColour(GameTestHelper helper) {
		fill(helper, Blocks.STONE, new BlockPos(4, 2, 5));
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MATTER_SHEARS, 3, 0).at(2.5, 3.0, 1.5)) {
			Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new Vec3(3.5, 3.0, 3.5));
			sheep.setColor(DyeColor.PINK);
			List<Sheep> clones = List.of();
			// 6 in 100 each time: none in 500 has a chance of one in ten million millions.
			for (int i = 0; i < 500 && clones.isEmpty(); i++) {
				PowerPayer.setFuel(wielder.tool, 30);
				sheep.setSheared(false);
				sheep.damageCooldownTime = 0;
				wielder.player.attack(sheep);
				clones = helper.getLevel().getEntitiesOfClass(Sheep.class, new AABB(helper.absolutePos(MIDDLE)).inflate(9.0), other -> other != sheep);
			}
			dropped(helper).forEach(ItemEntity::discard);
			check(helper, clones.size() == 1, clones.size() + " clones");
			Sheep clone = clones.getFirst();
			Vec3 at = helper.absoluteVec(new Vec3(4.5, 3.0, 5.5));
			check(helper, clone.getColor() == DyeColor.PINK && !clone.isBaby() && Math.abs(clone.getX() - at.x) < 0.01 && Math.abs(clone.getZ() - at.z) < 0.01,
					"clone at " + clone.position());
			clone.discard();
		}
		helper.succeed();
	}

	@GameTest
	public void shearsTurnAMooshroomIntoACow(GameTestHelper helper) {
		for (int charge = 0; charge <= 1; charge++) {
			try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_SHEARS, charge, 10).at(2.5, 3.0, 1.5)) {
				MushroomCow mooshroom = helper.spawnWithNoFreeWill(EntityTypes.MOOSHROOM, new Vec3(3.5, 3.0, 3.5));
				mooshroom.setHealth(6.0F);
				wielder.player.attack(mooshroom);
				List<Cow> cows = helper.getLevel().getEntitiesOfClass(Cow.class, new AABB(helper.absolutePos(MIDDLE)).inflate(3.0));
				check(helper, mooshroom.isRemoved() && cows.size() == 1 && cows.getFirst().getHealth() == 5.0F, "cows " + cows);
				// With charge the mushrooms are lost.
				check(helper, fallen(helper, Items.RED_MUSHROOM) == (charge == 0 ? 5 : 0), fallen(helper, Items.RED_MUSHROOM) + " mushrooms");
				check(helper, wielder.fuel() == (charge == 0 ? 10 : 0), "fuel " + wielder.fuel());
				cows.forEach(Cow::discard);
				dropped(helper).forEach(ItemEntity::discard);
			}
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void anAnimalKilledByTheHitIsStillShearedOnce(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(7, 2, 7))) {
			fill(helper, Blocks.STONE, pos);
		}
		AABB around = new AABB(helper.absolutePos(MIDDLE)).inflate(7.0);
		try (Wielder wielder = new Wielder(helper, Ee2Tools.DARK_MATTER_SHEARS, 0, 0).at(2.5, 3.0, 1.5)) {
			Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new Vec3(3.5, 3.0, 3.5));
			sheep.setColor(DyeColor.LIME);
			sheep.setHealth(1.0F);
			MushroomCow mooshroom = helper.spawnWithNoFreeWill(EntityTypes.MOOSHROOM, new Vec3(5.5, 3.0, 3.5));
			mooshroom.setHealth(1.0F);
			for (int hit = 0; hit < 2; hit++) {
				sheep.damageCooldownTime = 0;
				wielder.player.attack(sheep);
				wielder.player.attack(mooshroom);
			}
			check(helper, sheep.isDeadOrDying() && sheep.isSheared(), "the sheep is not sheared");
			List<Cow> cows = helper.getLevel().getEntitiesOfClass(Cow.class, around);
			check(helper, mooshroom.isRemoved() && cows.size() == 1 && cows.getFirst().isDeadOrDying(), "cows " + cows);
		}
		// The one wool of its death besides the three or four of the shears.
		int wool = fallen(helper, Items.WOOL.pick(DyeColor.LIME));
		int beef = fallen(helper, Items.BEEF);
		check(helper, wool == 4 || wool == 5, wool + " wool");
		check(helper, fallen(helper, Items.RED_MUSHROOM) == 5, fallen(helper, Items.RED_MUSHROOM) + " mushrooms");
		helper.runAfterDelay(30, () -> {
			check(helper, helper.getLevel().getEntitiesOfClass(Cow.class, around).isEmpty() && helper.getLevel().getEntitiesOfClass(Sheep.class, around).isEmpty(),
					"an animal is still there");
			check(helper, fallen(helper, Items.RED_MUSHROOM) == 5 && fallen(helper, Items.BEEF) == beef, "the cow gave something more");
			helper.succeed();
		});
	}

	/** How many of {@code item} lie outside the loot balls. */
	private static int fallen(GameTestHelper helper, Item item) {
		return dropped(helper).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	@GameTest
	public void aKatarWorksByTheBlockClickedAndThenBlocks(GameTestHelper helper) {
		fill(helper, Blocks.BIRCH_LEAVES, MIDDLE, MIDDLE.offset(3, 3, 3));
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_KATAR, 1, 2).at(3.5, 12.0, 3.5)) {
			// Unlike the shears it works with fuel.
			check(helper, wielder.click(MIDDLE, Direction.UP) == InteractionResult.PASS, "the click ends the use");
			assertAir(helper, MIDDLE, MIDDLE.offset(3, 3, 3));
			check(helper, wielder.fuel() == 0 && count(helper, Items.BIRCH_LEAVES) == 2, "fuel " + wielder.fuel());

			fill(helper, Blocks.OAK_LOG, MIDDLE, MIDDLE.above(3), MIDDLE.above(4));
			PowerPayer.setFuel(wielder.tool, 9);
			wielder.click(MIDDLE, Direction.UP);
			assertAir(helper, MIDDLE, MIDDLE.above(3));
			assertStands(helper, Blocks.OAK_LOG, MIDDLE.above(4));
			check(helper, wielder.fuel() == 7, "fuel " + wielder.fuel());

			fill(helper, Blocks.DIRT, MIDDLE, MIDDLE.east(2));
			fill(helper, Blocks.STONE, MIDDLE.above());
			wielder.click(MIDDLE, Direction.UP);
			assertStands(helper, Blocks.DIRT, MIDDLE.east(2));
			fill(helper, Blocks.AIR, MIDDLE.above());
			wielder.click(MIDDLE, Direction.UP);
			assertStands(helper, Blocks.FARMLAND, MIDDLE);
			assertStands(helper, Blocks.FARMLAND, MIDDLE.east(2));
			check(helper, wielder.fuel() == 5, "fuel " + wielder.fuel());

			wielder.tool.set(Ee2Components.CHARGE, 0);
			fill(helper, Blocks.DIRT, MIDDLE);
			wielder.click(MIDDLE, Direction.UP);
			assertStands(helper, Blocks.FARMLAND, MIDDLE);
			check(helper, wielder.fuel() == 5, "a block tilled without charge costs");
			mines(helper, wielder, Blocks.SPRUCE_LEAVES, Items.SPRUCE_LEAVES);
			mines(helper, wielder, Blocks.FERN, Items.FERN);
		}
		blocks(helper, Ee2Tools.RED_KATAR);
		helper.succeed();
	}

	@GameTest
	public void aKatarStrikesAndShearsWithItsOwnNumbers(GameTestHelper helper) {
		check(helper, struck(helper, Ee2Tools.RED_KATAR, 4, 64, 0, EntityTypes.RAVAGER, false) == 31.0F, "the damage");
		check(helper, struck(helper, Ee2Tools.RED_KATAR, 4, 64, 0, EntityTypes.IRON_GOLEM, true) == 31.0F, "the damage in the second mode");
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_KATAR, 4, 40).at(2.5, 3.0, 1.5)) {
			wielder.extra();
			wielder.extra();
			check(helper, wielder.modes().isOn(Mode.SWORD), "the mode");
			Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new Vec3(3.5, 3.0, 3.5));
			sheep.setColor(DyeColor.WHITE);
			wielder.player.attack(sheep);
			int wool = fallen(helper, Items.WOOL.pick(DyeColor.WHITE));
			check(helper, sheep.isAlive() && sheep.isSheared() && wielder.fuel() == 0 && (wool == 5 || wool == 6), wool + " wool, fuel " + wielder.fuel());
		}
		helper.succeed();
	}

	@GameTest
	public void aMorningStarWorksByTheBlockClicked(GameTestHelper helper) {
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MORNING_STAR, 1, 0).at(3.5, 12.0, 3.5)) {
			fill(helper, Blocks.COAL_ORE, MIDDLE, MIDDLE.east());
			wielder.click(MIDDLE, Direction.UP);
			assertAir(helper, MIDDLE, MIDDLE.east());
			check(helper, wielder.fuel() == 0, "the vein costs");

			// Stone: the box, earth in it too, at a unit a block.
			cube(helper, MIDDLE, 1, Blocks.DIRT);
			fill(helper, Blocks.STONE, MIDDLE);
			PowerPayer.setFuel(wielder.tool, 30);
			wielder.click(MIDDLE, Direction.UP);
			check(helper, wielder.fuel() == 12 && standing(helper, MIDDLE, 1, Blocks.DIRT) == 9, "fuel " + wielder.fuel());

			// Earth: the square, stone in it too, for nothing.
			cube(helper, MIDDLE, 1, Blocks.STONE);
			fill(helper, Blocks.DIRT, MIDDLE);
			wielder.click(MIDDLE, Direction.UP);
			check(helper, wielder.fuel() == 12 && standing(helper, MIDDLE, 1, Blocks.STONE) == 18, "fuel " + wielder.fuel());

			// Neither the release nor a use in the air does anything.
			wielder.at(3.5, 1.4, 3.5);
			fill(helper, Blocks.COAL_ORE, MIDDLE);
			wielder.release();
			wielder.air();
			assertStands(helper, Blocks.COAL_ORE, MIDDLE);
		}
		helper.succeed();
	}

	@GameTest
	public void aMorningStarGoesRoundFiveModes(GameTestHelper helper) {
		try (Wielder wielder = new Wielder(helper, Ee2Tools.RED_MORNING_STAR, 0, 0)) {
			int[] taken = {8, 2, 2, 2, 0, 8};
			int[] tool = {0, 1, 2, 3, 0, 0};
			for (int press = 0; press < taken.length; press++) {
				wielder.extra();
				check(helper, wielder.modes().get(Mode.TOOL) == tool[press] && wielder.modes().isOn(Mode.HAMMER) == (taken[press] == 8), "modes after press " + press);
				cube(helper, MIDDLE, 2, Blocks.STONE);
				wielder.mine(MIDDLE);
				check(helper, standing(helper, MIDDLE, 2, Blocks.STONE) == 124 - taken[press], "press " + press + " leaves " + standing(helper, MIDDLE, 2, Blocks.STONE));
			}
		}
		helper.succeed();
	}

	@GameTest
	public void aLootBallOpensWhenTouchedWithRoomOrWithout(GameTestHelper helper) {
		// No free slot, one free slot, and all of them.
		touches(helper, 0, 0, 13);
		touches(helper, 1, 10, 3);
		touches(helper, 36, 13, 0);
		helper.succeed();
	}

	/** A player with {@code free} slots touches a ball of 10 apples and 3 emeralds: how many of the 13 are kept, and how many fall. */
	private static void touches(GameTestHelper helper, int free, int kept, int fallen) {
		try (Wielder wielder = new Wielder(helper, Items.STONE, 0, 0).at(3.5, 3.0, 3.5)) {
			Inventory inventory = wielder.player.getInventory();
			for (int slot = 0; slot < 36; slot++) {
				inventory.setItem(slot, slot < free ? ItemStack.EMPTY : new ItemStack(Items.STONE, 64));
			}
			ItemEntity ball = new ItemEntity(helper.getLevel(), wielder.player.getX(), wielder.player.getY(), wielder.player.getZ(),
					LootBallItem.of(List.of(new ItemStack(Items.APPLE, 10), new ItemStack(Items.EMERALD, 3))));
			helper.getLevel().addFreshEntity(ball);
			ball.playerTouch(wielder.player);
			check(helper, ball.isRemoved() && balls(helper).isEmpty() && inventory.countItem(Ee2Bag.LOOT_BALL) == 0, "the ball is still there");
			int inside = inventory.countItem(Items.APPLE) + inventory.countItem(Items.EMERALD);
			int outside = fallen(helper, Items.APPLE) + fallen(helper, Items.EMERALD);
			check(helper, inside == kept && outside == fallen, free + " free slots: " + inside + " kept, " + outside + " fallen");
			// Touched again, it has nothing left to give.
			ball.playerTouch(wielder.player);
			check(helper, inventory.countItem(Items.APPLE) + inventory.countItem(Items.EMERALD) == kept, "given twice");
			dropped(helper).forEach(ItemEntity::discard);
		}
	}

	private static void fill(GameTestHelper helper, Block block, BlockPos... places) {
		for (BlockPos pos : places) {
			helper.getLevel().setBlock(helper.absolutePos(pos), block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static void cube(GameTestHelper helper, BlockPos middle, int radius, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-radius, -radius, -radius), middle.offset(radius, radius, radius))) {
			fill(helper, block, pos);
		}
	}

	private static int standing(GameTestHelper helper, BlockPos middle, int radius, Block block) {
		int standing = 0;
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-radius, -radius, -radius), middle.offset(radius, radius, radius))) {
			standing += helper.getBlockState(pos).is(block) ? 1 : 0;
		}
		return standing;
	}

	private static void assertAir(GameTestHelper helper, BlockPos... places) {
		for (BlockPos pos : places) {
			helper.assertBlockPresent(Blocks.AIR, pos);
		}
	}

	private static void assertStands(GameTestHelper helper, Block block, BlockPos pos) {
		helper.assertBlockPresent(block, pos);
	}

	private static List<ItemEntity> dropped(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(7.0));
	}

	/** The loot balls lying in the test. */
	private static List<ItemEntity> balls(GameTestHelper helper) {
		return dropped(helper).stream().filter(item -> item.getItem().getItem() instanceof LootBallItem).toList();
	}

	private static List<ItemStack> contents(GameTestHelper helper) {
		return balls(helper).stream().flatMap(ball -> LootBallItem.contents(ball.getItem()).stream()).toList();
	}

	/** How many of {@code item} the loot balls hold. */
	private static int count(GameTestHelper helper, Item item) {
		return contents(helper).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}
}
