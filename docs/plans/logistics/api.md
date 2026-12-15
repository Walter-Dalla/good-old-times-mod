# API sheet · logistics (Minecraft 26.4, from scripts/mc-api.sh, 2026-12-14)

Read this first; call `/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>` only for what it lacks. Lines are cut at 300 columns. Classes already used in `src/` are in the table at the end with the file to copy from, not listed.

## net.minecraft.client.gui.screens.Screen
A screen with no menu (order screen, statistics): no file in src/ extends Screen directly yet.
```
Compiled from "Screen.java"
public abstract class net.minecraft.client.gui.screens.Screen extends net.minecraft.client.gui.components.events.AbstractContainerEventHandler implements net.minecraft.client.gui.components.Renderable,net.minecraft.client.gui.components.Updatable {
  public static final net.minecraft.resources.Identifier MENU_BACKGROUND;
  public static final net.minecraft.resources.Identifier HEADER_SEPARATOR;
  public static final net.minecraft.resources.Identifier FOOTER_SEPARATOR;
  public static final net.minecraft.resources.Identifier MENU_LIST_BACKGROUND;
  public static final net.minecraft.resources.Identifier INWORLD_MENU_LIST_BACKGROUND;
  protected static final float FADE_IN_TIME;
  protected final net.minecraft.network.chat.Component title;
  protected final net.minecraft.client.Minecraft minecraft;
  public int width;
  public int height;
  protected final net.minecraft.client.gui.Font font;
  protected net.minecraft.client.gui.components.CycleButton<net.minecraft.client.NarratorStatus> narratorButton;
  protected final java.util.concurrent.Executor screenExecutor;
  protected net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component);
  protected net.minecraft.client.gui.screens.Screen(net.minecraft.client.Minecraft, net.minecraft.client.gui.Font, net.minecraft.network.chat.Component);
  public net.minecraft.network.chat.Component getTitle();
  public net.minecraft.network.chat.Component getNarrationMessage();
  public final void extractRenderStateWithTooltipAndSubtitles(net.minecraft.client.gui.GuiGraphicsExtractor);
  public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor);
  public boolean keyPressed(net.minecraft.client.input.KeyEvent);
  protected void setInitialFocus();
  protected void setInitialFocus(net.minecraft.client.gui.components.events.GuiEventListener);
  public void clearFocus();
  public boolean isInputCaptured();
  protected void changeFocus(net.minecraft.client.gui.ComponentPath);
  public boolean shouldCloseOnEsc();
  public void onClose();
  protected <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry> T addRenderableWidget(T);
  protected <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.narration.NarratableEntry> T addWidget(T);
  protected void removeWidget(net.minecraft.client.gui.components.events.GuiEventListener);
  protected void clearWidgets();
  public static java.util.List<net.minecraft.network.chat.Component> getTooltipFromItem(net.minecraft.client.Minecraft, net.minecraft.world.item.ItemStack);
  protected void insertText(java.lang.String, boolean);
  protected static void defaultHandleGameClickEvent(net.minecraft.network.chat.ClickEvent, net.minecraft.client.Minecraft, net.minecraft.client.gui.screens.Screen);
  protected static void defaultHandleClickEvent(net.minecraft.network.chat.ClickEvent, net.minecraft.client.Minecraft, net.minecraft.client.gui.screens.Screen);
  protected static boolean clickUrlAction(net.minecraft.client.Minecraft, net.minecraft.client.gui.screens.Screen, java.net.URI);
  protected static void clickCommandAction(net.minecraft.client.player.LocalPlayer, java.lang.String, net.minecraft.client.gui.screens.Screen);
  protected final boolean isInitialized();
  public final void init(int, int);
  protected void rebuildWidgets();
  protected void fadeWidgets(float);
  public java.util.List<? extends net.minecraft.client.gui.components.events.GuiEventListener> children();
  protected void init();
  public void tick();
  public void update(net.minecraft.client.DeltaTracker);
  public void removed();
  public void added();
  public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected static void extractBackgroundScreen(net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.client.gui.screens.Screen);
  protected void extractBlurredBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected void extractPanorama(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected void extractMenuBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected void extractMenuBackground(net.minecraft.client.gui.GuiGraphicsExtractor, int, int, int, int);
  public static void extractMenuBackgroundTexture(net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.resources.Identifier, int, int, float, float, int, int);
  public void extractTransparentBackground(net.minecraft.client.gui.GuiGraphicsExtractor);
  public void extractListSeparators(net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.client.gui.layouts.HeaderAndFooterLayout, int);
  public static void extractListSeparators(net.minecraft.client.gui.GuiGraphicsExtractor, int, int, int, int, int, boolean);
  public boolean isPauseScreen();
  public boolean isInGameUi();
  public boolean isAllowedInPortal();
  protected void repositionElements();
  public void resize(int, int);
  protected boolean isValidCharacterForName(java.lang.String, int, int);
  public boolean isMouseOver(double, double);
  public void onFilesDrop(java.util.List<java.nio.file.Path>);
  public void scheduleNarration();
  public void afterMouseMove();
  public void afterMouseAction();
  public void afterKeyboardAction();
  public void handleDelayedNarration();
  public void triggerImmediateNarration(boolean);
  protected boolean shouldNarrateNavigation();
  protected void updateNarrationState(net.minecraft.client.gui.narration.NarrationElementOutput);
  protected void updateNarratedWidget(net.minecraft.client.gui.narration.NarrationElementOutput);
  protected net.minecraft.network.chat.Component getUsageNarration();
  public static net.minecraft.client.gui.screens.Screen$NarratableSearchResult findNarratableWidget(java.util.List<? extends net.minecraft.client.gui.narration.NarratableEntry>, net.minecraft.client.gui.narration.NarratableEntry, net.minecraft.client.gui.narration.NarrationTrigger);
  public void updateNarratorStatus(boolean, net.minecraft.client.gui.narration.NarrationTrigger);
  public net.minecraft.client.gui.Font getFont();
  public boolean showsActiveEffects();
  public boolean canInterruptWithAnotherScreen();
  public net.minecraft.client.gui.navigation.ScreenRectangle getRectangle();
  public net.minecraft.sounds.Music getBackgroundMusic();
}
```

