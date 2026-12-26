package com.goodoldtimes.redpower;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.Feeds.Feed;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.redstone.Redstone;

/**
 * A level as {@link SignalEngine} sees it: its nodes are the cores of {@link MicroHostBlockEntity} that are a
 * {@link SignalNode}, and what a {@link PlainNode} gives. Nothing here loads a chunk: what a line or a part has from a
 * chunk that is not loaded it keeps ({@link #held}), and that is worked out at the end of the tick in which the chunk loads.
 *
 * <p>Two rules keep it so. Inside the event of a chunk that loads or leaves, which the game sends from the middle of its
 * own loop over the chunks, nothing of the world is read: the event is noted, and a node knows by itself where its signal
 * came from ({@link Feeds}). And a block of the game is asked only through a {@link LoadedLevel}, or told of a change only
 * with all that it may look at loaded ({@link #tell}).
 *
 * <p>On the client there is no node.
 */
public final class WireWorld implements SignalWorld {
	/**
	 * The block entity of a plain block, one with no covers, that can be a node of the wire network. The node is a machine
	 * and never a {@link SignalNode.Wire}: the strength of a wire is kept and told only for the cores of
	 * {@link MicroHostBlockEntity}. It does not remember what it had from a chunk that is not there: it reads again at its
	 * next notice.
	 */
	public interface PlainNode {
		/** Null when it is, right now, a block of the game like any other. */
		@Nullable SignalNode signalNode();
	}

	private static final Map<ServerLevel, WireWorld> WORLDS = new HashMap<>();
	private static final WireWorld CLIENT = new WireWorld(null);
	private static final int LAST_IN_CHUNK = 15;
	/** How far a node reads: a source on the other side of the solid block it lies on. */
	private static final int REACH = 2;
	private static final int FLOOR = 0;
	private static final int ALL_PLACES = WireMask.ALL_EDGES | WireMask.ALL_CENTRES;
	/** How far a wire that changed is heard, in steps along the axes: 63 positions. */
	private static final int NOTICE_STEPS = 3;

	private final @Nullable ServerLevel level;
	/** What a block of the game is asked with. */
	private final @Nullable LoadedLevel view;
	/** The cells near the border of their chunk that came from disk since the last tick ended. */
	private final Set<BlockPos> loaded = new LinkedHashSet<>();
	/** The chunks that arrived and whose surroundings were not looked at yet. */
	private final Set<ChunkPos> arrived = new LinkedHashSet<>();
	/** The positions to tell once the engine is done, each with the block that changed near it. */
	private final Map<BlockPos, Block> untold = new LinkedHashMap<>();
	/** The dust whose level was changed in silence, each with the level that the game last heard of. */
	private final Map<BlockPos, Integer> dustBefore = new LinkedHashMap<>();
	/** {@link #besideFallenDust} */
	private final Set<Cell> besideFallen = new LinkedHashSet<>();
	/** The nodes to try when the tick ends, if they are weak wires: those that dust asked ({@link #noteAsked}) and those that came from disk. */
	private final Set<BlockPos> asked = new LinkedHashSet<>();
	/** The dust to follow when the tick ends: {@link #noteDust}. */
	private final Set<BlockPos> noted = new LinkedHashSet<>();
	/** The chunks where a node was since the level was loaded: only dust near one is followed. */
	private final Set<ChunkPos> nodeChunks = new HashSet<>();
	/** The chunk that {@link #isNearNodes} was last asked about, and its answer: dust is told in bursts. */
	private long askedChunk = ChunkPos.INVALID_CHUNK_POS;
	private boolean nearNodes;
	/** The cells whose strength changed since the last tick ended. */
	private final Set<BlockPos> changedNow = new HashSet<>();
	/**
	 * Blocks of the game that heard of no change yet, being in a chunk that is not there or too near one, each with the
	 * block that changed; and lit dust that could not be worked out. They are told when that chunk comes, also if theirs left
	 * meanwhile, but not once the server stopped.
	 */
	private final Map<BlockPos, Block> waiting = new LinkedHashMap<>();
	/** Of those, the ones beside which a shape changed. */
	private final Set<BlockPos> waitingShapes = new LinkedHashSet<>();
	/** The chunks that left since the last tick ended, though the game may still give them. */
	private final Set<ChunkPos> leaving = new HashSet<>();
	private boolean settling;
	/** Always the same object, by which the engine knows it was asked for already. */
	private final Runnable tellTheGame = this::tellTheGame;

	private WireWorld(@Nullable ServerLevel level) {
		this.level = level;
		this.view = level == null ? null : new LoadedLevel(level);
	}

	/** Always the same one for a level: by that the engine knows a cell already waiting. */
	public static WireWorld of(Level level) {
		return level instanceof ServerLevel server ? WORLDS.computeIfAbsent(server, WireWorld::new) : CLIENT;
	}

	static void forget(ServerLevel level) {
		WORLDS.remove(level);
	}

