import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.charge.ChargeRule.Cue;
import com.goodoldtimes.ee2.charge.ChargeRule.State;
import com.goodoldtimes.ee2.charge.ChargeRule.Step;

/** Our charge rule, and wrong ones planted to show that the comparison catches them. */
class Faults {
	State raise(State state, int max) {
		return ChargeRule.raiseGoal(state, max);
	}

	Step tick(State state, int max) {
		return ChargeRule.tick(state, max);
	}

	Step uncharge(State state, int max) {
		return ChargeRule.uncharge(state, max);
	}

	/** The rule as it is (0), or with the wrong step of that number. */
	static Faults planted(int fault) {
		return switch (fault) {
			case 0 -> new Faults();
			// The level rises on the tenth tick, not on the eleventh.
			case 1 -> new Faults() {
				@Override
				Step tick(State state, int max) {
					Step step = super.tick(state, max);
					return step.state().ticks() == ChargeRule.COUNTED_TICKS ? super.tick(step.state(), max) : step;
				}
			};
			// Uncharging keeps the goal, so the item climbs again.
			case 2 -> new Faults() {
				@Override
				Step uncharge(State state, int max) {
					Step step = super.uncharge(state, max);
					return new Step(new State(step.state().level(), state.goal(), step.state().ticks()), step.cue());
				}
			};
			// Uncharging keeps the ticks counted.
			case 3 -> new Faults() {
				@Override
				Step uncharge(State state, int max) {
					Step step = super.uncharge(state, max);
					return new Step(new State(step.state().level(), step.state().goal(), state.ticks()), step.cue());
				}
			};
			// The goal may go one past the maximum.
			case 4 -> new Faults() {
				@Override
				State raise(State state, int max) {
					return super.raise(state, max + 1);
				}
			};
			// The pitch is that of the charge after the tick, not before it.
			case 5 -> new Faults() {
				@Override
				Step tick(State state, int max) {
					Step step = super.tick(state, max);
					Cue cue = step.cue();
					return cue == null ? step : new Step(step.state(), new Cue(cue.sound(), cue.volume(), 0.5F + ChargeRule.fill(step.state(), max)));
				}
			};
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
	}
}
