import com.goodoldtimes.forestry.storage.BackpackRule;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.BackpackRule.Pack;
import com.goodoldtimes.forestry.storage.BackpackRule.Slots;
import com.goodoldtimes.forestry.storage.BackpackRule.Stack;
import com.goodoldtimes.forestry.storage.ResupplyRule;
import java.util.List;
import java.util.function.Predicate;

/** The rules under comparison, and wrong ones planted to show that the comparison catches them. */
class Faults {
	/** Our rules as they are. */
	static class Rules {
		int pickUp(Stack picked, Slots player, List<Pack> packs, boolean screenOpen) {
			return BackpackRule.pickUp(picked, player, packs, screenOpen);
		}

		void exchange(Mode mode, Slots backpack, Predicate<String> accepts, Slots chest) {
			BackpackRule.exchange(mode, backpack, accepts, chest);
		}

		boolean serves(boolean vanillaChest, int slots, boolean forestryMachine, boolean apiaristPair) {
			return BackpackRule.serves(vanillaChest, slots, forestryMachine, apiaristPair);
		}

		int tick(int counter, Slots player, Pack pack) {
			return ResupplyRule.tick(counter, player, pack);
		}
	}

	private Faults() {
	}

	static Rules planted(int fault) {
		return switch (fault) {
			case 0 -> new Rules();
			// A locked backpack does not empty into a chest.
			case 1 -> new Rules() {
				@Override
				void exchange(Mode mode, Slots backpack, Predicate<String> accepts, Slots chest) {
					if (mode != Mode.LOCKED) {
						super.exchange(mode, backpack, accepts, chest);
					}
				}
			};
			// In a chest every equal stack is filled before an empty slot.
			case 2 -> new Rules() {
				@Override
				void exchange(Mode mode, Slots backpack, Predicate<String> accepts, Slots chest) {
					if (mode == Mode.RECEIVE) {
						super.exchange(mode, backpack, accepts, chest);
						return;
					}
					for (int slot = 0; slot < backpack.size(); slot++) {
						Stack stack = backpack.get(slot);
						if (stack != null) {
							int left = BackpackRule.store(stack, chest);
							backpack.set(slot, left == 0 ? null : new Stack(stack.item(), left, stack.max()));
						}
					}
				}
			};
			// A locked backpack collects.
			case 3 -> new Rules() {
				@Override
				int pickUp(Stack picked, Slots player, List<Pack> packs, boolean screenOpen) {
					return super.pickUp(picked, player,
							packs.stream().map(p -> new Pack(Mode.NORMAL, p.accepts(), p.contents())).toList(), screenOpen);
				}
			};
			// The last backpack is served first.
			case 4 -> new Rules() {
				@Override
				int pickUp(Stack picked, Slots player, List<Pack> packs, boolean screenOpen) {
					return super.pickUp(picked, player, packs.reversed(), screenOpen);
				}
			};
			// The resupply starts one call early.
			case 5 -> new Rules() {
				@Override
				int tick(int counter, Slots player, Pack pack) {
					return super.tick(counter == ResupplyRule.READY - 1 ? ResupplyRule.READY : counter, player, pack);
				}
			};
			// The counter starts again after a resupply.
			case 6 -> new Rules() {
				@Override
				int tick(int counter, Slots player, Pack pack) {
					int next = super.tick(counter, player, pack);
					return counter == ResupplyRule.READY ? ResupplyRule.START : next;
				}
			};
			// An inventory of 26 slots is enough.
			case 7 -> new Rules() {
				@Override
				boolean serves(boolean vanillaChest, int slots, boolean forestryMachine, boolean apiaristPair) {
					return super.serves(vanillaChest, slots == 26 ? 27 : slots, forestryMachine, apiaristPair);
				}
			};
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
	}
}
