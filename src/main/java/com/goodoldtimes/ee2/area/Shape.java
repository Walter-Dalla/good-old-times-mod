package com.goodoldtimes.ee2.area;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * An area of the power items of Equivalent Exchange 2, as a walk over cells in the original's order
 * ({@code docs/modpack/equivalent-exchange-2-areas.md} § Formas). The order is part of the rule: it decides which cells
 * are reached before the fuel ends. Pure: no game class.
 */
@FunctionalInterface
public interface Shape {
	/** Height of the eyes over the feet in the original, where the y of a player was the eyes', also when sneaking. */
	double EYES = 1.62;

	/** Offers every cell to {@code visitor}, one at a time, so that each is read after what was done to the ones before. */
	void walk(Visitor visitor);

	/** What is done at each cell. */
	@FunctionalInterface
	interface Visitor {
		/**
		 * @param cell  the cell reached
		 * @param start where the walk to it began: the first cell of its vein or pillar column (the same object at that
		 *              cell's own visit), or {@code cell} itself in the other shapes
		 * @return whether the walk goes on from this cell. Only a vein, a pillar and an amulet's shape heed it
		 */
		boolean visit(Cell cell, Cell start);
	}

	/** The position of a block. */
	record Cell(int x, int y, int z) {
		public Cell offset(int dx, int dy, int dz) {
			return new Cell(x + dx, y + dy, z + dz);
		}

		/** The cell of the head of a player with the feet at these coordinates; the areas used in the air start from it. */
		public static Cell head(double x, double y, double z) {
			return new Cell((int) Math.floor(x), (int) Math.floor(y + EYES), (int) Math.floor(z));
		}
	}

	/** A clicked face, in the order both the original and the game number them; the step points out of it. */
	enum Face {
		DOWN(0, -1, 0),
		UP(0, 1, 0),
		NORTH(0, 0, -1),
		SOUTH(0, 0, 1),
		WEST(-1, 0, 0),
		EAST(1, 0, 0);

		public final int x;
		public final int y;
		public final int z;