## net.minecraft.client.gui.components.events.GuiEventListener
Mouse wheel and keys arrive here (Screen implements it through ContainerEventHandler).
```
Compiled from "GuiEventListener.java"
public interface net.minecraft.client.gui.components.events.GuiEventListener extends net.minecraft.client.gui.components.TabOrderedElement {
  public default void mouseMoved(double, double);
  public default boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent, boolean);
  public default boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent);
  public default boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent, double, double);
  public default boolean mouseScrolled(double, double, double, double);
  public default boolean keyPressed(net.minecraft.client.input.KeyEvent);
  public default boolean keyReleased(net.minecraft.client.input.KeyEvent);
  public default boolean charTyped(net.minecraft.client.input.CharacterEvent);
  public default boolean preeditUpdated(net.minecraft.client.input.PreeditEvent);
  public default net.minecraft.client.gui.ComponentPath nextFocusPath(net.minecraft.client.gui.navigation.FocusNavigationEvent);
  public default boolean isMouseOver(double, double);
  public abstract void setFocused(boolean);
  public abstract boolean isFocused();
  public default boolean shouldTakeFocusAfterInteraction();
  public default boolean capturesInput();
  public default net.minecraft.client.gui.ComponentPath getCurrentFocusPath();
  public default net.minecraft.client.gui.navigation.ScreenRectangle getRectangle();
  public default net.minecraft.client.gui.navigation.ScreenRectangle getBorderForArrowNavigation(net.minecraft.client.gui.navigation.ScreenDirection);
}
```

## net.minecraft.client.input.KeyEvent
```
Compiled from "KeyEvent.java"
public final class net.minecraft.client.input.KeyEvent extends java.lang.Record implements net.minecraft.client.input.InputWithModifiers {
  public net.minecraft.client.input.KeyEvent(int, int, int, boolean);
  public int input();
  public int shortcutKey();
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public int key();
  public int keycode();
  public int modifiers();
  public boolean repeat();
}
```

