package com.goodoldtimes.buildcraft;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import io.netty.buffer.ByteBuf;

/**
 * The template and the blueprint items ({@code docs/modpack/buildcraft-plantas.md} § Os itens):
 * one item per kind, stack of 1. A blank item has no {@link #WRITTEN} component; a written one
 * carries the number of its entry in the {@link BlueprintStore} and the entry's name, read and
 * written only through the static methods here. The tooltip shows the name.
 */
public class BlueprintItem extends Item {
	/** What a written item points to: the entry's number in the store and its name. */
	public record Written(int number, String name) {
		public static final Codec<Written> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("number").forGetter(Written::number),
				Codec.STRING.fieldOf("name").forGetter(Written::name))
				.apply(instance, Written::new));
		public static final StreamCodec<ByteBuf, Written> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Written::number, ByteBufCodecs.STRING_UTF8, Written::name, Written::new);

		public Written {
			Objects.requireNonNull(name);
		}
	}

	/** The component of a written item, {@code good-old-times:blueprint}. Saved with the stack and sent to the client. */
	public static final DataComponentType<Written> WRITTEN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("blueprint"),
			DataComponentType.<Written>builder().persistent(Written.CODEC).networkSynchronized(Written.STREAM_CODEC).build());

	private final Blueprint.Kind kind;

	public BlueprintItem(Blueprint.Kind kind, Item.Properties properties) {
		super(properties);
		this.kind = Objects.requireNonNull(kind);
	}

	/** Whether this item holds templates or blueprints. */
	public Blueprint.Kind kind() {
		return kind;
	}

	/** The entry a stack points to, or empty for a blank item (or any other item). */
	public static Optional<Written> written(ItemStack stack) {
		return stack.getItem() instanceof BlueprintItem ? Optional.ofNullable(stack.get(WRITTEN)) : Optional.empty();
	}

	/** Whether the stack is a template or blueprint item with nothing written on it. */
	public static boolean isBlank(ItemStack stack) {
		return stack.getItem() instanceof BlueprintItem && !stack.has(WRITTEN);
	}

	/** Writes an entry's number and name on the stack (a template or blueprint item). */
	public static void write(ItemStack stack, int number, String name) {
		if (!(stack.getItem() instanceof BlueprintItem)) {
			throw new IllegalArgumentException("not a template or blueprint: " + stack);
		}
		stack.set(WRITTEN, new Written(number, name));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder,
			TooltipFlag flag) {
		written(stack).ifPresent(written -> builder.accept(Component.literal(written.name()).withStyle(ChatFormatting.GRAY)));
	}
}
