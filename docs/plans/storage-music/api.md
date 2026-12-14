# API sheet — storage-music (Minecraft 26.4 / Fabric, from scripts/mc-api.sh on f6c9341)

Signatures of classes the lanes call and `src/` does not use yet (or uses in one place only). Read this first; call `/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>` only for what is missing. Patterns already in the repo are cited in the lane files by file and symbol.

## net.minecraft.world.level.saveddata.SavedData
```
public abstract class net.minecraft.world.level.saveddata.SavedData {
public net.minecraft.world.level.saveddata.SavedData();
public void setDirty();
public void setDirty(boolean);
public boolean isDirty();
}
```

## net.minecraft.world.level.saveddata.SavedDataType
```
public final class net.minecraft.world.level.saveddata.SavedDataType<T extends net.minecraft.world.level.saveddata.SavedData> extends java.lang.Record {
public net.minecraft.world.level.saveddata.SavedDataType(net.minecraft.resources.Identifier, java.util.function.Supplier<T>, com.mojang.serialization.Codec<T>, net.minecraft.util.datafix.DataFixTypes);
public boolean equals(java.lang.Object);
public int hashCode();
public java.lang.String toString();
public net.minecraft.resources.Identifier id();
public java.util.function.Supplier<T> constructor();
public com.mojang.serialization.Codec<T> codec();
public net.minecraft.util.datafix.DataFixTypes dataFixType();
}
```

## net.minecraft.world.level.storage.SavedDataStorage
```
public <T extends net.minecraft.world.level.saveddata.SavedData> T computeIfAbsent(net.minecraft.world.level.saveddata.SavedDataType<T>);
public <T extends net.minecraft.world.level.saveddata.SavedData> T get(net.minecraft.world.level.saveddata.SavedDataType<T>);
public <T extends net.minecraft.world.level.saveddata.SavedData> void set(net.minecraft.world.level.saveddata.SavedDataType<T>, T);
public void saveAndJoin();
```

## net.minecraft.server.MinecraftServer
```
public final net.minecraft.server.level.ServerLevel overworld();
public net.minecraft.server.players.PlayerList getPlayerList();
public net.minecraft.world.level.storage.SavedDataStorage getDataStorage();
```

## net.minecraft.world.inventory.ChestMenu
```
public static net.minecraft.world.inventory.ChestMenu threeRows(int, net.minecraft.world.entity.player.Inventory);
public static net.minecraft.world.inventory.ChestMenu threeRows(int, net.minecraft.world.entity.player.Inventory, net.minecraft.world.Container);
public net.minecraft.world.inventory.ChestMenu(net.minecraft.world.inventory.MenuType<?>, int, net.minecraft.world.entity.player.Inventory, net.minecraft.world.Container, int);
public net.minecraft.world.Container getContainer();
```

## net.minecraft.world.SimpleMenuProvider
```
public final class net.minecraft.world.SimpleMenuProvider implements net.minecraft.world.MenuProvider {
public net.minecraft.world.SimpleMenuProvider(net.minecraft.world.inventory.MenuConstructor, net.minecraft.network.chat.Component);
public net.minecraft.network.chat.Component getDisplayName();
public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int, net.minecraft.world.entity.player.Inventory, net.minecraft.world.entity.player.Player);
}
```

## net.minecraft.world.Container
```
public abstract int getContainerSize();
public abstract boolean isEmpty();
public abstract net.minecraft.world.item.ItemStack getItem(int);
public abstract net.minecraft.world.item.ItemStack removeItem(int, int);
public abstract net.minecraft.world.item.ItemStack removeItemNoUpdate(int);
public abstract void setItem(int, net.minecraft.world.item.ItemStack);
public default int getMaxStackSize();
public default int getMaxStackSize(net.minecraft.world.item.ItemStack);
public abstract void setChanged();
public abstract boolean stillValid(net.minecraft.world.entity.player.Player);
public default void startOpen(net.minecraft.world.entity.ContainerUser);
public default void stopOpen(net.minecraft.world.entity.ContainerUser);
public static boolean stillValidBlockEntity(net.minecraft.world.level.block.entity.BlockEntity, net.minecraft.world.entity.player.Player);
public static boolean stillValidBlockEntity(net.minecraft.world.level.block.entity.BlockEntity, net.minecraft.world.entity.player.Player, float);
```

