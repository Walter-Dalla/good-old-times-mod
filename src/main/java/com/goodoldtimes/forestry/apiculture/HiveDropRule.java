package com.goodoldtimes.forestry.apiculture;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

import com.goodoldtimes.forestry.apiculture.BeeTables.HiveDrop;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

/**
 * The two bees a hive gives. The rows of the hive are shuffled once and walked in rounds, each row passing by its
 * own chance, until two have passed. The kind is chosen before each round: a princess while none has come out, a
 * drone after. So two rows that pass in the same first round give two princesses and no drone. Both bees carry the
 * genome of the last row that passed.
 */
public final class HiveDropRule {
	public static final String PRINCESS = "princess";
	public static final String DRONE = "drone";

	/** One bee: {@link #PRINCESS} or {@link #DRONE}. */
	public record Drop(String kind, Genome genome) {
	}

	private static final int BEES = 2;

	private HiveDropRule() {
	}

	/**
	 * What {@code hive}, a key of {@link BeeTables#HIVES}, gives this time.
	 *
	 * @param random a draw from 0 to its argument, exclusive
	 */
	public static List<Drop> roll(String hive, IntUnaryOperator random) {
		List<HiveDrop> rows = shuffled(BeeTables.HIVES.get(hive), random);
		List<String> kinds = new ArrayList<>();
		HiveDrop last = null;
		while (kinds.size() < BEES) {
			String kind = kinds.isEmpty() ? PRINCESS : DRONE;
			for (HiveDrop row : rows) {
				if (random.applyAsInt(100) < row.chance()) {
					kinds.add(kind);
					last = row;
					if (kinds.size() == BEES) {
						break;
					}
				}
			}
		}
		Genome genome = genome(last);
		return kinds.stream().map(kind -> new Drop(kind, genome)).toList();
	}

	private static List<HiveDrop> shuffled(List<HiveDrop> rows, IntUnaryOperator random) {
		List<HiveDrop> shuffled = new ArrayList<>(rows);
		for (int left = shuffled.size(); left > 1; left--) {
			int drawn = random.applyAsInt(left);
			shuffled.set(left - 1, shuffled.set(drawn, shuffled.get(left - 1)));
		}
		return shuffled;
	}

	/** The template of the row's species, with the row's own genes on both sides. */
	private static Genome genome(HiveDrop row) {
		Map<String, String> side = new LinkedHashMap<>(BeeTables.SPECIES.get(row.species()).template());
		side.put(Gene.SPECIES.key(), row.species());
		side.putAll(row.genes());
		return Genome.of(side, side);
	}
}
