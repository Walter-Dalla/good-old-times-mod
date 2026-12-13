package com.goodoldtimes.ic2.item;

/**
 * How much EU moves into or out of an electric item ({@code docs/modpack/industrialcraft-2-itens.md}
 * § Regra de carga). Pure arithmetic on the charge held: the caller checks that the stack is a
 * single electric item and writes the new charge.
 */
public final class ElectricRule {
	private ElectricRule() {
	}

	/**
	 * EU that enters an item holding {@code held}: nothing for a negative amount or when the
	 * item's tier is above {@code sourceTier}; otherwise the amount cut to the transfer limit
	 * (unless {@code ignoreLimit}) and then to the room left.
	 */
	public static int charge(int held, ElectricSpec spec, int amount, int sourceTier, boolean ignoreLimit) {
		if (!moves(spec, amount, sourceTier)) {
			return 0;
		}
		return Math.max(0, Math.min(limited(spec, amount, ignoreLimit), spec.maxCharge() - held));
	}

	/**
	 * EU that leaves an item holding {@code held}: the same refusals and limit as
	 * {@link #charge}, then cut to the charge held.
	 */
	public static int discharge(int held, ElectricSpec spec, int amount, int sourceTier, boolean ignoreLimit) {
		if (!moves(spec, amount, sourceTier)) {
			return 0;
		}
		return Math.max(0, Math.min(limited(spec, amount, ignoreLimit), held));
	}

	private static boolean moves(ElectricSpec spec, int amount, int sourceTier) {
		return amount >= 0 && spec.tier() <= sourceTier;
	}

	private static int limited(ElectricSpec spec, int amount, boolean ignoreLimit) {
		return ignoreLimit ? amount : Math.min(amount, spec.transferLimit());
	}
}
