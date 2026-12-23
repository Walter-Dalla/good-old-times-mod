import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.BiFunction;

import com.goodoldtimes.ic2.item.ArmorRule;
import com.goodoldtimes.ic2.item.ArmorRule.Piece;
import com.goodoldtimes.ic2.item.ArmorRule.Result;

/** Runs ArmorRule beside the original's armour step on random suits and counts the differences. */
public class Compare {
	private static final int CASES = 5_000_000;
	/** Shares the pack's pieces have: electric, rubber boots, packs and points / 25 of common armour. */
	private static final double[] REAL = {0, 0.15, 0.3, 0.4, 0.44, 0.875, 1, 2 / 25.0, 5 / 25.0, 6 / 25.0, 8 / 25.0};

	public static void main(String[] args) {
		int fault = args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0;
		BiFunction<Double, List<Piece>, Result> rule = switch (fault) {
			case 0 -> ArmorRule::apply;
			case 1 -> Faults::limitInPoints;
			case 2 -> Faults::levelsBackwards;
			case 3 -> Faults::sharesNotScaled;
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
		Random random = new Random(81);
		int differences = 0;
		int endless = 0;
		int rounding = 0;
		for (int n = 0; n < CASES; n++) {
			List<Piece> pieces = new ArrayList<>();
			for (int i = random.nextInt(5); i > 0; i--) {
				double share = random.nextBoolean() ? REAL[random.nextInt(REAL.length)] : random.nextDouble() * 1.2;
				pieces.add(new Piece(random.nextInt(2) * 10, share, random.nextInt(5) == 0 ? Integer.MAX_VALUE : random.nextInt(401)));
			}
			int hit = 1 + random.nextInt(100);
			Result ours = rule.apply((double) hit, pieces);
			Original.Outcome theirs = Original.apply(hit, pieces);
			if (theirs == null) {
				endless++;
			} else if (Arrays.equals(ours.wear(), theirs.wear()) && (int) (ours.left() * 25) == theirs.left()) {
				continue;
			} else if (sameButRounding(ours, theirs) || onAnEdge(hit, pieces, ours)) {
				rounding++;
			} else {
				if (differences++ < 5) {
					System.out.println("  DIFF hit=" + hit + " " + pieces + " ours=" + ours.left() * 25 + Arrays.toString(ours.wear())
							+ " original=" + theirs.left() + Arrays.toString(theirs.wear()));
				}
			}
		}
		System.out.println("left out: the original never ends on " + endless + " suits; last-bit rounding decides " + rounding);
		System.out.println("cases=" + CASES + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	/** Whether every number that differs is a whole number within the last bits of a double, cut to the one below. */
	private static boolean sameButRounding(Result ours, Original.Outcome theirs) {
		boolean same = sameWhole(ours.left() * 25, (int) (ours.left() * 25), theirs.left());
		for (int i = 0; i < theirs.wear().length; i++) {
			same &= sameWhole(ours.absorbed()[i], ours.wear()[i], theirs.wear()[i]);
		}
		return same;
	}

	/**
	 * Whether a share changed by one part in 10^12 brings the original to our answer: a sum of exactly 1 or a part
	 * of exactly the limit, which the last bits put on one side or the other.
	 */
	private static boolean onAnEdge(int hit, List<Piece> pieces, Result ours) {
		for (int i = 0; i < pieces.size(); i++) {
			for (double nudge : new double[] {1 - 1e-12, 1 + 1e-12}) {
				List<Piece> nudged = new ArrayList<>(pieces);
				Piece piece = pieces.get(i);
				nudged.set(i, new Piece(piece.priority(), piece.share() * nudge, piece.max()));
				Original.Outcome theirs = Original.apply(hit, nudged);
				if (theirs != null && sameButRounding(ours, theirs)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean sameWhole(double value, int ours, int theirs) {
		return ours == theirs || Math.abs(ours - theirs) == 1 && Math.abs(value - Math.rint(value)) < 1e-9
				&& Math.max(ours, theirs) == (int) Math.rint(value);
	}
}
