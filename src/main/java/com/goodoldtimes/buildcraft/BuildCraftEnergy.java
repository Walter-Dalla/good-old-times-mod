package com.goodoldtimes.buildcraft;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * The engines of BuildCraft Energy 3.1.5 in the world: one block and item per {@link EngineKind},
 * a menu type for each kind with a screen (under the kind's id), one block entity type for the three
 * ({@code good-old-times:buildcraft_engine}) and the MJ lookup.
 * Called from {@link BuildCraft#register()} after the items and the fluids.
 */
public final class BuildCraftEnergy {
	/** The MJ receiver of a block, id {@code good-old-times:mj}; no context. */
	public static final BlockApiLookup<MjReceiver, Void> MJ = BlockApiLookup.get(GoodOldTimes.id("mj"), MjReceiver.class, Void.class);

	private static final Map<EngineKind, EngineBlock> BLOCKS = new EnumMap<>(EngineKind.class);
	private static final Map<EngineKind, BlockItem> ITEMS = new EnumMap<>(EngineKind.class);
	private static final Map<EngineKind, MenuType<EngineMenu>> MENU_TYPES = new EnumMap<>(EngineKind.class);

	static {
		for (EngineKind kind : EngineKind.values()) {
			EngineBlock block = CoreBlocks.register(kind.id(), properties -> new EngineBlock(kind, properties),
					engineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
			if (kind.hasMenu()) {
				MENU_TYPES.put(kind, Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(kind.id()),
						new MenuType<>((containerId, inventory) -> EngineMenu.client(kind, containerId, inventory), FeatureFlags.VANILLA_SET)));
			}
		}
	}

	/** One type for the three engines, id {@code good-old-times:buildcraft_engine}. */
	public static final BlockEntityType<EngineBlockEntity> BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("buildcraft_engine"),
			FabricBlockEntityTypeBuilder.create(EngineBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	private BuildCraftEnergy() {
	}

	static void register() {
		for (EngineKind kind : EngineKind.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_ENERGY, ITEMS.get(kind));
		}
		// Every face of an engine takes MJ from another engine into the engine's own store.
		MJ.registerForBlockEntity((engine, context) -> engine.rule().buffer(), BLOCK_ENTITY);
		// The combustion engine's tanks take fluids on every face but its front.
		FluidStorage.SIDED.registerForBlockEntity(EngineBlockEntity::fluidStorage, BLOCK_ENTITY);
	}

	public static EngineBlock block(EngineKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(EngineKind kind) {
		return ITEMS.get(kind);
	}

	/** The menu type of a kind with a screen ({@link EngineKind#hasMenu()}), else null. */
	public static MenuType<EngineMenu> menuType(EngineKind kind) {
		return MENU_TYPES.get(kind);
	}

	/**
	 * The engine of 3.1.5: hardness 0.5 (blast resistance following it), metal, mined fastest with
	 * a pickaxe but dropped by hand too; not a full cube, so it hides none of its neighbours' faces
	 * and carries no redstone through it.
	 */
	private static BlockBehaviour.Properties engineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(0.5F)
				.sound(BlockSoundSets.METAL)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false);
	}
}
