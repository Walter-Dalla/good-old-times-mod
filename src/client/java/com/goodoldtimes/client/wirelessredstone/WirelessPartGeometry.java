package com.goodoldtimes.client.wirelessredstone;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

/**
 * The shapes of the wireless parts, with no game class: the plate, the rod under the pearl, the dish of a receiver, the
 * pearl and the two numbers; and what of them the state of a part shows in a frame.
 *
 * <p>Each is made for a part on the floor of its block, unturned, from the middle of that floor: x to its front, z to its
 * right. {@link #turned} puts it in the block, from 0 to 1, for a face and a rotation. A place on a texture is a fraction
 * of the picture named by the method.
 *
 * <p>Spec: {@code RenderRPWireless.java} and {@code TileRPWirelessRenderer.java} of WR-CBE RedPower 1.2.2, compared by
 * the oracle case {@code wireless-parts-draw}.
 */
final class WirelessPartGeometry {
	/** How near the pearl and the numbers are drawn, in blocks, squared. */
	private static final double NEAR = 64.0 * 64.0;

	/** The size of one unit of the number's font, in blocks. */
	static final double LETTER = 0.015;

	/** The tiles of the plate on the sheet, which has 16 on a side: the plate, and its top while the part is on. */
	private static final int OFF = 1;
	private static final int ON = 2;
	private static final double TILES = 16.0;
	/** The part of a tile, at its edges, that is never shown. */
	private static final double MARGIN = 0.001;
	private static final double PLATE = 0.125;
	/** The light of each face of the plate, as the part lies on the floor: down, up, north, south, west, east. */
	private static final float[] LIGHT = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

	/** Half the side of the rod, and where its axis stands. */
	private static final double ROD = 0.0625;
	private static final double ROD_X = 0.3125;
	private static final double ROD_TOP = 0.625;
	private static final double ROD_DIP = 0.1;

	/** Where the pictures of the rods are on a tile of obsidian: the left edge, and an eighth of the tile across. */
	private static final float OBSIDIAN_U = 0.3744F;

	/** The middle of the dish and half its rim, {x, y, z}: the front, and the back in the same order. The other half mirrors it. */
	private static final double[] FRONT_MIDDLE = {0.3, 0.544};
	private static final double[][] FRONT_RIM = {{0.441, 0.825, 0.0}, {0.379, 0.763, 0.212}, {0.229, 0.613, 0.3}, {0.079, 0.463, 0.212}, {0.016, 0.401, 0.0}};
	private static final double[] BACK_MIDDLE = {0.351, 0.494};
	private static final double[][] BACK_RIM = {{0.49, 0.775, 0.0}, {0.428, 0.713, 0.212}, {0.278, 0.563, 0.3}, {0.128, 0.413, 0.212}, {0.066, 0.351, 0.0}};
	private static final int RIM = 8;
	/** Around the edge of the dish's picture, in halves of a tile. */
	private static final int[][] RIM_PICTURE = {{1, 0}, {0, 0}, {0, 1}, {0, 2}, {1, 2}, {2, 2}, {2, 1}, {2, 0}};
	private static final double HALF_TILE = 0.03125;

	/** How far the numbers are from the middle of the block, sideways, and over the floor: a hair above the plate. */
	private static final double NUMBER_SIDE = 0.4;
	private static final double NUMBER_HEIGHT = 0.126;

	/** By type: {@link PartRule#TRANSMITTER}, {@link PartRule#RECEIVER} and {@link PartRule#JAMMER} are 0, 1 and 2. */
	private static final List<List<Quad>> PEARLS = IntStream.rangeClosed(PartRule.TRANSMITTER, PartRule.JAMMER)
			.mapToObj(type -> TrackerGeometry.pearl(PartRule.pearlScale(type), corner -> corner)).toList();

	private WirelessPartGeometry() {
	}

	/**
	 * What is drawn of a part from one frame to the next, besides what stands still in its chunk.
	 *
	 * @param rod     the rod of a transmitter or a jammer, from any distance
	 * @param pearl   whether the pearl is near enough
	 * @param numbers the two numbers of a transmitter or a receiver, as near as the pearl
	 */
	record Seen(boolean rod, boolean pearl, boolean numbers) {
	}

	/** The pearl in one frame: the radians it has turned, how far it is from its place, and its light. */
	record Pearl(float angle, double bob, float light) {
	}

