package com.goodoldtimes.logisticspipes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.ItemPipeRule;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RouteTable;
import com.goodoldtimes.logisticspipes.routing.RoutedTag;
import com.goodoldtimes.logisticspipes.routing.RouterNet;
import com.goodoldtimes.logisticspipes.routing.SinkChooser;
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
 * Saves {@code routerId} and {@code logic}, a child with the logic's own keys; the client gets none
 * of them. The update tag, and only it, carries {@code routed}, the {@link #routedFaces()} as a byte: bit n is the face n of {@link Direction}.
 */
public class LogisticsPipeBlockEntity extends ItemPipeBlockEntity {
	private static final String ROUTER_ID_TAG = "routerId";
	private static final String ROUTED_TAG = "routed";
	private static final String LOGIC_TAG = "logic";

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

	private final PipeHost host = new Host();
	private PipeLogic logic;
	/** The stacks of {@link PipeHost#send} and {@link PipeHost#sendUnassigned}, the next to enter first. */
	private final Deque<Queued> queue = new ArrayDeque<>();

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
		super.serverTick();
		// The tick may have taken the pipe out of the world, and so out of the network.
		if (net != null && RouterNet.due(serverLevel.getGameTime(), net.offset(id), !searched)) {
			searched = true;
			search(serverLevel, net, id);
		}
		if (net == null) {
			return;
		}
		sendNext(id);
		logic.tick();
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
			enter(next.stack(), next.from(), 0, ItemPipeRule.NORMAL_SPEED, tag);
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

	/** Besides the items in flight, what the logic holds. */
	@Override
	public void dropContents() {
		super.dropContents();
		if (level instanceof ServerLevel) {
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
		logic.load(input.childOrEmpty(LOGIC_TAG));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable(ROUTER_ID_TAG, UUIDUtil.CODEC, routerId);
		logic.save(output.child(LOGIC_TAG));
	}

	/** The items in flight and the routed faces: the rest of the saved data stays on the server. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.remove(ROUTER_ID_TAG);
		tag.remove(LOGIC_TAG);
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
			return true;
		}

		@Override
		public void send(ItemStack stack, Direction from, @Nullable UUID destination, TransportMode mode) {
			queue(new Queued(stack, from, destination, mode, false));
		}

		@Override
		public void sendUnassigned(ItemStack stack, Direction from, TransportMode mode) {
			queue(new Queued(stack, from, null, mode, true));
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
				enter(stack, from, 0, speed, null);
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
