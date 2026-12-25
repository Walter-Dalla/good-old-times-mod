package com.goodoldtimes.ee2.area;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import com.goodoldtimes.ee2.area.AreaAction.Kind;
import com.goodoldtimes.ee2.area.AreaAction.Target;
import com.goodoldtimes.ee2.area.AreaRule.Outcome;
import com.goodoldtimes.ee2.area.AreaRule.Site;
import com.goodoldtimes.ee2.area.Shape.Cell;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Runs an {@link AreaAction} in the world, for a player and the item in use. Which blocks each {@link Kind} names is in
 * {@code docs/modpack/equivalent-exchange-2-areas.md}.
 */
public final class AreaBinding {
	/** One block in this many gives each of the two puffs. */
	private static final int PUFF_CHANCE = 8;
	private static final String RUBY_ORE = "good-old-times:ruby_ore";
	/** The ores that were one block of RedPower, so that a vein links them. The game's emerald stands for its green sapphire. */
	private static final Set<String> REDPOWER_ORES = Set.of(RUBY_ORE, "good-old-times:sapphire_ore", "good-old-times:silver_ore",
			"good-old-times:tungsten_ore", "good-old-times:nikolite_ore", "minecraft:emerald_ore");

	private AreaBinding() {
	}

	/**
	 * One use of an item.
	 *
	 * @param fuel     reads the fuel of the item, once, before the walk
	 * @param setFuel  writes the fuel left, once, after the walk
	 * @param purchase buys one reagent from the player and returns its units, 0 for none; it does not write the fuel
	 * @param drops    takes what the blocks give, in stacks that are never empty
	 */
	public record Use(ServerLevel level, ServerPlayer player, ItemStack stack, IntSupplier fuel, IntConsumer setFuel, IntSupplier purchase,
			Consumer<ItemStack> drops) {
	}

	/** What a use does to a block. */
	@FunctionalInterface
	public interface Change {
		/** False when the block stays as it was, which costs nothing and does not continue a vein. */
		boolean at(BlockPos pos, BlockState state);
	}

	/** Runs {@code action}, breaking each block for what it gives. */
	public static Outcome run(AreaAction action, Use use) {
		return run(action, use, (pos, state) -> breakBlock(use, pos, state));
	}

	/** Runs {@code action}, doing {@code change} to each block. */
	public static Outcome run(AreaAction action, Use use, Change change) {
		int before = use.fuel.getAsInt();
		Outcome outcome = AreaRule.run(action, new Site() {
			@Override
			public Target read(Cell cell) {
				BlockPos pos = pos(cell);
				// A chunk that is not there is not loaded for this.
				return new Present(use, pos, use.level.hasChunkAt(pos) ? use.level.getBlockState(pos) : Blocks.AIR.defaultBlockState());
			}

			@Override
			public boolean act(Cell cell) {
				BlockPos pos = pos(cell);
				return change.at(pos, use.level.getBlockState(pos));
			}
		}, before, use.purchase);
		if (outcome.balance() != before) {
			use.setFuel.accept(outcome.balance());
		}
		return outcome;
	}

	/** Breaks the block at {@code pos} for what it gives to the item in use, with the puffs at its place. */
	public static boolean breakBlock(Use use, BlockPos pos, BlockState state) {
		if (!take(use, pos, state, Block.getDrops(state, use.level, pos, use.level.getBlockEntity(pos), use.player, use.stack))) {
			return false;
		}
		puff(use.level, pos);
		return true;
	}

	/**
	 * Takes the block at {@code pos} away and gives {@code drops} for it, with no puff. What a container holds falls where it stood.
	 *
	 * @return false when the block is still there
	 */
	public static boolean take(Use use, BlockPos pos, BlockState state, List<ItemStack> drops) {
		// A block in water leaves the water, as when a player breaks it; lava that flows is itself the block.
		BlockState left = state.is(Blocks.LAVA) ? Blocks.AIR.defaultBlockState() : state.getFluidState().createLegacyBlock();
		if (!use.level.setBlock(pos, left, Block.UPDATE_ALL)) {
			return false;
		}
		for (ItemStack drop : drops) {
			if (!drop.isEmpty()) {
				use.drops.accept(drop);
			}
		}
		return true;
	}

	/** Smoke and a small cloud at the corner of {@code pos}, each by its own draw. */
	public static void puff(ServerLevel level, BlockPos pos) {
		for (ParticleOptions particle : List.of(ParticleTypes.LARGE_SMOKE, ParticleTypes.POOF)) {
			if (level.getRandom().nextInt(PUFF_CHANCE) == 0) {
				level.sendParticles(particle, pos.getX(), pos.getY(), pos.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			}
		}
	}

	/** Whether the use may change {@code pos}: its chunk is loaded, and the player may. */
	public static boolean mayChange(Use use, BlockPos pos) {
		return use.level.hasChunkAt(pos) && mayChange(use.level, use.player, pos, Direction.UP, use.stack);
	}

	/** Whether the player may change {@code pos}, from {@code side}: spawn protection, the world border and adventure mode. */
	public static boolean mayChange(ServerLevel level, ServerPlayer player, BlockPos pos, Direction side, ItemStack stack) {
		return level.mayInteract(player, pos) && player.mayUseItemAt(pos, side, stack);
	}

	public static BlockPos pos(Cell cell) {
		return new BlockPos(cell.x(), cell.y(), cell.z());
	}

	public static Cell cell(BlockPos pos) {
		return new Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	private record Present(Use use, BlockPos pos, BlockState state) implements Target {
		@Override
		public String block() {
			String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
			return REDPOWER_ORES.contains(id) ? RUBY_ORE : id;
		}

		@Override
		public boolean is(Kind kind) {
			return switch (kind) {
				case ORE -> state.is(ConventionalBlockTags.ORES);
				case LOG -> state.is(BlockTags.LOGS);
				case LEAVES -> state.is(BlockTags.LEAVES);
				case SHEARED -> state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(Blocks.COBWEB) || state.is(Blocks.SHORT_GRASS)
						|| state.is(Blocks.FERN) || state.is(Blocks.DEAD_BUSH);
				case PICKAXE -> state.is(BlockTags.MINEABLE_WITH_PICKAXE);
				case SHOVEL -> state.is(BlockTags.MINEABLE_WITH_SHOVEL);
			};
		}

		@Override
		public boolean air() {
			return state.isAir();
		}

		@Override
		public boolean blockEntity() {
			return state.hasBlockEntity();
		}

		@Override
		public boolean cube() {
			return state.isCollisionShapeFullBlock(use.level, pos);
		}

		@Override
		public boolean flowingLava() {
			return state.is(Blocks.LAVA) && !state.getFluidState().isSource();
		}

		/** Water that bubbles is still water, which no use takes. */
		@Override
		public float hardness() {
			return (state.is(Blocks.BUBBLE_COLUMN) ? Blocks.WATER.defaultBlockState() : state).getDestroySpeed(use.level, pos);
		}

		@Override
		public boolean locked() {
			return !mayChange(use, pos);
		}
	}
}
