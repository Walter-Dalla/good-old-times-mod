package com.goodoldtimes.logisticspipes;

import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.mojang.serialization.Codec;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * What the network takes for one item: the item and all its components except the wear. Two worn
 * pickaxes share a key, an enchanted one and a plain one do not. Immutable, fit for a map key.
 */
public final class ItemKey {
	/**
	 * By registry id, namespace first and then path, then by the components. Two keys that differ
	 * never compare equal.
	 */
	public static final Comparator<ItemKey> ORDER = ItemKey::compare;
	/** Saves the key as an undamaged stack of one. */
	public static final Codec<ItemKey> CODEC = ItemStack.CODEC.xmap(ItemKey::ofPresent, key -> key.stack(1));
	/** Sends the key as an undamaged stack of one. */
	public static final StreamCodec<RegistryFriendlyByteBuf, ItemKey> STREAM_CODEC = ItemStack.STREAM_CODEC.map(ItemKey::ofPresent, key -> key.stack(1));

	private final Item item;
	private final DataComponentPatch components;
	/** The components as text, for the order only; written on the first comparison that needs it. */
	private @Nullable String componentText;

	private ItemKey(Item item, DataComponentPatch components) {
		this.item = item;
		this.components = components;
	}

	/** The key of a stack, whatever its count and wear; null for an empty stack. */
	public static @Nullable ItemKey of(ItemStack stack) {
		return stack.isEmpty() ? null : ofPresent(stack);
	}

	private static ItemKey ofPresent(ItemStack stack) {
		return new ItemKey(stack.getItem(), withoutWear(stack));
	}

	private static DataComponentPatch withoutWear(ItemStack stack) {
		return stack.getComponentsPatch().forget(type -> type == DataComponents.DAMAGE);
	}

	public Item item() {
		return item;
	}

	/** A new undamaged stack of this item; the count is not held to the item's own maximum. */
	public ItemStack stack(int count) {
		return new ItemStack(BuiltInRegistries.ITEM.wrapAsHolder(item), count, components);
	}

	/** Whether the stack is of this item, whatever its count and wear; never for an empty stack. */
	public boolean matches(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() == item && withoutWear(stack).equals(components);
	}

	private static int compare(ItemKey a, ItemKey b) {
		if (a.equals(b)) {
			return 0;
		}
		var idA = BuiltInRegistries.ITEM.getKey(a.item);
		var idB = BuiltInRegistries.ITEM.getKey(b.item);
		int order = idA.getNamespace().compareTo(idB.getNamespace());
		if (order == 0) {
			order = idA.getPath().compareTo(idB.getPath());
		}
		if (order == 0) {
			order = a.componentText().compareTo(b.componentText());
		}
		if (order == 0) {
			// Only for components whose text hides a difference.
			order = Integer.compare(a.components.hashCode(), b.components.hashCode());
		}
		return order != 0 ? order : Integer.compare(System.identityHashCode(a), System.identityHashCode(b));
	}

	private String componentText() {
		if (componentText == null) {
			DataComponentPatch.SplitResult split = components.split();
			Map<String, String> parts = new TreeMap<>();
			for (TypedDataComponent<?> component : split.added()) {
				parts.put(name(component.type()), valueText(component));
			}
			for (DataComponentType<?> removed : split.removed()) {
				parts.put(name(removed), "!");
			}
			componentText = parts.toString();
		}
		return componentText;
	}

	private static String name(DataComponentType<?> type) {
		return String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type));
	}

	/** The saved form where it can be written without the world's registries, which enchantments need. */
	private static String valueText(TypedDataComponent<?> component) {
		if (component.value() instanceof ItemEnchantments enchantments) {
			return enchantments.entrySet().stream()
					.map(entry -> entry.getKey().getRegisteredName() + "=" + entry.getIntValue())
					.sorted().collect(Collectors.joining(","));
		}
		return component.encodeValue(NbtOps.INSTANCE).result().map(Tag::toString)
				.orElseGet(() -> String.valueOf(component.value()));
	}

	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof ItemKey key && key.item == item && key.components.equals(components);
	}

	@Override
	public int hashCode() {
		return 31 * item.hashCode() + components.hashCode();
	}

	@Override
	public String toString() {
		return BuiltInRegistries.ITEM.getKey(item) + componentText();
	}
}
