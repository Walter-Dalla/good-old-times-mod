package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * How each block becomes a blueprint cell and is built back ({@code docs/modpack/buildcraft-plantas.md}).
 * A block without a rule of its own takes the default rule: the cell keeps
 * the state, the whole block entity data and the block's drops; it is valid where the world holds
 * the same block; building sets the state and loads the data into the new block entity; a turn
 * turns the state; the cost is the stored drops, or the block's item when none were stored.
 */
public final class BlueprintBlockRules {
	/** One left turn of a blueprint, as a turn of a block state. */
	public static final Rotation LEFT_TURN = Rotation.CLOCKWISE_90;

	/** The rule of a block. Every method has the default rule's behaviour. */
	public interface Rule {
		/** The cell of the block at {@code pos} (not air). */
		default BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			return defaultCapture(level, pos, state);
		}

		/** Whether the builder never builds the cell: it always counts as done and costs nothing. */
		default boolean ignored(BlueprintCell cell) {
			return false;
		}

		/** Whether the world at {@code pos} already holds what the cell asks for. */
		default boolean valid(BlueprintCell cell, Level level, BlockPos pos) {
			return level.getBlockState(pos).is(cell.state().getBlock());
		}

		/** Builds the cell at {@code pos}. */
		default void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			defaultBuild(cell, level, pos);
		}

		/** The cell after one left turn of its blueprint. */
		default BlueprintCell rotateLeft(BlueprintCell cell) {
			return cell.withState(cell.state().rotate(LEFT_TURN));
		}

		/** What building the cell costs. */
		default List<ItemStack> requirements(BlueprintCell cell) {
			return storedOrBlockItem(cell);
		}

		/**
		 * Called for the cell built at {@code pos} once the whole blueprint is built, so that a block
		 * whose state depends on its neighbours gets it back once they exist. Nothing by default.
		 */
		default void postProcess(BlueprintCell cell, ServerLevel level, BlockPos pos) {
		}
	}

	/** The rule of every block without one of its own. */
	public static final Rule DEFAULT = new Rule() {
	};

	private static final Map<Block, Rule> RULES = new HashMap<>();
	private static final List<FamilyRule> FAMILIES = new ArrayList<>();

	private record FamilyRule(Predicate<Block> family, Rule rule) {
	}

	private BlueprintBlockRules() {
	}

	/** Gives {@code block} its own rule, replacing the one it had. */
	public static void register(Block block, Rule rule) {
		RULES.put(Objects.requireNonNull(block), Objects.requireNonNull(rule));
	}

	/**
	 * Gives every block of a family (a block class, for instance) a rule; a block's own rule wins,
	 * and among families the first registered wins.
	 */
	public static void registerFamily(Predicate<Block> family, Rule rule) {
		FAMILIES.add(new FamilyRule(Objects.requireNonNull(family), Objects.requireNonNull(rule)));
	}

	/** The rule of {@code block}: its own, else its family's, else {@link #DEFAULT}. */
	public static Rule rule(Block block) {
		Rule own = RULES.get(block);
		if (own != null) {
			return own;
		}
		for (FamilyRule family : FAMILIES) {
			if (family.family().test(block)) {
				return family.rule();
			}
		}
		return DEFAULT;
	}

	/** The rule of a cell's block. */
	public static Rule rule(BlueprintCell cell) {
		return rule(cell.state().getBlock());
	}

	/** The cell of the world at {@code pos}, or null (nothing) when it holds air. */
	public static BlueprintCell capture(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return null;
		}
		return rule(state.getBlock()).capture(level, pos, state);
	}

	public static boolean ignored(BlueprintCell cell) {
		return rule(cell).ignored(cell);
	}

	public static boolean valid(BlueprintCell cell, Level level, BlockPos pos) {
		return rule(cell).valid(cell, level, pos);
	}

	public static void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
		rule(cell).build(cell, level, pos);
	}

	public static BlueprintCell rotateLeft(BlueprintCell cell) {
		return rule(cell).rotateLeft(cell);
	}

	public static List<ItemStack> requirements(BlueprintCell cell) {
		return rule(cell).requirements(cell);
	}

	public static void postProcess(BlueprintCell cell, ServerLevel level, BlockPos pos) {
		rule(cell).postProcess(cell, level, pos);
	}

	/** The default capture: the state, the block entity data without position or id, the drops. */
	public static BlueprintCell defaultCapture(ServerLevel level, BlockPos pos, BlockState state) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		return new BlueprintCell(state,
				blockEntity == null ? null : blockEntity.saveWithoutMetadata(level.registryAccess()),
				Block.getDrops(state, level, pos, blockEntity, null, ItemStack.EMPTY));
	}

	/** The default build: sets the state, then loads the cell's data into the new block entity. */
	public static void defaultBuild(BlueprintCell cell, ServerLevel level, BlockPos pos) {
		level.setBlock(pos, cell.state(), Block.UPDATE_ALL);
		loadBlockEntityData(cell, level, pos);
	}

	/** Loads the cell's block entity data, if any, into the block entity at {@code pos}. */
	public static void loadBlockEntityData(BlueprintCell cell, Level level, BlockPos pos) {
		if (!cell.hasBlockEntityData()) {
			return;
		}
		BlockEntity blockEntity = level.getBlockEntity(pos);
		if (blockEntity == null) {
			return;
		}
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(blockEntity.problemPath(), GoodOldTimes.LOGGER)) {
			blockEntity.loadWithComponents(TagValueInput.create(reporter, level.registryAccess(), cell.blockEntityData()));
		}
		blockEntity.setChanged();
	}

	/** The default cost: the stored requirements, else one of the block's item. */
	public static List<ItemStack> storedOrBlockItem(BlueprintCell cell) {
		List<ItemStack> stored = cell.requirements();
		return stored.isEmpty() ? blockItem(cell) : stored;
	}

	/** One of the block's item, or nothing when the block has no item. */
	public static List<ItemStack> blockItem(BlueprintCell cell) {
		return one(cell.state().getBlock().asItem());
	}

	/** One of {@code item}, or nothing for air. */
	public static List<ItemStack> one(Item item) {
		return item == Items.AIR ? List.of() : List.of(new ItemStack(item));
	}

	/**
	 * The rules of the vanilla categories of BuildCraft 3.1.5, carried to today's blocks; a block
	 * that became a family (doors, beds, signs, stairs) takes the rule through its block class.
	 * Called once from {@link BuildCraftBlueprints#register()}.
	 */
	static void registerVanillaRules() {
		for (Block block : List.of(Blocks.SNOW, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.ICE, Blocks.PISTON_HEAD, Blocks.MOVING_PISTON)) {
			register(block, IGNORED);
		}
		for (Block block : List.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.FARMLAND)) {
			register(block, DIRT);
		}
		register(Blocks.WATER, new Liquid(Items.WATER_BUCKET));
		register(Blocks.LAVA, new Liquid(Items.LAVA_BUCKET));
		register(Blocks.STONE, new CustomCost(Items.STONE));
		register(Blocks.REDSTONE_WIRE, new CustomCost(Items.REDSTONE));
		register(Blocks.CAKE, new CustomCost(Items.CAKE));
		register(Blocks.WHEAT, new CustomCost(Items.WHEAT_SEEDS));
		register(Blocks.PUMPKIN_STEM, new CustomCost(Items.PUMPKIN_SEEDS));
		register(Blocks.ATTACHED_PUMPKIN_STEM, new CustomCost(Items.PUMPKIN_SEEDS));
		register(Blocks.MELON_STEM, new CustomCost(Items.MELON_SEEDS));
		register(Blocks.ATTACHED_MELON_STEM, new CustomCost(Items.MELON_SEEDS));
		register(Blocks.GLOWSTONE, new CustomCost(Items.GLOWSTONE));
		for (Block block : List.of(Blocks.FURNACE, Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.DISPENSER)) {
			register(block, new EmptiedContainer(true));
		}
		register(Blocks.BREWING_STAND, new EmptiedContainer(false));
		register(Blocks.PISTON, PISTON);
		register(Blocks.STICKY_PISTON, PISTON);
		for (Block block : List.of(Blocks.RAIL, Blocks.POWERED_RAIL, Blocks.DETECTOR_RAIL, Blocks.GLASS_PANE, Blocks.TORCH,
				Blocks.WALL_TORCH, Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WALL_TORCH, Blocks.LADDER, Blocks.VINE, Blocks.OAK_TRAPDOOR,
				Blocks.OAK_FENCE_GATE, Blocks.LEVER, Blocks.STONE_BUTTON, Blocks.REPEATER, Blocks.JACK_O_LANTERN)) {
			register(block, BLOCK_ITEM_COST);
		}
		registerFamily(block -> block instanceof DoorBlock, DOOR);
		registerFamily(block -> block instanceof AbstractBedBlock, BED);
		registerFamily(block -> block instanceof SignBlock, BLOCK_ITEM_COST);
		registerFamily(block -> block instanceof StairBlock, BLOCK_ITEM_COST);
	}

	/** Never built, always valid, costs nothing, never turned. */
	public static final Rule IGNORED = new Rule() {
		@Override
		public boolean ignored(BlueprintCell cell) {
			return true;
		}

		@Override
		public boolean valid(BlueprintCell cell, Level level, BlockPos pos) {
			return true;
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
		}

		@Override
		public BlueprintCell rotateLeft(BlueprintCell cell) {
			return cell;
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return List.of();
		}
	};

	/** Dirt, grass and farmland: cost dirt, build dirt, valid on any of the three. */
	public static final Rule DIRT = new Rule() {
		@Override
		public boolean valid(BlueprintCell cell, Level level, BlockPos pos) {
			BlockState there = level.getBlockState(pos);
			return there.is(Blocks.DIRT) || there.is(Blocks.GRASS_BLOCK) || there.is(Blocks.FARMLAND);
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return one(Items.DIRT);
		}
	};

	/** Costs one of the block's item, whatever was stored; the rest as the default rule. */
	public static final Rule BLOCK_ITEM_COST = new Rule() {
		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return blockItem(cell);
		}
	};

	/** Built retracted, without its data; costs the block's item. */
	public static final Rule PISTON = new Rule() {
		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			BlockState state = cell.state();
			if (state.hasProperty(PistonBaseBlock.EXTENDED)) {
				state = state.setValue(PistonBaseBlock.EXTENDED, false);
			}
			level.setBlock(pos, state, Block.UPDATE_ALL);
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return blockItem(cell);
		}
	};

	/** Doors: built once from the lower half (both halves), which costs one door; the upper half is ignored. */
	public static final Rule DOOR = new Rule() {
		@Override
		public boolean ignored(BlueprintCell cell) {
			return upper(cell);
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			if (upper(cell)) {
				return;
			}
			BlockState lower = cell.state();
			level.setBlock(pos, lower, Block.UPDATE_ALL);
			level.setBlock(pos.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return upper(cell) ? List.of() : blockItem(cell);
		}

		private boolean upper(BlueprintCell cell) {
			return cell.state().getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
		}
	};

	/** Beds: built once from the foot (with the head in front of it), which costs one bed; the head is ignored. */
	public static final Rule BED = new Rule() {
		@Override
		public boolean ignored(BlueprintCell cell) {
			return head(cell);
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			if (head(cell)) {
				return;
			}
			defaultBuild(cell, level, pos);
			BlockState foot = cell.state();
			level.setBlock(pos.relative(foot.getValue(AbstractBedBlock.FACING)), foot.setValue(AbstractBedBlock.PART, BedPart.HEAD),
					Block.UPDATE_ALL);
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return head(cell) ? List.of() : blockItem(cell);
		}

		private boolean head(BlueprintCell cell) {
			return cell.state().getValue(AbstractBedBlock.PART) == BedPart.HEAD;
		}
	};

	/** A fixed cost; the rest as the default rule. */
	public record CustomCost(Item item) implements Rule {
		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return one(item);
		}
	}

	/**
	 * Water and lava: only a source is built (as a source), costing the bucket; any other level is
	 * ignored. A source is valid only over a source of the same block.
	 */
	public record Liquid(Item bucket) implements Rule {
		@Override
		public boolean ignored(BlueprintCell cell) {
			return !source(cell.state());
		}

		@Override
		public boolean valid(BlueprintCell cell, Level level, BlockPos pos) {
			if (!source(cell.state())) {
				return true;
			}
			BlockState there = level.getBlockState(pos);
			return there.is(cell.state().getBlock()) && source(there);
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			if (source(cell.state())) {
				level.setBlock(pos, cell.state().getBlock().defaultBlockState(), Block.UPDATE_ALL);
			}
		}

		@Override
		public BlueprintCell rotateLeft(BlueprintCell cell) {
			return cell;
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return source(cell.state()) ? one(bucket) : List.of();
		}

		private static boolean source(BlockState state) {
			return state.hasProperty(LiquidBlock.LEVEL) && state.getValue(LiquidBlock.LEVEL) == 0;
		}
	}

	/**
	 * Containers with an inventory rule: built as the default rule, then every slot emptied. The
	 * ones that also turned in the original cost the block's item; the others the stored drops.
	 */
	public record EmptiedContainer(boolean costsBlockItem) implements Rule {
		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			defaultBuild(cell, level, pos);
			if (level.getBlockEntity(pos) instanceof Container container) {
				container.clearContent();
			}
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return costsBlockItem ? blockItem(cell) : storedOrBlockItem(cell);
		}
	}
}