## net.minecraft.world.entity.ContainerUser
```
public interface net.minecraft.world.entity.ContainerUser {
public abstract boolean hasContainerOpen(net.minecraft.world.level.block.entity.ContainerOpenersCounter, net.minecraft.core.BlockPos);
public abstract double getContainerInteractionRange();
public default net.minecraft.world.entity.LivingEntity getLivingEntity();
}
```

## net.minecraft.world.level.block.state.BlockBehaviour
```
protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.entity.player.Player, net.minecraft.world.phys.BlockHitResult);
protected net.minecraft.world.InteractionResult useItemOn(net.minecraft.world.item.ItemStack, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand, net.minecraft.world.phys.BlockHitResult);
protected boolean triggerEvent(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.Level, net.minecraft.core.BlockPos, int, int);
protected net.minecraft.world.level.block.RenderShape getRenderShape(net.minecraft.world.level.block.state.BlockState);
protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos, net.minecraft.world.phys.shapes.CollisionContext);
protected float getDestroyProgress(net.minecraft.world.level.block.state.BlockState, net.minecraft.world.entity.player.Player, net.minecraft.world.level.BlockGetter, net.minecraft.core.BlockPos);
```

## net.minecraft.world.level.block.entity.BlockEntity
```
public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket();
public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter$Provider);
public void preRemoveSideEffects(net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState);
public boolean triggerEvent(int, int);
protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter);
protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap$Builder);
public void removeComponentsFromTag(net.minecraft.world.level.storage.ValueOutput);
```

## net.minecraft.world.level.block.entity.LidBlockEntity
```
public interface net.minecraft.world.level.block.entity.LidBlockEntity {
public abstract float getOpenNess(float);
}
```

## net.minecraft.world.item.DyeColor
```
public int getId();
public java.lang.String getName();
public static net.minecraft.world.item.DyeColor byId(int);
```

## net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags
```
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> BLACK_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> BLUE_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> BROWN_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> CYAN_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> GRAY_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> GREEN_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> LIGHT_BLUE_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> LIGHT_GRAY_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> LIME_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> MAGENTA_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> ORANGE_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> PINK_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> PURPLE_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> RED_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WHITE_DYES;
public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> YELLOW_DYES;
public static final net.minecraft.world.level.block.ColorCollection<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>> COLOR_DYES;
```

