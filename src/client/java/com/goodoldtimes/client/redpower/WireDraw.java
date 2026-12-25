package com.goodoldtimes.client.redpower;

import java.util.List;
import java.util.function.IntFunction;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import com.goodoldtimes.redpower.wiring.WireGeometry;
import com.goodoldtimes.redpower.wiring.WireGeometry.Look;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;

/**
 * The drawing of a wire in the world: {@link WireGeometry} says which boxes, tiles and light. As in the original, a
 * wire has the light of its own block, with no shadow in its corners, and red alloy goes from dark to full red with its
 * strength.
 */
final class WireDraw implements MicroModels.CoreGenerator {
	private static final SpriteId SHEET = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("redpower/wiring"));
	/** The part of a tile, at its edges, that is never shown, so that the tile beside it is not seen. */
	private static final float MARGIN = 0.001F;

	/** The sprites of the jackets, good while the models they were read from are the ones in use. */
	private record Jackets(BlockStateModelSet models, MicroModels.Sprites sprites) {
	}

	private volatile @Nullable Jackets jackets;

	@Override
	public void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data) {
		if (data.core() instanceof WireCore.View wire) {
			WireKind kind = wire.kind();
			boolean jacketed = !wire.jacket().isEmpty();
			List<WireGeometry.Piece> pieces = WireGeometry.boxes(kind.width(), kind.height(), wire.faces(), wire.connected(), wire.connectedOutside(), jacketed);
			MicroModels.Sprites sprites = jacketed ? jackets() : null;
			emit(out, pieces, kind, wire.colour(), wire.strength(), face -> sprites.of(wire.jacket(), face), true);
		}
	}

	@Override
	public Material.Baked particleMaterial(MicroHostBlockEntity.CoreRenderData data) {
		return data.core() instanceof WireCore.View wire ? dust(WireGeometry.tile(wire.kind(), wire.colour(), false, Look.SIDE))
				: new Material.Baked(sheet(), false);
	}

	/** One tile of the sheet, for the dust. */
	static Material.Baked dust(int tile) {
		return new Material.Baked(new Tile(sheet(), tile), false);
	}

	private MicroModels.Sprites jackets() {
		BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		Jackets known = jackets;
		if (known == null || known.models != models) {
			known = new Jackets(models, new MicroModels.Sprites());
			jackets = known;
		}
		return known.sprites;
	}

	private static TextureAtlasSprite sheet() {
		return Minecraft.getInstance().getAtlasManager().get(SHEET);
	}

	/**
	 * Draws the boxes of a wire.
	 *
	 * @param strength 0-255
	 * @param jacket the sprite of the jacket's material on a face; asked only when the boxes have a jacket
	 * @param inTheWorld whether a neighbour may hide a face, and the light of the level's directions is left out
	 */
	static void emit(QuadEmitter out, List<WireGeometry.Piece> pieces, WireKind kind, int colour, int strength, IntFunction<Material.Baked> jacket,
			boolean inTheWorld) {
		Material.Baked sheet = new Material.Baked(sheet(), false);
		for (WireGeometry.Piece piece : pieces) {
			for (WireGeometry.Side side : piece.sides()) {
				boolean material = side.look() == Look.JACKET;
				int tile = material ? 0 : WireGeometry.tile(kind, colour, strength > 0, side.look());
				for (int i = 0; i < 4; i++) {
					Corner corner = side.corners().get(i);
					out.pos(i, corner.x(), corner.y(), corner.z());
					if (material) {
						out.uv(i, corner.u(), corner.v());
					} else {
						out.uv(i, onTheSheet(tile % WireGeometry.SHEET, corner.u()), onTheSheet(tile / WireGeometry.SHEET, corner.v()));
					}
				}
				Direction direction = Direction.from3DDataValue(side.face());
				out.nominalFace(direction);
				if (inTheWorld) {
					out.cullFace(isInside(piece.box()) && MicroGeometry.isOnTheSide(piece.box(), side.face()) ? direction : null);
					out.ambientOcclusion(TriState.FALSE);
					// The face that the game does not darken: the shade of the wire is its own.
					out.shadeDirectionOverride(Direction.UP);
				}
				out.materialBake(material ? jacket.apply(side.face()) : sheet, MutableQuadView.BAKE_NORMALIZED);
				boolean tinted = kind == WireKind.RED_ALLOY && !material && side.look() != Look.JACKET_END;
				int light = Math.round(side.shade() * 255);
				int argb = tinted ? 0xFF000000 | Math.round(side.shade() * WireGeometry.red(strength) * 255) << 16 : 0xFF000000 | light * 0x010101;
				out.color(argb, argb, argb, argb);
				out.emit();
			}
		}
	}

	private static float onTheSheet(int tile, float place) {
		return (tile + Math.clamp(place, MARGIN, 1 - MARGIN)) / WireGeometry.SHEET;
	}

	/** Not the tip that turns an outer corner: that one lies in another block, whose neighbours are not this one's. */
	private static boolean isInside(Box box) {
		return box.x0() >= 0 && box.y0() >= 0 && box.z0() >= 0 && box.x1() <= 1 && box.y1() <= 1 && box.z1() <= 1;
	}

	/** One tile of the sheet as a sprite, for the dust. It owns nothing: the sheet closes itself. */
	private static final class Tile extends TextureAtlasSprite {
		private final TextureAtlasSprite sheet;
		private final int column;
		private final int row;

		Tile(TextureAtlasSprite sheet, int tile) {
			// The places on the atlas are asked of the sheet, so the size given here is of no use.
			super(sheet.atlasLocation(), sheet.contents(), 1, 1, sheet.getX(), sheet.getY(), 0);
			this.sheet = sheet;
			this.column = tile % WireGeometry.SHEET;
			this.row = tile / WireGeometry.SHEET;
		}

		@Override
		public float getU0() {
			return getU(0);
		}

		@Override
		public float getU1() {
			return getU(1);
		}

		@Override
		public float getU(float place) {
			return sheet.getU(onTheSheet(column, place));
		}

		@Override
		public float getV0() {
			return getV(0);
		}

		@Override
		public float getV1() {
			return getV(1);
		}

		@Override
		public float getV(float place) {
			return sheet.getV(onTheSheet(row, place));
		}

		@Override
		public void close() {
		}
	}
}
