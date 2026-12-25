package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.goodoldtimes.ee2.CovalenceRepairRecipe;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.ArmorKeys;
import com.goodoldtimes.ee2.power.DropList;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.HotbarTicker;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.power.PowerState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the keys, the charge, the turns of the hotbar, the payments, the drop list and the repair with covalence dust of Equivalent Exchange 2. */
public class Ee2PowerGameTests {
	/** Writes down the hooks it is asked for, and whether each got the stack in the hand. */
	private static final class RecordingItem implements Ee2KeyItem {
		private final List<String> calls = new ArrayList<>();
		private final ItemStack held;

		private RecordingItem(ItemStack held) {
			this.held = held;
		}

		private void record(String hook, ItemStack stack) {
			calls.add(stack == held ? hook : hook + " with another stack");
		}

		@Override
		public int maxCharge() {
			return 2;
		}

		@Override
		public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("release", stack);
		}

		@Override
		public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("toggle", stack);
		}

		@Override
		public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("extra", stack);
		}

		@Override
		public void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("left click", stack);
		}
	}

	/** Writes down the keys the armour is given. */
	private static final class RecordingArmor implements ArmorKeys {
		private final List<String> calls = new ArrayList<>();

		@Override
		public void extra(ServerPlayer player) {
			calls.add("extra");
		}

		@Override
		public void charge(ServerPlayer player) {
			calls.add("charge");
		}

		@Override
		public void toggle(ServerPlayer player) {
			calls.add("toggle");
		}

		@Override
		public void release(ServerPlayer player) {
			calls.add("release");
		}
	}

	/** Writes down its turns on the hotbar, each with the slot of the stack; toggling and the second mode's end switch it off. */
	private static final class RecordingHotbarItem implements Ee2HotbarItem {
		private final List<String> calls = new ArrayList<>();
		private final ServerPlayer player;
		private boolean duration = true;
		private boolean second;
		private int drain = 1;

		private RecordingHotbarItem(ServerPlayer player) {
			this.player = player;
		}

		private void record(String hook, ItemStack stack) {
			int slot = 0;
			while (player.getInventory().getItem(slot) != stack) {
				slot++;
			}
			calls.add(hook + " " + slot);
		}

		private void tick() {
			HotbarTicker.tick(player, stack -> stack.is(Items.STICK) ? this : null);
		}

		private void put(int slot, boolean active) {
			ItemStack stack = new ItemStack(Items.STICK);
			stack.set(Ee2Components.ACTIVE, active);
			player.getInventory().setItem(slot, stack);
		}

		private void check(GameTestHelper helper, int left, String... expected) {
			int duration = PowerPayer.duration(player, Items.STICK);
			Ee2PowerGameTests.check(helper, calls.equals(List.of(expected)), "turns: " + calls);
			Ee2PowerGameTests.check(helper, duration == left, "ticks left: " + duration);
			calls.clear();
		}

		@Override
		public void held(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("held", stack);
		}

		@Override
		public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("passive", stack);
		}

		@Override
		public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("active", stack);
		}

		@Override
		public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("toggle", stack);
			stack.set(Ee2Components.ACTIVE, false);
		}

		@Override
		public boolean hasDuration() {
			return duration;
		}

		@Override
		public int drain(ItemStack stack) {
			return drain;
		}

		@Override
		public boolean secondMode(ItemStack stack) {
			return second;
		}

		@Override
		public void switchOffSecondMode(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("second off", stack);
			second = false;
		}
	}

	@GameTest
	public void anItemThatIsNotOfTheModIgnoresTheKeys(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		for (int key = -1; key <= 7; key++) {
			Ee2Power.handle(player, key);
		}
		ItemStack held = player.getMainHandItem();
		leave(player);
		check(helper, ItemStack.matches(held, new ItemStack(Items.STICK)), "the stick became " + held);
		helper.succeed();
	}

	@GameTest
	public void eachKeyReachesItsHook(GameTestHelper helper) {
		List<String> hooks = hooksOf(helper, 0, 2, 3, 4);
		check(helper, hooks.equals(List.of("extra", "toggle", "release", "left click")), "hooks called: " + hooks);
		helper.succeed();
	}

	@GameTest
	public void anUnknownKeyIsIgnored(GameTestHelper helper) {
		List<String> hooks = hooksOf(helper, -1, 5, 6, 7, Integer.MAX_VALUE);
		check(helper, hooks.isEmpty(), "hooks called: " + hooks);
		helper.succeed();
	}

	@GameTest
	public void aDeadPlayerReachesNoHook(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		ItemStack stack = new ItemStack(Items.STICK);
		RecordingItem item = new RecordingItem(stack);
		player.setHealth(0.0F);
		for (int key = 0; key <= 4; key++) {
			Ee2Power.dispatch(item, stack, helper.getLevel(), player, key, false);
		}
		leave(player);
		check(helper, item.calls.isEmpty(), "hooks called: " + item.calls);
		check(helper, ChargeRule.state(stack).equals(ChargeRule.State.EMPTY), "charge " + ChargeRule.state(stack));
		helper.succeed();
	}

	/** The attack button never reaches the armour. */
	@GameTest
	public void theArmourAnswersWhenTheHandDoesNot(GameTestHelper helper) {
		List<String> all = List.of("extra", "charge", "toggle", "release");
		List<String> empty = armorCalls(helper, ItemStack.EMPTY, 20.0F);
		List<String> stick = armorCalls(helper, new ItemStack(Items.STICK), 20.0F);
		check(helper, empty.equals(all), "with an empty hand: " + empty);
		check(helper, stick.equals(all), "with a stick: " + stick);
		helper.succeed();
	}

	/** The star has no use for most keys and cannot be charged, and still keeps them from the armour. */
	@GameTest
	public void anItemOfTheModKeepsTheKeysFromTheArmour(GameTestHelper helper) {
		List<String> calls = armorCalls(helper, new ItemStack(Ee2Klein.KLEIN_STAR_EIN), 20.0F);
		check(helper, calls.isEmpty(), "the armour got " + calls);
		helper.succeed();
	}

	@GameTest
	public void aDeadPlayersArmourAnswersNothing(GameTestHelper helper) {
		List<String> calls = armorCalls(helper, ItemStack.EMPTY, 0.0F);
		check(helper, calls.isEmpty(), "the armour got " + calls);
		helper.succeed();
	}

	@GameTest
	public void theHeldKeysAreWhatTheClientLastSaid(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		List<Boolean> held = new ArrayList<>();
		for (int flags = 0; flags <= 3; flags++) {
			Ee2Power.hold(player, (byte) flags);
			held.add(Ee2Power.isHeld(player, Ee2Power.KEY_JUMP));
			held.add(Ee2Power.isHeld(player, Ee2Power.KEY_SNEAK));
		}
		ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(player.connection, helper.getLevel().getServer());
		held.add(Ee2Power.isHeld(player, Ee2Power.KEY_JUMP));
		held.add(Ee2Power.isHeld(player, Ee2Power.KEY_SNEAK));
		leave(player);
		check(helper, held.equals(List.of(false, false, true, false, false, true, true, true, false, false)), "jump and sneak in turn: " + held);
		helper.succeed();
	}

	/** The mock server player is pinned to creative, so the guard itself is asked. */
	@GameTest
	public void aSpectatorMayNotUseTheKeys(GameTestHelper helper) {
		check(helper, !Ee2Power.canAct(helper.makeMockPlayer(GameType.SPECTATOR)), "a spectator may use the keys");
		check(helper, Ee2Power.canAct(helper.makeMockPlayer(GameType.SURVIVAL)), "a survival player may not use the keys");
		helper.succeed();
	}

	@GameTest
	public void theChargeKeyRaisesTheGoalAndSneakingUncharges(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		ItemStack stack = new ItemStack(Items.STICK);
		RecordingItem item = new RecordingItem(stack);
		// Three presses: the third is past the item's maximum of two.
		for (int press = 0; press < 3; press++) {
			Ee2Power.dispatch(item, stack, helper.getLevel(), player, Ee2Power.KEY_CHARGE, false);
		}
		ChargeRule.State raised = ChargeRule.state(stack);
		for (int tick = 0; tick < 22; tick++) {
			ChargeRule.tickStack(stack, item.maxCharge());
		}
		int climbed = ChargeRule.level(stack);
		Ee2Power.dispatch(item, stack, helper.getLevel(), player, Ee2Power.KEY_CHARGE, true);
		ChargeRule.State lowered = ChargeRule.state(stack);
		Ee2Power.dispatch(item, stack, helper.getLevel(), player, Ee2Power.KEY_CHARGE, true);
		leave(player);
		check(helper, raised.equals(new ChargeRule.State(0, 2, 0)), "after three presses " + raised);
		check(helper, climbed == 2, "level after 22 ticks " + climbed);
		check(helper, lowered.equals(new ChargeRule.State(1, 1, 0)), "after one uncharge " + lowered);
		check(helper, !stack.has(Ee2Components.CHARGE) && ItemStack.matches(stack, new ItemStack(Items.STICK)), "an empty charge left " + stack.getComponentsPatch());
		check(helper, item.calls.isEmpty(), "hooks called: " + item.calls);
		helper.succeed();
	}

	/** The tenth stack and the off hand have no turn. */
	@GameTest
	public void theHotbarTakesItsTurnsInSlotOrder(GameTestHelper helper) {
		inWorld(helper, player -> {
			RecordingHotbarItem item = new RecordingHotbarItem(player);
			for (int slot : new int[] {9, 8, 3, 0}) {
				item.put(slot, false);
			}
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
			player.getInventory().setSelectedSlot(3);
			item.tick();
			item.check(helper, 0, "passive 0", "held 3", "passive 3", "passive 8");
		});
	}

	@GameTest
	public void anItemSwitchedOnBuysItsTimeAndSpendsIt(GameTestHelper helper) {
		inWorld(helper, player -> {
			RecordingHotbarItem item = new RecordingHotbarItem(player);
			item.put(1, true);
			player.getInventory().setItem(20, new ItemStack(Items.CHARCOAL, 2));
			item.tick();
			item.check(helper, 64, "passive 1", "active 1");
			item.tick();
			item.check(helper, 63, "passive 1", "active 1");
			// The last tick is bought anew: the new time replaces what was left.
			item.drain = 25;
			item.tick();
			item.tick();
			item.check(helper, 13, "passive 1", "active 1", "passive 1", "active 1");
			item.tick();
			item.check(helper, 64, "passive 1", "active 1");
			check(helper, player.getInventory().getItem(20).isEmpty(), "charcoal left: " + player.getInventory().getItem(20));
			item.drain = 64;
			item.tick();
			item.check(helper, 0, "passive 1", "toggle 1");
			item.tick();
			item.check(helper, 0, "passive 1");
		});
	}

	@GameTest
	public void twoEqualItemsSpendTheSameTimeTwice(GameTestHelper helper) {
		inWorld(helper, player -> {
			RecordingHotbarItem item = new RecordingHotbarItem(player);
			item.put(0, true);
			item.put(1, true);
			PowerPayer.setDuration(player, Items.STICK, 3);
			item.tick();
			item.check(helper, 1, "passive 0", "active 0", "passive 1", "active 1");
			item.tick();
			item.check(helper, 0, "passive 0", "toggle 0", "passive 1", "toggle 1");
		});
	}

	@GameTest
	public void theSecondModeCostsTwoMoreAndGoesOffAlone(GameTestHelper helper) {
		inWorld(helper, player -> {
			RecordingHotbarItem item = new RecordingHotbarItem(player);
			item.put(0, true);
			item.second = true;
			PowerPayer.setDuration(player, Items.STICK, 5);
			item.tick();
			item.check(helper, 2, "passive 0", "active 0", "active 0");
			item.tick();
			item.check(helper, -1, "passive 0", "active 0", "second off 0");
			item.put(0, false);
			item.second = true;
			PowerPayer.setDuration(player, Items.STICK, 3);
			item.tick();
			item.check(helper, 1, "passive 0", "active 0");
		});
	}

	@GameTest
	public void anItemWithoutDurationIsNeverActive(GameTestHelper helper) {
		inWorld(helper, player -> {
			RecordingHotbarItem item = new RecordingHotbarItem(player);
			item.duration = false;
			item.put(0, true);
			PowerPayer.setDuration(player, Items.STICK, 5);
			item.tick();
			item.check(helper, 5, "held 0", "passive 0");
		}, 0);
	}

	@GameTest
	public void aDeadPlayersHotbarHasNoTurn(GameTestHelper helper) {
		inWorld(helper, player -> {
			RecordingHotbarItem item = new RecordingHotbarItem(player);
			item.put(0, true);
			player.setHealth(0.0F);
			item.tick();
			item.check(helper, 0);
		});
	}

	/** The one hook of the server that gives the turns also lets the wait of the armour keys run. */
	@GameTest
	public void theWaitOfTheArmourKeysRunsOnePerTick(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		PowerState state = PowerState.of(player.getUUID());
		state.setToggleCooldown(20);
		helper.runAfterDelay(2, () -> {
			int before = state.toggleCooldown();
			helper.runAfterDelay(5, () -> {
				int after = state.toggleCooldown();
				leave(player);
				Ee2Power.forget(player);
				check(helper, before - after == 5, "from " + before + " to " + after + " in 5 ticks");
				helper.succeed();
			});
		});
	}

	@GameTest
	public void pricesLeaveTheInventoryAndTheMeterKeepsSixteenBits(GameTestHelper helper) {
		inWorld(helper, player -> {
			ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
			KleinStarItem.setPoints(star, 100);
			player.getInventory().setItem(3, star);
			player.getInventory().setItem(30, new ItemStack(Items.DIRT, 20));
			int fuel = PowerPayer.buyReagent(player);
			boolean points = PowerPayer.payStar(player, 14);
			boolean tooMany = PowerPayer.payStar(player, 55);
			boolean dirt = PowerPayer.payItem(player, Items.DIRT, 14);
			boolean moreDirt = PowerPayer.payItem(player, Items.DIRT, 14);
			check(helper, fuel == 4 && points && !tooMany && dirt && !moreDirt, "fuel " + fuel + ", " + points + tooMany + dirt + moreDirt);
			check(helper, KleinStarItem.points(star) == 54, "the star holds " + KleinStarItem.points(star));
			check(helper, player.getInventory().getItem(30).getCount() == 6, "dirt left: " + player.getInventory().getItem(30));
			ItemStack tool = new ItemStack(Items.STICK);
			PowerPayer.setFuel(tool, -32769);
			check(helper, PowerPayer.fuel(tool) == 32767, "fuel " + PowerPayer.fuel(tool));
			PowerPayer.setFuel(tool, 0);
			check(helper, ItemStack.matches(tool, new ItemStack(Items.STICK)), "an empty meter left " + tool.getComponentsPatch());
		});
	}

	@GameTest
	public void theDropsFallAsOneLootBall(GameTestHelper helper) {
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		DropList drops = new DropList();
		drops.release(helper.getLevel(), at.x, at.y, at.z);
		int none = balls(helper).size();
		drops.addAll(List.of(new ItemStack(Items.DIRT, 60), ItemStack.EMPTY, new ItemStack(Items.DIRT, 10), named(), new ItemStack(Items.DIRT, 1)));
		List<ItemStack> collected = drops.stacks();
		drops.release(helper.getLevel(), at.x, at.y, at.z);
		boolean emptied = drops.isEmpty();
		drops.release(helper.getLevel(), at.x, at.y, at.z);
		List<ItemEntity> balls = balls(helper);
		balls.forEach(ItemEntity::discard);
		check(helper, none == 0 && emptied && balls.size() == 1, "balls: " + none + ", then " + balls.size() + ", emptied " + emptied);
		ItemEntity ball = balls.getFirst();
		List<ItemStack> inside = LootBallItem.contents(ball.getItem());
		check(helper, ItemStack.listMatches(inside, collected), "in the ball " + inside + ", collected " + collected);
		check(helper, inside.stream().mapToInt(ItemStack::getCount).sum() == 72, "in the ball " + inside);
		check(helper, inside.stream().anyMatch(stack -> ItemStack.matches(stack, named())), "the named dirt lost its name: " + inside);
		check(helper, ball.getBoundingBox().getCenter().distanceTo(at.add(0.0, 0.5, 0.0)) < 1.0E-3 && ball.hasPickUpDelay(), "ball at " + ball.position());
		helper.succeed();
	}

	@GameTest
	public void aSingleStackFallsInABallToo(GameTestHelper helper) {
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		DropList drops = new DropList();
		drops.add(new ItemStack(Items.COAL, 2));
		drops.release(helper.getLevel(), at.x, at.y, at.z);
		List<ItemEntity> balls = balls(helper);
		balls.forEach(ItemEntity::discard);
		check(helper, balls.size() == 1 && balls.getFirst().getItem().getItem() instanceof LootBallItem, "dropped " + balls);
		helper.succeed();
	}

	/** Asked of the server's recipes, as the crafting table does. */
	@GameTest
	public void dustsMakeANewPickaxeOfAWornEnchantedOne(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
		worn.setDamageValue(100);
		worn.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 3);
		worn.set(DataComponents.CUSTOM_NAME, Component.literal("Old"));
		CraftingInput input = CraftingInput.of(2, 2, List.of(dust(), worn, dust(), dust()));
		ItemStack made = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		check(helper, ItemStack.matches(made, new ItemStack(Items.DIAMOND_PICKAXE)), "made " + made + " " + made.getComponentsPatch());
		helper.succeed();
	}

	@GameTest
	public void everyItemOfTheRepairTableExists(GameTestHelper helper) {
		List<String> unknown = CovalenceRepairRecipe.Table.rows().entrySet().stream()
				.flatMap(row -> List.of(row.getKey(), row.getValue().dust()).stream())
				.filter(id -> !BuiltInRegistries.ITEM.containsKey(Identifier.parse(id))).toList();
		check(helper, unknown.isEmpty(), "not registered: " + unknown);
		helper.succeed();
	}

	/** What the armour is given of all the numbers around the keys, with {@code held} in the hand. */
	private static List<String> armorCalls(GameTestHelper helper, ItemStack held, float health) {
		ServerPlayer player = join(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		player.setHealth(health);
		RecordingArmor armor = new RecordingArmor();
		for (int key = -1; key <= 7; key++) {
			Ee2Power.handle(player, key, armor);
		}
		leave(player);
		return armor.calls;
	}

	private static ItemStack named() {
		ItemStack stack = new ItemStack(Items.DIRT);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
		return stack;
	}

	private static List<ItemEntity> balls(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(1, 2, 1))).inflate(1.0));
	}

	/** {@link #inWorld(GameTestHelper, Consumer, int)} with an empty hand, whatever the first slots get. */
	private static void inWorld(GameTestHelper helper, Consumer<ServerPlayer> test) {
		inWorld(helper, test, 7);
	}

	/** Runs the test in one tick on a player with nothing remembered and the given slot in the hand, who then leaves. */
	private static void inWorld(GameTestHelper helper, Consumer<ServerPlayer> test, int selected) {
		ServerPlayer player = join(helper);
		player.getInventory().clearContent();
		player.getInventory().setSelectedSlot(selected);
		try {
			test.accept(player);
		} finally {
			leave(player);
			Ee2Power.forget(player);
		}
		helper.succeed();
	}

	private static ItemStack dust() {
		return new ItemStack(Ee2Materials.HIGH_COVALENCE_DUST);
	}

	/** The hooks {@code keys} reach, in order, on an item that writes them down. */
	private static List<String> hooksOf(GameTestHelper helper, int... keys) {
		ServerPlayer player = join(helper);
		ItemStack stack = new ItemStack(Items.STICK);
		RecordingItem item = new RecordingItem(stack);
		for (int key : keys) {
			Ee2Power.dispatch(item, stack, helper.getLevel(), player, key, false);
		}
		leave(player);
		return item.calls;
	}

	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper) {
		return helper.makeMockServerPlayerInLevel();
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
