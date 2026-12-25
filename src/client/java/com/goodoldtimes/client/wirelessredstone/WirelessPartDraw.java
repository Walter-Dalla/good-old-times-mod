package com.goodoldtimes.client.wirelessredstone;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.redpower.MicroModels;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;

/**
 * What of a wireless part stands still in its chunk: the plate, whose top changes when the part is on, and the dish of a
 * receiver, both in the light of their own block. A jam shows in the plate only as the signal it takes away. The rod of
 * a transmitter and of a jammer also gets the brightness of the place, which a chunk is not told, so it is drawn with
 * the pearl, by {@code WirelessPartRenderer}.
 *
 * <p>There are no particles to add: the display tick of these blocks does nothing in the original
 * ({@code RenderRPWireless.java:386-387}), unlike that of RedPower's gates, whose torches smoke.
 */
final class WirelessPartDraw implements MicroModels.CoreGenerator {
	/** The sheet of the parts, which the game puts with the textures of its blocks, and the tile of the plate, for the dust. */
	private static final SpriteId SHEET = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("wirelessredstone/part"));
	private static final SpriteId DUST = Sheets.BLOCKS_MAPPER.apply(GoodOldTimes.id("wirelessredstone/part_dust"));
	private static final SpriteId OBSIDIAN = Sheets.BLOCKS_MAPPER.defaultNamespaceApply("obsidian");
	/** The edge of the dish shows one corner of the sheet: this far inside it, so that the texture beside is not seen. */
	private static final float CORNER = 1 / 1024.0F;

	@Override
	public void emit(QuadEmitter out, MicroHostBlockEntity.CoreRenderData data) {
		if (data.core() instanceof WirelessPartCore.View part) {
			plate(out, part.on(), part.face(), part.rotation(), true);
			if (part.type() == PartRule.RECEIVER) {
				still(out, WirelessPartGeometry.turned(WirelessPartGeometry.dishRods(), part.face(), part.rotation()), sprite(OBSIDIAN));
				still(out, WirelessPartGeometry.turned(WirelessPartGeometry.dish(), part.face(), part.rotation()), sprite(SHEET));
			}
		}
	}

	@Override
	public Material.Baked particleMaterial(MicroHostBlockEntity.CoreRenderData data) {
		return dust();
	}

	static Material.Baked dust() {
		return new Material.Baked(sprite(DUST), false);
	}

	static TextureAtlasSprite obsidian() {
		return sprite(OBSIDIAN);
	}

	private static TextureAtlasSprite sprite(SpriteId id) {
		return Minecraft.getInstance().getAtlasManager().get(id);
	}

	/** @param inTheWorld whether a neighbour may hide a face, and the light of the level's directions is left out; an item also has its underside */
	static void plate(QuadEmitter out, boolean on, int face, int rotation, boolean inTheWorld) {
		Material.Baked sheet = new Material.Baked(sprite(SHEET), false);
		for (WirelessPartGeometry.Side unturned : WirelessPartGeometry.plate(on, !inTheWorld)) {
			WirelessPartGeometry.Side side = WirelessPartGeometry.turned(unturned, face, rotation);
			Direction direction = Direction.from3DDataValue(side.face());
			place(out, side.quad());
			out.nominalFace(direction);
			if (inTheWorld) {
				// All but the top are on a side of the block.
				out.cullFace(side.face() == (face ^ 1) ? null : direction);
				unshaded(out);
			}
			out.materialBake(sheet, MutableQuadView.BAKE_NORMALIZED);
			int argb = 0xFF000000 | Math.round(side.light() * 255) * 0x010101;
			out.color(argb, argb, argb, argb);
			out.emit();
		}
	}

	private static void still(QuadEmitter out, List<Quad> quads, TextureAtlasSprite sprite) {
		Material.Baked material = new Material.Baked(sprite, false);
		for (Quad quad : quads) {
			place(out, quad);
			out.cullFace(null);
			unshaded(out);
			out.materialBake(material, MutableQuadView.BAKE_NORMALIZED);
			out.color(-1, -1, -1, -1);
			out.emit();
		}
	}

	private static void place(QuadEmitter out, Quad quad) {
		List<Vertex> corners = quad.vertices();
		for (int i = 0; i < corners.size(); i++) {
			Vertex corner = corners.get(i);
			out.pos(i, (float) corner.x(), (float) corner.y(), (float) corner.z());
			out.uv(i, Math.max(corner.u(), CORNER), Math.max(corner.v(), CORNER));
		}
	}

	/** The shades are in the colours: the game adds none, neither by direction nor in the corners. */
	private static void unshaded(QuadEmitter out) {
		out.ambientOcclusion(TriState.FALSE);
		out.shadeDirectionOverride(Direction.UP);
	}
}