	public static Cell cell(BlockPos pos) {
		return new Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	public static BlockPos pos(Cell cell) {
		return new BlockPos(cell.x(), cell.y(), cell.z());
	}

	/** What a node calls when it came back from disk. It only takes note, as the chunk may still be loading. */
	public void noteLoaded(BlockPos pos) {
		if (level == null) {
			return;
		}
		noteNode(pos);
		// It may have been saved lit by dust that only it was lighting.
		asked.add(pos.immutable());
		if (isAtBorder(pos)) {
			loaded.add(pos.immutable());
		}
	}

	/** A chunk can be read from now on, or in a moment: only noted, as it may still be loading. */
	void noteArrived(ChunkPos chunk) {
		leaving.remove(chunk);
		arrived.add(chunk);
	}

	/** Its nodes, and those around, know what they had from the other side: nothing is looked at here. */
	void noteGone(ChunkPos chunk) {
		arrived.remove(chunk);
		leaving.add(chunk);
	}

	/** Everything that waits for the end of a tick, in every level. */
	public static void endOfTick(MinecraftServer server) {
		// A copy: what is told may be the first wire of another level.
		List.copyOf(WORLDS.values()).forEach(world -> {
			world.followNoted();
			world.settleAsked();
			world.healBorders();
		});
	}

	/**
	 * What a wire or an array cell of strength 1 to 14 calls whenever it gives signal: it takes note when who asks is dust working out its
	 * own level, and only then does the game's dust say that it is no signal source ({@link RedstoneWireBlock}, whose
	 * {@code isSignalSource} answers the field that {@code getBlockSignal} turns off meanwhile). That is all there is to
	 * see of a loop of dust and wire whose source left the dust: the dust finds the block of the wire powered still, does
	 * not change and tells nobody.
	 */
	void noteAsked(BlockPos pos) {
		if (level == null || isDustAsked()) {
			return;
		}
		if (settling) {
			// It holds dust up while the engine tries another network: it may have its strength from that same dust.
			besideFallen.add(cell(pos));
			return;
		}
		noteNode(pos);
		asked.add(pos.immutable());
	}

	/**
	 * What the game's dust calls when it loses level, is taken away, or is told of a change and stays lit. A loop of dust
	 * and wire may be fed through a line of dust whose far end alone hears that the source went: the dust of the loop does
	 * not change, and asks no wire. Nor does that far end change when the loop gives it more than the source did.
	 */
	public static void noteDust(Level level, BlockPos pos) {
		if (level instanceof ServerLevel server) {
			WireWorld world = WORLDS.get(server);
			// What falls while the engine tries a network may come back within the call: tellTheGame notes what did not.
			if (world != null && !world.settling && world.isNearNodes(pos)) {
				world.noted.add(pos.immutable());
			}
		}
	}

	private void noteNode(BlockPos pos) {
		if (nodeChunks.add(ChunkPos.containing(pos))) {
			askedChunk = ChunkPos.INVALID_CHUNK_POS;
		}
	}

	/** Whether a node may be close enough for {@link #followNoted} to reach it, 17 blocks: by chunks, so a little farther too. */
	private boolean isNearNodes(BlockPos pos) {
		if (nodeChunks.isEmpty()) {
			return false;
		}
		int x = SectionPos.blockToSectionCoord(pos.getX());
		int z = SectionPos.blockToSectionCoord(pos.getZ());
		long chunk = ChunkPos.pack(x, z);
		if (chunk != askedChunk) {
			askedChunk = chunk;
			nearNodes = false;
			for (int besideX = x - 2; besideX <= x + 2; besideX++) {
				for (int besideZ = z - 2; besideZ <= z + 2; besideZ++) {
					nearNodes |= nodeChunks.contains(new ChunkPos(besideX, besideZ));
				}
			}
		}
		return nearNodes;
	}

	/**
	 * From the dust noted, and the dust beside it that is still lit, up to what holds that: from each to those one level
	 * higher, so 14 steps at most, as far as dust 15. There what gives the signal is asked for it, and a wire asked by
	 * dust takes note ({@link #noteAsked}). A wire gives dust 15 or nothing, so dust below that with none higher beside it
	 * has another source.
	 */
	private void followNoted() {
		if (noted.isEmpty()) {
			return;
		}
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> next = new ArrayDeque<>();
		for (BlockPos pos : noted) {
			if (seen.add(pos)) {
				next.add(pos);
			}
			for (BlockPos beside : besideDust(pos)) {
				if (seen.add(beside)) {
					next.add(beside);
				}
			}
		}
		noted.clear();
		while (!next.isEmpty()) {
			BlockPos pos = next.remove();
			int strength = isDust(pos) ? dustLevel(pos) : 0;
			if (strength == 0) {
				continue;
			}
			if (!canWorkOut(pos)) {
				waiting.put(pos, Blocks.AIR);
				continue;
			}
			if (strength == Redstone.SIGNAL_MAX) {
				levelWithoutDust(pos);
				continue;
			}
			for (BlockPos read : dustRead(pos)) {
				if (dustLevel(read) > strength && seen.add(read)) {
					next.add(read);
				}
			}
		}
	}

	/** The twelve positions where dust that reads this one, or is read by it, may lie. */
	private static List<BlockPos> besideDust(BlockPos pos) {
		List<BlockPos> beside = new ArrayList<>(12);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int up = -1; up <= 1; up++) {
				beside.add(pos.relative(side).above(up));
			}
		}
		return beside;
	}

	/**
	 * Has the engine try the networks that dust asked in this tick. A wire that changed in it waits for the next: the engine
	 * looked at its dust then, and it was asked by the dust it had just lit, as at each beat of a clock that goes through
	 * dust and wire. None waits for ever: a wire this weak does not rise for long, and when it falls the engine tries it.
	 *
	 * <p>What it costs: a block that changes beside dust that a wire reads or lights, with nothing wrong, has that network
	 * worked out once at the end of the tick, however many of its wires were asked. Its dust goes out and comes back
	 * within the call, and nobody is told.
	 */
	private void settleAsked() {
		List<BlockPos> wires = List.copyOf(asked);
		Set<BlockPos> changed = Set.copyOf(changedNow);
		// What is asked or changed from here on counts for the next tick.
		changedNow.clear();
		for (BlockPos pos : wires) {
			// Gone already when its network was tried for another of its wires.
			if (!asked.remove(pos)) {
				continue;
			}
			if (changed.contains(pos) || changedNow.contains(pos)) {
				asked.add(pos);
			} else if (isWeak(node(cell(pos)))) {
				SignalEngine.settle(this, cell(pos));
			}
		}
	}

	/** Whether a wire is lit, and no more than dust may light it. */
	private static boolean isWeak(@Nullable SignalNode node) {
		if (node instanceof SignalNode.Wire wire) {
			for (int net = 0; net < wire.nets().length; net++) {
				int strength = wire.strength(net, 0);
				if (strength > 0 && strength < Redstone.SIGNAL_MAX) {
					return true;
				}
			}
		}
		return false;
	}

	private void healBorders() {
		for (ChunkPos chunk : List.copyOf(arrived)) {
			if (chunkNow(chunk.x(), chunk.z()) != null) {
				arrived.remove(chunk);
				loaded.addAll(nodesAround(chunk));
				tellWaiting();
			}
		}
		leaving.clear();
		if (loaded.isEmpty()) {
			return;
		}
		List<BlockPos> cells = List.copyOf(loaded);
		// All of them before the first change.
		cells.forEach(this::learn);
		loaded.clear();
		for (BlockPos pos : cells) {
			if (host(pos) != null) {
				heal(cell(pos));
			}
		}
	}

	/** The level of dust may be wrong, and what it feeds with it: told, it falls or stays, and is followed either way ({@link #noteDust}). */
	private void tellWaiting() {
		List<BlockPos> shapes = waitingShapes.stream().filter(this::mayHear).toList();
		shapes.forEach(waitingShapes::remove);
		for (BlockPos pos : shapes) {
			BlockState state = blockNow(pos);
			Block.updateOrDestroy(state, Block.updateFromNeighbourShapes(state, level, pos), level, pos, Block.UPDATE_ALL);
		}
		for (BlockPos pos : waiting.keySet().stream().filter(this::mayHear).toList()) {
			// Dust not from dust: with the redstone experiment on, it does not listen to it.
			Block source = waiting.remove(pos);
			tell(pos, isDust(pos) ? Blocks.AIR : source);
		}
	}

	/**
	 * Tells a block that one near it changed. A block of the game looks around itself then, and would load what is not
	 * there: beside such a chunk it hears of it when that comes. Our own look with care.
	 */
	void tell(BlockPos pos, Block source) {
		BlockState state = blockNow(pos);
		if (state != null && state.isAir()) {
			return;
		}
		if (state != null && state.is(Blocks.REDSTONE_WIRE) && canWorkOut(pos) && isTrailNearMissing(pos)) {
			tellDustQuietly(pos.immutable());
		} else if (state != null && mayTell(state, pos)) {
			level.neighborChanged(pos.immutable(), source, null);
		} else if (!level.isOutsideBuildHeight(pos)) {
			waiting.put(pos.immutable(), source);
		}
	}

	/**
	 * Whether all that a block looks at when it is told is there: for dust, whose shape and level go two blocks far, all of
	 * that; for another of the game, what may give it signal, and what may give it to the block above, which a piston, a
	 * dispenser and a door look at too.
	 */
	private boolean mayTell(BlockState state, BlockPos pos) {
		if (state.getBlock() instanceof MicroHostBlock) {
			return true;
		}
		if (state.is(Blocks.REDSTONE_WIRE)) {
			return canWorkOut(pos);
		}
		if (state.is(Blocks.PISTON_HEAD)) {
			// It hands the notice on to its piston.
			BlockPos piston = pos.relative(state.getValue(BlockStateProperties.FACING).getOpposite());
			BlockState there = blockNow(piston);
			return there != null && (there.is(Blocks.PISTON_HEAD) || mayTell(there, piston));
		}
		boolean isUpperHalf = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
		// Dust behind a solid block looks three blocks far.
		return isThereAround(pos, REACH + 1) || giversAreThere(pos) && giversAreThere(isUpperHalf ? pos.below() : pos.above());
	}

	/** Whether the blocks around a position are there, with what each asks before it answers: a solid one its own neighbours. */
	private boolean giversAreThere(BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (isMissing(beside) || dustLooksOut(beside)) {
				return false;
			}
			for (Direction further : isConductor(beside) ? Direction.values() : new Direction[0]) {
				BlockPos giver = beside.relative(further);
				if (isMissing(giver) || dustLooksOut(giver)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether there is dust whose shape hangs on a chunk that is not there: it looks at its four sides before it gives signal. */
	private boolean dustLooksOut(BlockPos pos) {
		return isDust(pos) && Direction.Plane.HORIZONTAL.stream().anyMatch(side -> isMissing(pos.relative(side)));
	}

	private boolean mayHear(BlockPos pos) {
		BlockState state = blockNow(pos);
		return state != null && mayTell(state, pos);
	}

	/** Whether a line of dust from here may reach dust that looks into a chunk that is not there. */
	private boolean isTrailNearMissing(BlockPos pos) {
		int far = Redstone.SIGNAL_MAX + REACH;
		for (int x = -far; x <= far; x += far) {
			for (int z = -far; z <= far; z += far) {
				if (isMissing(pos.offset(x, 0, z))) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * What the game does for dust that is told, but its whole trail at once and in silence: the game goes from dust to dust,
	 * and the last would load the chunk beside it.
	 */
	private void tellDustQuietly(BlockPos pos) {
		if (dustLevel(pos) == rightLevel(pos)) {
			noteDust(level, pos);
			return;
		}
		workOutTrails(List.of(pos));
		SignalEngine.whenSettled(tellTheGame);
		// Outside a call of the engine, nothing else has it end one.
		SignalEngine.changed(this, cell(pos));
	}

	/** Shows the shape of a block to its six neighbours, with the same care; on a client as the game does. */
	static void tellShape(Level level, BlockPos pos, BlockState state, int flags) {
		if (level instanceof ServerLevel) {
			of(level).tellShape(pos, state, flags);
		} else {
			state.updateNeighbourShapes(level, pos, flags);
		}
	}

	private void tellShape(BlockPos pos, BlockState state, int flags) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			BlockState there = blockNow(beside);
			if (there != null && (there.isAir() || mayTell(there, beside))) {
				level.neighborShapeChanged(side.getOpposite(), beside, pos, state, flags, Block.UPDATE_LIMIT);
			} else if (!level.isOutsideBuildHeight(beside)) {
				waitingShapes.add(beside);
			}
		}
	}

	/** The nodes that read a chunk from the loaded chunks around it, and its own that read those: they may come back from memory. */
	private List<BlockPos> nodesAround(ChunkPos chunk) {
		List<BlockPos> nodes = new ArrayList<>();
		for (int x = chunk.x() - 1; x <= chunk.x() + 1; x++) {
			for (int z = chunk.z() - 1; z <= chunk.z() + 1; z++) {
				LevelChunk beside = chunkNow(x, z);
				if (beside == null) {
					continue;
				}
				beside.getBlockEntities().forEach((pos, entity) -> {
					if (entity instanceof MicroHostBlockEntity host && host.core() instanceof SignalNode && isAtBorder(pos) && reads(pos, chunk)) {
						nodes.add(pos);
					}
				});
			}
		}
		return nodes;
	}

	// ---- what came from a chunk that is not there ----

	@Override
	public boolean remembers(Cell cell) {
		return level != null && isAtBorder(cell.x(), cell.z());
	}

	@Override
	public void fed(Cell cell, int net, int channel, int strength, int places, int around) {
		BlockPos pos = pos(cell);
		MicroHostBlockEntity host = host(pos);
		if (host == null || !(host.core() instanceof SignalNode.Wire wire)) {
			return;
		}
		Feeds feeds = feeds(host);
		feeds.known = true;
		long behind = 0;
		for (Direction face : Direction.values()) {
			if ((places >> WireMask.CENTRES + face.get3DDataValue() & 1) != 0 && liesOn(cell, face)) {
				behind |= Feed.behind(face.get3DDataValue(), powering(pos.relative(face), face, true, giversBehind(feeds, face)));
			}
		}
		Feed held = isBesideMissing(pos) ? held(cell, wire, feeds, net, channel) : Feed.NONE;
		feeds.put(net, channel, new Feed(strength, places, around, behind), held);
	}

	private static Feeds feeds(MicroHostBlockEntity host) {
		if (host.feeds == null || host.feeds.core != host.core()) {
			host.feeds = new Feeds(host.core(), host.core() instanceof SignalNode.Wire wire ? wire.nets().length : 0);
		}
		return host.feeds;
	}

	/**
	 * What a network had from beyond, it keeps. It ends when that chunk comes, and then only a true change is told; or when
	 * the wire opens to that side no more.
	 */
	@Override
	public int held(Cell cell, int net, int channel) {
		BlockPos pos = pos(cell);
		if (!isBesideMissing(pos)) {
			return 0;
		}
		MicroHostBlockEntity host = host(pos);
		if (host == null || !(host.core() instanceof SignalNode.Wire wire)) {
			return 0;
		}
		learn(pos);
		return held(cell, wire, feeds(host), net, channel).strength();
	}

	private Feed held(Cell cell, SignalNode.Wire wire, Feeds feeds, int net, int channel) {
		Feed last = beyond(cell, wire, net, feeds.now(net, channel));
		Feed before = beyond(cell, wire, net, feeds.held(net, channel));
		return last.strength() >= before.strength() ? last : before;
	}

	/** Of what gave a strength, the part that is not there now. */
	private Feed beyond(Cell cell, SignalNode.Wire wire, int net, Feed feed) {
		if (feed.isNone()) {
			return Feed.NONE;
		}
		int open = wire.nets()[net] & wire.offered();
		int places = 0;
		int around = 0;
		long behind = 0;
		for (int left = feed.places() & open; left != 0; left &= left - 1) {
			int place = Integer.numberOfTrailingZeros(left);
			Direction towards = Direction.from3DDataValue(WireMask.towards(place));
			BlockPos beside = pos(cell).relative(towards);
			if (place >= WireMask.CENTRES && liesOn(cell, towards)) {
				int givers = missing(beside, feed.behind(towards.get3DDataValue()));
				behind |= Feed.behind(towards.get3DDataValue(), givers);
				places |= givers == 0 ? 0 : 1 << place;
			} else if (isMissing(beside)) {
				places |= 1 << place;
			}
		}
		for (int left = feed.around() & open; left != 0; left &= left - 1) {
			int place = Integer.numberOfTrailingZeros(left);
			Cell corner = cell.at(WireMask.towards(place));
			if (isMissing(pos(corner)) || isMissing(pos(around(cell, place))) && cornerOpen(corner, place / 4, WireMask.towards(place))) {
				around |= 1 << place;
			}
		}
		return places == 0 && around == 0 ? Feed.NONE : new Feed(feed.strength(), places, around, behind);
	}

	/** Of what gave signal to a block, or through it, the part that is not there now: all of it when the block is not. */
	private int missing(BlockPos block, int givers) {
		if (isMissing(block)) {
			return givers;
		}
		int missing = 0;
		if (givers != 0 && isConductor(block)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				missing |= isMissing(block.relative(side)) ? givers & 1 << side.get3DDataValue() : 0;
			}
		}
		return missing;
	}

	/**
	 * Of a wire that came from disk, which does not know where its strength came from: what nothing loaded explains may have
	 * come from any chunk that is not there and that it reads. Done before anything changes near it.
	 */
	private void learn(BlockPos pos) {
		MicroHostBlockEntity host = loaded.contains(pos) ? host(pos) : null;
		if (host == null || !(host.core() instanceof SignalNode.Wire wire) || feeds(host).known) {
			return;
		}
		Feeds feeds = feeds(host);
		feeds.known = true;
		Cell cell = cell(pos);
		SignalEngine.unexplained(this, cell, (net, places, channel, strength) ->
				feeds.put(net, channel, null, beyond(cell, wire, net, mayFeed(cell, wire, places, strength))));
	}

	/**
	 * What may have given a strength to a network with these places: a side on which it was joined when it was saved, or, for
	 * a wire on a block, that block. The block counts only when nothing else could be the source: it gives full strength,
	 * and so does no wire, so the wire has to be full and joined to wires alone. A wire along a missing chunk that lost its
	 * source would stay lit by its floor otherwise. When in doubt it goes out.
	 */
	private Feed mayFeed(Cell cell, SignalNode.Wire wire, int places, int strength) {
		if (!(wire instanceof WireCore core)) {
			return new Feed(strength, places, 0, 0);
		}
		int floors = 0;
		long behind = 0;
		for (Direction face : Direction.values()) {
			if (liesOn(cell, face)) {
				floors |= 1 << WireMask.CENTRES + face.get3DDataValue();
				behind |= Feed.behind(face.get3DDataValue(), Feeds.ANY & ~(1 << face.getOpposite().get3DDataValue()));
			}
		}
		int joined = places & core.connected() & ~floors;
		boolean byFloor = strength == SignalEngine.FULL;
		for (int left = joined; left != 0; left &= left - 1) {
			byFloor &= node(cell.at(WireMask.towards(Integer.numberOfTrailingZeros(left)))) instanceof SignalNode.Wire;
		}
		return new Feed(strength, byFloor ? joined | floors : joined, places & core.connectedOutside(), byFloor ? behind : 0);
	}

	/**
	 * Whether a side of a part has signal: what gives it now, or gave it and is not there. A part that came from disk knows
	 * that the side was lit and not by what.
	 *
	 * @param givers what gives it now, as {@link Feeds#sides}
	 */
	boolean isLit(FacePartCore part, MicroHostBlockEntity host, int local, int givers) {
		BlockPos pos = host.getBlockPos();
		if (level == null || !isAtBorder(pos) || SignalEngine.searching()) {
			return givers != 0;
		}
		int side = part.worldFace(local);
		Direction towards = Direction.from3DDataValue(side);
		int[] sides = feeds(host).sides;
		int before = sides[side];
		if (before == Feeds.UNKNOWN) {
			before = givers == 0 && (part.litInputs() & local) != 0 ? Feeds.ANY & ~(1 << towards.getOpposite().get3DDataValue()) : 0;
		}
		sides[side] = givers | missing(pos.relative(towards), before);
		return sides[side] != 0;
	}

	/** The sides of a part point elsewhere: what one had from a chunk that is there now counts only when it is read again. */
	void sidesMoved(MicroHostBlockEntity host) {
		if (level == null || !isAtBorder(host.getBlockPos())) {
			return;
		}
		int[] sides = feeds(host).sides;
		for (Direction side : Direction.values()) {
			int givers = sides[side.get3DDataValue()];
			sides[side.get3DDataValue()] = givers == Feeds.UNKNOWN ? 0 : missing(host.getBlockPos().relative(side), givers);
		}
	}

	/** What gave signal to a side of a part, as far as it is known. */
	private int giversOf(BlockPos part, Direction side) {
		MicroHostBlockEntity host = remembers(cell(part)) ? host(part) : null;
		if (host == null || !(host.core() instanceof FacePartCore core)) {
			return 0;
		}
		int givers = feeds(host).sides[side.get3DDataValue()];
		return givers != Feeds.UNKNOWN ? givers : core.wasLit(side) ? Feeds.ANY : 0;
	}

	/** What gave signal to the block that a wire lies on. */
	private static int giversBehind(Feeds feeds, Direction face) {
		int side = face.get3DDataValue();
		return feeds.now(0, 0).behind(side) | feeds.held(0, 0).behind(side);
	}

	private boolean isMissing(BlockPos pos) {
		return chunkNow(pos) == null;
	}

	/** Whether a chunk that a node may read is not there. */
	private boolean isBesideMissing(BlockPos pos) {
		return level != null && isAtBorder(pos) && (isMissing(pos.offset(-REACH, 0, -REACH)) || isMissing(pos.offset(REACH, 0, -REACH))
				|| isMissing(pos.offset(-REACH, 0, REACH)) || isMissing(pos.offset(REACH, 0, REACH)));
	}

	private static boolean reads(BlockPos pos, ChunkPos chunk) {
		int x = pos.getX() - chunk.getMinBlockX();
		int z = pos.getZ() - chunk.getMinBlockZ();
		return x >= -REACH && x <= LAST_IN_CHUNK + REACH && z >= -REACH && z <= LAST_IN_CHUNK + REACH;
	}

	/** Null while the chunk is not there; never waits for it, as asking whether it has a ticket would make the next read do. */
	@Nullable LevelChunk chunkNow(int x, int z) {
		return !leaving.isEmpty() && leaving.contains(new ChunkPos(x, z)) ? null : level.getChunkSource().getChunkNow(x, z);
	}

	private @Nullable LevelChunk chunkNow(BlockPos pos) {
		return level == null ? null : chunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
	}

	/** The block at a position; null while its chunk is not there. Every reading of the world here goes this way. */
	private @Nullable BlockState blockNow(BlockPos pos) {
		LevelChunk chunk = chunkNow(pos);
		return chunk == null ? null : chunk.getBlockState(pos);
	}

	/** The wires on both sides of a border see each other again, and then their strengths agree. */
	private void heal(Cell cell) {
		if (node(cell) instanceof WireCore wire) {
			wire.rejoinMasks();
			for (Cell other : joinedCells(cell)) {
				if (node(other) instanceof WireCore beyond) {
					beyond.rejoinMasks();
				}
			}
		}
		SignalEngine.changed(this, cell);
		// It agrees with dust that may be lit by nothing but the wire.
		asked.add(pos(cell));
		// The engine tells what is joined to the cell, and not the part itself, which has its inputs to read again.
		if (node(cell) instanceof FacePartCore part) {
			part.besideArrived();
		}
	}

	private static boolean isAtBorder(BlockPos pos) {
		return isAtBorder(pos.getX(), pos.getZ());
	}

	private static boolean isAtBorder(int blockX, int blockZ) {
		int x = blockX & LAST_IN_CHUNK;
		int z = blockZ & LAST_IN_CHUNK;
		return x < REACH || x > LAST_IN_CHUNK - REACH || z < REACH || z > LAST_IN_CHUNK - REACH;
	}

	private @Nullable MicroHostBlockEntity host(BlockPos pos) {
		return level != null && view.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host : null;
	}

	@Override
	public @Nullable SignalNode node(Cell cell) {
		return node(pos(cell));
	}

	private @Nullable SignalNode node(BlockPos pos) {
		BlockEntity entity = level == null ? null : view.getBlockEntity(pos);
		if (entity instanceof MicroHostBlockEntity host) {
			return host.core() instanceof SignalNode node ? node : null;
		}
		return entity instanceof PlainNode plain ? plain.signalNode() : null;
	}

	/**
	 * What a {@link PlainNode} calls after it is placed, is removed or changes what it offers or gives: the signal network
	 * first, then the 63 blocks around, as a part on a face does. Nothing happens while its chunk is not there.
	 */
	public static void plainNodeChanged(ServerLevel level, BlockPos pos) {
		WireWorld world = of(level);
		BlockState state = world.blockNow(pos);
		if (state != null) {
			SignalEngine.changed(world, cell(pos));
			MicroHostBlockEntity.notifyAround(level, pos, state.getBlock());
		}
	}

	/**
	 * Dust gives its level, whichever way it points; any other source of the game is full however weak, a comparator at 1
	 * too ({@code TileRedwire.java:93}). Only what the wire is joined to counts, but for the block that red alloy lies on.
	 */
	@Override
	public int outside(Cell cell, int place) {
		Direction towards = Direction.from3DDataValue(WireMask.towards(place));
		BlockPos pos = pos(cell).relative(towards);
		BlockState state = blockNow(pos);
		if (state == null) {
			return 0;
		}
		if (state.is(Blocks.REDSTONE_WIRE)) {
			return state.getValue(RedstoneWireBlock.POWER);
		}
		MicroHostBlockEntity host = remembers(cell) ? host(pos(cell)) : null;
		Feeds before = host == null ? null : feeds(host);
		if (place == WireMask.CENTRES + towards.get3DDataValue() && liesOn(cell, towards)) {
			return powering(pos, towards, false, before == null ? 0 : giversBehind(before, towards)) != 0 ? SignalEngine.FULL : 0;
		}
		if ((offeredByTheGame(pos, towards.get3DDataValue()) & 1 << place) == 0) {
			return 0;
		}
		boolean gave = before != null && ((before.now(0, 0).places() | before.held(0, 0).places()) >> place & 1) != 0;
		return signalFrom(state, pos, towards, gave) ? SignalEngine.FULL : 0;
	}

	/**
	 * What powers the block that a wire lies on, as {@link Feed#behind}: the block itself, or, when it is solid, what gives
	 * strong power to it from its other five sides, dust and our wires left out, or a wire would hold itself up through it.
	 * The game's own answer counts them ({@code RedPowerLib.java:151-181}).
	 *
	 * @param towards from the wire to the block
	 * @param all whether all that power it are wanted, and not just the first
	 * @param before what did when it was last looked at
	 */
	private int powering(BlockPos pos, Direction towards, boolean all, int before) {
		BlockState state = blockNow(pos);
		if (state == null) {
			return 0;
		}
		int givers = signalFrom(state, pos, towards, (before & Feeds.ITSELF) != 0) ? Feeds.ITSELF : 0;
		// Covers that fill their block still let no signal through.
		if (givers != 0 && !all || state.getBlock() instanceof MicroHostBlock || !isConductor(pos)) {
			return givers;
		}
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			BlockState there = side == towards.getOpposite() ? null : blockNow(beside);
			if (there != null && !there.is(Blocks.REDSTONE_WIRE) && !(node(cell(beside)) instanceof SignalNode.Wire)
					&& strongSignal(there, beside, side, (before >> side.get3DDataValue() & 1) != 0)) {
				givers |= 1 << side.get3DDataValue();
				if (!all) {
					return givers;
				}
			}
		}
		return givers;
	}

	/** The strong power of a block; while it cannot be known, for a chunk that it looks into, what it was. */
	private boolean strongSignal(BlockState state, BlockPos pos, Direction towards, boolean before) {
		view.missed();
		boolean gives = state.getDirectSignal(view, pos, towards) > 0;
		if (!view.missed()) {
			return gives;
		}
		if (state.is(Blocks.REDSTONE_WIRE)) {
			// Its state has the shape it had.
			return isDustAsked() && state.getValue(RedstoneWireBlock.POWER) > 0 && towards != Direction.DOWN
					&& (towards == Direction.UP || state.getValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(towards.getOpposite())).isConnected());
		}
		return before;
	}

	/** False while the game works out the level of dust, which then gives none. */
	private static boolean isDustAsked() {
		return Blocks.REDSTONE_WIRE.defaultBlockState().isSignalSource();
	}

	/**
	 * What gives signal to a part from a block of the game beside it, as {@link Feeds#sides}: the block's own weak power; or,
	 * for a solid block, strong power from one of its other five sides ({@code RedPowerLib.java:169-181}), never from the
	 * part's, or the part would read its own output back; or, for dust beside the part, any level, pointing at it or not (190).
	 *
	 * @param side from the part to that block
	 */
	int givenByTheGame(BlockPos part, Direction side) {
		BlockPos pos = part.relative(side);
		BlockState state = blockNow(pos);
		if (state == null || state.isAir()) {
			return 0;
		}
		if (state.is(Blocks.REDSTONE_WIRE)) {
			return state.getValue(RedstoneWireBlock.POWER) > 0 && (side.getAxis().isHorizontal() || side == Direction.UP && isDustAsked())
					? Feeds.ITSELF : 0;
		}
		int before = giversOf(part, side);
		view.missed();
		boolean gives = state.getSignal(view, pos, side) > 0;
		if (view.missed() ? (before & Feeds.ITSELF) != 0 : gives) {
			return Feeds.ITSELF;
		}
		int givers = 0;
		// Covers that fill their block still let no signal through: 1.2.5 has them for no solid block.
		if (!(state.getBlock() instanceof MicroHostBlock) && isConductor(pos)) {
			for (Direction behind : Direction.values()) {
				BlockPos beside = pos.relative(behind);
				BlockState there = behind == side.getOpposite() ? null : blockNow(beside);
				if (there != null && strongSignal(there, beside, behind, (before >> behind.get3DDataValue() & 1) != 0)) {
					givers |= 1 << behind.get3DDataValue();
				}
			}
		}
		return givers;
	}

	private boolean liesOn(Cell cell, Direction face) {
		return node(cell) instanceof WireCore wire && wire.kind().touchesSupport() && (wire.wires() >> face.get3DDataValue() & 1) != 0;
	}

	/**
	 * Our own wires and arrays give nothing here: the engine reads them as nodes. A plain gate is a source as any other.
	 *
	 * @param before what it gave, for a block whose answer hangs on a chunk that is not there
	 */
	private boolean signalFrom(BlockState state, BlockPos pos, Direction towards, boolean before) {
		if (node(cell(pos)) instanceof SignalNode.Wire) {
			return false;
		}
		view.missed();
		boolean gives = state.getSignal(view, pos, towards) > 0;
		return view.missed() ? before : gives;
	}

	boolean isDust(BlockPos pos) {
		BlockState state = blockNow(pos);
		return state != null && state.is(Blocks.REDSTONE_WIRE);
	}

	/**
	 * The places, of those that leave a cell in a direction, on which the block of the game that is there joins a wire. A
	 * {@link PlainNode} that is a node now is read as one, and not here too.
	 */
	private int offeredByTheGame(BlockPos pos, int towards) {
		BlockState state = blockNow(pos);
		return state == null || state.getBlock() instanceof MicroHostBlock || node(pos) != null ? 0
				: WireMask.toward(towards) & offeredBy(state, pos, Direction.from3DDataValue(towards));
	}

	/**
	 * What a block of the game offers to a wire that reaches it in a direction ({@code RedPowerLib.java:409-437}): a piston
	 * every side but the one it pushes from, a dispenser every side; a repeater only its two ends, to a wire on the floor,
	 * and so a comparator, whose sides would read nothing of a wire. Any other block says what it says to dust, which is
	 * every side of a signal source and only the back of an observer.
	 */
	private int offeredBy(BlockState state, BlockPos pos, Direction direction) {
		Block block = state.getBlock();
		if (block instanceof PistonBaseBlock) {
			return state.getValue(PistonBaseBlock.FACING) == direction.getOpposite() ? 0 : ALL_PLACES;
		}
		if (block instanceof MovingPistonBlock) {
			// The base of a piston that draws back; what a piston moves offers nothing.
			return view.getBlockEntity(pos) instanceof PistonMovingBlockEntity moving && moving.getMovedState().getBlock() instanceof PistonBaseBlock
					? offeredBy(moving.getMovedState(), pos, direction) : 0;
		}
		if (block instanceof DiodeBlock) {
			return state.getValue(DiodeBlock.FACING).getAxis() == direction.getAxis() ? WireMask.edgesOn(FLOOR) : 0;
		}
		if (block instanceof DispenserBlock) {
			return ALL_PLACES;
		}
		view.missed();
		boolean offers = state.shouldRedstoneWireConnectTo(view, pos, direction);
		if (view.missed()) {
			// It stays joined, or not.
			BlockPos asks = pos.relative(direction.getOpposite());
			return node(cell(asks)) instanceof WireCore wire ? wire.connected() : 0;
		}
		return offers ? ALL_PLACES : 0;
	}

	/** The places on which a node is joined to blocks of the game; {@link SignalEngine#joined} has the ones joined to our nodes. */
	int joinedToTheGame(Cell cell, SignalNode node) {
		int offered = node.offered();
		int joined = 0;
		for (int side = 0; side < 6; side++) {
			if ((offered & WireMask.toward(side)) != 0 && WireClass.joins(node.connectClass(side), WireClass.REDSTONE)) {
				joined |= offered & offeredByTheGame(pos(cell.at(side)), side);
			}
		}
		return joined;
	}

	/** Air, water and a block of covers alone let a wire turn around the corner; anything else, lava and a torch too, does not. */
	@Override
	public boolean cornerOpen(Cell cell, int face, int towards) {
		BlockPos pos = pos(cell);
		BlockState state = blockNow(pos);
		if (state == null) {
			return false;
		}
		if (state.isAir() || state.is(Blocks.WATER)) {
			return true;
		}
		MicroHostBlockEntity host = state.is(RedPowerMicro.BLOCK) ? host(pos) : null;
		return host != null && !WireMask.closesCorner(covers(host), face, towards);
	}

	/** The places of a block taken by covers and smaller pieces, as a mask. */
	static int covers(MicroHostBlockEntity host) {
		int covers = 0;
		for (int place : host.parts().keySet()) {
			covers |= 1 << place;
		}
		return covers;
	}

	/**
	 * Saves and sends the new strength, for every kind of core, and takes note of who is to be told: the 63 positions
	 * around, or for a kind that does not tell them, as a cable, only the cells it is joined to. All are told when the
	 * engine is done, once each however many wires changed near them. Our own nodes hear it as any block does and the engine
	 * finds nothing to do.
	 */
	@Override
	public void changed(Cell cell) {
		MicroHostBlockEntity host = host(pos(cell));
		if (host == null || !(host.core() instanceof SignalNode.Wire wire)) {
			return;
		}
		noteNode(host.getBlockPos());
		host.coreChanged();
		changedNow.add(host.getBlockPos());
		Block source = host.getBlockState().getBlock();
		if (wire.kind().tellsAround()) {
			BlockPos.withinManhattan(host.getBlockPos(), NOTICE_STEPS).forEach(pos -> untold.put(pos.immutable(), source));
		} else {
			joinedCells(cell).forEach(other -> untold.put(pos(other), source));
		}
		SignalEngine.whenSettled(tellTheGame);
	}

	private void tellTheGame() {
		dustBefore.forEach((pos, before) -> {
			BlockState state = blockNow(pos);
			if (state != null && state.is(Blocks.REDSTONE_WIRE) && state.getValue(RedstoneWireBlock.POWER) != before) {
				// As the game does for dust that changes: observers by the shape, and all that is up to two blocks away.
				tellShape(pos, state, Block.UPDATE_CLIENTS);
				BlockPos.withinManhattan(pos, 2).forEach(near -> untold.putIfAbsent(near.immutable(), Blocks.REDSTONE_WIRE));
				if (state.getValue(RedstoneWireBlock.POWER) < before) {
					noted.add(pos);
				}
			}
		});
		dustBefore.clear();
		// A copy: who is told may change another wire.
		Map<BlockPos, Block> told = new LinkedHashMap<>(untold);
		untold.clear();
		told.forEach(this::tell);
	}

	/** The cells of the nodes joined to a node, around the outer corners too. */
	private Set<Cell> joinedCells(Cell cell) {
		Set<Cell> joined = new LinkedHashSet<>();
		for (int places = SignalEngine.joined(this, cell); places != 0; places &= places - 1) {
			joined.add(cell.at(WireMask.towards(Integer.numberOfTrailingZeros(places))));
		}
		for (int places = SignalEngine.joinedAround(this, cell); places != 0; places &= places - 1) {
			joined.add(around(cell, Integer.numberOfTrailingZeros(places)));
		}
		return joined;
	}

	/** Of some places of a cell, those that lead into a chunk that is not loaded, straight or around a corner. */
	int unseen(Cell cell, int places) {
		if (level == null || !isAtBorder(pos(cell))) {
			return 0;
		}
		int unseen = 0;
		for (int left = places; left != 0; left &= left - 1) {
			int place = Integer.numberOfTrailingZeros(left);
			if (chunkNow(pos(cell.at(WireMask.towards(place)))) == null
					|| place < WireMask.CENTRES && chunkNow(pos(around(cell, place))) == null) {
				unseen |= 1 << place;
			}
		}
		return unseen;
	}

	/** The cell that an edge reaches around the outer corner. */
	private static Cell around(Cell cell, int edge) {
		return cell.at(WireMask.towards(edge)).at(edge / 4);
	}

	// ---- the game's dust, in silence ----

	/**
	 * Gives the dust within the 63 positions of each wire, and the whole of its trails, the level the game would give it now.
	 * It is done here and not by a notice, because a notice given while the game is handing out others waits for them, and
	 * tells the rest of the world at each step. Who is beside dust that ends at another level is told by
	 * {@link #tellTheGame}. Dust that would have to read a chunk that is not there stays as it is.
	 */
	@Override
	public void settleDust(Collection<Cell> cells) {
		Set<BlockPos> near = new LinkedHashSet<>();
		for (Cell cell : cells) {
			asked.remove(pos(cell));
			BlockPos.withinManhattan(pos(cell), NOTICE_STEPS).forEach(pos -> {
				if (!near.contains(pos)) {
					near.add(pos.immutable());
				}
			});
		}
		settling = true;
		try {
			List<BlockPos> dust = near.stream().filter(this::isDust).toList();
			dust.stream().filter(pos -> !canWorkOut(pos)).forEach(pos -> waiting.put(pos, Blocks.AIR));
			List<BlockPos> wrong = dust.stream().filter(pos -> canWorkOut(pos) && dustLevel(pos) != rightLevel(pos)).toList();
			if (!wrong.isEmpty()) {
				workOutTrails(wrong);
				SignalEngine.whenSettled(tellTheGame);
			}
		} finally {
			settling = false;
		}
	}

	@Override
	public void settleDust(Cell cell) {
		settleDust(List.of(cell));
	}

	@Override
	public Collection<Cell> besideFallenDust() {
		List<Cell> beside = List.copyOf(besideFallen);
		besideFallen.clear();
		return beside;
	}

	private int dustLevel(BlockPos pos) {
		return blockNow(pos).getValue(RedstoneWireBlock.POWER);
	}

	/** Whether all that dust asks for its level, up to two blocks away, is in chunks that are there: the game would load them. */
	boolean canWorkOut(BlockPos pos) {
		return isThereAround(pos, REACH);
	}

	private boolean isThereAround(BlockPos pos, int far) {
		return chunkNow(pos.offset(-far, 0, -far)) != null && chunkNow(pos.offset(far, 0, -far)) != null
				&& chunkNow(pos.offset(-far, 0, far)) != null && chunkNow(pos.offset(far, 0, far)) != null;
	}

	private int rightLevel(BlockPos pos) {
		int right = levelWithoutDust(pos);
		for (BlockPos other : dustRead(pos)) {
			right = Math.max(right, dustLevel(other) - 1);
		}
		return right;
	}

	private int levelWithoutDust(BlockPos pos) {
		return ((RedstoneWireBlock) Blocks.REDSTONE_WIRE).getBlockSignal(level, pos);
	}

	/** The dust whose level a dust takes, less 1: beside it, up over a solid block with room above itself, down past an open one. */
	private List<BlockPos> dustRead(BlockPos pos) {
		List<BlockPos> read = new ArrayList<>(4);
		boolean roofed = isConductor(pos.above());
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos beside = pos.relative(side);
			if (isDust(beside)) {
				read.add(beside);
			}
			boolean solid = isConductor(beside);
			if (!solid || !roofed) {
				BlockPos slope = solid ? beside.above() : beside.below();
				if (isDust(slope)) {
					read.add(slope);
				}
			}
		}
		return read;
	}

	private boolean isConductor(BlockPos pos) {
		BlockState state = blockNow(pos);
		return state != null && state.isRedstoneConductor(view, pos);
	}

	/** Works out every trail that the dust at these positions is part of: from what feeds each, the strongest first. */
	private void workOutTrails(List<BlockPos> start) {
		Map<BlockPos, Integer> levels = new LinkedHashMap<>();
		Map<BlockPos, List<BlockPos>> readers = new HashMap<>();
		Deque<BlockPos> next = new ArrayDeque<>(start);
		while (!next.isEmpty()) {
			BlockPos pos = next.remove();
			if (levels.containsKey(pos)) {
				continue;
			}
			if (canWorkOut(pos)) {
				levels.put(pos, levelWithoutDust(pos));
				dustRead(pos).forEach(read -> readers.computeIfAbsent(read, any -> new ArrayList<>()).add(pos));
			} else {
				levels.put(pos, dustLevel(pos));
				waiting.put(pos, Blocks.AIR);
			}
			for (BlockPos beside : besideDust(pos)) {
				if (isDust(beside) && !levels.containsKey(beside)) {
					next.add(beside);
				}
			}
		}
		for (int strength = Redstone.SIGNAL_MAX; strength > 1; strength--) {
			int given = strength - 1;
			List<BlockPos> giving = new ArrayList<>();
			levels.forEach((pos, level) -> {
				if (level == given + 1) {
					giving.add(pos);
				}
			});
			for (BlockPos pos : giving) {
				readers.getOrDefault(pos, List.of()).forEach(reader -> levels.merge(reader, given, Math::max));
			}
		}
		levels.forEach((pos, right) -> {
			int before = dustLevel(pos);
			if (before != right) {
				dustBefore.putIfAbsent(pos, before);
				for (Direction side : before > right ? Direction.values() : new Direction[0]) {
					besideFallen.add(cell(pos.relative(side)));
				}
				level.setBlock(pos, blockNow(pos).setValue(RedstoneWireBlock.POWER, right), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		});
	}
}
