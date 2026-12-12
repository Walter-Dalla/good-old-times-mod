package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.Ic2Laser;
import com.goodoldtimes.ic2.MiningLaserEntity;
import com.goodoldtimes.ic2.MiningLaserItem;
import com.goodoldtimes.ic2.item.LaserRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 item keys and the mining laser. */
public class Ic2LaserGameTests {
	/** Each payload replaces the player's keys; a player who never sent one has none down. */
	@GameTest
	public void keyStateOfAPlayerIsWhatTheLastPayloadSaid(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			for (Ic2Keys.Key key : Ic2Keys.Key.values()) {
				check(helper, !Ic2Keys.isDown(player, key), key + " down before any payload");
			}
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH, Ic2Keys.Key.BOOST), context(helper, player));
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch not down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.BOOST), "boost not down");
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.ALT), "alt down");

			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.ALT, Ic2Keys.Key.JUMP, Ic2Keys.Key.FORWARD), context(helper, player));
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch still down");
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.BOOST), "boost still down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.ALT), "alt not down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.JUMP), "jump not down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.FORWARD), "forward not down");

			Ic2Keys.receive(Ic2Keys.KeysPayload.of(), context(helper, player));
			for (Ic2Keys.Key key : Ic2Keys.Key.values()) {
				check(helper, !Ic2Keys.isDown(player, key), key + " down after an empty payload");
			}
		} finally {
			Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** The server forgets a player's keys when the player's connection ends. */
	@GameTest
	public void keyStateIsDroppedWhenThePlayerLeaves(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH), context(helper, player));
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch not down");
			Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch still down after leaving");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** A beam starts here, in the middle of the first block of a row along +z. */
	private static final Vec3 START = new Vec3(0.5, 2.5, 0.5);

	/** One beam of {@code mode} from {@link #START}, heading south (+z, yaw 0, pitch 0), without an owner. */
	private static MiningLaserEntity fireSouth(GameTestHelper helper, LaserRule.Mode mode) {
		return MiningLaserEntity.fire(helper.getLevel(), null, mode, helper.absoluteVec(START), 0.0f, 0.0f);
	}

	private static BlockPos row(int z) {
		return new BlockPos(0, 2, z);
	}

	/**
	 * A mining beam (power 5) breaks three stones in a row (0.63 each) and ends on the obsidian
	 * behind them, which it never breaks; the stone after the obsidian stays.
	 */
	@GameTest
	public void beamBreaksStoneAndStopsAtObsidian(GameTestHelper helper) {
		for (int z = 1; z <= 3; z++) {
			helper.setBlock(row(z), Blocks.STONE);
		}
		helper.setBlock(row(4), Blocks.OBSIDIAN);
		helper.setBlock(row(5), Blocks.STONE);
		fireSouth(helper, LaserRule.Mode.MINING);
		helper.startSequence().thenExecuteAfter(10, () -> {
			for (int z = 1; z <= 3; z++) {
				helper.assertBlockPresent(Blocks.AIR, row(z));
			}
			helper.assertBlockPresent(Blocks.OBSIDIAN, row(4));
			helper.assertBlockPresent(Blocks.STONE, row(5));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** A low-focus beam may break one block: the first stone goes, the second stays. */
	@GameTest
	public void lowFocusBeamBreaksOneBlock(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.STONE);
		helper.setBlock(row(2), Blocks.STONE);
		fireSouth(helper, LaserRule.Mode.LOW_FOCUS);
		helper.startSequence().thenExecuteAfter(10, () -> {
			helper.assertBlockPresent(Blocks.AIR, row(1));
			helper.assertBlockPresent(Blocks.STONE, row(2));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/**
	 * The beam's ray does not see fluids, as in the original: a beam crosses lava (paying only the
	 * 0.5 of an empty step) and breaks the stone behind it. Checked before the lava flows (30 ticks).
	 */
	@GameTest
	public void beamCrossesLava(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.STONE);
		helper.setBlock(row(2), Blocks.LAVA);
		helper.setBlock(row(3), Blocks.STONE);
		helper.setBlock(row(4), Blocks.OBSIDIAN);
		fireSouth(helper, LaserRule.Mode.MINING);
		helper.startSequence().thenExecuteAfter(8, () -> {
			helper.assertBlockNotPresent(Blocks.STONE, row(1));
			helper.assertBlockNotPresent(Blocks.STONE, row(3));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** A beam that moves into water vanishes there: the stone behind the water stays. */
	@GameTest
	public void waterEndsTheBeam(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.STONE);
		helper.setBlock(row(2), Blocks.WATER);
		helper.setBlock(row(3), Blocks.STONE);
		fireSouth(helper, LaserRule.Mode.MINING);
		helper.startSequence().thenExecuteAfter(8, () -> {
			helper.assertBlockNotPresent(Blocks.STONE, row(1));
			helper.assertBlockPresent(Blocks.STONE, row(3));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/**
	 * An explosive beam that moves into water vanishes without exploding: the glass right behind
	 * the water, which any explosion there would break, stays.
	 */
	@GameTest
	public void explosiveBeamVanishesInWaterWithoutExploding(GameTestHelper helper) {
		helper.setBlock(row(2), Blocks.WATER);
		helper.setBlock(row(3), Blocks.GLASS);
		fireSouth(helper, LaserRule.Mode.EXPLOSIVE);
		helper.startSequence().thenExecuteAfter(8, () -> {
			helper.assertBlockPresent(Blocks.GLASS, row(3));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** A pig with no will of its own standing on stone at {@code pos}, in the beam's row. */
	private static Pig pigAt(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.STONE);
		return helper.spawnWithNoFreeWill(EntityTypes.PIG, pos);
	}

	/**
	 * A mining beam reaches the pig on its second step, with 4.5 power left: the pig takes 4 and
	 * burns, and the beam ends there (the stone behind the pig stays).
	 */
	@GameTest
	public void beamHurtsAndBurnsTheFirstEntity(GameTestHelper helper) {
		Pig pig = pigAt(helper, row(3));
		helper.setBlock(row(5), Blocks.STONE);
		fireSouth(helper, LaserRule.Mode.MINING);
		helper.startSequence().thenExecuteAfter(4, () -> {
			check(helper, pig.getHealth() <= pig.getMaxHealth() - 4.0f, "pig health " + pig.getHealth());
			check(helper, pig.isOnFire(), "pig not burning");
			helper.assertBlockPresent(Blocks.STONE, row(5));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** The beam starts inside its owner and passes through it in its first ticks: the pig is unharmed, the stone breaks. */
	@GameTest
	public void ownerIsNotHitByItsOwnBeam(GameTestHelper helper) {
		Pig pig = pigAt(helper, row(0));
		helper.setBlock(row(2), Blocks.STONE);
		MiningLaserEntity.fire(helper.getLevel(), pig, LaserRule.Mode.MINING, helper.absoluteVec(START), 0.0f, 0.0f);
		helper.startSequence().thenExecuteAfter(6, () -> {
			check(helper, pig.getHealth() == pig.getMaxHealth(), "owner hurt: " + pig.getHealth());
			check(helper, !pig.isOnFire(), "owner burning");
			helper.assertBlockNotPresent(Blocks.STONE, row(2));
		}).thenSucceed();
	}

	/** TNT in the way is lit, not dropped: the block goes and a primed TNT appears (removed before it explodes). */
	@GameTest
	public void beamLightsTnt(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.TNT);
		fireSouth(helper, LaserRule.Mode.LOW_FOCUS);
		helper.startSequence().thenExecuteAfter(3, () -> {
			int primed = helper.getEntities(EntityTypes.TNT).size();
			helper.killAllEntitiesOfClass(PrimedTnt.class);
			helper.assertBlockNotPresent(Blocks.TNT, row(1));
			check(helper, primed == 1, "primed TNT: " + primed);
			check(helper, count(helper, Items.TNT) == 0, "TNT dropped as an item");
		}).thenSucceed();
	}

	/** Items lying in the structure, of {@code item}. */
	private static int count(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * Super-heat on cobblestone puts its smelting result, stone, in its place and spends the
	 * beam's power: the dirt behind stays.
	 */
	@GameTest
	public void superHeatPutsASmeltedBlockInPlace(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.COBBLESTONE);
		helper.setBlock(row(2), Blocks.DIRT);
		fireSouth(helper, LaserRule.Mode.SUPER_HEAT);
		helper.startSequence().thenExecuteAfter(6, () -> {
			helper.assertBlockPresent(Blocks.STONE, row(1));
			helper.assertBlockPresent(Blocks.DIRT, row(2));
			check(helper, count(helper, Items.COBBLESTONE) == 0, "cobblestone dropped");
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** Super-heat on iron ore: the raw iron smelts to an ingot, which is not a block, so it drops and the ore goes. */
	@GameTest
	public void superHeatDropsASmeltedItem(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.IRON_ORE);
		fireSouth(helper, LaserRule.Mode.SUPER_HEAT);
		helper.startSequence().thenExecuteAfter(4, () -> {
			helper.assertBlockPresent(Blocks.AIR, row(1));
			check(helper, count(helper, Items.IRON_INGOT) == 1, "iron ingots: " + count(helper, Items.IRON_INGOT));
			check(helper, count(helper, Items.RAW_IRON) == 0, "raw iron dropped");
		}).thenSucceed();
	}

	/** Super-heat on wood: the logs vanish, leaving neither logs nor charcoal, and the beam goes on through both. */
	@GameTest
	public void superHeatBurnsWoodAway(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.OAK_LOG);
		helper.setBlock(row(2), Blocks.OAK_LOG);
		fireSouth(helper, LaserRule.Mode.SUPER_HEAT);
		helper.startSequence().thenExecuteAfter(4, () -> {
			helper.assertBlockNotPresent(Blocks.OAK_LOG, row(1));
			helper.assertBlockNotPresent(Blocks.OAK_LOG, row(2));
			check(helper, count(helper, Items.OAK_LOG) == 0, "logs dropped");
			check(helper, count(helper, Items.CHARCOAL) == 0, "charcoal dropped");
		}).thenSucceed();
	}

	/**
	 * An explosive beam explodes where it touches the first block. The block is glass, which a
	 * beam never breaks but an explosion does: a beam that only stopped would leave it.
	 */
	@GameTest
	public void explosiveBeamExplodesAtTheFirstBlock(GameTestHelper helper) {
		helper.setBlock(row(3), Blocks.GLASS);
		fireSouth(helper, LaserRule.Mode.EXPLOSIVE);
		helper.startSequence().thenExecuteAfter(10, () -> {
			helper.assertBlockPresent(Blocks.AIR, row(3));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** A player standing at (1, 1, 1) of the structure, eyes 2.62 up, holding a full laser in {@code mode}. */
	private static Player laserHolder(GameTestHelper helper, LaserRule.Mode mode) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(player, new Vec3(1.5, 1.0, 1.5));
		ItemStack laser = Ic2Electric.charged(Ic2Laser.MINING_LASER);
		laser.set(Ic2Laser.LASER_MODE, mode.ordinal());
		player.setItemInHand(InteractionHand.MAIN_HAND, laser);
		return player;
	}

	private static int spent(Player player) {
		return LaserRule.CAPACITY - Ic2Electric.charge(player.getMainHandItem());
	}

	/** A right-click on the block at {@code pos} (relative), on its north face. */
	private static UseOnContext clickOn(GameTestHelper helper, Player player, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
	}

	/**
	 * Each mode fired once spends the cost of {@link LaserRule.Mode#cost()}: 1250, 100, 5000, 3000,
	 * 2500, 10000 and 5000. Horizontal spends only from a click on a block at eye height; in the
	 * air, or at a block too far below the eyes, it spends nothing.
	 */
	@GameTest
	public void eachModeSpendsItsCost(GameTestHelper helper) {
		int[] expected = {1250, 100, 5000, 3000, 2500, 10000, 5000};
		for (LaserRule.Mode mode : LaserRule.Mode.values()) {
			check(helper, mode.cost() == expected[mode.ordinal()], mode + " costs " + mode.cost());
			Player player = laserHolder(helper, mode);
			if (mode == LaserRule.Mode.HORIZONTAL) {
				Ic2Laser.MINING_LASER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
				check(helper, spent(player) == 0, "horizontal in the air spent " + spent(player));
				helper.setBlock(new BlockPos(1, 5, 3), Blocks.STONE);
				Ic2Laser.MINING_LASER.useOn(clickOn(helper, player, new BlockPos(1, 5, 3)));
				check(helper, spent(player) == 0, "horizontal at a block too high spent " + spent(player));
				helper.setBlock(new BlockPos(1, 2, 3), Blocks.STONE);
				Ic2Laser.MINING_LASER.useOn(clickOn(helper, player, new BlockPos(1, 2, 3)));
			} else {
				Ic2Laser.MINING_LASER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			}
			check(helper, spent(player) == mode.cost(), mode + " spent " + spent(player) + ", not " + mode.cost());
			helper.killAllEntitiesOfClass(MiningLaserEntity.class);
		}
		helper.succeed();
	}

	/**
	 * With the mode switch key down, seven right-clicks walk the seven modes and come back to the
	 * first, firing nothing and spending nothing.
	 */
	@GameTest
	public void modeSwitchKeyCyclesTheSevenModes(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			ItemStack laser = Ic2Electric.charged(Ic2Laser.MINING_LASER);
			player.setItemInHand(InteractionHand.MAIN_HAND, laser);
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH), context(helper, player));
			LaserRule.Mode[] modes = LaserRule.Mode.values();
			check(helper, MiningLaserItem.mode(laser) == LaserRule.Mode.MINING, "a new laser is in " + MiningLaserItem.mode(laser));
			for (int click = 1; click <= modes.length; click++) {
				Ic2Laser.MINING_LASER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
				LaserRule.Mode expected = modes[click % modes.length];
				check(helper, MiningLaserItem.mode(player.getMainHandItem()) == expected,
						"click " + click + ": " + MiningLaserItem.mode(player.getMainHandItem()) + ", not " + expected);
			}
			check(helper, Ic2Electric.charge(player.getMainHandItem()) == LaserRule.CAPACITY, "switching spent charge");
			check(helper, helper.getEntities(Ic2Laser.BEAM).isEmpty(), "switching fired a beam");
		} finally {
			Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** One scatter shot spends 10000 and fires 25 beams. */
	@GameTest
	public void scatterFiresTwentyFiveBeams(GameTestHelper helper) {
		Player player = laserHolder(helper, LaserRule.Mode.SCATTER);
		Ic2Laser.MINING_LASER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		int beams = helper.getEntities(Ic2Laser.BEAM).size();
		helper.killAllEntitiesOfClass(MiningLaserEntity.class);
		check(helper, beams == 25, "scatter fired " + beams + " beams");
		check(helper, spent(player) == 10000, "scatter spent " + spent(player));
		helper.succeed();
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
				// the receiver answers nothing
				return null;
			}
		};
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