## net.minecraft.world.level.block.ColorCollection
```
public final class net.minecraft.world.level.block.ColorCollection<T> extends java.lang.Record implements net.minecraft.world.level.block.Group<T> {
public static final net.minecraft.world.level.block.ColorCollection<net.minecraft.world.item.DyeColor> VALUES;
public static final net.minecraft.world.level.block.ColorCollection<java.lang.String> NAMES;
public net.minecraft.world.level.block.ColorCollection(T, T, T, T, T, T, T, T, T, T, T, T, T, T, T, T);
public static <T> net.minecraft.world.level.block.ColorCollection<T> create(T);
public static <B extends net.minecraft.world.level.block.Block, Id> net.minecraft.world.level.block.ColorCollection<net.minecraft.world.level.block.Block> registerBlocks(net.minecraft.world.level.block.ColorCollection<Id>, org.apache.commons.lang3.function.TriFunction<Id, java.util.function.Function<net.minecraft.world.level.block.state.BlockBehaviour$Properties, net.minecraft.world.level.block.Block>, net.minecraft.world.level.block.state.BlockBehaviour$Properties, net.minecraft.world.level.block.Block>, java.util.function.BiFunction<net.minecraft.world.item.DyeColor, net.minecraft.world.level.block.state.BlockBehaviour$Properties, B>, java.util.function.Function<net.minecraft.world.item.DyeColor, net.minecraft.world.level.block.state.BlockBehaviour$Properties>);
public static <Id> net.minecraft.world.level.block.ColorCollection<net.minecraft.world.item.Item> registerBlockItems(net.minecraft.world.level.block.ColorCollection<Id>, net.minecraft.world.level.block.ColorCollection<net.minecraft.world.level.block.Block>, org.apache.commons.lang3.function.TriFunction<Id, net.minecraft.world.level.block.Block, net.minecraft.world.item.DyeColor, net.minecraft.world.item.Item>);
public static <Id> net.minecraft.world.level.block.ColorCollection<net.minecraft.world.item.Item> registerItems(net.minecraft.world.level.block.ColorCollection<Id>, java.util.function.BiFunction<Id, net.minecraft.world.item.DyeColor, net.minecraft.world.item.Item>);
public static net.minecraft.world.level.block.ColorCollection<java.lang.String> prefixWithColor(net.minecraft.world.level.block.ColorCollection<java.lang.String>);
public java.util.List<T> asList();
public void forEach(java.util.function.Consumer<T>);
public T pick(net.minecraft.world.item.DyeColor);
public <U> net.minecraft.world.level.block.ColorCollection<U> map(java.util.function.Function<T, U>);
public static <T, U> void zipApply(net.minecraft.world.level.block.ColorCollection<T>, net.minecraft.world.level.block.ColorCollection<U>, java.util.function.BiConsumer<T, U>);
public static <T, U, R> net.minecraft.world.level.block.ColorCollection<R> zipMap(net.minecraft.world.level.block.ColorCollection<T>, net.minecraft.world.level.block.ColorCollection<U>, java.util.function.BiFunction<T, U, R>);
public final java.lang.String toString();
public final int hashCode();
public final boolean equals(java.lang.Object);
public T white();
public T orange();
```

## net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction
```
public class net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction extends net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction$ContextUser {
public static final com.mojang.serialization.MapCodec<net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction> MAP_CODEC;
public com.mojang.serialization.MapCodec<net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction> codec();
public java.util.Set<net.minecraft.util.context.ContextKey<?>> getRequiredParams();
public net.minecraft.world.item.ItemStack run(net.minecraft.world.item.ItemStack, net.minecraft.world.level.storage.loot.LootContext);
public static net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction$Builder copyComponentsFromEntity(net.minecraft.util.context.ContextKey<? extends net.minecraft.world.entity.Entity>);
public static net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction$Builder copyComponentsFromBlockEntity(net.minecraft.util.context.ContextKey<? extends net.minecraft.world.level.block.entity.BlockEntity>);
}
```

## net.minecraft.world.item.crafting.CustomRecipe
```
public abstract class net.minecraft.world.item.crafting.CustomRecipe implements net.minecraft.world.item.crafting.CraftingRecipe {
public net.minecraft.world.item.crafting.CustomRecipe();
public boolean isSpecial();
public boolean showNotification();
public java.lang.String group();
public net.minecraft.world.item.crafting.CraftingBookCategory category();
public net.minecraft.world.item.crafting.PlacementInfo placementInfo();
public abstract net.minecraft.world.item.crafting.RecipeSerializer<? extends net.minecraft.world.item.crafting.CustomRecipe> getSerializer();
}
```

## net.minecraft.world.item.crafting.CraftingInput
```
public net.minecraft.world.item.ItemStack getItem(int);
public net.minecraft.world.item.ItemStack getItem(int, int);
public int size();
public java.util.List<net.minecraft.world.item.ItemStack> items();
public int width();
public int height();
```

## net.minecraft.world.item.Item
```
public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext);
public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level, net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand);
public boolean useOnRelease(net.minecraft.world.item.ItemStack);
```

## net.minecraft.world.phys.BlockHitResult
```
public net.minecraft.core.BlockPos getBlockPos();
public net.minecraft.core.Direction getDirection();
```

