package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryBees;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Client registration of Forestry's bees: the bee tint, the apiary, beealyzer and locator screens and the particles. */
public final class ForestryBeesClient {
	private ForestryBeesClient() {
	}

	static void register() {
		Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("bee_look"), LookProperty.TYPE);
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, GoodOldTimes.id("bee"), SpeciesTint.MAP_CODEC);
	}

	/** {@code good-old-times:bee_look}: the {@link BeeData.Look#id} of the bee's species; "plain" for a stack that holds no bee. */
	public record LookProperty() implements SelectItemModelProperty<String> {
		public static final SelectItemModelProperty.Type<LookProperty, String> TYPE =
				SelectItemModelProperty.Type.create(MapCodec.unit(new LookProperty()), Codec.STRING);

		@Override
		public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			BeeData bee = stack.get(ForestryBees.BEE);
			return (bee == null ? BeeData.Look.PLAIN : bee.look()).id();
		}

		@Override
		public Codec<String> valueCodec() {
			return Codec.STRING;
		}

		@Override
		public SelectItemModelProperty.Type<LookProperty, String> type() {
			return TYPE;
		}
	}

	/** {@code good-old-times:bee}: the primary colour of the bee's species; white for a stack that holds no bee. */
	public record SpeciesTint() implements ItemTintSource {
		public static final MapCodec<SpeciesTint> MAP_CODEC = MapCodec.unit(new SpeciesTint());
		private static final int OPAQUE = 0xFF000000;
		private static final int WHITE = 0xFFFFFF;

		@Override
		public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
			BeeData bee = stack.get(ForestryBees.BEE);
			return OPAQUE | (bee == null ? WHITE : bee.species().primaryColour());
		}

		@Override
		public MapCodec<SpeciesTint> type() {
			return MAP_CODEC;
		}
	}
}
