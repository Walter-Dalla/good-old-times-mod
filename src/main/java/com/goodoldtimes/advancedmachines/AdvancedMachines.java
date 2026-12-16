package com.goodoldtimes.advancedmachines;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.Ic2Energy;
import com.goodoldtimes.ic2.Ic2Sounds;
import com.goodoldtimes.ic2.MachineBlock;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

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
 * Registration of Advanced Machines 4.1: the three machines ({@link AdvancedKind}, ids from
 * {@link AdvancedKind#id()}), their items, one menu type each under the machine's id, the block
 * entity type they share and the refined iron dust; each machine plays the operation sound of the
 * IC2 machine it is the fast version of.
 */
public final class AdvancedMachines {
	private static final Map<AdvancedKind, AdvancedMachineBlock> BLOCKS = new EnumMap<>(AdvancedKind.class);
	private static final Map<AdvancedKind, BlockItem> ITEMS = new EnumMap<>(AdvancedKind.class);
	private static final Map<AdvancedKind, MenuType<AdvancedMachineMenu>> MENUS = new EnumMap<>(AdvancedKind.class);

	static {
		for (AdvancedKind kind : AdvancedKind.values()) {
			AdvancedMachineBlock block = CoreBlocks.register(kind.id(), properties -> new AdvancedMachineBlock(kind, properties),
					machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(),
					properties -> new MachineBlock.MachineItem(block, AdvancedBuffer.BASE_MAX_INPUT, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
			MENUS.put(kind, Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(kind.id()),
					new MenuType<>((containerId, inventory) -> AdvancedMachineMenu.client(kind, containerId, inventory),
							FeatureFlags.VANILLA_SET)));
		}
	}

	/** One type for the three machines, id {@code good-old-times:advanced_machine}. */
	public static final BlockEntityType<AdvancedMachineBlockEntity> ADVANCED_MACHINE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("advanced_machine"),
			FabricBlockEntityTypeBuilder.create(AdvancedMachineBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	/** What the rotary macerator makes of iron with coal beside it; smelts into refined iron. */
	public static final Item REFINED_IRON_DUST = CoreItems.register("refined_iron_dust", Item::new, new Item.Properties());

	private AdvancedMachines() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		for (AdvancedKind kind : AdvancedKind.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.ADVANCED_MACHINES, ITEMS.get(kind));
		}
		CoreCreativeTab.add(CoreCreativeTab.Tab.ADVANCED_MACHINES, REFINED_IRON_DUST);
		Ic2Energy.EU.registerSelf(ADVANCED_MACHINE);
		Ic2Sounds.blockOperation(block(AdvancedKind.ROTARY_MACERATOR), Ic2Sounds.MACERATOR_OP, Ic2Sounds.INTERRUPT_ONE);
		Ic2Sounds.blockOperation(block(AdvancedKind.SINGULARITY_COMPRESSOR), Ic2Sounds.COMPRESSOR_OP, Ic2Sounds.INTERRUPT_ONE);
		Ic2Sounds.blockOperation(block(AdvancedKind.CENTRIFUGE_EXTRACTOR), Ic2Sounds.EXTRACTOR_OP, Ic2Sounds.INTERRUPT_ONE);
	}

	public static AdvancedMachineBlock block(AdvancedKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(AdvancedKind kind) {
		return ITEMS.get(kind);
	}

	public static MenuType<AdvancedMachineMenu> menuType(AdvancedKind kind) {
		return MENUS.get(kind);
	}

	/** As the IC2 machines: hardness 2 (blast resistance following it), metal, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties machineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(2.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}
}
