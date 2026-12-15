#!/bin/bash
# Writes .impl/logistics/api.md from scripts/mc-api.sh (run from the repo root).
OUT=.impl/logistics/api.md
S=scripts/mc-api.sh
{
echo "# API sheet · logistics (Minecraft 26.4, from scripts/mc-api.sh, 2026-12-14)"
echo
echo "Read this first; call \`/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>\` only for what it lacks. Lines are cut at 300 columns. Classes already used in \`src/\` are in the table at the end with the file to copy from, not listed."
} > $OUT
sec() { # class regex note
  echo >> $OUT; echo "## $1" >> $OUT
  [ -n "$3" ] && echo "$3" >> $OUT
  echo '```' >> $OUT
  $S show "$1" "$2" 2>&1 | cut -c1-300 >> $OUT
  echo '```' >> $OUT
}
sec net.minecraft.client.gui.screens.Screen '.' 'A screen with no menu (order screen, statistics): no file in src/ extends Screen directly yet.'
sec net.minecraft.client.gui.components.events.GuiEventListener '.' 'Mouse wheel and keys arrive here (Screen implements it through ContainerEventHandler).'
sec net.minecraft.client.input.KeyEvent '.'
sec net.minecraft.client.input.MouseButtonEvent '.'
sec net.minecraft.client.gui.GuiGraphicsExtractor ' (fill|blit|text|centeredText|item|itemDecorations|hLine|vLine|nextStratum|pose|setTooltipForNextFrame|fakeItem|enableScissor|disableScissor|guiWidth|guiHeight)\('
sec net.minecraft.client.gui.screens.inventory.AbstractContainerScreen '.' 'Used all over src/client (copy from client/buildcraft/DiamondPipeScreen.java); listed for the wheel and the label hooks.'
sec net.minecraft.client.gui.Gui 'setScreen|screen\('
sec net.minecraft.client.Minecraft ' (gui|player|level|getInstance|hasShiftDown|getWindow)\b'
sec net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage '.' 'Slot order of an inventory behind ItemStorage.SIDED (extraction modes, quick sort size).'
sec net.fabricmc.fabric.api.transfer.v1.storage.StorageView '.'
sec net.fabricmc.fabric.api.transfer.v1.storage.Storage '.'
sec net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage '.' 'Liquid supplier: SIDED for the tank beside the pipe, ITEM for the fluid inside a container item (use in src: gametest/BuildCraftGameTests.java).'
sec net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext '.'
sec net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil ' (move|findStoredResource|findExtractableResource|findExtractableContent|simulateExtract|simulateInsert|extractAny)\('
sec net.minecraft.world.entity.player.Player ' (isSecondaryUseActive|openMenu|sendSystemMessage|blockInteractionRange|isWithinBlockInteractionRange|isShiftKeyDown)\('
sec net.minecraft.world.item.ItemStack ' (isSameItem|isSameItemSameComponents|hashItemAndComponents|isDamageableItem|getDamageValue|setDamageValue|copyWithCount|getComponentsPatch|remove|set|getMaxStackSize|getItemName|getHoverName|is)\('
sec net.minecraft.world.inventory.AbstractContainerMenu ' (clicked|clickMenuButton|quickMoveStack|stillValid|addSlot|addDataSlot|addDataSlots|getCarried|setCarried|broadcastChanges|removed|AbstractContainerMenu)\('
sec net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents '.' 'A router leaves the network when its block entity unloads (use in src: ic2/Ic2Energy.java).'
sec net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents '.'
sec net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking ' (send|registerGlobalReceiver|canSend)\('
sec net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking ' (send|registerGlobalReceiver|canSend)\('
sec net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry '.'
sec net.minecraft.core.UUIDUtil ' (CODEC|STREAM_CODEC|uuidFromIntArray|uuidToIntArray)\b'
sec net.minecraft.world.level.storage.ValueOutput '.'
sec net.minecraft.world.level.storage.ValueInput '.'
ALREADY() { cat >> $OUT <<'T'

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
T
}
# appended: sections asked by the lanes after the first run
sec net.minecraft.client.renderer.blockentity.BlockEntityRenderer '.' 'Route display (lane basic): a renderer that keeps drawing while its block is off screen.'
ALREADY
