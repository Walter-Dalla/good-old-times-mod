package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TubeRouterTest {
	private record Pair(int a, int b) {
	}

	/** The rows of the table of classes in docs/modpack/redpower-2-tubos.md. */
	@Test
	void compatibilityFollowsTheTable() {
		Set<Pair> joined = new HashSet<>();
		joined.add(new Pair(0, 17));
		joined.add(new Pair(17, 18));
		for (int colour = 1; colour <= 16; colour++) {
			joined.add(new Pair(0, colour));
			joined.add(new Pair(colour, 17));
			joined.add(new Pair(17, 18 + colour));
			joined.add(new Pair(18, 18 + colour));
		}
		for (int a = 0; a <= 34; a++) {
			for (int b = 0; b <= 34; b++) {
				boolean expected = a == b || joined.contains(new Pair(a, b)) || joined.contains(new Pair(b, a));
				assertEquals(expected, TubeRouter.compatible(a, b), a + " with " + b);
			}
		}
	}
}
