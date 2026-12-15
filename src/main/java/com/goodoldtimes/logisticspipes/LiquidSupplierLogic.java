package com.goodoldtimes.logisticspipes;

import java.util.Arrays;

import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.RefineryBlockEntity;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EngineFuel;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.forestry.BioGeneratorBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.forestry.factory.LiquidContainers;
import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;
import com.goodoldtimes.logisticspipes.logic.SupplierRule;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Keeps liquids in the machines around the pipe that have both slots and a tank, by requesting
 * filled containers. The ones that reach such a machine are emptied into its tank; a bucket goes
 * back to the network, a can or a capsule is used up. It goes on while a gate has the pipe switched
 * off, as the original did. Spec: {@code docs/modpack/logistics-pipes-telas.md}.
 */
public class LiquidSupplierLogic extends LogisticsSupplying.ListedRequester {
	/** Droplets in one unit of the machines' own tanks. */
	private static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / LiquidContainers.UNITS;
	/** {@link #held} of a neighbour that does not show what it holds. */
	private static final long UNKNOWN = -1;

	/** The list as last accepted, to undo a change to an item that holds no liquid. */
	private final @Nullable Ghost<ItemKey>[] accepted;

	@SuppressWarnings("unchecked")
	public LiquidSupplierLogic(PipeHost host) {
		super(host, StockMenu.Variant.LIQUID_SUPPLIER);
		this.accepted = (Ghost<ItemKey>[]) new Ghost<?>[items().size()];
		items().addListener(this::refuseOthers);
	}

	@Override
	ExtendedMenuType<StockMenu, StockMenu.Opening> menu() {
		return LogisticsSupplying.LIQUID_SUPPLIER_MENU;
	}

	/** A slot set to anything but a filled container goes back to what it showed. */
	private void refuseOthers() {
		for (int slot = 0; slot < accepted.length; slot++) {
			Ghost<ItemKey> ghost = items().get(slot);
			if (ghost == null || content(ghost.item().stack(1)) != null) {
				accepted[slot] = ghost;
			} else {
				Ghost<ItemKey> before = accepted[slot];
				items().set(slot, before == null ? null : before.item(), before == null ? 0 : before.count());
			}
		}
	}

	@Override
	public void load(ValueInput input) {
		super.load(input);
		Arrays.setAll(accepted, items()::get);
	}

	/**
	 * The liquid in one filled container; null for any other item. One that holds less than a bucket,
	 * as a bottle of water, is none either: the original knew only containers of one bucket, and the
	 * machines' tanks could not take the whole of it.
	 */
	private static @Nullable ResourceAmount<FluidVariant> content(ItemStack stack) {
		Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		if (storage != null) {
			for (StorageView<FluidVariant> view : storage) {
				if (!view.isResourceBlank() && view.getAmount() >= FluidConstants.BUCKET) {
					return new ResourceAmount<>(view.getResource(), view.getAmount());
				}
			}
		}
		return null;
	}

	@Override
	void round() {
		if (beingEdited()) {
			return;
		}
		// Only a neighbour with item storage: an item pipe joins no other.
		for (Inventories.Neighbour neighbour : Inventories.around(host.level(), host.pos())) {
			Storage<FluidVariant> tank = tank(neighbour.face());
			if (tank == null) {
				continue;
			}
			for (ItemKey item : items().keys()) {
				ResourceAmount<FluidVariant> content = content(item.stack(1));
				long held = content == null ? UNKNOWN : held(neighbour.face(), tank, content.resource());
				if (content != null && held != UNKNOWN) {
					long wanted = items().count(item) * content.amount();
					request(item, SupplierRule.containers(wanted, held, content.amount(), onTheWay(item)), flag());
				}
			}
		}
	}

	private @Nullable Storage<FluidVariant> tank(Direction face) {
		return FluidStorage.SIDED.find(host.level(), host.pos().relative(face), face.getOpposite());
	}

