package com.goodoldtimes.forestry;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.Ic2Energy;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * The engines of Forestry in the world: one block and item per {@link ForestryEngineKind}, the
 * block entity type of the peat-fired and the biogas engine ({@code good-old-times:forestry_engine}),
 * the electrical engine's own ({@code good-old-times:electrical_engine}, a node of the EU network),
 * the menu types of the two with a screen (under the kind's id) and the MJ lookup, which answers
 * every face of an engine with the engine's own store. Called from {@link Forestry#register()} after the parts and
 * the fluids.
 */
public final class ForestryEnergy {
	private static final Map<ForestryEngineKind, ForestryEngineBlock> BLOCKS = new EnumMap<>(ForestryEngineKind.class);
	private static final Map<ForestryEngineKind, BlockItem> ITEMS = new EnumMap<>(ForestryEngineKind.class);

	static {
		for (ForestryEngineKind kind : ForestryEngineKind.values()) {
			ForestryEngineBlock block = CoreBlocks.register(kind.id(), properties -> new ForestryEngineBlock(kind, properties),
					engineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** The peat-fired and the biogas engine, id {@code good-old-times:forestry_engine}. */
	public static final BlockEntityType<ForestryEngineBlockEntity> ENGINE_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("forestry_engine"),
			FabricBlockEntityTypeBuilder.create(ForestryEngineBlockEntity::new, BLOCKS.get(ForestryEngineKind.PEAT_FIRED),
					BLOCKS.get(ForestryEngineKind.BIOGAS)).build());

	/** The electrical engine, id {@code good-old-times:electrical_engine}. */
	public static final BlockEntityType<ElectricalEngineBlockEntity> ELECTRICAL_ENGINE_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(ForestryEngineKind.ELECTRICAL.id()),
			FabricBlockEntityTypeBuilder.create(ElectricalEngineBlockEntity::new, BLOCKS.get(ForestryEngineKind.ELECTRICAL)).build());

	/** The peat-fired engine's screen, id {@code good-old-times:peat_fired_engine}. */
	public static final MenuType<PeatEngineMenu> PEAT_ENGINE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(ForestryEngineKind.PEAT_FIRED.id()), new MenuType<>(PeatEngineMenu::client, FeatureFlags.VANILLA_SET));

	/** The biogas engine's screen, id {@code good-old-times:biogas_engine}. */
	public static final MenuType<BiogasEngineMenu> BIOGAS_ENGINE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(ForestryEngineKind.BIOGAS.id()), new MenuType<>(BiogasEngineMenu::client, FeatureFlags.VANILLA_SET));

	private ForestryEnergy() {
	}

	static void register() {
		for (ForestryEngineKind kind : ForestryEngineKind.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, ITEMS.get(kind));
		}
		// Every face of an engine takes MJ from another engine into the engine's own store.
		BuildCraftEnergy.MJ.registerForBlockEntity((engine, context) -> engine.rule().buffer(), ENGINE_BLOCK_ENTITY);
		BuildCraftEnergy.MJ.registerForBlockEntity((engine, context) -> engine.rule().buffer(), ELECTRICAL_ENGINE_BLOCK_ENTITY);
		// The electrical engine takes EU on every face.
		Ic2Energy.EU.registerSelf(ELECTRICAL_ENGINE_BLOCK_ENTITY);
		// The biogas engine's tanks take fluids on every face but its front.
		FluidStorage.SIDED.registerForBlockEntity(ForestryEngineBlockEntity::fluidStorage, ENGINE_BLOCK_ENTITY);
	}

	public static ForestryEngineBlock block(ForestryEngineKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(ForestryEngineKind kind) {
		return ITEMS.get(kind);
	}

	/**
	 * The engine of 1.2.5: hardness 3.5 (blast resistance following it), stone, broken with any
	 * pickaxe to drop; not a full cube, so it hides none of its neighbours' faces and carries no
	 * redstone through it.
	 */
	private static BlockBehaviour.Properties engineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.strength(3.5F)
				.requiresCorrectToolForDrops()
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false);
	}
}
