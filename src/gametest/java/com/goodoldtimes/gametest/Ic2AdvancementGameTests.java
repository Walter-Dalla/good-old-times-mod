package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.lang.reflect.Field;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.ChainsawItem;
import com.goodoldtimes.ic2.Ic2Advancements;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;

/**
 * In-world checks of the IndustrialCraft 2 advancement area
 * ({@code docs/modpack/industrialcraft-2-conquistas.md}): the special advancements reach a real
 * advancement of the tab when the mod's code awards them.
 */
public class Ic2AdvancementGameTests {
	private static final BlockPos TARGET = new BlockPos(2, 1, 2);

	/**
	 * A charged chainsaw hit that leaves a full-health creeper alive grants nothing; one that kills
	 * a creeper at 1 health grants {@code kill_creeper_chainsaw}.
	 */
	@GameTest
	public void chainsawKillOfACreeperGrantsTheAdvancement(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setItemInHand(InteractionHand.MAIN_HAND, Ic2Electric.charged(Ic2Tools.CHAINSAW));
			Creeper healthy = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, TARGET);
			attack(helper, player, healthy);
			check(helper, !healthy.isDeadOrDying(), "a full-health creeper died of one hit");
			check(helper, !done(helper, player, ChainsawItem.CREEPER_ADVANCEMENT), "granted for a creeper left alive");

			Creeper weak = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, TARGET.east(2));
			weak.setHealth(1.0F);
			attack(helper, player, weak);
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

	/** A hit at full attack strength: a mock player never ticks its attack cooldown back up. */
	private static void attack(GameTestHelper helper, ServerPlayer player, LivingEntity target) {
		try {
			Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
			ticker.setAccessible(true);
			ticker.setInt(player, 100);
		} catch (ReflectiveOperationException e) {
			throw helper.assertionException(Component.literal("attack strength: " + e));
		}
		player.attack(target);
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
