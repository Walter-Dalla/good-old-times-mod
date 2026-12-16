package com.goodoldtimes.logisticspipes;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import com.goodoldtimes.logisticspipes.request.ExtractionMode;
import com.goodoldtimes.logisticspipes.request.ProviderRule;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Offers the network what some inventories hold, and sends what was ordered, the oldest order
 * first: every {@link ProviderRule#SEND_PERIOD} ticks one item from each inventory that has it.
 * Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 * <p>
 * Saves {@code items}, the filter; {@code exclude}; {@code mode}, the name of the
 * {@link ExtractionMode}; and the {@link OrderQueue}.
 */
public class ProviderLogic extends PipeLogic implements RequestService.Provides, StockMenu.Holder {
	private static final String ITEMS_TAG = "items";
	private static final String EXCLUDE_TAG = "exclude";
	private static final String MODE_TAG = "mode";

	private final Supplier<List<Inventories.Neighbour>> inventories;
	private final GhostContainer items = StockMenu.Variant.PROVIDER.newItems();
	private final OrderQueue orders = new OrderQueue();
	private boolean exclude;
	private ExtractionMode mode = ExtractionMode.NORMAL;

	/** The provider pipe: every inventory around it. */
	public ProviderLogic(PipeHost host) {
		this(host, () -> Inventories.around(host.level(), host.pos()));
	}

	/** @param inventories the ones to provide from, asked again at each use, on the server only */
	public ProviderLogic(PipeHost host, Supplier<List<Inventories.Neighbour>> inventories) {
		super(host);
		this.inventories = inventories;
		items.addListener(host::changed);
	}

	/** The items the filter marks; with none, everything is provided. */
	@Override
	public GhostContainer items() {
		return items;
	}

	/** Whether the filter lists what is not provided, instead of what is. */
	@Override
	public boolean flag() {
		return exclude;
	}

	@Override
	public void setFlag(boolean exclude) {
		this.exclude = exclude;
		host.changed();
	}

	@Override
	public ExtractionMode mode() {
		return mode;
	}

	@Override
	public void setMode(ExtractionMode mode) {
		this.mode = mode;
		host.changed();
	}

	@Override
	public Map<ItemKey, Integer> available() {
		List<List<ProviderRule.Slot<ItemKey>>> slots = inventories.get().stream()
				.map(neighbour -> Inventories.slots(neighbour.storage())).toList();
		return ProviderRule.available(slots, mode, items.keys(), exclude, orders.counts());
	}

	@Override
	public void order(ItemKey item, int count, UUID destination) {
		orders.add(item, count, destination);
		host.changed();
	}

	@Override
	public void tick() {
		if (!orders.isEmpty() && host.level().getGameTime() % ProviderRule.SEND_PERIOD == 0 && surroundingsLoaded(host)) {
			serve(orders.poll());
			host.changed();
		}
	}

	/**
	 * Whether the chunks of the six blocks around a pipe are loaded. Until they are, an inventory may
	 * be missing only because its chunk is not there yet, and no order is given up for it. Above and
	 * below the world there is never anything to wait for.
	 */
	static boolean surroundingsLoaded(PipeHost host) {
		for (Direction face : Direction.values()) {
			if (!host.level().hasChunkAt(host.pos().relative(face))) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Sends one item from each inventory that has it, up to what the order still needs. What is left
	 * goes back to the front of the queue, unless no inventory had any: then the order is given up,
	 * and its destination told.
	 */
	private void serve(OrderQueue.Order order) {
		int left = order.count();
		for (Inventories.Neighbour neighbour : inventories.get()) {
			if (left < 1) {
				break;
			}
			ItemStack taken = takeOne(neighbour.storage(), order.item());
			if (!taken.isEmpty()) {
				host.send(taken, neighbour.face(), order.destination(), TransportMode.ACTIVE);
				left -= taken.getCount();
			}
		}
		if (left == order.count()) {
			RequestService.giveUp(host.level(), order.destination(), order.item(), left);
		} else {
			orders.putBack(order, left);
		}
	}

	/** One item out of the first slot the mode allows and the inventory gives from; empty for none. */
	private ItemStack takeOne(Storage<ItemVariant> storage, ItemKey item) {
		List<ProviderRule.Slot<ItemKey>> slots = Inventories.slots(storage);
		int slot = ProviderRule.takeFrom(slots, mode, item);
		while (slot >= 0) {
			ItemStack taken = Inventories.take(storage, slot, 1);
			if (!taken.isEmpty()) {
				return taken;
			}
			// A slot that shows its item but does not give it, as some machines have.
			slots.set(slot, ProviderRule.Slot.empty());
			slot = ProviderRule.takeFrom(slots, mode, item);
		}
		return ItemStack.EMPTY;
	}

	@Override
	public InteractionResult wrenched(Player player) {
		StockMenu.open(player, LogisticsRequesting.PROVIDER_MENU, new StockMenu.Opening(host.pos(), StockMenu.NO_MODULE, StockMenu.Variant.PROVIDER), this);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void save(ValueOutput output) {
		items.save(output, ITEMS_TAG);
		output.putBoolean(EXCLUDE_TAG, exclude);
		output.putString(MODE_TAG, mode.name());
		orders.save(output);
	}

	/** An unknown mode is the normal one. */
	@Override
	public void load(ValueInput input) {
		items.load(input, ITEMS_TAG);
		exclude = input.getBooleanOr(EXCLUDE_TAG, false);
		mode = ExtractionMode.NORMAL;
		String name = input.getStringOr(MODE_TAG, "");
		for (ExtractionMode known : ExtractionMode.values()) {
			if (known.name().equals(name)) {
				mode = known;
			}
		}
		orders.load(input);
	}
}
