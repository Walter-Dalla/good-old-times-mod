package com.goodoldtimes.client.portalgun;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalBlockEntity;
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

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/**
 * Feasibility prototype of the view through a linked portal (portalgun-view, lane proto): once per
 * frame, before the frame's own camera update, the world is drawn a second time from a point just in
 * front of the portal linked to the nearest one, and the image is kept in a texture that
 * {@link PortalRenderer} draws on that portal's cells. One portal at a time, every frame.
 *
 * <p>Capture A draws into the game's main target at the window's size and copies it out; capture B
 * ({@code PortalViewTargetMixin}) hands the game a small target of its own as the main target and
 * gives the window that size for the time of the capture.
 */
public final class PortalView {
	/** The texture id of the view; one, the prototype shows one portal. */
	public static final Identifier VIEW = GoodOldTimes.id("dynamic/portal_view");
	/** Size of capture B's target: the area the original drew. */
	static final int SMALL_WIDTH = 683;
	static final int SMALL_HEIGHT = 1355;
	/** Chunks around the player scanned for portals, each way. */
	private static final int SCAN_CHUNKS = 4;
	/** From the linked portal's plane to the eye of the capture, along the portal's normal. */
	private static final double EYE_DISTANCE = 1.5;
	/** From a cell's centre to the portal's plane (as {@link PortalRenderer}). */
	private static final double PLANE_DEPTH = 0.495;

