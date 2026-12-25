package com.goodoldtimes.ee2.area;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

import com.goodoldtimes.ee2.area.AreaAction.Gate;
import com.goodoldtimes.ee2.area.AreaAction.Kind;
import com.goodoldtimes.ee2.area.AreaAction.Target;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.area.Shape.Look;

/**
 * The areas of the matter tools and of the catalysts, and the fuel they take
 * ({@code docs/modpack/equivalent-exchange-2-areas.md}). The walk never stops for lack of fuel: a later cell may be free,
 * or paid by another purchase. Pure: no game class.
 */
public final class AreaRule {
	private static final String BEDROCK = "minecraft:bedrock";
	private static final String GRAVEL = "minecraft:gravel";
	/** The longest time to break of what a catalyst takes. */
	private static final float CATALYST_HARDNESS = 10.0F;

	private AreaRule() {
	}

	/** The cells of the world. */
	public interface Site {
		/** What is at {@code cell} now. */
		Target read(Cell cell);

		/** Acts on {@code cell}, just read; false when nothing could be done, which then costs nothing. */
		boolean act(Cell cell);
	}

	/** A cell acted on, and the fuel after it. */
	public record Step(Cell cell, int balance) {
	}

	/**
	 * What a use did.
	 *
	 * @param steps     the cells acted on, in order
	 * @param purchases at which visits a purchase was made, counting every cell visited from 0
	 * @param balance   the fuel left, negative for a debt
	 */
	public record Outcome(List<Step> steps, List<Integer> purchases, int balance) {
	}

	/**
	 * Runs {@code action}.
	 *
	 * @param balance  the fuel of the item, in units
	 * @param purchase buys one reagent and returns its units, 0 when there is none to buy
	 */
	public static Outcome run(AreaAction action, Site site, int balance, IntSupplier purchase) {
		Walk walk = new Walk(action, site, purchase, balance);
		action.visits().walk(walk);
		return new Outcome(List.copyOf(walk.steps), List.copyOf(walk.purchases), walk.balance);
	}

	private static final class Walk implements Shape.Visitor {
		private final AreaAction action;
		private final Site site;
		private final IntSupplier purchase;
		private final List<Step> steps = new ArrayList<>();
		private final List<Integer> purchases = new ArrayList<>();
		private int visit = -1;
		/** The original keeps the fuel in 16 bits, so a debt past the lowest number comes out as the greatest fuel. */
		private short balance;
		/** The block at which the walk to the present cell began. */
		private Target start;

		Walk(AreaAction action, Site site, IntSupplier purchase, int balance) {
			this.action = action;
			this.site = site;
			this.purchase = purchase;
			this.balance = (short) balance;
		}

		@Override
		public boolean visit(Cell cell, Cell from) {
			visit++;
			action.before().accept(cell);
			if (action.buysBeforeFilter() && !fuelled()) {
				return false;
			}
			Target target = site.read(cell);
			if (cell == from) {
				start = target;
			}
			if (target.locked() || !action.filter().test(target, start)) {
				return false;
			}
			boolean open = switch (action.gate()) {
				case FUEL -> fuelled();
				case NO_FUEL -> balance < 1;
				case ANY -> true;
			};
			if (!open || !site.act(cell)) {
				return false;
			}
			balance = (short) (balance - action.charge().applyAsInt(target));
			steps.add(new Step(cell, balance));
			return true;
		}

		/** Whether there is a unit of fuel, after one purchase if there was none. One may not be enough to end a debt. */
		private boolean fuelled() {
			if (balance < 1) {
				buy();
			}
			return balance > 0;
		}

		private void buy() {
			int units = purchase.getAsInt();
			if (units > 0) {
				purchases.add(visit);
				balance = (short) (balance + units);
			}
		}
	}

	/** Which blocks a tool breaks by area. None breaks bedrock or a block with a block entity. */
	public enum Tool {
		PICKAXE(true, false, true),
		HAMMER(true, false, true),
		SHOVEL(false, true, false),
		MORNING_STAR(true, true, false);

		private final boolean picks;
		private final boolean digs;
		private final boolean cubesOnly;

