package com.goodoldtimes.logisticspipes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import com.goodoldtimes.buildcraft.AutoWorkbenchBlockEntity;
import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;
import com.goodoldtimes.logisticspipes.request.CraftTemplate;
import com.goodoldtimes.logisticspipes.routing.TransitRule;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The crafting pipe: it offers the network the result of its template, has the inputs sent to
 * itself and to its satellite, and collects what the automatic crafting table or machine beside it
 * made. What is lost on the way is asked for again. The wrench opens its menu
 * ({@link CraftingPipeMenu}). Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 * <p>
 * Saves {@code template}; {@code satelliteId}; {@code orders}, a list of {@code item},
 * {@code count} still to send and {@code destination}, in the order they are served;
 * {@code extras}; and the {@link SatelliteLogic.LostItems}.
 */
public final class CraftingLogic extends PipeLogic implements RequestService.Crafts {
	/** The slot of the template after its inputs: what one craft gives. */
	public static final int RESULT_SLOT = CraftTemplate.INPUTS;

	private static final int TEMPLATE_LIMIT = 127;
	/** Ticks between two collections. */
	private static final int PERIOD = 6;
	/** Ticks between two sweeps of the network for a satellite that does not hold its number. */
	private static final int SWEEP_PERIOD = 20;
	/** The speed of a result nobody ordered, in blocks per tick. */
	private static final float UNROUTED_SPEED = TransitRule.NORMAL_SPEED * 10;

	private static final String TEMPLATE_TAG = "template";
	private static final String SATELLITE_ID_TAG = "satelliteId";
	private static final String EXTRAS_TAG = "extras";
	private static final String ORDERS_TAG = "orders";
	private static final String ITEM_TAG = "item";
	private static final String COUNT_TAG = "count";
	private static final String DESTINATION_TAG = "destination";

	/** An accepted order, with what is left of it to send. */
	private record Order(ItemKey item, int count, UUID destination) {
	}

	private final GhostContainer template = newTemplate();
	private final Deque<Order> orders = new ArrayDeque<>();
	private final SatelliteLogic.LostItems lost = new SatelliteLogic.LostItems(host);
	private int satelliteId;
	/** Results its crafts give beyond what was ordered, not sent yet. */
	private int extras;
	/** The game time of the last sweep for the satellite; not saved. The first one may come at once. */
	private long lastSweep = -SWEEP_PERIOD;

	public CraftingLogic(PipeHost host) {
		super(host);
		template.addListener(host::changed);
	}

	/** An empty template: the inputs and then the result. */
	static GhostContainer newTemplate() {
		return new GhostContainer(RESULT_SLOT + 1, TEMPLATE_LIMIT);
	}

	/** The slots of the template, the inputs and then the result. */
	public GhostContainer slots() {
		return template;
	}

	/** The number of the satellite its last inputs go to; 0 = none. */
	public int satelliteId() {
		return satelliteId;
	}

	/** Whether the pipe is in the network, where orders and satellites are. */
	boolean joined() {
		return host.joined();
	}

	@Override
	public @Nullable CraftTemplate<ItemKey> template() {
		Ghost<ItemKey> result = template.get(RESULT_SLOT);
		if (result == null) {
			return null;
		}
		List<CraftTemplate.Input<ItemKey>> inputs = new ArrayList<>();
		for (int slot = 0; slot < CraftTemplate.INPUTS; slot++) {
			Ghost<ItemKey> input = template.get(slot);
			inputs.add(input == null ? CraftTemplate.Input.empty() : new CraftTemplate.Input<>(input.item(), input.count()));
		}
		return new CraftTemplate<>(inputs, result.item(), result.count(), satelliteLinked() ? satellite() : null);
	}

	/**
	 * The router that holds the satellite's number, in reach or not; null for none. A number nobody
	 * holds is looked for in the whole network, but only once in each {@link #SWEEP_PERIOD}.
	 */
	private @Nullable UUID satellite() {
		if (satelliteId == 0) {
			return null;
		}
		UUID router = host.net().satellite(satelliteId);
		if (router == null && sweepDue()) {
			SatelliteLogic.claimReached(host);
			router = host.net().satellite(satelliteId);
		}
		return router;
	}

	/** Whether the network may be swept now, which then counts as done; a clock set back does not hold it. */
	private boolean sweepDue() {
		long now = host.level().getGameTime();
		if (now >= lastSweep && now - lastSweep < SWEEP_PERIOD) {
			return false;
		}
		lastSweep = now;
		return true;
	}

	/** Whether there is a satellite of that number with a route to it. */
	boolean satelliteLinked() {
		UUID router = satellite();
		return router != null && host.net().reachable(host.routerId(), router);
	}

	/** Goes up to the next satellite in reach; stays at the last one. */
	void nextSatellite() {
		setSatellite(satellitesReached().stream().filter(id -> id > satelliteId).findFirst().orElse(satelliteId));
	}

	/** Goes down to the next satellite in reach, and from the first one to none. */
	void previousSatellite() {
		setSatellite(satellitesReached().reversed().stream().filter(id -> id < satelliteId).findFirst().orElse(0));
	}

	/** Ascending. */
	private List<Integer> satellitesReached() {
		SatelliteLogic.claimReached(host);
		return host.net().satellitesReachable(host.routerId());
	}

	private void setSatellite(int id) {
		satelliteId = id;
		host.changed();
	}

	/** Shows a player the way to the satellite, or hides it again. */
	void showSatellite(ServerPlayer player) {
		UUID router = satellite();
		LogisticsPipeBlockEntity pipe = LogisticsLevel.pipe(host.level(), host.routerId());
		if (router != null && pipe != null) {
			LogisticsDisplay.show(player, pipe, router::equals);
		}
	}