## net.minecraft.client.input.MouseButtonEvent
```
Compiled from "MouseButtonEvent.java"
public final class net.minecraft.client.input.MouseButtonEvent extends java.lang.Record implements net.minecraft.client.input.InputWithModifiers {
  public net.minecraft.client.input.MouseButtonEvent(double, double, net.minecraft.client.input.MouseButtonInfo);
  public int input();
  public int button();
  public int modifiers();
  public boolean isLeftMouse();
  public boolean isMiddleMouse();
  public boolean isRightMouse();
  public boolean isMouse4();
  public boolean isMouse5();
  public final java.lang.String toString();
  public final int hashCode();
  public final boolean equals(java.lang.Object);
  public double x();
  public double y();
  public net.minecraft.client.input.MouseButtonInfo buttonInfo();
}
```

## net.minecraft.client.gui.GuiGraphicsExtractor
```
  public int guiWidth();
  public int guiHeight();
  public org.joml.Matrix3x2fStack pose();
  public void nextStratum();
  public void enableScissor(int, int, int, int);
  public void disableScissor();
  public void fill(int, int, int, int, int);
  public void fill(net.minecraft.client.gui.GuiPipeline, int, int, int, int, int);
  public void fill(net.minecraft.client.gui.GuiPipeline, net.minecraft.client.gui.render.TextureSetup, int, int, int, int);
  public void text(net.minecraft.client.gui.Font, java.lang.String, int, int, int);
  public void text(net.minecraft.client.gui.Font, java.lang.String, int, int, int, boolean);
  public void text(net.minecraft.client.gui.Font, net.minecraft.util.FormattedCharSequence, int, int, int);
  public void text(net.minecraft.client.gui.Font, net.minecraft.util.FormattedCharSequence, int, int, int, boolean);
  public void text(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int);
  public void text(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int, boolean);
  public void centeredText(net.minecraft.client.gui.Font, java.lang.String, int, int, int);
  public void centeredText(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, int);
  public void centeredText(net.minecraft.client.gui.Font, net.minecraft.util.FormattedCharSequence, int, int, int);
  public void blit(net.minecraft.client.gui.GuiPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int, int);
  public void blit(net.minecraft.client.gui.GuiPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int);
  public void blit(net.minecraft.client.gui.GuiPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int, int, int);
  public void blit(net.minecraft.client.gui.GuiPipeline, net.minecraft.resources.Identifier, int, int, float, float, int, int, int, int, int, int, int);
  public void blit(net.minecraft.resources.Identifier, int, int, int, int, float, float, float, float);
  public void blit(com.mojang.renderpearl.api.textures.GpuTextureView, com.mojang.renderpearl.api.textures.GpuSampler, int, int, int, int, float, float, float, float);
  public void item(net.minecraft.world.item.ItemStack, int, int);
  public void item(net.minecraft.world.item.ItemStack, int, int, int);
  public void item(net.minecraft.world.entity.LivingEntity, net.minecraft.world.item.ItemStack, int, int, int);
  public void fakeItem(net.minecraft.world.item.ItemStack, int, int);
  public void fakeItem(net.minecraft.world.item.ItemStack, int, int, int);
  public void itemDecorations(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, int, int);
  public void itemDecorations(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, int, int, java.lang.String);
  public void setTooltipForNextFrame(net.minecraft.network.chat.Component, int, int);
  public void setTooltipForNextFrame(java.util.List<net.minecraft.util.FormattedCharSequence>, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.world.item.ItemStack, net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.network.chat.Component>, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.network.chat.Component>, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>, int, int, net.minecraft.resources.Identifier);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.util.FormattedCharSequence>, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>, net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner, int, int, boolean, net
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.util.FormattedCharSequence>, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent>, net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner, int, int, boolean, net
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, net.minecraft.network.chat.Component, int, int, net.minecraft.resources.Identifier);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<? extends net.minecraft.util.FormattedCharSequence>, int, int);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<? extends net.minecraft.util.FormattedCharSequence>, int, int, net.minecraft.resources.Identifier);
  public void setTooltipForNextFrame(net.minecraft.client.gui.Font, java.util.List<net.minecraft.util.FormattedCharSequence>, net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner, int, int, boolean);
```