		Tool(boolean picks, boolean digs, boolean cubesOnly) {
			this.picks = picks;
			this.digs = digs;
			this.cubesOnly = cubesOnly;
		}

		boolean takes(Target target) {
			return !target.blockEntity() && !target.block().equals(BEDROCK) && (!cubesOnly || target.cube())
					&& (picks && target.is(Kind.PICKAXE) || digs && target.is(Kind.SHOVEL));
		}
	}

	/** One of the mining modes, around the block a player broke: {@link Shape#around}, tall, wide or deep. Free. */
	public static AreaAction mining(Tool tool, Shape shape) {
		return new AreaAction(shape, (target, start) -> tool.takes(target), Gate.ANY, target -> 0, false);
	}

	/** The vein of the ore clicked with a pickaxe or a morning star; nothing when it is not an ore. Free. */
	public static AreaAction oreVein(Cell clicked) {
		return veins(Shape.vein(clicked));
	}

	/** The pickaxe in the air: the veins of every ore up to two cells from the head. Free. */
	public static AreaAction oreVeins(Cell head) {
		return veins(Shape.veins(Shape.cube(head, 2)));
	}

	private static AreaAction veins(Shape veins) {
		return new AreaAction(veins, vein(start -> start.is(Kind.ORE)), Gate.ANY, target -> 0, false);
	}

	/** The vein of the gravel clicked with a shovel or a morning star. */
	public static AreaAction gravelVein(Cell clicked) {
		return new AreaAction(Shape.vein(clicked), vein(start -> start.block().equals(GRAVEL)), Gate.FUEL, target -> 1, false);
	}

	/** A vein links the blocks equal to its first one, whatever their state; {@code begins} says which that may be. */
	private static BiPredicate<Target, Target> vein(Predicate<Target> begins) {
		return (target, start) -> begins.test(start) && target.block().equals(start.block());
	}

	/** The shovel's square: it asks for a unit of fuel at each block and never spends it. */
	public static AreaAction plane(Tool tool, Cell clicked, Face face, int charge) {
		return new AreaAction(Shape.plane(clicked, face, charge), (target, start) -> tool.takes(target), Gate.FUEL, target -> 0, false);
	}

	public static AreaAction hammer(Tool tool, Cell clicked, Face face, int charge) {
		return new AreaAction(Shape.hammer(clicked, face, charge), (target, start) -> tool.takes(target), Gate.FUEL, target -> 1, false);
	}

	/** Logs and leaves around the block clicked or the head. Leaves also ask for a unit of fuel, but do not spend it. */
	public static AreaAction axe(Cell origin, int charge) {
		return new AreaAction(Shape.axe(origin, charge), (target, start) -> target.is(Kind.LOG) || target.is(Kind.LEAVES), Gate.FUEL,
				target -> target.is(Kind.LEAVES) ? 0 : 1, false);
	}

	/** The shears in the air, around the head, and the katar's on a click, around the block. */
	public static AreaAction shears(Cell centre, int charge) {
		return new AreaAction(Shape.shears(centre, charge), (target, start) -> target.is(Kind.SHEARED), Gate.FUEL, target -> 1, false);
	}

	/** The shears on a click: they work only without fuel, never buy any, and leave a debt of a unit for each block. */
	public static AreaAction shearsClick(Cell clicked, int charge) {
		return new AreaAction(Shape.shears(clicked, charge), (target, start) -> target.is(Kind.SHEARED), Gate.NO_FUEL, target -> 1, false);
	}

	/** The destruction catalyst and the catalytic lens on a block. */
	public static AreaAction catalyst(Cell clicked, Face face, int charge) {
		return catalyst(Shape.tunnel(clicked, face, charge));
	}

	/** The same through the air. */
	public static AreaAction catalyst(Cell head, Look look, int charge) {
		return catalyst(Shape.tunnel(head, look, charge));
	}

	private static AreaAction catalyst(Shape tunnel) {
		return new AreaAction(tunnel, (target, start) -> !target.air()
				&& (target.flowingLava() || target.hardness() >= 0.0F && target.hardness() <= CATALYST_HARDNESS), Gate.FUEL, target -> 1, true);
	}
}
