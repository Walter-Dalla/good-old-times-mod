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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * How each block becomes a blueprint cell and is built back ({@code docs/modpack/buildcraft-plantas.md}
 * § Regras por bloco). A block without a rule of its own takes the default rule: the cell keeps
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
}