## net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
Used all over src/client (copy from client/buildcraft/DiamondPipeScreen.java); listed for the wheel and the label hooks.
```
Compiled from "AbstractContainerScreen.java"
public abstract class net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<T extends net.minecraft.world.inventory.AbstractContainerMenu> extends net.minecraft.client.gui.screens.Screen implements net.minecraft.client.gui.screens.inventory.MenuAccess<T> {
  public static final net.minecraft.resources.Identifier INVENTORY_LOCATION;
  public static final int RECIPE_BOOK_TAB_GROUP;
  public static final int EQUIPMENT_TAB_GROUP;
  public static final int CONTAINER_TAB_GROUP;
  public static final int BEFORE_INPUT_TAB_GROUP;
  public static final int INPUT_TAB_GROUP;
  public static final int SECOND_INPUT_TAB_GROUP;
  public static final int FUEL_TAB_GROUP;
  public static final int BETWEEN_INPUT_OUTPUT_TAB_GROUP;
  public static final int RESULT_TAB_GROUP;
  public static final int AFTER_RESULT_TAB_GROUP;
  public static final int INVENTORY_TAB_GROUP;
  public static final int HOTBAR_TAB_GROUP;
  protected static final int BACKGROUND_TEXTURE_WIDTH;
  protected static final int BACKGROUND_TEXTURE_HEIGHT;
  protected static final int DEFAULT_IMAGE_WIDTH;
  protected static final int DEFAULT_IMAGE_HEIGHT;
  protected final int imageWidth;
  protected final int imageHeight;
  protected int titleLabelX;
  protected int titleLabelY;
  protected int inventoryLabelX;
  protected int inventoryLabelY;
  protected final T menu;
  protected final net.minecraft.network.chat.Component playerInventoryTitle;
  protected int leftPos;
  protected int topPos;
  protected final java.util.Set<net.minecraft.client.gui.components.inventory.SlotWidget> quickCraftSlots;
  public net.minecraft.client.gui.screens.inventory.AbstractContainerScreen(T, net.minecraft.world.entity.player.Inventory, net.minecraft.network.chat.Component);
  public net.minecraft.client.gui.screens.inventory.AbstractContainerScreen(T, net.minecraft.world.entity.player.Inventory, net.minecraft.network.chat.Component, int, int);
  protected void init();
  protected void updateSlotWidgets();
  protected final void setSlotWidgets(java.util.List<net.minecraft.client.gui.components.inventory.SlotWidget>);
  protected int getTabOrderGroup(net.minecraft.world.inventory.Slot$Section);
  public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor);
  public void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor);
  public void updateScreenPositions();
  public void extractCarriedItem(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected void extractSlots(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected void extractLabels(net.minecraft.client.gui.GuiGraphicsExtractor);
  protected net.minecraft.client.gui.components.inventory.SlotWidget getHoveredSlot();
  public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent, boolean);
  protected boolean hasClickedOutside(double, double);
  public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent, double, double);
  public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent);
  protected boolean isHovering(int, int, int, int, double, double);
  protected void slotClicked(net.minecraft.client.gui.components.inventory.SlotWidget, int, int, net.minecraft.world.inventory.ContainerInput);
  protected void updateLastQuickMoved(net.minecraft.world.inventory.Slot);
  protected void handleSlotStateChanged(int, int, boolean);
  public boolean keyPressed(net.minecraft.client.input.KeyEvent);
  public boolean keyReleased(net.minecraft.client.input.KeyEvent);
  protected boolean checkHotbarKeyPressed(net.minecraft.client.input.KeyEvent);
  protected net.minecraft.client.gui.components.inventory.SlotWidget getFocusedSlotWidget();
  public void removed();
  public boolean isPauseScreen();
  public boolean isInGameUi();
  public final void tick();
  protected void containerTick();
  public T getMenu();
  public void onClose();
}
```

## net.minecraft.client.gui.Gui
```
  public net.minecraft.client.gui.screens.Screen screen();
  public void setScreen(net.minecraft.client.gui.screens.Screen);
```

