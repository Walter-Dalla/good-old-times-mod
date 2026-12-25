import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.AttractRule.Params;
import com.goodoldtimes.ee2.storage.AttractRule.Piece;
import com.goodoldtimes.ee2.storage.AttractRule.Vec;
import com.goodoldtimes.ee2.storage.CondenseRule;
import com.goodoldtimes.ee2.storage.CondenseRule.Product;
import com.goodoldtimes.ee2.storage.CondenseRule.Step;
import com.goodoldtimes.ee2.storage.RepairRule;
import com.goodoldtimes.ee2.storage.StorageEffects;
import com.goodoldtimes.ee2.storage.StorageEffects.Slot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The rules under comparison, and wrong ones planted to show that the comparison catches them. */
class Faults {
	static final int COUNT = 13;

	/** Our rules as they are. */
	static class Rules {
		StorageEffects effects(List<Slot> slots) {
			return StorageEffects.of(slots, slots.size());
		}

		RepairRule repair() {
			return new RepairRule();
		}

		List<Integer> repaired(List<Slot> slots) {
			return RepairRule.repaired(slots, slots.size());
		}

		Step step(List<Slot> slots, int first, int working, long stored, List<Product> chain) {
			return CondenseRule.step(slots, first, working, stored, slots.size(), chain);
		}

		Vec pull(Params params, double dx, double dy, double dz) {
			return params.pull(dx, dy, dz);
		}

		int lootBallPulls(Params params) {
			return params.lootBallPulls();
		}

		boolean grabs(Params params, double dx, double dy, double dz, double half) {
			return params.grabs(dx, dy, dz, half, half);
		}

		int fit(List<Slot> slots, Piece piece) {
			return AttractRule.fit(slots, piece, slots.size());
		}
	}

	private Faults() {
	}

	static Rules planted(int fault) {
		return switch (fault) {
			case 0 -> new Rules();
			// The first gem or ring keeps the EMC.
			case 1 -> new Rules() {
				@Override
				StorageEffects effects(List<Slot> slots) {
					StorageEffects e = super.effects(slots);
					int first = e.active().stream().filter(i -> !slots.get(i).id().equals(StorageEffects.BLACK_HOLE_BAND)).findFirst().orElse(-1);
					return new StorageEffects(e.repair(), e.condense(), e.attract(), first, e.active());
				}
			};
			// The first repair comes on the 20th tick.
			case 2 -> new Rules() {
				@Override
				RepairRule repair() {
					RepairRule rule = super.repair();
					rule.tick(true);
					return rule;
				}
			};
			// The chargeable items are repaired too.
			case 3 -> new Rules() {
				@Override
				List<Integer> repaired(List<Slot> slots) {
					return super.repaired(slots.stream()
							.map(s -> new Slot(s.id(), s.mergeKey(), s.count(), s.value(), s.damage(), s.maxDamage(), false)).toList());
				}
			};
			// The cheapest product is tried first.
			case 4 -> new Rules() {
				@Override
				Step step(List<Slot> slots, int first, int working, long stored, List<Product> chain) {
					return super.step(slots, first, working, stored, chain.reversed());
				}
			};
			// A product that is not finished in the step gives way to a cheaper one.
			case 5 -> new Rules() {
				@Override
				Step step(List<Slot> slots, int first, int working, long stored, List<Product> chain) {
					Step step = super.step(slots, first, working, stored, chain);
					return step.product() != null || chain.size() == 1 ? step : step(slots, first, working, stored, chain.subList(1, chain.size()));
				}
			};
			// A product joins a stack of the same item that is not equal to it.
			case 6 -> new Rules() {
				@Override
				Step step(List<Slot> slots, int first, int working, long stored, List<Product> chain) {
					return super.step(slots.stream()
							.map(s -> new Slot(s.id(), s.id(), s.count(), s.value(), s.damage(), s.maxDamage(), s.excluded())).toList(),
							first, working, stored, chain);
				}
			};
			// The pull is worked out with a double.
			case 7 -> new Rules() {
				@Override
				Vec pull(Params params, double dx, double dy, double dz) {
					Vec pull = super.pull(params, dx, dy, dz);
					double exact = 0.02 / 0.02F;
					return pull == null ? null : new Vec(pull.x() * exact, pull.y() * exact, pull.z() * exact);
				}
			};
			// A chest pulls a loot ball once.
			case 8 -> new Rules() {
				@Override
				int lootBallPulls(Params params) {
					return 1;
				}
			};
			// An item is grabbed only with its centre in the grab box.
			case 9 -> new Rules() {
				@Override
				boolean grabs(Params params, double dx, double dy, double dz, double half) {
					return super.grabs(params, dx, dy, dz, 0);
				}
			};
			// A stack with room is filled before an empty slot.
			case 10 -> new Rules() {
				@Override
				int fit(List<Slot> slots, Piece piece) {
					for (int i = 0; i < slots.size(); i++) {
						if (!slots.get(i).isEmpty() && super.fit(slots.subList(i, i + 1), piece) == 0) {
							return i;
						}
					}
					return super.fit(slots, piece);
				}
			};
			// A stack goes in where only a part of it has room.
			case 11 -> new Rules() {
				@Override
				int fit(List<Slot> slots, Piece piece) {
					return super.fit(slots, new Piece(piece.mergeKey(), 1, piece.maxCount()));
				}
			};
			// The bag's grab box is the chest's.
			case 12 -> new Rules() {
				@Override
				boolean grabs(Params params, double dx, double dy, double dz, double half) {
					return super.grabs(AttractRule.CHEST, dx, dy, dz, half);
				}
			};
			// The target of the condenser is left out of the sum.
			case 13 -> new Rules() {
				@Override
				Step step(List<Slot> slots, int first, int working, long stored, List<Product> chain) {
					List<Slot> without = new ArrayList<>(slots);
					Collections.fill(without.subList(0, first), Slot.EMPTY);
					return super.step(without, first, working, stored, chain);
				}
			};
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
	}
}
