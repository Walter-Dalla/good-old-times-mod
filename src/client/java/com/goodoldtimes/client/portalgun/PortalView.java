package com.goodoldtimes.client.portalgun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The view through linked portals: once per frame, before the frame's own camera update, the world is
 * drawn a second time from a point just in front of the portal linked to one of the portals, and the
 * image is kept in that portal's own texture, which {@link PortalRenderer} draws on its cells. At most
 * one portal per frame: of those the player could see in the last frame ({@link #seen}), the one whose image is
 * oldest, while the time spent allows it ({@link PortalViewSchedule}). A portal out of sight keeps its last image
 * and costs nothing.
 *
 * <p>The world is drawn into one scratch target of the image's size ({@code PortalViewTargetMixin} hands
 * it to the game as the main target, and the window has its size for that time) and then copied into the
 * portal's image. No pass so samples the texture it draws on, and a portal seen inside an image, its own
 * included, shows its last image.
 *
 * <p>The player's frame is left as it would be without the view: during a capture the game's section grid
 * stays centred on the player ({@code PortalViewSectionGridMixin}) and its section visibility is not
 * rebuilt. What an image holds of that grid comes from a visibility of the exit's own
 * ({@link PortalViewSections}); its water and glass keep the order sorted for the player
 * ({@code PortalViewSortMixin}). A capture that throws is logged and switches the view off until the game is
 * started again.
 *
 * <p>What is kept, and until when:
 * <ul>
 * <li>portal loaded: its cells are in the index; the lower cell owns the image;
 * <li>{@link State#NONE}: no image;
 * <li>{@link State#PENDING}: no image yet, the turn will draw it;
 * <li>{@link State#LIVE}: one target and one texture id, made with the first image;
 * <li>portal unloaded, its data gone, the linked portal outside the player's section grid for more than 20
 * frames, or the link lost or made again to another portal: its image goes; a new link starts {@code PENDING},
 * never with the old image;
 * <li>level changed or left: the index, every image and the scratch target go;
 * <li>resources reloaded, or the view switched off: every image and the scratch target go, and are made
 * again when needed.
 * </ul>
 * What goes is only taken off its portal at once; its target and id are released at the start of the next
 * {@link #frame}, never during a capture.
 */
public final class PortalView {
	/** What a portal shows of the other side. */
	public enum State {
		/** Nothing: unlinked, linked to a moon portal, or the linked portal is not loaded or outside the section grid. */
		NONE,
		/** Linked to a loaded portal, with no image drawn yet. */
		PENDING,
		/** Its image. */
		LIVE
	}

	/** From the linked portal's plane to the eye of the capture, along the portal's normal. */
	private static final double EYE_DISTANCE = 1.5;
	/** From a cell's centre to the portal's plane (as {@link PortalRenderer}). */
	private static final double PLANE_DEPTH = 0.495;
	private static final float WHOLE_TURN = 360.0F;
	/** Frames an image outlives its exit's place in the player's section grid. */
	private static final int GRID_GRACE = 20;

	private record Handle(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle {
	}

	/** Two linked portals by their lower cells, as they were when an image was drawn. */
	private record Link(PortalBlockEntity near, PortalPlane nearPlane, PortalBlockEntity far, PortalPlane farPlane, ChannelKey key,
			PortalColour colour) {
	}

	/** One side of a pair: no two open portals share it. */
	private record End(ChannelKey key, PortalColour colour) {
	}

	/** What a portal shows; the texture only with {@link State#LIVE}. */
	record Shown(State state, @Nullable Identifier image) {
		private static final Shown NOTHING = new Shown(State.NONE, null);
		private static final Shown NOT_YET = new Shown(State.PENDING, null);
	}

	/** What a capture drew: terrain sections and entities. */
	private record Drawn(int sections, int entities) {
	}

	/** The picture of the other side a portal shows. */
	private record Image(Link link, Identifier id, TextureTarget target) {
	}

	/** One loaded cell of a portal; only a portal's lower cell ever has an image. */
	private static final class Cell {
		final PortalBlockEntity portal;
		@Nullable Image image;
		/** Frames in a row without a link whose exit is in the player's section grid. */
		int outside;

		Cell(PortalBlockEntity portal) {
			this.portal = portal;
		}
	}

	private static boolean enabled = true;
	/** Set while the world is drawn for the view: the frame hook does nothing then. */
	private static boolean capturing;
	/** The level the index is of. */
	private static @Nullable ClientLevel level;
	private static final Map<BlockPos, Cell> CELLS = new HashMap<>();
	/** By lower cell, the links whose exit can be drawn; worked out at the start of each frame and read until the next. */
	private static final Map<BlockPos, Link> LINKS = new HashMap<>();
	/** The lower cells of the portals in the player's sight since the last {@link #frame}. */
	private static final Set<BlockPos> SEEN = new HashSet<>();
	private static final PortalViewSchedule<BlockPos> SCHEDULE = new PortalViewSchedule<>();
	/** Images taken off their portals, released at the start of the next frame. */
	private static final List<Image> RELEASED = new ArrayList<>();
	private static @Nullable TextureTarget scratch;
	private static boolean scratchReleased;
	/** Numbers the texture ids: an id is never used twice. */
	private static int images;
	private static long frames;
	private static final PortalViewStats STATS = new PortalViewStats();

	private PortalView() {
	}

	/** Called once from {@link PortalGunClient#register}; touches nothing of the GPU nor of the level. */
	public static void register() {
		ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, in) -> {
			if (entity instanceof PortalBlockEntity portal) {
				load(portal, in);
			}
		});
		ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, in) -> {
			Cell cell = CELLS.get(entity.getBlockPos());
			if (cell != null && cell.portal == entity) {
				CELLS.remove(entity.getBlockPos());
				dropImage(cell);
			}
		});
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(GoodOldTimes.id("portal_view"),
				(ResourceManagerReloadListener) resources -> dropImages());
	}

	private static void load(PortalBlockEntity portal, ClientLevel in) {
		if (in != level) {
			follow(in);
		}
		Cell cell = CELLS.get(portal.getBlockPos());
		if (cell == null || cell.portal != portal) {
			CELLS.put(portal.getBlockPos().immutable(), new Cell(portal));
			if (cell != null) {
				dropImage(cell);
			}
		}
	}

	/** Starts an empty index for {@code next}, null when the world was left. */
	private static void follow(@Nullable ClientLevel next) {
		dropImages();
		CELLS.clear();
		LINKS.clear();
		SEEN.clear();
		level = next;
	}

	private static void dropImages() {
		CELLS.values().forEach(PortalView::dropImage);
		SCHEDULE.clear();
		PortalViewSections.clear();
		scratchReleased = true;
	}

	private static void dropImage(Cell cell) {
		SCHEDULE.forget(cell.portal.getBlockPos());
		if (cell.image != null) {
			PortalViewSections.forget(cell.image.link.far.getBlockPos());
			RELEASED.add(cell.image);
			cell.image = null;
		}
	}

	/** While off no capture runs and every portal shows its plane. */
	public static void setEnabled(boolean on) {
		enabled = on;
		if (!on) {
			dropImages();
		}
	}

	/** Whether the world is being drawn for the view right now. */
	public static boolean capturing() {
		return capturing;
	}

	/** The target the world is drawn into while a capture runs, or null. */
	public static @Nullable RenderTarget captureTarget() {
		return capturing ? scratch : null;
	}

	/** Portal images alive; the scratch target is not counted. */
	public static int liveTargets() {
		return RELEASED.size() + (int) CELLS.values().stream().filter(cell -> cell.image != null).count();
	}

	/** The numbers of the last ten seconds that ended. */
	public static PortalViewStats.Window stats() {
		return STATS.last();
	}

	/**
	 * Called when the player's own frame extracts {@code portal}'s cell, upper or lower. The game does so for every
	 * portal of a visible section, behind the player too: only one the player can see counts.
	 */
	static void seen(PortalBlockEntity portal, float partialTicks) {
		Cell cell = lowerCell(portal);
		if (cell != null && inSight(cell.portal, partialTicks)) {
			BlockPos place = cell.portal.getBlockPos();
			SEEN.add(place);
			SCHEDULE.seen(place, frames);
		}
	}

	/** Whether the player's camera holds the portal of a lower cell and its eye is on the side the portal opens to. */
	private static boolean inSight(PortalBlockEntity lower, float partialTicks) {
		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		BlockPos cell = lower.getBlockPos();
		Vec3 eye = camera.entity().getEyePosition(partialTicks);
		return PortalViewCamera.inFront(lower.plane(), cell.getX(), cell.getY(), cell.getZ(), eye.x, eye.y, eye.z)
				&& camera.getCullFrustum().isVisible(AABB.encapsulatingFullBlocks(cell, lower.pair()));
	}

	/** What the portal of {@code portal}'s cell, upper or lower, shows. */
	public static State stateOf(PortalBlockEntity portal) {
		return shown(portal).state;
	}

	/** The same with the image's texture, as the last {@link #frame} left it. */
	static Shown shown(PortalBlockEntity portal) {
		Cell cell = enabled ? lowerCell(portal) : null;
		if (cell == null) {
			return Shown.NOTHING;
		}
		if (cell.image != null) {
			return new Shown(State.LIVE, cell.image.id);
		}
		return LINKS.containsKey(cell.portal.getBlockPos()) ? Shown.NOT_YET : Shown.NOTHING;
	}

	/** The indexed lower cell of {@code portal}'s portal, or null. */
	private static @Nullable Cell lowerCell(PortalBlockEntity portal) {
		if (!portal.hasData()) {
			return null;
		}
		Cell cell = CELLS.get(portal.plane().top() ? portal.pair() : portal.getBlockPos());
		return cell != null && owns(cell) && (cell.portal == portal || portal.getBlockPos().equals(cell.portal.pair())) ? cell : null;
	}

	/** Whether {@code cell} is the lower cell of an open portal. */
	private static boolean owns(Cell cell) {
		return cell.portal.hasData() && !cell.portal.plane().top();
	}

	/**
	 * Works out {@link #LINKS} for this frame and takes the images off the portals that lost theirs. An image whose
	 * exit left the player's section grid stays {@link #GRID_GRACE} frames more, so a player walking along the grid's
	 * edge does not see it come and go.
	 */
	private static void findLinks() {
		Map<End, PortalBlockEntity> open = new HashMap<>();
		for (Cell cell : CELLS.values()) {
			if (owns(cell)) {
				open.putIfAbsent(new End(cell.portal.key(), cell.portal.colour()), cell.portal);
			}
		}
		LINKS.clear();
		for (Cell cell : CELLS.values()) {
			PortalBlockEntity near = cell.portal;
			PortalBlockEntity far = owns(cell) && near.linked() && !near.moonLink() ? open.get(new End(near.key(), near.colour().other())) : null;
			Link link = far == null ? null : new Link(near, near.plane(), far, far.plane(), near.key(), near.colour());
			boolean inside = far != null && inSectionGrid(far);
			if (inside) {
				LINKS.put(near.getBlockPos(), link);
			}
			cell.outside = inside ? 0 : cell.outside + 1;
			if (cell.image != null && (!cell.image.link.equals(link) || cell.outside > GRID_GRACE)) {
				dropImage(cell);
			}
		}
	}

	/** Whether the player's section grid holds the section of {@code portal}; without it there is nothing to draw. */
	private static boolean inSectionGrid(PortalBlockEntity portal) {
		ViewArea area = Minecraft.getInstance().levelRenderer.viewArea();
		return area != null && area.getRenderSectionAt(portal.getBlockPos()) != null;
	}

	/** Once per frame, before the frame's own {@code GameRenderer.update}. */
	public static void frame() {
		if (capturing) {
			return;
		}
		frames++;
		long now = System.nanoTime();
		STATS.line(now).ifPresent(GoodOldTimes.LOGGER::info);
		Minecraft client = Minecraft.getInstance();
		if (client.level != level) {
			follow(client.level);
		}
		int onScreen = SEEN.size();
		SEEN.clear();
		findLinks();
		PortalViewSections.follow(client.levelRenderer.viewArea());
		release(client);
		PortalViewStats.Capture drawn = null;
		boolean skipped = false;
		if (enabled && client.level != null && client.player != null && !client.isPaused()) {
			BlockPos next = SCHEDULE.next(frames, now, LINKS::containsKey).orElse(null);
			skipped = SCHEDULE.skipped();
			if (next != null) {
				drawn = draw(client, CELLS.get(next), LINKS.get(next));
			}
		}
		int portals = (int) CELLS.values().stream().filter(PortalView::owns).count();
		int limit = client.getFramerateLimitTracker().getFramerateLimit();
		STATS.frame(new PortalViewStats.Frame(now, drawn, skipped, portals, onScreen,
				limit < Options.UNLIMITED_FRAMERATE_CUTOFF ? limit : PortalViewStats.NO_LIMIT, client.options.enableVsync().get()));
	}

	/** Draws the other side of {@code link} and keeps it as the image of {@code cell}'s portal; null when it failed. */
	private static PortalViewStats.@Nullable Capture draw(Minecraft client, Cell cell, Link link) {
		long start = System.nanoTime();
		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		Matrix4f modelViewBefore = new Matrix4f(modelView);
		try {
			if (scratch == null) {
				scratch = new TextureTarget("good-old-times portal view", PortalViewGeometry.IMAGE_WIDTH, PortalViewGeometry.IMAGE_HEIGHT,
						GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
			}
			Drawn drawn = capture(client, link.far);
			if (cell.image == null) {
				cell.image = image(client, link);
			}
			cell.image.target.copyColorFrom(scratch);
			long end = System.nanoTime();
			SCHEDULE.captured(cell.portal.getBlockPos(), start, end);
			return new PortalViewStats.Capture(start, end, scratch.width, scratch.height, drawn.sections, drawn.entities);
		} catch (RuntimeException exception) {
			GoodOldTimes.LOGGER.error("The view through portals failed and is off until the game is started again", exception);
			// What the world's drawing had pushed when it stopped; between two frames nothing is.
			modelView.clear();
			modelView.set(modelViewBefore);
			setEnabled(false);
			return null;
		}
	}

	/** A new image, with its texture id; nothing is drawn on it, so it needs no depth. When it throws, nothing of it stays. */
	private static Image image(Minecraft client, Link link) {
		Identifier id = GoodOldTimes.id("dynamic/portal_view/" + images++);
		TextureTarget target = new TextureTarget(id.toString(), PortalViewGeometry.IMAGE_WIDTH, PortalViewGeometry.IMAGE_HEIGHT,
				GpuFormat.RGBA8_UNORM, null);
		try {
			GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
			client.getTextureManager().registerProvider(id,
					new ExternalTextureProvider(new Handle(target.getColorTextureView(), sampler), (dumped, path) -> { }));
			return new Image(link, id, target);
		} catch (RuntimeException exception) {
			client.getTextureManager().release(id);
			target.destroyBuffers();
			throw exception;
		}
	}

	/** Frees what was taken off its portals since the last frame. */
	private static void release(Minecraft client) {
		for (Image image : RELEASED) {
			client.getTextureManager().release(image.id);
			image.target.destroyBuffers();
		}
		RELEASED.clear();
		if (scratchReleased && scratch != null) {
			scratch.destroyBuffers();
			scratch = null;
		}
		scratchReleased = false;
	}

	/** Draws the world seen from 1.5 blocks in front of {@code far}'s centre, looking straight out of it. */
	private static Drawn capture(Minecraft client, PortalBlockEntity far) {
		PortalPlane plane = far.plane();
		Vec3 normal = normal(plane);
		BlockPos cell = far.getBlockPos();
		BlockPos pair = far.pair();
		Vec3 centre = new Vec3((cell.getX() + pair.getX()) / 2.0 + 0.5, (cell.getY() + pair.getY()) / 2.0 + 0.5,
				(cell.getZ() + pair.getZ()) / 2.0 + 0.5).subtract(normal.scale(PLANE_DEPTH));
		Vec3 eyeAt = centre.add(normal.scale(EYE_DISTANCE));
		// The game refills its list of sections in the frustum only when the camera's yaw or pitch, as numbers,
		// changed: whole turns keep the capture's yaw 180 or more away from the player's, for this refill and the next.
		// Beyond about a hundred thousand degrees of player yaw a float no longer holds hundredths of a degree.
		float playerYaw = client.gameRenderer.mainCamera().yRot();
		float yaw = yaw(plane) + WHOLE_TURN * ((float) Math.floor(playerYaw / WHOLE_TURN) + 2.0F);
		float pitch = plane.set() == PortalPlane.FLOOR ? -90.0F : plane.set() == PortalPlane.CEILING ? 90.0F : 0.0F;
		Marker eye = new Marker(EntityTypes.MARKER, client.level);
		// The camera adds its own eye height, which only follows the entity's in Camera.tick: still the player's.
		double y = eyeAt.y - client.player.getEyeHeight();
		eye.snapTo(eyeAt.x, y, eyeAt.z, yaw, pitch);
		eye.setOldPosAndRot();

		GameRenderer renderer = client.gameRenderer;
		Camera camera = renderer.mainCamera();
		Entity before = camera.entity();
		CameraType type = client.options.getCameraType();
		Window window = client.getWindow();
		int windowWidth = window.getWidth();
		int windowHeight = window.getHeight();
		CameraRenderState cameraState = renderer.gameRenderState().levelRenderState.cameraRenderState;
		boolean frustumCaptured = cameraState.isFrustumCaptured;
		capturing = true;
		try {
			PortalViewSections.begin(cell);
			client.options.setCameraType(CameraType.FIRST_PERSON);
			camera.setEntity(eye);
			window.setWidth(scratch.width);
			window.setHeight(scratch.height);
			DeltaTracker delta = client.getDeltaTracker();
			renderer.update(delta);
			renderer.extract(delta, true);
			Drawn drawn = new Drawn(client.levelExtractor.countRenderedSections(), client.levelExtractor.getRenderedEntityCount());
			// Before the flag below, which would stop the exit's own visibility as well.
			PortalViewSections.update(renderer.gameRenderState());
			// The game's section visibility, grown from the player's place, is neither invalidated nor rebuilt for this camera.
			cameraState.isFrustumCaptured = true;
			// Only the hand reads it from here to the frame's own extract: no hand in the view.
			renderer.gameRenderState().optionsRenderState.cameraType = CameraType.THIRD_PERSON_BACK;
			renderer.renderLevel();
			return drawn;
		} finally {
			PortalViewSections.end();
			cameraState.isFrustumCaptured = frustumCaptured;
			window.setWidth(windowWidth);
			window.setHeight(windowHeight);
			camera.setEntity(before);
			client.options.setCameraType(type);
			capturing = false;
		}
	}

	/** The way the portal of {@code plane} looks: out of its supporting block. */
	private static Vec3 normal(PortalPlane plane) {
		return switch (plane.set()) {
			case PortalPlane.FLOOR -> new Vec3(0, 1, 0);
			case PortalPlane.CEILING -> new Vec3(0, -1, 0);
			default -> switch (plane.type()) {
				case 1 -> new Vec3(0, 0, 1);
				case 2 -> new Vec3(-1, 0, 0);
				case 3 -> new Vec3(0, 0, -1);
				default -> new Vec3(1, 0, 0);
			};
		};
	}

	/** The game's yaw of a look along {@link #normal} on a wall: 0 toward +z, 90 toward -x. */
	private static float yaw(PortalPlane plane) {
		if (plane.set() != PortalPlane.WALL) {
			return 0.0F;
		}
		return switch (plane.type()) {
			case 1 -> 0.0F;
			case 2 -> 90.0F;
			case 3 -> 180.0F;
			default -> -90.0F;
		};
	}
}