## net.minecraft.client.Minecraft
```
  public final net.minecraft.client.gui.Gui gui;
  public net.minecraft.client.multiplayer.ClientLevel level;
  public net.minecraft.client.player.LocalPlayer player;
  public boolean hasShiftDown();
  public static net.minecraft.client.Minecraft getInstance();
  public com.mojang.blaze3d.platform.Window getWindow();
```

## net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage
Slot order of an inventory behind ItemStorage.SIDED (extraction modes, quick sort size).
```
Compiled from "SlottedStorage.java"
public interface net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<T> extends net.fabricmc.fabric.api.transfer.v1.storage.Storage<T> {
  public abstract int getSlotCount();
  public abstract net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage<T> getSlot(int);
  public default java.util.List<net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage<T>> getSlots();
}
```

## net.fabricmc.fabric.api.transfer.v1.storage.StorageView
```
Compiled from "StorageView.java"
public interface net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T> {
  public abstract long extract(T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public abstract boolean isResourceBlank();
  public abstract T getResource();
  public abstract long getAmount();
  public abstract long getCapacity();
  public default net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T> getUnderlyingView();
}
```

## net.fabricmc.fabric.api.transfer.v1.storage.Storage
```
Compiled from "Storage.java"
public interface net.fabricmc.fabric.api.transfer.v1.storage.Storage<T> extends java.lang.Iterable<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T>> {
  public static <T> net.fabricmc.fabric.api.transfer.v1.storage.Storage<T> empty();
  public default boolean supportsInsertion();
  public abstract long insert(T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public default boolean supportsExtraction();
  public abstract long extract(T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public abstract java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T>> iterator();
  public default java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T>> nonEmptyIterator();
  public default java.lang.Iterable<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T>> nonEmptyViews();
  public default long getVersion();
  public static <T> java.lang.Class<net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>> asClass();
}
```

## net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
Liquid supplier: SIDED for the tank beside the pipe, ITEM for the fluid inside a container item (use in src: gametest/BuildCraftGameTests.java).
```
Compiled from "FluidStorage.java"
public final class net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage {
  public static final net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup<net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>, net.minecraft.core.Direction> SIDED;
  public static final net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup<net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext> ITEM;
  public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage$CombinedItemApiProvider> GENERAL_COMBINED_PROVIDER;
  public static net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage$CombinedItemApiProvider> combinedItemApiProvider(net.minecraft.world.item.Item);
}
```

## net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
```
Compiled from "ContainerItemContext.java"
public interface net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext {
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext forPlayerInteraction(net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext forCreativeInteraction(net.minecraft.world.entity.player.Player, net.minecraft.world.item.ItemStack);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext ofPlayerHand(net.minecraft.world.entity.player.Player, net.minecraft.world.InteractionHand);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext ofPlayerCursor(net.minecraft.world.entity.player.Player, net.minecraft.world.inventory.AbstractContainerMenu);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext ofPlayerSlot(net.minecraft.world.entity.player.Player, net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext ofSingleSlot(net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext withConstant(net.minecraft.world.item.ItemStack);
  public static net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext withConstant(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant, long);
  public default <A> A find(net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup<A, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext>);
  public default net.fabricmc.fabric.api.transfer.v1.item.ItemVariant getItemVariant();
  public default long getAmount();
  public default long insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public default long extract(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public default long exchange(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public abstract net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> getMainSlot();
  public abstract long insertOverflow(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public abstract java.util.List<net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>> getAdditionalSlots();
}
```

## net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
```
  public static <T> long move(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, java.util.function.Predicate<T>, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> long simulateInsert(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> long simulateExtract(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> long simulateExtract(net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T>, T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T, S extends net.fabricmc.fabric.api.transfer.v1.storage.Storage<T> & net.fabricmc.fabric.api.transfer.v1.storage.StorageView<T>> long simulateExtract(S, T, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount<T> extractAny(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, long, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> T findStoredResource(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>);
  public static <T> T findStoredResource(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, java.util.function.Predicate<T>);
  public static <T> T findExtractableResource(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> T findExtractableResource(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, java.util.function.Predicate<T>, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount<T> findExtractableContent(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
  public static <T> net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount<T> findExtractableContent(net.fabricmc.fabric.api.transfer.v1.storage.Storage<T>, java.util.function.Predicate<T>, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext);
```

