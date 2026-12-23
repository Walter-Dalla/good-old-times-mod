import java.util.Comparator;
import java.util.List;

import com.goodoldtimes.ic2.item.ArmorRule;
import com.goodoldtimes.ic2.item.ArmorRule.Piece;
import com.goodoldtimes.ic2.item.ArmorRule.Result;

/** Wrong armour rules, planted to show that the comparison catches them. */
final class Faults {
	private Faults() {
	}

	/** The limit compared against the hit itself: a piece holds {@code max} points, not {@code max / 25}. */
	static Result limitInPoints(double hit, List<Piece> pieces) {
		return ArmorRule.apply(hit, pieces.stream()
				.map(p -> new Piece(p.priority(), p.share(), (int) Math.min(Integer.MAX_VALUE, p.max() * 25L))).toList());
	}

	/** The limit one 25th of a point too high: the smallest mistake, mostly seen in what is left. */
	static Result limitOneOff(double hit, List<Piece> pieces) {
		return ArmorRule.apply(hit, pieces.stream()
				.map(p -> new Piece(p.priority(), p.share(), p.max() == Integer.MAX_VALUE ? p.max() : p.max() + 1)).toList());
	}

	/** The lower priority takes its part first. */
	static Result levelsBackwards(double hit, List<Piece> pieces) {
		return ArmorRule.apply(hit, pieces.stream().map(p -> new Piece(-p.priority(), p.share(), p.max())).toList());
	}

	/** Shares that add up to more than 1 are used as they are. */
	static Result sharesNotScaled(double hit, List<Piece> pieces) {
		double scaled = hit * 25;
		double[] absorbed = new double[pieces.size()];
		int[] wear = new int[pieces.size()];
		for (int priority : pieces.stream().map(Piece::priority).distinct().sorted(Comparator.reverseOrder()).toList()) {
			double held = 0;
			for (int i = 0; i < absorbed.length; i++) {
				if (pieces.get(i).priority() == priority) {
					double part = Math.max(0, Math.min(scaled * pieces.get(i).share(), pieces.get(i).max()));
					absorbed[i] = part / 25;
					wear[i] = ArmorRule.wear(absorbed[i]);
					held += part;
				}
			}
			scaled -= held;
		}
		return new Result(Math.max(0, scaled / 25), absorbed, wear);
	}
}
