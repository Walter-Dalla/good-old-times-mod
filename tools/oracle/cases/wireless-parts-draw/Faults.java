/**
 * Wrong drawings of a wireless part, planted to show that the comparison catches them. Each one is a text of
 * WirelessPartGeometry.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"the plate that is on looks off", "face == 1 && on ? ON : OFF", "face == 9 && on ? ON : OFF"},
			{"the light of the plate stays with the level", "0.8F, 0.8F, 0.6F, 0.6F}", "0.6F, 0.6F, 0.8F, 0.8F}"},
			{"the top of the rod is flat", "ROD_DIP = 0.1;", "ROD_DIP = 0.0;"},
			{"the rod of the jammer is not stretched", "2 / 64.0F, 18 / 32.0F, 26", "2 / 64.0F, 16 / 32.0F, 26"},
			{"the back of the dish is seen from inside", "onRim(BACK_RIM, RIM - i), onRim(BACK_RIM, RIM - i - 1)", "onRim(BACK_RIM, i), onRim(BACK_RIM, i + 1)"},
			{"the pearl of a receiver does not lean", "point.turned(now.angle).leaning(tilt)", "point.turned(now.angle)"},
			{"the pearl turns after it leans", "point.turned(now.angle).leaning(tilt)", "point.leaning(tilt).turned(now.angle)"},
			{"the pearl of a receiver bobs straight up", "0.0F, 0.0F).leaning(tilt)", "0.0F, 0.0F).leaning(0.0)"},
			{"the second number is read from the first's side", "second ? -1.0 : 1.0", "second ? 1.0 : 1.0"},
			{"the part is mirrored", "FaceFrame.RIGHT), at.z()", "FaceFrame.LEFT), at.z()"},
			{"the jammer works while it has signal", "working = !part.on()", "working = part.on()"},
			{"a jammed part glows as one that is on", "part.jammed(), part.on(), part.frequency()", "false, part.on(), part.frequency()"},
			{"the pearl is drawn at 64 blocks too", "distance < NEAR", "distance <= NEAR"},
			{"the jammer has a number", "near && type != PartRule.JAMMER", "near"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