## net.minecraft.world.entity.player.Player
```
  public boolean isSecondaryUseActive();
  public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider);
  public void sendSystemMessage(net.minecraft.network.chat.Component);
  public double blockInteractionRange();
  public boolean isWithinBlockInteractionRange(net.minecraft.core.BlockPos, double);
```

## net.minecraft.world.item.ItemStack
```
  public net.minecraft.core.component.DataComponentPatch getComponentsPatch();
  public boolean is(java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.item.Item>>);
  public boolean isDamageableItem();
  public int getDamageValue();
  public void setDamageValue(int);
  public net.minecraft.world.item.ItemStack copyWithCount(int);
  public static boolean isSameItem(net.minecraft.world.item.ItemStack, net.minecraft.world.item.ItemStack);
  public static boolean isSameItemSameComponents(net.minecraft.world.item.ItemStack, net.minecraft.world.item.ItemStack);
  public static int hashItemAndComponents(net.minecraft.world.item.ItemStack);
  public <T> T set(net.minecraft.core.component.DataComponentType<T>, T);
  public <T> T set(net.minecraft.core.component.TypedDataComponent<T>);
  public <T> T remove(net.minecraft.core.component.DataComponentType<? extends T>);
  public net.minecraft.network.chat.Component getHoverName();
  public net.minecraft.network.chat.Component getItemName();
```

## net.minecraft.world.inventory.AbstractContainerMenu
```
  protected static boolean stillValid(net.minecraft.world.inventory.ContainerLevelAccess, net.minecraft.world.entity.player.Player, net.minecraft.world.level.block.Block);
  protected net.minecraft.world.inventory.Slot addSlot(net.minecraft.world.inventory.Slot);
  protected net.minecraft.world.inventory.DataSlot addDataSlot(net.minecraft.world.inventory.DataSlot);
  protected void addDataSlots(net.minecraft.world.inventory.ContainerData);
  public void broadcastChanges();
  public boolean clickMenuButton(net.minecraft.world.entity.player.Player, int);
  public abstract net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player, int);
  public void clicked(int, int, net.minecraft.world.inventory.ContainerInput, net.minecraft.world.entity.player.Player);
  public void removed(net.minecraft.world.entity.player.Player);
  public abstract boolean stillValid(net.minecraft.world.entity.player.Player);
  public void setCarried(net.minecraft.world.item.ItemStack);
  public net.minecraft.world.item.ItemStack getCarried();
```

## net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents
A router leaves the network when its block entity unloads (use in src: ic2/Ic2Energy.java).
```
Compiled from "ServerBlockEntityEvents.java"
public final class net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents {
  public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents$Load> BLOCK_ENTITY_LOAD;
  public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents$Unload> BLOCK_ENTITY_UNLOAD;
}
```

## net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents
```
Compiled from "ServerLevelEvents.java"
public final class net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents {
  public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents$Load> LOAD;
  public static final net.fabricmc.fabric.api.event.Event<net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents$Unload> UNLOAD;
}
```

## net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
```
  public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> boolean registerGlobalReceiver(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking$PlayPayloadHandler<T>);
  public static boolean canSend(net.minecraft.server.level.ServerPlayer, net.minecraft.resources.Identifier);
  public static boolean canSend(net.minecraft.server.level.ServerPlayer, net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<?>);
  public static boolean canSend(net.minecraft.server.network.ServerGamePacketListenerImpl, net.minecraft.resources.Identifier);
  public static boolean canSend(net.minecraft.server.network.ServerGamePacketListenerImpl, net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<?>);
  public static void send(net.minecraft.server.level.ServerPlayer, net.minecraft.network.protocol.common.custom.CustomPacketPayload);
```

## net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
```
  public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> boolean registerGlobalReceiver(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking$PlayPayloadHandler<T>);
  public static boolean canSend(net.minecraft.resources.Identifier) throws java.lang.IllegalArgumentException;
  public static boolean canSend(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<?>);
  public static void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload);
```

