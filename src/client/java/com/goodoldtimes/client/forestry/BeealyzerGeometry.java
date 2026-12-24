package com.goodoldtimes.client.forestry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Direction;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

/** What the beealyzer's pages show and where, in pixels of the panel (196 x 238). The dark display goes from 8 to 166. */
final class BeealyzerGeometry {
	static final int WIDTH = 196;
	static final int HEIGHT = 238;

	/** The three columns of the pages of genes: the label, the active allele and the inactive one. */
	static final int LABEL_X = 10;
	static final int ACTIVE_X = 60;
	static final int INACTIVE_X = 113;
	private static final int DISPLAY_RIGHT = 166;
	/** The widest text of each column that still leaves a gap before the next one. */
	static final int LABEL_WIDTH = ACTIVE_X - LABEL_X - 1;
	static final int ALLELE_WIDTH = INACTIVE_X - ACTIVE_X - 1;
	/** The widest text of a whole line. */
	static final int LINE_WIDTH = DISPLAY_RIGHT - LABEL_X;

	private static final int FIRST_ROW_Y = 18;
	private static final int ROW_HEIGHT = 12;

	static final int PRODUCTS_LABEL_Y = 18;
	static final int SPECIALTIES_LABEL_Y = 78;
	static final int PRODUCTS_Y = 30;
	static final int SPECIALTIES_Y = 94;
	private static final int ITEMS_X = 10;
	private static final int ITEM_SIDE = 18;
	private static final int ITEMS_IN_A_ROW = 8;

	static final int MUTATIONS_LABEL_Y = 10;
	private static final int MUTATIONS_X = 8;
	private static final int MUTATIONS_Y = 20;
	private static final int MUTATION_WIDTH = 53;
	private static final int MUTATIONS_IN_A_COLUMN = 7;
	/** From the partner to its result: the bees when known, the question marks when not. */
	static final int RESULT_DX = 33;
	private static final int UNKNOWN_RESULT_DX = 32;

	/** The parts of the sheet beside the panel. */
	private static final int SHEET_U = 196;
	private static final int SYMBOL_WIDTH = 15;
	private static final int SYMBOL_HEIGHT = 9;
	private static final int TOLERANCE_V = 34;
	static final int TOLERANCE_DEGREE_DX = 20;
	/** The least chance in 100 of each arrow, from the best one; the last arrow is of any less. */
	private static final int[] CHANCES = {20, 15, 12, 10, 5};

	/** A place on the panel. */
	record Point(int x, int y) {
	}

	/**
	 * A mutation one of the two species of the bee takes part in.
	 *
	 * @param partner the species it needs the other bee to be
	 * @param known whether it happened in this world; if not, the player sees only the arrow of its chance
	 */
	record Combination(String partner, String result, int chance, boolean known) {
	}

	private BeealyzerGeometry() {
	}

	/** The y of a row of genes; row 0 is the heading of the columns. */
	static int rowY(int row) {
		return FIRST_ROW_Y + row * ROW_HEIGHT;
	}

	/** The full name if it fits the column of an allele, else the short one. */
	static String fitting(String full, String abbreviated, ToIntFunction<String> width) {
		return width.applyAsInt(full) <= ALLELE_WIDTH ? full : abbreviated;
	}

	/** The drone beside a fertility whose text is at (x, y). */
	static Part drone(int x, int y) {
		return new Part(x + 19, y, SHEET_U, 43, 12, SYMBOL_HEIGHT);
	}

	/** The arrows of a tolerance whose degree is written beside, at {@link #TOLERANCE_DEGREE_DX}. */
	static Part tolerance(Direction direction, int x, int y) {
		int column = switch (direction) {
			case DOWN -> 0;
			case UP -> 1;
			case BOTH -> 2;
			case NONE -> 3;
		};
		return new Part(x, y - 1, SHEET_U + column * SYMBOL_WIDTH, TOLERANCE_V, SYMBOL_WIDTH, SYMBOL_HEIGHT);
	}

	/** The place of an item of a list that starts at {@code y}, by its order. */
	static Point item(int index, int y) {
		return new Point(ITEMS_X + index % ITEMS_IN_A_ROW * ITEM_SIDE, y + index / ITEMS_IN_A_ROW * ITEM_SIDE);
	}

	/** The place of a mutation by its order: down the column, then the next column. */
	static Point mutation(int index) {
		return new Point(MUTATIONS_X + index / MUTATIONS_IN_A_COLUMN * MUTATION_WIDTH,
				MUTATIONS_Y + index % MUTATIONS_IN_A_COLUMN * ITEM_SIDE);
	}

	/** The arrow between partner and result, one of six by the chance, for a mutation at {@code at}. */
	static Part arrow(int chance, Point at) {
		int worse = 0;
		while (worse < CHANCES.length && chance < CHANCES[worse]) {
			worse++;
		}
		// three arrows in the second row of the sheet, from the best one at the right, then three in the first
		return new Part(at.x() + 18, at.y() + 4, SHEET_U + (2 - worse % 3) * SYMBOL_WIDTH, worse < 3 ? SYMBOL_HEIGHT : 0, SYMBOL_WIDTH,
				SYMBOL_HEIGHT);
	}

	/** The two question marks of a mutation not known yet. */
	static List<Part> unknown(Point at) {
		return List.of(new Part(at.x(), at.y(), SHEET_U, 18, 16, 16), new Part(at.x() + UNKNOWN_RESULT_DX, at.y(), SHEET_U, 18, 16, 16));
	}

	/** What the bee may make. A product both of its species make is there twice, as in the original. */
	static List<Product> products(Genome genome) {
		Species active = BeeTables.SPECIES.get(genome.species());
		Species inactive = BeeTables.SPECIES.get(genome.inactive(Gene.SPECIES));
		List<Product> products = new ArrayList<>();
		if (!active.id().equals(inactive.id())) {
			products.addAll(active.products());
		}
		products.addAll(inactive.products());
		return products;
	}

	/** The mutations of the active species, then those only the inactive one has. A secret one shows only when known. */
	static List<Combination> combinations(Genome genome, Predicate<Mutation> knows) {
		Map<Mutation, String> own = new LinkedHashMap<>();
		// of a mutation between the two species themselves, the partner is that of the inactive one
		for (String species : List.of(genome.species(), genome.inactive(Gene.SPECIES))) {
			for (Mutation mutation : BeeTables.MUTATIONS) {
				if (mutation.registered() && (mutation.a().equals(species) || mutation.b().equals(species))) {
					own.put(mutation, species);
				}
			}
		}
		List<Combination> combinations = new ArrayList<>();
		own.forEach((mutation, species) -> {
			boolean known = knows.test(mutation);
			if (known || !mutation.secret()) {
				String partner = mutation.a().equals(species) ? mutation.b() : mutation.a();
				combinations.add(new Combination(partner, mutation.result(), mutation.chance(), known));
			}
		});
		return combinations;
	}
}
