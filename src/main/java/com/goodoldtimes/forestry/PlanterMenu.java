package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.cultivation.PlanterKind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of a planter, at the original's places: the groups its {@link PlanterKind#layout}
 * shows, where the player puts and takes anything. A group left out still exists in the machine.
 */
public final class PlanterMenu extends FactoryMenu {
	/** Slots of each group: soil, germlings, waste. */
	private static final int GROUP = 4;
	private static final Layout ALL = group(group(group(new Layout(0, 0), 19), 71), 123);
	private static final Layout SOIL_GERMLINGS = group(group(new Layout(0, 0), 34), 107);
	private static final Layout SOIL_WASTE = group(group(new Layout(0, 0), 34).skip(GROUP), 107);

	private final PlanterKind kind;

	private PlanterMenu(int containerId, Inventory inventory, PlanterBlockEntity planter) {
		super(ForestryPlanters.MENU, containerId, inventory, layout(planter.kind()), planter);
		this.kind = planter.kind();
	}

	private PlanterMenu(int containerId, Inventory inventory, PlanterKind kind) {
		super(ForestryPlanters.MENU, containerId, inventory, layout(kind));
		this.kind = kind;
	}

	/** Server side: the menu over a placed planter. */
	public static PlanterMenu server(int containerId, Inventory inventory, PlanterBlockEntity planter) {
		return new PlanterMenu(containerId, inventory, planter);
	}

	/** Client side: built by the menu type, for the planter at {@code pos}. */
	public static PlanterMenu client(int containerId, Inventory inventory, BlockPos pos) {
		// the block is gone only when it was broken while the screen opened; the server closes it at once
		PlanterKind kind = inventory.player.level().getBlockState(pos).getBlock() instanceof PlanterBlock planter ? planter.kind()
				: PlanterKind.ARBORETUM;
		return new PlanterMenu(containerId, inventory, kind);
	}

	/** Which of the seven planters is open. */
	public PlanterKind kind() {
		return kind;
	}

	private static Layout layout(PlanterKind kind) {
		return switch (kind.layout()) {
			case ALL -> ALL;
			case SOIL_GERMLINGS -> SOIL_GERMLINGS;
			case SOIL_WASTE -> SOIL_WASTE;
		};
	}

	/** Four slots, two by two, down the first column and then down the second. */
	private static Layout group(Layout layout, int x) {
		return layout.input(x, 35).input(x, 53).input(x + 18, 35).input(x + 18, 53);
	}
}
