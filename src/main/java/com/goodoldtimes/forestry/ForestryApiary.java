package com.goodoldtimes.forestry;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.apiculture.BreedingRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Registration of the apiary, the beealyzer and the habitat locator. */
public final class ForestryApiary {
	/** The id of the apiary's block, item, block entity type and menu. */
	public static final String APIARY_ID = "apiary";

	public static final FactoryMachineBlock APIARY = CoreBlocks.register(APIARY_ID, ApiaryBlock::new, FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem APIARY_ITEM = CoreItems.register(APIARY_ID, properties -> new BlockItem(APIARY, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<ApiaryBlockEntity> APIARY_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(APIARY_ID), FabricBlockEntityTypeBuilder.create(ApiaryBlockEntity::new, APIARY).build());
	public static final MenuType<ApiaryMenu> APIARY_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(APIARY_ID),
			new MenuType<>(ApiaryMenu::client, FeatureFlags.VANILLA_SET));

	/** The id of the beealyzer's item and menu. */
	public static final String BEEALYZER_ID = "beealyzer";

	public static final Item BEEALYZER = CoreItems.register(BEEALYZER_ID, BeealyzerMenu.Beealyzer::new, new Item.Properties().stacksTo(1));
	public static final MenuType<BeealyzerMenu> BEEALYZER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(BEEALYZER_ID),
			new MenuType<>(BeealyzerMenu::client, FeatureFlags.VANILLA_SET));

	/** The id of the habitat locator's item and menu. */
	public static final String HABITAT_LOCATOR_ID = "habitat_locator";

	/** Where a habitat locator points, {@code good-old-times:habitat_target}; absent when it found nothing or never searched. */
	public static final DataComponentType<GlobalPos> HABITAT_TARGET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("habitat_target"),
			DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());
	public static final Item HABITAT_LOCATOR = CoreItems.register(HABITAT_LOCATOR_ID, HabitatLocatorItem::new, new Item.Properties().stacksTo(1));
	public static final MenuType<HabitatLocatorMenu> HABITAT_LOCATOR_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(HABITAT_LOCATOR_ID), new MenuType<>(HabitatLocatorMenu::client, FeatureFlags.VANILLA_SET));

	/** The biomes each name of {@link BreedingRule#BIOMES_125} stands for, {@code good-old-times:bee_biome/<name>}. */
	public static final Map<String, TagKey<Biome>> BIOMES_125 = BreedingRule.BIOMES_125.stream().collect(Collectors.toUnmodifiableMap(
			Function.identity(), name -> TagKey.create(Registries.BIOME, GoodOldTimes.id("bee_biome/" + name))));

	private ForestryApiary() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, APIARY_ITEM, BEEALYZER, HABITAT_LOCATOR);
		// The apiary uses no MJ, so engines and power pipes must not find a receiver in it.
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, APIARY_ENTITY);
	}

	/** A machine that also ticks on the client, where its bees fly. */
	private static final class ApiaryBlock extends FactoryMachineBlock {
		private ApiaryBlock(Properties properties) {
			super(properties, ApiaryBlockEntity::new);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			if (!level.isClientSide()) {
				return super.getTicker(level, state, type);
			}
			return (tickLevel, pos, tickState, entity) -> {
				if (entity instanceof ApiaryBlockEntity apiary) {
					apiary.clientTick();
				}
			};
		}
	}
}
