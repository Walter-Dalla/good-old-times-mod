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
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.redstone.Redstone;

/**
 * A level as {@link SignalEngine} sees it: its nodes are the cores of {@link MicroHostBlockEntity} that are a
 * {@link SignalNode}. Nothing here loads a chunk: what a line or a part has from a chunk
 * that is not loaded it keeps ({@link Hold}), and that is worked out at the end of the tick in which the chunk loads.
 * On the client there is no node.
 */
public final class WireWorld implements SignalWorld {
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
	/** Lit dust that could not be worked out, being too near a chunk that is not there. The game tells it again when one comes. */
	private final Set<BlockPos> waiting = new LinkedHashSet<>();
	/** What came from chunks that are not there, by the node that has it. */
	private final Map<BlockPos, Hold> holds = new HashMap<>();
	/** The chunks that left since the last tick ended, though the game may still give them. */
	private final Set<ChunkPos> leaving = new HashSet<>();
	private boolean settling;
	/** Always the same object, by which the engine knows it was asked for already. */
	private final Runnable tellTheGame = this::tellTheGame;

	/**
	 * The signal that a node keeps because it came from a chunk that is not there: a strength of a wire, by network and
	 * channel, or lit sides of a part. It is what the node had, by its save or when the chunk left, that nothing in the loaded
	 * chunks gives; what they do give is not held. It ends when one of those chunks comes, and then only a true change is told.
	 *
	 * @param missing the chunks it may have come from
	 * @param sides a mask of directions
	 */
	private record Hold(SignalNode node, Set<ChunkPos> missing, Map<Lane, Integer> strengths, int sides) {
		static final Hold NONE = new Hold(null, Set.of(), Map.of(), 0);
	}

	private record Lane(int net, int channel) {
	}

