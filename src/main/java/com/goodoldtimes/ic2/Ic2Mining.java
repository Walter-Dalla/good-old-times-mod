package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.device.MinerRule;
import com.goodoldtimes.ic2.device.PumpRule;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 mining; called from {@link Ic2#register()}. The pump and the
 * miner: their blocks, items, block entity types and menu types; the mining pipe and its tip.
 */
public final class Ic2Mining {
	/** The pump: takes the water or lava source below it; drops a machine casing. */
	public static final MachineBlock PUMP = CoreBlocks.register("ic2_pump",
			properties -> new MachineBlock(PumpBlockEntity::new, properties) {
				@Override
				public WrenchRule.Target wrenchTarget() {
					return WrenchRule.Target.PUMP;
				}
			}, machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem PUMP_ITEM = CoreItems.register("ic2_pump",
			properties -> new MachineBlock.MachineItem(PUMP, PumpRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The pump's block entity type, id {@code good-old-times:ic2_pump}. */
	public static final BlockEntityType<PumpBlockEntity> PUMP_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("ic2_pump"),
			FabricBlockEntityTypeBuilder.create(PumpBlockEntity::new, PUMP).build());
	/** The pump's screen, id {@code good-old-times:ic2_pump}. */
	public static final MenuType<PumpMenu> PUMP_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("ic2_pump"), new MenuType<>(PumpMenu::client, FeatureFlags.VANILLA_SET));
	/** The miner: digs a shaft of mining pipes under itself; drops a machine casing. */
	public static final MachineBlock MINER = CoreBlocks.register("miner",
			properties -> new MachineBlock(MinerBlockEntity::new, properties) {
				@Override
				public WrenchRule.Target wrenchTarget() {
					return WrenchRule.Target.MINER;
				}
			}, machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem MINER_ITEM = CoreItems.register("miner",
			properties -> new MachineBlock.MachineItem(MINER, MinerRule.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The miner's block entity type, id {@code good-old-times:miner}. */
	public static final BlockEntityType<MinerBlockEntity> MINER_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("miner"),
			FabricBlockEntityTypeBuilder.create(MinerBlockEntity::new, MINER).build());
	/** The miner's screen, id {@code good-old-times:miner}. */
	public static final MenuType<MinerMenu> MINER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("miner"), new MenuType<>(MinerMenu::client, FeatureFlags.VANILLA_SET));
	/** The miner's shaft: a thin pole; mined with a pickaxe it drops itself. */
	public static final MiningPipeBlock MINING_PIPE = CoreBlocks.register("ic2_mining_pipe",
			properties -> new MiningPipeBlock(properties, false), pipeProperties().noOcclusion(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem MINING_PIPE_ITEM = CoreItems.register("ic2_mining_pipe",
			properties -> new MiningPipeBlock.PipeItem(MINING_PIPE, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The lowest piece of the shaft: a full block with no item of its own; mined, it drops a mining pipe. */
	public static final MiningPipeBlock MINING_PIPE_TIP = CoreBlocks.register("ic2_mining_pipe_tip",
			properties -> new MiningPipeBlock(properties, true), pipeProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	private Ic2Mining() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, PUMP_ITEM, MINER_ITEM, MINING_PIPE_ITEM);
		Ic2Energy.EU.registerSelf(PUMP_ENTITY);
		Ic2Energy.EU.registerSelf(MINER_ENTITY);
		// As in 1.95b both loop while the block shows active.
		Ic2Sounds.blockLoop(PUMP, Ic2Sounds.PUMP_OP);
		Ic2Sounds.blockLoop(MINER, Ic2Sounds.MINER_OP);
	}

	/** The machines of 1.2.5: hardness 2 (blast resistance following it), metal, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties machineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(2.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}

	/** The pipe and its tip: hardness 6, 1.2.5's blast resistance 10 (6 on today's scale), metal, any pickaxe. */
	private static BlockBehaviour.Properties pipeProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(6.0F, 6.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}
}
