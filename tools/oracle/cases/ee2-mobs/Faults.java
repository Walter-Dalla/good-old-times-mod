import com.goodoldtimes.ee2.stone.MobTransmuteRule;
import com.goodoldtimes.ee2.stone.MobTransmuteRule.Outcome;

/** Our rule of what a mob becomes, and wrong ones planted to show that the comparison catches them. */
class Faults {
	Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
		return MobTransmuteRule.pick(mob, nether, roll, extraRoll);
	}

	/** The rule as it is (0), or the wrong one of that number. */
	static Faults planted(int fault) {
		return switch (fault) {
			case 0 -> new Faults();
			// Each row takes the first roll of the next one.
			case 1 -> new Faults() {
				@Override
				Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
					return super.pick(mob, nether, Math.max(roll - 1, 0), extraRoll);
				}
			};
			// The Nether has no table of its own.
			case 2 -> new Faults() {
				@Override
				Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
					return super.pick(mob, false, roll, extraRoll);
				}
			};
			// The iron golem costs what any other mob does.
			case 3 -> new Faults() {
				@Override
				Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
					Outcome outcome = super.pick(mob, nether, roll, extraRoll);
					return outcome == null ? null : new Outcome(outcome.mob(), outcome.detail(), 1);
				}
			};
			// A mooshroom is no cow.
			case 4 -> new Faults() {
				@Override
				Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
					return super.pick(mob.equals("minecraft:mooshroom") && roll < 94 ? "minecraft:ocelot" : mob, nether, roll, extraRoll);
				}
			};
			// A magma cube is always born small.
			case 5 -> new Faults() {
				@Override
				Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
					return super.pick(mob, nether, roll, nether ? 0 : extraRoll);
				}
			};
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
	}
}