	private WireWorld(@Nullable ServerLevel level) {
		this.level = level;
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

	/** What the nodes around have from a chunk that leaves is looked at now, before anything changes near them. */
	void noteGone(ChunkPos chunk) {
		arrived.remove(chunk);
		leaving.add(chunk);
		holds.keySet().removeIf(pos -> ChunkPos.containing(pos).equals(chunk));
		nodesAround(chunk).forEach(this::hold);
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
		if (level != null && !settling && !Blocks.REDSTONE_WIRE.defaultBlockState().isSignalSource()) {
			noteNode(pos);
			asked.add(pos.immutable());
		}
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
				waiting.add(pos);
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
				tellWaitingDust();
			}
		}
		leaving.clear();
		if (loaded.isEmpty()) {
			return;
		}
		List<BlockPos> cells = List.copyOf(loaded);
		// All of them before the first change.
		cells.forEach(this::hold);
		loaded.clear();
		holds.values().removeIf(hold -> hold == Hold.NONE);
		for (BlockPos pos : cells) {
			if (host(pos) != null) {
				heal(cell(pos));
			}
		}
	}

	/** Its level may be wrong, and what it feeds with it: told, it falls or stays, and is followed either way ({@link #noteDust}). */
	private void tellWaitingDust() {
		List<BlockPos> now = waiting.stream().filter(this::canWorkOut).toList();
		waiting.removeIf(pos -> chunkNow(pos) == null);
		now.forEach(waiting::remove);
		for (BlockPos pos : now) {
			if (isDust(pos)) {
				// Not from dust: with the redstone experiment on, dust does not listen to dust.
				level.neighborChanged(pos, Blocks.AIR, null);
			}
		}
	}

	/** The nodes that read a chunk from the loaded chunks around it. */
	private List<BlockPos> nodesAround(ChunkPos chunk) {
		List<BlockPos> nodes = new ArrayList<>();
		for (int x = chunk.x() - 1; x <= chunk.x() + 1; x++) {
			for (int z = chunk.z() - 1; z <= chunk.z() + 1; z++) {
				LevelChunk beside = x == chunk.x() && z == chunk.z() ? null : chunkNow(x, z);
				if (beside == null) {
					continue;
				}
				beside.getBlockEntities().forEach((pos, entity) -> {
					if (entity instanceof MicroHostBlockEntity host && host.core() instanceof SignalNode && reads(pos, chunk)) {
						nodes.add(pos);
					}
				});
			}
		}
		return nodes;
	}

	/** Looks at what a node has from chunks that are not there, and keeps that. */
	private void hold(BlockPos pos) {
		// While it is looked at nothing is held, or it would explain itself.
		Hold old = holds.put(pos, Hold.NONE);
		Cell cell = cell(pos);
		SignalNode node = node(cell);
		Set<ChunkPos> missing = new HashSet<>();
		Map<Lane, Integer> strengths = new HashMap<>();
		int sides = 0;
		if (node instanceof SignalNode.Wire) {
			SignalEngine.unexplained(this, cell, (net, places, channel, strength) -> {
				Set<ChunkPos> beyond = missingBeyond(cell, node, places);
				if (!beyond.isEmpty()) {
					missing.addAll(beyond);
					strengths.put(new Lane(net, channel), strength);
				}
			});
		}
		if (node instanceof FacePartCore part) {
			for (int unexplained = part.unexplainedInputs(); unexplained != 0; unexplained &= unexplained - 1) {
				int side = Integer.numberOfTrailingZeros(unexplained);
				Set<ChunkPos> beyond = missingBehind(pos.relative(Direction.from3DDataValue(side)));
				if (!beyond.isEmpty()) {
					missing.addAll(beyond);
					sides |= 1 << side;
				}
			}
		}
		if (old != null && old != Hold.NONE && old.node == node && old.missing.stream().allMatch(this::isMissing)) {
			// Another chunk left: what was held stays, also where a loaded source gives more for now.
			missing.addAll(old.missing);
			old.strengths.forEach((lane, strength) -> strengths.merge(lane, strength, Math::max));
			sides |= old.sides;
		}
		if (!missing.isEmpty()) {
			holds.put(pos, new Hold(node, missing, strengths, sides));
		} else if (!loaded.contains(pos)) {
			holds.remove(pos);
		}
	}

	/** What is held at a position; looked at first when the node came from disk in this tick. */
	private Hold holdAt(BlockPos pos) {
		if (holds.isEmpty() && loaded.isEmpty()) {
			return Hold.NONE;
		}
		Hold hold = holds.get(pos);
		if (hold == null && loaded.contains(pos)) {
			hold(pos.immutable());
			hold = holds.get(pos);
		}
		return hold == null ? Hold.NONE : hold;
	}

	@Override
	public int held(Cell cell, int net, int channel) {
		Hold hold = holdAt(pos(cell));
		int strength = hold.strengths.getOrDefault(new Lane(net, channel), 0);
		// A wire put there since, or one closed on that side, has nothing from beyond.
		return strength > 0 && node(cell) == hold.node && hold.node instanceof SignalNode.Wire wire
				&& !missingBeyond(cell, wire, wire.nets()[net] & wire.offered()).isEmpty() ? strength : 0;
	}

	/** Whether a side of a part, as a direction, stays lit by a chunk that is not there. */
	boolean holds(BlockPos pos, int side) {
		Hold hold = level == null ? Hold.NONE : holdAt(pos);
		return (hold.sides >> side & 1) != 0 && node(cell(pos)) == hold.node;
	}

	/** Not there, or just come and not looked at yet. */
	private boolean isMissing(ChunkPos chunk) {
		return arrived.contains(chunk) || chunkNow(chunk.x(), chunk.z()) == null;
	}

	/** The missing chunks that a network with these places reads; a wire was joined there, or reads through the block it lies on. */
	private Set<ChunkPos> missingBeyond(Cell cell, SignalNode node, int places) {
		Set<ChunkPos> missing = new HashSet<>();
		int joined = node instanceof WireCore wire ? places & wire.joinedPlaces() : places;
		for (int left = joined; left != 0; left &= left - 1) {
			int place = Integer.numberOfTrailingZeros(left);
			addMissing(pos(cell.at(WireMask.towards(place))), missing);
			if (place < WireMask.CENTRES) {
				addMissing(pos(around(cell, place)), missing);
			}
		}
		for (Direction face : Direction.values()) {
			if (liesOn(cell, face)) {
				missing.addAll(missingBehind(pos(cell).relative(face)));
			}
		}
		return missing;
	}

	/** The missing chunks from which a block gives signal: its own, and those of its neighbours when it hands on their power. */
	private Set<ChunkPos> missingBehind(BlockPos pos) {
		Set<ChunkPos> missing = new HashSet<>();
		addMissing(pos, missing);
		if (missing.isEmpty() && isConductor(pos)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				addMissing(pos.relative(side), missing);
			}
		}
		return missing;
	}

	private void addMissing(BlockPos pos, Set<ChunkPos> to) {
		ChunkPos chunk = ChunkPos.containing(pos);
		if (isMissing(chunk)) {
			to.add(chunk);
		}
	}

	private static boolean reads(BlockPos pos, ChunkPos chunk) {
		int x = pos.getX() - chunk.getMinBlockX();
		int z = pos.getZ() - chunk.getMinBlockZ();
		return x >= -REACH && x <= LAST_IN_CHUNK + REACH && z >= -REACH && z <= LAST_IN_CHUNK + REACH;
	}

	/** Null while the chunk is not there; never waits for it, as asking whether it has a ticket would make the next read do. */
	private @Nullable LevelChunk chunkNow(int x, int z) {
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
		int x = pos.getX() & LAST_IN_CHUNK;
		int z = pos.getZ() & LAST_IN_CHUNK;
		return x < REACH || x > LAST_IN_CHUNK - REACH || z < REACH || z > LAST_IN_CHUNK - REACH;
	}

	private @Nullable MicroHostBlockEntity host(BlockPos pos) {
		return chunkNow(pos) != null && level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host : null;
	}

	@Override
	public @Nullable SignalNode node(Cell cell) {
		MicroHostBlockEntity host = host(pos(cell));
		return host != null && host.core() instanceof SignalNode node ? node : null;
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
		boolean source;
		if (place == WireMask.CENTRES + towards.get3DDataValue() && liesOn(cell, towards)) {
			source = signalFrom(state, pos, towards)
					// Covers that fill their block still let no signal through.
					|| !(state.getBlock() instanceof MicroHostBlock) && state.isRedstoneConductor(level, pos) && isPoweredStrongly(pos, towards.getOpposite());
		} else {
			source = (offeredByTheGame(pos, towards.get3DDataValue()) & 1 << place) != 0 && signalFrom(state, pos, towards);
		}
		return source ? SignalEngine.FULL : 0;
	}

	private boolean liesOn(Cell cell, Direction face) {
		return node(cell) instanceof WireCore wire && wire.kind().touchesSupport() && (wire.wires() >> face.get3DDataValue() & 1) != 0;
	}

	/** Our own wires and arrays give nothing here: the engine reads them as nodes. A plain gate is a source as any other. */
	private boolean signalFrom(BlockState state, BlockPos pos, Direction towards) {
		return !(node(cell(pos)) instanceof SignalNode.Wire) && state.getSignal(level, pos, towards) > 0;
	}

	/**
	 * Whether something gives strong power to a block, dust and our wires left out, or a wire would hold itself up through
	 * the block it lies on. The game's own answer counts them ({@code RedPowerLib.java:151-181}).
	 *
	 * @param reader the side of the wire that asks, which is not looked at
	 */
	private boolean isPoweredStrongly(BlockPos pos, Direction reader) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			BlockState state = side == reader ? null : blockNow(beside);
			if (state != null && !state.is(Blocks.REDSTONE_WIRE) && !(node(cell(beside)) instanceof SignalNode.Wire)
					&& state.getDirectSignal(level, beside, side) > 0) {
				return true;
			}
		}
		return false;
	}

	boolean isDust(BlockPos pos) {
		BlockState state = blockNow(pos);
		return state != null && state.is(Blocks.REDSTONE_WIRE);
	}

	/** The places, of those that leave a cell in a direction, on which the block of the game that is there joins a wire. */
	private int offeredByTheGame(BlockPos pos, int towards) {
		BlockState state = blockNow(pos);
		return state == null || state.getBlock() instanceof MicroHostBlock ? 0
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
			return level.getBlockEntity(pos) instanceof PistonMovingBlockEntity moving && moving.getMovedState().getBlock() instanceof PistonBaseBlock
					? offeredBy(moving.getMovedState(), pos, direction) : 0;
		}
		if (block instanceof DiodeBlock) {
			return state.getValue(DiodeBlock.FACING).getAxis() == direction.getAxis() ? WireMask.edgesOn(FLOOR) : 0;
		}
		return block instanceof DispenserBlock || state.shouldRedstoneWireConnectTo(level, pos, direction) ? ALL_PLACES : 0;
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
				state.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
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
		told.forEach((pos, source) -> {
			if (chunkNow(pos) != null) {
				level.neighborChanged(pos, source, null);
			}
		});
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
			dust.stream().filter(pos -> !canWorkOut(pos)).forEach(waiting::add);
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
	private boolean canWorkOut(BlockPos pos) {
		return chunkNow(pos.offset(-REACH, 0, -REACH)) != null && chunkNow(pos.offset(REACH, 0, -REACH)) != null
				&& chunkNow(pos.offset(-REACH, 0, REACH)) != null && chunkNow(pos.offset(REACH, 0, REACH)) != null;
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
		return state != null && state.isRedstoneConductor(level, pos);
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
				waiting.add(pos);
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