## net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
```
Compiled from "PayloadTypeRegistry.java"
public interface net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<B extends net.minecraft.network.FriendlyByteBuf> {
  public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> register(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.St
  public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> register(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.codec.St
  public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.cod
  public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.cod
  public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.cod
  public abstract <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> net.minecraft.network.protocol.common.custom.CustomPacketPayload$TypeAndCodec<? super B, T> registerLarge(net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type<T>, net.minecraft.network.cod
  public static net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<net.minecraft.network.FriendlyByteBuf> serverboundConfiguration();
  public static net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<net.minecraft.network.FriendlyByteBuf> clientboundConfiguration();
  public static net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<net.minecraft.network.RegistryFriendlyByteBuf> serverboundPlay();
  public static net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry<net.minecraft.network.RegistryFriendlyByteBuf> clientboundPlay();
}
```

## net.minecraft.core.UUIDUtil
```
  public static final com.mojang.serialization.Codec<java.util.UUID> CODEC;
  public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, java.util.UUID> STREAM_CODEC;
  public static java.util.UUID uuidFromIntArray(int[]);
  public static int[] uuidToIntArray(java.util.UUID);
```

## net.minecraft.world.level.storage.ValueOutput
```
Compiled from "ValueOutput.java"
public interface net.minecraft.world.level.storage.ValueOutput extends net.fabricmc.fabric.api.serialization.v1.value.FabricValueOutput {
  public abstract <T> void store(java.lang.String, com.mojang.serialization.Codec<T>, T);
  public abstract <T> void storeNullable(java.lang.String, com.mojang.serialization.Codec<T>, T);
  public abstract <T> void store(com.mojang.serialization.MapCodec<T>, T);
  public abstract void putBoolean(java.lang.String, boolean);
  public abstract void putByte(java.lang.String, byte);
  public abstract void putShort(java.lang.String, short);
  public abstract void putInt(java.lang.String, int);
  public abstract void putLong(java.lang.String, long);
  public abstract void putFloat(java.lang.String, float);
  public abstract void putDouble(java.lang.String, double);
  public abstract void putString(java.lang.String, java.lang.String);
  public abstract void putIntArray(java.lang.String, int[]);
  public abstract net.minecraft.world.level.storage.ValueOutput child(java.lang.String);
  public abstract net.minecraft.world.level.storage.ValueOutput$ValueOutputList childrenList(java.lang.String);
  public abstract <T> net.minecraft.world.level.storage.ValueOutput$TypedOutputList<T> list(java.lang.String, com.mojang.serialization.Codec<T>);
  public abstract void discard(java.lang.String);
  public abstract boolean isEmpty();
}
```

## net.minecraft.world.level.storage.ValueInput
```
Compiled from "ValueInput.java"
public interface net.minecraft.world.level.storage.ValueInput extends net.fabricmc.fabric.api.serialization.v1.value.FabricValueInput {
  public abstract <T> java.util.Optional<T> read(java.lang.String, com.mojang.serialization.Codec<T>);
  public abstract <T> java.util.Optional<T> read(com.mojang.serialization.MapCodec<T>);
  public abstract java.util.Optional<net.minecraft.world.level.storage.ValueInput> child(java.lang.String);
  public abstract net.minecraft.world.level.storage.ValueInput childOrEmpty(java.lang.String);
  public abstract java.util.Optional<net.minecraft.world.level.storage.ValueInput$ValueInputList> childrenList(java.lang.String);
  public abstract net.minecraft.world.level.storage.ValueInput$ValueInputList childrenListOrEmpty(java.lang.String);
  public abstract <T> java.util.Optional<net.minecraft.world.level.storage.ValueInput$TypedInputList<T>> list(java.lang.String, com.mojang.serialization.Codec<T>);
  public abstract <T> net.minecraft.world.level.storage.ValueInput$TypedInputList<T> listOrEmpty(java.lang.String, com.mojang.serialization.Codec<T>);
  public abstract boolean getBooleanOr(java.lang.String, boolean);
  public abstract byte getByteOr(java.lang.String, byte);
  public abstract int getShortOr(java.lang.String, short);
  public abstract java.util.Optional<java.lang.Integer> getInt(java.lang.String);
  public abstract int getIntOr(java.lang.String, int);
  public abstract long getLongOr(java.lang.String, long);
  public abstract java.util.Optional<java.lang.Long> getLong(java.lang.String);
  public abstract float getFloatOr(java.lang.String, float);
  public abstract double getDoubleOr(java.lang.String, double);
  public abstract java.util.Optional<java.lang.String> getString(java.lang.String);
  public abstract java.lang.String getStringOr(java.lang.String, java.lang.String);
  public abstract java.util.Optional<int[]> getIntArray(java.lang.String);
  public abstract net.minecraft.core.HolderGetter$Provider lookup();
}
```

