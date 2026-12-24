import java.util.List;

import com.goodoldtimes.ee2.stone.StoneAreaRule;
import com.goodoldtimes.ee2.stone.StoneAreaRule.Face;
import com.goodoldtimes.ee2.stone.StoneExchangeRule;
import com.goodoldtimes.ee2.stone.StoneExchangeRule.Change;

/** Our rules of the Philosopher's Stone, and wrong ones planted to show that the comparison catches them. */
class Faults {
	List<int[]> offsets(Face face, int mode, int charge) {
		return StoneAreaRule.offsets(face, mode, charge);
	}

	boolean clicksBelow(String block, Face face) {
		return StoneAreaRule.clicksBelow(block, face);
	}

	boolean sameOrigin(String clicked, String block) {
		return StoneExchangeRule.sameOrigin(clicked, block);
	}

	boolean smokes(String block) {
		return StoneExchangeRule.smokes(block);
	}

	Change exchange(String block, boolean sneaking, boolean nether, String above) {
		return StoneExchangeRule.exchange(block, sneaking, nether, above);
	}

	/** The rules as they are (0), or with the wrong one of that number. */
	static Faults planted(int fault) {
		return switch (fault) {
			case 0 -> new Faults();
			// The area goes out of the clicked face, not into it.
			case 1 -> new Faults() {
				@Override
				List<int[]> offsets(Face face, int mode, int charge) {
					return super.offsets(Face.values()[face.ordinal() ^ 1], mode, charge);
				}
			};
			// The same blocks, visited in the opposite order.
			case 2 -> new Faults() {
				@Override
				List<int[]> offsets(Face face, int mode, int charge) {
					return super.offsets(face, mode, charge).reversed();
				}
			};
			// The three sandstones, the saplings and the fern are origins of their own.
			case 3 -> new Faults() {
				@Override
				boolean sameOrigin(String clicked, String block) {
					return clicked.equals(block) || super.sameOrigin("minecraft:dirt", clicked) && super.sameOrigin(clicked, block);
				}
			};
			// Sneaking wins over the Nether.
			case 4 -> new Faults() {
				@Override
				Change exchange(String block, boolean sneaking, boolean nether, String above) {
					return super.exchange(block, sneaking, nether && !sneaking, above);
				}
			};
			// The block below a bush or grass stays.
			case 5 -> new Faults() {
				@Override
				Change exchange(String block, boolean sneaking, boolean nether, String above) {
					Change change = super.exchange(block, sneaking, nether, above);
					return change != null && change.beside() != null && change.beside().y() < 0 ? new Change(change.block(), null) : change;
				}
			};
			// Any face of a snow layer counts for the block below.
			case 6 -> new Faults() {
				@Override
				boolean clicksBelow(String block, Face face) {
					return super.clicksBelow(block, Face.UP);
				}
			};
			// Only a block that changes smokes.
			case 7 -> new Faults() {
				@Override
				boolean smokes(String block) {
					return super.smokes(block) && !block.equals("minecraft:glass");
				}
			};
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
	}
}
