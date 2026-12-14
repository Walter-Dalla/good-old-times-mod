# API sheet · portalgun-core (Minecraft 26.4, from `scripts/mc-api.sh show`, 2026-12-13)
Signatures copied from the tool's output; a member not listed here is checked with `/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>` before use.
Already used in `src/` (copy from the cited use, not repeated here): entity without model and its type (`src/main/java/com/goodoldtimes/ic2/MiningLaserEntity.java`, `Ic2Laser.java:31-41`), entity renderer registration and `KeyMapping` (`src/client/java/com/goodoldtimes/client/ic2/Ic2ItemsClient.java:32-58`), payload C2S (`src/main/java/com/goodoldtimes/ic2/Ic2Keys.java:39-84`), `Player.getKnownMovement()` (`src/main/java/com/goodoldtimes/ic2/JetpackItem.java:165`), `DefaultCustomIngredients.components` (`src/client/java/com/goodoldtimes/client/datagen/Ic2FoamData.java:139`), `ItemModelUtils.select` (`src/client/java/com/goodoldtimes/client/datagen/Ic2BrewingData.java:213`), `submitCustomGeometry` and `RenderTypes.entityTranslucentEmissive` (grep in `src/client`), mixin (`src/main/java/com/goodoldtimes/mixin/`), data component (`Ic2Laser.java:25-29`).
If `bc-builders-gates` is in `master` when this runs, `SavedData` already has a use there: copy it.