		Face(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	/** Where a player looks, in the order the original numbers it, which is not that of the faces. */
	enum Look {
		DOWN(0, -1, 0),
		UP(0, 1, 0),
		SOUTH(0, 0, 1),
		WEST(-1, 0, 0),
		NORTH(0, 0, -1),
		EAST(1, 0, 0);

		/** From this many degrees up or down, the look is vertical. */
		private static final float STEEP = 55.0F;

		public final int x;
		public final int y;
		public final int z;

		Look(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}

		public static Look of(float pitch, float yaw) {
			if (pitch > -STEEP && pitch < STEEP) {
				return heading(yaw);
			}
			return pitch <= -STEEP ? UP : DOWN;
		}

		/** The horizontal look, whatever the pitch. */
		public static Look heading(float yaw) {
			return values()[((int) Math.floor(yaw * 4.0F / 360.0F + 0.5) & 3) + 2];
		}
	}

	/** Every cell from one corner to the other, both relative to {@code origin}: x, then y, then z, each rising. */
	static Shape box(Cell origin, int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
		return visitor -> {
			for (int x = fromX; x <= toX; x++) {
				for (int y = fromY; y <= toY; y++) {
					for (int z = fromZ; z <= toZ; z++) {
						Cell cell = origin.offset(x, y, z);
						visitor.visit(cell, cell);
					}
				}
			}
		};
	}

	/** The cube {@code radius} to each side of {@code centre}. */
	static Shape cube(Cell centre, int radius) {
		return box(centre, -radius, -radius, -radius, radius, radius, radius);
	}

	/** The horizontal square {@code radius} to each side of {@code centre}. */
	static Shape square(Cell centre, int radius) {
		return box(centre, -radius, 0, -radius, radius, 0, radius);
	}

	/** The hammer's box, (2 x charge + 1) wide, from the clicked face into the block. */
	static Shape hammer(Cell clicked, Face face, int charge) {
		return box(clicked, from(face.x, charge, 2 * charge, 0), from(face.y, charge, 2 * charge, 0), from(face.z, charge, 2 * charge, 0),
				to(face.x, charge, 2 * charge, 0), to(face.y, charge, 2 * charge, 0), to(face.z, charge, 2 * charge, 0));
	}

	/** The divining rod's 3 x 3 column: from one block outside the clicked face to {@code depth} blocks inside it. */
	static Shape rod(Cell clicked, Face face, int depth) {
		return box(clicked, from(face.x, 1, depth, 1), from(face.y, 1, depth, 1), from(face.z, 1, depth, 1),
				to(face.x, 1, depth, 1), to(face.y, 1, depth, 1), to(face.z, 1, depth, 1));
	}

	/** The low end of a box on one axis: {@code step} is the face's on it, 0 across the face. */
	private static int from(int step, int side, int inside, int outside) {
		return step == 0 ? -side : step > 0 ? -inside : -outside;
	}

	private static int to(int step, int side, int inside, int outside) {
		return step == 0 ? side : step > 0 ? outside : inside;
	}

	/** The shovel's horizontal square; clicked on a side, it moves by the charge to lie wholly behind the face. */
	static Shape plane(Cell clicked, Face face, int charge) {
		return square(clicked.offset(-face.x * charge, 0, -face.z * charge), charge);
	}

	/** The axe's box: x and z rising, but y from the top down. */
	static Shape axe(Cell origin, int charge) {
		int side = 2 * charge - 1;
		return visitor -> {
			for (int x = -side; x <= side; x++) {
				for (int y = 2 * charge + 1; y >= -2; y--) {
					for (int z = -side; z <= side; z++) {
						Cell cell = origin.offset(x, y, z);
						visitor.visit(cell, cell);
					}
				}
			}
		};
	}

	/** The shears' cube around the clicked block or the head. */
	static Shape shears(Cell centre, int charge) {
		return cube(centre, charge + 2);
	}

	/** The ground a hoe works on, at the height of {@code centre}. */
	static Shape hoe(Cell centre, int charge) {
		return square(centre, charge * charge + 1);
	}

	/** The zero ring's burst around the head: z, then y, then x. */
	static Shape zero(Cell head, int charge) {
		return visitor -> {
			for (int z = -charge - 1; z <= charge + 1; z++) {
				for (int y = -2; y <= 1; y++) {
					for (int x = -charge - 1; x <= charge + 1; x++) {
						Cell cell = head.offset(x, y, z);
						visitor.visit(cell, cell);
					}
				}
			}
		};
	}

	/** Every {@code step}-th cell, counted from the centre, of a horizontal square: x, then z. */
	static Shape planting(Cell centre, int radius, int step) {
		return visitor -> square(centre, radius).walk((cell, start) -> (cell.x - centre.x) % step == 0 && (cell.z - centre.z) % step == 0
				&& visitor.visit(cell, start));
	}

	/** A catalyst's 3 x 3 tunnel from the clicked cell into the block, near to far. */
	static Shape tunnel(Cell clicked, Face face, int charge) {
		return tunnel(clicked, -face.x, -face.y, -face.z, charge);
	}

	/** A catalyst's tunnel through the air: it starts one cell from the head, or two when the look is vertical. */
	static Shape tunnel(Cell head, Look look, int charge) {
		int away = look.y == 0 ? 1 : 2;
		return tunnel(head.offset(away * look.x, away * look.y, away * look.z), look.x, look.y, look.z, charge);
	}

	private static Shape tunnel(Cell first, int stepX, int stepY, int stepZ, int charge) {
		int depth = (charge + 1) * (charge + 1);
		return visitor -> {
			for (int far = 0; far < depth; far++) {
				Cell middle = first.offset(stepX * far, stepY * far, stepZ * far);
				for (int a = -1; a <= 1; a++) {
					for (int b = -1; b <= 1; b++) {
						Cell cell;
						if (stepY != 0) {
							cell = middle.offset(a, 0, b);
						} else if (stepZ != 0) {
							cell = middle.offset(a, b, 0);
						} else {
							cell = middle.offset(0, b, a);
						}
						visitor.visit(cell, cell);
					}
				}
			}
		};
	}

	/** The vein of {@code start}: see {@link #veins}. */
	static Shape vein(Cell start) {
		return veins(visitor -> visitor.visit(start, start));
	}

	/**
	 * One vein from each cell of {@code starts}, each begun when the one before it is over. Depth first: a cell is
	 * visited, then, if the visitor says so, its 26 neighbours, x, y and z from -1 to 1. A cell may be offered again.
	 */
	static Shape veins(Shape starts) {
		return visitor -> starts.walk((first, same) -> {
			// The neighbours still to visit, the next one on top: a recursion would overflow, for a vein has no limit.
			Deque<Cell> next = new ArrayDeque<>();
			next.push(first);
			while (!next.isEmpty()) {
				Cell cell = next.pop();
				if (!visitor.visit(cell, first)) {
					continue;
				}
				for (int x = 1; x >= -1; x--) {
					for (int y = 1; y >= -1; y--) {
						for (int z = 1; z >= -1; z--) {
							next.push(cell.offset(x, y, z));
						}
					}
				}
			}
			return true;
		});
	}

	/** The eight cells around the broken one, across the look. */
	static Shape around(Cell broken, Look look) {
		return visitor -> {
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					if (a != 0 || b != 0) {
						Cell cell;
						if (look.y != 0) {
							cell = broken.offset(a, 0, b);
						} else if (look.z != 0) {
							cell = broken.offset(a, b, 0);
						} else {
							cell = broken.offset(0, a, b);
						}
						visitor.visit(cell, cell);
					}
				}
			}
		};
	}

