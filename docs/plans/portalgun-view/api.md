# API sheet: portalgun-view

Signatures from `scripts/mc-api.sh show` on the 26.4 jars (BASE 19659eb7), filtered to the members the lanes call. Read this first; call `mc-api.sh` only for what is missing. Everything under `com.mojang.renderpearl.api` is new to this repo (the GPU layer; `docs/fabric-delta/` does not cover it yet: add what you confirm). The chain in § Capture chain compiled against the jars in a copy of the tree (`compileClientJava` exit 0; the copy was deleted, the sources are in `.impl/portalgun-view/proto/keep/`); it was never run.

## Capture chain (compiled, not run)
The game's own second world render is `Minecraft.grabPanoramixScreenshot`: per face it sets the player's angles, then `gameRenderer.update(DeltaTracker.ONE)`, `gameRenderer.extract(DeltaTracker.ONE, true)`, `gameRenderer.renderLevel()`, and reads `gameRenderer.mainRenderTarget()`; around the six faces it calls `camera.enablePanoramicMode()`, `window.setWidth/setHeight` and `mainRenderTarget.resize(w, h)`, and restores them after.
```java
// probe: .impl/portalgun-view/proto/keep/PortalViewProbe.java
TextureTarget target = new TextureTarget("label", w, h, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT); // MainTarget uses these two formats
GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
record Handle(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle { }
client.getTextureManager().registerProvider(id, new ExternalTextureProvider(new Handle(target.getColorTextureView(), sampler), (i, path) -> { }));
Marker eye = new Marker(EntityTypes.MARKER, client.level);   // never added to the level; set pos, xo/yo/zo, rot, xRotO/yRotO
client.options.setCameraType(CameraType.FIRST_PERSON);        // Camera.alignWithEntity reads Options.getCameraType
camera.setEntity(eye);                                         // Camera.update puts the player back only when entity is null
renderer.update(delta); renderer.extract(delta, true); renderer.renderLevel();
target.copyColorFrom(renderer.mainRenderTarget());             // copies width x height of the receiver: same size as the source
camera.setEntity(before); client.options.setCameraType(type);
RenderTypes.entityTranslucentEmissive(id);                     // the texture id works like a file texture's
client.getTextureManager().release(id); target.destroyBuffers();
```
`GameRenderer.extract(delta, flag)`: `shouldRenderLevel = isGameLoadFinished() && flag && level != null`; it then extracts window, options, lightmap, camera, level and GUI state. `Camera.update` computes the projection from `Window.getWidth()/getHeight()` and the FOV from the private `calculateFov(float)` (the target of `CameraZoomMixin`). `LevelRenderer.render` reads the size and the textures from `gameRenderer.mainRenderTarget()` (private final field of `GameRenderer`).

## Mixin target: one capture per frame, before the frame's own update
`Minecraft.renderFrame(boolean)`, owner class of the INVOKE is `net/minecraft/client/renderer/GameRenderer` (`javap -c -p net.minecraft.client.Minecraft`):
```
354: invokevirtual // Method net/minecraft/client/gui/Gui.update:(Lnet/minecraft/client/DeltaTracker;)V
379: invokevirtual // Method net/minecraft/client/multiplayer/ClientLevel.update:()V
390: invokevirtual // Method net/minecraft/client/renderer/GameRenderer.update:(Lnet/minecraft/client/DeltaTracker;)V
406: invokevirtual // Method pick:(F)V
444: invokevirtual // Method net/minecraft/client/renderer/GameRenderer.extract:(Lnet/minecraft/client/DeltaTracker;Z)V
518: invokevirtual // Method net/minecraft/client/renderer/GameRenderer.render:()V
734: invokeinterface // InterfaceMethod com/mojang/renderpearl/api/device/GpuSurface.present:()V
772: invokevirtual // Method net/minecraft/client/renderer/LevelRenderer.endFrame:()V
```
`grabPanoramixScreenshot` holds the only other `GameRenderer.update` call in `Minecraft` (offset 356 of that method).