	/**
	 * How much of a fluid the neighbour holds, in droplets. The engines with tanks and the bio
	 * generator only take liquid in through their faces and show none, and the refinery shows its
	 * result but not its inputs: theirs is read from the machine itself, or the pipe would take them
	 * for empty and ask for ever. For the same reason any other neighbour that shows no tank is
	 * {@link #UNKNOWN}, and left alone.
	 */
	private long held(Direction face, Storage<FluidVariant> tank, FluidVariant fluid) {
		return switch (host.level().getBlockEntity(host.pos().relative(face))) {
			case EngineBlockEntity engine when engine.rule() instanceof CombustionEngineRule rule -> DROPLETS_PER_UNIT
					* ((fluid.isOf(fluid(rule.fuel())) ? rule.fuelQty() : 0) + (fluid.isOf(Fluids.WATER) ? rule.coolantQty() : 0));
			case ForestryEngineBlockEntity engine when engine.rule() instanceof BiogasEngineRule rule ->
					held(rule.fuelTank(), fluid) + held(rule.heatingTank(), fluid);
			case BioGeneratorBlockEntity generator -> held(generator.rule().tank(), fluid);
			case RefineryBlockEntity refinery -> {
				long units = 0;
				for (int slot = 0; slot <= RefineryBlockEntity.RESULT; slot++) {
					units += refinery.fluid(slot).equals(fluid) ? refinery.amount(slot) : 0;
				}
				yield units * DROPLETS_PER_UNIT;
			}
			case null, default -> {
				long droplets = UNKNOWN;
				for (StorageView<FluidVariant> view : tank) {
					droplets = Math.max(droplets, 0) + (view.getResource().equals(fluid) ? view.getAmount() : 0);
				}
				yield droplets;
			}
		};
	}

	private static long held(BiogasEngineRule.Tank tank, FluidVariant fluid) {
		return BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString().equals(tank.fluid()) ? tank.amount() * DROPLETS_PER_UNIT : 0;
	}

	private static Fluid fluid(@Nullable EngineFuel fuel) {
		return switch (fuel) {
			case LAVA -> Fluids.LAVA;
			case OIL -> BuildCraftFluids.OIL;
			case FUEL -> BuildCraftFluids.FUEL;
			case BIOFUEL -> ForestryFluids.BIOFUEL;
			case null -> Fluids.EMPTY;
		};
	}

	/**
	 * Empties into the tank on that face each container of the stack that fits whole, whoever sent it;
	 * the others go on as any item.
	 */
	@Override
	public boolean takes(TravelingItem<ItemStack> item, Direction face) {
		ItemStack stack = item.stack();
		ResourceAmount<FluidVariant> content = content(stack.copyWithCount(1));
		Storage<FluidVariant> tank = content == null ? null : tank(face);
		if (content == null || tank == null) {
			return false;
		}
		ItemStack empty = emptied(stack.copyWithCount(1), content);
		if (empty == null) {
			return false;
		}
		while (!stack.isEmpty() && pour(content, tank)) {
			stack.shrink(1);
			host.send(empty, face, null, TransportMode.UNKNOWN);
		}
		return stack.isEmpty();
	}

	/** Pours the whole content, or nothing. */
	private static boolean pour(ResourceAmount<FluidVariant> content, Storage<FluidVariant> tank) {
		try (Transaction transaction = Transaction.openOuter()) {
			if (tank.insert(content.resource(), content.amount(), transaction) < content.amount()) {
				return false;
			}
			transaction.commit();
			return true;
		}
	}

	/**
	 * What is left of a container once emptied; empty for a can or a capsule, which is used up though
	 * its own fluid storage would hand the empty one back. Null for one that does not give all it
	 * shows: it is not poured, or the tank would get more than the container lost.
	 */
	private static @Nullable ItemStack emptied(ItemStack filled, ResourceAmount<FluidVariant> content) {
		LiquidContainers.Row row = LiquidContainers.byFilled(BuiltInRegistries.ITEM.getKey(filled.getItem()).toString());
		if (row != null) {
			return row.bucket() ? new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(row.empty()))) : ItemStack.EMPTY;
		}
		Slot slot = new Slot(filled);
		Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(slot).find(FluidStorage.ITEM);
		if (storage == null) {
			return null;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			if (storage.extract(content.resource(), content.amount(), transaction) < content.amount()) {
				return null;
			}
			transaction.commit();
		}
		return slot.getStack();
	}

	/** Holds one container while it is emptied. */
	private static final class Slot extends SingleStackStorage {
		private ItemStack stack;

		Slot(ItemStack stack) {
			this.stack = stack;
		}

		@Override
		protected ItemStack getStack() {
			return stack;
		}

		@Override
		protected void setStack(ItemStack stack) {
			this.stack = stack;
		}
	}
}