## net.minecraft.world.entity.player.Player
```
public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider);
public double blockInteractionRange();
```

## net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
```
public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> register(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.StreamCodec<? super B, T>);
public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> register(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.StreamCodec<? super B, T>, java.util.function.Predicate<net.fabricmc.fabric.api.networking.v1.context.PacketContext>);
public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.StreamCodec<? super B, T>, int);
public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.StreamCodec<? super B, T>, int, java.util.function.Predicate<net.fabricmc.fabric.api.networking.v1.context.PacketContext>);
public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.StreamCodec<? super B, T>, java.util.function.IntSupplier);
public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.StreamCodec<? super B, T>, java.util.function.IntSupplier, java.util.function.Predicate<net.fabricmc.fabric.api.networking.v1.context.PacketContext>);
public static net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<net.minecraft.network.RegistryFriendlyByteBuf> serverboundPlay();
public static net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<net.minecraft.network.RegistryFriendlyByteBuf> clientboundPlay();
```

## net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
```
public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> boolean registerGlobalReceiver(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking$PlayPayloadHandler<T>);
public static net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking$PlayPayloadHandler<?> unregisterGlobalReceiver(net.minecraft.resources.Identifier);
public static void send(net.minecraft.server.level.ServerPlayer, net.minecraft.network.protocol.common.custom.CustomPacketPayload);
```

## net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
```
public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> boolean registerGlobalReceiver(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking$PlayPayloadHandler<T>);
public static net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking$PlayPayloadHandler<?> unregisterGlobalReceiver(net.minecraft.resources.Identifier);
public static boolean canSend(net.minecraft.resources.Identifier) throws java.lang.IllegalArgumentException;
public static boolean canSend(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<?>);
public static void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload);
```

## net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking$Context
```
public interface net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking$Context {
public abstract net.minecraft.client.Minecraft client();
public abstract net.minecraft.client.player.LocalPlayer player();
public abstract net.fabricmc.fabric.api.networking.v1.PacketSender responseSender();
public default net.fabricmc.fabric.api.networking.v1.context.PacketContext packetContext();
}
```

## net.fabricmc.fabric.api.networking.v1.PlayerLookup
```
public final class net.fabricmc.fabric.api.networking.v1.PlayerLookup {
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> all(net.minecraft.server.MinecraftServer);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> level(net.minecraft.server.level.ServerLevel);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> tracking(net.minecraft.server.level.ServerLevel, net.minecraft.world.level.ChunkPos);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> tracking(net.minecraft.world.entity.Entity);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> tracking(net.minecraft.world.level.block.entity.BlockEntity);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> tracking(net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> around(net.minecraft.server.level.ServerLevel, net.minecraft.world.phys.Vec3, double);
public static java.util.Collection<net.minecraft.server.level.ServerPlayer> around(net.minecraft.server.level.ServerLevel, net.minecraft.core.Vec3i, double);
}
```

## net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
```
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents$Join> JOIN;
```

## net.minecraft.world.item.JukeboxSong
```
public static final com.mojang.serialization.Codec<net.minecraft.world.item.JukeboxSong> DIRECT_CODEC;
public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.JukeboxSong> DIRECT_STREAM_CODEC;
public static final com.mojang.serialization.Codec<net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong>> CODEC;
public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.core.Holder<net.minecraft.world.item.JukeboxSong>> STREAM_CODEC;
public net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> soundEvent();
public net.minecraft.network.chat.Component description();
```

## net.minecraft.core.registries.Registries
```
public static final net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<net.minecraft.world.item.JukeboxSong>> JUKEBOX_SONG;
```

## net.minecraft.world.level.Level
```
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.core.BlockPos, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, double, double, double, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource);
public void playSound(net.minecraft.world.entity.Entity, double, double, double, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, double, double, double, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundSource);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.sounds.SoundSource, float, float);
public void playSound(net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent>, net.minecraft.sounds.SoundSource);
public void blockEvent(net.minecraft.core.BlockPos, net.minecraft.world.level.block.Block, int, int);
public net.minecraft.core.RegistryAccess registryAccess();
```

