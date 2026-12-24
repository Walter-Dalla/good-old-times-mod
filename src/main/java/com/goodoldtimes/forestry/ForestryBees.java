package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.goodoldtimes.forestry.apiculture.Genome;

import com.mojang.serialization.MapCodec;

import io.netty.buffer.ByteBuf;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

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

	/** The six wild hives by kind, the keys of {@link BeeTables#HIVES}. */
	private static final Map<String, HiveBlock> HIVES = hives();

	/** The scoop: 10 uses, one for each block it breaks. It mines a hive fast and is the only tool that harvests one. */
	public static final Item SCOOP = CoreItems.register("scoop", Scoop::new, new Item.Properties().durability(10)
			.component(DataComponents.TOOL, new Tool(
					List.of(Tool.Rule.minesAndDrops(HolderSet.direct(Block::builtInRegistryHolder, HIVES.values()), 4.0F)), 1.0F, 0, true)));

	/** The biomes of each temperature, {@code good-old-times:bee_temperature/<level>}, from the coldest. */
	public static final Map<ClimateRule.Temperature, TagKey<Biome>> TEMPERATURE =
			biomeTags(ClimateRule.Temperature.class, "bee_temperature/");
	/** The biomes of each humidity, {@code good-old-times:bee_humidity/<level>}, from the driest. */
	public static final Map<ClimateRule.Humidity, TagKey<Biome>> HUMIDITY = biomeTags(ClimateRule.Humidity.class, "bee_humidity/");

	/** The feature type of {@link HiveFeature}, {@code good-old-times:beehive}. */
	public static final MapCodec<HiveFeature> HIVE_TYPE = Registry.register(BuiltInRegistries.FEATURE_TYPE, GoodOldTimes.id("beehive"),
			HiveFeature.CODEC);

	/**
	 * Chance that a dungeon chest has the steadfast drone. In the pack each of the 8 draws of a chest gave it 0.1 in
	 * 9.71, in one of 27 slots that a later draw could overwrite: 7.02 in 100 chests kept one.
	 */
	public static final float DUNGEON_DRONE_CHANCE = 0.07F;

	private ForestryBees() {
	}

	private static Map<String, HiveBlock> hives() {
		Map<String, HiveBlock> hives = new LinkedHashMap<>();
		for (String kind : BeeTables.HIVES.keySet()) {
			String id = "beehive_" + kind;
			HiveBlock hive = CoreBlocks.register(id, properties -> new HiveBlock(kind, properties), BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.requiresCorrectToolForDrops()
					.strength(1.0F, 1.0F)
					.lightLevel(state -> 12)
					.pushReaction(PushReaction.IMMOVEABLE)
					.noLootTable(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
			CoreItems.register(id, properties -> new BlockItem(hive, properties), new Item.Properties().useBlockDescriptionPrefix());
			hives.put(kind, hive);
		}
		return Collections.unmodifiableMap(hives);
	}

	/** The hive of {@code kind}: forest, meadows, desert, jungle, end or snow. */
	public static HiveBlock hive(String kind) {
		HiveBlock hive = HIVES.get(kind);
		if (hive == null) {
			throw new IllegalArgumentException("Unknown hive: " + kind);
		}
		return hive;
	}

	private static <E extends Enum<E>> Map<E, TagKey<Biome>> biomeTags(Class<E> levels, String folder) {
		Map<E, TagKey<Biome>> tags = new EnumMap<>(levels);
		for (E level : levels.getEnumConstants()) {
			tags.put(level, TagKey.create(Registries.BIOME, GoodOldTimes.id(folder + level.name().toLowerCase(Locale.ROOT))));
		}
		return Collections.unmodifiableMap(tags);
	}

	/** The level of {@link #TEMPERATURE} or {@link #HUMIDITY} whose tag holds the biome, or null when none does. */
	public static <E extends Enum<E>> @Nullable E levelOf(Map<E, TagKey<Biome>> levels, Holder<Biome> biome) {
		for (Map.Entry<E, TagKey<Biome>> level : levels.entrySet()) {
			if (biome.is(level.getValue())) {
				return level.getKey();
			}
		}
		return null;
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

	/** The creative tab has no End hive, as the original's. */
	static void register() {
		HIVES.forEach((kind, hive) -> {
			if (!kind.equals("end")) {
				CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, hive);
			}
		});
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, SCOOP);
		CreativeModeTabEvents.modifyOutputEvent(CoreCreativeTab.key(CoreCreativeTab.Tab.FORESTRY))
				.register(output -> output.insertAfter(SCOOP, creativeBees()));
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (source.isBuiltin() && key.equals(BuiltInLootTables.SIMPLE_DUNGEON)) {
				table.withPool(steadfastDrone());
			}
		});
	}

	/** A pool apart from the game's: no hive has this species, only the dungeons do. */
	private static LootPool.Builder steadfastDrone() {
		return LootPool.lootPool()
				.setRolls(ContextIntProviders.exactly(1))
				.when(LootItemRandomChanceCondition.randomChance(DUNGEON_DRONE_CHANCE))
				.add(LootItem.lootTableItem(DRONE)
						.apply(SetComponentsFunction.setComponent(BEE, BeeData.fresh(Genome.template("steadfast")))));
	}

	/** Wears by itself, so its tool component costs nothing: the game spares a tool on blocks that break at once. */
	private static final class Scoop extends Item {
		private Scoop(Properties properties) {
			super(properties);
		}

		@Override
		public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
			stack.hurtAndBreak(1, miner, EquipmentSlot.MAINHAND);
			return true;
		}
	}
}
