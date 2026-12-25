import java.util.List;

/**
 * Wrong rules of the wires, each one a change of a text that is once in SignalEngine.java, planted to show that the
 * comparison catches them. Usage: java Faults.java count | (what | old | new) number.
 */
final class Faults {
	private record Fault(String what, String old, String planted) {
	}

	private static final List<Fault> FAULTS = List.of(
			// With both strengths kept in the one value a wire holds, they would take turns for ever: here the colour is lost.
			new Fault("an insulated wire's colour is another strength than the one it shows",
					"lanes = kind.lanes(kind == WireKind.INSULATED ? wire.connectClass(0) - WireClass.INSULATED : -1);",
					"lanes = kind == WireKind.INSULATED ? new int[] {1} : kind.lanes(-1);"),
			new Fault("the step from cable to insulated wire costs nothing", "reader.value = strength - 1;", """
					reader.value = strand.spot.wire.kind() == WireKind.CABLE && reader.spot.wire.kind() == WireKind.INSULATED
							? strength : strength - 1;"""),
			new Fault("dust counts as 255", "if (level > DUST) {", "if (level > 0) {"),
			new Fault("a corner is joined through a closed cell", "boolean reads = world.cornerOpen(beside.cell, face, towards);",
					"boolean reads = true;"),
			new Fault("a corner closed from one end is closed from both", "boolean reads = world.cornerOpen(beside.cell, face, towards);",
					"boolean reads = world.cornerOpen(beside.cell, face, towards)\n"
							+ "&& world.cornerOpen(beside.cell, met / 4, WireMask.towards(met));"),
			new Fault("dust that only the wire lights is left lit", "if (heldOnlyByDust(network)) {", "if (network.isEmpty()) {"),
			new Fault("the colour of a machine counts as redstone", "powers(meeting.spot.node, there, strand.channels & REDSTONE)",
					"powers(meeting.spot.node, there, strand.channels)"),
			new Fault("a cable is told of a cable that does not see it", "return meeting.feeds && !meeting.reads && !spot.wire.kind().tellsAround();",
					"return false;"),
			new Fault("a notice makes the wires beside look too", "boolean alone = look == Look.NOTICED && here.wire != null;", "boolean alone = false;"),
			new Fault("a cable takes the weaker feed at once", "strand.value = look == Look.NOTICED ? 0 : strand.before;", "strand.value = strand.value;"));

	private Faults() {
	}

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.size());
			return;
		}
		Fault fault = FAULTS.get(Integer.parseInt(args[1]) - 1);
		System.out.println(switch (args[0]) {
			case "what" -> fault.what;
			case "old" -> fault.old;
			default -> fault.planted;
		});
	}
}