## Client gametest (measured in the harness copy)
`fabricApi.configureTests { enableClientGameTests = true }` adds the task `runClientGameTest`; `check --dry-run` still lists only `runGameTest` and `test`, so `build` does not start a client. Entry point key `fabric-client-gametest` in `src/gametest/resources/fabric.mod.json` (`EntryPointsTest` stays green with it). Run: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 DISPLAY=:0 ./gradlew runClientGameTest -q` (WSLg; OpenGL on llvmpipe, the Vulkan backend finds no device). Under `xvfb-run` the client finds no GLX visual and hangs: never use it. Screenshots land in `build/run/clientGameTest/screenshots/`, 854x480. Smoke test: `.impl/portalgun-view/proto/keep/ViewSmokeClientTest.java`.

## net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
```
public interface net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest {
public abstract void runTest(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext);
}
```

## ClientGameTestContext
```
public interface net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext {
public static final int NO_TIMEOUT;
public static final int DEFAULT_TIMEOUT;
public abstract void waitTick();
public abstract void waitTicks(int);
public abstract int waitFor(java.util.function.Predicate<net.minecraft.client.Minecraft>);
public abstract int waitFor(java.util.function.Predicate<net.minecraft.client.Minecraft>, int);
public abstract int waitForScreen(java.lang.Class<? extends net.minecraft.client.gui.screens.Screen>);
public abstract void setScreen(java.util.function.Supplier<net.minecraft.client.gui.screens.Screen>);
public abstract void clickScreenButton(java.lang.String);
public abstract boolean tryClickScreenButton(java.lang.String);
public default java.nio.file.Path takeScreenshot(java.lang.String);
public abstract java.nio.file.Path takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions);
public default void assertScreenshotEquals(java.lang.String);
public abstract void assertScreenshotEquals(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions);
public default org.joml.Vector2i assertScreenshotContains(java.lang.String);
public abstract org.joml.Vector2i assertScreenshotContains(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotComparisonOptions);
public abstract net.fabricmc.fabric.api.client.gametest.v1.TestInput getInput();
public abstract net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder worldBuilder();
public abstract void restoreDefaultGameOptions();
public abstract <E extends java.lang.Throwable> void runOnClient(org.apache.commons.lang3.function.FailableConsumer<net.minecraft.client.Minecraft, E>) throws E;
public abstract <T, E extends java.lang.Throwable> T computeOnClient(org.apache.commons.lang3.function.FailableFunction<net.minecraft.client.Minecraft, T, E>) throws E;
}
```

## TestSingleplayerContext
```
public interface net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext extends java.lang.AutoCloseable {
public abstract net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave getWorldSave();
public abstract net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection getConnection();
public abstract net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext getServer();
public abstract void close();
}
```

## TestServerConnection
```
public interface net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection {
public static final int DEFAULT_CHUNK_LOAD_TIMEOUT;
public default int waitForChunksDownload();
public abstract int waitForChunksDownload(int);
public default int waitForChunksRender();
public default int waitForChunksRender(int);
public default int waitForChunksRender(boolean);
public abstract int waitForChunksRender(boolean, int);
public abstract void waitForClientboundPackets();
public abstract void waitForServerboundPackets();
public abstract void waitForClientboundEntityUpdates(net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<?>...);
public abstract net.minecraft.client.player.LocalPlayer getClientPlayer();
public abstract net.minecraft.server.level.ServerPlayer getServerPlayer();
public abstract net.minecraft.client.multiplayer.ClientLevel getClientLevel();
public abstract net.minecraft.server.level.ServerLevel getServerLevel();
}
```

## TestServerContext
```
public interface net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext {
public abstract void runCommand(java.lang.String);
public abstract <E extends java.lang.Throwable> void runOnServer(org.apache.commons.lang3.function.FailableConsumer<net.minecraft.server.MinecraftServer, E>) throws E;
public abstract <T, E extends java.lang.Throwable> T computeOnServer(org.apache.commons.lang3.function.FailableFunction<net.minecraft.server.MinecraftServer, T, E>) throws E;
public abstract int waitFor(java.util.function.Predicate<net.minecraft.server.MinecraftServer>);
public abstract int waitFor(java.util.function.Predicate<net.minecraft.server.MinecraftServer>, int);
}
```

## TestWorldBuilder
```
public interface net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder {
public abstract net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder setUseConsistentSettings(boolean);
public abstract net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder adjustSettings(java.util.function.Consumer<net.minecraft.client.gui.screens.worldselection.WorldCreationUiState>);
public abstract net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext create();
public default net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext createServer();
public abstract net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext createServer(java.util.Properties);
}
```

## TestScreenshotOptions
```
public interface net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions extends net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotCommonOptions<net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions> {
public static net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions of(java.lang.String);
}
```

## TestScreenshotCommonOptions
```
public interface net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotCommonOptions<SELF extends net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotCommonOptions<SELF>> {
public abstract SELF disableCounterPrefix();
public abstract SELF withDeltaTicks(float);
public abstract SELF withSize(int, int);
public abstract SELF withDestinationDir(java.nio.file.Path);
}
```

## TestInput
```
public abstract void holdKey(net.minecraft.client.KeyMapping);
public abstract void holdKey(java.util.function.Function<net.minecraft.client.Options, net.minecraft.client.KeyMapping>);
public abstract void holdKey(com.mojang.blaze3d.platform.InputConstants$Key);
public abstract void holdKey(int);
public abstract void pressKey(net.minecraft.client.KeyMapping);
public abstract void pressKey(java.util.function.Function<net.minecraft.client.Options, net.minecraft.client.KeyMapping>);
public abstract void pressKey(com.mojang.blaze3d.platform.InputConstants$Key);
public abstract void pressKey(int);
public abstract void holdKeyFor(net.minecraft.client.KeyMapping, int);
public abstract void holdKeyFor(java.util.function.Function<net.minecraft.client.Options, net.minecraft.client.KeyMapping>, int);
public abstract void holdKeyFor(com.mojang.blaze3d.platform.InputConstants$Key, int);
public abstract void holdKeyFor(int, int);
public abstract void setCursorPos(double, double);
public abstract void moveCursor(double, double);
public abstract void resizeWindow(int, int);
```

## GameRenderer
```
public net.minecraft.client.renderer.state.GameRenderState gameRenderState();
public void setRenderBlockOutline(boolean);
public void resize(int, int);
public void update(net.minecraft.client.DeltaTracker);
public void extract(net.minecraft.client.DeltaTracker, boolean);
public void render();
public void renderLevel();
public net.minecraft.client.Camera mainCamera();
public com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget();
```

## Minecraft
```
public final net.minecraft.client.renderer.LevelRenderer levelRenderer;
public final net.minecraft.client.renderer.GameRenderer gameRenderer;
public final net.minecraft.client.Options options;
public net.minecraft.client.multiplayer.ClientLevel level;
public net.minecraft.client.player.LocalPlayer player;
public void renderFrame(boolean);
public int getFps();
public net.minecraft.client.renderer.texture.TextureManager getTextureManager();
public boolean isPaused();
public net.minecraft.world.entity.Entity getCameraEntity();
public void setCameraEntity(net.minecraft.world.entity.Entity);
public net.minecraft.client.DeltaTracker getDeltaTracker();
public com.mojang.blaze3d.platform.Window getWindow();
```

## net.minecraft.client.Camera
Fields are private (`entity`, `position`, `rotation`, `fov`, `detached`); a roll needs an accessor mixin on `rotation`.
```
public void update(net.minecraft.client.DeltaTracker);
public boolean isPanoramicMode();
public float getFov();
protected void setRotation(float, float);
protected void setPosition(double, double, double);
protected void setPosition(net.minecraft.world.phys.Vec3);
public net.minecraft.world.phys.Vec3 position();
public float xRot();
public float yRot();
public org.joml.Quaternionf rotation();
public net.minecraft.world.entity.Entity entity();
public void setEntity(net.minecraft.world.entity.Entity);
public boolean isDetached();
public void enablePanoramicMode();
public void disablePanoramicMode();
```

## LevelRenderer
```
public void render(com.mojang.blaze3d.resource.GraphicsResourceAllocator, boolean, net.minecraft.client.renderer.state.level.CameraRenderState, com.mojang.renderpearl.api.buffers.GpuBufferSlice, boolean);
public void resize(int, int);
public void endFrame();
public boolean hasRenderedAllSections();
public net.minecraft.client.renderer.ViewArea viewArea();
public it.unimi.dsi.fastutil.objects.ObjectArrayList<net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection> visibleSections();
public net.minecraft.client.renderer.SectionOcclusionGraph sectionOcclusionGraph();
```

## LevelExtractor
```
public class net.minecraft.client.renderer.extract.LevelExtractor implements net.minecraft.server.packs.resources.ResourceManagerReloadListener {
public net.minecraft.client.renderer.extract.LevelExtractor(net.minecraft.client.Minecraft, net.minecraft.client.renderer.state.level.LevelRenderState, net.minecraft.client.renderer.LevelRenderer);
public void extract(net.minecraft.client.DeltaTracker, net.minecraft.client.Camera, float);
public void queueTransientBlock(net.minecraft.client.renderer.extract.TransientBlock);
public int countRenderedSections();
public int getRenderedEntityCount();
```

## GameRenderState
```
public class net.minecraft.client.renderer.state.GameRenderState implements net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
public final net.minecraft.client.renderer.state.level.LevelRenderState levelRenderState;
public final net.minecraft.client.renderer.state.LightmapRenderState lightmapRenderState;
public final net.minecraft.client.renderer.state.gui.GuiRenderState guiRenderState;
public final net.minecraft.client.renderer.state.OptionsRenderState optionsRenderState;
public final net.minecraft.client.renderer.state.WindowRenderState windowRenderState;
public final java.util.List<net.minecraft.resources.Identifier> requestedPostEffects;
public boolean shouldRenderLevel;
public int framerateLimit;
public boolean readyForLevelRendering;
public net.minecraft.client.renderer.state.GameRenderState();
}
```

## CameraRenderState
```
public class net.minecraft.client.renderer.state.level.CameraRenderState implements net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
public net.minecraft.core.BlockPos blockPos;
public net.minecraft.world.phys.Vec3 pos;
public float xRot;
public float yRot;
public boolean initialized;
public boolean isPanoramicMode;
public boolean isFrustumCaptured;
public boolean isFirstPerson;
public boolean smartCull;
public org.joml.Quaternionf orientation;
public float cameraEntityPartialTicks;
public net.minecraft.client.renderer.culling.Frustum cullFrustum;
public net.minecraft.world.level.material.FogType fogType;
public net.minecraft.client.renderer.fog.FogData fogData;
public float hudFov;
public float depthFar;
public org.joml.Matrix4f projectionMatrix;
public org.joml.Matrix4f viewRotationMatrix;
public net.minecraft.client.renderer.state.level.CameraEntityRenderState entityRenderState;
public net.minecraft.client.renderer.state.level.CameraRenderState();
}
```

## DeltaTracker
```
public interface net.minecraft.client.DeltaTracker {
public static final net.minecraft.client.DeltaTracker ZERO;
public static final net.minecraft.client.DeltaTracker ONE;
public abstract float getGameTimeDeltaTicks();
public abstract float getGameTimeDeltaPartialTick(boolean);
public abstract float getRealtimeDeltaTicks();
}
```

## com.mojang.blaze3d.pipeline.RenderTarget
```
public abstract class com.mojang.blaze3d.pipeline.RenderTarget {
public int width;
public int height;
protected final java.lang.String label;
protected final com.mojang.renderpearl.api.GpuFormat colorFormat;
protected final com.mojang.renderpearl.api.GpuFormat depthFormat;
protected com.mojang.renderpearl.api.textures.GpuTexture colorTexture;
protected com.mojang.renderpearl.api.textures.GpuTextureView colorTextureView;
protected com.mojang.renderpearl.api.textures.GpuTexture depthTexture;
protected com.mojang.renderpearl.api.textures.GpuTextureView depthTextureView;
public com.mojang.blaze3d.pipeline.RenderTarget(java.lang.String, com.mojang.renderpearl.api.GpuFormat, com.mojang.renderpearl.api.GpuFormat);
public void resize(int, int);
public void destroyBuffers();
public void copyDepthFrom(com.mojang.blaze3d.pipeline.RenderTarget);
public void copyColorFrom(com.mojang.blaze3d.pipeline.RenderTarget);
public void createBuffers(int, int);
public void blitAndBlendToTexture(com.mojang.renderpearl.api.textures.GpuTextureView);
public com.mojang.renderpearl.api.textures.GpuTexture getColorTexture();
public com.mojang.renderpearl.api.textures.GpuTextureView getColorTextureView();
public com.mojang.renderpearl.api.textures.GpuTexture getDepthTexture();
public com.mojang.renderpearl.api.textures.GpuTextureView getDepthTextureView();
public boolean hasDepth();
}
```

## TextureTarget
```
public class com.mojang.blaze3d.pipeline.TextureTarget extends com.mojang.blaze3d.pipeline.RenderTarget {
public com.mojang.blaze3d.pipeline.TextureTarget(java.lang.String, int, int, com.mojang.renderpearl.api.GpuFormat, com.mojang.renderpearl.api.GpuFormat);
}
```

## MainTarget
```
public class com.mojang.blaze3d.pipeline.MainTarget extends com.mojang.blaze3d.pipeline.RenderTarget {
public static final int DEFAULT_WIDTH;
public static final int DEFAULT_HEIGHT;
public com.mojang.blaze3d.pipeline.MainTarget(int, int);
}
```

## GpuFormat
```
public static final com.mojang.renderpearl.api.GpuFormat RGBA8_UNORM;
public static final com.mojang.renderpearl.api.GpuFormat D32_FLOAT;
public static final com.mojang.renderpearl.api.GpuFormat D32_FLOAT_S8_UINT;
public static final com.mojang.renderpearl.api.GpuFormat D24_UNORM_S8_UINT;
public boolean hasColorAspect();
public boolean hasDepthAspect();
```

## com.mojang.blaze3d.platform.Window
```
public int getWidth();
public void setWidth(int);
public int getHeight();
public void setHeight(int);
```

## RenderSystem
```
public static com.mojang.blaze3d.systems.SamplerCache getSamplerCache();
public static void assertOnRenderThread();
public static com.mojang.renderpearl.api.device.GpuDevice getDevice();
```

## SamplerCache
```
public class com.mojang.blaze3d.systems.SamplerCache {
public com.mojang.blaze3d.systems.SamplerCache();
public void initialize();
public com.mojang.renderpearl.api.textures.GpuSampler getSampler(com.mojang.renderpearl.api.textures.AddressMode, com.mojang.renderpearl.api.textures.AddressMode, com.mojang.renderpearl.api.textures.FilterMode, com.mojang.renderpearl.api.textures.FilterMode, boolean);
public com.mojang.renderpearl.api.textures.GpuSampler getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode);
public com.mojang.renderpearl.api.textures.GpuSampler getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode, boolean);
public com.mojang.renderpearl.api.textures.GpuSampler getRepeat(com.mojang.renderpearl.api.textures.FilterMode);
public com.mojang.renderpearl.api.textures.GpuSampler getRepeat(com.mojang.renderpearl.api.textures.FilterMode, boolean);
public void close();
}
```

## FilterMode
```
public final class com.mojang.renderpearl.api.textures.FilterMode extends java.lang.Enum<com.mojang.renderpearl.api.textures.FilterMode> {
public static final com.mojang.renderpearl.api.textures.FilterMode NEAREST;
public static final com.mojang.renderpearl.api.textures.FilterMode LINEAR;
public static com.mojang.renderpearl.api.textures.FilterMode[] values();
public static com.mojang.renderpearl.api.textures.FilterMode valueOf(java.lang.String);
}
```

## GpuTextureView
```
public interface com.mojang.renderpearl.api.textures.GpuTextureView extends com.mojang.renderpearl.util.UncheckedAutoCloseable {
public abstract boolean isClosed();
public abstract com.mojang.renderpearl.api.textures.GpuTexture texture();
public abstract int baseMipLevel();
public abstract int mipLevels();
public abstract int getWidth(int);
public abstract int getHeight(int);
}
```

## GpuTexture
```
public interface com.mojang.renderpearl.api.textures.GpuTexture extends com.mojang.renderpearl.util.UncheckedAutoCloseable {
public static final int USAGE_COPY_DST;
public static final int USAGE_COPY_SRC;
public static final int USAGE_TEXTURE_BINDING;
public static final int USAGE_RENDER_ATTACHMENT;
public static final int USAGE_CUBEMAP_COMPATIBLE;
public abstract int getWidth(int);
public abstract int getHeight(int);
public abstract int getDepthOrLayers();
public abstract int getMipLevels();
public abstract com.mojang.renderpearl.api.GpuFormat getFormat();
public abstract int usage();
public abstract java.lang.String getLabel();
public abstract boolean isClosed();
}
```

## GpuSampler
```
public interface com.mojang.renderpearl.api.textures.GpuSampler extends com.mojang.renderpearl.util.UncheckedAutoCloseable {
public abstract com.mojang.renderpearl.api.textures.AddressMode getAddressModeU();
public abstract com.mojang.renderpearl.api.textures.AddressMode getAddressModeV();
public abstract com.mojang.renderpearl.api.textures.FilterMode getMinFilter();
public abstract com.mojang.renderpearl.api.textures.FilterMode getMagFilter();
public abstract int getMaxAnisotropy();
public abstract java.util.OptionalDouble getMaxLod();
public abstract boolean isClosed();
}
```

## CommandEncoder
```
public abstract void submit();
public default com.mojang.renderpearl.api.commands.RenderPass createRenderPass(java.util.function.Supplier<java.lang.String>, com.mojang.renderpearl.api.pipeline.RenderPassLayout, com.mojang.renderpearl.api.textures.GpuTextureView, java.util.Optional<org.joml.Vector4fc>);
public default com.mojang.renderpearl.api.commands.RenderPass createRenderPass(java.util.function.Supplier<java.lang.String>, com.mojang.renderpearl.api.pipeline.RenderPassLayout, com.mojang.renderpearl.api.textures.GpuTextureView, java.util.Optional<org.joml.Vector4fc>, com.mojang.renderpearl.api.textures.GpuTextureView, java.util.OptionalDouble);
public default com.mojang.renderpearl.api.commands.RenderPass createRenderPass(java.util.function.Supplier<java.lang.String>, com.mojang.renderpearl.api.pipeline.RenderPassLayout, com.mojang.renderpearl.api.textures.GpuTextureView, java.util.Optional<org.joml.Vector4fc>, com.mojang.renderpearl.api.textures.GpuTextureView, java.util.OptionalDouble, com.mojang.renderpearl.api.commands.RenderPass$RenderArea);
public default com.mojang.renderpearl.api.commands.RenderPass createRenderPass(java.util.function.Supplier<java.lang.String>, com.mojang.renderpearl.api.pipeline.RenderPassLayout, com.mojang.renderpearl.api.textures.GpuTextureView, com.mojang.renderpearl.api.textures.GpuTextureView...);
public abstract com.mojang.renderpearl.api.commands.RenderPass createRenderPass(com.mojang.renderpearl.api.commands.RenderPassDescriptor);
public abstract void clearColorTexture(com.mojang.renderpearl.api.textures.GpuTexture, org.joml.Vector4fc);
public abstract void clearColorAndDepthTextures(com.mojang.renderpearl.api.textures.GpuTexture, org.joml.Vector4fc, com.mojang.renderpearl.api.textures.GpuTexture, double);
public abstract void clearDepthTexture(com.mojang.renderpearl.api.textures.GpuTexture, double);
public abstract void copyTextureToTexture(com.mojang.renderpearl.api.textures.GpuTexture, com.mojang.renderpearl.api.textures.GpuTexture, int, int, int, int, int, int, int);
```

## TextureManager
```
public class net.minecraft.client.renderer.texture.TextureManager implements net.minecraft.server.packs.resources.PreparableReloadListener,com.mojang.renderpearl.util.UncheckedAutoCloseable {
public net.minecraft.client.renderer.texture.TextureManager(net.minecraft.server.packs.resources.ResourceManager);
public <ResourcesType extends net.minecraft.client.renderer.texture.TextureProvider$IntermediaryResources, HandleType extends net.minecraft.client.renderer.texture.TextureHandle> void registerProvider(net.minecraft.resources.Identifier, net.minecraft.client.renderer.texture.TextureProvider<ResourcesType, HandleType>);
public net.minecraft.client.renderer.texture.TextureHandle getTexture(net.minecraft.resources.Identifier);
public void release(net.minecraft.resources.Identifier);
public void close();
public java.util.concurrent.CompletableFuture<java.lang.Void> reload(net.minecraft.server.packs.resources.PreparableReloadListener$SharedState, java.util.concurrent.Executor, net.minecraft.server.packs.resources.PreparableReloadListener$PreparationBarrier, java.util.concurrent.Executor);
public void dumpTextures(java.nio.file.Path);
}
```

## TextureHandle
```
public interface net.minecraft.client.renderer.texture.TextureHandle {
public abstract com.mojang.renderpearl.api.textures.GpuTextureView textureView();
public abstract com.mojang.renderpearl.api.textures.GpuSampler sampler();
}
```

## TextureProvider
```
public interface net.minecraft.client.renderer.texture.TextureProvider<ResourcesType extends net.minecraft.client.renderer.texture.TextureProvider$IntermediaryResources, HandleType extends net.minecraft.client.renderer.texture.TextureHandle> {
public abstract ResourcesType prepareState(net.minecraft.server.packs.resources.ResourceManager, net.minecraft.resources.Identifier) throws java.io.IOException;
public abstract ResourcesType missingState();
public abstract HandleType createTexture(ResourcesType, net.minecraft.resources.Identifier);
public abstract void dumpContents(net.minecraft.resources.Identifier, java.nio.file.Path, HandleType);
public abstract void releaseTexture(HandleType);
}
```

## ExternalTextureProvider
```
public class net.minecraft.client.renderer.texture.ExternalTextureProvider implements net.minecraft.client.renderer.texture.TextureProvider<net.minecraft.client.renderer.texture.ExternalTextureProvider$ExternalTexture, net.minecraft.client.renderer.texture.TextureHandle> {
public net.minecraft.client.renderer.texture.ExternalTextureProvider(net.minecraft.client.renderer.texture.TextureHandle, net.minecraft.client.renderer.texture.ExternalTextureProvider$Dumper);
public net.minecraft.client.renderer.texture.ExternalTextureProvider(net.minecraft.client.renderer.texture.TextureResources);
public net.minecraft.client.renderer.texture.ExternalTextureProvider$ExternalTexture prepareState(net.minecraft.server.packs.resources.ResourceManager, net.minecraft.resources.Identifier) throws java.io.IOException;
public net.minecraft.client.renderer.texture.ExternalTextureProvider$ExternalTexture missingState();
public net.minecraft.client.renderer.texture.TextureHandle createTexture(net.minecraft.client.renderer.texture.ExternalTextureProvider$ExternalTexture, net.minecraft.resources.Identifier);
public void dumpContents(net.minecraft.resources.Identifier, java.nio.file.Path, net.minecraft.client.renderer.texture.TextureHandle);
public void releaseTexture(net.minecraft.client.renderer.texture.TextureHandle);
public net.minecraft.client.renderer.texture.TextureHandle createTexture(net.minecraft.client.renderer.texture.TextureProvider$IntermediaryResources, net.minecraft.resources.Identifier);
public net.minecraft.client.renderer.texture.TextureProvider$IntermediaryResources missingState();
public net.minecraft.client.renderer.texture.TextureProvider$IntermediaryResources prepareState(net.minecraft.server.packs.resources.ResourceManager, net.minecraft.resources.Identifier) throws java.io.IOException;
}
```

## ExternalTextureProvider$Dumper
```
public interface net.minecraft.client.renderer.texture.ExternalTextureProvider$Dumper {
public abstract void dumpContents(net.minecraft.resources.Identifier, java.nio.file.Path);
}
```

## TextureResources
```
public final class net.minecraft.client.renderer.texture.TextureResources extends java.lang.Record implements net.minecraft.client.renderer.texture.TextureHandle {
public net.minecraft.client.renderer.texture.TextureResources(com.mojang.renderpearl.api.textures.GpuTexture, com.mojang.renderpearl.api.textures.GpuTextureView, com.mojang.renderpearl.api.textures.GpuSampler);
public net.minecraft.client.renderer.texture.TextureResources(com.mojang.renderpearl.api.textures.GpuTexture, com.mojang.renderpearl.api.textures.GpuTextureView, com.mojang.renderpearl.api.textures.GpuSampler, java.util.function.IntUnaryOperator);
public void dumpContents(net.minecraft.resources.Identifier, java.nio.file.Path);
public static net.minecraft.client.renderer.texture.TextureResources from2dImage(java.util.function.Supplier<java.lang.String>, com.mojang.blaze3d.platform.NativeImage);
public static net.minecraft.client.renderer.texture.TextureResources from2dImage(java.util.function.Supplier<java.lang.String>, com.mojang.blaze3d.platform.NativeImage, com.mojang.renderpearl.api.textures.GpuSampler);
public void close();
public final java.lang.String toString();
public final int hashCode();
public final boolean equals(java.lang.Object);
public com.mojang.renderpearl.api.textures.GpuTexture texture();
public com.mojang.renderpearl.api.textures.GpuTextureView textureView();
public com.mojang.renderpearl.api.textures.GpuSampler sampler();
public java.util.function.IntUnaryOperator dumpModifier();
}
```

## net.minecraft.client.Screenshot
```
public static void grab(java.io.File, com.mojang.blaze3d.pipeline.RenderTarget, java.util.function.Consumer<net.minecraft.network.chat.Component>);
public static void grab(net.minecraft.client.Minecraft, boolean);
public static void grab(java.io.File, java.lang.String, com.mojang.blaze3d.pipeline.RenderTarget, int, java.util.function.Consumer<net.minecraft.network.chat.Component>);
public static void takeScreenshot(com.mojang.blaze3d.pipeline.RenderTarget, java.util.function.Consumer<com.mojang.blaze3d.platform.NativeImage>);
public static void takeScreenshot(com.mojang.blaze3d.pipeline.RenderTarget, int, java.util.function.Consumer<com.mojang.blaze3d.platform.NativeImage>);
```

## NativeImage
```
public void close();
public int getWidth();
public int getHeight();
public int getPixel(int, int);
public int[] getPixelsABGR();
public int[] getPixels();
public void writeToFile(java.io.File) throws java.io.IOException;
public void writeToFile(java.nio.file.Path) throws java.io.IOException;
public java.nio.ByteBuffer getPixelBytes();
```

## net.minecraft.world.entity.Marker
```
public net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType<?>, net.minecraft.world.level.Level);
```

## EntityTypes
```
public static final net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Marker> MARKER;
```

## Options
```
public net.minecraft.client.CameraType getCameraType();
public void setCameraType(net.minecraft.client.CameraType);
public int getEffectiveRenderDistance();
```

## ClientBlockEntityEvents
```
public final class net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents$Load> BLOCK_ENTITY_LOAD;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents$Unload> BLOCK_ENTITY_UNLOAD;
}
```

## ClientBlockEntityEvents$Load
```
public interface net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents$Load {
public abstract void onLoad(net.minecraft.world.level.block.entity.BlockEntity, net.minecraft.client.multiplayer.ClientLevel);
}
```

## ClientBlockEntityEvents$Unload
```
public interface net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents$Unload {
public abstract void onUnload(net.minecraft.world.level.block.entity.BlockEntity, net.minecraft.client.multiplayer.ClientLevel);
}
```

## LevelRenderEvents
```
public final class net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents {
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeBlockOutline> BEFORE_BLOCK_OUTLINE;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeGizmos> BEFORE_GIZMOS;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$CollectSubmits> COLLECT_SUBMITS;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeRenderPass> BEFORE_RENDER_PASS;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$StartMain> START_MAIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$AfterOpaqueTerrain> AFTER_OPAQUE_TERRAIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$AfterSolidFeatures> AFTER_SOLID_FEATURES;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$AfterTranslucentFeatures> AFTER_TRANSLUCENT_FEATURES;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeTranslucentTerrain> BEFORE_TRANSLUCENT_TERRAIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$AfterTranslucentTerrain> AFTER_TRANSLUCENT_TERRAIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$EndMain> END_MAIN;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$AfterRenderPass> AFTER_RENDER_PASS;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents$AfterBlockOutlineExtraction> AFTER_BLOCK_OUTLINE_EXTRACTION;
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents$EndExtraction> END_EXTRACTION;
}
```
