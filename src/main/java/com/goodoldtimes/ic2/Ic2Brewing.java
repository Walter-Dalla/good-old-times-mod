package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.brew.Booze;
import com.goodoldtimes.ic2.brew.CoffeeRule;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 brewing; called from {@link Ic2#register()}. The booze
 * barrel (block, item and block entity type), the drink component it shares with the mugs, the
 * mugs, the coffee powder and the three coffees. The creative tab has the barrel, the stone mug,
 * the powder and the cold coffee, as in 1.95b.
 */
public final class Ic2Brewing {
	/** A drink as a component: type, amount, the three beer ratios and the rum progress. */
	public static final Codec<Booze> BOOZE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("type").forGetter(Booze::type),
			Codec.INT.fieldOf("amount").forGetter(Booze::amount),
			Codec.INT.fieldOf("solid_ratio").forGetter(Booze::solidRatio),
			Codec.INT.fieldOf("hops_ratio").forGetter(Booze::hopsRatio),
			Codec.INT.fieldOf("time_ratio").forGetter(Booze::timeRatio),
			Codec.INT.fieldOf("rum_progress").forGetter(Booze::rumProgress))
			.apply(instance, Booze::new));
	public static final StreamCodec<ByteBuf, Booze> BOOZE_STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Booze::type,
			ByteBufCodecs.VAR_INT, Booze::amount,
			ByteBufCodecs.VAR_INT, Booze::solidRatio,
			ByteBufCodecs.VAR_INT, Booze::hopsRatio,
			ByteBufCodecs.VAR_INT, Booze::timeRatio,
			ByteBufCodecs.VAR_INT, Booze::rumProgress,
			Booze::new);
	/** The drink a barrel item or a mug holds, {@code good-old-times:booze}. Saved with the stack and sent to the client. */
	public static final DataComponentType<Booze> BOOZE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("booze"),
			DataComponentType.<Booze>builder().persistent(BOOZE_CODEC).networkSynchronized(BOOZE_STREAM_CODEC).build());

	/** The booze barrel in the world: wood, hardness 1, an axe mines it fast. Only a barrel item put on a wooden scaffold makes one. */
	public static final BarrelBlock BARREL = CoreBlocks.register("booze_barrel", BarrelBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.WOOD)
					.strength(1.0F)
					.sound(BlockSoundSets.WOOD)
					.ignitedByLava(),
			CoreBlocks.Tool.AXE, CoreBlocks.Tier.ANY);
	/** The barrel item: one per stack, empty unless a filled barrel was picked up. */
	public static final BarrelBlock.BarrelItem BARREL_ITEM = CoreItems.register("booze_barrel", BarrelBlock.BarrelItem::new,
			new Item.Properties().stacksTo(1).component(BOOZE, Booze.EMPTY));
	/** The barrel's block entity type, {@code good-old-times:booze_barrel}. */
	public static final BlockEntityType<BarrelBlockEntity> BARREL_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("booze_barrel"), FabricBlockEntityTypeBuilder.create(BarrelBlockEntity::new, BARREL).build());

	/** The stone mug: one per stack; draws from a tapped barrel. */
	public static final EmptyMugItem EMPTY_MUG = CoreItems.register("empty_mug", EmptyMugItem::new, new Item.Properties().stacksTo(1));
	/**
	 * A mug of booze: one per stack, not in the creative tab; empty ("Zero") unless drawn from a
	 * barrel. Drunk at any time in 32 ticks, it leaves the stone mug.
	 */
	public static final BoozeMugItem BOOZE_MUG = CoreItems.register("booze_mug", BoozeMugItem::new,
			new Item.Properties().stacksTo(1).component(BOOZE, Booze.EMPTY)
					.component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK).usingConvertsTo(EMPTY_MUG));

	/** Coffee powder: ground coffee beans. */
	public static final Item COFFEE_POWDER = CoreItems.register("coffee_powder", Item::new, new Item.Properties());
	/** Cold coffee: a mug of powder and water. */
	public static final CoffeeMugItem COLD_COFFEE_MUG = coffeeMug("cold_coffee_mug", CoffeeRule.COLD);
	/** Dark coffee: any coffee out of the furnace. */
	public static final CoffeeMugItem DARK_COFFEE_MUG = coffeeMug("dark_coffee_mug", CoffeeRule.DARK);
	/** Coffee: dark coffee with milk and sugar. */
	public static final CoffeeMugItem COFFEE_MUG = coffeeMug("coffee_mug", CoffeeRule.COFFEE);

	private Ic2Brewing() {
	}

	/** A coffee mug of {@code kind}: one per stack, drunk at any time in 32 ticks, it leaves the stone mug. */
	private static CoffeeMugItem coffeeMug(String path, int kind) {
		return CoreItems.register(path, properties -> new CoffeeMugItem(kind, properties), new Item.Properties().stacksTo(1)
				.component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK).usingConvertsTo(EMPTY_MUG));
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, BARREL_ITEM, EMPTY_MUG, COFFEE_POWDER, COLD_COFFEE_MUG);
		UseBlockCallback.EVENT.register(BarrelBlock::onUseBlock);
	}
}
