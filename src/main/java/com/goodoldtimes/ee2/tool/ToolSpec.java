package com.goodoldtimes.ee2.tool;

/**
 * The numbers of one matter tool ({@code docs/modpack/equivalent-exchange-2-ferramentas.md}, Números). Pure: no game class.
 *
 * @param matter         what the tool is made of, for the small differences between two tools of a kind
 * @param damage         what a hit deals in all, the player's own 1 included
 * @param attackSpeed    what the tool adds to the attack speed, that of the game's best tool of its kind
 * @param maxCharge      the highest charge level
 * @param speed          the digging speed on the blocks of its kind, without charge
 * @param speedPerCharge what each charge level adds to it
 * @param elsewhere      the digging speed on any other block
 */
public record ToolSpec(Matter matter, int damage, double attackSpeed, int maxCharge, float speed, float speedPerCharge, float elsewhere) {
	/** The two matters. */
	public enum Matter {
		DARK,
		RED
	}

	public boolean red() {
		return matter == Matter.RED;
	}

	/** The digging speed on the blocks of its kind at {@code charge}. */
	public float speedAt(int charge) {
		return speed + speedPerCharge * charge;
	}
}