	/** @param distance from the eye to the middle of the block, squared */
	static Seen seen(int type, double distance) {
		boolean near = distance < NEAR;
		return new Seen(type != PartRule.RECEIVER, near, near && type != PartRule.JAMMER);
	}

	/**
	 * The pearl of a part in one frame. That of a jammer turns and glows while the part has no signal, which is when it works.
	 *
	 * @param jammerFrequency the one a jammer turns at now, by {@link PartRule#jammerFrequency}; of no use to the others
	 * @param brightness      of the place, 0 to 1
	 * @param time            the time of the level
	 */
	static Pearl pearlNow(WirelessPartCore.View part, int jammerFrequency, float brightness, int x, int y, int z, long time, float partial) {
		double bob = PartRule.bob(time, x, y, z, partial, PartRule.bobAmplitude(part.type()));
		if (part.type() == PartRule.JAMMER) {
			boolean working = !part.on();
			return new Pearl(working ? PartRule.rotation(time, jammerFrequency, partial) : 0.0F, bob, PartRule.jammerLight(brightness, working));
		}
		return new Pearl(PartRule.pearlAngle(part.spinOffset(), time, part.frequency(), partial), bob,
				PartRule.pearlLight(brightness, part.blink(), part.jammed(), part.on(), part.frequency()));
	}

	/** The shapes that do not change, each made once for every face and rotation. */
	enum Shape {
		/** On a tile of obsidian. */
		OBSIDIAN_ROD(obsidianRod()),
		/** On the skin of a blaze. */
		BLAZE_ROD(blazeRod()),
		/** On a tile of obsidian. */
		DISH_RODS(dishRods()),
		/** On the sheet of the parts. */
		DISH(dish());

		private final List<List<Quad>> placed = new ArrayList<>();

		Shape(List<Quad> quads) {
			for (int place = 0; place < 24; place++) {
				int face = place / 4;
				int rotation = place % 4;
				placed.add(quads.stream().map(quad -> turned(quad, face, rotation)).toList());
			}
		}

		/** In the block of a part that lies on {@code face} turned by {@code rotation}. */
		List<Quad> placed(int face, int rotation) {
			return placed.get(face * 4 + rotation);
		}
	}

	/** A face of the plate: which way it looks, 0-5, and its light. */
	record Side(Quad quad, int face, float light) {
	}

	/**
	 * The four edges of the length of a rod, seen from its side: on top the one towards the front and the one behind it, and
	 * under them the other two. Each is {x, y}.
	 */
	private record Rod(double[] front, double[] back, double[] underFront, double[] underBack, double halfWidth) {
	}

	/** The picture of a rod: its two sides and, down each face, the top of the front edge, of the back one, and the bottom. */
	private record Picture(float u0, float u1, float frontTop, float backTop, float bottom) {
	}

	/** The plate, on the sheet of the parts; its underside only of an item, as nobody sees it in the world. */
	static List<Side> plate(boolean on, boolean withUnderside) {
		List<Side> sides = new ArrayList<>();
		for (int face = withUnderside ? 0 : 1; face < LIGHT.length; face++) {
			sides.add(new Side(plateFace(face, face == 1 && on ? ON : OFF), face, LIGHT[face]));
		}
		return sides;
	}

	private static Quad plateFace(int face, int tile) {
		double top = face < 2 ? 0.0 : 1.0 - PLATE;
		return new Quad(onPlate(face, tile, 0.0, top), onPlate(face, tile, 0.0, 1.0), onPlate(face, tile, 1.0, 1.0), onPlate(face, tile, 1.0, top));
	}

	/** The corner of a face that shows the place (u, v) of its tile. */
	private static Vertex onPlate(int face, int tile, double u, double v) {
		double height = 1.0 - v;
		double[] at = switch (face) {
			case 0 -> new double[] {1.0 - v, 0.0, 1.0 - u};
			case 1 -> new double[] {1.0 - v, PLATE, u};
			case 2 -> new double[] {1.0 - u, height, 0.0};
			case 3 -> new double[] {u, height, 1.0};
			case 4 -> new double[] {0.0, height, u};
			default -> new double[] {1.0, height, 1.0 - u};
		};
		return new Vertex(at[0] - 0.5, at[1], at[2] - 0.5, (float) ((tile + inside(u)) / TILES), (float) (inside(v) / TILES));
	}

	private static double inside(double place) {
		return place == 0.0 ? MARGIN : place == 1.0 ? 1.0 - MARGIN : place + MARGIN;
	}