## net.minecraft.client.renderer.blockentity.BlockEntityRenderer
Route display (lane basic): a renderer that keeps drawing while its block is off screen.
```
Compiled from "BlockEntityRenderer.java"
public interface net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> {
  public abstract S createRenderState();
  public default void extractRenderState(T, S, float, net.minecraft.world.phys.Vec3, net.minecraft.client.renderer.feature.ModelFeatureRenderer$CrumblingOverlay);
  public abstract void submit(S, com.mojang.blaze3d.vertex.PoseStack, net.minecraft.client.renderer.SubmitNodeCollector, net.minecraft.client.renderer.state.level.CameraRenderState);
  public default boolean shouldRenderOffScreen();
  public default int getViewDistance();
  public default boolean shouldRender(T, net.minecraft.world.phys.Vec3);
}
```

## Already used in src/ (copy from the file named)
| Need | Copy from |
|---|---|
| Ghost slots decided on the server in `clicked` | `src/main/java/com/goodoldtimes/buildcraft/DiamondPipeMenu.java` |
| Menu opened with a `BlockPos` (`ExtendedMenuType`, `ExtendedMenuProvider`) | `src/main/java/com/goodoldtimes/buildcraft/BuildCraftBlueprints.java`, `ArchitectBlockEntity.java` |
| Menu buttons (`clickMenuButton`) and `ContainerData` | `src/main/java/com/goodoldtimes/buildcraft/BuilderMenu.java`, `src/main/java/com/goodoldtimes/advancedmachines/AdvancedMachineMenu.java` |
| Payload types, codecs, server receiver | `src/main/java/com/goodoldtimes/buildcraft/BuildCraftBlueprints.java`, `BlueprintLibraryMenu.java`, `src/main/java/com/goodoldtimes/portalgun/PortalGunActions.java` |
| Client receiver and `ClientPlayNetworking.send` | `src/client/java/com/goodoldtimes/client/buildcraft/ArchitectScreen.java` |
| Container screen with a background texture | `src/client/java/com/goodoldtimes/client/buildcraft/DiamondPipeScreen.java` |
| Buttons on a screen | `src/client/java/com/goodoldtimes/client/buildcraft/BlueprintLibraryScreen.java` |
| Block entity renderer with extracted state, pipe overlays | `src/client/java/com/goodoldtimes/client/buildcraft/ItemPipeRenderer.java`, `PipeOverlayRenderer.java`, `RenderBoxes.java` |
| Multipart pipe models, loot, recipes in datagen | `src/client/java/com/goodoldtimes/client/datagen/BuildCraftTransportData.java` |
| Item storage of a neighbour (`ItemStorage.SIDED.find`), transactions | `src/main/java/com/goodoldtimes/buildcraft/ItemPipeBlockEntity.java` |
| Save and load (`ValueOutput`, `ValueInput`), update tag, `sync()` | `src/main/java/com/goodoldtimes/buildcraft/GenericPipeBlockEntity.java`, `ItemPipeBlockEntity.java` |
| UUID in saved data | `src/main/java/com/goodoldtimes/buildcraft/BlueprintLibraryBlockEntity.java` |
| Gate statements of another mod | `src/main/java/com/goodoldtimes/buildcraft/Ic2GateStatements.java`, `gate/Ic2Statements.java` |
| Gametest helpers for pipes | `src/gametest/java/com/goodoldtimes/gametest/BuildCraftItemPipeGameTests.java` |
