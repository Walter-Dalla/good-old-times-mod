package com.goodoldtimes.client.redpower;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.goodoldtimes.redpower.logic.GateParts.Piece;
import com.goodoldtimes.redpower.logic.GateParts.Shape;
import com.goodoldtimes.redpower.logic.GateParts.Spot;

/**
 * Puts one shape, the same for every gate, where {@link GateGeometry#pointer(GateKind, int, double, int, int)} draws the
 * pointer that moves: in each frame only a matrix is worked out. No Minecraft class.
 */
final class GatePointerPlace {
	/** The pointer toward FRONT of a gate on the floor, on its axis. */
	static final List<Quad> SHAPE = GateGeometry.pointer();
	private static final int PLACES = 24;
	/** From a gate on the floor, not turned, to one on a face, by face * 4 + rotation. */
	private static final Matrix4fc[] PLACED = new Matrix4fc[PLACES];
	/** The foot of the axis, by configuration. */
	private static final Map<GateKind, Vector3fc[]> AXES = new EnumMap<>(GateKind.class);

	static {
		Arrays.setAll(PLACED, place -> placed(place / 4, place % 4));
		for (GateKind kind : GateKind.values()) {
			if (GatePointer.moves(kind)) {
				Vector3fc[] axes = new Vector3fc[Math.max(1, kind.configs())];
				Arrays.setAll(axes, config -> axis(kind, config));
				AXES.put(kind, axes);
			}
		}
	}

	private GatePointerPlace() {
	}

	private static Matrix4fc placed(int face, int rotation) {
		return new Matrix4f().translation(0.5F, 0.5F, 0.5F)
				.mul(new Matrix4f().setColumn(0, way(face, rotation, 1, 0, 0)).setColumn(1, way(face, rotation, 0, 1, 0)).setColumn(2, way(face, rotation, 0, 0, 1)))
				.translate(-0.5F, -0.5F, -0.5F);
	}

	private static Vector4f way(int face, int rotation, double x, double y, double z) {
		Spot at = new Spot(x, y, z).turned(face, rotation);
		return new Vector4f((float) at.x(), (float) at.y(), (float) at.z(), 0);
	}

	private static Vector3fc axis(GateKind kind, int config) {
		Piece pointer = GateParts.of(kind, config).stream().filter(piece -> piece.shape() == Shape.POINTER).findFirst().orElseThrow();
		return new Vector3f((float) pointer.x(), (float) pointer.y(), (float) pointer.z()).div(16);
	}

	/** @param matrix becomes the way from {@link #SHAPE} to the block of the gate */
	static void put(Matrix4f matrix, GateKind kind, int config, double turns, int face, int rotation) {
		Vector3fc[] axes = AXES.get(kind);
		// From FRONT toward RIGHT is clockwise from above, and a turn about y is not.
		matrix.set(PLACED[face * 4 + rotation]).translate(axes[Math.clamp(config, 0, axes.length - 1)]).rotateY((float) (-turns * 2 * Math.PI));
	}
}
