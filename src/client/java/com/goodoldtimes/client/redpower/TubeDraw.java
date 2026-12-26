package com.goodoldtimes.client.redpower;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.TubeCore;
import com.goodoldtimes.redpower.machine.TubeShape;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;

/**
 * The drawing of a tube in the world, but the items in it ({@link TubeItemsRenderer}): {@link TubeShape} says which faces,
 * tiles and light. As in the original, a tube has the light of its own block, with no shadow in its corners.
 */
final class TubeDraw implements MicroModels.CoreGenerator {
	private static final SpriteId SHEET = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/machine1"));
	private static final SpriteId DUST = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/tube_dust"));
	/** The part of a tile, at its edges, that is never shown, so that the tile beside it is not seen. */
	private static final float MARGIN = 0.001F;

	@Override
	public void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data) {
		if (data.core() instanceof TubeCore.View tube) {
			emit(out, TubeShape.pieces(tube.kind(), tube.joined(), tube.paint(), tube.glow()), true);
		}
	}

	@Override
	public Material.Baked particleMaterial(MicroHostBlockEntity.CoreRenderData data) {
		return dust();
	}

	/** Of the side of a plain tube, for the three kinds. */
	static Material.Baked dust() {
		return material(DUST);
	}

	private static Material.Baked material(SpriteId sprite) {
		return new Material.Baked(Minecraft.getInstance().getAtlasManager().get(sprite), false);
	}

	/** @param inTheWorld whether the light of the level's directions is left out: the shade of a tube is its own */
	static void emit(QuadEmitter out, List<TubeShape.Piece> pieces, boolean inTheWorld) {
		Material.Baked sheet = material(SHEET);
		for (TubeShape.Piece piece : pieces) {
			for (TubeShape.Side side : piece.sides()) {
				for (int i = 0; i < 4; i++) {
					Corner corner = side.corners().get(i);
					out.pos(i, corner.x(), corner.y(), corner.z());
					out.uv(i, onTheSheet(side.tile() % TubeShape.SHEET, corner.u()), onTheSheet(side.tile() / TubeShape.SHEET, corner.v()));
				}
				out.nominalFace(Direction.from3DDataValue(side.face()));
				if (inTheWorld) {
					out.ambientOcclusion(TriState.FALSE);
					// The face that the game does not darken.
					out.shadeDirectionOverride(Direction.UP);
				}
				out.materialBake(sheet, MutableQuadView.BAKE_NORMALIZED);
				int argb = side.colour();
				out.color(argb, argb, argb, argb);
				out.emit();
			}
		}
	}

	/** @param tile the column or the row of a tile */
	static float onTheSheet(int tile, float place) {
		return (tile + Math.clamp(place, MARGIN, 1 - MARGIN)) / TubeShape.SHEET;
	}
}