## net.minecraft.client.resources.sounds.SimpleSoundInstance
```
public static net.minecraft.client.resources.sounds.SimpleSoundInstance forJukeboxSong(net.minecraft.sounds.SoundEvent, net.minecraft.world.phys.Vec3);
```

## net.minecraft.client.sounds.SoundManager
```
public net.minecraft.client.sounds.SoundEngine$PlayResult play(net.minecraft.client.resources.sounds.SoundInstance);
public void stop();
public void stop(net.minecraft.client.resources.sounds.SoundInstance);
public boolean isActive(net.minecraft.client.resources.sounds.SoundInstance);
public void stop(net.minecraft.resources.Identifier, net.minecraft.sounds.SoundSource);
```

## net.minecraft.client.sounds.MusicManager
```
public class net.minecraft.client.sounds.MusicManager {
public net.minecraft.client.sounds.MusicManager(net.minecraft.client.Minecraft);
public void tick();
public void startPlaying(net.minecraft.sounds.Music);
public void showNowPlayingToastIfNeeded();
public void stopPlaying(net.minecraft.sounds.Music);
public void stopPlaying();
public boolean isPlayingMusic(net.minecraft.sounds.Music);
public java.lang.String getCurrentMusicTranslationKey();
public void setMinutesBetweenSongs(net.minecraft.client.sounds.MusicManager$MusicFrequency);
}
```

## net.minecraft.client.gui.screens.Screen
```
public int width;
public int height;
protected final net.minecraft.client.gui.Font font;
public final void extractRenderStateWithTooltipAndSubtitles(net.minecraft.client.gui.GuiGraphicsExtractor);
public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor);
public void onClose();
protected <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry> T addRenderableWidget(T);
protected void init();
public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
protected static void extractBackgroundScreen(net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.client.gui.screens.Screen);
public boolean isPauseScreen();
```

## net.minecraft.client.gui.components.Button
```
public static net.minecraft.client.gui.components.Button$Builder<?> builder(net.minecraft.network.chat.Component, net.minecraft.client.gui.components.Button$OnPress);
```

## net.minecraft.client.gui.components.Button$Builder
```
public class net.minecraft.client.gui.components.Button$Builder<B extends net.minecraft.client.gui.components.Button$Builder<B>> {
protected final net.minecraft.network.chat.Component message;
protected final net.minecraft.client.gui.components.Button$OnPress onPress;
protected net.minecraft.client.gui.components.Tooltip tooltip;
protected int x;
protected int y;
protected int width;
protected int height;
protected net.minecraft.client.gui.components.Button$CreateNarration createNarration;
protected net.minecraft.client.gui.components.Button$Builder(net.minecraft.network.chat.Component, net.minecraft.client.gui.components.Button$OnPress);
public B pos(int, int);
public B width(int);
public B size(int, int);
public B bounds(int, int, int, int);
public B tooltip(net.minecraft.client.gui.components.Tooltip);
public B tooltip(net.minecraft.network.chat.Component);
public B createNarration(net.minecraft.client.gui.components.Button$CreateNarration);
public net.minecraft.client.gui.components.Button build();
}
```

## net.minecraft.client.Minecraft
```
public net.minecraft.client.sounds.MusicManager getMusicManager();
public void setScreenAndShow(net.minecraft.client.gui.screens.Screen);
public static net.minecraft.client.Minecraft getInstance();
public net.minecraft.client.sounds.SoundManager getSoundManager();
```

## net.minecraft.client.renderer.special.SpecialModelRenderer
```
public interface net.minecraft.client.renderer.special.SpecialModelRenderer<T> {
public abstract void submit(T, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, int, int, boolean, int);
public abstract void getExtents(java.util.function.Consumer<org.joml.Vector3fc>);
public abstract T extractArgument(net.minecraft.world.item.ItemStack);
}
```

