package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;

/** Signature probe of the capture chain; never registered, never run. */
final class PortalViewProbe {
	static final Identifier VIEW = GoodOldTimes.id("dynamic/portal_view_0");

	private record Handle(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle {
	}

	private TextureTarget target;

	void open() {
		Minecraft client = Minecraft.getInstance();
		RenderTarget main = client.gameRenderer.mainRenderTarget();
		target = new TextureTarget("good-old-times portal view", main.width, main.height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
		GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		client.getTextureManager().registerProvider(VIEW,
				new ExternalTextureProvider(new Handle(target.getColorTextureView(), sampler), (id, path) -> { }));
	}

	void capture(double x, double y, double z, float yaw, float pitch) {
		Minecraft client = Minecraft.getInstance();
		GameRenderer renderer = client.gameRenderer;
		Camera camera = renderer.mainCamera();
		Entity before = camera.entity();
		Marker eye = new Marker(EntityTypes.MARKER, client.level);
		eye.setPos(x, y, z);
		eye.xo = x;
		eye.yo = y;
		eye.zo = z;
		eye.setYRot(yaw);
		eye.setXRot(pitch);
		eye.yRotO = yaw;
		eye.xRotO = pitch;
		CameraType type = client.options.getCameraType();
		client.options.setCameraType(CameraType.FIRST_PERSON);
		Window window = client.getWindow();
		int width = window.getWidth();
		int height = window.getHeight();
		try {
			camera.setEntity(eye);
			DeltaTracker delta = client.getDeltaTracker();
			renderer.update(delta);
			renderer.extract(delta, true);
			renderer.renderLevel();
			target.copyColorFrom(renderer.mainRenderTarget());
		} finally {
			camera.setEntity(before);
			client.options.setCameraType(type);
			window.setWidth(width);
			window.setHeight(height);
		}
	}

	RenderType type() {
		return RenderTypes.entityTranslucentEmissive(VIEW);
	}

	void close() {
		Minecraft.getInstance().getTextureManager().release(VIEW);
		target.destroyBuffers();
	}
}
