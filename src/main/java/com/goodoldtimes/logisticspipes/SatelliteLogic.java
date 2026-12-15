package com.goodoldtimes.logisticspipes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The satellite pipe: under its number, crafting pipes have their last inputs delivered to it. What
 * is lost on the way is asked for again. The wrench opens its menu ({@link SatelliteMenu}). Saves
 * {@code satelliteId}. Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 */
public final class SatelliteLogic extends PipeLogic {
	private static final String SATELLITE_ID_TAG = "satelliteId";

	private final LostItems lost = new LostItems();
	private int satelliteId;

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
		host.changed();
		claim();
	}

	/**
	 * Holds the number in the network, which forgets it when the pipe leaves. While another satellite
	 * has it, which only a load can bring about, this one keeps the number but gets nothing under it,
	 * and holds it as soon as the other lets go.
	 */
	private void claim() {
		if (!host.net().claim(host.routerId(), satelliteId)) {
			// Whatever it held before the load is not its number any more.
			host.net().claim(host.routerId(), 0);
		}
	}

	/**
	 * Has every satellite a pipe reaches hold its number now: one that was just loaded does it only
	 * when its logic starts to tick.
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

	@Override
	public void tick() {
		claim();
		lost.tick(host);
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
	}

	@Override
	public void load(ValueInput input) {
		satelliteId = Math.max(0, input.getIntOr(SATELLITE_ID_TAG, 0));
	}

	/**
	 * What was on its way to a pipe and will not come, to be asked for again, one by one, until
	 * the network has sent them all. Not saved.
	 */
	static final class LostItems {
		/** Ticks between two attempts. */
		private static final int PERIOD = 40;

		/** Only counts of 1 or more. */
		private final Map<ItemKey, Integer> items = new LinkedHashMap<>();
		private int ticksLeft;

		void add(ItemStack stack) {
			ItemKey item = ItemKey.of(stack);
			if (item != null) {
				items.merge(item, stack.getCount(), Integer::sum);
			}
		}

		/** To be called in each tick of the pipe the items go to. */
		void tick(PipeHost host) {
			if (--ticksLeft > 0) {
				return;
			}
			ticksLeft = PERIOD;
			items.replaceAll((item, count) -> ask(host, item, count));
			items.values().removeIf(count -> count < 1);
		}

		/** Asks for single items until the first refusal; how many are still missing. */
		private static int ask(PipeHost host, ItemKey item, int count) {
			int left = count;
			while (left > 0 && RequestService.request(host.level(), host.routerId(), item, 1, null)) {
				left--;
			}
			return left;
		}
	}
}
