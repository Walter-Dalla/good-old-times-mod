package com.goodoldtimes.buildcraft;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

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

/**
 * The pipes of BuildCraft Transport 3.1.5 in the world: one block and item per kind of
 * {@link PipeKind#buildcraft()}, under the kind's id, the pipe waterproof item, one block entity type per transport
 * ({@code item_pipe}, {@code fluid_pipe}, {@code power_pipe}, {@code structure_pipe}), the diamond pipe's menu
 * type and the lookups: items
 * and fluids by face, MJ on every face, each asked to the block entity.
 * Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftTransport {
	private static final Map<PipeKind, GenericPipeBlock> BLOCKS = new EnumMap<>(PipeKind.class);
	private static final Map<PipeKind, BlockItem> ITEMS = new EnumMap<>(PipeKind.class);

	static {
		for (PipeKind kind : PipeKind.buildcraft()) {
			GenericPipeBlock block = CoreBlocks.register(kind.id(), properties -> new GenericPipeBlock(kind, properties),
					pipeProperties(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** Made from green dye; above a transport pipe it makes the waterproof pipe of the same material. */
	public static final Item PIPE_WATERPROOF = CoreItems.register("pipe_waterproof", Item::new, new Item.Properties());

	/** The block entity of the pipes that carry items, {@code good-old-times:item_pipe}. */
	public static final BlockEntityType<ItemPipeBlockEntity> ITEM_PIPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("item_pipe"), FabricBlockEntityTypeBuilder.create(ItemPipeBlockEntity::new, blocks(PipeTransport.ITEMS)).build());
	/** The block entity of the pipes that carry liquids, {@code good-old-times:fluid_pipe}. */
	public static final BlockEntityType<FluidPipeBlockEntity> FLUID_PIPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("fluid_pipe"), FabricBlockEntityTypeBuilder.create(FluidPipeBlockEntity::new, blocks(PipeTransport.FLUIDS)).build());
	/** The block entity of the pipes that carry MJ, {@code good-old-times:power_pipe}. */
	public static final BlockEntityType<PowerPipeBlockEntity> POWER_PIPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("power_pipe"), FabricBlockEntityTypeBuilder.create(PowerPipeBlockEntity::new, blocks(PipeTransport.POWER)).build());
	/** The block entity of the structure pipes, {@code good-old-times:structure_pipe}: only their wires and gate. */
	public static final BlockEntityType<StructurePipeBlockEntity> STRUCTURE_PIPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("structure_pipe"),
			FabricBlockEntityTypeBuilder.create(StructurePipeBlockEntity::new, blocks(PipeTransport.STRUCTURE)).build());

	/** The screen of the diamond pipe's filter, {@code good-old-times:diamond_transport_pipe}. */
	private static final MenuType<DiamondPipeMenu> DIAMOND_PIPE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(PipeKind.DIAMOND_TRANSPORT_PIPE.id()), new MenuType<>(DiamondPipeMenu::client, FeatureFlags.VANILLA_SET));

	private BuildCraftTransport() {
	}

	/** The menu type of the diamond pipe's filter. */
	public static MenuType<DiamondPipeMenu> diamondPipeMenu() {
		return DIAMOND_PIPE_MENU;
	}

	static void register() {
		for (PipeKind kind : PipeKind.buildcraft()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_TRANSPORT, ITEMS.get(kind));
		}
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_TRANSPORT, PIPE_WATERPROOF);
		ItemStorage.SIDED.registerForBlockEntity(ItemPipeBlockEntity::itemStorage, ITEM_PIPE);
		FluidStorage.SIDED.registerForBlockEntity(FluidPipeBlockEntity::fluidStorage, FLUID_PIPE);
		BuildCraftEnergy.MJ.registerForBlockEntities((pipe, context) -> ((GenericPipeBlockEntity) pipe).mjReceiver(),
				ITEM_PIPE, FLUID_PIPE, POWER_PIPE);
	}

	/** The block of one of BuildCraft's own kinds ({@link PipeKind#buildcraft()}); any other kind throws. */
	public static GenericPipeBlock block(PipeKind kind) {
		return registered(BLOCKS, kind);
	}

	/** The item of one of BuildCraft's own kinds ({@link PipeKind#buildcraft()}); any other kind throws. */
	public static BlockItem item(PipeKind kind) {
		return registered(ITEMS, kind);
	}

	private static <T> T registered(Map<PipeKind, T> pipes, PipeKind kind) {
		T pipe = pipes.get(kind);
		if (pipe == null) {
			throw new IllegalArgumentException("BuildCraft registers no pipe of kind " + kind);
		}
		return pipe;
	}

	/** The block entity type of the pipes that carry {@code transport}. */
	public static BlockEntityType<? extends GenericPipeBlockEntity> blockEntityType(PipeTransport transport) {
		return switch (transport) {
			case ITEMS -> ITEM_PIPE;
			case FLUIDS -> FLUID_PIPE;
			case POWER -> POWER_PIPE;
			case STRUCTURE -> STRUCTURE_PIPE;
		};
	}

	/** The pipe blocks that carry {@code transport}. */
	private static Block[] blocks(PipeTransport transport) {
		return BLOCKS.entrySet().stream().filter(entry -> entry.getKey().transport() == transport).map(Map.Entry::getValue)
				.toArray(Block[]::new);
	}

	/**
	 * The pipe of 3.1.5: glass, with no hardness set, so broken at once by hand; not a full cube, so
	 * it hides none of its neighbours' faces and carries no redstone through it. A new set each call.
	 */
	public static BlockBehaviour.Properties pipeProperties() {
		return BlockBehaviour.Properties.of()
				.instabreak()
				.sound(BlockSoundSets.GLASS)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false);
	}
}