## TeleportTransition (net.minecraft.world.level.portal)
```
public TeleportTransition(ServerLevel, Vec3 position, Vec3 deltaMovement, float yRot, float xRot, TeleportTransition$PostTeleportTransition);
public TeleportTransition(ServerLevel, Vec3, Vec3, float, float, java.util.Set<net.minecraft.world.entity.Relative>, TeleportTransition$PostTeleportTransition);
public static final TeleportTransition$PostTeleportTransition DO_NOTHING;
```
## Relative (net.minecraft.world.entity)
```
X, Y, Z, Y_ROT, X_ROT, DELTA_X, DELTA_Y, DELTA_Z, ROTATE_DELTA; static Set<Relative> ALL, ROTATION, DELTA;
```
## Entity / ServerPlayer / Player
```
Entity: public Entity teleport(TeleportTransition);
Entity: public boolean teleportTo(ServerLevel, double, double, double, Set<Relative>, float, float, boolean);
Entity: public void setDeltaMovement(Vec3); public Vec3 getKnownMovement(); public double fallDistance; public void resetFallDistance(); public boolean needsSync;
ServerPlayer: public ServerPlayer teleport(TeleportTransition); public Vec3 getKnownMovement(); public void setKnownMovement(Vec3);
LocalPlayer: public float xBob; public float xBobO;
```
## SavedData / SavedDataType / SavedDataStorage
```
SavedDataType: public SavedDataType(Identifier, java.util.function.Supplier<T>, com.mojang.serialization.Codec<T>, net.minecraft.util.datafix.DataFixTypes);
SavedData: public SavedData(); public void setDirty();
SavedDataStorage (net.minecraft.world.level.storage): public <T extends SavedData> T computeIfAbsent(SavedDataType<T>); public <T extends SavedData> T get(SavedDataType<T>);
ServerLevel: public SavedDataStorage getDataStorage();
```
`DimensionDataStorage` is ABSENT in 26.4. The fourth argument (`DataFixTypes`) as `null` is [inferred]: the item that creates `PortalNetwork` proves it in a gametest.
## BlockBehaviour (hooks of the portal block)
```
protected void neighborChanged(BlockState, Level, BlockPos, Block, net.minecraft.world.level.redstone.Orientation, boolean);
protected void onPlace(BlockState, Level, BlockPos, BlockState, boolean);
protected void affectNeighborsAfterRemoval(BlockState, ServerLevel, BlockPos, boolean);
protected VoxelShape getShape(BlockState, BlockGetter, BlockPos, CollisionContext);
Properties: noCollision(); noOcclusion(); lightLevel(ToIntFunction<BlockState>); strength(float); noLootTable(); pushReaction(PushReaction); noTerrainParticles(); replaceable(); air();
BlockStateBase: isSolidRender(); canBeReplaced(); isFaceSturdy(BlockGetter, BlockPos, Direction); isCollisionShapeFullBlock(BlockGetter, BlockPos);
FallingBlockEntity: public static FallingBlockEntity fall(Level, BlockPos, BlockState);
```
## ClientPreAttackCallback (net.fabricmc.fabric.api.event.client.player)
```
public static final Event<ClientPreAttackCallback> EVENT;
public abstract boolean onClientPlayerPreAttack(Minecraft, LocalPlayer, int clickCount);   // true cancels the attack and the block breaking
```
## FabricItem (net.fabricmc.fabric.api.item.v1)
```
public default boolean allowComponentsUpdateAnimation(Player, InteractionHand, ItemStack, ItemStack);
```
## HudElementRegistry / HudElement (net.fabricmc.fabric.api.client.rendering.v1.hud)
```
HudElementRegistry: public static void attachElementAfter(Identifier, Identifier, HudElement); addLast(Identifier, HudElement);   // ids of the game's layers: VanillaHudElements
HudElement: public abstract void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor);
GuiGraphicsExtractor: public void blit(net.minecraft.client.gui.GuiPipeline, Identifier, int x, int y, float u, float v, int w, int h, int texW, int texH, int argb);
```
## Particles
```
FabricParticleTypes: public static <T extends ParticleOptions> ParticleType<T> complex(Function<ParticleType<T>, MapCodec<T>>, Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>>);
ColorParticleOption: static MapCodec<ColorParticleOption> codec(ParticleType<ColorParticleOption>); static StreamCodec<? super ByteBuf, ColorParticleOption> streamCodec(ParticleType<ColorParticleOption>); static ColorParticleOption create(ParticleType<ColorParticleOption>, int rgb);
ParticleProviderRegistry (net.fabricmc.fabric.api.client.particle.v1): static ParticleProviderRegistry getInstance(); <T> void register(ParticleType<T>, ParticleProviderRegistry$PendingParticleProvider<T>);
ParticleProvider: Particle createParticle(T, ClientLevel, double, double, double, double, double, double, RandomSource);
SingleQuadParticle: protected SingleQuadParticle(ClientLevel, double, double, double, TextureAtlasSprite); protected float quadSize, rCol, gCol, bCol, alpha; public SingleQuadParticle$Layer / getGroup(); protected void setSprite(TextureAtlasSprite);
ServerLevel: public <T extends ParticleOptions> int sendParticles(T, double x, double y, double z, int count, double dx, double dy, double dz, double speed);
```
## Render types (net.minecraft.client.renderer.rendertype.RenderTypes)
```
entityTranslucent(Identifier); entityTranslucentEmissive(Identifier); entityTranslucentCull(Identifier); textSeeThrough(Identifier);
RenderType: public static RenderType create(String, RenderSetup);
```
`textSeeThrough` as the type that ignores depth for the outline seen through walls is [inferred]: the renderer item checks its vertex format when compiling and in the owner's visual check.
## Camera (mixin target of the zoom; `javap -p -c net.minecraft.client.Camera`)
```
private float calculateFov(float);
   18: invokevirtual net/minecraft/client/Options.fov:()Lnet/minecraft/client/OptionInstance;
   40: invokestatic  net/minecraft/util/Mth.lerp:(FFF)F
   48: invokevirtual net/minecraft/client/Camera.modifyFovBasedOnDeathOrFluid:(FF)F
   51: freturn
```
No Fabric event changes the field of view (`mc-api.sh find Fov`: no class). The repo has no client mixin yet: `src/main/resources/good-old-times.mixins.json` lists only common ones.
## Added in stage plan
```
LivingEntity: public void jumpFromGround();
PayloadTypeRegistry: public static PayloadTypeRegistry<RegistryFriendlyByteBuf> serverboundPlay(); public static PayloadTypeRegistry<RegistryFriendlyByteBuf> clientboundPlay();
ServerPlayNetworking: public static void send(ServerPlayer, CustomPacketPayload);
ClientPlayNetworking: public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(CustomPacketPayload$Type<T>, ClientPlayNetworking$PlayPayloadHandler<T>);
ServerTickEvents (net.fabricmc.fabric.api.event.lifecycle.v1): END_SERVER_TICK, END_LEVEL_TICK   // use: src/main/java/com/goodoldtimes/ic2/Ic2Wind.java, Ic2Energy.java
net.minecraft.world.entity.decoration.HangingEntity, BlockAttachedEntity (paintings, item frames, leash knots)
Blocks: SAND, RED_SAND, GRAVEL, GLOWSTONE, FARMLAND, IRON_BARS
VanillaHudElements: public static final Identifier CROSSHAIR;
```
The sound event registration to copy: `src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java` (`SoundEvent.createVariableRangeEvent`). No particle type, particle definition file or clientbound payload exists in `src/` yet: the first use of each is in this run.