	/** The rod of a transmitter, on a tile of obsidian. */
	private static List<Quad> obsidianRod() {
		return standing(OBSIDIAN_U, OBSIDIAN_U + 0.125F, 0.0F, 0.625F, 0.125F, 0.25F);
	}

	/**
	 * The rod of a jammer, on the game's skin of a blaze, 64 by 32. The original shows two columns of it from row 16 to row
	 * 26. In today's skin rows 16 and 17 of them are empty, so the eight below are stretched over the whole rod.
	 */
	private static List<Quad> blazeRod() {
		return standing(0.0F, 2 / 64.0F, 18 / 32.0F, 26 / 32.0F, 18 / 32.0F, 20 / 32.0F);
	}

	private static List<Quad> standing(float u0, float u1, float top, float bottom, float capTop, float capBottom) {
		double[] front = {ROD_X + ROD, ROD_TOP};
		double[] back = {ROD_X - ROD, ROD_TOP};
		List<Quad> quads = rod(new Rod(front, back, new double[] {front[0], 0.0}, new double[] {back[0], 0.0}, ROD),
				new Picture(u0, u1, top, top, bottom));
		quads.addAll(cap(front, back, ROD, new double[] {ROD_X, ROD_TOP - ROD_DIP}, u0, u1, capTop, capBottom));
		return quads;
	}

	/** What holds the dish of a receiver, on a tile of obsidian: the leaning rod that goes through it, and the foot. */
	private static List<Quad> dishRods() {
		float u0 = OBSIDIAN_U;
		float u1 = OBSIDIAN_U + 0.1248F;
		double[] front = {0.165, 0.748};
		double[] back = {0.094, 0.677};
		List<Quad> quads = rod(new Rod(front, back, new double[] {0.341, 0.571}, new double[] {0.271, 0.501}, 0.05),
				new Picture(u0, u1, 0.4992F, 0.4992F, 0.0F));
		quads.addAll(cap(front, back, 0.05, new double[] {0.13, 0.712}, u0, u1, 0.1248F, 0.2496F));
		quads.addAll(rod(new Rod(new double[] {0.375, 0.563}, new double[] {0.25, 0.51}, new double[] {0.375, PLATE}, new double[] {0.25, PLATE}, ROD),
				new Picture(u0, u1, 0.5616F, 0.5F, 0.0F)));
		return quads;
	}

	/** The four faces of a rod, with no ends. */
	private static List<Quad> rod(Rod rod, Picture picture) {
		double wide = rod.halfWidth;
		List<Quad> quads = new ArrayList<>();
		quads.add(face(rod.back, wide, rod.back, -wide, rod.underBack, rod.underBack, picture, picture.backTop, picture.backTop));
		quads.add(face(rod.front, -wide, rod.front, wide, rod.underFront, rod.underFront, picture, picture.frontTop, picture.frontTop));
		quads.add(face(rod.front, wide, rod.back, wide, rod.underBack, rod.underFront, picture, picture.frontTop, picture.backTop));
		quads.add(face(rod.back, -wide, rod.front, -wide, rod.underFront, rod.underBack, picture, picture.backTop, picture.frontTop));
		return quads;
	}

	/** One face, from its two upper corners to what is under the second and under the first. */
	private static Quad face(double[] first, double firstZ, double[] second, double secondZ, double[] underSecond, double[] underFirst, Picture picture,
			float firstTop, float secondTop) {
		return new Quad(at(first, firstZ, picture.u0, firstTop), at(second, secondZ, picture.u1, secondTop),
				at(underSecond, secondZ, picture.u1, picture.bottom), at(underFirst, firstZ, picture.u0, picture.bottom));
	}

	/** The upper end of a rod, sunk in its middle. */
	private static List<Quad> cap(double[] front, double[] back, double wide, double[] middle, float u0, float u1, float top, float bottom) {
		return List.of(
				new Quad(at(back, wide, u0, top), at(front, wide, u1, top), at(middle, 0.0, u1, bottom), at(back, -wide, u0, bottom)),
				new Quad(at(front, -wide, u0, top), at(back, -wide, u1, top), at(middle, 0.0, u1, bottom), at(front, wide, u0, bottom)));
	}

	private static Vertex at(double[] side, double z, float u, float v) {
		return new Vertex(side[0], side[1], z, u, v);
	}

