package com.goodoldtimes.logisticspipes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.ItemPipeRule;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RouteDecision;
import com.goodoldtimes.logisticspipes.routing.RouteTable;
import com.goodoldtimes.logisticspipes.routing.RoutedTag;
import com.goodoldtimes.logisticspipes.routing.RouterNet;
import com.goodoldtimes.logisticspipes.routing.Routes;
import com.goodoldtimes.logisticspipes.routing.SinkChooser;
import com.goodoldtimes.logisticspipes.routing.TransitRule;
import com.goodoldtimes.logisticspipes.routing.TransportMode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The block entity of the 13 logistics pipes, {@code good-old-times:logistics_pipe}: a router of
 * its dimension's {@link RouterNet}. It joins on its first server tick, or before it when another
 * pipe's search finds it, and leaves when the block goes or its chunk unloads; once it left, only a
 * tick of its own brings it back, never another pipe's search. On its first tick in the network,
 * and then every {@link PathSearch#DETECTION_FREQUENCY} ticks, it searches the pipes around it and
 * publishes what it found.
 * <p>
 * What it does besides relaying items is its {@link PipeLogic}, which sees it as a {@link PipeHost}.
 * <p>
 * Saves {@code routerId}; {@code buffer}, the stacks that wait for an exit; {@code queue}, the ones
 * about to be sent; {@code sent}, {@code received} and {@code relayed}, the {@link #lifetime()}
 * counters; and {@code logic}, a child with the logic's own keys. The client gets none of them. The
 * update tag, and only it, carries {@code routed}, the {@link #routedFaces()} as a byte: bit n is the face n of {@link Direction}.
 */
public class LogisticsPipeBlockEntity extends ItemPipeBlockEntity {
	/** The id of the gate action that switches the pipe off while it holds. */
	public static final String DISABLE_ACTION_ID = "logistics_disable_pipe";

	private static final String ROUTER_ID_TAG = "routerId";
	private static final String ROUTED_TAG = "routed";
	private static final String LOGIC_TAG = "logic";
	private static final String BUFFER_TAG = "buffer";
	private static final String QUEUE_TAG = "queue";
	private static final String SENT_TAG = "sent";
	private static final String RECEIVED_TAG = "received";
	private static final String RELAYED_TAG = "relayed";
	private static final String STACK_TAG = "stack";
	private static final String FROM_TAG = "from";
	private static final String UNASSIGNED_TAG = "unassigned";
	private static final String SOURCE_TAG = "source";
	private static final String DESTINATION_TAG = "destination";
	private static final String MODE_TAG = "mode";
	private static final String DO_NOT_BUFFER_TAG = "doNotBuffer";

	/** How far below the centre a stack that waited enters again, moving up. */
	private static final double RELEASED_BELOW_CENTRE = 0.1;

	/**
	 * Ticks after a load in which an item keeps a destination that has no route yet: the pipes on the
	 * way may load later than this one, and publish their links only once in a search period.
	 */
	private static final int ROUTE_WAIT_TICKS = 100;

	/** Saves the {@link RoutedTag} of an item in any pipe, BuildCraft's own included; one of unknown mode is no tag. */
	private static final TagCodec TAG_CODEC = new TagCodec() {
		@Override
		public void save(ValueOutput out, Object tag) {
			if (tag instanceof RoutedTag routed) {
				out.storeNullable(SOURCE_TAG, UUIDUtil.CODEC, routed.source());
				out.storeNullable(DESTINATION_TAG, UUIDUtil.CODEC, routed.destination());
				out.putString(MODE_TAG, routed.mode().name());
				out.putBoolean(DO_NOT_BUFFER_TAG, routed.doNotBuffer());
			}
		}

		@Override
		public @Nullable Object load(ValueInput in) {
			TransportMode mode = mode(in);
			return mode == null ? null : new RoutedTag(in.read(SOURCE_TAG, UUIDUtil.CODEC).orElse(null),
					in.read(DESTINATION_TAG, UUIDUtil.CODEC).orElse(null), mode, in.getBooleanOr(DO_NOT_BUFFER_TAG, false));
		}
	};

	private final LogisticsPipeKind logisticsKind;
	private @Nullable UUID routerId;
	/** The network this router is in; null before it joins and after it leaves. */
	private @Nullable RouterNet net;
	/** Left by unloading or removal and has not ticked since: it may never tick again, nor leave. */
	private boolean left;
	/** Whether it searched since it joined. */
	private boolean searched;
	private Map<UUID, PathSearch.Found<BlockPos>> found = Map.of();
	private Set<Direction> routedFaces = Set.of();

	private final ItemPipeRule.Routing<ItemStack> routing = new Centre();
	private Counters session = Counters.NONE;
	private Counters lifetime = Counters.NONE;

	private final PipeHost host = new Host();
	private PipeLogic logic;
	/** The stacks of {@link PipeHost#send} and {@link PipeHost#sendUnassigned}, the next to enter first. */
	private final Deque<Queued> queue = new ArrayDeque<>();
	/** The stacks that found no exit. */
	private TransitRule.Buffer<ItemStack> buffer = new TransitRule.Buffer<>();
	/** Whether no gate action switches it off; not saved, a gate says it again. */
	private boolean enabled = true;
	/**
	 * Ticks left before a pipe loaded from a save sends its queue and ticks its logic: one search
	 * period, in which every pipe loaded with it publishes its links.
	 */
	private int settling;
	/** Ticks left of {@link #ROUTE_WAIT_TICKS}. */
	private int routeWait;
	/** The items {@link Centre#route} held in this tick only for want of a route, to go back to the centre. */
	private final Set<TravelingItem<ItemStack>> kept = new HashSet<>();
	/** The items tick runs: {@link #sync()} is asked for what the items did. */
	private boolean itemsTick;
	/** What the clients were last sent of each item, while items may be kept at the centre; null before. */
	private @Nullable Map<TravelingItem<ItemStack>, Shown> shown;

	/** What the client cannot work out by itself for an item it already has. */
	private record Shown(@Nullable MjSide exit, int count) {
	}

	private int syncs;

	/**
	 * What went through a pipe.
	 *
	 * @param sent     stacks of its queue that entered the network
	 * @param received items that reached it as their destination, one by one; always 0 for a chassis
	 * @param relayed  stacks of other pipes that passed on their way to another one
	 */
	public record Counters(long sent, long received, long relayed) {
		static final Counters NONE = new Counters(0, 0, 0);

		private Counters plus(long moreSent, long moreReceived, long moreRelayed) {
			return new Counters(sent + moreSent, received + moreReceived, relayed + moreRelayed);
		}
	}

	/**
	 * A stack to enter the pipe.
	 *
	 * @param from       the face it enters by
	 * @param unassigned whether it enters with no source, for the centre to choose its destination at once
	 */
	private record Queued(ItemStack stack, Direction from, @Nullable UUID destination, TransportMode mode, boolean unassigned) {
	}

	public LogisticsPipeBlockEntity(BlockPos pos, BlockState state) {
		super(LogisticsBlocks.PIPE, pos, state);
		if (!(state.getBlock() instanceof LogisticsPipeBlock block)) {
			throw new IllegalArgumentException("a logistics pipe block entity on " + state);
		}
		this.logisticsKind = block.logisticsKind();
		this.logic = PipeLogics.create(logisticsKind, host);
	}

	public LogisticsPipeKind logisticsKind() {
		return logisticsKind;
	}

	/** Called once from {@link LogisticsLevel#register()}. */
	static void registerTagCodec() {
		setTagCodec(TAG_CODEC);
	}

	/** The mode named in {@code input}; null for none or an unknown one. */
	private static @Nullable TransportMode mode(ValueInput input) {
		String name = input.getStringOr(MODE_TAG, "");
		for (TransportMode mode : TransportMode.values()) {
			if (mode.name().equals(name)) {
				return mode;
			}
		}
		return null;
	}

	/** What went through this pipe since it was placed or loaded. */
	public Counters session() {
		return session;
	}

	/** What went through this pipe since it was placed. */
	public Counters lifetime() {
		return lifetime;
	}

	private void count(long sent, long received, long relayed) {
		session = session.plus(sent, received, relayed);
		lifetime = lifetime.plus(sent, received, relayed);
		setChanged();
	}

	/** What this pipe does besides relaying items. */
	public PipeLogic logic() {
		return logic;
	}

	/** The logic as a {@code type}, a class or an interface it implements; null when it is none. */
	public <T> @Nullable T logic(Class<T> type) {
		return type.isInstance(logic) ? type.cast(logic) : null;
	}

	/** Test only: gives this pipe another logic, built with its {@link #host()}; the old one is thrown away. */
	public void setLogicForTest(PipeLogic logic) {
		this.logic = logic;
	}

	/** How many stacks wait to enter this pipe, one a tick. */
	public int queued() {
		return queue.size();
	}

	/** This pipe as its logic sees it. */
	public PipeHost host() {
		return host;
	}

	/**
	 * The id of this router. Final only once {@link #net()} is not null: joining replaces an id
	 * another pipe of the network already has. Null in a pipe that never joined nor was loaded, and
	 * on the client.
	 */
	public @Nullable UUID routerId() {
		return routerId;
	}

	/** The network this pipe is in; null before its first server tick, after it left, and on the client. */
	public @Nullable RouterNet net() {
		return net;
	}

	/**
	 * What the last search found: each logistics pipe reached without crossing another one, by its
	 * router id, with the positions of the path from this pipe to it. Server side; read only.
	 */
	public Map<UUID, PathSearch.Found<BlockPos>> found() {
		return found;
	}

	/** The faces that led to another logistics pipe at the last search; on the client, as last synced. Read only. */
	public Set<Direction> routedFaces() {
		return routedFaces;
	}

	@Override
	public void serverTick() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		UUID id = joinNet(serverLevel);
		itemsTick = true;
		try {
			super.serverTick();
		} finally {
			itemsTick = false;
		}
		// The tick may have taken the pipe out of the world, and so out of the network.
		if (net != null && RouterNet.due(serverLevel.getGameTime(), net.offset(id), !searched)) {
			searched = true;
			search(serverLevel, net, id);
		}
		if (net == null) {
			return;
		}
		if (routeWait > 0) {
			routeWait--;
		}
		for (ItemStack stack : buffer.tick()) {
			enter(stack, Direction.DOWN, TravelingItem.toCentre(MjSide.DOWN) - RELEASED_BELOW_CENTRE, TransitRule.NORMAL_SPEED,
					new RoutedTag(null, null, TransportMode.UNKNOWN, true));
		}
		if (settling > 0) {
			settling--;
			return;
		}
		sendNext(id);
		if (enabled) {
			logic.tick();
		}
	}

	/** Joins the network if it is not in it yet; returns its id there. */
	private UUID joinNet(ServerLevel serverLevel) {
		UUID id = routerId;
		if (net != null && id != null) {
			return id;
		}
		RouterNet joining = LogisticsLevel.of(serverLevel);
		// A router in the network always reaches itself: the id of a copied block is taken.
		if (id == null || joining.reachable(id, id)) {
			id = UUID.randomUUID();
			routerId = id;
			setChanged();
		}
		joining.join(id);
		LogisticsLevel.joined(serverLevel, id, worldPosition);
		net = joining;
		left = false;
		return id;
	}

	/** Leaves the network, if it is in it; a pipe that ticks again joins again, under the same id. */
	void leaveNet() {
		if (net != null && routerId != null) {
			net.leave(routerId);
			if (level instanceof ServerLevel serverLevel) {
				LogisticsLevel.left(serverLevel, routerId, worldPosition);
			}
		}
		net = null;
		left = true;
		searched = false;
		found = Map.of();
	}

	private void search(ServerLevel serverLevel, RouterNet searching, UUID id) {
		Map<UUID, PathSearch.Found<BlockPos>> routers = new LinkedHashMap<>();
		Map<UUID, RouteTable.Link> links = new HashMap<>();
		LogisticsLevel.search(serverLevel, worldPosition).forEach((pos, way) -> {
			if (serverLevel.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe && !pipe.left) {
				UUID other = pipe.joinNet(serverLevel);
				routers.put(other, way);
				links.put(other, new RouteTable.Link(way.firstHop(), way.metric()));
			}
		});
		found = Collections.unmodifiableMap(routers);
		searching.publish(id, links);
		Set<Direction> faces = EnumSet.noneOf(Direction.class);
		for (MjSide side : searching.routedFaces(id)) {
			faces.add(LogisticsLevel.direction(side));
		}
		if (!faces.equals(routedFaces)) {
			routedFaces = Collections.unmodifiableSet(faces);
			sync();
		}
	}

	/** The next stack of the queue enters the pipe. */
	private void sendNext(UUID here) {
		Queued next = queue.poll();
		if (next != null) {
			RoutedTag tag = new RoutedTag(next.unassigned() ? null : here, next.destination(), next.mode(), false);
			count(1, 0, 0);
			enter(next.stack(), next.from(), 0, TransitRule.NORMAL_SPEED, tag);
		}
	}

	private void enter(ItemStack stack, Direction from, double progress, float speed, @Nullable RoutedTag tag) {
		TravelingItem<ItemStack> item = new TravelingItem<>(stack, speed, progress);
		item.setTag(tag);
		enter(item, from);
	}

	/**
	 * The pipe that gets an item with no destination: the best answer of the logics of the pipes
	 * reached from this one, the nearest first.
	 */
	private static SinkChooser.@Nullable Assigned choose(ServerLevel level, RouterNet net, UUID here, ItemKey item, int count, boolean excludeHere) {
		List<SinkChooser.Candidate> candidates = new ArrayList<>();
		for (UUID router : net.byCost(here)) {
			LogisticsPipeBlockEntity pipe = excludeHere && router.equals(here) ? null : LogisticsLevel.pipe(level, router);
			if (pipe != null) {
				boolean enabled = pipe.host.enabled();
				candidates.add(new SinkChooser.Candidate(router, enabled, enabled ? pipe.logic.sinks(item, count) : null));
			}
		}
		return SinkChooser.best(candidates);
	}

	@Override
	protected ItemPipeRule.Routing<ItemStack> routing() {
		return routing;
	}

	@Override
	protected boolean arrived(TravelingItem<ItemStack> item, Direction face) {
		return net != null && logic.takes(item, face);
	}

	/** Test only: how many times this pipe sent itself to the clients. */
	public int syncsForTest() {
		return syncs;
	}

	/**
	 * An item kept at the centre leaves the pipe's items and comes back in the same tick, which the
	 * item pipe takes for a change. Nothing is sent when that is all the items did: the client
	 * already holds the item still at the centre.
	 */
	@Override
	protected void sync() {
		if (routeWait > 0) {
			Map<TravelingItem<ItemStack>, Shown> now = new HashMap<>();
			for (TravelingItem<ItemStack> item : items()) {
				now.put(item, new Shown(item.exit(), item.stack().getCount()));
			}
			if (itemsTick && now.equals(shown)) {
				return;
			}
			shown = now;
		} else {
			shown = null;
		}
		syncs++;
		super.sync();
	}

	/**
	 * An item with no exit waits: only its stack is kept. One whose route may still appear stays in
	 * flight, whole, at the centre, and asks again in the next tick.
	 */
	@Override
	protected void held(TravelingItem<ItemStack> item) {
		if (kept.remove(item)) {
			enter(item, LogisticsLevel.direction(item.entry()));
			return;
		}
		buffer.add(item.stack());
		setChanged();
	}

	/** The stacks waiting in this pipe for want of an exit, the first to come first. Read only. */
	public List<ItemStack> waiting() {
		return buffer.contents();
	}

	/** The pipe is off while its gate holds the action {@link #DISABLE_ACTION_ID}. */
	@Override
	public void gateActions(List<Statements.Action> active) {
		enabled = active.stream().noneMatch(action -> action.id().equals(DISABLE_ACTION_ID));
	}

	/** The tag of an item; one that has none, new to the network, gets it here. */
	private static RoutedTag tagOf(TravelingItem<ItemStack> item) {
		if (item.tag() instanceof RoutedTag tag) {
			return tag;
		}
		RoutedTag tag = new RoutedTag();
		item.setTag(tag);
		return tag;
	}

	/** Decides for the items at the centre of this pipe. */
	private final class Centre implements ItemPipeRule.Routing<ItemStack> {
		@Override
		public float enteringSpeed(TravelingItem<ItemStack> item, float speed, boolean powered) {
			return TransitRule.speed(speed, item.tag() instanceof RoutedTag tag ? tag.mode() : TransportMode.UNKNOWN);
		}

		@Override
		public ItemPipeRule.@Nullable Decision route(TravelingItem<ItemStack> item, List<MjSide> open) {
			if (!(level instanceof ServerLevel serverLevel) || net == null || routerId == null) {
				return null;
			}
			RouterNet routers = net;
			UUID here = routerId;
			RoutedTag tag = tagOf(item);
			UUID before = tag.destination();
			if (routeWait > 0 && before != null && !before.equals(here) && routers.exit(here, before) == null) {
				kept.add(item);
				return new ItemPipeRule.Decision.Hold();
			}
			RouteDecision<MjSide> decision = RouteDecision.decide(tag, here, routes(routers), sinks(serverLevel, routers, here, item));
			if (decision instanceof RouteDecision.Exit<MjSide>(MjSide face) && !open.contains(face)) {
				decision = RouteDecision.withoutExit(tag);
			}
			boolean stays = decision instanceof RouteDecision.Hold || decision instanceof RouteDecision.Drop;
			if (before != null && (stays || !before.equals(tag.destination()))) {
				LogisticsPipeBlockEntity expecting = LogisticsLevel.pipe(serverLevel, before);
				if (expecting != null) {
					expecting.logic.lost(item.stack());
				}
			}
			item.setSpeed(TransitRule.speed(item.speed(), tag.mode()));
			return switch (decision) {
				case RouteDecision.Exit<MjSide> exit -> {
					if (!here.equals(tag.source())) {
						count(0, 0, 1);
					}
					yield new ItemPipeRule.Decision.Exit(exit.face());
				}
				case RouteDecision.Deliver<MjSide> deliver -> {
					// The original counts no arrival at a chassis.
					if (!logisticsKind.chassis()) {
						count(0, item.stack().getCount(), 0);
					}
					logic.arrived(item.stack());
					MjSide face = arrivalFace(serverLevel);
					yield face == null ? drop(item) : new ItemPipeRule.Decision.Exit(face);
				}
				case RouteDecision.Hold<MjSide> hold -> new ItemPipeRule.Decision.Hold();
				case RouteDecision.Drop<MjSide> drop -> drop(item);
			};
		}

		private static ItemPipeRule.Decision drop(TravelingItem<ItemStack> item) {
			item.setSpeed(TransitRule.dropSpeed(item.speed()));
			return new ItemPipeRule.Decision.Drop();
		}

		private static Routes<MjSide> routes(RouterNet net) {
			return new Routes<>() {
				@Override
				public List<UUID> byCost(UUID from) {
					return net.byCost(from);
				}

				@Override
				public @Nullable MjSide exit(UUID from, UUID to) {
					return net.exit(from, to);
				}
			};
		}

		private RouteDecision.Sinks sinks(ServerLevel serverLevel, RouterNet net, UUID here, TravelingItem<ItemStack> item) {
			return new RouteDecision.Sinks() {
				@Override
				public SinkChooser.@Nullable Assigned assign(boolean excludeHere) {
					ItemStack stack = item.stack();
					ItemKey key = ItemKey.of(stack);
					return key == null ? null : choose(serverLevel, net, here, key, stack.getCount(), excludeHere);
				}

				@Override
				public boolean stillWanted() {
					return logic.stillWants(item.stack());
				}
			};
		}

		/**
		 * The face an item sent to this pipe leaves by: the one a chassis points to; in any other
		 * pipe one of the connected inventories, with room or not, else of the arms that lead to no
		 * logistics pipe.
		 */
		private @Nullable MjSide arrivalFace(ServerLevel serverLevel) {
			if (logisticsKind.chassis()) {
				Direction target = host.target();
				return target == null ? null : LogisticsLevel.side(target);
			}
			List<MjSide> inventories = new ArrayList<>();
			List<MjSide> otherArms = new ArrayList<>();
			for (Direction face : Direction.values()) {
				if (!GenericPipeBlock.connects(serverLevel, worldPosition, LogisticsPipeBlockEntity.this.kind(), face)) {
					continue;
				}
				if (!(serverLevel.getBlockState(worldPosition.relative(face)).getBlock() instanceof GenericPipeBlock)) {
					inventories.add(LogisticsLevel.side(face));
				} else if (!routedFaces.contains(face)) {
					otherArms.add(LogisticsLevel.side(face));
				}
			}
			return TransitRule.arrivalFace(inventories, otherArms, bound -> serverLevel.getRandom().nextInt(bound));
		}
	}

	/** Besides the items in flight, the stacks that wait, the queued ones and what the logic holds. */
	@Override
	public void dropContents() {
		super.dropContents();
		if (level instanceof ServerLevel) {
			buffer.contents().forEach(this::drop);
			buffer = new TransitRule.Buffer<>();
			queue.forEach(queued -> drop(queued.stack()));
			queue.clear();
			logic.drops().forEach(this::drop);
		}
	}

	private void drop(ItemStack stack) {
		Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		// Data loaded over a pipe already in the network does not change who it is there.
		if (net == null) {
			routerId = input.read(ROUTER_ID_TAG, UUIDUtil.CODEC).orElse(null);
			routedFaces = faces(input.getByteOr(ROUTED_TAG, (byte) 0));
		}
		settling = PathSearch.DETECTION_FREQUENCY;
		routeWait = ROUTE_WAIT_TICKS;
		lifetime = new Counters(input.getLongOr(SENT_TAG, 0), input.getLongOr(RECEIVED_TAG, 0), input.getLongOr(RELAYED_TAG, 0));
		TransitRule.Buffer<ItemStack> waiting = new TransitRule.Buffer<>();
		input.listOrEmpty(BUFFER_TAG, ItemStack.CODEC).forEach(waiting::load);
		buffer = waiting;
		queue.clear();
		for (ValueInput entry : input.childrenListOrEmpty(QUEUE_TAG)) {
			entry.read(STACK_TAG, ItemStack.CODEC).ifPresent(stack -> queue.add(queued(entry, stack)));
		}
		logic.load(input.childOrEmpty(LOGIC_TAG));
	}

	private static Queued queued(ValueInput entry, ItemStack stack) {
		TransportMode mode = mode(entry);
		return new Queued(stack, entry.read(FROM_TAG, Direction.CODEC).orElse(Direction.UP),
				entry.read(DESTINATION_TAG, UUIDUtil.CODEC).orElse(null), mode == null ? TransportMode.UNKNOWN : mode,
				entry.getBooleanOr(UNASSIGNED_TAG, false));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable(ROUTER_ID_TAG, UUIDUtil.CODEC, routerId);
		output.putLong(SENT_TAG, lifetime.sent());
		output.putLong(RECEIVED_TAG, lifetime.received());
		output.putLong(RELAYED_TAG, lifetime.relayed());
		ValueOutput.TypedOutputList<ItemStack> waiting = output.list(BUFFER_TAG, ItemStack.CODEC);
		buffer.contents().forEach(waiting::add);
		ValueOutput.ValueOutputList entries = output.childrenList(QUEUE_TAG);
		for (Queued queued : queue) {
			ValueOutput entry = entries.addChild();
			entry.store(STACK_TAG, ItemStack.CODEC, queued.stack());
			entry.store(FROM_TAG, Direction.CODEC, queued.from());
			entry.storeNullable(DESTINATION_TAG, UUIDUtil.CODEC, queued.destination());
			entry.putString(MODE_TAG, queued.mode().name());
			if (queued.unassigned()) {
				entry.putBoolean(UNASSIGNED_TAG, true);
			}
		}
		logic.save(output.child(LOGIC_TAG));
	}

	/** The items in flight and the routed faces: the rest of the saved data stays on the server. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.remove(ROUTER_ID_TAG);
		for (String key : List.of(BUFFER_TAG, QUEUE_TAG, SENT_TAG, RECEIVED_TAG, RELAYED_TAG, LOGIC_TAG)) {
			tag.remove(key);
		}
		byte bits = 0;
		for (Direction face : routedFaces) {
			bits |= (byte) (1 << face.get3DDataValue());
		}
		tag.putByte(ROUTED_TAG, bits);
		return tag;
	}

	private static Set<Direction> faces(byte bits) {
		Set<Direction> faces = EnumSet.noneOf(Direction.class);
		for (Direction face : Direction.values()) {
			if ((bits & 1 << face.get3DDataValue()) != 0) {
				faces.add(face);
			}
		}
		return Collections.unmodifiableSet(faces);
	}

	/** The pipe as its logic sees it: apart from the block entity, whose own accessors may answer null. */
	private final class Host implements PipeHost {
		@Override
		public ServerLevel level() {
			if (level instanceof ServerLevel serverLevel) {
				return serverLevel;
			}
			throw new IllegalStateException("the pipe at " + worldPosition + " is in no server level");
		}

		@Override
		public BlockPos pos() {
			return worldPosition;
		}

		@Override
		public LogisticsPipeKind kind() {
			return logisticsKind;
		}

		@Override
		public boolean joined() {
			return net != null;
		}

		@Override
		public UUID routerId() {
			if (net == null || routerId == null) {
				throw notJoined();
			}
			return routerId;
		}

		@Override
		public RouterNet net() {
			if (net == null) {
				throw notJoined();
			}
			return net;
		}

		private IllegalStateException notJoined() {
			return new IllegalStateException("the pipe at " + worldPosition + " is not in the network");
		}

		@Override
		public boolean enabled() {
			return enabled;
		}

		@Override
		public void send(ItemStack stack, Direction from, @Nullable UUID destination, TransportMode mode) {
			queue(new Queued(stack.copy(), from, destination, mode, false));
		}

		@Override
		public void sendUnassigned(ItemStack stack, Direction from, TransportMode mode) {
			queue(new Queued(stack.copy(), from, null, mode, true));
		}

		private void queue(Queued queued) {
			if (!queued.stack().isEmpty()) {
				queue.add(queued);
				setChanged();
			}
		}

		@Override
		public void sendUnrouted(ItemStack stack, Direction from, float speed) {
			if (!stack.isEmpty()) {
				enter(stack.copy(), from, 0, speed, null);
			}
		}

		@Override
		public boolean hasDestination(ItemKey item, boolean allowDefault, boolean excludeHere) {
			SinkChooser.Assigned best = choose(level(), net(), routerId(), item, 1, excludeHere);
			return best != null && (allowDefault || !best.reply().isDefault());
		}

		@Override
		public void changed() {
			setChanged();
		}

		@Override
		public @Nullable Direction target() {
			BlockState state = getBlockState();
			return state.hasProperty(GenericPipeBlock.TARGET) ? state.getValue(GenericPipeBlock.TARGET).direction() : null;
		}
	}
}
