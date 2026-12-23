package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.goodoldtimes.forestry.apiculture.Genome;

import io.netty.buffer.ByteBuf;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.biome.Biome;

/** Registration of the three bee items, their component, the hives, the scoop and the tracker. */
public final class ForestryBees {
	private static final StreamCodec<ByteBuf, Genome> GENOME_STREAM_CODEC = ByteBufCodecs.STRING_UTF8
			.<List<String>>apply(ByteBufCodecs.list()).map(Genome::fromText, Genome::asText);
	private static final StreamCodec<ByteBuf, BeeData> BEE_STREAM_CODEC = StreamCodec.composite(
			GENOME_STREAM_CODEC, BeeData::genome,
			ByteBufCodecs.optional(GENOME_STREAM_CODEC), BeeData::mate,
			ByteBufCodecs.VAR_INT, BeeData::health,
			ByteBufCodecs.BOOL, BeeData::analyzed,
			BeeData::new);
	/** The bee an item is, {@code good-old-times:bee}. Saved with the stack and sent to the client. */
	public static final DataComponentType<BeeData> BEE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("bee"),
			DataComponentType.<BeeData>builder().persistent(BeeData.CODEC).networkSynchronized(BEE_STREAM_CODEC).build());

	public static final BeeItem QUEEN = CoreItems.register("bee_queen", BeeItem::new, new Item.Properties().stacksTo(1));
	public static final BeeItem PRINCESS = CoreItems.register("bee_princess", BeeItem::new, new Item.Properties().stacksTo(1));
	public static final BeeItem DRONE = CoreItems.register("bee_drone", BeeItem::new, new Item.Properties().stacksTo(1));
	/** The three bee items, {@code good-old-times:bees}. */
	public static final TagKey<Item> BEES = TagKey.create(Registries.ITEM, GoodOldTimes.id("bees"));

	/** The scoop: 10 uses, one for each block it breaks. */
	public static final Item SCOOP = CoreItems.register("scoop", Item::new, new Item.Properties().durability(10)
			.component(DataComponents.TOOL, new Tool(List.of(), 1.0F, 1, true)));

	/** The biomes of each temperature, {@code good-old-times:bee_temperature/<level>}, from the coldest. */
	public static final Map<ClimateRule.Temperature, TagKey<Biome>> TEMPERATURE =
			biomeTags(ClimateRule.Temperature.class, "bee_temperature/");
	/** The biomes of each humidity, {@code good-old-times:bee_humidity/<level>}, from the driest. */
	public static final Map<ClimateRule.Humidity, TagKey<Biome>> HUMIDITY = biomeTags(ClimateRule.Humidity.class, "bee_humidity/");

	private ForestryBees() {
	}

	private static <E extends Enum<E>> Map<E, TagKey<Biome>> biomeTags(Class<E> levels, String folder) {
		Map<E, TagKey<Biome>> tags = new EnumMap<>(levels);
		for (E level : levels.getEnumConstants()) {
			tags.put(level, TagKey.create(Registries.BIOME, GoodOldTimes.id(folder + level.name().toLowerCase(Locale.ROOT))));
		}
		return Collections.unmodifiableMap(tags);
	}

	/** A new bee of {@code kind}, one of the three items, with these genes. */
	public static ItemStack stack(Item kind, Genome genome) {
		ItemStack stack = new ItemStack(kind);
		stack.set(BEE, BeeData.fresh(genome));
		return stack;
	}

	/** The pure bees of the creative tab: a princess, then a drone, of each species that is not secret. */
	private static List<ItemStack> creativeBees() {
		List<ItemStack> bees = new ArrayList<>();
		for (Item kind : List.of(PRINCESS, DRONE)) {
			for (BeeTables.Species species : BeeTables.SPECIES.values()) {
				if (!species.secret()) {
					bees.add(stack(kind, Genome.template(species.id())));
				}
			}
		}
		return bees;
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, SCOOP);
		CreativeModeTabEvents.modifyOutputEvent(CoreCreativeTab.key(CoreCreativeTab.Tab.FORESTRY))
				.register(output -> output.insertAfter(SCOOP, creativeBees()));
	}
}
