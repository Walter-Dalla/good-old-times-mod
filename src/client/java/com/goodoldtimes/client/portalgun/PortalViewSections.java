package com.goodoldtimes.client.portalgun;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.Nullable;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.ChunkLoadingRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

/**
 * Which terrain sections the view through a portal draws. The game finds the visible sections with one
 * graph, grown from the player's place: a room closed off from the player is not in it, and neither its
 * terrain is built nor its entities drawn. So each exit has a graph of its own, grown from the exit over the
 * same grid and the same section meshes. The exit stands still: its graph is built once, in the background,
 * and then only follows the changes.
 *
 * <p>{@code PortalViewSectionsMixin} passes on to these graphs what the game tells its own (chunks and
 * sections that come, go or are built) and has them answer for it while a capture runs. A graph goes with
 * its portal's image, and all go when the game makes its grid again.
 *
 * <p>All of it runs on the render thread, except {@link #built}.
 */
public final class PortalViewSections {
	/** Graphs kept; past it the one unused longest goes. */
	private static final int MOST = 8;

	/** What the game's graph knows of the world; the mixin makes every graph one of these. */
	public interface Knowledge {
		LongOpenHashSet goodOldTimes$loadedChunks();

		LongOpenHashSet goodOldTimes$emptySections();
	}

	/** The graph of one exit. */
	private static final class Exit {
		private final BlockPos place;
		private final ViewArea grid;
		private final SectionOcclusionGraph graph = new SectionOcclusionGraph();
		/** The grid's centre the graph was last grown in. */
		private SectionPos centre;
		private long used;

		private Exit(BlockPos place, ViewArea grid, Knowledge known) {
			this.place = place;
			this.grid = grid;
			this.centre = grid.getCameraSectionPos();
			graph.waitAndReset(grid);
			graph.updateLoadedChunks(known.goodOldTimes$loadedChunks().clone(), new LongOpenHashSet());
			graph.updateEmptySections(known.goodOldTimes$emptySections().clone(), new LongOpenHashSet());
		}
	}

	/** Read by the threads that build sections as well. */
	private static final List<Exit> EXITS = new CopyOnWriteArrayList<>();
	/** The exit a capture stands at, while it runs. */
	private static @Nullable Exit current;
	private static long uses;

	private PortalViewSections() {
	}

	/** A capture starts at the exit whose lower cell is {@code place}. */
	static void begin(BlockPos place) {
		LevelRenderer renderer = Minecraft.getInstance().levelRenderer;
		ViewArea grid = renderer.viewArea();
		if (grid == null) {
			return;
		}
		Exit exit = EXITS.stream().filter(known -> known.place.equals(place)).findFirst().orElse(null);
		if (exit == null) {
			if (EXITS.size() >= MOST) {
				EXITS.stream().min(Comparator.comparingLong(known -> known.used)).ifPresent(EXITS::remove);
			}
			exit = new Exit(place, grid, (Knowledge) renderer.sectionOcclusionGraph());
			EXITS.add(exit);
		}
		// A grid that moved with the player tells only the game's own graph.
		if (!exit.centre.equals(grid.getCameraSectionPos())) {
			exit.centre = grid.getCameraSectionPos();
			exit.graph.invalidate();
		}
		exit.used = uses++;
		current = exit;
	}

	/** Brings the exit's graph up to date with the capture's extracted state, as the game does with its own when it draws. */
	static void update(GameRenderState state) {
		Minecraft client = Minecraft.getInstance();
		// The extraction may have made the grid again.
		if (current != null && current.grid == client.levelRenderer.viewArea()) {
			LevelRenderState extracted = state.levelRenderState;
			current.graph.update(extracted.cameraRenderState, state.optionsRenderState.fov,
					chunks(current.graph, extracted.chunkLoadingRenderState, client.level));
		}
	}

	/** The extracted changes, with the loaded ones of the chunks this graph waits for: the game lists only those its own waits for. */
	private static ChunkLoadingRenderState chunks(SectionOcclusionGraph graph, ChunkLoadingRenderState extracted, ClientLevel level) {
		ChunkLoadingRenderState chunks = new ChunkLoadingRenderState();
		chunks.addedEmptySections = extracted.addedEmptySections;
		chunks.removedEmptySections = extracted.removedEmptySections;
		chunks.addedLoadedChunks = extracted.addedLoadedChunks;
		chunks.removedLoadedChunks = extracted.removedLoadedChunks;
		chunks.loadedExpectedChunks = new LongOpenHashSet();
		for (LongIterator expected = graph.expectedChunks().iterator(); expected.hasNext();) {
			long chunk = expected.nextLong();
			if (level.getChunkSource().hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) {
				chunks.loadedExpectedChunks.add(chunk);
			}
		}
		return chunks;
	}

	/** The capture ended, or failed. */
	static void end() {
		current = null;
	}

	/** The image of the portal linked to the exit at {@code place} is gone. */
	static void forget(BlockPos place) {
		EXITS.removeIf(exit -> exit.place.equals(place));
	}

	static void clear() {
		EXITS.clear();
	}

	/** Drops the graphs made for another grid than the game's of now. */
	static void follow(@Nullable ViewArea grid) {
		EXITS.removeIf(exit -> exit.grid != grid);
	}

	/**
	 * Fills the lists with the sections the capture sees, in place of {@code asked}.
	 *
	 * @return false when {@code asked} has to answer itself: no capture runs, it is not the game's graph, or the
	 *         exit's is not built yet
	 */
	public static boolean answer(SectionOcclusionGraph asked, Frustum frustum, List<RenderSection> visible, List<RenderSection> nearby) {
		if (current == null || !isTheGames(asked)) {
			return false;
		}
		current.graph.addSectionsInFrustum(frustum, visible, nearby);
		return !visible.isEmpty();
	}

	/** Chunks were loaded and unloaded for {@code told}. */
	public static void loadedChunks(SectionOcclusionGraph told, LongOpenHashSet added, LongOpenHashSet removed) {
		if (isTheGames(told)) {
			EXITS.forEach(exit -> exit.graph.updateLoadedChunks(added, removed));
		}
	}

	/** Sections became empty, or are no longer, for {@code told}. */
	public static void emptySections(SectionOcclusionGraph told, LongOpenHashSet added, LongOpenHashSet removed) {
		if (isTheGames(told)) {
			EXITS.forEach(exit -> exit.graph.updateEmptySections(added, removed));
		}
	}

	/** A section has a new mesh, which may open the way to others. Called from the threads that build them, too. */
	public static void built(SectionOcclusionGraph told, RenderSection section) {
		if (isTheGames(told)) {
			EXITS.forEach(exit -> exit.graph.schedulePropagationFrom(section));
		}
	}

	private static boolean isTheGames(SectionOcclusionGraph graph) {
		return !EXITS.isEmpty() && graph == Minecraft.getInstance().levelRenderer.sectionOcclusionGraph();
	}
}
