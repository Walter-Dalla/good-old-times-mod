package com.goodoldtimes.logisticspipes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The satellite pipe: under its number, crafting pipes have their last inputs delivered to it. What
 * is lost on the way is asked for again. The wrench opens its menu ({@link SatelliteMenu}). Saves
 * {@code satelliteId}, {@code heldSince} and the {@link LostItems}. Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 */
public final class SatelliteLogic extends PipeLogic {
	private static final String SATELLITE_ID_TAG = "satelliteId";
	private static final String HELD_SINCE_TAG = "heldSince";

	private final LostItems lost = new LostItems(host);
	private int satelliteId;
	/**
	 * The game time at which it was last known to take or keep its number against the others; 0 for
	 * never. Of the satellites with one number, the latest is its owner.
	 */
	private long heldSince;
	/** Whether another satellite had the number at the last claim; not saved. */
	private boolean waiting;

	public SatelliteLogic(PipeHost host) {
		super(host);
	}

	/** The number crafting pipes know it by; 0 = off. */
	public int satelliteId() {
		return satelliteId;
	}

	/** Takes the next number nobody has; only while the pipe is in the network. */
	public void nextId() {
		step(1);
	}

	/** Takes the next number down that nobody has, or 0; only while the pipe is in the network. */
	public void previousId() {
		step(-1);
	}

	private void step(int step) {
		satelliteId = host.net().nextFree(satelliteId, step);
		holdsFromNow();
		claim();
	}

	private void holdsFromNow() {
		heldSince = host.level().getGameTime();
		waiting = false;
		host.changed();
	}

	/**
	 * Holds the number in the network, which forgets it when the pipe leaves. While another satellite
	 * has it, which only a load can bring about, this one keeps the number but gets nothing under it,
	 * and holds it as soon as the other lets go. The one that held it last before the load is the
	 * owner, whichever claims first: it takes the number from one that only waited for it.
	 */
	private void claim() {
		SatelliteLogic holder = holder();
		if (holder != null && holder != this && heldSince > holder.heldSince) {
			host.net().claim(holder.host.routerId(), 0);
		}
		if (host.net().claim(host.routerId(), satelliteId)) {
			if (waiting) {
				holdsFromNow();
			}
			return;
		}
		if (holder != null && heldSince == holder.heldSince) {
			// Nothing saved tells them apart: from now on the first one that claimed is the owner.
			holder.holdsFromNow();
		}
		waiting = true;
		// Whatever it held before the load is not its number any more.
		host.net().claim(host.routerId(), 0);
	}

	/** The satellite that holds this one's number now; null for none. */
	private @Nullable SatelliteLogic holder() {
		UUID router = host.net().satellite(satelliteId);
		LogisticsPipeBlockEntity pipe = router == null ? null : LogisticsLevel.pipe(host.level(), router);
		return pipe == null ? null : pipe.logic(SatelliteLogic.class);
	}

	/**
	 * Has every satellite a pipe reaches hold its number now: one that waited for another to let the
	 * number go does it only in its next tick.
	 */
	static void claimReached(PipeHost from) {
		for (UUID router : from.net().byCost(from.routerId())) {
			LogisticsPipeBlockEntity pipe = LogisticsLevel.pipe(from.level(), router);
			SatelliteLogic satellite = pipe == null ? null : pipe.logic(SatelliteLogic.class);
			if (satellite != null) {
				satellite.claim();
			}
		}
	}

	/** Crafting pipes may look for the number as soon as there is a route here, before the first tick. */
	@Override
	public void joinedNet() {
		claim();
	}

	@Override
	public void tick() {
		claim();
		lost.tick();
	}

	@Override
	public void lost(ItemStack stack) {
		lost.add(stack);
	}

	@Override
	public InteractionResult wrenched(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			SatelliteMenu.open(serverPlayer, host.pos(), this);
		}
		return InteractionResult.SUCCESS;
	}

	/** Whether the pipe is in the network, where its number means something. */
	boolean joined() {
		return host.joined();
	}

	@Override
	public void save(ValueOutput output) {
		output.putInt(SATELLITE_ID_TAG, satelliteId);
		output.putLong(HELD_SINCE_TAG, heldSince);
		lost.save(output);
	}

	@Override
	public void load(ValueInput input) {
		satelliteId = Math.max(0, input.getIntOr(SATELLITE_ID_TAG, 0));
		heldSince = input.getLongOr(HELD_SINCE_TAG, 0);
		waiting = false;
		lost.load(input);
	}

	/**
	 * What was on its way to a pipe and will not come, to be asked for again until the
	 * network has sent it all. Saves {@code lost}, a list of {@code item} and {@code count}.
	 */
	static final class LostItems {
		/** Ticks between two attempts. */
		private static final int PERIOD = 40;
		private static final String LOST_TAG = "lost";
		private static final String ITEM_TAG = "item";
		private static final String COUNT_TAG = "count";

		private final PipeHost host;
		/** Only counts of 1 or more. */
		private final Map<ItemKey, Integer> items = new LinkedHashMap<>();
		private int ticksLeft;

		/** @param host the pipe the items go to */
		LostItems(PipeHost host) {
			this.host = host;
		}

		void add(ItemStack stack) {
			ItemKey item = ItemKey.of(stack);
			if (item != null) {
				items.merge(item, stack.getCount(), Integer::sum);
				host.changed();
			}
		}

		/** To be called in each tick of the logic. */
		void tick() {
			if (--ticksLeft > 0) {
				return;
			}
			ticksLeft = PERIOD;
			if (!items.isEmpty()) {
				items.replaceAll(this::ask);
				items.values().removeIf(count -> count < 1);
				host.changed();
			}
		}

		/**
		 * Asks for all of them at once and, as an order is taken whole or not at all, for half as many
		 * after each refusal, down to a single one; how many are still missing.
		 */
		private int ask(ItemKey item, int count) {
			int left = count;
			int amount = count;
			while (amount > 0) {
				if (RequestService.request(host.level(), host.routerId(), item, amount, null)) {
					left -= amount;
					amount = Math.min(amount, left);
				} else {
					amount /= 2;
				}
			}
			return left;
		}

		/** Writes the list beside the other keys of the logic. */
		void save(ValueOutput output) {
			ValueOutput.ValueOutputList list = output.childrenList(LOST_TAG);
			items.forEach((item, count) -> {
				ValueOutput entry = list.addChild();
				entry.store(ITEM_TAG, ItemKey.CODEC, item);
				entry.putInt(COUNT_TAG, count);
			});
		}

		/** An entry that cannot be read whole is left out. */
		void load(ValueInput input) {
			items.clear();
			for (ValueInput entry : input.childrenListOrEmpty(LOST_TAG)) {
				ItemKey item = entry.read(ITEM_TAG, ItemKey.CODEC).orElse(null);
				int count = entry.getIntOr(COUNT_TAG, 0);
				if (item != null && count > 0) {
					items.merge(item, count, Integer::sum);
				}
			}
		}
	}
}
