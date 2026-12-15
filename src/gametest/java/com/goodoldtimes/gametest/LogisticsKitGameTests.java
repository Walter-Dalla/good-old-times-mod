package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;

/** In-world checks of Logistics Pipes: the pipe kit and its saved data. */
public class LogisticsKitGameTests {
	/** Nine kinds, nine items, each under the id of its kind; the lookup works both ways and a plain item has no kind. */
	@GameTest
	public void everyModuleKindHasItsItem(GameTestHelper helper) {
		Set<Item> items = new HashSet<>();
		for (ModuleKind kind : ModuleKind.values()) {
			Item item = LogisticsItems.module(kind);
			items.add(item);
			check(helper, BuiltInRegistries.ITEM.getKey(item).equals(GoodOldTimes.id(kind.id())), kind + " is " + item);
			check(helper, LogisticsItems.moduleKind(item) == kind, item + " is of kind " + LogisticsItems.moduleKind(item));
		}
		check(helper, items.size() == 9, items.size() + " module items");
		check(helper, LogisticsItems.moduleKind(Items.STONE) == null, "stone is a module");
		check(helper, LogisticsItems.moduleKind(LogisticsItems.REMOTE_ORDERER) == null, "the remote orderer is a module");
		helper.succeed();
	}

	/** Two pickaxes with different wear, and an unworn one, have equal keys; another tool does not. */
	@GameTest
	public void wornToolsShareAKey(GameTestHelper helper) {
		ItemStack worn = worn(Items.IRON_PICKAXE, 17);
		ItemKey key = ItemKey.of(worn);
		for (ItemStack other : List.of(new ItemStack(Items.IRON_PICKAXE), worn(Items.IRON_PICKAXE, 200))) {
			check(helper, key.equals(ItemKey.of(other)) && key.hashCode() == ItemKey.of(other).hashCode(), "wear makes another key: " + other);
			check(helper, key.matches(other), "the key does not match " + other);
			check(helper, ItemKey.ORDER.compare(key, ItemKey.of(other)) == 0, "wear counts in the order");
		}
		check(helper, !key.equals(ItemKey.of(new ItemStack(Items.IRON_AXE))), "an axe is a pickaxe");
		check(helper, !key.matches(ItemStack.EMPTY), "an empty stack matches");
		check(helper, ItemKey.of(ItemStack.EMPTY) == null, "an empty stack has a key");
		check(helper, worn.getDamageValue() == 17, "the stack lost its wear");
		helper.succeed();
	}

	/** An enchanted pickaxe is another item than a plain one, worn or not, and so is another level of the enchantment. */
	@GameTest
	public void enchantedAndPlainToolsDiffer(GameTestHelper helper) {
		ItemKey plain = ItemKey.of(new ItemStack(Items.IRON_PICKAXE));
		ItemKey one = ItemKey.of(enchanted(helper, 1));
		ItemKey two = ItemKey.of(enchanted(helper, 2));
		check(helper, !plain.equals(one) && !plain.matches(enchanted(helper, 1)), "enchanted equals plain");
		check(helper, !one.equals(two), "level 1 equals level 2");
		ItemStack wornToo = enchanted(helper, 1);
		wornToo.setDamageValue(30);
		check(helper, one.equals(ItemKey.of(wornToo)) && one.matches(wornToo), "wear makes another enchanted key");
		checkOrdered(helper, plain, one);
		checkOrdered(helper, one, two);
		helper.succeed();
	}

	/** Water, healing and poison bottles are three items, also for the order. */
	@GameTest
	public void potionsOfDifferentKindsDiffer(GameTestHelper helper) {
		ItemKey water = ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.WATER));
		ItemKey healing = ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.HEALING));
		ItemKey poison = ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.POISON));
		check(helper, new HashSet<>(List.of(water, healing, poison)).size() == 3, "two potions share a key");
		check(helper, healing.equals(ItemKey.of(PotionContents.createItemStack(Items.POTION, Potions.HEALING))), "healing differs from healing");
		checkOrdered(helper, water, healing);
		checkOrdered(helper, healing, poison);
		checkOrdered(helper, water, poison);
		helper.succeed();
	}

	/** From a worn, named pickaxe: a new unworn one with the same name, in the count asked. */
	@GameTest
	public void keyGivesBackAnUndamagedStack(GameTestHelper helper) {
		ItemStack worn = worn(Items.IRON_PICKAXE, 40);
		worn.set(DataComponents.CUSTOM_NAME, Component.literal("Old"));
		ItemKey key = ItemKey.of(worn);
		ItemStack back = key.stack(3);
		check(helper, back.is(Items.IRON_PICKAXE) && back.getCount() == 3 && back.getDamageValue() == 0, "the key gives " + back);
		check(helper, back.getHoverName().getString().equals("Old"), "the name is gone");
		back.setCount(1);
		check(helper, key.stack(3).getCount() == 3, "the key hands out one shared stack");
		check(helper, key.item() == Items.IRON_PICKAXE, "the item is " + key.item());
		helper.succeed();
	}

	/** Namespace before path: the mod's items come before the game's, each group by path. */
	@GameTest
	public void orderFollowsTheRegistryId(GameTestHelper helper) {
		List<Item> expected = List.of(LogisticsItems.module(ModuleKind.BLANK), LogisticsItems.REMOTE_ORDERER, Items.APPLE, Items.STONE,
				Items.STONE_AXE);
		List<ItemKey> keys = new ArrayList<>(expected.reversed().stream().map(item -> ItemKey.of(new ItemStack(item))).toList());
		keys.sort(ItemKey.ORDER);
		check(helper, keys.stream().map(ItemKey::item).toList().equals(expected), "sorted as " + keys);
		helper.succeed();
	}

	/** A potion and an enchanted, worn pickaxe, saved and sent: the same keys come back. */
	@GameTest
	public void keySurvivesItsCodec(GameTestHelper helper) {
		RegistryAccess registries = helper.getLevel().registryAccess();
		ItemStack pickaxe = enchanted(helper, 2);
		pickaxe.setDamageValue(12);
		for (ItemStack stack : List.of(PotionContents.createItemStack(Items.POTION, Potions.HEALING), pickaxe)) {
			ItemKey key = ItemKey.of(stack);
			var ops = registries.createSerializationContext(NbtOps.INSTANCE);
			ItemKey saved = ItemKey.CODEC.parse(ops, ItemKey.CODEC.encodeStart(ops, key).getOrThrow()).getOrThrow();
			check(helper, saved.equals(key), "saved " + key + ", loaded " + saved);
			RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
			ItemKey.STREAM_CODEC.encode(buffer, key);
			ItemKey received = ItemKey.STREAM_CODEC.decode(buffer);
			check(helper, received.equals(key), "sent " + key + ", received " + received);
			check(helper, buffer.readableBytes() == 0, buffer.readableBytes() + " bytes left");
		}
		helper.succeed();
	}

	private static void checkOrdered(GameTestHelper helper, ItemKey a, ItemKey b) {
		int order = ItemKey.ORDER.compare(a, b);
		check(helper, order != 0 && Integer.signum(order) == -Integer.signum(ItemKey.ORDER.compare(b, a)), a + " against " + b + ": " + order);
	}

	private static ItemStack worn(Item item, int damage) {
		ItemStack stack = new ItemStack(item);
		stack.setDamageValue(damage);
		return stack;
	}

	private static ItemStack enchanted(GameTestHelper helper, int level) {
		ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
		stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), level);
		return stack;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}
}
