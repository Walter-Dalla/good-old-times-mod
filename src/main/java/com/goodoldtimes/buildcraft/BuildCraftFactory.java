package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * The mining machines of BuildCraft Factory 3.1.5 in the world: the mining well, the mining pipe it
 * lays below itself, the frame and the quarry. Called from {@link BuildCraft#register()}, right
 * after the pipes.
 */
public final class BuildCraftFactory {
	/**
	 * The mining well: hardness 1.5, blast resistance 6 (1.2.5's 10 on today's scale), stone sound,
	 * mined fastest with a pickaxe but dropped by hand too.
	 */
	public static final MiningWellBlock MINING_WELL = CoreBlocks.register("mining_well", MiningWellBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.DIRT)
					.strength(1.5F, 6.0F)
					.sound(BlockSoundSets.STONE),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem MINING_WELL_ITEM = CoreItems.register("mining_well", properties -> new BlockItem(MINING_WELL, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The mining pipe: a thin glass column that breaks at once. */
	public static final MiningPipeBlock MINING_PIPE = CoreBlocks.register("buildcraft_mining_pipe", MiningPipeBlock::new,
			BlockBehaviour.Properties.of()
					.instabreak()
					.sound(BlockSoundSets.GLASS)
					.noOcclusion(),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem MINING_PIPE_ITEM = CoreItems.register("buildcraft_mining_pipe",
			properties -> new BlockItem(MINING_PIPE, properties), new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity of the mining well, {@code good-old-times:mining_well}. */
	public static final BlockEntityType<MiningWellBlockEntity> MINING_WELL_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("mining_well"),
			FabricBlockEntityTypeBuilder.create(MiningWellBlockEntity::new, MINING_WELL).build());

	/** The quarry's frame: a thin glass-like bar that breaks fast with anything. */
	public static final FrameBlock FRAME = CoreBlocks.register("buildcraft_frame", FrameBlock::new,
			BlockBehaviour.Properties.of()
					.strength(0.5F)
					.sound(BlockSoundSets.GLASS)
					.noOcclusion(),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem FRAME_ITEM = CoreItems.register("buildcraft_frame", properties -> new BlockItem(FRAME, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/**
	 * The quarry: hardness 1.5, blast resistance 6 (1.2.5's 10 on today's scale), stone sound,
	 * mined fastest with a pickaxe but dropped by hand too.
	 */
	public static final QuarryBlock QUARRY = CoreBlocks.register("quarry", QuarryBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(1.5F, 6.0F)
					.sound(BlockSoundSets.STONE),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem QUARRY_ITEM = CoreItems.register("quarry", properties -> new BlockItem(QUARRY, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity of the quarry, {@code good-old-times:quarry}. */
	public static final BlockEntityType<QuarryBlockEntity> QUARRY_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("quarry"),
			FabricBlockEntityTypeBuilder.create(QuarryBlockEntity::new, QUARRY).build());

	/**
	 * The chunk ticket an active quarry holds on its chunks: no timeout, kept in the save, loading
	 * and simulating.
	 */
	public static final TicketType QUARRY_TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, GoodOldTimes.id("quarry"),
			new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_PERSIST | TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	private BuildCraftFactory() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, MINING_WELL_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, MINING_PIPE_ITEM);
		BuildCraftEnergy.MJ.registerForBlockEntity((well, context) -> well.mjReceiver(), MINING_WELL_BLOCK_ENTITY);
		// The well takes no item, but item pipes beside it join it and carry what it digs.
		ItemStorage.SIDED.registerForBlockEntity((well, side) -> Storage.<ItemVariant>empty(), MINING_WELL_BLOCK_ENTITY);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, FRAME_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, QUARRY_ITEM);
		BuildCraftEnergy.MJ.registerForBlockEntity((quarry, context) -> quarry.mjReceiver(), QUARRY_BLOCK_ENTITY);
		// Like the well, the quarry takes no item, but item pipes beside it join it and carry what it digs.
		ItemStorage.SIDED.registerForBlockEntity((quarry, side) -> Storage.<ItemVariant>empty(), QUARRY_BLOCK_ENTITY);
	}
}
