package com.goodoldtimes.ee2.element;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.goodoldtimes.ee2.FuelPayer.Slot;

/**
 * The last way to pay for the lava a shot leaves ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Projéteis): two
 * of coal, of the kind that the x of the block picks, because the original passes that x where the kind is asked for. Pure.
 */
public final class LavaPriceRule {
	private static final String COAL = "minecraft:coal";
	private static final String CHARCOAL = "minecraft:charcoal";
	private static final int PRICE = 2;

	private LavaPriceRule() {
	}

	/** The inventory after paying for lava at {@code x}, slot by slot, or empty when nothing there pays it. */
	public static Optional<List<Slot>> payCoal(List<Slot> inventory, int x) {
		List<String> kinds = switch (x) {
			case 0 -> List.of(COAL);
			case 1 -> List.of(CHARCOAL);
			case -1 -> List.of(COAL, CHARCOAL);
			default -> List.of();
		};
		int left = PRICE;
		List<Slot> after = new ArrayList<>(inventory);
		for (int at = 0; at < inventory.size() && left > 0; at++) {
			Slot slot = inventory.get(at);
			if (kinds.contains(slot.id())) {
				int taken = Math.min(left, slot.count());
				left -= taken;
				after.set(at, taken == slot.count() ? Slot.EMPTY : new Slot(slot.id(), slot.count() - taken, slot.points()));
			}
		}
		return left > 0 ? Optional.empty() : Optional.of(List.copyOf(after));
	}
}
