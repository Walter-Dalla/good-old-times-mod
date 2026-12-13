package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.ChainsawItem;
import com.goodoldtimes.ic2.Ic2Advancements;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.MiningLaserEntity;
import com.goodoldtimes.ic2.QuantumArmorItem;
import com.goodoldtimes.ic2.TerraformerBlueprintItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;

/**
 * In-world checks of the IndustrialCraft 2 advancement area
 * ({@code docs/modpack/industrialcraft-2-conquistas.md}): the special advancements reach a real
 * advancement of the tab when the mod's code awards them.
 */
public class Ic2AdvancementGameTests {
	private static final BlockPos TARGET = new BlockPos(2, 1, 2);

	/**
	 * A charged chainsaw hit that leaves a full-health creeper alive grants nothing; one that kills
	 * a creeper at 1 health grants {@code kill_creeper_chainsaw}. The mock player's attack is not
	 * recharged, so each hit is a weak one (a fifth of the charged 10), which is still enough for
	 * 1 health.
	 */
	@GameTest
	public void chainsawKillOfACreeperGrantsTheAdvancement(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemInHand(InteractionHand.MAIN_HAND, Ic2Electric.charged(Ic2Tools.CHAINSAW));
			Creeper healthy = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, TARGET);
			player.attack(healthy);
			check(helper, !healthy.isDeadOrDying(), "a full-health creeper died of one hit");
			check(helper, !done(helper, player, ChainsawItem.CREEPER_ADVANCEMENT), "granted for a creeper left alive");

			Creeper weak = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, TARGET.east(2));
			weak.setHealth(1.0F);
			player.attack(weak);
			check(helper, weak.isDeadOrDying(), "the weak creeper is alive");
			check(helper, done(helper, player, ChainsawItem.CREEPER_ADVANCEMENT), "not granted for the creeper killed");
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/** A name with no advancement behind it neither fails nor grants anything of the tab. */
	@GameTest
	public void awardOfAnUnknownNameDoesNothing(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			Ic2Advancements.award(player, "no_such_advancement");
			for (AdvancementHolder holder : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
				String path = holder.id().getPath();
				if (holder.id().getNamespace().equals(GoodOldTimes.MOD_ID) && path.startsWith("ic2/") && !path.equals("ic2/root")) {
					check(helper, !player.getAdvancements().getOrStartProgress(holder).isDone(), "granted " + holder.id());
				}
			}
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/**
	 * The laser's condition: a hit that leaves the ender dragon dead counts, through the dragon or
	 * any of its parts; a live dragon or another entity does not. A dragon that is not sitting
	 * takes the killing blow at 1 health in its dying phase.
	 */
	@GameTest
	public void laserKillConditionSeesTheDragonAndItsParts(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			EnderDragon dragon = helper.spawnWithNoFreeWill(EntityTypes.ENDER_DRAGON, TARGET.above(4));
			EnderDragonPart part = dragon.getSubEntities()[0];
			check(helper, !MiningLaserEntity.killsDragon(dragon), "a live dragon counted");
			check(helper, !MiningLaserEntity.killsDragon(part), "a live dragon's part counted");
			Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, TARGET);
			pig.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 100.0F);
			check(helper, !MiningLaserEntity.killsDragon(pig), "a dead pig counted");

			dragon.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
			check(helper, MiningLaserEntity.killsDragon(dragon), "the killed dragon did not count");
			for (EnderDragonPart each : dragon.getSubEntities()) {
				check(helper, MiningLaserEntity.killsDragon(each), "the killed dragon's part " + each.name + " did not count");
			}
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/**
	 * The worn quantum helmet's tick: at food level 0 with less than the feeding cost the player
	 * gets {@code starve_with_q_helmet}; with the cost in it the helmet feeds instead, and at food
	 * level 1 nothing is granted.
	 */
	@GameTest
	public void emptyQuantumHelmetAtFoodZeroGrantsTheAdvancement(GameTestHelper helper) {
		ServerPlayer charged = helper.makeMockServerPlayerInLevel();
		ServerPlayer fed = helper.makeMockServerPlayerInLevel();
		ServerPlayer starving = helper.makeMockServerPlayerInLevel();
		try {
			check(helper, !helmetTick(helper, charged, Ic2Electric.charged(Ic2Armor.QUANTUM_HELMET), 0), "granted with a charged helmet");
			check(helper, charged.getFoodData().getFoodLevel() > 0, "the charged helmet did not feed");
			check(helper, !helmetTick(helper, fed, new ItemStack(Ic2Armor.QUANTUM_HELMET), 1), "granted at food level 1");
			check(helper, helmetTick(helper, starving, new ItemStack(Ic2Armor.QUANTUM_HELMET), 0), "not granted at food 0 with no charge");
		} finally {
			leave(helper, charged);
			leave(helper, fed);
			leave(helper, starving);
		}
		helper.succeed();
	}

	/** One server tick of {@code helmet} worn by the player at {@code food}; whether the starve advancement is then done. */
	private static boolean helmetTick(GameTestHelper helper, ServerPlayer player, ItemStack helmet, int food) {
		player.setItemSlot(EquipmentSlot.HEAD, helmet);
		player.getFoodData().setFoodLevel(food);
		helmet.getItem().inventoryTick(helmet, helper.getLevel(), player, EquipmentSlot.HEAD);
		return done(helper, player, QuantumArmorItem.STARVE_ADVANCEMENT);
	}

	/** The name {@code Ic2Explosives} awards when a nuke kills the player who placed it. */
	@GameTest
	public void ownNukeNameResolves(GameTestHelper helper) {
		awardResolves(helper, "die_from_own_nuke");
	}

	/** The name {@code TeleporterBlockEntity} awards for a far teleport. */
	@GameTest
	public void teleportFarAwayNameResolves(GameTestHelper helper) {
		awardResolves(helper, "teleport_far_away");
	}

	/** The name the cultivation blueprint awards when put into a terraformer in the End. */
	@GameTest
	public void terraformEndCultivationNameResolves(GameTestHelper helper) {
		awardResolves(helper, TerraformerBlueprintItem.END_CULTIVATION_ADVANCEMENT);
	}

	/** The names the mining laser and the quantum helmet award. */
	@GameTest
	public void laserAndHelmetNamesResolve(GameTestHelper helper) {
		awardResolves(helper, MiningLaserEntity.DRAGON_ADVANCEMENT);
		awardResolves(helper, QuantumArmorItem.STARVE_ADVANCEMENT);
	}

	/** {@link Ic2Advancements#award} with {@code name} on a fresh player leaves that advancement done. */
	private static void awardResolves(GameTestHelper helper, String name) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			check(helper, !done(helper, player, name), name + " done before the award");
			Ic2Advancements.award(player, name);
			check(helper, done(helper, player, name), name + " not done after the award");
		} finally {
			leave(helper, player);
		}
		helper.succeed();
	}

	/** Whether {@code good-old-times:ic2/<name>} exists and is done for the player. */
	static boolean done(GameTestHelper helper, ServerPlayer player, String name) {
		AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(GoodOldTimes.id("ic2/" + name));
		if (holder == null) {
			throw helper.assertionException(Component.literal("no advancement ic2/" + name));
		}
		return player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