	/** Below and above the broken cell; with a vertical look, behind and ahead of it along {@code heading}'s axis. */
	static Shape tall(Cell broken, Look look, Look heading) {
		if (look.y == 0) {
			return pair(broken, 0, 1, 0);
		}
		return heading.z == 0 ? pair(broken, 1, 0, 0) : pair(broken, 0, 0, 1);
	}

	/** The two cells beside the broken one, across {@code heading}. */
	static Shape wide(Cell broken, Look heading) {
		return heading.z != 0 ? pair(broken, 1, 0, 0) : pair(broken, 0, 0, 1);
	}

	private static Shape pair(Cell broken, int x, int y, int z) {
		return cells(List.of(broken.offset(-x, -y, -z), broken.offset(x, y, z)));
	}

	/** The two cells behind the broken one, along the look. */
	static Shape deep(Cell broken, Look look) {
		return cells(List.of(broken.offset(look.x, look.y, look.z), broken.offset(2 * look.x, 2 * look.y, 2 * look.z)));
	}

	/** These cells, in this order. */
	static Shape cells(List<Cell> cells) {
		return visitor -> cells.forEach(cell -> visitor.visit(cell, cell));
	}

	/**
	 * What an amulet pours: a line of charge + 1 cells along the look, or a 3 x 3 square when it is down. It ends at the
	 * first cell the visitor refuses.
	 *
	 * @param first the cell beside the clicked face
	 */
	static Shape amulet(Cell first, Look look, int charge) {
		return visitor -> {
			List<Cell> cells = new ArrayList<>();
			if (look == Look.DOWN) {
				square(first, charge / 7 + 1).walk((cell, start) -> cells.add(cell));
			} else {
				for (int far = 0; far <= charge; far++) {
					cells.add(first.offset(look.x * far, look.y * far, look.z * far));
				}
			}
			for (Cell cell : cells) {
				if (!visitor.visit(cell, cell)) {
					return;
				}
			}
		};
	}

	/**
	 * The mercurial eye's wall, across the look: charge to each side of {@code origin}. Clicked on a face that is not
	 * across the look, it stands on that face, 2 x charge out of it.
	 */
	static Shape wall(Cell origin, Face face, Look look, int charge) {
		int[] step = {face.x, face.y, face.z};
		int[] along = {look.x, look.y, look.z};
		int[] from = new int[3];
		int[] to = new int[3];
		for (int axis = 0; axis < 3; axis++) {
			if (along[axis] == 0) {
				from[axis] = -to(step[axis], charge, 2 * charge, 0);
				to[axis] = -from(step[axis], charge, 2 * charge, 0);
			}
		}
		return box(origin, from[0], from[1], from[2], to[0], to[1], to[2]);
	}

	/**
	 * The mercurial eye's 3 x 3 pillar, 3 x (charge + 1) deep into the clicked face, one column after the other. A
	 * column ends at the first cell the visitor refuses.
	 */
	static Shape pillar(Cell clicked, Face face, int charge) {
		int depth = 3 + 3 * charge;
		return visitor -> {
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					Cell first;
					if (face.y != 0) {
						first = clicked.offset(a, 0, b);
					} else if (face.z != 0) {
						first = clicked.offset(a, b, 0);
					} else {
						first = clicked.offset(0, a, b);
					}
					Cell cell = first;
					for (int far = 0; far < depth && visitor.visit(cell, first); far++) {
						cell = cell.offset(-face.x, -face.y, -face.z);
					}
				}
			}
		};
	}
}
