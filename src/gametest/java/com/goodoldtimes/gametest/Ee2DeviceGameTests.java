package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Devices;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.device.MindStoneRule;
import com.goodoldtimes.ee2.device.StoneItem;
import com.goodoldtimes.ee2.device.WatchItem;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.HotbarTicker;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.power.PowerState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the devices of Equivalent Exchange 2: stones, watch, mercurial eye and divining rods. */
public class Ee2DeviceGameTests {
	private static final int FUEL = 100;

	@GameTest
	public void aStoneInTheHandServesWhatItsKindDoes(GameTestHelper helper) {
		for (boolean release : new boolean[] {false, true}) {
			assertServed(helper, Ee2Devices.BODY_STONE, release, 11, 10.0F, FUEL - 4);
			assertServed(helper, Ee2Devices.SOUL_STONE, release, 10, 12.0F, FUEL - 4);
			assertServed(helper, Ee2Devices.LIFE_STONE, release, 11, 12.0F, FUEL - 8);
		}
		helper.succeed();
	}

	@GameTest
	public void aStoneWithoutFuelOrNeedDoesNothing(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.LIFE_STONE, 3);
			shorten(player, 10, 10.0F);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			check(helper, player.getFoodData().getFoodLevel() == 10 && player.getHealth() == 10.0F && PowerPayer.fuel(stone) == 3,
					"an unpaid stone gave " + need(player) + " and has " + PowerPayer.fuel(stone));
			PowerPayer.setFuel(stone, FUEL);
			shorten(player, 19, 20.0F);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			check(helper, player.getFoodData().getFoodLevel() == 19 && PowerPayer.fuel(stone) == FUEL,
					"a stone nobody needs gave " + need(player) + " and has " + PowerPayer.fuel(stone));
		});
		helper.succeed();
	}

	/** Nine ticks give nothing, the tenth the first serving; the time it stays on costs nothing. */
	@GameTest
	public void aStoneThatIsOnServesEveryTenTicks(GameTestHelper helper) {
		assertByItself(helper, Ee2Devices.BODY_STONE, 11, 10.0F, FUEL - 4);
		assertByItself(helper, Ee2Devices.SOUL_STONE, 10, 11.0F, FUEL - 4);
		// Both are short, so the life stone has two turns.
		assertByItself(helper, Ee2Devices.LIFE_STONE, 12, 12.0F, FUEL - 16);
		helper.succeed();
	}

	@GameTest
	public void theSoulStoneHitsForNothing(GameTestHelper helper) {
		for (Item item : new Item[] {Ee2Devices.SOUL_STONE, Ee2Devices.LIFE_STONE, Ee2Devices.BODY_STONE}) {
			Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
			ItemStack stone = new ItemStack(item);
			Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
			stone.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
			player.getAttributes().addTransientAttributeModifiers(modifiers);
			player.setItemInHand(InteractionHand.MAIN_HAND, stone);
			player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
			Cow cow = helper.spawn(EntityTypes.COW, 1, 2, 1);
			float before = cow.getHealth();
			player.attack(cow);
			float lost = before - cow.getHealth();
			cow.discard();
			float expected = item == Ee2Devices.BODY_STONE ? 1.0F : 0.0F;
			check(helper, Math.abs(lost - expected) < 0.001F, item + " took " + lost);
		}
		helper.succeed();
	}

	@GameTest
	public void theMindStoneTakesExperienceAndGivesALevelBack(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.MIND_STONE, 0);
			experience(player, 5, 0.0F);
			stone.set(Ee2Components.ACTIVE, true);
			ticks(player, 2);
			check(helper, player.experienceLevel == 3 && stored(stone) == MindStoneRule.cost(4) + MindStoneRule.cost(3),
					"after two ticks: level " + player.experienceLevel + ", stored " + stored(stone));
			stone.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, player.experienceLevel == 4 && stored(stone) == MindStoneRule.cost(4),
					"after a use: level " + player.experienceLevel + ", stored " + stored(stone));
		});
		helper.succeed();
	}

	@GameTest
	public void theCostOfALevelIsTheGames(GameTestHelper helper) {
		withPlayer(helper, player -> {
			for (int level = 0; level <= 40; level++) {
				player.experienceLevel = level;
				check(helper, MindStoneRule.cost(level) == player.getXpNeededForNextLevel(), "level " + level);
			}
		});
		helper.succeed();
	}

	/** The stone at level 0 stores what is not there; experience gained pays that first. */
	@GameTest
	public void gainedExperiencePaysTheDebtFirst(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.MIND_STONE, 0);
			experience(player, 0, 0.0F);
			stone.set(Ee2Components.ACTIVE, true);
			ticks(player, 10);
			check(helper, stored(stone) == 10, "stored " + stored(stone));
			assertPoints(helper, player, -10);
			player.giveExperiencePoints(4);
			assertPoints(helper, player, -6);
			check(helper, player.totalExperience == 4, "total " + player.totalExperience);
			player.giveExperiencePoints(10);
			assertPoints(helper, player, 4);
			check(helper, player.totalExperience == 14, "total " + player.totalExperience);
		});
		helper.succeed();
	}

	@GameTest
	public void theStonePaysTheDebtItMade(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, Ee2Devices.MIND_STONE, 0);
			experience(player, 0, 0.0F);
			stone.set(Ee2Components.ACTIVE, true);
			ticks(player, 10);
			stone.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, stored(stone) == 0, "stored " + stored(stone));
			assertPoints(helper, player, 0);
		});
		helper.succeed();
	}

	/** Without a debt the game's own rule runs, also when points are taken. */
	@GameTest
	public void withoutADebtExperienceIsTheGames(GameTestHelper helper) {
		withPlayer(helper, player -> {
			experience(player, 0, 0.0F);
			player.giveExperiencePoints(4);
			assertPoints(helper, player, 4);
			player.giveExperiencePoints(-6);
			assertPoints(helper, player, 0);
			check(helper, player.totalExperience == 0, "total " + player.totalExperience);
			player.giveExperiencePoints(8);
			check(helper, player.experienceLevel == 1, "level " + player.experienceLevel);
		});
		helper.succeed();
	}

	/** The divisor of each charge, and what is spared; the vertical speed stays. */
	@GameTest
	public void theWatchSlowsWhatIsAround(GameTestHelper helper) {
		int[] divisors = {2, 6, 12, 257, 626};
		withPlayer(helper, player -> {
			ItemStack watch = hold(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 0);
			Cow cow = helper.spawn(EntityTypes.COW, 1, 2, 1);
			ItemEntity item = new ItemEntity(helper.getLevel(), cow.getX(), cow.getY(), cow.getZ(), new ItemStack(Items.STICK));
			helper.getLevel().addFreshEntity(item);
			try {
				for (int charge = 0; charge < divisors.length; charge++) {
					watch.set(Ee2Components.CHARGE, charge);
					cow.setDeltaMovement(1.0, -1.0, -2.0);
					item.setDeltaMovement(1.0, -1.0, -2.0);
					ticks(player, 1);
					Vec3 expected = new Vec3(1.0 / divisors[charge], -1.0, -2.0 / divisors[charge]);
					check(helper, cow.getDeltaMovement().distanceTo(expected) < 1.0E-6, "charge " + charge + ": " + cow.getDeltaMovement());
					check(helper, item.getDeltaMovement().equals(new Vec3(1.0, -1.0, -2.0)), "the item goes at " + item.getDeltaMovement());
				}
				cow.snapTo(player.getX() + 12.0, player.getY(), player.getZ());
				cow.setDeltaMovement(1.0, 0.0, 0.0);
				ticks(player, 1);
				check(helper, cow.getDeltaMovement().x == 1.0, "slowed 12 blocks away: " + cow.getDeltaMovement());
			} finally {
				cow.discard();
				item.discard();
			}
		});
		helper.succeed();
	}

	/** The first press only says that the time stands still; then forwards, backwards and off again. */
	@GameTest
	public void theWatchMovesTheTimeOfDay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Holder<WorldClock> clock = level.getServer().overworld().dimensionType().defaultClock().orElseThrow();
		long before = level.clockManager().getInstance(clock).totalTicks();
		try {
			withPlayer(helper, player -> {
				hold(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 0).set(Ee2Components.CHARGE, 3);
				level.clockManager().setTotalTicks(clock, 1000);
				for (long expected : new long[] {1000, 1012, 1000, 1000}) {
					Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
					ticks(player, 2);
					long now = level.clockManager().getInstance(clock).totalTicks();
					check(helper, now == expected, "the time is " + now + ", not " + expected);
				}
				PowerState.of(player.getUUID()).next(PowerState.Mode.WATCH);
				PowerState.of(player.getUUID()).next(PowerState.Mode.WATCH);
				level.clockManager().setTotalTicks(clock, 2);
				ticks(player, 1);
				long now = level.clockManager().getInstance(clock).totalTicks();
				check(helper, now == 8 * 24000 - 4, "backwards from 2 the time is " + now);
			});
		} finally {
			level.clockManager().setTotalTicks(clock, before);
		}
		helper.succeed();
	}

	@GameTest
	public void theWatchHurriesTheMachinesWhileItIsPaid(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		try {
			withPlayer(helper, player -> {
				ItemStack watch = hold(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 0);
				watch.set(Ee2Components.CHARGE, 4);
				TimeFactor.setWatches(level, 0);
				float none = TimeFactor.of(level);
				watch.set(Ee2Components.ACTIVE, true);
				WatchItem.tellTimeFactor(level);
				check(helper, TimeFactor.of(level) == none, "an unpaid watch counts");
				PowerPayer.setDuration(player, watch.getItem(), 60);
				ticks(player, 1);
				check(helper, PowerPayer.duration(player, watch.getItem()) == 35, "left " + PowerPayer.duration(player, watch.getItem()));
				WatchItem.tellTimeFactor(level);
				float ratio = none / TimeFactor.of(level);
				check(helper, Math.abs(ratio - 0.59049F) < 1.0E-5F, "0.9^5 is not " + ratio);
				ticks(player, 2);
				check(helper, !watch.getOrDefault(Ee2Components.ACTIVE, false), "still on without anything to pay with");
			});
		} finally {
			TimeFactor.setWatches(level, 0);
		}
		helper.succeed();
	}

	/** Expected states from stepping the loop of ItemWatchOfTime.java:64-72 over the hotbar. */
	@GameTest
	public void onlyOneWatchStaysOn(GameTestHelper helper) {
		boolean[][] cases = {{true, true}, {true, false}, {true, true, true}, {false, true, true}, {true, true, false}, {true, true, true, true}};
		List<List<Boolean>> expected = List.of(List.of(false, true), List.of(true, false), List.of(true, false, false), List.of(true, false, false),
				List.of(false, true, false), List.of(false, true, false, false));
		withPlayer(helper, player -> {
			PowerPayer.setDuration(player, Ee2Devices.WATCH_OF_FLOWING_TIME, 1000);
			for (int i = 0; i < cases.length; i++) {
				List<Boolean> after = watchesOn(player, cases[i]);
				check(helper, after.equals(expected.get(i)), "case " + i + ": " + after);
			}
		});
		helper.succeed();
	}

	private static List<Boolean> watchesOn(ServerPlayer player, boolean... on) {
		player.getInventory().clearContent();
		for (int slot = 0; slot < on.length; slot++) {
			ItemStack watch = new ItemStack(Ee2Devices.WATCH_OF_FLOWING_TIME);
			if (on[slot]) {
				watch.set(Ee2Components.ACTIVE, true);
			}
			player.getInventory().setItem(slot, watch);
		}
		ticks(player, 1);
		List<Boolean> after = new ArrayList<>();
		for (int slot = 0; slot < on.length; slot++) {
			after.add(player.getInventory().getItem(slot).getOrDefault(Ee2Components.ACTIVE, false));
		}
		return after;
	}

	private static void assertServed(GameTestHelper helper, Item item, boolean release, int food, float health, int fuel) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, item, FUEL);
			shorten(player, 10, 10.0F);
			if (release) {
				Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			} else {
				stone.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			}
			assertState(helper, player, stone, food, health, fuel);
		});
	}

	private static void assertByItself(GameTestHelper helper, Item item, int food, float health, int fuel) {
		withPlayer(helper, player -> {
			ItemStack stone = hold(player, item, FUEL);
			shorten(player, 10, 10.0F);
			ticks(player, StoneItem.INTERVAL);
			assertState(helper, player, stone, 10, 10.0F, FUEL);
			Ee2Power.handle(player, Ee2Power.KEY_TOGGLE);
			ticks(player, StoneItem.INTERVAL - 1);
			assertState(helper, player, stone, 10, 10.0F, FUEL);
			ticks(player, 1);
			assertState(helper, player, stone, food, health, fuel);
		});
	}

	private static void assertState(GameTestHelper helper, ServerPlayer player, ItemStack stone, int food, float health, int fuel) {
		check(helper, player.getFoodData().getFoodLevel() == food && player.getHealth() == health && PowerPayer.fuel(stone) == fuel,
				stone + ": " + need(player) + ", fuel " + PowerPayer.fuel(stone));
	}

	private static String need(ServerPlayer player) {
		return "food " + player.getFoodData().getFoodLevel() + ", health " + player.getHealth();
	}

	private static void assertPoints(GameTestHelper helper, ServerPlayer player, int points) {
		check(helper, player.experienceLevel == 0 && Math.abs(player.experienceProgress * 7.0F - points) < 0.001F,
				"level " + player.experienceLevel + ", bar " + player.experienceProgress + ", not " + points + " points");
	}

	private static long stored(ItemStack stone) {
		return stone.getOrDefault(Ee2Devices.STORED_EXPERIENCE, 0L);
	}

	private static void experience(ServerPlayer player, int level, float progress) {
		player.experienceLevel = level;
		player.experienceProgress = progress;
		player.totalExperience = 0;
	}

	private static void shorten(ServerPlayer player, int food, float health) {
		player.getFoodData().setFoodLevel(food);
		player.setHealth(health);
	}

	private static ItemStack hold(ServerPlayer player, Item item, int fuel) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		ItemStack stack = player.getMainHandItem();
		PowerPayer.setFuel(stack, fuel);
		return stack;
	}

	/** Turns of the hotbar, all within this tick. */
	private static void ticks(ServerPlayer player, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			HotbarTicker.tick(player, stack -> stack.getItem() instanceof Ee2HotbarItem item ? item : null);
		}
	}

	/** Runs with a player in the structure, who leaves again whatever happens. */
	@SuppressWarnings("removal")
	private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
			player.getInventory().clearContent();
			test.accept(player);
		} finally {
			player.level().getServer().getPlayerList().remove(player);
			Ee2Power.forget(player);
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
