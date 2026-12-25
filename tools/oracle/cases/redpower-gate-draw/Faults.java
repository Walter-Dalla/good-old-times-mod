/**
 * Wrong drawings of a gate, planted to show that the comparison catches them. Each one is a text of
 * GateGeometry.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the sides of the plate show the tile of its top", "faces & ~TOP, 0, AS_IT_IS", "faces & ~TOP, tile, AS_IT_IS"},
			{"the ends of the raised wire do not trade on the ceiling", "boolean ceiling = face == 1;", "boolean ceiling = false;"},
			{"the top of the plate has its picture as a block has", "double v = face > 1 ? at.v() : 1 - at.x();", "double v = face > 1 ? at.v() : at.x();"},
			{"the stick of the lever has the light of the top", "LEVER_LIGHT = LIGHT[5]", "LEVER_LIGHT = LIGHT[1]"},
			{"the tip of a torch is cut from the middle of the picture", "TORCH_TOP = 030", "TORCH_TOP = 0"},
			{"the item in a slot is turned as the original numbered it", "SLOT(3)", "SLOT(0)"},
			{"the item in another player's hand is turned as in a slot", "THIRD_PERSON(1)", "THIRD_PERSON(3)"},
			{"the item in the player's hand is turned as in a slot", "ELSEWHERE(0)", "ELSEWHERE(3)"},
			{"a dark lever leans to the back", "lit ? -GateParts.LEVER_LEAN : GateParts.LEVER_LEAN", "lit ? GateParts.LEVER_LEAN : -GateParts.LEVER_LEAN"},
			{"the two nets of a cell trade colours", "first ? backFront : rightLeft", "first ? rightLeft : backFront"},
			{"the transceiver shows the wrong side's channels", "look.fed(first ? 1 : 0)", "look.fed(first ? 0 : 1)"},
			{"the arrows of the transceiver do not follow its face", "ARROWS >> face * 4 + rotation", "ARROWS >> rotation"},
			{"the pointer turns the other way", "double angle = turns * 2 * Math.PI;", "double angle = -turns * 2 * Math.PI;"},
			{"the raised wire goes on in a cell turned across", "&& (rotation - itsRotation) % 2 == 0", ""},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
