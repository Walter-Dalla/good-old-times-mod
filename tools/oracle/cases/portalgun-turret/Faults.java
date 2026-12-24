import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Beyond;
import com.goodoldtimes.portalgun.rule.TurretRule.PortalChoice;

/** Our rule of the creature taken through portals, and wrong ones planted to show that the comparison catches them. */
class Faults {
	Optional<PortalChoice> choose(List<List<Beyond>> portals, double direct) {
		return TurretRule.throughPortals(portals, direct);
	}

	/** The rule as it is (0), or the wrong one of that number. */
	static Faults planted(int fault) {
		return switch (fault) {
			case 0 -> new Faults();
			// The shortest way of all portals, and its own length against the direct one.
			case 1 -> new Faults() {
				@Override
				Optional<PortalChoice> choose(List<List<Beyond>> portals, double direct) {
					PortalChoice best = null;
					double shortest = direct;
					for (int portal = 0; portal < portals.size(); portal++) {
						for (int creature = 0; creature < portals.get(portal).size(); creature++) {
							Beyond beyond = portals.get(portal).get(creature);
							if (beyond.passes() && beyond.length() < shortest) {
								shortest = beyond.length();
								best = new PortalChoice(portal, creature);
							}
						}
					}
					return Optional.ofNullable(best);
				}
			};
			// The chosen creature's own length is what is compared with the direct one.
			case 2 -> new Faults() {
				@Override
				Optional<PortalChoice> choose(List<List<Beyond>> portals, double direct) {
					return super.choose(portals, Double.POSITIVE_INFINITY)
							.filter(choice -> portals.get(choice.portal()).get(choice.creature()).length() < direct);
				}
			};
			// The first portal that shows a creature keeps the choice.
			case 3 -> new Faults() {
				@Override
				Optional<PortalChoice> choose(List<List<Beyond>> portals, double direct) {
					if (super.choose(portals, direct).isEmpty()) {
						return Optional.empty();
					}
					for (int portal = 0; portal < portals.size(); portal++) {
						int at = portal;
						Optional<PortalChoice> only = super.choose(List.of(portals.get(portal)), Double.POSITIVE_INFINITY);
						if (only.isPresent()) {
							return only.map(choice -> new PortalChoice(at, choice.creature()));
						}
					}
					return Optional.empty();
				}
			};
			// A creature the turret does not see counts as the last one too.
			case 4 -> new Faults() {
				@Override
				Optional<PortalChoice> choose(List<List<Beyond>> portals, double direct) {
					List<Beyond> all = new ArrayList<>();
					portals.forEach(all::addAll);
					return super.choose(portals, Double.POSITIVE_INFINITY).filter(choice -> all.getLast().length() < direct);
				}
			};
			// Of two ways equally long the second is taken.
			case 5 -> new Faults() {
				@Override
				Optional<PortalChoice> choose(List<List<Beyond>> portals, double direct) {
					return super.choose(portals, direct).map(choice -> {
						List<Beyond> creatures = portals.get(choice.portal());
						int last = choice.creature();
						for (int creature = last + 1; creature < creatures.size(); creature++) {
							if (creatures.get(creature).passes() && creatures.get(creature).length() == creatures.get(last).length()) {
								last = creature;
							}
						}
						return new PortalChoice(choice.portal(), last);
					});
				}
			};
			default -> throw new IllegalArgumentException("no fault " + fault);
		};
	}
}
