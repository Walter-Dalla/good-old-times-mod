package com.goodoldtimes.ic2;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 generators; called from {@link Ic2#register()}. Each
 * {@link GeneratorKind} in the world has a block, its item and a menu type, all under the kind's
 * id; the five share one block entity type, {@code good-old-times:ic2_generator}.
 */
public final class Ic2Generators {
	/** The kinds placed in the world, in creative-tab order: all five. */
	private static final List<GeneratorKind> KINDS = List.of(GeneratorKind.values());

	private static final Map<GeneratorKind, GeneratorBlock> BLOCKS = new EnumMap<>(GeneratorKind.class);
	private static final Map<GeneratorKind, BlockItem> ITEMS = new EnumMap<>(GeneratorKind.class);
	private static final Map<GeneratorKind, MenuType<GeneratorMenu>> MENU_TYPES = new EnumMap<>(GeneratorKind.class);

	static {
		for (GeneratorKind kind : KINDS) {
			GeneratorBlock block = CoreBlocks.register(kind.id(), properties -> new GeneratorBlock(kind, properties),
					generatorProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new GeneratorItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
			MENU_TYPES.put(kind, Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(kind.id()),
					new MenuType<>((containerId, inventory) -> GeneratorMenu.client(kind, containerId, inventory), FeatureFlags.VANILLA_SET)));
		}
	}

	/** One type for the generators, id {@code good-old-times:ic2_generator}. */
	public static final BlockEntityType<GeneratorBlockEntity> BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(GeneratorKind.GENERATOR.id()),
			FabricBlockEntityTypeBuilder.create(GeneratorBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	private Ic2Generators() {
	}

	static void register() {
		for (GeneratorKind kind : KINDS) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ITEMS.get(kind));
		}
		Ic2Energy.EU.registerSelf(BLOCK_ENTITY);
		// The geothermal generator takes lava from pipes on every face; the other kinds have no storage.
		FluidStorage.SIDED.registerForBlockEntity(GeneratorBlockEntity::fluidStorage, BLOCK_ENTITY);
		Ic2Wind.register();
	}

	/** The kinds placed in the world, in creative-tab order. */
	public static List<GeneratorKind> kinds() {
		return KINDS;
	}

	public static GeneratorBlock block(GeneratorKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(GeneratorKind kind) {
		return ITEMS.get(kind);
	}

	public static MenuType<GeneratorMenu> menuType(GeneratorKind kind) {
		return MENU_TYPES.get(kind);
	}

	/** The generators of 1.2.5: hardness 3 (blast resistance following it), metal, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties generatorProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(3.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}

	/**
	 * Whether the kind's output is fixed, so its item says it: the fuel generator, the geothermal
	 * generator and the solar panel. The water mill and the wind mill change theirs.
	 */
	public static boolean fixedOutput(GeneratorKind kind) {
		return kind == GeneratorKind.GENERATOR || kind == GeneratorKind.GEOTHERMAL || kind == GeneratorKind.SOLAR_PANEL;
	}

	/** {@code tooltip.good-old-times.generator.output}, with the packet as its argument. */
	public static final String OUTPUT_TOOLTIP = "tooltip.good-old-times.generator.output";

	/** A generator's item: the fixed-output kinds add a line with their EU per tick. */
	private static final class GeneratorItem extends BlockItem {
		private final GeneratorKind kind;

		GeneratorItem(GeneratorBlock block, Item.Properties properties) {
			super(block, properties);
			this.kind = block.kind();
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder,
				TooltipFlag flag) {
			if (fixedOutput(kind)) {
				builder.accept(Component.translatable(OUTPUT_TOOLTIP, kind.packet()).withStyle(ChatFormatting.GRAY));
			}
		}
	}
}
