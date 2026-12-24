/**
 * Wrong ethers, planted to show that the comparison catches them. Each one is a text of
 * Ether.java and the wrong text put in its place; tools/oracle/run.sh compiles a copy of the rule with it.
 * Usage: Faults count | Faults (what|old|new) <number, from 1>
 */
class Faults {
	private static final String[][] FAULTS = {
			{"unloaded treated as removed: the emitters of a chunk that went out are dropped when it comes back", " && !check.isThere(f.number, node)", ""},
			{"receivers are told from the lowest place up", ".reversed()", ""},
			{"the last change queued runs first", "f.queued.removeFirst()", "f.queued.removeLast()"},
			{"an emitter that is off keeps its frequency on", "f.emitters.containsValue(true)", "!f.emitters.isEmpty()"},
			{"a new receiver is not told the present state", "receiverListener.onReceiver(node, f.on);", ""},
			{"every change made with the frequency on tells the receivers again", "if (on != f.on) {", "if (on != f.on || on) {"},
			{"a device that is tuned again stays on the frequency it leaves", "leave(mobiles.put(key, mobile));", "mobiles.put(key, mobile);"},
	};

	public static void main(String[] args) {
		if (args[0].equals("count")) {
			System.out.println(FAULTS.length);
		} else {
			System.out.println(FAULTS[Integer.parseInt(args[1]) - 1][java.util.List.of("what", "old", "new").indexOf(args[0])]);
		}
	}
}
