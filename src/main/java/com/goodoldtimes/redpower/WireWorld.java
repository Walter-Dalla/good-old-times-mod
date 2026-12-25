package com.goodoldtimes.redpower;

import java.util.HashMap;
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

/**
 * A level as {@link SignalEngine} sees it: its nodes are the cores of {@link MicroHostBlockEntity} that are a
 * {@link SignalNode}. Nothing here loads a chunk: a line cut by a chunk that is not loaded is worked out without the far
 * half, and again at the end of the tick in which that chunk loads; so is a wire whose source lies beyond the border.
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
	/** Always the same object, by which the engine knows it was asked for already. */
	private final Runnable tellTheGame = this::tellTheGame;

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
		if (level != null && isAtBorder(pos)) {
			loaded.add(pos.immutable());
		}
	}

	/** A chunk can be read from now on, or in a moment: only noted, as it may still be loading. */
	void noteArrived(ChunkPos chunk) {
		arrived.add(chunk);
	}

	void noteGone(ChunkPos chunk) {
		arrived.remove(chunk);
	}

	/** Everything that waits for the end of a tick, in every level. */
	public static void endOfTick(MinecraftServer server) {
		// A copy: what is told may be the first wire of another level.
		List.copyOf(WORLDS.values()).forEach(WireWorld::healBorders);
	}

	private void healBorders() {
		for (ChunkPos chunk : List.copyOf(arrived)) {
			if (chunkNow(chunk.x(), chunk.z()) != null) {
				arrived.remove(chunk);
				noteAround(chunk);
			}
		}
		if (loaded.isEmpty()) {
			return;
		}
		List<BlockPos> cells = List.copyOf(loaded);
		loaded.clear();
		for (BlockPos pos : cells) {
			if (host(pos) != null) {
				heal(cell(pos));
			}
		}
	}

	/** Takes note of the nodes that read a chunk from the loaded chunks around it: what they read there may have changed. */
	private void noteAround(ChunkPos chunk) {
		for (int x = chunk.x() - 1; x <= chunk.x() + 1; x++) {
			for (int z = chunk.z() - 1; z <= chunk.z() + 1; z++) {
				LevelChunk beside = x == chunk.x() && z == chunk.z() ? null : chunkNow(x, z);
				if (beside == null) {
					continue;
				}
				beside.getBlockEntities().forEach((pos, entity) -> {
					if (entity instanceof MicroHostBlockEntity host && host.core() instanceof SignalNode && reads(pos, chunk)) {
						loaded.add(pos);
					}
				});
			}
		}
	}

	private static boolean reads(BlockPos pos, ChunkPos chunk) {
		int x = pos.getX() - chunk.getMinBlockX();
		int z = pos.getZ() - chunk.getMinBlockZ();
		return x >= -REACH && x <= LAST_IN_CHUNK + REACH && z >= -REACH && z <= LAST_IN_CHUNK + REACH;
	}

	/** Null while the chunk is not there; never waits for it, as asking whether it has a ticket would make the next read do. */
	private @Nullable LevelChunk chunkNow(int x, int z) {
		return level.getChunkSource().getChunkNow(x, z);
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
		// The engine tells what is joined to the cell, and not the part itself, which has its inputs to read again.
		if (node(cell) instanceof FacePartCore part) {
			part.neighbourChanged();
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
		host.coreChanged();
		Block source = host.getBlockState().getBlock();
		if (wire.kind().tellsAround()) {
			BlockPos.withinManhattan(host.getBlockPos(), NOTICE_STEPS).forEach(pos -> untold.put(pos.immutable(), source));
		} else {
			joinedCells(cell).forEach(other -> untold.put(pos(other), source));
		}
		SignalEngine.whenSettled(tellTheGame);
	}

	private void tellTheGame() {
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

	/** Dust does not follow the wires yet. */
	@Override
	public void settleDust(Cell cell) {
	}
}
