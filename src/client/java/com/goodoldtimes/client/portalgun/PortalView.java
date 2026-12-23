package com.goodoldtimes.client.portalgun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import net.minecraft.world.phys.Vec3;

/**
 * The view through linked portals: once per frame, before the frame's own camera update, the world is
 * drawn a second time from a point just in front of the portal linked to one of the portals, and the
 * image is kept in that portal's own texture, which {@link PortalRenderer} draws on its cells. One
 * portal per frame: of those the player's last frame drew ({@link #seen}), the one whose image is oldest.
 * A portal off screen keeps its last image and costs nothing.
 *
 * <p>The world is drawn into one scratch target of the image's size ({@code PortalViewTargetMixin} hands
 * it to the game as the main target, and the window has its size for that time) and then copied into the
 * portal's image. No pass so samples the texture it draws on, and a portal seen inside an image, its own
 * included, shows its last image.
 *
 * <p>The player's frame is left as it would be without the view: during a capture the game's section grid
 * stays centred on the player ({@code PortalViewSectionGridMixin}) and its section visibility is not
 * rebuilt, so an image holds the terrain sections the player's grid and visibility hold; its water and glass
 * keep the order sorted for the player ({@code PortalViewSortMixin}). A capture that
 * throws is logged and switches the view off until the game is started again.
 *
 * <p>What is kept, and until when:
 * <ul>
 * <li>portal loaded: its cells are in the index; the lower cell owns the image;
 * <li>{@link State#NONE}: no image;
 * <li>{@link State#PENDING}: no image yet, the turn will draw it;
 * <li>{@link State#LIVE}: one target and one texture id, made with the first image;
 * <li>portal unloaded, its data gone, the linked portal outside the player's section grid, or the link lost or made again to another portal: its image goes;
 * a new link starts {@code PENDING}, never with the old image;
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

	private record Handle(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle {
	}

	/** Two linked portals by their lower cells, as they were when an image was drawn. */
	private record Link(PortalBlockEntity near, PortalPlane nearPlane, PortalBlockEntity far, PortalPlane farPlane, ChannelKey key,
			PortalColour colour) {
	}

	/** The picture of the other side a portal shows. */
	private record Image(Link link, Identifier id, TextureTarget target) {
	}

	/** One loaded cell of a portal; only a portal's lower cell ever has an image. */
	private static final class Cell {
		final PortalBlockEntity portal;
		@Nullable Image image;
		/** The frame the image was last drawn in. */
		long drawn;
		/** The last frame that drew the portal for the player; {@link #NEVER} at first. */
		long seen = NEVER;

		Cell(PortalBlockEntity portal) {
			this.portal = portal;
		}
	}

	private static final long NEVER = -1;

	private static boolean enabled = true;
	/** Set while the world is drawn for the view: the frame hook does nothing then. */
	private static boolean capturing;
	/** The level the index is of. */
	private static @Nullable ClientLevel level;
	private static final Map<BlockPos, Cell> CELLS = new HashMap<>();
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
		level = next;
	}

	private static void dropImages() {
		CELLS.values().forEach(PortalView::dropImage);
		scratchReleased = true;
	}

	private static void dropImage(Cell cell) {
		if (cell.image != null) {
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

	/** Called when the player's own frame draws {@code portal}'s cell, upper or lower. */
	public static void seen(PortalBlockEntity portal) {
		Cell cell = lowerCell(portal);
		if (cell != null) {
			cell.seen = frames;
		}
	}

	/** What the portal of {@code portal}'s cell, upper or lower, shows. */
	public static State stateOf(PortalBlockEntity portal) {
		Cell cell = enabled ? lowerCell(portal) : null;
		Link link = cell == null ? null : link(cell);
		if (link == null) {
			return State.NONE;
		}
		return cell.image != null && cell.image.link.equals(link) ? State.LIVE : State.PENDING;
	}

	/** The texture of the image of {@code portal}'s portal, or null unless it is {@link State#LIVE}. */
	public static @Nullable Identifier textureFor(PortalBlockEntity portal) {
		return stateOf(portal) == State.LIVE ? lowerCell(portal).image.id : null;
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

	/** The link of a lower cell's portal to the loaded portal of its key and the other colour, or null. */
	private static @Nullable Link link(Cell cell) {
		PortalBlockEntity near = cell.portal;
		if (!owns(cell) || !near.linked() || near.moonLink()) {
			return null;
		}
		ChannelKey key = near.key();
		PortalColour other = near.colour().other();
		for (Cell candidate : CELLS.values()) {
			PortalBlockEntity far = candidate.portal;
			if (owns(candidate) && far.colour() == other && far.key().equals(key)) {
				return inSectionGrid(far) ? new Link(near, near.plane(), far, far.plane(), key, near.colour()) : null;
			}
		}
		return null;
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
		for (Cell cell : CELLS.values()) {
			if (cell.image != null && !cell.image.link.equals(link(cell))) {
				dropImage(cell);
			}
		}
		release(client);
		PortalViewStats.Capture drawn = null;
		if (enabled && client.level != null && client.player != null && !client.isPaused()) {
			Cell next = turn();
			if (next != null) {
				drawn = draw(client, next, link(next));
			}
		}
		int portals = (int) CELLS.values().stream().filter(PortalView::owns).count();
		int onScreen = (int) CELLS.values().stream().filter(cell -> owns(cell) && onScreen(cell)).count();
		STATS.frame(new PortalViewStats.Frame(now, drawn, false, portals, onScreen));
	}

	/** Whether the player's last frame, the one before this, drew the portal. */
	private static boolean onScreen(Cell cell) {
		return cell.seen == frames - 1;
	}

	/** The linked portal on screen whose image is oldest, one without an image first; null when there is none. */
	private static @Nullable Cell turn() {
		Cell oldest = null;
		for (Cell cell : CELLS.values()) {
			if (onScreen(cell) && (oldest == null || age(cell) > age(oldest)) && link(cell) != null) {
				oldest = cell;
			}
		}
		return oldest;
	}

	private static long age(Cell cell) {
		return cell.image == null ? Long.MAX_VALUE : frames - cell.drawn;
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
			int sections = capture(client, link.far);
			if (cell.image == null) {
				cell.image = image(client, link);
			}
			cell.image.target.copyColorFrom(scratch);
			cell.drawn = frames;
			return new PortalViewStats.Capture(start, System.nanoTime(), scratch.width, scratch.height, sections);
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

	/**
	 * Draws the world seen from 1.5 blocks in front of {@code far}'s centre, looking straight out of it.
	 *
	 * @return the terrain sections drawn
	 */
	private static int capture(Minecraft client, PortalBlockEntity far) {
		PortalPlane plane = far.plane();
		Vec3 normal = normal(plane);
		BlockPos cell = far.getBlockPos();
		BlockPos pair = far.pair();
		Vec3 centre = new Vec3((cell.getX() + pair.getX()) / 2.0 + 0.5, (cell.getY() + pair.getY()) / 2.0 + 0.5,
				(cell.getZ() + pair.getZ()) / 2.0 + 0.5).subtract(normal.scale(PLANE_DEPTH));
		Vec3 eyeAt = centre.add(normal.scale(EYE_DISTANCE));
		// The game refills its list of sections in the frustum only when the camera's yaw or pitch, as numbers,
		// changed: whole turns keep the capture's yaw 180 or more away from the player's, for this refill and the next.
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
			client.options.setCameraType(CameraType.FIRST_PERSON);
			camera.setEntity(eye);
			window.setWidth(scratch.width);
			window.setHeight(scratch.height);
			DeltaTracker delta = client.getDeltaTracker();
			renderer.update(delta);
			renderer.extract(delta, true);
			int sections = client.levelExtractor.countRenderedSections();
			// The section visibility, grown from the player's place, is neither invalidated nor rebuilt for this camera.
			cameraState.isFrustumCaptured = true;
			// Only the hand reads it from here to the frame's own extract: no hand in the view.
			renderer.gameRenderState().optionsRenderState.cameraType = CameraType.THIRD_PERSON_BACK;
			renderer.renderLevel();
			return sections;
		} finally {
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
