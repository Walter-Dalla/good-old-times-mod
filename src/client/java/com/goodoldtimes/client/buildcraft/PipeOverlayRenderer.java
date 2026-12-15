package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.PipeGate;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Draws the wires and the gate a pipe carries, from its synced {@link PipeGate} state; each pipe
 * renderer extracts the overlay beside its own state and submits it. As the 1.2.5 pipe renderer:
 * each wire runs along its own edge of the core and reaches every neighbour pipe whose wire of the
 * same colour it joins (each pipe is connected to the other, or either is a structure pipe), in its lit tile
 * while it carries a signal; the gate shows a plate on each face without a connection, in its
 * kind's tile, lit while it emits redstone or drives a wire. Boxes from {@link PipeWireGeometry};
 * each face takes the part of the tile its place in the block covers, as a block's faces do; lit
 * by the pipe's block.
 */
public final class PipeOverlayRenderer {
	private static final MjSide[] SIDES = MjSide.values();

	private PipeOverlayRenderer() {
	}

	/**
	 * One box of the overlay and the texture it carries: {@code bounds} is its low x, y, z and high
	 * x, y, z, in block units. Parts in a row with the same texture are submitted as one batch.
	 */
	public record Part(Identifier texture, float[] bounds) {
	}

	/** The overlay of {@code pipe}: its wires, then its gate; empty when it has neither. */
	static List<Part> extract(GenericPipeBlockEntity pipe) {
		PipeGate gate = pipe.gate();
		Set<WireColor> wires = gate.wires();
		if (wires.isEmpty() && !gate.hasGate()) {
			return List.of();
		}
		Set<MjSide> connected = connected(pipe.getBlockState());
		List<Part> parts = new ArrayList<>();
		for (WireColor color : WireColor.values()) {
			if (!wires.contains(color)) {
				continue;
			}
			Identifier texture = wireTexture(color, gate.lit(color));
			for (float[] box : PipeWireGeometry.wire(color, joined(pipe, color, connected))) {
				parts.add(new Part(texture, box));
			}
		}
		if (gate.hasGate()) {
			Identifier texture = gateTexture(gate.kind(), gate.active());
			for (float[] box : PipeWireGeometry.gate(connected)) {
				parts.add(new Part(texture, box));
			}
		}
		return parts;
	}

	/** The faces the pipe is drawn connected on. */
	private static Set<MjSide> connected(BlockState state) {
		Set<MjSide> connected = EnumSet.noneOf(MjSide.class);
		for (Direction side : Direction.values()) {
			BooleanProperty property = GenericPipeBlock.CONNECTED.get(side);
			if (state.hasProperty(property) && state.getValue(property)) {
				connected.add(SIDES[side.ordinal()]);
			}
		}
		return connected;
	}

	/** The faces towards neighbour pipes whose wire of {@code color} joins this pipe's. */
	private static Set<MjSide> joined(GenericPipeBlockEntity pipe, WireColor color, Set<MjSide> connected) {
		Set<MjSide> joined = EnumSet.noneOf(MjSide.class);
		Level level = pipe.getLevel();
		if (level == null) {
			return joined;
		}
		BlockPos pos = pipe.getBlockPos();
		boolean structure = pipe.kind().transport() == PipeTransport.STRUCTURE;
		for (Direction side : Direction.values()) {
			MjSide face = SIDES[side.ordinal()];
			if (level.getBlockEntity(pos.relative(side)) instanceof GenericPipeBlockEntity other
					&& PipeWireGeometry.joins(other.gate().wired(color), structure, other.kind().transport() == PipeTransport.STRUCTURE,
							connected.contains(face), connected(other.getBlockState()).contains(SIDES[side.getOpposite().ordinal()]))) {
				joined.add(face);
			}
		}
		return joined;
	}

	/** {@code entity/gates/wire_<colour>[_lit].png}. */
	static Identifier wireTexture(WireColor color, boolean lit) {
		return texture("wire_" + color.id() + (lit ? "_lit" : ""));
	}

	/** {@code entity/gates/gate_<kind>[_lit].png}; the kind is never {@link GateKind#NONE} here. */
	static Identifier gateTexture(GateKind kind, boolean lit) {
		String name = switch (kind) {
			case NONE, SINGLE -> "single";
			case AND_2 -> "iron_and";
			case OR_2 -> "iron_or";
			case AND_3 -> "gold_and";
			case OR_3 -> "gold_or";
			case AND_4 -> "diamond_and";
			case OR_4 -> "diamond_or";
		};
		return texture("gate_" + name + (lit ? "_lit" : ""));
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/gates/" + name + ".png");
	}

	/** Submits the overlay's boxes, one batch per texture, lit by {@code light}. */
	static void submit(List<Part> parts, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		int start = 0;
		while (start < parts.size()) {
			Identifier texture = parts.get(start).texture();
			int end = start;
			while (end < parts.size() && parts.get(end).texture().equals(texture)) {
				end++;
			}
			List<Part> batch = parts.subList(start, end);
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, out) -> {
				for (Part part : batch) {
					FluidPipeRenderer.box(pose, out, null, -1, light, part.bounds());
				}
			});
			start = end;
		}
	}
}