	/** The dish of a receiver, on the sheet of the parts: both of its faces, and the edge between them, all of one point of the sheet. */
	private static List<Quad> dish() {
		List<Quad> quads = new ArrayList<>();
		for (int i = 0; i < RIM; i++) {
			quads.add(slice(FRONT_MIDDLE, onRim(FRONT_RIM, i), onRim(FRONT_RIM, i + 1), i));
			quads.add(new Quad(onRim(FRONT_RIM, i), onRim(BACK_RIM, i), onRim(BACK_RIM, i + 1), onRim(FRONT_RIM, i + 1)));
			// Seen from behind, it goes round the other way.
			quads.add(slice(BACK_MIDDLE, onRim(BACK_RIM, RIM - i), onRim(BACK_RIM, RIM - i - 1), i));
		}
		return quads;
	}

	/** A corner of the rim: 0 is the highest, and the next ones go to the left. */
	private static Vertex onRim(double[][] half, int corner) {
		int place = corner % RIM;
		boolean left = place < half.length;
		double[] at = half[left ? place : RIM - place];
		return new Vertex(at[0], at[1], left ? -at[2] : at[2], 0.0F, 0.0F);
	}

	private static Quad slice(double[] middle, Vertex from, Vertex to, int number) {
		Vertex end = onPicture(to, number + 1);
		return new Quad(new Vertex(middle[0], middle[1], 0.0, (float) HALF_TILE, (float) HALF_TILE), onPicture(from, number), end, end);
	}

	private static Vertex onPicture(Vertex corner, int number) {
		int[] place = RIM_PICTURE[number % RIM];
		return new Vertex(corner.x(), corner.y(), corner.z(), (float) (place[0] * HALF_TILE), (float) (place[1] * HALF_TILE));
	}

	/** The pearl of a type of {@link PartRule}, on its own texture, around the origin and with one corner on top. */
	static List<Quad> pearl(int type) {
		return PEARLS.get(type);
	}

	/** Where a point of {@link #pearl} is in one frame. */
	static Vertex onPearl(int type, Pearl now, Vertex point) {
		double[] place = PartRule.pearlOffset(type);
		double tilt = PartRule.pearlTilt(type);
		Vertex middle = new Vertex(0.0, now.bob, 0.0, 0.0F, 0.0F).leaning(tilt).moved(place[0], place[1], place[2]);
		return point.turned(now.angle).leaning(tilt).moved(middle.x(), middle.y(), middle.z());
	}

	/**
	 * A point of one of the two numbers of a transmitter or a receiver, read from its two sides.
	 *
	 * @param second the one read from the left of the part; the other is read from its right
	 * @param right  how far along the line of the text, in blocks, from the middle of the line
	 * @param down   how far down, from the top of the letters
	 */
	static Vertex onNumber(boolean second, double right, double down) {
		double sign = second ? -1.0 : 1.0;
		return new Vertex(-right * sign, NUMBER_HEIGHT, (NUMBER_SIDE - down) * sign, 0.0F, 0.0F);
	}

	/** Where a point of these shapes is in the block of a part that lies on {@code face} turned by {@code rotation}. */
	static Vertex turned(Vertex at, int face, int rotation) {
		double[] place = {0.5, 0.5, 0.5};
		add(place, FaceFrame.worldFace(face, rotation, FaceFrame.FRONT), at.x());
		add(place, face ^ 1, at.y() - 0.5);
		add(place, FaceFrame.worldFace(face, rotation, FaceFrame.RIGHT), at.z());
		return new Vertex(place[0], place[1], place[2], at.u(), at.v());
	}

	static Quad turned(Quad quad, int face, int rotation) {
		return new Quad(turned(quad.a(), face, rotation), turned(quad.b(), face, rotation), turned(quad.c(), face, rotation), turned(quad.d(), face, rotation));
	}

	static Side turned(Side side, int face, int rotation) {
		int looks = switch (side.face) {
			case 0 -> face;
			case 1 -> face ^ 1;
			case 2 -> FaceFrame.worldFace(face, rotation, FaceFrame.LEFT);
			case 3 -> FaceFrame.worldFace(face, rotation, FaceFrame.RIGHT);
			case 4 -> FaceFrame.worldFace(face, rotation, FaceFrame.BACK);
			default -> FaceFrame.worldFace(face, rotation, FaceFrame.FRONT);
		};
		return new Side(turned(side.quad, face, rotation), looks, side.light);
	}

	/** Moves a place towards a face, 0-5 = down, up, north, south, west, east. */
	private static void add(double[] place, int face, double far) {
		int axis = face < 2 ? 1 : face < 4 ? 2 : 0;
		place[axis] += (face & 1) == 0 ? -far : far;
	}
}
