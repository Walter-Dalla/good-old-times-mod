package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.control.BusWorld;
import com.goodoldtimes.redpower.control.RedbusSearch;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * A level as {@link RedbusSearch} sees it: any wire is a way, and a device is what {@link BusDevice#LOOKUP} gives. It
 * loads no chunk: where none is there, there is neither wire nor device.
 */
public final class BusLevel implements BusWorld<Cell> {
	private final ServerLevel level;
	private final LoadedLevel view;
	private final WireWorld wires;

	private BusLevel(ServerLevel level) {
		this.level = level;
		this.view = new LoadedLevel(level);
		this.wires = WireWorld.of(level);
	}

	/** The device of an address that a search from a position meets first; null when none answers. */
	public static @Nullable BusDevice find(ServerLevel level, BlockPos origin, int address) {
		BusLevel world = new BusLevel(level);
		return RedbusSearch.find(world, WireWorld.cell(origin), address).map(world::device).orElse(null);
	}

	private @Nullable BusDevice device(Cell cell) {
		BlockPos pos = WireWorld.pos(cell);
		return BusDevice.LOOKUP.find(level, pos, view.getBlockState(pos), view.getBlockEntity(pos), null);
	}

	@Override
	public Cell beside(Cell cell, int face) {
		return cell.at(face);
	}

	@Override
	public int address(Cell cell) {
		BusDevice device = device(cell);
		return device == null ? NO_DEVICE : device.address();
	}

	@Override
	public int joined(Cell cell) {
		return isWire(cell) ? SignalEngine.joined(wires, cell) : 0;
	}

	@Override
	public int joinedAround(Cell cell) {
		return isWire(cell) ? SignalEngine.joinedAround(wires, cell) : 0;
	}

	private boolean isWire(Cell cell) {
		return wires.node(cell) instanceof SignalNode.Wire;
	}
}
