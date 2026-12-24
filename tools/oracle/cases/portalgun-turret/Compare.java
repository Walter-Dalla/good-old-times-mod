import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Beyond;
import com.goodoldtimes.portalgun.rule.TurretRule.Candidate;
import com.goodoldtimes.portalgun.rule.TurretRule.Opening;
import com.goodoldtimes.portalgun.rule.TurretRule.PortalChoice;

/**
 * Lets the original's turret and ours look for a target in random scenes of portals and creatures, and compares the
 * creature taken and the portal it is seen through. Ours is put together from the methods of {@link TurretRule} as
 * {@code TurretEntity} does: the way and the sight through each portal, the choice among them, the nearest seen
 * directly. The blocks between two places and the turret's cone are the scene's, the same for both.
 * {@code --fault <n>} runs one wrong rule; {@code --faults} runs each and exits 0 only when all are caught.
 */
public class Compare {
	private static final int SCENES = 3_000_000;
	private static final int FAULTS = 5;

	public static void main(String[] args) {
		if (args.length == 1 && args[0].equals("--faults")) {
			boolean allCaught = true;
			for (int fault = 1; fault <= FAULTS; fault++) {
				System.out.print("fault " + fault + ": ");
				boolean caught = compare(fault, false) > 0;
				allCaught &= caught;
				if (!caught) {
					System.out.println("  NOT CAUGHT");
				}
			}
			System.exit(allCaught ? 0 : 1);
		}
		System.exit(compare(args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0, true) == 0 ? 0 : 1);
	}

	/** How many scenes differ, or -1 when the scenes do not reach what the rule is about. */
	private static int compare(int fault, boolean show) {
		Faults rule = Faults.planted(fault);
		Random random = new Random(61);
		int differences = 0;
		int through = 0;
		int several = 0;
		int refused = 0;
		for (int n = 0; n < SCENES; n++) {
			Scene scene = Scene.random(random);
			int[] theirs = Original.pick(scene);
			List<List<Beyond>> seen = new ArrayList<>();
			int[] ours = ours(scene, rule, seen);
			long showing = seen.stream().filter(portal -> portal.stream().anyMatch(Beyond::passes)).count();
			through += theirs[0] >= 0 ? 1 : 0;
			several += theirs[0] >= 0 && showing > 1 ? 1 : 0;
			refused += theirs[0] < 0 && showing > 0 ? 1 : 0;
			if (!Arrays.equals(ours, theirs) && differences++ < 5 && show) {
				System.out.println("  DIFF " + scene + " " + seen + "\n    ours     " + Arrays.toString(ours) + "\n    original " + Arrays.toString(theirs));
			}
		}
		System.out.println("cases=" + SCENES + " taken through a portal=" + through + " with several portals showing one=" + several
				+ " lost to the direct one=" + refused + " differences=" + differences);
		return through == 0 || several == 0 || refused == 0 ? -1 : differences;
	}

	/** The numbers of the portal and of the creature, -1 for none, as {@link Original#pick}. */
	private static int[] ours(Scene scene, Faults rule, List<List<Beyond>> seen) {
		Point turret = new Point(scene.x(), scene.y(), scene.z());
		List<Scene.Creature> creatures = scene.creatures();
		List<Candidate> direct = new ArrayList<>();
		for (int i = 0; i < creatures.size(); i++) {
			Scene.Creature creature = creatures.get(i);
			if (creature.seen()) {
				// As the game's distance between two entities, in floats.
				float x = (float) (scene.x() - creature.x());
				float y = (float) (scene.y() - creature.y());
				float z = (float) (scene.z() - creature.z());
				direct.add(new Candidate(i, (float) Math.sqrt(x * x + y * y + z * z)));
			}
		}
		Optional<Candidate> nearest = TurretRule.nearest(direct);
		List<Integer> portals = new ArrayList<>();
		List<List<Integer>> near = new ArrayList<>();
		for (int i = 0; i < scene.portals().size(); i++) {
			Scene.Portal portal = scene.portals().get(i);
			Scene.Portal link = portal.link();
			if (link == null || portal.set() != 2 || link.set() != 2) {
				continue;
			}
			Opening in = new Opening(portal.x(), portal.y(), portal.z(), portal.type());
			Opening out = new Opening(link.x(), link.y(), link.z(), link.type());
			double left = TurretRule.RANGE - distance(turret, in.middle());
			if (left < 0.0 || !portal.seen()) {
				continue;
			}
			List<Integer> found = new ArrayList<>();
			List<Beyond> beyond = new ArrayList<>();
			for (int j = 0; j < creatures.size(); j++) {
				Scene.Creature creature = creatures.get(j);
				double half = Scene.WIDTH / 2.0;
				if (!meets(creature.x() - half, creature.x() + half, link.x(), left) || !meets(creature.y(), creature.y() + creature.height(), link.y(), left)
						|| !meets(creature.z() - half, creature.z() + half, link.z(), left)) {
					continue;
				}
				Point feet = new Point(creature.x(), creature.y(), creature.z());
				found.add(j);
				beyond.add(new Beyond(TurretRule.wayThrough(in, out, turret, feet),
						TurretRule.seenThrough(in, out, turret, scene.y() + TurretRule.EYE_HEIGHT, feet, creature.y() + creature.height())
								&& scene.clear(link.x(), link.y(), link.z(), creature.x(), creature.y() + creature.eye(), creature.z())));
			}
			portals.add(i);
			near.add(found);
			seen.add(beyond);
		}
		Optional<PortalChoice> choice = rule.choose(seen, nearest.map(Candidate::distance).orElse(Double.POSITIVE_INFINITY));
		return choice.map(taken -> new int[] {portals.get(taken.portal()), near.get(taken.portal()).get(taken.creature())})
				.orElseGet(() -> new int[] {-1, nearest.map(Candidate::id).orElse(-1)});
	}

	/** Whether a span meets the cell at {@code cell} grown by {@code left}. */
	private static boolean meets(double from, double to, int cell, double left) {
		return to > cell - left && from < cell + 1 + left;
	}

	private static double distance(Point a, Point b) {
		return Math.sqrt((a.x() - b.x()) * (a.x() - b.x()) + (a.y() - b.y()) * (a.y() - b.y()) + (a.z() - b.z()) * (a.z() - b.z()));
	}
}
