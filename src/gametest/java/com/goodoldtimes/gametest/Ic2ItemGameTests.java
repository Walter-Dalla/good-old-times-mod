package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.ic2.ElectricItem;
import com.goodoldtimes.ic2.ElectricShapedRecipe;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.GameType;

/** In-world checks of the IndustrialCraft 2 charge and batteries. */
public class Ic2ItemGameTests {
	/** A charge of 1234 goes through the game's stack codec, as a saved world does, and comes back 1234. */
	@GameTest
	public void chargeSurvivesTheStackCodec(GameTestHelper helper) {
		ItemStack battery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(battery, 1234, 1, true, false);
		check(helper, Ic2Electric.charge(battery) == 1234, "charged to " + Ic2Electric.charge(battery));
		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = ItemStack.CODEC.encodeStart(ops, battery).getOrThrow();
		ItemStack loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
		check(helper, loaded.is(Ic2ElectricItems.RE_BATTERY), "loaded " + loaded);
		check(helper, Ic2Electric.charge(loaded) == 1234, "charge after the codec: " + Ic2Electric.charge(loaded));
		check(helper, loaded.getMaxStackSize() == 1, "a charged battery stacks to " + loaded.getMaxStackSize());
		helper.succeed();
	}

	/**
	 * Two charged RE batteries stay in two slots, even with the same charge; two empty ones share a
	 * slot, and a battery emptied after being charged stacks again with a new one.
	 */
	@GameTest
	public void chargedReBatteryDoesNotStack(GameTestHelper helper) {
		SimpleContainer charged = new SimpleContainer(2);
		charged.addItem(Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		ItemStack second = charged.addItem(Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		check(helper, second.isEmpty(), "the second charged battery did not fit: " + second);
		check(helper, charged.getItem(0).getCount() == 1 && charged.getItem(1).getCount() == 1,
				"charged batteries merged: " + charged.getItem(0) + ", " + charged.getItem(1));

		SimpleContainer empty = new SimpleContainer(2);
		empty.addItem(new ItemStack(Ic2ElectricItems.RE_BATTERY));
		empty.addItem(new ItemStack(Ic2ElectricItems.RE_BATTERY));
		check(helper, empty.getItem(0).getCount() == 2 && empty.getItem(1).isEmpty(),
				"empty batteries did not merge: " + empty.getItem(0) + ", " + empty.getItem(1));
		check(helper, empty.getItem(0).getMaxStackSize() == 16, "an empty battery stacks to " + empty.getItem(0).getMaxStackSize());

		ItemStack emptied = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.discharge(emptied, Integer.MAX_VALUE, Integer.MAX_VALUE, true, false);
		check(helper, Ic2Electric.charge(emptied) == 0, "left in the emptied battery: " + Ic2Electric.charge(emptied));
		check(helper, ItemStack.isSameItemSameComponents(emptied, new ItemStack(Ic2ElectricItems.RE_BATTERY)),
				"an emptied battery differs from a new one: " + emptied.getComponentsPatch());
		check(helper, emptied.getMaxStackSize() == 16, "an emptied battery stacks to " + emptied.getMaxStackSize());
		helper.succeed();
	}

	/** A lapotron crystal (tier 3) takes nothing from a tier-2 source and gives nothing to a tier-2 sink. */
	@GameTest
	public void tierAboveTheSourceTakesNothing(GameTestHelper helper) {
		ItemStack crystal = new ItemStack(Ic2ElectricItems.LAPOTRON_CRYSTAL);
		check(helper, Ic2Electric.charge(crystal, 500, 2, false, false) == 0, "a tier-2 source charged the crystal");
		check(helper, Ic2Electric.charge(crystal) == 0, "charge " + Ic2Electric.charge(crystal));
		check(helper, Ic2Electric.charge(crystal, 5000, 3, false, false) == 600, "a tier-3 source moves the transfer limit");
		check(helper, Ic2Electric.discharge(crystal, 500, 2, false, false) == 0, "a tier-2 sink emptied the crystal");
		check(helper, Ic2Electric.charge(crystal) == 600, "charge " + Ic2Electric.charge(crystal));
		helper.succeed();
	}

	/** A stack of two batteries is never charged. */
	@GameTest
	public void aStackOfTwoTakesNothing(GameTestHelper helper) {
		ItemStack two = new ItemStack(Ic2ElectricItems.RE_BATTERY, 2);
		check(helper, Ic2Electric.charge(two, 100, 1, false, false) == 0, "a stack of two was charged");
		check(helper, Ic2Electric.charge(two) == 0, "charge " + Ic2Electric.charge(two));
		helper.succeed();
	}

	/**
	 * A worn piece that provides energy fills the used item before and after the use: an empty RE
	 * battery spends 50 EU and ends full, the worn lapotron crystal pays 10000 + 50. Without a
	 * worn provider, an empty battery cannot spend anything.
	 */
	@GameTest
	public void useFeedsFromAWornProvider(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack worn = Ic2Electric.charged(Ic2ElectricItems.LAPOTRON_CRYSTAL);
		player.setItemSlot(EquipmentSlot.FEET, worn);
		ItemStack battery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		check(helper, Ic2Electric.use(battery, 50, player), "the use failed");
		check(helper, Ic2Electric.charge(battery) == 10000, "battery " + Ic2Electric.charge(battery));
		check(helper, Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.FEET)) == 1000000 - 10050,
				"worn crystal " + Ic2Electric.charge(player.getItemBySlot(EquipmentSlot.FEET)));

		Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack empty = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		check(helper, !Ic2Electric.use(empty, 50, bare), "an empty battery spent 50 EU");
		ItemStack some = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(some, 40, 1, false, false);
		check(helper, !Ic2Electric.use(some, 50, bare) && Ic2Electric.charge(some) == 40, "a partial use took " + (40 - Ic2Electric.charge(some)));
		helper.succeed();
	}