## net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked
```
public interface net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked<T> {
public abstract net.minecraft.client.renderer.special.SpecialModelRenderer<T> bake(net.minecraft.client.renderer.special.SpecialModelRenderer$BakingContext);
public abstract com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked<T>> type();
}
```

## net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty
```
public interface net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty {
public abstract float get(net.minecraft.world.item.ItemStack, net.minecraft.client.multiplayer.ClientLevel, net.minecraft.world.entity.ItemOwner, int);
public abstract com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty> type();
}
```

## net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty
```
public interface net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty extends net.minecraft.client.renderer.item.properties.conditional.ItemModelPropertyTest {
public abstract com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty> type();
}
```

## net.minecraft.client.data.models.model.ItemModelUtils
```
public static net.minecraft.client.renderer.item.ItemModel$Unbaked plainModel(net.minecraft.resources.Identifier);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked plainModel(net.minecraft.resources.Identifier, com.mojang.math.Transformation);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked composite(net.minecraft.client.renderer.item.ItemModel$Unbaked...);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked specialModel(net.minecraft.resources.Identifier, net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked<?>);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked specialModel(net.minecraft.resources.Identifier, com.mojang.math.Transformation, net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked<?>);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked specialModel(net.minecraft.resources.Identifier, java.util.Optional<com.mojang.math.Transformation>, net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked<?>);
public static net.minecraft.client.renderer.item.RangeSelectItemModel$Entry override(net.minecraft.client.renderer.item.ItemModel$Unbaked, float);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked rangeSelect(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty, net.minecraft.client.renderer.item.ItemModel$Unbaked, net.minecraft.client.renderer.item.RangeSelectItemModel$Entry...);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked rangeSelect(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty, float, net.minecraft.client.renderer.item.ItemModel$Unbaked, net.minecraft.client.renderer.item.RangeSelectItemModel$Entry...);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked rangeSelect(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty, net.minecraft.client.renderer.item.ItemModel$Unbaked, java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel$Entry>);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked rangeSelect(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty, java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel$Entry>);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked rangeSelect(net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty, float, java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel$Entry>);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked conditional(net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty, net.minecraft.client.renderer.item.ItemModel$Unbaked, net.minecraft.client.renderer.item.ItemModel$Unbaked);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked conditional(com.mojang.math.Transformation, net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty, net.minecraft.client.renderer.item.ItemModel$Unbaked, net.minecraft.client.renderer.item.ItemModel$Unbaked);
public static net.minecraft.client.renderer.item.ItemModel$Unbaked conditional(java.util.Optional<com.mojang.math.Transformation>, net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty, net.minecraft.client.renderer.item.ItemModel$Unbaked, net.minecraft.client.renderer.item.ItemModel$Unbaked);
public static net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty isUsingItem();
public static net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty hasComponent(net.minecraft.core.component.DataComponentType<?>);
```

## net.minecraft.client.core.registries.BuiltInClientRegistries
```
public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty>> CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE;
public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty>> RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE;
public static final net.minecraft.core.Registry<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.special.SpecialModelRenderer$Unbaked<?>>> SPECIAL_MODEL_RENDERER_TYPE;
```

## net.minecraft.client.renderer.rendertype.RenderTypes
```
public static net.minecraft.client.renderer.rendertype.RenderType entitySolid(net.minecraft.resources.Identifier);
public static net.minecraft.client.renderer.rendertype.RenderType entityCutout(net.minecraft.resources.Identifier, boolean);
public static net.minecraft.client.renderer.rendertype.RenderType entityCutout(net.minecraft.resources.Identifier);
public static net.minecraft.client.renderer.rendertype.RenderType endPortal();
```

## net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer
```
protected static void submitCube(java.util.Collection<net.minecraft.core.Direction>, net.minecraft.client.renderer.rendertype.RenderType, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector);
public static void submitSpecial(net.minecraft.client.renderer.rendertype.RenderType, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, int);
```