	private record Handle(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle {
	}

	private static boolean enabled = true;
	private static char capture = 'B';
	/** Set while the world is drawn for the view: the frame hook does nothing then. */
	private static boolean capturing;
	private static @Nullable TextureTarget target;
	private static @Nullable ClientLevel targetLevel;
	/** The cell that owns the portal shown, and its other cell; null before the first capture. */
	private static @Nullable BlockPos shownCell;
	private static @Nullable BlockPos shownPair;
	/** The target and its id go at the start of the next frame, never during a capture. */
	private static boolean releaseQueued;
	private static long frames;
	private static long lastFrameNanos;
	private static long measuredFrames;
	private static long measuredNanos;

	private PortalView() {
	}

	/** Called once from {@link PortalGunClient#register}; touches nothing of the GPU nor of the level. */
	public static void register() {
		ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof PortalBlockEntity && (entity.getBlockPos().equals(shownCell) || entity.getBlockPos().equals(shownPair))) {
				releaseQueued = true;
			}
		});
	}

	/** Test switch; while off no capture runs and the portals show their plane. */
	public static void setEnabled(boolean on) {
		enabled = on;
		if (!on) {
			shownCell = null;
			shownPair = null;
		}
	}

	/** Test switch between capture A (window-sized, copied) and capture B (small target of its own). */
	public static void setCapture(char which) {
		if (which != 'A' && which != 'B') {
			throw new IllegalArgumentException("capture A or B, not " + which);
		}
		if (which != capture) {
			capture = which;
			releaseQueued = true;
		}
	}

	/** Whether the world is being drawn for the view right now. */
	public static boolean capturing() {
		return capturing;
	}

	/** The target capture B draws into while it runs, or null. */
	public static @Nullable RenderTarget captureTarget() {
		return capturing && capture == 'B' ? target : null;
	}

	/** Render targets alive: 0 or 1. */
	public static int liveTargets() {
		return target == null ? 0 : 1;
	}

	/** Calls of {@link #frame} so far. */
	public static long frames() {
		return frames;
	}

	/** Starts a new frame-time measurement. */
	public static void resetFrameClock() {
		measuredFrames = 0;
		measuredNanos = 0;
		lastFrameNanos = 0;
	}

	/** Mean time between two frames since {@link #resetFrameClock}, in milliseconds. */
	public static double meanFrameMillis() {
		return measuredFrames == 0 ? 0.0 : measuredNanos / 1_000_000.0 / measuredFrames;
	}

	/**
	 * The texture to draw on {@code portal}'s cell in place of the plane, or null for the plane. Inside
	 * capture B always the plane: the texture is the target being drawn on, and the game refuses it.
	 */
	public static @Nullable Identifier textureFor(PortalBlockEntity portal) {
		if (!enabled || target == null || shownCell == null || captureTarget() != null) {
			return null;
		}
		BlockPos pos = portal.getBlockPos();
		return pos.equals(shownCell) || pos.equals(shownPair) ? VIEW : null;
	}

	/** Once per frame, before the frame's own {@code GameRenderer.update}. */
	public static void frame() {
		if (capturing) {
			return;
		}
		frames++;
		long now = System.nanoTime();
		if (lastFrameNanos != 0) {
			measuredFrames++;
			measuredNanos += now - lastFrameNanos;
		}
		lastFrameNanos = now;
		Minecraft client = Minecraft.getInstance();
		if (releaseQueued || target != null && client.level != targetLevel) {
			release(client);
		}
		if (!enabled || client.level == null || client.player == null || client.isPaused()) {
			return;
		}
		PortalBlockEntity near = nearestLinked(client);
		PortalBlockEntity far = near == null ? null : linkedTo(client.level, near);
		if (far == null) {
			shownCell = null;
			shownPair = null;
			return;
		}
		open(client);
		capture(client, far);
		shownCell = near.getBlockPos();
		shownPair = near.pair();
	}

	/** The cell of a linked portal nearest the player, among the loaded chunks around them. */
	private static @Nullable PortalBlockEntity nearestLinked(Minecraft client) {
		PortalBlockEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		Vec3 eye = client.player.getEyePosition();
		for (PortalBlockEntity portal : portalsAround(client.level, client.player.blockPosition())) {
			if (!portal.linked()) {
				continue;
			}
			double distance = Vec3.atCenterOf(portal.getBlockPos()).distanceToSqr(eye);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = portal;
			}
		}
		return best;
	}

	/** A loaded cell of the portal of the same key and the other colour. */
	private static @Nullable PortalBlockEntity linkedTo(ClientLevel level, PortalBlockEntity near) {
		PortalColour other = near.colour().other();
		for (PortalBlockEntity portal : portalsAround(level, near.getBlockPos())) {
			if (portal.colour() == other && portal.key().equals(near.key()) && portal.pair() != null) {
				return portal;
			}
		}
		return null;
	}

	private static Iterable<PortalBlockEntity> portalsAround(ClientLevel level, BlockPos centre) {
		List<PortalBlockEntity> found = new ArrayList<>();
		int cx = centre.getX() >> 4;
		int cz = centre.getZ() >> 4;
		for (int x = cx - SCAN_CHUNKS; x <= cx + SCAN_CHUNKS; x++) {
			for (int z = cz - SCAN_CHUNKS; z <= cz + SCAN_CHUNKS; z++) {
				LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					if (entity instanceof PortalBlockEntity portal && portal.hasData() && portal.colour() != null && portal.pair() != null) {
						found.add(portal);
					}
				}
			}
		}
		return found;
	}

	/** Makes the target and its texture id, at the size the capture needs. */
	private static void open(Minecraft client) {
		int width;
		int height;
		if (capture == 'A') {
			RenderTarget main = client.gameRenderer.mainRenderTarget();
			width = main.width;
			height = main.height;
		} else {
			width = SMALL_WIDTH;
			height = SMALL_HEIGHT;
		}
		if (target != null && target.width == width && target.height == height) {
			return;
		}
		release(client);
		target = new TextureTarget("good-old-times portal view", width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
		targetLevel = client.level;
		GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		client.getTextureManager().registerProvider(VIEW,
				new ExternalTextureProvider(new Handle(target.getColorTextureView(), sampler), (id, path) -> { }));
	}

	private static void release(Minecraft client) {
		releaseQueued = false;
		shownCell = null;
		shownPair = null;
		if (target != null) {
			client.getTextureManager().release(VIEW);
			target.destroyBuffers();
			target = null;
			targetLevel = null;
		}
	}

	/** Draws the world seen from 1.5 blocks in front of {@code far}'s centre, looking straight out of it. */
	private static void capture(Minecraft client, PortalBlockEntity far) {
		PortalPlane plane = far.plane();
		Vec3 normal = normal(plane);
		BlockPos cell = far.getBlockPos();
		BlockPos pair = far.pair();
		Vec3 centre = new Vec3((cell.getX() + pair.getX()) / 2.0 + 0.5, (cell.getY() + pair.getY()) / 2.0 + 0.5,
				(cell.getZ() + pair.getZ()) / 2.0 + 0.5).subtract(normal.scale(PLANE_DEPTH));
		Vec3 eyeAt = centre.add(normal.scale(EYE_DISTANCE));
		float yaw = yaw(plane);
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
		capturing = true;
		try {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			camera.setEntity(eye);
			renderer.setRenderBlockOutline(false);
			if (capture == 'B') {
				window.setWidth(target.width);
				window.setHeight(target.height);
			}
			DeltaTracker delta = client.getDeltaTracker();
			renderer.update(delta);
			renderer.extract(delta, true);
			// Only the hand reads it from here to the frame's own extract: no hand in the view.
			renderer.gameRenderState().optionsRenderState.cameraType = CameraType.THIRD_PERSON_BACK;
			renderer.renderLevel();
			if (capture == 'A') {
				target.copyColorFrom(renderer.mainRenderTarget());
			}
		} finally {
			window.setWidth(windowWidth);
			window.setHeight(windowHeight);
			camera.setEntity(before);
			renderer.setRenderBlockOutline(true);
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
