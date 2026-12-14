package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.CableBlockEntity;
import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Mining;
import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.Ic2Terraformer;
import com.goodoldtimes.ic2.LuminatorBlock;
import com.goodoldtimes.ic2.ScaffoldBlock;
import com.goodoldtimes.ic2.construction.ScaffoldRule;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The blueprint rules IndustrialCraft 2 gave its blocks when BuildCraft was present
 * ({@code docs/modpack/buildcraft-ic2.md} § Plantas). The reinforced door needs none here: it is a
 * door, and the door family rule of {@link BlueprintBlockRules} already builds it from its lower
 * half for one door. Registered once from {@link BuildCraftIc2#register()}.
 */
public final class Ic2BlueprintRules {
	/** The damage one use of a painter costs the builder. */
	static final int PAINTER_USE = 1;
	/** The sticks a reinforced wooden scaffold costs on top of the scaffold. */
	static final int REINFORCING_STICKS = 2;

	/**
	 * Machines, generators, storage blocks, transformers, the reactor and the personal blocks: only
	 * the facing is kept (a block state today, turned by the default turn), so the block is built
	 * without its contents or energy; it costs one of its item.
	 */
	public static final BlueprintBlockRules.Rule FACING_ONLY = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			return BlueprintCell.of(state);
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			level.setBlock(pos, cell.state(), Block.UPDATE_ALL);
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return BlueprintBlockRules.blockItem(cell);
		}
	};

	/**
	 * Cables keep their type, paint and foam (state and block entity data, as the default rule);
	 * the cost, worked out at capture, is the cable's item, one use of the painter of its paint, and
	 * under foam one construction foam plus one use of the painter of the foam's colour (none for
	 * the foam's own grey).
	 */
	public static final BlueprintBlockRules.Rule CABLE = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			BlueprintCell captured = BlueprintBlockRules.defaultCapture(level, pos, state);
			CableBlock.Color underFoam = level.getBlockEntity(pos) instanceof CableBlockEntity cable ? cable.colorUnderFoam()
					: CableBlock.Color.NONE;
			return new BlueprintCell(state, captured.blockEntityData(), cableCost(state, underFoam));
		}
	};

	/** Construction foam walls: one construction foam and one use of the painter of the wall's colour (none for the foam's own grey). */
	public static final BlueprintBlockRules.Rule FOAM_WALL = new BlueprintBlockRules.Rule() {
		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			List<ItemStack> cost = new ArrayList<>();
			cost.add(new ItemStack(Ic2Foam.CONSTRUCTION_FOAM_ITEM));
			addFoamPainter(cost, cell.state().getValue(FoamWallBlock.COLOR));
			return cost;
		}
	};

	/** The wooden scaffold: one scaffold, and two sticks more when it was reinforced. */
	public static final BlueprintBlockRules.Rule SCAFFOLD = new BlueprintBlockRules.Rule() {
		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			List<ItemStack> cost = new ArrayList<>(BlueprintBlockRules.blockItem(cell));
			if (cell.state().getValue(ScaffoldBlock.STRENGTH) == ScaffoldRule.Kind.WOOD.reinforced()) {
				cost.add(new ItemStack(Items.STICK, REINFORCING_STICKS));
			}
			return cost;
		}
	};

	/**
	 * The luminator: built as the default rule, costing one luminator. A turn also turns the side
	 * it hangs from (the block itself does not turn its facing).
	 */
	public static final BlueprintBlockRules.Rule LUMINATOR = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell rotateLeft(BlueprintCell cell) {
			BlockState state = cell.state();
			return cell.withState(state.setValue(LuminatorBlock.FACING, BlueprintBlockRules.LEFT_TURN.rotate(state.getValue(LuminatorBlock.FACING))));
		}

		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return BlueprintBlockRules.blockItem(cell);
		}
	};

	private static boolean registered;

	private Ic2BlueprintRules() {
	}

	/** Registers the rules; a second call does nothing. */
	static synchronized void register() {
		if (registered) {
			return;
		}
		registered = true;
		for (Block block : facingOnlyBlocks()) {
			BlueprintBlockRules.register(block, FACING_ONLY);
		}
		for (CableType type : CableType.values()) {
			BlueprintBlockRules.register(Ic2.cableBlock(type), CABLE);
		}
		BlueprintBlockRules.register(Ic2Foam.CONSTRUCTION_FOAM_WALL, FOAM_WALL);
		BlueprintBlockRules.register(Ic2Construction.SCAFFOLD, SCAFFOLD);
		BlueprintBlockRules.register(Ic2Devices.LUMINATOR, LUMINATOR);
	}

	/**
	 * The blocks that held the original's machine, generator, storage and personal blocks: the
	 * IC2 machines of the first machine block (not the teleporter, the tesla coil or the
	 * cropmatron, which had another block and the default rule), the five generators and the
	 * reactor, the three storage blocks and the three transformers, the personal safe and the
	 * trade-o-mat.
	 */
	public static List<Block> facingOnlyBlocks() {
		List<Block> blocks = new ArrayList<>();
		for (MachineKind kind : Ic2Machines.electricKinds()) {
			blocks.add(Ic2Machines.electricBlock(kind));
		}
		blocks.addAll(List.of(Ic2Machines.IRON_FURNACE, Ic2Machines.INDUCTION_FURNACE, Ic2Machines.CANNING_MACHINE, Ic2Machines.ELECTROLYZER,
				Ic2Machines.MASS_FABRICATOR, Ic2Mining.MINER, Ic2Mining.PUMP, Ic2Devices.MAGNETIZER, Ic2Terraformer.TERRAFORMER));
		for (GeneratorKind kind : GeneratorKind.values()) {
			blocks.add(Ic2Generators.block(kind));
		}
		blocks.add(Ic2Reactor.NUCLEAR_REACTOR);
		for (StorageTier tier : StorageTier.values()) {
			blocks.add(Ic2.storageBlock(tier));
		}
		for (TransformerTier tier : TransformerTier.values()) {
			blocks.add(Ic2.transformerBlock(tier));
		}
		blocks.add(Ic2Personal.PERSONAL_SAFE);
		blocks.add(Ic2Personal.TRADE_O_MAT);
		return blocks;
	}

	/** What a cable in {@code state} costs; {@code underFoam} is its paint while foam covers it. */
	static List<ItemStack> cableCost(BlockState state, CableBlock.Color underFoam) {
		List<ItemStack> cost = new ArrayList<>();
		CableBlock block = (CableBlock) state.getBlock();
		cost.add(new ItemStack(Ic2.cableItem(block.type())));
		boolean foamed = state.getValue(CableBlock.FOAM) != CableBlock.Foam.NONE;
		CableBlock.Color paint = foamed ? underFoam : state.getValue(CableBlock.COLOR);
		addPainter(cost, paint.dye());
		if (foamed) {
			cost.add(new ItemStack(Ic2Foam.CONSTRUCTION_FOAM_ITEM));
			addFoamPainter(cost, state.getValue(CableBlock.COLOR).dye());
		}
		return cost;
	}

	/** One use of the painter of the foam's {@code colour}; nothing for the grey foam is born with. */
	private static void addFoamPainter(List<ItemStack> cost, @Nullable DyeColor colour) {
		if (colour != FoamWallBlock.HARDENED) {
			addPainter(cost, colour);
		}
	}

	/** One use of the painter of {@code colour}; nothing without a colour. */
	private static void addPainter(List<ItemStack> cost, @Nullable DyeColor colour) {
		if (colour == null) {
			return;
		}
		ItemStack painter = new ItemStack(Ic2Foam.painter(colour));
		painter.setDamageValue(PAINTER_USE);
		cost.add(painter);
	}
}