	/** Copies the pattern and the result of an automatic crafting table beside the pipe; nothing changes without one. */
	void importFromTable() {
		for (Direction face : Direction.values()) {
			AutoWorkbenchBlockEntity table = table(face);
			if (table != null) {
				importFrom(table);
				return;
			}
		}
	}

	private void importFrom(AutoWorkbenchBlockEntity table) {
		Container grid = table.grid();
		List<CraftTemplate.Input<ItemKey>> inputs = new ArrayList<>();
		for (int slot = 0; slot < CraftTemplate.INPUTS; slot++) {
			ItemStack stack = grid.getItem(slot);
			inputs.add(new CraftTemplate.Input<>(ItemKey.of(stack), stack.getCount()));
		}
		List<CraftTemplate.Input<ItemKey>> compacted = CraftTemplate.compact(inputs);
		for (int slot = 0; slot < CraftTemplate.INPUTS; slot++) {
			template.set(slot, compacted.get(slot).item(), compacted.get(slot).count());
		}
		ItemStack result = table.preview();
		template.set(RESULT_SLOT, ItemKey.of(result), result.getCount());
	}

	private @Nullable AutoWorkbenchBlockEntity table(Direction face) {
		ServerLevel level = host.level();
		BlockPos beside = host.pos().relative(face);
		return level.hasChunkAt(beside) && level.getBlockEntity(beside) instanceof AutoWorkbenchBlockEntity table ? table : null;
	}

	@Override
	public int extras(ItemKey item) {
		Ghost<ItemKey> result = template.get(RESULT_SLOT);
		return result != null && result.item().equals(item) ? extras : 0;
	}

	@Override
	public void orderCraft(ItemKey item, int count, UUID destination) {
		orders.addLast(new Order(item, count, destination));
		host.changed();
	}

	@Override
	public void orderExtra(ItemKey item, int count, UUID destination) {
		extras = Math.max(0, extras - count);
		orderCraft(item, count, destination);
	}

	@Override
	public void addExtras(ItemKey item, int count) {
		extras += count;
		host.changed();
	}

	@Override
	public void tick() {
		lost.tick();
		if ((!orders.isEmpty() || extras > 0) && host.level().getGameTime() % PERIOD == 0 && ProviderLogic.surroundingsLoaded(host)) {
			collect();
		}
	}

	/** Takes what each inventory around has made. With no inventory at all, the first order is given up, and its destination told. */
	private void collect() {
		List<Inventories.Neighbour> inventories = Inventories.around(host.level(), host.pos());
		if (inventories.isEmpty()) {
			Order first = orders.poll();
			if (first != null) {
				RequestService.giveUp(host.level(), first.destination(), first.item(), first.count());
			}
			host.changed();
			return;
		}
		for (Inventories.Neighbour neighbour : inventories) {
			ItemStack made = take(neighbour);
			while (!made.isEmpty()) {
				dispatch(made.split(1), neighbour.face());
			}
		}
	}

	/** One whole craft of an automatic crafting table, one result from any other inventory. */
	private ItemStack take(Inventories.Neighbour neighbour) {
		AutoWorkbenchBlockEntity table = table(neighbour.face());
		if (table != null) {
			return table.extractForPipe(neighbour.face().getOpposite());
		}
		Ghost<ItemKey> result = template.get(RESULT_SLOT);
		return result == null ? ItemStack.EMPTY : Inventories.take(neighbour.storage(), result.item(), 1);
	}

	/** Sends one result to whoever ordered first, or, an extra, out with no destination. */
	private void dispatch(ItemStack one, Direction face) {
		Order first = orders.poll();
		if (first == null) {
			host.sendUnrouted(one, face, UNROUTED_SPEED);
			extras = Math.max(0, extras - 1);
		} else {
			host.send(one, face, first.destination(), TransportMode.ACTIVE);
			if (first.count() > 1) {
				orders.addFirst(new Order(first.item(), first.count() - 1, first.destination()));
			}
		}
		host.changed();
	}

	@Override
	public void lost(ItemStack stack) {
		lost.add(stack);
	}

	@Override
	public InteractionResult wrenched(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			CraftingPipeMenu.open(serverPlayer, host.pos(), this);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void save(ValueOutput output) {
		template.save(output, TEMPLATE_TAG);
		output.putInt(SATELLITE_ID_TAG, satelliteId);
		output.putInt(EXTRAS_TAG, extras);
		lost.save(output);
		ValueOutput.ValueOutputList list = output.childrenList(ORDERS_TAG);
		for (Order order : orders) {
			ValueOutput entry = list.addChild();
			entry.store(ITEM_TAG, ItemKey.CODEC, order.item());
			entry.putInt(COUNT_TAG, order.count());
			entry.store(DESTINATION_TAG, UUIDUtil.CODEC, order.destination());
		}
	}

	/** An order that cannot be read whole is left out. */
	@Override
	public void load(ValueInput input) {
		template.load(input, TEMPLATE_TAG);
		satelliteId = Math.max(0, input.getIntOr(SATELLITE_ID_TAG, 0));
		extras = Math.max(0, input.getIntOr(EXTRAS_TAG, 0));
		lost.load(input);
		orders.clear();
		for (ValueInput entry : input.childrenListOrEmpty(ORDERS_TAG)) {
			ItemKey item = entry.read(ITEM_TAG, ItemKey.CODEC).orElse(null);
			UUID destination = entry.read(DESTINATION_TAG, UUIDUtil.CODEC).orElse(null);
			int count = entry.getIntOr(COUNT_TAG, 0);
			if (item != null && destination != null && count > 0) {
				orders.addLast(new Order(item, count, destination));
			}
		}
	}
}
