package com.goodoldtimes.gametest;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.ic2.ElectricItem;
import com.goodoldtimes.ic2.ElectricShapedRecipe;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.NanoSaberItem;
import com.goodoldtimes.ic2.item.SaberRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.golem.IronGolem;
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

/** In-world checks of the IndustrialCraft 2 charge and batteries, and of the nano saber's hit under Weakness. */
public class Ic2ItemGameTests {
	/** Where the target of a saber hit stands. */
	private static final BlockPos TARGET = new BlockPos(3, 1, 3);
	/** Ticks since the last swing: far past the cooldown, and about half of it (12.5 ticks at a sword's speed). */
	private static final int RESTED = 100;
	private static final int HALF_RESTED = 6;
	/** What the game leaves of a hit {@link #HALF_RESTED} ticks after the last: 0.2 + 0.8 × (6.5 ÷ 12.5)². */
	private static final float HALF_RESTED_PART = 0.41632F;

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

	/** Weakness I takes 2 from the lit saber's 20, the hit pays its 40 EU, and Strength I adds its 3 before that. */
	@GameTest
	public void litSaberUnderWeaknessHitsFor18(GameTestHelper helper) {
		ItemStack saber = litSaber(SaberRule.CAPACITY);
		assertSaberTakes(helper, weakened(helper, 0), saber, RESTED, 18.0F);
		check(helper, Ic2Electric.charge(saber) == SaberRule.CAPACITY - SaberRule.EU_PER_HIT, "charge after the hit " + Ic2Electric.charge(saber));
		Player strong = weakened(helper, 0);
		strong.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0));
		assertSaberTakes(helper, strong, litSaber(SaberRule.CAPACITY), RESTED, 21.0F);
		helper.succeed();
	}

	/** Weakness II takes 4 and Weakness IV takes 16; Weakness V would take 32, more than the saber has: no hit, nothing paid. */
	@GameTest
	public void litSaberUnderWeaknessTwoHitsFor16(GameTestHelper helper) {
		assertSaberTakes(helper, weakened(helper, 1), litSaber(SaberRule.CAPACITY), RESTED, 16.0F);
		assertSaberTakes(helper, weakened(helper, 3), litSaber(SaberRule.CAPACITY), RESTED, 4.0F);
		ItemStack saber = litSaber(SaberRule.CAPACITY);
		assertSaberTakes(helper, weakened(helper, 4), saber, RESTED, 0.0F);
		check(helper, Ic2Electric.charge(saber) == SaberRule.CAPACITY, "a hit that did not happen left " + Ic2Electric.charge(saber));
		helper.succeed();
	}

	/** The unlit saber hits for 4, which the game's Weakness I takes whole. */
	@GameTest
	public void unlitSaberUnderWeaknessDoesNotHit(GameTestHelper helper) {
		assertSaberTakes(helper, weakened(helper, 0), Ic2Electric.charged(Ic2Tools.NANO_SABER), RESTED, 0.0F);
		helper.succeed();
	}

	/** With less than the 40 EU of a hit, the lit saber still hits, through Weakness too, and then turns off with its charge untouched. */
	@GameTest
	public void litSaberThatCannotPayStillHitsUnderWeakness(GameTestHelper helper) {
		ItemStack saber = litSaber(30);
		assertSaberTakes(helper, weakened(helper, 0), saber, RESTED, 18.0F);
		check(helper, !NanoSaberItem.isActive(saber), "the saber stayed on");
		check(helper, Ic2Electric.charge(saber) == 30, "charge after the hit " + Ic2Electric.charge(saber));
		helper.succeed();
	}

	/** Without Weakness: 20 at full strength, its part of 20 before the cooldown ends, 30 on a critical hit. */
	@GameTest
	public void litSaberWithoutWeaknessHitsFor20(GameTestHelper helper) {
		assertScaledOnce(helper, helper.makeMockPlayer(GameType.SURVIVAL), 20.0F);
		helper.succeed();
	}

	/** The cooldown and the critical hit scale the 18 of Weakness I whole, and once. */
	@GameTest
	public void cooldownAndCriticalScaleTheWeakenedHitOnce(GameTestHelper helper) {
		assertScaledOnce(helper, weakened(helper, 0), 18.0F);
		helper.succeed();
	}

	private static void assertScaledOnce(GameTestHelper helper, Player player, float full) {
		assertSaberTakes(helper, player, litSaber(SaberRule.CAPACITY), RESTED, full);
		assertSaberTakes(helper, player, litSaber(SaberRule.CAPACITY), HALF_RESTED, full * HALF_RESTED_PART);
		player.setOnGround(false);
		player.fallDistance = 1.0;
		assertSaberTakes(helper, player, litSaber(SaberRule.CAPACITY), RESTED, full * 1.5F);
	}

	private static ItemStack litSaber(int charge) {
		ItemStack saber = new ItemStack(Ic2Tools.NANO_SABER);
		Ic2Electric.charge(saber, charge, SaberRule.TIER, true, false);
		NanoSaberItem.setActive(saber, true);
		return saber;
	}

	private static Player weakened(GameTestHelper helper, int amplifier) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, amplifier));
		return player;
	}

	/**
	 * A hit of {@code player} with {@code saber}, {@code ticks} after the last swing, takes {@code damage}
	 * from a fresh iron golem (no armour). The saber's attributes are put on by hand: a mock player never ticks.
	 */
	private static void assertSaberTakes(GameTestHelper helper, Player player, ItemStack saber, int ticks, float damage) {
		IronGolem target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, TARGET);
		Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
		saber.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
		player.getAttributes().addTransientAttributeModifiers(modifiers);
		player.setItemInHand(InteractionHand.MAIN_HAND, saber);
		try {
			Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
			ticker.setAccessible(true);
			ticker.setInt(player, ticks);
		} catch (ReflectiveOperationException e) {
			throw helper.assertionException(Component.literal("attack strength: " + e));
		}
		player.attack(target);
		float lost = target.getMaxHealth() - target.getHealth();
		target.discard();
		check(helper, Math.abs(lost - damage) < 0.001F, "the hit took " + lost + ", not " + damage);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
