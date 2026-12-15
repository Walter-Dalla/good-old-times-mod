package com.goodoldtimes.forestry.factory;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;

/**
 * The liquid containers Forestry's machines know: which empty item and which liquid make which
 * filled item, and the two steps between a container and a tank.
 */
public final class LiquidContainers {
	/** Units every container holds. */
	public static final int UNITS = 1000;
	/**
	 * The key of a bottle of water. It is not an item id: the game's bottle of water is a
	 * {@code minecraft:potion} of water, which the caller maps to this key.
	 */
	public static final String WATER_BOTTLE = "minecraft:water_bottle";

	/**
	 * One container.
	 *
	 * @param bucket whether the empty item is left behind when a machine empties the filled one;
	 *     otherwise the container is used up
	 */
	public record Row(String filled, String empty, String fluid, int units, boolean bucket) {
	}

	/** What {@link #replenish} did: whether the tank took the liquid, and the item left in the slot (or null). */
	public record Emptied(boolean poured, String left) {
	}

	/** Every container, each (empty item, liquid) pair once. */
	public static final List<Row> ROWS = rows();

	private LiquidContainers() {
	}

	private static List<Row> rows() {
		List<Row> rows = new ArrayList<>();
		String bucket = "minecraft:bucket";
		rows.add(new Row("minecraft:water_bucket", bucket, "minecraft:water", UNITS, true));
		rows.add(new Row("minecraft:lava_bucket", bucket, "minecraft:lava", UNITS, true));
		rows.add(new Row("minecraft:milk_bucket", bucket, "good-old-times:milk", UNITS, true));
		rows.add(new Row("good-old-times:biomass_bucket", bucket, "good-old-times:biomass", UNITS, true));
		rows.add(new Row("good-old-times:biofuel_bucket", bucket, "good-old-times:biofuel", UNITS, true));
		rows.add(new Row(WATER_BOTTLE, "minecraft:glass_bottle", "minecraft:water", UNITS, true));
		addFilled(rows, "good-old-times:forestry_can", true);
		addFilled(rows, "good-old-times:wax_capsule", false);
		addFilled(rows, "good-old-times:refractory_capsule", true);
		return List.copyOf(rows);
	}

	/** The filled forms of one can or capsule; wax does not hold lava. */
	private static void addFilled(List<Row> rows, String empty, boolean holdsLava) {
		addFilled(rows, empty, "water", "minecraft:water");
		addFilled(rows, empty, "biomass", "good-old-times:biomass");
		addFilled(rows, empty, "biofuel", "good-old-times:biofuel");
		addFilled(rows, empty, "oil", "good-old-times:oil");
		addFilled(rows, empty, "fuel", "good-old-times:fuel");
		if (holdsLava) {
			addFilled(rows, empty, "lava", "minecraft:lava");
		}
		addFilled(rows, empty, "seed_oil", "good-old-times:seed_oil");
		addFilled(rows, empty, "honey", "good-old-times:honey");
		addFilled(rows, empty, "juice", "good-old-times:apple_juice");
	}

	private static void addFilled(List<Row> rows, String empty, String suffix, String fluid) {
		rows.add(new Row(empty + "_" + suffix, empty, fluid, UNITS, false));
	}

	/** The row of a filled container, or null when the item is none (or null). */
	public static Row byFilled(String filled) {
		for (Row row : ROWS) {
			if (row.filled().equals(filled)) {
				return row;
			}
		}
		return null;
	}

	/** The row that fills {@code empty} with {@code fluid}, or null when there is none (or either is null). */
	public static Row byEmpty(String empty, String fluid) {
		for (Row row : ROWS) {
			if (row.empty().equals(empty) && row.fluid().equals(fluid)) {
				return row;
			}
		}
		return null;
	}

	/** Whether the item is an empty container of some liquid. */
	public static boolean isEmpty(String item) {
		for (Row row : ROWS) {
			if (row.empty().equals(item)) {
				return true;
			}
		}
		return false;
	}

	/** Whether some container holds this liquid. */
	public static boolean holds(String fluid) {
		for (Row row : ROWS) {
			if (row.fluid().equals(fluid)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Empties one filled container into the tank, only when all of it fits. When it poured, the
	 * caller takes one filled container from the slot and leaves {@link Emptied#left} there, if any.
	 */
	public static Emptied replenish(Row row, Tank tank) {
		if (tank.fill(row.fluid(), row.units(), false) < row.units()) {
			return new Emptied(false, null);
		}
		tank.fill(row.fluid(), row.units(), true);
		return new Emptied(true, row.bucket() ? row.empty() : null);
	}

	/**
	 * Fills one container of {@code row} from the tank, which holds the row's liquid. When it
	 * answers true the tank lost the units and the caller takes one empty container and adds one
	 * filled to the output.
	 *
	 * @param outputId the item in the output slot, or null when the slot is empty
	 * @param outputLimit how many of the filled item the output slot holds
	 */
	public static boolean bottle(Row row, Tank tank, String outputId, int outputCount, int outputLimit) {
		if (tank.amount() < row.units()) {
			return false;
		}
		if (outputId != null && (!outputId.equals(row.filled()) || outputCount >= outputLimit)) {
			return false;
		}
		tank.setAmount(tank.amount() - row.units());
		return true;
	}
}
