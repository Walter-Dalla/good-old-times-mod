package com.goodoldtimes.logisticspipes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import com.goodoldtimes.logisticspipes.logic.ExtractorRule;
import com.goodoldtimes.logisticspipes.logic.SneakySide;
import com.goodoldtimes.logisticspipes.request.ProviderRule;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Takes one item at a time out of the pointed inventory, through a face the player chooses, for the
 * network to send where it is wanted. The Mk2 only does it more often. Spec:
 * {@code docs/modpack/logistics-pipes-chassis.md}.
 * <p>
 * Saves {@code side}, the name of the {@link SneakySide}.
 */
public final class ExtractorModule extends PipeModule {
	private static final String SIDE_TAG = "side";

	private final int period;
	private int ticksLeft;
	private SneakySide side = SneakySide.DEFAULT;

	/** @param period the ticks between two actions, and before the first */
	ExtractorModule(Context context, int period) {
		super(context);
		this.period = period;
		ticksLeft = period;
	}

	public SneakySide side() {
		return side;
	}

	public void setSide(SneakySide side) {
		if (this.side != side) {
			this.side = side;
			context.host().changed();
		}
	}

	@Override
	public void tick() {
		if (--ticksLeft > 0) {
			return;
		}
		ticksLeft = period;
		Direction pointed = context.host().target();
		if (pointed == null) {
			return;
		}
		Direction asked = LogisticsLevel.direction(side.face(LogisticsLevel.side(pointed)));
		Storage<ItemVariant> storage = Inventories.at(context.host().level(), context.host().pos(), pointed, asked);
		if (storage != null) {
			sendOne(context.host(), pointed, storage, true, ExtractorRule::pick, slot -> 1);
		}
	}

	/**
	 * Takes from the slot picked, and sends what came out for the network to choose its destination.
	 * A slot that shows its item but does not give it is passed over.
	 *
	 * @param pointed      the face of the pipe the inventory is on
	 * @param allowDefault whether a pipe that takes the item only as a default route counts
	 * @param picker       the rule that picks the slot
	 * @param amount       how many to take from the slot picked
	 * @return whether something was sent
	 */
	static boolean sendOne(PipeHost host, Direction pointed, Storage<ItemVariant> storage, boolean allowDefault,
			Picker picker, ToIntFunction<ProviderRule.Slot<ItemKey>> amount) {
		Map<ItemKey, Boolean> wanted = new HashMap<>();
		Predicate<ItemKey> hasDestination = item -> wanted.computeIfAbsent(item, asked -> host.hasDestination(asked, allowDefault, true));
		List<ProviderRule.Slot<ItemKey>> slots = Inventories.slots(storage);
		int slot = picker.pick(slots, hasDestination);
		while (slot >= 0) {
			ItemStack taken = Inventories.take(storage, slot, amount.applyAsInt(slots.get(slot)));
			if (!taken.isEmpty()) {
				host.sendUnassigned(taken, pointed, TransportMode.PASSIVE);
				return true;
			}
			slots.set(slot, ProviderRule.Slot.empty());
			slot = picker.pick(slots, hasDestination);
		}
		return false;
	}

	/** Picks the slot to take from: its index, or -1 for none. */
	interface Picker {
		int pick(List<ProviderRule.Slot<ItemKey>> slotsInOrder, Predicate<ItemKey> hasDestination);
	}

	@Override
	public boolean open(ServerPlayer player) {
		ExtractorMenu.open(player, new ExtractorMenu.Opening(context.host().pos(), context.slot()), this);
		return true;
	}

	/** Whether the chassis is in the network, so that its settings may change. */
	boolean joined() {
		return context.host().joined();
	}

	@Override
	public void save(ValueOutput output) {
		output.putString(SIDE_TAG, side.name());
	}

	/** An unknown side is the default one. */
	@Override
	public void load(ValueInput input) {
		String name = input.getStringOr(SIDE_TAG, "");
		side = SneakySide.DEFAULT;
		for (SneakySide known : SneakySide.values()) {
			if (known.name().equals(name)) {
				side = known;
			}
		}
	}
}
