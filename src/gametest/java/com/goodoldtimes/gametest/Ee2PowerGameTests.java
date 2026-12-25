package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.CovalenceRepairRecipe;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.ArmorKeys;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** In-world checks of the keys, the charge of chargeable items and the repair with covalence dust of Equivalent Exchange 2. */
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