	/**
	 * An electric shaped recipe, after a trip through the recipe codec as a data pack does, makes
	 * a lapotron crystal from a half-charged energy crystal and a charged RE battery: the crystal is
	 * born with 50000 + 10000 EU. The same recipe with empty ingredients gives an empty crystal.
	 */
	@GameTest
	public void craftingCarriesTheChargeIntoTheResult(GameTestHelper helper) {
		ElectricShapedRecipe written = new ElectricShapedRecipe(new Recipe.CommonInfo(true),
				new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
				ShapedRecipePattern.of(Map.of('D', Ingredient.of(Ic2ElectricItems.ENERGY_CRYSTAL), 'B', Ingredient.of(Ic2ElectricItems.RE_BATTERY)), "DB"),
				new ItemStackTemplate(Ic2ElectricItems.LAPOTRON_CRYSTAL));
		RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		JsonElement json = Recipe.DIRECT_CODEC.encodeStart(ops, written).getOrThrow();
		check(helper, json.getAsJsonObject().get("type").getAsString().equals("good-old-times:electric_shaped"), "type " + json);
		Recipe<?> read = Recipe.DIRECT_CODEC.parse(ops, json).getOrThrow();
		check(helper, read instanceof ElectricShapedRecipe, "read back as " + read.getClass().getSimpleName());
		ElectricShapedRecipe recipe = (ElectricShapedRecipe) read;

		ItemStack crystal = new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL);
		Ic2Electric.charge(crystal, 50000, 2, true, false);
		CraftingInput input = CraftingInput.of(2, 1, List.of(crystal, Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY)));
		check(helper, recipe.matches(input, helper.getLevel()), "a charged crystal and battery do not match");
		ItemStack crafted = recipe.assemble(input);
		check(helper, crafted.is(Ic2ElectricItems.LAPOTRON_CRYSTAL), "crafted " + crafted);
		check(helper, Ic2Electric.charge(crafted) == 60000, "crafted charge " + Ic2Electric.charge(crafted));

		CraftingInput empty = CraftingInput.of(2, 1,
				List.of(new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL), new ItemStack(Ic2ElectricItems.RE_BATTERY)));
		check(helper, recipe.matches(empty, helper.getLevel()), "empty ingredients do not match");
		check(helper, Ic2Electric.charge(recipe.assemble(empty)) == 0, "an empty craft is charged");
		helper.succeed();
	}

	/**
	 * A charged RE battery used in the hand gives up to 200 EU to each electric item of the hotbar
	 * in order and stops at the first one that takes nothing: a tier-2 crystal in slot 1 takes
	 * nothing, so the empty battery in slot 2 gets nothing either.
	 */
	@GameTest
	public void reBatteryInTheHandChargesTheHotbar(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Inventory inventory = player.getInventory();
		inventory.setSelectedSlot(0);
		ItemStack hand = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		inventory.setItem(0, hand);
		inventory.setItem(1, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		inventory.setItem(3, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		Ic2ElectricItems.RE_BATTERY.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(inventory.getItem(1)) == 200, "slot 1: " + Ic2Electric.charge(inventory.getItem(1)));
		check(helper, Ic2Electric.charge(inventory.getItem(3)) == 200, "slot 3: " + Ic2Electric.charge(inventory.getItem(3)));
		check(helper, Ic2Electric.charge(hand) == 10000 - 400, "hand: " + Ic2Electric.charge(hand));

		inventory.setItem(1, new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL));
		inventory.setItem(3, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		Ic2ElectricItems.RE_BATTERY.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(inventory.getItem(1)) == 0, "the tier-2 crystal took " + Ic2Electric.charge(inventory.getItem(1)));
		check(helper, Ic2Electric.charge(inventory.getItem(3)) == 0, "the walk went past the crystal: " + Ic2Electric.charge(inventory.getItem(3)));
		check(helper, Ic2Electric.charge(hand) == 10000 - 400, "hand: " + Ic2Electric.charge(hand));
		helper.succeed();
	}

	/**
	 * A single-use battery spreads 1000 EU over the hotbar at tier 1 ignoring the limit: 800 fill an
	 * RE battery that held 9200, the other 200 go to the next one, and one battery of the stack is
	 * spent. With nothing to charge, none is spent.
	 */
	@GameTest
	public void singleUseBatterySpreadsAThousand(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Inventory inventory = player.getInventory();
		inventory.setSelectedSlot(0);
		inventory.setItem(0, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY, 3));
		ItemStack nearlyFull = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(nearlyFull, 9200, 1, true, false);
		inventory.setItem(1, nearlyFull);
		inventory.setItem(2, new ItemStack(Ic2ElectricItems.LAPOTRON_CRYSTAL));
		inventory.setItem(4, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		Ic2ElectricItems.SINGLE_USE_BATTERY.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, Ic2Electric.charge(inventory.getItem(1)) == 10000, "slot 1: " + Ic2Electric.charge(inventory.getItem(1)));
		check(helper, Ic2Electric.charge(inventory.getItem(2)) == 0, "the tier-3 crystal took " + Ic2Electric.charge(inventory.getItem(2)));
		check(helper, Ic2Electric.charge(inventory.getItem(4)) == 200, "slot 4: " + Ic2Electric.charge(inventory.getItem(4)));
		check(helper, inventory.getItem(0).getCount() == 2, "batteries left: " + inventory.getItem(0).getCount());

		inventory.setItem(1, ItemStack.EMPTY);
		inventory.setItem(4, ItemStack.EMPTY);
		Ic2ElectricItems.SINGLE_USE_BATTERY.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, inventory.getItem(0).getCount() == 2, "a battery was spent on nothing: " + inventory.getItem(0).getCount());
		helper.succeed();
	}

	/**
	 * The bar shows charge over max like the durability bar: full is 13 wide and green, half is 7,
	 * empty is 0 and red. An empty RE battery (it stacks) has no bar; an empty crystal shows an
	 * empty one.
	 */
	@GameTest
	public void barShowsTheCharge(GameTestHelper helper) {
		ItemStack full = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		check(helper, Ic2ElectricItems.RE_BATTERY.isBarVisible(full), "a full battery has no bar");
		check(helper, Ic2ElectricItems.RE_BATTERY.getBarWidth(full) == 13, "full width " + Ic2ElectricItems.RE_BATTERY.getBarWidth(full));
		check(helper, Ic2ElectricItems.RE_BATTERY.getBarColor(full) == Mth.hsvToRgb(1.0F / 3.0F, 1.0F, 1.0F), "full colour");

		ItemStack half = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		Ic2Electric.charge(half, 5000, 1, true, false);
		check(helper, Ic2ElectricItems.RE_BATTERY.getBarWidth(half) == 7, "half width " + Ic2ElectricItems.RE_BATTERY.getBarWidth(half));

		ItemStack emptyBattery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		check(helper, !Ic2ElectricItems.RE_BATTERY.isBarVisible(emptyBattery), "an empty RE battery shows a bar");
		ItemStack emptyCrystal = new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL);
		check(helper, Ic2ElectricItems.ENERGY_CRYSTAL.isBarVisible(emptyCrystal), "an empty crystal hides its bar");
		check(helper, Ic2ElectricItems.ENERGY_CRYSTAL.getBarWidth(emptyCrystal) == 0, "empty width " + Ic2ElectricItems.ENERGY_CRYSTAL.getBarWidth(emptyCrystal));
		check(helper, Ic2ElectricItems.ENERGY_CRYSTAL.getBarColor(emptyCrystal) == Mth.hsvToRgb(0.0F, 1.0F, 1.0F), "empty colour");
		helper.succeed();
	}

	/** The mod's creative tab lists each rechargeable battery full, right before an empty one. */
	@GameTest
	public void creativeTabListsFullThenEmpty(GameTestHelper helper) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(CoreCreativeTab.Tab.IC2));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.VANILLA_SET, false, helper.getLevel().registryAccess()));
		List<ItemStack> shown = List.copyOf(tab.getDisplayItems());
		for (Item battery : List.of(Ic2ElectricItems.RE_BATTERY, Ic2ElectricItems.ENERGY_CRYSTAL, Ic2ElectricItems.LAPOTRON_CRYSTAL)) {
			int first = -1;
			for (int i = 0; i < shown.size() && first < 0; i++) {
				if (shown.get(i).is(battery)) {
					first = i;
				}
			}
			check(helper, first >= 0 && first + 1 < shown.size(), battery + " is not in the tab");
			ItemStack full = shown.get(first);
			ItemStack empty = shown.get(first + 1);
			int max = ((ElectricItem) battery).spec().maxCharge();
			check(helper, Ic2Electric.charge(full) == max, battery + " first entry holds " + Ic2Electric.charge(full));
			check(helper, empty.is(battery) && Ic2Electric.charge(empty) == 0, battery + " second entry " + empty);
		}
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
