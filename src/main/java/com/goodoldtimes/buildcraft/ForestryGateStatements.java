package com.goodoldtimes.buildcraft;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.gate.ForestryStatements;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.BioGeneratorBlockEntity;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.CarpenterBlockEntity;
import com.goodoldtimes.forestry.CentrifugeBlockEntity;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
import com.goodoldtimes.forestry.FermenterBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.MoistenerBlockEntity;
import com.goodoldtimes.forestry.PlanterBlockEntity;
import com.goodoldtimes.forestry.RainTankBlockEntity;
import com.goodoldtimes.forestry.SqueezerBlockEntity;
import com.goodoldtimes.forestry.StillBlockEntity;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.goodoldtimes.forestry.cultivation.PlanterRule;
import com.goodoldtimes.forestry.energy.PeatEngineRule;
import com.goodoldtimes.forestry.factory.BottlerRule;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.LiquidContainers;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.forestry.factory.RainTankRule;
import com.goodoldtimes.forestry.factory.StillRule;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The game side of the Forestry gate triggers ({@link ForestryStatements}): how each is read on a
 * block beside the pipe, and the provider that offers them beside Forestry's machines
 * ({@code docs/modpack/buildcraft-portoes.md}). Forestry knows nothing of the gates: this reads its
 * block entities through their getters. Registered once from {@link BuildCraft#register()}.
 */
public final class ForestryGateStatements {
	private static final GateStatements.NeighbourProvider PROVIDER = new GateStatements.NeighbourProvider() {
		@Override
		public List<Statements.Trigger> triggers(GateStatements.Neighbour neighbour) {
			return offered(neighbour.entity());
		}
	};
	/** A stack the original counts in the stash and in the planters, whatever the item. */
	private static final int STACK = 64;

	private static boolean registered;

	private ForestryGateStatements() {
	}

	/** Registers the triggers, their readings and the provider; a second call does nothing. */
	static synchronized void register() {
		if (registered) {
			return;
		}
		registered = true;
		ForestryStatements.register();
		low(ForestryStatements.LOW_FUEL_25, ForestryStatements.LOW_FUEL_10, ForestryGateStatements::fuel);
		low(ForestryStatements.LOW_RESOURCE_25, ForestryStatements.LOW_RESOURCE_10, ForestryGateStatements::resource);
		low(ForestryStatements.LOW_SOIL_25, ForestryStatements.LOW_SOIL_10,
				entity -> entity instanceof PlanterBlockEntity planter ? soil(planter) : null);
		low(ForestryStatements.LOW_GERMLINGS_25, ForestryStatements.LOW_GERMLINGS_10,
				entity -> entity instanceof PlanterBlockEntity planter ? germlings(planter) : null);
		reading(ForestryStatements.MISSING_QUEEN, entity -> status(entity, BeeRule.Status.NO_QUEEN));
		reading(ForestryStatements.MISSING_DRONE, entity -> status(entity, BeeRule.Status.NO_DRONE));
		reading(ForestryStatements.HAS_WORK, ForestryGateStatements::hasWork);
		GateStatements.registerNeighbourProvider(PROVIDER);
	}

	/** What a store holds and how much fits. */
	private record Stock(int have, int capacity) {
		/** The store of a machine that has none: always low. */
		static final Stock NONE = new Stock(0, 0);

		/** One slot against the stack limit of what is in it. */
		static Stock slot(Container container, int slot) {
			ItemStack stack = container.getItem(slot);
			return stack.isEmpty() ? NONE : new Stock(stack.getCount(), stack.getMaxStackSize());
		}

		/** {@code count} slots from {@code first}, each of a full {@link #STACK}. */
		static Stock slots(Container container, int first, int count) {
			int have = 0;
			for (int slot = first; slot < first + count; slot++) {
				have += container.getItem(slot).getCount();
			}
			return new Stock(have, count * STACK);
		}
	}

	/** Both limits of a store; {@code stock} answers null for a neighbour that is not asked. */
	private static void low(Statements.Trigger quarter, Statements.Trigger tenth, Function<BlockEntity, @Nullable Stock> stock) {
		reading(quarter, entity -> low(stock.apply(entity), ForestryStatements.QUARTER));
		reading(tenth, entity -> low(stock.apply(entity), ForestryStatements.TENTH));
	}

	private static boolean low(@Nullable Stock stock, float limit) {
		return stock != null && ForestryStatements.low(stock.have(), stock.capacity(), limit);
	}

	private static void reading(Statements.Trigger trigger, Predicate<BlockEntity> test) {
		GateStatements.registerNeighbourTrigger(trigger, (neighbour, parameter) -> neighbour.entity() != null && test.test(neighbour.entity()));
	}

	/**
	 * The fuel of a neighbour. Any Forestry machine or engine answers, and one without fuel reads as
	 * low, as in the original; the original's planters keep their soil as fuel.
	 */
	private static @Nullable Stock fuel(BlockEntity entity) {
		return switch (entity) {
			case ForestryEngineBlockEntity engine -> engine.rule() instanceof PeatEngineRule
					? Stock.slot(engine, ForestryEngineBlockEntity.FUEL_SLOT) : Stock.NONE;
			case FermenterBlockEntity fermenter -> Stock.slot(fermenter, FermenterRule.SLOT_FUEL);
			case MoistenerBlockEntity moistener -> stash(moistener);
			case PlanterBlockEntity planter -> soil(planter);
			case FactoryMachineBlockEntity other -> Stock.NONE;
			case BioGeneratorBlockEntity generator -> Stock.NONE;
			default -> null;
		};
	}

	/** The resource of a neighbour. As {@link #fuel}, but engines are not asked; a planter answers with its germlings. */
	private static @Nullable Stock resource(BlockEntity entity) {
		return switch (entity) {
			case BottlerBlockEntity bottler -> Stock.slot(bottler, BottlerRule.EMPTY_SLOT);
			case CentrifugeBlockEntity centrifuge -> Stock.slot(centrifuge, CentrifugeRule.INPUT_SLOT);
			case RainTankBlockEntity tank -> Stock.slot(tank, RainTankRule.EMPTY_SLOT);
			case FermenterBlockEntity fermenter -> Stock.slot(fermenter, FermenterRule.SLOT_RESOURCE);
			case MoistenerBlockEntity moistener -> Stock.slot(moistener, MoistenerRule.RESOURCE_SLOT);
			case PlanterBlockEntity planter -> germlings(planter);
			case FactoryMachineBlockEntity other -> Stock.NONE;
			case BioGeneratorBlockEntity generator -> Stock.NONE;
			default -> null;
		};
	}

	private static Stock soil(PlanterBlockEntity planter) {
		return Stock.slots(planter, 0, PlanterRule.SOIL_SLOTS);
	}

	private static Stock germlings(PlanterBlockEntity planter) {
		return Stock.slots(planter, PlanterRule.FIRST_GERMLING_SLOT, PlanterRule.FIRST_WASTE_SLOT - PlanterRule.FIRST_GERMLING_SLOT);
	}

	/** The wheat still rotting in the moistener's stash; a slot with anything else counts for nothing, not even as room. */
	private static Stock stash(MoistenerBlockEntity moistener) {
		int have = 0;
		int capacity = 0;
		for (int slot = 0; slot < MoistenerRule.RESERVOIR_SLOT; slot++) {
			ItemStack stack = moistener.getItem(slot);
			if (stack.isEmpty() || MoistenerRule.STAGES.containsKey(id(stack))) {
				have += stack.getCount();
				capacity += STACK;
			}
		}
		return new Stock(have, capacity);
	}

	private static boolean status(BlockEntity entity, BeeRule.Status status) {
		return entity instanceof ApiaryBlockEntity apiary && apiary.rule().status() == status;
	}

	/** Whether the machine has what it needs to work, apart from energy; the other machines never do. */
	private static boolean hasWork(BlockEntity entity) {
		return switch (entity) {
			case BottlerBlockEntity bottler -> bottler.rule().filling() != null;
			case CentrifugeBlockEntity centrifuge -> centrifuge.rule().timePerItem() > 0;
			case SqueezerBlockEntity squeezer -> squeezer.rule().recipeId() != null;
			case RainTankBlockEntity tank -> rainTankHasWork(tank);
			case StillBlockEntity still -> stillHasWork(still);
			case CarpenterBlockEntity carpenter -> carpenterHasWork(carpenter);
			case FermenterBlockEntity fermenter -> fermenterHasWork(fermenter);
			default -> false;
		};
	}

	/** A fill under way, or an empty container and the water for it. */
	private static boolean rainTankHasWork(RainTankBlockEntity tank) {
		if (tank.rule().fillingTime() > 0) {
			return true;
		}
		ItemStack empty = tank.getItem(RainTankRule.EMPTY_SLOT);
		LiquidContainers.Row row = empty.isEmpty() ? null : LiquidContainers.byEmpty(id(empty), RainTankRule.WATER);
		return row != null && tank.rule().tank().amount() >= row.units();
	}

	/** A batch under way, or the liquid for one; the room for the product is not asked. */
	private static boolean stillHasWork(StillBlockEntity still) {
		StillRule.Recipe recipe = ForestryRecipes.still(still.getLevel(), still.rule().resourceTank().fluid());
		return recipe != null
				&& (still.rule().distillationTime() > 0 || still.rule().resourceTank().amount() >= recipe.time() * recipe.in());
	}

	/** A recipe in the grid that could start now, with room for its product by count alone. */
	private static boolean carpenterHasWork(CarpenterBlockEntity carpenter) {
		List<ItemStack> grid = IntStream.range(0, CarpenterRule.GRID_SLOTS).mapToObj(carpenter::getItem).toList();
		CarpenterRule.Recipe recipe = ForestryRecipes.carpenter(carpenter.getLevel(), grid, carpenter.getItem(CarpenterRule.BOX_SLOT));
		if (recipe == null || carpenter.rule().tank().amount() < recipe.amount()) {
			return false;
		}
		ItemStack product = carpenter.getItem(CarpenterRule.PRODUCT_SLOT);
		if (!product.isEmpty() && product.getMaxStackSize() - product.getCount() < recipe.product().count()) {
			return false;
		}
		return carpenter.rule().armed() || grid.stream().noneMatch(stack -> stack.getCount() == 1);
	}

	/** Fertilizer, resource and liquid at hand, or already in the batch under way, and room for the product. */
	private static boolean fermenterHasWork(FermenterBlockEntity fermenter) {
		FermenterRule rule = fermenter.rule();
		if (rule.resourceTank().amount() <= 0 || rule.productTank().amount() >= FermenterRule.TANK_CAPACITY) {
			return false;
		}
		boolean burning = rule.fuelBurnTime() > 0;
		boolean fermenting = rule.fermentationTime() > 0;
		if (burning && fermenting) {
			return true;
		}
		if (!burning && fermenter.getItem(FermenterRule.SLOT_FUEL).isEmpty()) {
			return false;
		}
		return ForestryRecipes.fermenter(fermenter.getLevel(), fermenter.getItem(FermenterRule.SLOT_RESOURCE), rule.resourceTank().fluid()) != null;
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** What a neighbour offers, by its kind; the other Forestry blocks offer nothing. */
	static List<Statements.Trigger> offered(@Nullable BlockEntity entity) {
		return switch (entity) {
			case null -> List.of();
			case ForestryEngineBlockEntity engine when engine.rule() instanceof PeatEngineRule -> ForestryStatements.PEAT_ENGINE;
			case BottlerBlockEntity bottler -> ForestryStatements.RESOURCE_AND_WORK;
			case CentrifugeBlockEntity centrifuge -> ForestryStatements.RESOURCE_AND_WORK;
			case RainTankBlockEntity tank -> ForestryStatements.RESOURCE_AND_WORK;
			case SqueezerBlockEntity squeezer -> ForestryStatements.WORK;
			case StillBlockEntity still -> ForestryStatements.WORK;
			case CarpenterBlockEntity carpenter -> ForestryStatements.WORK;
			case FermenterBlockEntity fermenter -> ForestryStatements.FERMENTER;
			case MoistenerBlockEntity moistener -> ForestryStatements.MOISTENER;
			case PlanterBlockEntity planter -> planter.kind() == PlanterKind.PEAT_BOG ? ForestryStatements.PEAT_BOG : ForestryStatements.PLANTER;
			case ApiaryBlockEntity apiary -> ForestryStatements.APIARY;
			default -> List.of();
		};
	}
}
