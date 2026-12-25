package com.goodoldtimes.client.redpower;

import java.io.IOException;
import java.io.Reader;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.redpower.GateGeometry.Look;
import com.goodoldtimes.client.redpower.GateGeometry.Models;
import com.goodoldtimes.client.redpower.GateGeometry.Picture;
import com.goodoldtimes.client.redpower.GateGeometry.Point;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.google.gson.JsonParseException;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.util.TriState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * The drawing of a gate in the world, but the pointers that move ({@link GatePointerRenderer}): {@link GateGeometry} says
 * which faces. As in the original, a gate has the light of its own block, with no shadow in its corners.
 */
final class GateDraw implements MicroModels.CoreGenerator {
	private static final Map<Picture, SpriteId> SPRITES = new EnumMap<>(Map.of(
			Picture.LOGIC_1, Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/logic1")),
			Picture.LOGIC_2, Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/logic2")),
			Picture.SENSOR, Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/sensor")),
			Picture.ARRAY, Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/array")),
			Picture.TORCH_LIT, Sheets.BLOCKS_MAPPER.defaultNamespaceApply("redstone_torch"),
			Picture.TORCH_DARK, Sheets.BLOCKS_MAPPER.defaultNamespaceApply("redstone_torch_off"),
			Picture.COBBLESTONE, Sheets.BLOCKS_MAPPER.defaultNamespaceApply("cobblestone"),
			Picture.LEVER, Sheets.BLOCKS_MAPPER.defaultNamespaceApply("lever"),
			Picture.SMOOTH_STONE, Sheets.BLOCKS_MAPPER.defaultNamespaceApply("smooth_stone")));
	/** How near a side of the block, or an axis, counts as on it. */
	private static final float NEAR = 1.0E-4F;

	/** Read at the first use after each load of the resources, on whatever thread draws first. */
	private static volatile @Nullable Models models;

	static void register() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(GoodOldTimes.id("redpower_gate_models"),
				(ResourceManagerReloadListener) resources -> models = null);
	}

	/** The models of the array cells and of the transceiver; with none when a resource pack has a broken file. */
	static Models models() {
		Models known = models;
		if (known == null) {
			try (Reader file = Minecraft.getInstance().getResourceManager().openAsReader(GoodOldTimes.id(GateModels.FILE))) {
				known = GateModels.parse(file);
			} catch (IOException | JsonParseException exception) {
				GoodOldTimes.LOGGER.error("The array cells and the bus transceiver are not drawn: cannot read {}", GateModels.FILE, exception);
				known = new Models(Map.of(), Map.of());
			}
			models = known;
		}
		return known;
	}

	static SpriteId sprite(Picture picture) {
		return SPRITES.get(picture);
	}

	private static Material.Baked material(Picture picture) {
		return new Material.Baked(Minecraft.getInstance().getAtlasManager().get(sprite(picture)), false);
	}

	/** Of the stone the plate is made of. */
	static Material.Baked dust() {
		return material(Picture.SMOOTH_STONE);
	}

	/** Without the level no raised wire goes on beside an array cell. */
	@Override
	public void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data) {
		if (data.core() instanceof GateCore.View gate) {
			emit(out, gate, false, false);
		}
	}

	@Override
	public void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data, BlockAndTintGetter level, BlockPos pos) {
		if (data.core() instanceof GateCore.View gate) {
			emit(out, gate, goesOn(gate, FaceFrame.LEFT, level, pos), goesOn(gate, FaceFrame.RIGHT, level, pos));
		}
	}

	/**
	 * Whether the raised wire of an array cell goes on beside it. A change of that block is not in the data of this one: the
	 * game builds again the sections of all the blocks that touch a changed one.
	 */
	private static boolean goesOn(GateCore.View gate, int side, BlockAndTintGetter level, BlockPos pos) {
		BlockPos beside = pos.relative(Direction.from3DDataValue(FaceFrame.worldFace(gate.face(), gate.rotation(), side)));
		return level.getBlockEntityRenderData(beside) instanceof MicroHostBlockEntity.CoreRenderData data && data.core() instanceof GateCore.View other
				&& GateGeometry.goesOn(gate.face(), gate.rotation(), other.kind(), other.face(), other.rotation());
	}

	private static void emit(QuadEmitter out, GateCore.View gate, boolean leftGoesOn, boolean rightGoesOn) {
		Look look = new Look(gate.kind(), gate.inputs(), gate.outputs(), gate.flags(), gate.config(), gate.count(), gate.max(), gate.strengths(), gate.bus());
		emit(out, GateGeometry.placed(look, gate.face(), gate.rotation(), leftGoesOn, rightGoesOn, models()), true);
	}

	@Override
	public Material.Baked particleMaterial(MicroHostBlockEntity.CoreRenderData data) {
		return dust();
	}

	/** @param inTheWorld whether a neighbour may hide a face, and the light of the level's directions is left out */
	static void emit(QuadEmitter out, List<Quad> quads, boolean inTheWorld) {
		Map<Picture, Material.Baked> materials = new EnumMap<>(Picture.class);
		for (Quad quad : quads) {
			for (int i = 0; i < quad.points().size(); i++) {
				Point point = quad.points().get(i);
				out.pos(i, (float) point.x(), (float) point.y(), (float) point.z()).uv(i, (float) point.u(), (float) point.v());
			}
			Direction direction = direction(quad.points());
			out.nominalFace(direction);
			if (inTheWorld) {
				out.cullFace(direction != null && quad.points().stream().allMatch(point -> isOnTheSide(point, direction)) ? direction : null);
				out.ambientOcclusion(TriState.FALSE);
				// The face that the game does not darken: the light of the gate is its own.
				out.shadeDirectionOverride(Direction.UP);
			} else if (quad.picture() == Picture.TORCH_LIT || quad.picture() == Picture.TORCH_DARK) {
				// A torch in an item is not shaded: every face has the light of one that looks up.
				for (int i = 0; i < quad.points().size(); i++) {
					out.normal(i, 0, 1, 0);
				}
			}
			out.materialBake(materials.computeIfAbsent(quad.picture(), GateDraw::material), MutableQuadView.BAKE_NORMALIZED);
			int argb = argb(quad);
			out.color(argb, argb, argb, argb);
			out.emit();
		}
	}

	static int argb(Quad quad) {
		int light = (int) Math.round(quad.light() * 255);
		return 0xFF000000 | light * (quad.red() ? 0x010000 : 0x010101);
	}

	/** Where a face looks; null when it is aslant. */
	private static @Nullable Direction direction(List<Point> points) {
		Vector3f normal = way(points.get(0), points.get(1)).cross(way(points.get(1), points.get(2))).normalize();
		Direction nearest = Direction.getApproximateNearest(normal.x, normal.y, normal.z);
		return normal.dot(nearest.getStepX(), nearest.getStepY(), nearest.getStepZ()) > 1 - NEAR ? nearest : null;
	}

	private static Vector3f way(Point from, Point to) {
		return new Vector3f((float) (to.x() - from.x()), (float) (to.y() - from.y()), (float) (to.z() - from.z()));
	}

	private static boolean isOnTheSide(Point point, Direction side) {
		double at = side.getAxis().choose(point.x(), point.y(), point.z());
		return Math.abs(at - (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0)) < NEAR;
	}
}
