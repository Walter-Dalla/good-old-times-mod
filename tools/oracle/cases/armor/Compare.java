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
	private static final int PROBES = 64;
	/**
	 * Suits of this seed that {@link #onAnEdge} sets apart with the right rule. A rule wrong only on ties would
	 * hide there, so another number fails the case: record it again only after a change of the draws or of this class.
	 */
	private static final int EDGES = 14_365;
	/** Shares the pack's pieces have: electric, rubber boots, packs and points / 25 of common armour. */
	private static final double[] REAL = {0, 0.15, 0.3, 0.4, 0.44, 0.875, 1, 2 / 25.0, 5 / 25.0, 6 / 25.0, 8 / 25.0};

	public static void main(String[] args) {
		int fault = args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0;
		BiFunction<Double, List<Piece>, Result> rule = switch (fault) {
			case 0 -> ArmorRule::apply;
			case 1 -> Faults::limitInPoints;
			case 2 -> Faults::levelsBackwards;
			case 3 -> Faults::sharesNotScaled;
			case 4 -> Faults::limitOneOff;
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
		Random random = new Random(81);
		int differences = 0;
		int endless = 0;
		int edge = 0;
		int onlyLeft = 0;
		for (int n = 0; n < CASES; n++) {
			List<Piece> pieces = new ArrayList<>();
			for (int i = random.nextInt(5); i > 0; i--) {
				double share = random.nextBoolean() ? REAL[random.nextInt(REAL.length)] : random.nextDouble() * 1.2;
				pieces.add(new Piece(random.nextInt(2) * 10, share, random.nextInt(5) == 0 ? Integer.MAX_VALUE : random.nextInt(401)));
			}
			// Half of the hits are whole; the others have a fraction, as the game's have (floats, below 1 too).
			double hit = random.nextBoolean() ? 1 + random.nextInt(100) : random.nextFloat() * 100;
			Result ours = rule.apply(hit, pieces);
			Original.Outcome theirs = Original.apply(hit, pieces);
			if (theirs == null) {
				endless++;
			} else if (same(ours, theirs)) {
				continue;
			} else if (onAnEdge(hit, pieces, ours)) {
				edge++;
			} else {
				if (Arrays.equals(ours.wear(), theirs.wear())) {
					onlyLeft++;
				}
				if (differences++ < 5) {
					System.out.println("  DIFF hit=" + hit + " " + pieces + " ours=" + ours.left() * 25 + Arrays.toString(ours.wear())
							+ " original=" + theirs.left() + Arrays.toString(theirs.wear()));
				}
			}
		}
		System.out.println("set apart: the original never ends on " + endless + " suits; the last bits of a double decide " + edge);
		System.out.println("differences in what is left alone, with equal wear: " + onlyLeft);
		System.out.println("cases=" + CASES + " differences=" + differences);
		if (fault == 0 && edge != EDGES) {
			System.out.println("the last bits decided " + edge + " suits, not the recorded " + EDGES);
			System.exit(1);
		}
		System.exit(differences == 0 ? 0 : 1);
	}

	/** Every wear equal, and the same whole 25ths of a point left: the original keeps no more than those. */
	private static boolean same(Result ours, Original.Outcome theirs) {
		return Arrays.equals(ours.wear(), theirs.wear()) && leaves(ours.left(), theirs.left());
	}

	/**
	 * Undoes the division by 25 that ends our rule, which times 25 alone does not (1715 / 25 x 25 is
	 * 1714.9999999999998): the nearest whole number is read when divided by 25 it gives exactly {@code left}.
	 */
	private static boolean leaves(double left, int whole) {
		double scaled = left * 25;
		double nearest = Math.rint(scaled);
		return (int) (nearest / 25 == left ? nearest : scaled) == whole;
	}

	/**
	 * Whether the last bits decide the original's own answer: with the hit and the shares changed by at most one
	 * part in 10^12 it gives exactly ours. So it goes at a sum of exactly 1, a part of exactly the limit or a whole
	 * number; a suit can stand on two of these edges at once, so the changes are drawn together.
	 */
	private static boolean onAnEdge(double hit, List<Piece> pieces, Result ours) {
		Random random = new Random(12);
		for (int n = 0; n < PROBES; n++) {
			List<Piece> nudged = pieces.stream().map(p -> new Piece(p.priority(), nudge(p.share(), random), p.max())).toList();
			Original.Outcome theirs = Original.apply(nudge(hit, random), nudged);
			if (theirs != null && same(ours, theirs)) {
				return true;
			}
		}
		return false;
	}

	/** Half of the time the value itself: a hit that is exactly a limit has to stay there while a share moves. */
	private static double nudge(double value, Random random) {
		return random.nextBoolean() ? value : value * (1 + (random.nextDouble() * 2 - 1) * 1e-12);
	}
}
