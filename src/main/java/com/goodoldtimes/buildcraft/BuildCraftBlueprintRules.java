package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.transport.DiamondFilter;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The blueprint rules of BuildCraft's own blocks ({@code docs/modpack/buildcraft-plantas.md}, § Regras
 * dos blocos do BuildCraft): what of each block a blueprint keeps, how it turns and what it costs.
 * Registered once from {@link BuildCraftBlueprints#register()}.
 */
public final class BuildCraftBlueprintRules {
	/** The refinery's saved fluid filters ({@link RefineryBlockEntity}). */
	private static final String[] REFINERY_FILTER_TAGS = {"filter1", "filter2"};
	/** The diamond pipe's saved filter list ({@link ItemPipeBlockEntity}): entries of a slot and a ghost item. */
	private static final String DIAMOND_FILTER_TAG = "filters";
	private static final String DIAMOND_SLOT_TAG = "slot";

	private BuildCraftBlueprintRules() {
	}

	/** Called once from {@link BuildCraftBlueprints#register()}. */
	static void register() {
		BlueprintBlockRules.registerFamily(block -> block instanceof EngineBlock, ENGINE);
		BlueprintBlockRules.registerFamily(block -> block instanceof GenericPipeBlock, PIPE);
		BlueprintBlockRules.register(BuildCraftFactoryMachines.AUTO_WORKBENCH, AUTO_WORKBENCH);
		BlueprintBlockRules.register(BuildCraftFactory.FRAME, FREE);
		BlueprintBlockRules.register(BuildCraftFactoryMachines.REFINERY, REFINERY);
		BlueprintBlockRules.register(BuildCraftFactoryMachines.TANK, STATE_ONLY);
	}

	/** Keeps the state alone (no block entity data, nothing stored), so it costs the block's item. */
	public static final BlueprintBlockRules.Rule STATE_ONLY = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			return BlueprintCell.of(state);
		}
	};

	/**
	 * Engines keep their facing alone (no fuel, heat or energy) and cost the engine. Placing an
	 * engine turns it toward a receiver; the build puts the kept facing back over that.
	 */
	public static final BlueprintBlockRules.Rule ENGINE = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			return BlueprintCell.of(state);
		}

		@Override
		public void build(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			level.setBlock(pos, cell.state(), Block.UPDATE_ALL);
			if (level.getBlockState(pos) != cell.state()) {
				level.setBlock(pos, cell.state(), Block.UPDATE_ALL);
			}
		}
	};

	/** Built as the default rule, but costs nothing (the frame of the quarry). */
	public static final BlueprintBlockRules.Rule FREE = new BlueprintBlockRules.Rule() {
		@Override
		public List<ItemStack> requirements(BlueprintCell cell) {
			return List.of();
		}
	};

	/** The refinery keeps its facing and its two fluid filters, not its fluids or energy; costs the refinery. */
	public static final BlueprintBlockRules.Rule REFINERY = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			return new BlueprintCell(state, kept(savedData(level, pos), REFINERY_FILTER_TAGS), List.of());
		}
	};

	/**
	 * The automatic crafting table keeps its grid (the default rule's data) and costs the table plus
	 * every stack of the grid, which it is built with.
	 */
	public static final BlueprintBlockRules.Rule AUTO_WORKBENCH = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			List<ItemStack> cost = new ArrayList<>(BlueprintBlockRules.one(state.getBlock().asItem()));
			if (level.getBlockEntity(pos) instanceof AutoWorkbenchBlockEntity table) {
				for (int i = 0; i < table.grid().getContainerSize(); i++) {
					ItemStack stack = table.grid().getItem(i);
					if (!stack.isEmpty()) {
						cost.add(stack.copy());
					}
				}
			}
			return new BlueprintCell(state, savedData(level, pos), cost);
		}
	};

	/**
	 * Pipes keep their wires, their gate with its triggers, parameters and actions, and the diamond
	 * pipe's filter; never what travels in them, their fluids or their energy. They cost the pipe,
	 * each wire and the gate. A turn turns the arms, the wooden and iron pipe's target and the
	 * diamond pipe's filter rows of the four sides. Once the blueprint is built, the wooden and iron
	 * pipe get their target back: it may have moved while the blocks beside them were missing.
	 */
	public static final BlueprintBlockRules.Rule PIPE = new BlueprintBlockRules.Rule() {
		@Override
		public BlueprintCell capture(ServerLevel level, BlockPos pos, BlockState state) {
			List<ItemStack> cost = new ArrayList<>(BlueprintBlockRules.one(state.getBlock().asItem()));
			CompoundTag data = null;
			if (level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) {
				for (WireColor color : pipe.gate().wires()) {
					cost.add(new ItemStack(BuildCraftGates.wire(color)));
				}
				Item gate = BuildCraftGates.gate(pipe.gate().kind());
				if (gate != null) {
					cost.add(new ItemStack(gate));
				}
				data = pipe.kind().material() == PipeMaterial.DIAMOND
						? kept(savedData(level, pos), PipeGate.WIRES_TAG, PipeGate.GATE_TAG, DIAMOND_FILTER_TAG)
						: kept(savedData(level, pos), PipeGate.WIRES_TAG, PipeGate.GATE_TAG);
			}
			return new BlueprintCell(state, data, cost);
		}

		@Override
		public BlueprintCell rotateLeft(BlueprintCell cell) {
			BlockState state = cell.state();
			BlockState turned = state;
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BooleanProperty arm = GenericPipeBlock.CONNECTED.get(side);
				if (state.hasProperty(arm)) {
					turned = turned.setValue(GenericPipeBlock.CONNECTED.get(BlueprintBlockRules.LEFT_TURN.rotate(side)), state.getValue(arm));
				}
			}
			if (state.hasProperty(GenericPipeBlock.TARGET)) {
				Direction target = state.getValue(GenericPipeBlock.TARGET).direction();
				if (target != null) {
					turned = turned.setValue(GenericPipeBlock.TARGET, GenericPipeBlock.Target.of(BlueprintBlockRules.LEFT_TURN.rotate(target)));
				}
			}
			CompoundTag data = cell.blockEntityData();
			if (data != null && data.contains(DIAMOND_FILTER_TAG)) {
				data.put(DIAMOND_FILTER_TAG, turnedFilter(data.getListOrEmpty(DIAMOND_FILTER_TAG)));
			}
			return new BlueprintCell(turned, data, cell.requirements());
		}

		@Override
		public void postProcess(BlueprintCell cell, ServerLevel level, BlockPos pos) {
			BlockState kept = cell.state();
			BlockState there = level.getBlockState(pos);
			if (kept.hasProperty(GenericPipeBlock.TARGET) && there.is(kept.getBlock())
					&& there.getValue(GenericPipeBlock.TARGET) != kept.getValue(GenericPipeBlock.TARGET)) {
				// quietly, as the original: the neighbours are not told
				level.setBlock(pos, there.setValue(GenericPipeBlock.TARGET, kept.getValue(GenericPipeBlock.TARGET)), Block.UPDATE_CLIENTS);
			}
		}
	};

	/** The filter entries with the rows of the four sides turned left; the rows of down and up stay. */
	private static ListTag turnedFilter(ListTag entries) {
		ListTag turned = new ListTag();
		for (int i = 0; i < entries.size(); i++) {
			CompoundTag entry = entries.getCompoundOrEmpty(i).copy();
			int slot = entry.getIntOr(DIAMOND_SLOT_TAG, -1);
			if (slot >= 0 && slot < DiamondFilter.SIZE) {
				Direction face = ItemPipeBlockEntity.direction(MjSide.values()[slot / DiamondFilter.ROW]);
				Direction newFace = face.getAxis().isHorizontal() ? BlueprintBlockRules.LEFT_TURN.rotate(face) : face;
				entry.putInt(DIAMOND_SLOT_TAG, DiamondFilter.index(ItemPipeBlockEntity.side(newFace), slot % DiamondFilter.ROW));
			}
			turned.add(entry);
		}
		return turned;
	}

	/** The whole saved data of the block entity at {@code pos}, without position or id; null when it has none. */
	static CompoundTag savedData(ServerLevel level, BlockPos pos) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		return blockEntity == null ? null : blockEntity.saveWithoutMetadata(level.registryAccess());
	}

	/** A tag with only the entries of {@code keys} that {@code data} has; null when {@code data} is null. */
	static CompoundTag kept(CompoundTag data, String... keys) {
		if (data == null) {
			return null;
		}
		CompoundTag result = new CompoundTag();
		for (String key : keys) {
			Tag value = data.get(key);
			if (value != null) {
				result.put(key, value.copy());
			}
		}
		return result;
	}
}
