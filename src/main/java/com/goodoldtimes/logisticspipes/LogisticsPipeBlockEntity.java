package com.goodoldtimes.logisticspipes;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RouteTable;
import com.goodoldtimes.logisticspipes.routing.RouterNet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
 * Saves {@code routerId}, which the client does not get. The update tag, and only it, carries
 * {@code routed}, the {@link #routedFaces()} as a byte: bit n is the face n of {@link Direction}.
 */
public class LogisticsPipeBlockEntity extends ItemPipeBlockEntity {
	private static final String ROUTER_ID_TAG = "routerId";
	private static final String ROUTED_TAG = "routed";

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

	public LogisticsPipeBlockEntity(BlockPos pos, BlockState state) {
		super(LogisticsBlocks.PIPE, pos, state);
		if (!(state.getBlock() instanceof LogisticsPipeBlock block)) {
			throw new IllegalArgumentException("a logistics pipe block entity on " + state);
		}
		this.logisticsKind = block.logisticsKind();
	}

	public LogisticsPipeKind logisticsKind() {
		return logisticsKind;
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
		net = joining;
		left = false;
		return id;
	}

	/** Leaves the network, if it is in it; a pipe that ticks again joins again, under the same id. */
	void leaveNet() {
		if (net != null && routerId != null) {
			net.leave(routerId);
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

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		// Data loaded over a pipe already in the network does not change who it is there.
		if (net == null) {
			routerId = input.read(ROUTER_ID_TAG, UUIDUtil.CODEC).orElse(null);
			routedFaces = faces(input.getByteOr(ROUTED_TAG, (byte) 0));
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable(ROUTER_ID_TAG, UUIDUtil.CODEC, routerId);
	}

	/** The saved data without the router id, which stays on the server, and with the routed faces. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.remove(ROUTER_ID_TAG);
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
}