## net.minecraft.client.renderer.OrderedSubmitNodeCollector
```
public default void submitModelPart(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, net.minecraft.client.renderer.texture.UvMapping);
public default void submitModelPart(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, net.minecraft.client.renderer.texture.UvMapping, int);
public default void submitModelPart(net.minecraft.client.model.geom.ModelPart, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, int, int, net.minecraft.client.renderer.texture.UvMapping, int, int);
public abstract void submitCustomGeometry(com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.rendertype.RenderType, net.minecraft.client.renderer.SubmitNodeCollector$CustomGeometryRenderer);
```

## net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
```
public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeBlockOutline> BEFORE_BLOCK_OUTLINE;
```

## net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeBlockOutline
```
public interface net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$BeforeBlockOutline {
public abstract boolean beforeBlockOutline(net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext, net.minecraft.client.renderer.state.level.BlockOutlineRenderState);
}
```

## net.minecraft.client.renderer.state.level.BlockOutlineRenderState
```
public final class net.minecraft.client.renderer.state.level.BlockOutlineRenderState extends java.lang.Record implements net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
public net.minecraft.client.renderer.state.level.BlockOutlineRenderState(net.minecraft.core.BlockPos, boolean, boolean, net.minecraft.world.phys.shapes.VoxelShape);
public net.minecraft.client.renderer.state.level.BlockOutlineRenderState(net.minecraft.core.BlockPos, boolean, boolean, net.minecraft.world.phys.shapes.VoxelShape, net.minecraft.world.phys.shapes.VoxelShape, net.minecraft.world.phys.shapes.VoxelShape, net.minecraft.world.phys.shapes.VoxelShape);
public final java.lang.String toString();
public final int hashCode();
public final boolean equals(java.lang.Object);
public net.minecraft.core.BlockPos pos();
public boolean isTranslucent();
public boolean highContrast();
public net.minecraft.world.phys.shapes.VoxelShape shape();
public net.minecraft.world.phys.shapes.VoxelShape collisionShape();
public net.minecraft.world.phys.shapes.VoxelShape occlusionShape();
public net.minecraft.world.phys.shapes.VoxelShape interactionShape();
}
```


## net.minecraft.sounds.SoundEvent
```
public static net.minecraft.sounds.SoundEvent createVariableRangeEvent(net.minecraft.resources.Identifier);
```
Registration pattern in the repo: `Ic2Sounds.register` (`src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java`), `Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id))`.

## Jukebox song data (vanilla `data/minecraft/jukebox_song/cat.json`, 26.4 jar)
```
{ "comparator_output": 2, "description": { "translate": "jukebox_song.minecraft.cat" }, "length_in_seconds": 185.0, "sound_event": "minecraft:music_disc.cat" }
```
Vanilla `sounds.json` entry of a disc: `"music_disc.cat": { "sounds": [ { "name": "records/cat", "stream": true } ] }`.

## net.minecraft.client.gui.screens.Screen
```
protected net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component);
protected void init();
public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
public boolean isPauseScreen();
public void onClose();
protected <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T);
```
Drawing methods of a screen: `docs/fabric-delta/26.4.md` § Telas (`extractRenderState(GuiGraphicsExtractor)`, `graphics.centeredText`).

## Bytecode facts (javap -c, 2026-12-13)
- `SavedDataStorage.getDataFile(Identifier)` = id + ".dat" resolved against the level's data folder; `readSavedData` parses the `data` tag with the type's codec.
- Fabric `SavedDataStorageMixin.handleNullDataFixType` (fabric-object-builder-api-v1) wraps `DataFixTypes.update` in `readTagFromDisk`: a `SavedDataType` with a null `DataFixTypes` loads without a fixer.
- `LevelEventHandler` (jukebox level event) calls `SimpleSoundInstance.forJukeboxSong`, keeps `playingJukeboxSongs` per position, calls `Hud.setNowPlaying` and `notifyNearbyEntities`.
