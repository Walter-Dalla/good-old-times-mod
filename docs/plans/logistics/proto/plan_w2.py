"""Waves 2 to 6 of the logistics plan: the game side."""
from plan_common import *
from plan_w1 import PIPES, ITEMS

L = M + "logic/"
TL = T + "logic/"
LANES = []
IDS = "`### Logistics Pipes` of `docs/modpack/ids.md`"
PIPE_IDS = ", ".join("`%s`" % p[0] for p in PIPES)

LANES.append(dict(
    name="core", wave=2, kind="structural",
    context=("The 13 logistics pipes enter the game as blocks of BuildCraft's pipe system and find each other. No item is routed "
             "yet (lane transport, wave 3) and no pipe has a screen yet. Wave 1 gave: `PipeKind.LOGISTICS_PIPE`, the protected "
             "hooks of `GenericPipeBlock` (`createPipe`, `pipeType`, constructor with the target flag, `usedFirst`) and of "
             "`ItemPipeBlockEntity` (protected constructor with the type), `BuildCraftTransport.pipeProperties()`, the pure "
             "`PathSearch`, `RouteTable`, `RouterNet` (spec `docs/modpack/logistics-pipes-roteamento.md`: read it first), the "
             "textures `block/<id>.png` and the arm textures, the lang names, the empty classes `LogisticsBlocks`, "
             "`LogisticsBlocksData`, `LogisticsNetworkGameTests`. Ported block entity, fields the original sets at construction "
             "(`CoreRoutedPipe`): statistics 0, enabled true, router created lazily on first use with a fresh UUID, a first-tick "
             "flag; saved by the original: `routerId` and three lifetime counters; here this lane saves `routerId` only (the "
             "counters are lane transport's). The original drops nothing of its own on break besides what BuildCraft drops."),
    refs=["buildcraft/krapht/CoreRoutedPipe.java", "buildcraft/krapht/RoutedPipe.java", "buildcraft/krapht/routing/Router.java",
          "buildcraft/krapht/routing/RouterManager.java", "buildcraft/krapht/routing/PathFinder.java", "buildcraft/krapht/pipes/PipeLogisticsChassi.java",
          "core_LogisticsPipes.java", "mod_LogisticsPipes.java"],
    owns=[(M + "LogisticsBlocks.java", 0), (M + "LogisticsPipeKind.java", 1), (M + "LogisticsPipeBlock.java", 1), (M + "LogisticsPipeBlockEntity.java", 1),
          (M + "LogisticsLevel.java", 1), (D + "LogisticsBlocksData.java", 0), (T + "LogisticsBlocksDataTest.java", 1), (G + "LogisticsNetworkGameTests.java", 0)],
    may="—", pair="—",
    items=[
        dict(title="The 13 pipe blocks, their block entity type and their data", type="contract",
             files="LogisticsPipeKind, LogisticsPipeBlock, LogisticsPipeBlockEntity, LogisticsBlocks.register, LogisticsBlocksData (Models, Loot)",
             text=("`LogisticsPipeKind`: enum of the 13 in this order with `id()` and `moduleSlots()` (0 for the eight pipes; 1, 2, "
                   "3, 4, 8 for the chassis Mk1 to Mk5): " + PIPE_IDS + ". `LogisticsPipeBlock extends GenericPipeBlock` "
                   "(`kind()` = `PipeKind.LOGISTICS_PIPE`; `logisticsKind()`; the `TARGET` property only on the five chassis; "
                   "`createPipe` and `pipeType` answer the new type). `LogisticsBlocks.register()`: the 13 blocks and block items "
                   "through `CoreBlocks.register` / `CoreItems.register` with `BuildCraftTransport.pipeProperties()`, tool NONE, tier "
                   "ANY, as `BuildCraftTransport.java:43-49`; block entity type `good-old-times:logistics_pipe` for the 13 blocks; "
                   "`ItemStorage.SIDED` registered for it like `ITEM_PIPE` (`BuildCraftTransport.java:86`); creative tab in enum "
                   "order; accessors `block(kind)`, `item(kind)`, `PIPE` (the type). `LogisticsPipeBlockEntity extends "
                   "ItemPipeBlockEntity`: for now only the constructor and `logisticsKind()`. Data in `LogisticsBlocksData` "
                   "(providers \"Logistics Pipes models\" and \"Logistics Pipes loot\"): multipart blockstates like "
                   "`BuildCraftTransportData.Models.pipe` with the shared parents `block/pipe_centre` and `block/pipe_arm`: centre "
                   "`block/<id>`; arms `block/logistics_pipe_not_routed` (chassis: `block/logistics_chassis_not_routed`); on a "
                   "chassis the arm of the `TARGET` face is `block/logistics_chassis_direction` instead; flat item model from "
                   "`block/<id>`; each block drops itself. Rows in " + IDS + ": 13 `bloco`, 13 `item`, 1 `entidade de bloco`. "
                   "JUnit `LogisticsBlocksDataTest` over `src/main/generated`: `everyPipeHasABlockstateWithSevenParts` (chassis: "
                   "13), `armsUseTheNotRoutedTexture`, `chassisTargetArmUsesTheDirectionTexture`, `everyPipeDropsItself`, "
                   "`everyPipeHasAnItemModel`."),
             acc=acc(has(T + "LogisticsBlocksDataTest.java"), has(GEN + "assets/good-old-times/blockstates/logistics_chassis_mk5.json"),
                     junit("com.goodoldtimes.logisticspipes.LogisticsBlocksDataTest", "com.goodoldtimes.core.IdsDocTest", "com.goodoldtimes.buildcraft.*"), DATAGEN)),
        dict(title="The network of a dimension and the life of a router", type="contract",
             files="LogisticsLevel (of, net), LogisticsPipeBlockEntity (routerId, serverTick, leave), save key routerId",
             text=("`LogisticsLevel.of(ServerLevel)` -> the `RouterNet` of that dimension, created on demand, held in a map that "
                   "is emptied when the level unloads and when the server stops (pattern: `" + ROOT + "/src/main/java/com/goodoldtimes/ic2/Ic2Energy.java`, "
                   "`ServerLevelEvents` and `ServerBlockEntityEvents`); never on the client. Each logistics pipe: a `routerId` "
                   "(UUID, saved under `routerId`, created on the first server tick when absent; a placed copy of a block never "
                   "reuses an id already in the net: it takes a fresh one); joins the net on its first server tick; leaves it "
                   "when the block is removed AND when its block entity unloads; searches when `RouterNet.due(gameTime, offset, "
                   "first)` says so, with `PathSearch.search(this, graph, 100, 50)` over a `Graph` of the level: neighbours = the "
                   "item pipes joined to the pipe (the `CONNECTED` arms whose neighbour is an `ItemPipeBlockEntity`), only in "
                   "loaded chunks (`Level.isLoaded`; nothing is force-loaded), in the face order `MjSide.values()`; `routed` = a "
                   "`LogisticsPipeBlockEntity`; `blocks` = a pipe of material IRON or OBSIDIAN; then `publish`. Accessors for the "
                   "next lanes: `routerId()`, `net()`, `found()` (the last search result with its paths)."),
             acc=acc(has(M + "LogisticsLevel.java"), grep("routerIdSurvivesSaveAndLoad", G + "LogisticsNetworkGameTests.java"),
                     grep("routerLeavesWhenThePipeIsBroken", G + "LogisticsNetworkGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Which arms lead to another logistics pipe, known to the client", type="internal",
             files="LogisticsPipeBlockEntity (routedFaces, update tag key routed)",
             text=("After each search the pipe keeps `routedFaces()` = `RouterNet.routedFaces(routerId)` and, when the set "
                   "changed, calls `sync()`; the update tag (and only it, not the saved data) carries it as one byte `routed`, "
                   "bit n = face n of `Direction`; the client side reads it back into the same accessor. Lane basic (wave 4) "
                   "draws the routed texture from it."),
             acc=acc(grep("routedArmsReachTheUpdateTag", G + "LogisticsNetworkGameTests.java"), grep("routedFaces()", M + "LogisticsPipeBlockEntity.java"),
                     COMPILE, GAMETEST)),
        dict(title="Gametests of the network", type="internal", files="LogisticsNetworkGameTests",
             text=("In `LogisticsNetworkGameTests` (helpers: copy from `BuildCraftItemPipeGameTests`): `routerIdSurvivesSaveAndLoad`, "
                   "`routerLeavesWhenThePipeIsBroken`, `routedArmsReachTheUpdateTag`, `everyLogisticsPipeHasItsBlockEntity` (the "
                   "13), `logisticsPipeJoinsStoneAndCobblestonePipes` (both arms drawn, unlike stone with cobblestone), "
                   "`twoPipesSeeEachOtherThroughPlainPipes` (5 cobblestone pipes between: metric 6 on both sides), "
                   "`fiftyPipesBetweenIsTooFar` and `fortyNinePipesBetweenIsSeen` (straight line; set `maxTicks`), "
                   "`ironPipeSplitsTheNetwork`, `obsidianPipeSplitsTheNetwork`, `chassisHasTheTargetProperty`, "
                   "`stripesPipeTurnsIntoALogisticsPipe` (a basic logistics pipe item through a stripes pipe), "
                   "`pipeDropsItselfWhenBroken`."),
             acc=acc(grep("fiftyPipesBetweenIsTooFar", G + "LogisticsNetworkGameTests.java"), grep("stripesPipeTurnsIntoALogisticsPipe", G + "LogisticsNetworkGameTests.java"),
                     grep("ironPipeSplitsTheNetwork", G + "LogisticsNetworkGameTests.java"), GAMETEST)),
    ]))

LANES.append(dict(
    name="kit", wave=2, kind="structural",
    context=("The parts every pipe logic and every menu of the next waves share: the 11 items, the item identity (owner decision "
             "Q2), ghost inventories with their menu base, and the access to the inventories beside a pipe. Wave 1 gave: "
             "`logic/ModuleKind` and `logic/GhostSlots` (spec `docs/modpack/logistics-pipes-telas.md`), item textures "
             "`item/<id>.png`, the lang names, the empty `LogisticsItems`, `LogisticsItemsData`, `LogisticsKitGameTests`. Ghost "
             "slot pattern in the repo: `" + BC + "DiamondPipeMenu.java` (decided on the server in `clicked`)."),
    refs=["buildcraft/krapht/LogisticsItem.java", "buildcraft/logisticspipes/ItemModule.java", "krapht/ItemIdentifier.java", "krapht/ItemIdentifierStack.java",
          "krapht/SimpleInventory.java", "krapht/gui/DummyContainer.java", "krapht/gui/DummySlot.java", "krapht/InventoryUtil.java",
          "krapht/WorldUtil.java", "krapht/AdjacentTile.java", "buildcraft/logisticspipes/SidedInventoryAdapter.java", "core_LogisticsPipes.java"],
    owns=[(M + "LogisticsItems.java", 0), (D + "LogisticsItemsData.java", 0), (M + "ItemKey.java", 1), (M + "GhostContainer.java", 1),
          (M + "GhostMenu.java", 1), (M + "Inventories.java", 1), (G + "LogisticsKitGameTests.java", 0)],
    may="—", pair="—",
    items=[
        dict(title="The network monitor and the remote orderer", type="contract", files="LogisticsItems (NETWORK_MONITOR, REMOTE_ORDERER), LogisticsItemsData.Models",
             text=("`LogisticsItems.NETWORK_MONITOR` (`logistics_network_monitor`) and `REMOTE_ORDERER` (`logistics_remote_orderer`): "
                   "plain items through `CoreItems.register` (stack size as the original sets it in `LogisticsItem`/"
                   "`core_LogisticsPipes`; no tooltip: the original's hidden one is not recreated), creative tab after the pipes; "
                   "flat item models in `LogisticsItemsData` (provider \"Logistics Pipes item models\"); rows `item` in " + IDS +
                   ". What a click with them does is lane transport's and later."),
             acc=acc(has(GEN + "assets/good-old-times/items/logistics_remote_orderer.json"), grep("NETWORK_MONITOR", M + "LogisticsItems.java"),
                     junit("com.goodoldtimes.core.IdsDocTest"), DATAGEN)),
        dict(title="The nine module items", type="contract", files="LogisticsItems (module, moduleKind), LogisticsItemsData.Models",
             text=("One plain item per `ModuleKind`, id = `kind.id()`, in enum order (the original had one item with sub-types; "
                   "today each is its own id); `LogisticsItems.module(ModuleKind)` -> the item, `moduleKind(Item)` -> the kind or "
                   "null; stack size as `ItemModule` sets it; flat models; creative tab; rows `item` in " + IDS + ". Gametest "
                   "`everyModuleKindHasItsItem` in `LogisticsKitGameTests` (both directions of the lookup, 9 kinds)."),
             acc=acc(has(GEN + "assets/good-old-times/items/logistics_module_quick_sort.json"), grep("everyModuleKindHasItsItem", G + "LogisticsKitGameTests.java"),
                     junit("com.goodoldtimes.core.IdsDocTest"), DATAGEN, GAMETEST)),
        dict(title="The identity of an item", type="contract", files="ItemKey (of, stack, matches, ORDER)",
             text=("`ItemKey`: an immutable value with `equals`/`hashCode`, built by `ItemKey.of(ItemStack)` from the item and its "
                   "component patch WITHOUT the damage component (owner decision: same item and same components, ignoring only "
                   "wear); `stack(int count)` -> a fresh stack of it (undamaged), `matches(ItemStack)`, `item()`; an empty stack "
                   "has no key (`of` returns null). `ItemKey.ORDER`: by registry id (namespace, then path), then by a stable "
                   "order of the components (so two potions never compare equal). A codec/stream codec pair for saving and "
                   "payloads (the stack of count 1). Gametests in `LogisticsKitGameTests`: `wornToolsShareAKey`, "
                   "`enchantedAndPlainToolsDiffer`, `potionsOfDifferentKindsDiffer`, `keyGivesBackAnUndamagedStack`, "
                   "`orderFollowsTheRegistryId`, `keySurvivesItsCodec`."),
             acc=acc(has(M + "ItemKey.java"), grep("wornToolsShareAKey", G + "LogisticsKitGameTests.java"),
                     grep("potionsOfDifferentKindsDiffer", G + "LogisticsKitGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Ghost inventories and the base of the menus", type="contract", files="GhostContainer, GhostMenu",
             text=("`GhostContainer(int size, int limit)`: per slot an `ItemKey` and a count up to `limit` (1, 64 or 127: above a "
                   "stack's maximum, so the count is stored apart from the stack); `get(slot)`, `set(slot, key, count)`, "
                   "`count(ItemKey)` (sum over the slots), `keys()`; `save(ValueOutput, String key)` / `load(ValueInput, String "
                   "key)` as a list of `{slot, item, count}` (empty slots not written); a change listener for `setChanged`. "
                   "`GhostMenu extends AbstractContainerMenu` (abstract): `addGhostSlots(GhostContainer, x, y, columns, rows)` adds "
                   "slots that show the ghost (a display stack with the real count sent as its own synced value, since a stack "
                   "cannot hold 127), `addPlayerInventory(Inventory, x, y)`; `clicked` on a ghost slot calls `GhostSlots.click` on "
                   "the server with the carried stack and never moves an item; shift-click moves nothing; `stillValid` = the "
                   "block entity at the menu's position still exists and the player is within reach. Gametests (a menu subclass "
                   "of the test, a mock player): `ghostClickCopiesWithoutTakingTheItem`, `rightClickOnTheSameItemAddsOne`, "
                   "`leftClickWithEmptyHandClears`, `countOfOneHundredTwentySevenSurvivesSaveAndLoad`, `shiftClickMovesNothing`."),
             acc=acc(has(M + "GhostMenu.java"), grep("countOfOneHundredTwentySevenSurvivesSaveAndLoad", G + "LogisticsKitGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The inventories beside a pipe", type="contract", files="Inventories (around, slots, count, room, take, insert)",
             text=("`Inventories`: static helpers over `ItemStorage.SIDED` (api.md: `SlottedStorage`, `StorageView`, `Storage`): "
                   "`around(Level, BlockPos)` -> for each face whose neighbour is NOT a pipe and answers the lookup on its "
                   "touching face, the face and the storage, in `Direction` order; `at(Level, BlockPos pipe, Direction face, "
                   "@Nullable Direction asked)` -> the storage of the neighbour seen from another of ITS faces (the extractor's "
                   "side); `slots(storage)` -> `(ItemKey or null, count)` per slot in slot order (a `SlottedStorage` by its "
                   "slots, any other by the order of its views); `slotCount`; `count(storage, ItemKey)`; `room(storage, ItemKey)` "
                   "(simulated insertion of a large amount, transaction aborted); `take(storage, int slot, int amount)` and "
                   "`take(storage, ItemKey, int amount)` (committed, return the stack taken, wear of the real item kept); "
                   "`insert(storage, ItemStack)` -> the rest. Gametests: `chestSlotsComeInOrder`, `countIgnoresWear`, "
                   "`roomOfAFullChestIsZero`, `takeFromASlotRemovesOnlyThere`, `pipesAreNotInventories`."),
             acc=acc(has(M + "Inventories.java"), grep("chestSlotsComeInOrder", G + "LogisticsKitGameTests.java"), COMPILE, GAMETEST)),
    ]))

LANES.append(dict(
    name="rchassis", wave=2, kind="structural",
    context=("Pure Java, package `com.goodoldtimes.logisticspipes.logic`: the rules of the chassis and of the modules that fit in "
             "it. No Minecraft class; items are a type parameter `K`, faces are `MjSide`. Wave 1 gave `routing/SinkReply`, "
             "`routing/SinkPriority` and `logic/ModuleKind`. Consumers: lanes chassis (wave 5) and modules (wave 6). The basic "
             "logistics pipe behaves as an item sink module."),
    refs=["buildcraft/krapht/pipes/PipeLogisticsChassi.java", "buildcraft/logisticspipes/ChassiModule.java", "buildcraft/logisticspipes/ChassiTransportLayer.java",
          "buildcraft/logisticspipes/modules/ModuleItemSink.java", "buildcraft/logisticspipes/modules/ModuleTerminus.java",
          "buildcraft/logisticspipes/modules/ModulePolymorphicItemSink.java", "buildcraft/logisticspipes/modules/ModulePassiveSupplier.java",
          "buildcraft/logisticspipes/modules/ModuleExtractor.java", "buildcraft/logisticspipes/modules/ModuleExtractorMk2.java",
          "buildcraft/logisticspipes/modules/ModuleQuickSort.java", "buildcraft/logisticspipes/modules/ModuleProvider.java",
          "buildcraft/logisticspipes/modules/SneakyOrientation.java", "buildcraft/logisticspipes/modules/SinkReply.java"],
    owns=[(DOC + "logistics-pipes-chassis.md", 1), (L + "ChassisRule.java", 1), (L + "SinkRules.java", 1), (L + "SneakySide.java", 1),
          (L + "ExtractorRule.java", 1), (L + "QuickSortRule.java", 1), (TL + "ChassisRuleTest.java", 1), (TL + "SinkRulesTest.java", 1),
          (TL + "ExtractorRuleTest.java", 1), (TL + "QuickSortRuleTest.java", 1)],
    may="—", pair="—",
    items=[
        dict(title="Spec of the chassis and the modules", type="internal", files="docs/modpack/logistics-pipes-chassis.md",
             text=("New doc in Portuguese, own words: `## Chassi` (slots per mark, the pointed face, how it is chosen and "
                   "changed, what breaking drops), `## Como o chassi aceita um item` (first module that answers, limited by the "
                   "room, the split of a larger stack), `## Módulos` (a table: module, what it accepts or does, priority class, "
                   "interval in ticks, screen yes/no), `## Lados do extrator`, `## Dados salvos` (left for lane chassis to fill)."),
             acc=acc(has(DOC + "logistics-pipes-chassis.md"), "grep -q '^## Módulos' " + DOC + "logistics-pipes-chassis.md",
                     "grep -q '^## Como o chassi aceita um item' " + DOC + "logistics-pipes-chassis.md", "grep -q '^## Lados do extrator' " + DOC + "logistics-pipes-chassis.md")),
        dict(title="Pure rule: the chassis", type="contract", files="logic/ChassisRule (nextOrientation, sink, split)",
             text=("`ChassisRule.nextOrientation(@Nullable MjSide current, Predicate<MjSide> usable)`: the next face after "
                   "`current` in the original's face cycle (read `PipeLogisticsChassi.nextOrientation` for the order and the "
                   "start) that is `usable` (has a non-pipe inventory and is not a routed arm); none usable -> null; `valid(current, "
                   "usable)` tells when a neighbour change must trigger it. `sink(List<Module<K>> modulesInSlotOrder, K item, int "
                   "room)` -> the `SinkReply` of the first module that answers, with `maxItems = room`; null when `room` is 0 or "
                   "no module answers (read `ChassiModule.sinksItem`). `split(int stack, int room)` -> how many stay and how many "
                   "are routed again (`ChassiTransportLayer.stillWantItem`). `ChassisRuleTest`: `cyclesToTheNextUsableFace`, "
                   "`skipsRoutedArms`, `noUsableFaceIsNull`, `firstModuleThatAnswersWins`, `fullInventorySinksNothing`, "
                   "`largerStackIsSplitAtTheRoom`."),
             acc=acc(has(TL + "ChassisRuleTest.java"), junit("com.goodoldtimes.logisticspipes.logic.ChassisRuleTest"))),
        dict(title="Pure rule: the four sink modules", type="contract", files="logic/SinkRules (itemSink, terminus, polymorphic, passiveSupplier)",
             text=("`SinkRules.itemSink(Set<K> filter, boolean defaultRoute, K item)`: in the filter -> `SinkReply(ITEM_SINK, "
                   "false, …)`; otherwise with the default route on -> `SinkReply(DEFAULT_ROUTE, true, …)`; otherwise null. "
                   "`terminus(Set<K> filter, K item)`: in the filter -> TERMINUS. `polymorphic(Set<K> inInventory, K item)`: the "
                   "pointed inventory already holds that item -> ITEM_SINK. `passiveSupplier(Map<K, Integer> wanted, Map<K, "
                   "Integer> have, K item)`: listed and the inventory holds fewer than the listed count -> PASSIVE_SUPPLIER (read "
                   "`ModulePassiveSupplier` for the `maxItems` it answers). `SinkRulesTest`: `filteredItemIsAnItemSink`, "
                   "`defaultRouteTakesTheRestAsDefault`, `withoutDefaultRouteTheRestIsRefused`, `terminusOnlyItsList`, "
                   "`polymorphicFollowsTheInventory`, `passiveSupplierStopsAtTheCount`, `passiveSupplierIgnoresUnlistedItems`."),
             acc=acc(has(TL + "SinkRulesTest.java"), junit("com.goodoldtimes.logisticspipes.logic.SinkRulesTest"))),
        dict(title="Pure rule: the extractor and its side", type="contract", files="logic/SneakySide, logic/ExtractorRule",
             text=("`SneakySide`: DEFAULT, TOP, SIDE, BOTTOM with `next()`; `face(MjSide pointed)` -> the face of the INVENTORY "
                   "the extractor takes from: DEFAULT = the one touching the chassis (the opposite of the pointed face), TOP = "
                   "up, BOTTOM = down, SIDE = the fixed horizontal face the original uses (read `SneakyOrientation` and "
                   "`ModuleExtractor`; state which in the doc). `ExtractorRule.PERIOD = 100`, `PERIOD_MK2 = 20`; `pick(List<Slot<K>> "
                   "slotsInOrder, Predicate<K> hasDestination)` -> the first slot whose item has a destination in the network "
                   "(default routes count, the chassis itself does not), one item per action, or -1. `ExtractorRuleTest`: "
                   "`defaultSideIsTheTouchingFace`, `topSideBottomAreFixed`, `sidesCycle`, `picksTheFirstItemWithADestination`, "
                   "`nothingWithADestinationPicksNothing`."),
             acc=acc(has(TL + "ExtractorRuleTest.java"), junit("com.goodoldtimes.logisticspipes.logic.ExtractorRuleTest"))),
        dict(title="Pure rule: the quick sort", type="contract", files="logic/QuickSortRule",
             text=("`QuickSortRule.PERIOD = 100`, `AFTER_SEND = 6`, `MIN_SLOTS = 27`; `nextDelay(boolean sent)`; `pick(int "
                   "slotCount, List<Slot<K>> slotsInOrder, Predicate<K> hasNonDefaultDestination)` -> the first slot whose WHOLE "
                   "stack is sent because some sink other than a default route wants it, or -1; an inventory of fewer than 27 "
                   "slots is never sorted. `QuickSortRuleTest`: `smallInventoryIsIgnored`, `sendsTheFirstWantedStack`, "
                   "`defaultRouteAloneIsNotEnough`, `sixTicksAfterASendOtherwiseOneHundred`."),
             acc=acc(has(TL + "QuickSortRuleTest.java"), junit("com.goodoldtimes.logisticspipes.logic.QuickSortRuleTest"))),
    ]))

LANES.append(dict(
    name="transport", wave=3, kind="structural",
    context=("Items start being routed: a logistics pipe decides the exit of every item at its centre, and the contract every pipe "
             "logic of the next waves implements is fixed here. Wave 1 gave BuildCraft's hooks (`ItemPipeRule.Routing`, "
             "`Decision`, `Event.Held`; `ItemPipeBlockEntity.routing()`, `enter`, `held`, `arrived`, `TagCodec`; "
             "`GenericPipeBlock.usedFirst`; `GenericPipeBlockEntity.gateActions`) and the pure `SinkChooser`, `RoutedTag`, "
             "`RouteDecision`, `TransitRule` (spec `docs/modpack/logistics-pipes-transporte.md`: read it first). Wave 2 gave the "
             "blocks, `LogisticsLevel`, the router life, `ItemKey`, `Inventories`, the items. Ported block entity: the original "
             "saves the wait buffer (`buffercontents`) and the lifetime counters `stat_lifetime_sent/recieved/relayed` (relayed is "
             "never counted by live code); it does NOT save the routing data of an item: here it IS saved (owner decision Q1)."),
    refs=["buildcraft/krapht/CoreRoutedPipe.java", "buildcraft/krapht/PipeTransportLogistics.java", "buildcraft/logisticspipes/RouteLayer.java",
          "buildcraft/logisticspipes/PipeTransportLayer.java", "buildcraft/krapht/routing/RoutedEntityItem.java", "buildcraft/krapht/logic/BaseRoutingLogic.java",
          "buildcraft/krapht/logistics/LogisticsManagerV2.java", "buildcraft/krapht/IRequireReliableTransport.java", "buildcraft/logisticspipes/ITrackStatistics.java"],
    owns=[(M + "LogisticsPipeBlockEntity.java", 0), (M + "LogisticsPipeBlock.java", 0), (M + "PipeLogic.java", 1), (M + "PipeHost.java", 1),
          (M + "PipeLogics.java", 1), (M + "LogisticsClicks.java", 1), (G + "LogisticsTransportGameTests.java", 0)],
    may="`" + DOC + "logistics-pipes-transporte.md` (edit: the section of saved keys, appended at the end)", pair="—",
    items=[
        dict(title="The contract of a pipe logic and the click chain", type="contract",
             files="PipeLogic, PipeHost, PipeLogics.register, LogisticsClicks, LogisticsPipeBlock.usedFirst",
             text=("`PipeLogic` (abstract class, one instance per pipe, built with a `PipeHost`): `void tick()` (server, only "
                   "while the pipe is enabled); `@Nullable SinkReply sinks(ItemKey item, int count)` (default null); `boolean "
                   "stillWants(ItemStack stack)` (default true); `void arrived(ItemStack stack)` (an item addressed to this pipe "
                   "reached it); `boolean takes(TravelingItem<ItemStack> item, Direction face)` (default false: forwarded from "
                   "BuildCraft's `arrived` hook, true = the logic consumed the item); `InteractionResult wrenched(Player player)`; "
                   "`void save(ValueOutput)` / `void load(ValueInput)` (inside a child `logic` of the pipe's data); `List<ItemStack> "
                   "drops()`. `PipeHost` (implemented by the block entity): `ServerLevel level()`, `BlockPos pos()`, "
                   "`LogisticsPipeKind kind()`, `UUID routerId()`, `RouterNet net()`, `boolean enabled()`, `void send(ItemStack "
                   "stack, UUID destination, TransportMode mode)` (queued, one per tick), `void sendUnrouted(ItemStack stack, "
                   "float speed)`, `boolean hasDestination(ItemKey item, boolean allowDefault, boolean excludeHere)`, `void "
                   "changed()`, `@Nullable Direction target()` (chassis). `PipeLogics.register(LogisticsPipeKind, Function<PipeHost, "
                   "PipeLogic>)` (twice for one kind throws); a kind without one gets a logic that does nothing (the pipe only "
                   "relays). `LogisticsPipeBlockEntity.logic()` and `<T> T logic(Class<T>)`. Click chain in "
                   "`LogisticsPipeBlock.usedFirst`, server side, as `BaseRoutingLogic.blockActivated`: empty hand while sneaking "
                   "-> `LogisticsClicks.DISPLAY`; network monitor in hand -> `LogisticsClicks.MONITOR`; remote orderer -> "
                   "`LogisticsClicks.ORDERER`; BuildCraft wrench -> `logic.wrenched(player)`; anything else -> null (BuildCraft's "
                   "order follows: wires, gates). `LogisticsClicks`: three settable handlers `(ServerPlayer, "
                   "LogisticsPipeBlockEntity) -> InteractionResult`, each doing nothing until a later lane sets it."),
             acc=acc(has(M + "PipeLogic.java"), has(M + "PipeLogics.java"), has(M + "LogisticsClicks.java"),
                     grep("wrenchReachesTheLogic", G + "LogisticsTransportGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Routing at the centre of the pipe, with the destination saved", type="contract",
             files="LogisticsPipeBlockEntity (routing, tag codec, hasDestination), save child routing",
             text=("`routing()` returns the pipe's `ItemPipeRule.Routing<ItemStack>`: an item without a tag gets a new `RoutedTag`; "
                   "`RouteDecision.decide` runs with `Routes` = `net::byCost` / `net::exit` and `Sinks` built from "
                   "`SinkChooser.best` over the routers in cost order (each candidate = the logic of that router's pipe, "
                   "`enabled()` and `sinks(key, count)`; a router whose pipe is not loaded is skipped) and from this pipe's "
                   "`logic.stillWants`. `Exit` -> `Decision.Exit` on that face when it is open, else treated as no route; "
                   "`Deliver` -> the face from `TransitRule.arrivalFace` (inventories around, then the arms that are not routed), "
                   "`logic.arrived(stack)` is called and the received counter grows; `Hold` -> `Decision.Hold`; `Drop` -> "
                   "`Decision.Drop` with the speed capped by `TransitRule.dropSpeed`. `enteringSpeed` = `TransitRule.speed(speed, "
                   "tag mode)`: never slower than it came. A disabled pipe (see the next item) still relays items addressed "
                   "elsewhere but is never chosen as a sink and assigns nothing. Saved (owner decision): the codec registered "
                   "once with `ItemPipeBlockEntity.setTagCodec` writes `source`, `destination`, `mode`, `doNotBuffer` in the "
                   "item's `routing` child; a tag whose mode name is unknown loads as no tag. `hasDestination` of `PipeHost` asks "
                   "the same chooser."),
             acc=acc(grep("itemTravelsToThePipeThatWantsIt", G + "LogisticsTransportGameTests.java"),
                     grep("destinationSurvivesSaveAndLoadInAPlainPipe", G + "LogisticsTransportGameTests.java"),
                     grep("setTagCodec(", M + "LogisticsPipeBlockEntity.java"), COMPILE, GAMETEST)),
        dict(title="The wait in the pipe, the send queue, the counters and the disabled state", type="contract",
             files="LogisticsPipeBlockEntity (held, serverTick, gateActions, save keys buffer, sent, received, relayed, logic)",
             text=("`held(item)` puts the stack in a `TransitRule.Buffer`; each server tick the released stacks re-enter the pipe "
                   "from above with `doNotBuffer` set (the original's choice of face). The send queue of `PipeHost.send`: one "
                   "queued stack per tick enters the pipe with a tag (source = this router, the destination, the mode) and the "
                   "sent counter grows; `sendUnrouted` enters at once without a tag at the given speed. Counters: session (not "
                   "saved) and lifetime `sent`, `received`, `relayed` (longs; relayed grows when an item addressed elsewhere "
                   "passes the centre). Saved keys of the pipe, all optional on load: `routerId` (lane core), `buffer` (list of "
                   "stacks; counts restart at 40), `sent`, `received`, `relayed`, `logic` (child, the logic's own keys). "
                   "Breaking the pipe drops the buffer, the queue and `logic.drops()`. `gateActions(active)`: the pipe is "
                   "disabled while an action with id `logistics_disable_pipe` is in the list (constant `DISABLE_ACTION_ID`; "
                   "lane supply registers the statement), not saved; while disabled the logic does not tick. The server tick "
                   "order: BuildCraft's item tick, router search when due, buffer, queue, logic. List the keys in the doc "
                   "(`## Dados salvos`, appended)."),
             acc=acc(grep("itemWithoutADestinationWaitsFortyTicksThenDrops", G + "LogisticsTransportGameTests.java"),
                     grep("countersSurviveSaveAndLoad", G + "LogisticsTransportGameTests.java"),
                     "grep -q '^## Dados salvos' " + DOC + "logistics-pipes-transporte.md", COMPILE, GAMETEST)),
        dict(title="Gametests of the transport", type="internal", files="LogisticsTransportGameTests",
             text=("The tests give a pipe its logic directly (`LogisticsPipeBlockEntity.setLogicForTest(PipeLogic)`, package or "
                   "public, documented as test-only) since no real logic exists yet: `wrenchReachesTheLogic`, "
                   "`itemTravelsToThePipeThatWantsIt` (source pipe, three plain pipes, sink pipe with a chest: the stack ends in "
                   "the chest), `nearestSinkWinsATie`, `higherPriorityBeatsTheNearest`, `itemWithoutADestinationWaitsFortyTicksThenDrops`, "
                   "`droppedItemIsNotFasterThanFiveNormalSpeeds`, `destinationSurvivesSaveAndLoadInAPlainPipe`, "
                   "`itemIsNeverSlowerThanItsMode` (through a stone pipe before the logistics pipe), `bufferSurvivesSaveAndLoad`, "
                   "`countersSurviveSaveAndLoad`, `brokenPipeDropsItsBuffer`, `disabledPipeIsNotChosenAsSink`, "
                   "`unwantedItemAtItsDestinationIsRoutedAgain`, `oneQueuedStackLeavesPerTick`."),
             acc=acc(grep("higherPriorityBeatsTheNearest", G + "LogisticsTransportGameTests.java"), grep("oneQueuedStackLeavesPerTick", G + "LogisticsTransportGameTests.java"),
                     grep("unwantedItemAtItsDestinationIsRoutedAgain", G + "LogisticsTransportGameTests.java"), GAMETEST)),
    ]))

RECIPE_NOTE = ("Recipes in `LogisticsItemsData` (provider \"Logistics Pipes recipes\"; copy the shape and the `unlockedBy` habit of "
               "`" + D + "BuildCraftTransportData.java`), file name = result id, the second recipe of a result = `<id>_from_chipset`. "
               "Ingredients today: gears `BuildCraftItems.GOLD_GEAR`, `IRON_GEAR`, `DIAMOND_GEAR`; chipsets `BuildCraftSilicon."
               "REDSTONE_CHIPSET`, `REDSTONE_IRON_CHIPSET`, `REDSTONE_GOLDEN_CHIPSET`, `REDSTONE_DIAMOND_CHIPSET`; the diamond pipe "
               "`BuildCraftTransport.item(PipeKind.DIAMOND_TRANSPORT_PIPE)`; dyes as the stripes pipe recipe does (`Items.INK_SAC` "
               "for the 1.2.5 black dye, `Items.LAPIS_LAZULI` for the blue one, `Items.DYE.<colour>()` for red, green, purple, "
               "yellow, orange). P = the basic logistics pipe, B = the blank module. The debug recipes of the original are not "
               "recreated. Check every shape against the reference before writing it.")
LANES.append(dict(
    name="recipes", wave=3, kind="mechanical",
    context=("The 38 crafting recipes of the mod (22 in `core_LogisticsPipes.java`, 16 in `mod_LogisticsPipes.java`), as data. "
             "Waves 1 and 2 gave the pipe items (`LogisticsBlocks.item(kind)`) and the tools and modules (`LogisticsItems`). " + RECIPE_NOTE),
    refs=["core_LogisticsPipes.java", "mod_LogisticsPipes.java"],
    owns=[(D + "LogisticsItemsData.java", 0), (T + "LogisticsRecipesDataTest.java", 1)],
    may="—", pair="—",
    items=[
        dict(title="Recipes of the eight pipes", type="contract", files="LogisticsItemsData.Recipes, LogisticsRecipesDataTest.pipeRecipes",
             text=("10 recipes: `basic_logistics_pipe` x8 = rows `grg` / `GdG` / `grg` (g glass, r redstone torch, G gold gear, d "
                   "diamond transport pipe) and `basic_logistics_pipe_from_chipset` (G = golden chipset); `request_logistics_pipe` "
                   "= `gPg` (g gold gear) and `request_logistics_pipe_from_chipset` (g = golden chipset); "
                   "`provider_logistics_pipe` = glowstone dust above P; `crafting_logistics_pipe` = `dPd` (d glowstone dust); "
                   "`satellite_logistics_pipe` = `rPr` (r redstone); `supplier_logistics_pipe` = `lPl` (l lapis lazuli); "
                   "`builder_supplier_logistics_pipe` = `iPy` (i ink sac, y yellow dye); `liquid_supplier_logistics_pipe` = ` B ` / "
                   "`lPl` / ` B ` (B empty bucket, l lapis lazuli). New JUnit `LogisticsRecipesDataTest` over "
                   "`src/main/generated/data/good-old-times/recipe` (no game class): `pipeRecipes` compares, for each of the 10 "
                   "files, pattern, key and result (id and count) with a table in the test."),
             acc=acc(has(T + "LogisticsRecipesDataTest.java"), has(GEN + "data/good-old-times/recipe/basic_logistics_pipe_from_chipset.json"),
                     junit("com.goodoldtimes.logisticspipes.LogisticsRecipesDataTest"), DATAGEN)),
        dict(title="Recipes of the chassis and the tools", type="contract", files="LogisticsItemsData.Recipes, LogisticsRecipesDataTest.chassisAndToolRecipes",
             text=("11 recipes: `logistics_chassis_mk1` to `mk4` = eight of redstone / iron ingot / gold ingot / diamond around P, "
                   "and `logistics_chassis_mk1_from_chipset` to `mk4_from_chipset` = ` i ` / `iPi` with i = redstone chipset / "
                   "iron chipset / golden chipset / diamond chipset; `logistics_chassis_mk5` = `gig` / `iPi` / `gig` (i diamond "
                   "block, g gold block); `logistics_network_monitor` = `g g` / ` G ` / ` g ` (g gold ingot, G gold gear); "
                   "`logistics_remote_orderer` = `gg` / `gg` / `DD` (g glass, D diamond gear). Test method "
                   "`chassisAndToolRecipes`, same comparison."),
             acc=acc(grep("chassisAndToolRecipes", T + "LogisticsRecipesDataTest.java"), has(GEN + "data/good-old-times/recipe/logistics_chassis_mk4_from_chipset.json"),
                     junit("com.goodoldtimes.logisticspipes.LogisticsRecipesDataTest"), DATAGEN)),
        dict(title="Recipes of the modules", type="contract", files="LogisticsItemsData.Recipes, LogisticsRecipesDataTest.moduleRecipes, exactlyTheThirtyEightRecipes",
             text=("17 recipes: `logistics_module_blank` = `prp` / `prp` / `pgp` (p paper, r redstone, g gold nugget). Gear form "
                   "`CGC` / `rBr` / `CrC` (r redstone): item sink C green dye, G iron gear; passive supplier C red dye, G iron "
                   "gear; extractor C lapis lazuli, G iron gear; polymorphic item sink C orange dye, G iron gear; quick sort C "
                   "lapis lazuli, G diamond gear; provider C lapis lazuli, G gold gear; terminus `CGD` / `rBr` / `DrC` with C ink "
                   "sac, D purple dye, G iron gear. Chipset form `<id>_from_chipset` = ` G ` / `rBr` / `CrC` with the same C and "
                   "G = iron chipset (item sink, passive supplier, extractor, polymorphic item sink), diamond chipset (quick "
                   "sort), golden chipset (provider); terminus ` G ` / `rBr` / `CrD` with the iron chipset. "
                   "`logistics_module_extractor_mk2` = a gold gear above the extractor module, and `_from_chipset` = a golden "
                   "chipset above it. Test methods `moduleRecipes` and `exactlyTheThirtyEightRecipes` (the recipe files whose "
                   "name contains `logistics` are exactly the 38 of the three tables, as a closed list)."),
             acc=acc(grep("exactlyTheThirtyEightRecipes", T + "LogisticsRecipesDataTest.java"), has(GEN + "data/good-old-times/recipe/logistics_module_extractor_mk2_from_chipset.json"),
                     junit("com.goodoldtimes.logisticspipes.LogisticsRecipesDataTest"), DATAGEN)),
    ]))

LANES.append(dict(
    name="basic", wave=4, kind="structural",
    context=("The basic logistics pipe gets its behaviour (it is an item sink: 9 wanted items and a default-route switch), the "
             "pipes get their look (routed arms) and the two things a player sees without any screen of a pipe: the route display "
             "and the network monitor's statistics. Wave 3 gave `PipeLogic`, `PipeHost`, `PipeLogics`, `LogisticsClicks`, the "
             "counters; wave 2 `GhostContainer`, `GhostMenu`, `routedFaces()`, `found()` with paths, the pure `SinkRules` and its "
             "spec; wave 1 `ItemPipeRenderer.extraParts`, `PipeOverlayRenderer.Part`, the backgrounds and arm textures. The "
             "`ItemSinkMenu` written here is reused by lane chassis (wave 5) for three modules: keep its three variants."),
    refs=["buildcraft/krapht/pipes/PipeItemsBasicLogistics.java", "buildcraft/logisticspipes/modules/ModuleItemSink.java", "buildcraft/logisticspipes/modules/GuiItemSink.java",
          "buildcraft/logisticspipes/modules/GuiTerminus.java", "buildcraft/logisticspipes/modules/GuiPassiveSupplier.java", "buildcraft/krapht/gui/GuiRoutingStats.java",
          "buildcraft/krapht/routing/RouteLaser.java", "buildcraft/krapht/routing/IPaintPath.java", "buildcraft/krapht/logic/BaseRoutingLogic.java",
          "buildcraft/krapht/RoutedPipe.java", "krapht/gui/KraphtBaseGuiScreen.java"],
    owns=[(M + "BasicLogic.java", 1), (M + "ItemSinkMenu.java", 1), (M + "LogisticsDisplay.java", 1), (M + "LogisticsBlocks.java", 0),
          (C + "ItemSinkScreen.java", 1), (C + "LogisticsPipeRenderer.java", 1), (C + "LogisticsOverlayGeometry.java", 1), (C + "RouteDisplayClient.java", 1),
          (C + "RoutingStatsScreen.java", 1), (C + "LogisticsCoreClient.java", 0), (TC + "LogisticsOverlayGeometryTest.java", 1),
          (G + "LogisticsTransportGameTests.java", 0)],
    may="—", pair="—",
    items=[
        dict(title="The basic pipe as an item sink, and the sink menu", type="contract",
             files="BasicLogic, ItemSinkMenu (Variant, server, client), LogisticsBlocks.register (logic, menu type logistics_item_sink)",
             text=("`BasicLogic extends PipeLogic` for `basic_logistics_pipe`: a `GhostContainer(9, 1)` and `defaultRoute` "
                   "(false at first); `sinks` = `SinkRules.itemSink`; saved in the `logic` child as `items` and `defaultRoute`; "
                   "`wrenched` opens the menu. `ItemSinkMenu extends GhostMenu`, menu type `logistics_item_sink` "
                   "(`ExtendedMenuType`, opening data = `BlockPos` and an int module slot, -1 for the pipe itself, as "
                   "`BuildCraftBlueprints.java:56`): a `Variant` (WANTED limit 1 with the default-route switch; TERMINATED limit "
                   "1; KEPT limit 64) sent with the opening data; 9 ghost slots in a row at (8 + 18 n, 18), player inventory at "
                   "(8, 60); menu button 0 flips the default route (WANTED only); the flag is a synced value. The menu takes a "
                   "small holder interface (`GhostContainer items()`, `boolean defaultRoute()`, `void setDefaultRoute(boolean)`) "
                   "so that a module can supply it. Row `menu` in " + IDS + ". Gametests in `LogisticsTransportGameTests`: "
                   "`basicPipeTakesWhatItsFilterLists`, `defaultRouteTakesTheRest`, `filteredSinkBeatsADefaultRoute`, "
                   "`basicPipeSettingsSurviveSaveAndLoad`, `menuButtonFlipsTheDefaultRoute`."),
             acc=acc(has(M + "BasicLogic.java"), has(M + "ItemSinkMenu.java"), grep("filteredSinkBeatsADefaultRoute", G + "LogisticsTransportGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The sink screen", type="internal", files="ItemSinkScreen, LogisticsCoreClient.register",
             text=("`ItemSinkScreen` for `ItemSinkMenu`: 175 x 142, background `textures/gui/container/logistics_item_sink.png` "
                   "(pattern `" + BCC + "DiamondPipeScreen.java`; the image is 256 x 256); title by variant "
                   "(`container.good-old-times.logistics.item_sink.title`, `.terminus.title`, `.passive_supplier.title`); for "
                   "WANTED the label `.default_route` and a button showing `.yes` / `.no` that sends menu button 0; ghost counts "
                   "above 1 drawn from the synced counts. Positions of label and button as `GuiItemSink` places them. Registered "
                   "in `LogisticsCoreClient.register()` with `MenuScreens.register(LogisticsCoreClient.screens(), …)`."),
             acc=acc(has(C + "ItemSinkScreen.java"), grep("ItemSinkScreen", C + "LogisticsCoreClient.java"), COMPILE, DATAGEN)),
        dict(title="Routed arms drawn on the pipes", type="internal", files="LogisticsPipeRenderer.extraParts, LogisticsOverlayGeometry, LogisticsCoreClient.register",
             text=("`LogisticsPipeRenderer extends ItemPipeRenderer`, registered for `LogisticsBlocks.PIPE` "
                   "(`BlockEntityRenderers.register(LogisticsCoreClient.renderers(), …)`): `extraParts` returns, for each face in "
                   "`routedFaces()` whose arm is drawn (`CONNECTED`), one `PipeOverlayRenderer.Part` with the texture "
                   "`block/logistics_pipe_routed` (chassis: `block/logistics_chassis_routed`; never on the chassis' `TARGET` "
                   "face) and the box from `LogisticsOverlayGeometry.armShell(MjSide)`: the arm's box of "
                   "BuildCraft's pipe model (read `PipeRenderGeometry`; copy the numbers if the class is not visible from this package) grown by 1/512 of a block on the four sides around its axis, so that it covers the "
                   "model's not-routed arm without flicker. `LogisticsOverlayGeometry` is pure (no game class); JUnit "
                   "`LogisticsOverlayGeometryTest`: `shellCoversTheArmOnEveryFace` (six faces, bounds compared number by number), "
                   "`shellStopsAtTheBlockFace`, `shellDoesNotEnterTheCentre`."),
             acc=acc(has(TC + "LogisticsOverlayGeometryTest.java"), has(C + "LogisticsPipeRenderer.java"),
                     junit("com.goodoldtimes.client.logisticspipes.LogisticsOverlayGeometryTest"), DATAGEN)),
        dict(title="The route display", type="contract", files="LogisticsDisplay (RoutesPayload, toggle), RouteDisplayClient, LogisticsBlocks.register",
             text=("Sneak-click with an empty hand on a logistics pipe toggles, for that player, the display of the routes that "
                   "leave the pipe (the original spawned laser entities along them). `LogisticsDisplay.register()` (called from "
                   "`LogisticsBlocks.register()`): sets `LogisticsClicks.DISPLAY`; payload server -> client `logistics_routes` "
                   "(the pipe's position and a list of routes, each a list of block positions from `found()` paths and a flag "
                   "\"leads to the satellite\"; an empty list turns the display off); `show(ServerPlayer, pipe, Predicate)` is "
                   "public for lane craft (the crafting pipe's Show button displays only the route to its satellite). The "
                   "display ends when the pipe is clicked again, is removed, or the player leaves; it is recomputed when the "
                   "pipe's search result changes. Client: `RouteDisplayClient` keeps the routes per pipe position and the "
                   "pipe's renderer draws thin boxes from pipe centre to pipe centre (two colours: route, satellite route), "
                   "through `extraParts` or the renderer's own submit; the renderer must keep drawing while the pipe is off "
                   "screen (api.md: `BlockEntityRenderer`). Box arithmetic in `LogisticsOverlayGeometry.segment(from, to)` with "
                   "tests `segmentJoinsTwoCentres`, `segmentHasTheBeamThickness`. Gametests in `LogisticsTransportGameTests`: "
                   "`sneakClickSendsTheRoutesToThePlayer`, `secondSneakClickSendsAnEmptyList`."),
             acc=acc(has(M + "LogisticsDisplay.java"), has(C + "RouteDisplayClient.java"), grep("segmentJoinsTwoCentres", TC + "LogisticsOverlayGeometryTest.java"),
                     grep("sneakClickSendsTheRoutesToThePlayer", G + "LogisticsTransportGameTests.java"),
                     junit("com.goodoldtimes.client.logisticspipes.LogisticsOverlayGeometryTest"), GAMETEST)),
        dict(title="The network monitor's statistics screen", type="contract", files="LogisticsDisplay (StatsPayload), RoutingStatsScreen",
             text=("A click with the network monitor on a logistics pipe: the server (handler `LogisticsClicks.MONITOR`, set in "
                   "`LogisticsDisplay.register()`) sends payload `logistics_stats` with the pipe's name key, the six counters "
                   "(session and lifetime: sent, received, relayed) and the numbers of routers it reaches and of items queued "
                   "(the original's Inbound and Outbound lines: read `GuiRoutingStats` for what each shows). Client: "
                   "`RoutingStatsScreen extends Screen` (no menu; api.md: `Screen`, `GuiGraphicsExtractor`), a 170 x 200 panel "
                   "drawn with fills, texts by the lang keys `container.good-old-times.logistics.stats.*`, closed by Esc; it "
                   "shows the snapshot it was sent, never live values. Gametest `monitorClickSendsTheCounters`."),
             acc=acc(has(C + "RoutingStatsScreen.java"), grep("monitorClickSendsTheCounters", G + "LogisticsTransportGameTests.java"), COMPILE, GAMETEST)),
    ]))

LANES.append(dict(
    name="request", wave=4, kind="structural",
    context=("Requests enter the game: the provider pipe offers what the inventories beside it hold, the request pipe (and the "
             "remote orderer on any logistics pipe) lets a player ask the network for items. Wave 1 gave the pure `RequestRule`, "
             "`ProviderRule`, `ExtractionMode`, `CraftTemplate`, `OrderList`, `StatsHistory` (specs "
             "`docs/modpack/logistics-pipes-pedidos.md` and `logistics-pipes-telas.md`: read first); waves 2 and 3 `ItemKey`, "
             "`Inventories`, `GhostContainer`, `GhostMenu`, `PipeLogic`, `PipeHost`, `PipeLogics`, `LogisticsClicks`. Crafting "
             "pipes come in wave 5 (lane craft) and plug into the `Crafts` interface defined here. The order SCREEN is lane "
             "reqscreens (wave 5): here the payloads exist and are tested from the server side. `StockMenu` and `StockScreen` are "
             "reused by lanes supply and modules: keep the three variants."),
    refs=["buildcraft/krapht/LogisticsManager.java", "buildcraft/krapht/LogisticsRequest.java", "buildcraft/krapht/LogisticsOrderManager.java",
          "buildcraft/krapht/IProvideItems.java", "buildcraft/krapht/ICraftItems.java", "buildcraft/krapht/IRequestItems.java",
          "buildcraft/krapht/pipes/PipeItemsProviderLogistics.java", "buildcraft/krapht/logic/LogicProvider.java", "buildcraft/krapht/gui/GuiProviderPipe.java",
          "buildcraft/krapht/pipes/PipeItemsRequestLogistics.java", "buildcraft/krapht/gui/GuiOrderer.java", "buildcraft/krapht/gui/GuiSupplierPipe.java",
          "buildcraft/krapht/logic/BaseRoutingLogic.java", "krapht/InventoryUtil.java"],
    owns=[(M + "LogisticsRequesting.java", 0), (M + "RequestService.java", 1), (M + "ProviderLogic.java", 1), (M + "StockMenu.java", 1),
          (M + "RequestLogic.java", 1), (M + "OrderPayloads.java", 1), (C + "StockScreen.java", 1), (C + "LogisticsRequestingClient.java", 0),
          (G + "LogisticsRequestGameTests.java", 0)],
    may="`" + DOC + "logistics-pipes-pedidos.md` (edit: the section of saved keys, appended at the end)", pair="—",
    items=[
        dict(title="The request service", type="contract", files="RequestService (request, available, Provides, Crafts)",
             text=("Interfaces a `PipeLogic` may implement: `Provides` { `Map<ItemKey, Integer> available()` (net of what is "
                   "reserved); `void order(ItemKey item, int count, UUID destination)` } and `Crafts` { `@Nullable "
                   "CraftTemplate<ItemKey> template()`; `int extras(ItemKey item)`; `void orderCraft(ItemKey item, int count, UUID "
                   "destination)`; `void addExtras(ItemKey, int)` }. `RequestService.request(ServerLevel level, UUID requester, "
                   "ItemKey item, int count, @Nullable ServerPlayer player)` -> boolean: collects, over `net.byCost(requester)`, "
                   "the loaded and enabled pipes whose logic is a `Provides` or a `Crafts`, runs `RequestRule.request`, and on "
                   "success gives each promise to its pipe (`order` / `orderCraft`, destination = the requester or the crafter "
                   "or satellite the rule named) and the extras to their crafter; the player, when given, gets one system "
                   "message: `message.good-old-times.logistics.request_done`, or `.request_missing` with the list \"count name\" "
                   "joined by commas, or `.request_loop`. `RequestService.available(level, requester)` -> the items the providers "
                   "reachable from it hold (summed) and the set of items some reachable crafter makes. Nothing of a request in "
                   "progress is saved."),
             acc=acc(has(M + "RequestService.java"), grep("requestBringsTheItemsFromTheProvider", G + "LogisticsRequestGameTests.java"),
                     grep("missingItemsAreReportedAndNothingMoves", G + "LogisticsRequestGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The provider pipe and the stock menu", type="contract",
             files="ProviderLogic, StockMenu (Variant), LogisticsRequesting.register (logic, menu type logistics_provider)",
             text=("`ProviderLogic extends PipeLogic implements RequestService.Provides` for `provider_logistics_pipe`: filter "
                   "`GhostContainer(9, 1)`, `exclude` (false), `ExtractionMode` (NORMAL), a list of accepted orders (item, count, "
                   "destination; not saved); `available()` = `ProviderRule.available` summed over the inventories around the "
                   "pipe; every `ProviderRule.SEND_PERIOD` ticks, for the first order, one item from each adjacent inventory "
                   "that still holds it under the mode is sent with `host.send(stack, destination, ACTIVE)`; an order that "
                   "nothing can serve any more is dropped (read `PipeItemsProviderLogistics` for when the original gives up). "
                   "Saved in `logic`: `items`, `exclude`, `mode` (the enum name). The class takes the inventories from a supplier "
                   "function so that lane modules can reuse it on one pointed inventory. `StockMenu extends GhostMenu`, opening "
                   "data = `BlockPos`, int module slot (-1 = the pipe) and a `Variant` (PROVIDER: limit 1, buttons 0 = "
                   "include/exclude, 1 = next mode; SUPPLIER and LIQUID_SUPPLIER: limit 127, button 0 = partial requests): 3 x 3 "
                   "ghost slots at (72, 18), player inventory at (18, 97), two synced values (flag, mode ordinal); it takes a "
                   "small holder interface like `ItemSinkMenu`. Menu type `logistics_provider` registered here; row `menu` in "
                   + IDS + ". `wrenched` opens it."),
             acc=acc(has(M + "ProviderLogic.java"), has(M + "StockMenu.java"), grep("providerLeavesTheFirstStack", G + "LogisticsRequestGameTests.java"),
                     grep("providerSettingsSurviveSaveAndLoad", G + "LogisticsRequestGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The stock screen", type="internal", files="StockScreen, LogisticsRequestingClient.register",
             text=("`StockScreen` for `StockMenu`: 194 x 186, background `textures/gui/container/logistics_stock.png`; title by "
                   "variant (`…logistics.provider.title`, `.supplier.title`, `.liquid_supplier.title`); PROVIDER: the text "
                   "`.provider.include` or `.provider.exclude` with a `.switch` button (menu button 0), and `.provider.mode` "
                   "filled with the mode's name key (`.mode.normal`, `.mode.leave_first`, `.mode.leave_last`, "
                   "`.mode.leave_first_and_last`, `.mode.leave_one`) with a `.switch` button (menu button 1); SUPPLIER and "
                   "LIQUID_SUPPLIER: `.supplier.partial` filled with `.yes` / `.no` and a `.switch` button (menu button 0). "
                   "Positions as `GuiProviderPipe` and `GuiSupplierPipe` place them; ghost counts drawn from the synced counts. "
                   "Registered in `LogisticsRequestingClient.register()` for `logistics_provider` (lanes supply and modules "
                   "register it for their own menu types)."),
             acc=acc(has(C + "StockScreen.java"), grep("StockScreen", C + "LogisticsRequestingClient.java"), COMPILE, DATAGEN)),
        dict(title="The request pipe, the remote orderer and the order payloads", type="contract",
             files="RequestLogic, OrderPayloads (OpenOrder, ListRequest, ListReply, Order, HistoryRequest, HistoryReply), LogisticsRequesting.register",
             text=("`RequestLogic extends PipeLogic` for `request_logistics_pipe`: every `StatsHistory.PERIOD` ticks it samples "
                   "`RequestService.available` into a `StatsHistory<ItemKey>` (not saved); `wrenched` opens the order screen "
                   "with the history button. `LogisticsClicks.ORDERER` (set here): the remote orderer on ANY logistics pipe "
                   "opens the order screen without that button. Payloads (types registered in `LogisticsRequesting.register()`; "
                   "pattern `BuildCraftBlueprints.java` and `portalgun/PortalGunActions.java`): server -> client "
                   "`logistics_open_order` (pipe position, history flag); client -> server `logistics_order_list` (position) "
                   "answered by `logistics_order_reply` (entries: stack of count 1, available count, craftable flag); client -> "
                   "server `logistics_order` (position, stack, count): validated (the pipe is loaded and is a logistics pipe, "
                   "the player is within reach, the stack is not empty, the count is clamped to 1 .. 9999, an enricher bound "
                   "the owner may review) then `RequestService.request` with the pipe as requester and the player for the "
                   "message; client -> server `logistics_history` (position, stack) answered by `logistics_history_reply` (up to "
                   "20 counts, oldest first; only for a request pipe). The list is computed when asked, never cached per tick. "
                   "No client receiver is registered here (lane reqscreens)."),
             acc=acc(has(M + "RequestLogic.java"), has(M + "OrderPayloads.java"), grep("orderFromFarAwayIsIgnored", G + "LogisticsRequestGameTests.java"),
                     grep("listReplyCountsEveryProvider", G + "LogisticsRequestGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Gametests of requests and providers", type="internal", files="LogisticsRequestGameTests",
             text=("`requestBringsTheItemsFromTheProvider` (a chest with 20 iron behind a provider, a request pipe with a chest: "
                   "order 5 -> 5 arrive, 15 stay; set `maxTicks`), `missingItemsAreReportedAndNothingMoves`, "
                   "`twoProvidersShareAnOrder`, `nearestProviderIsUsedFirst`, `reservedItemsAreNotPromisedTwice`, "
                   "`providerLeavesTheFirstStack`, `providerLeavesOneItemPerStack`, `excludeFilterHidesTheItem`, "
                   "`includeFilterOffersOnlyTheItem`, `providerSettingsSurviveSaveAndLoad`, `providerSendsOneItemPerInventoryEverySixTicks`, "
                   "`orderFromFarAwayIsIgnored`, `orderCountIsClamped`, `listReplyCountsEveryProvider`, "
                   "`remoteOrdererOpensTheOrderScreenOnABasicPipe` (the open payload is sent), `historyHasOneSampleAfterTwelveHundredTicks`, "
                   "`stockMenuButtonsFlipTheSettings`. Append `## Dados salvos` to the doc with the provider's keys."),
             acc=acc(grep("reservedItemsAreNotPromisedTwice", G + "LogisticsRequestGameTests.java"), grep("stockMenuButtonsFlipTheSettings", G + "LogisticsRequestGameTests.java"),
                     "grep -q '^## Dados salvos' " + DOC + "logistics-pipes-pedidos.md", GAMETEST)),
    ]))

LANES.append(dict(
    name="reqscreens", wave=5, kind="structural",
    context=("The two screens without a menu: the order screen (request pipe and remote orderer) and the availability history. "
             "Wave 4 gave the payloads of `OrderPayloads` (server side complete) and wave 1 the pure `OrderList` and "
             "`StatsHistory` (spec `docs/modpack/logistics-pipes-telas.md`: read first). No file in `src/` extends `Screen` "
             "directly yet: api.md has `Screen`, `GuiEventListener` (wheel), `KeyEvent`, `MouseButtonEvent`, "
             "`GuiGraphicsExtractor`, `Gui.setScreen`. Every number shown comes from a reply payload; the screens compute "
             "nothing about the network."),
    refs=["buildcraft/krapht/gui/GuiOrderer.java", "buildcraft/logisticspipes/statistics/GuiStatistics.java", "krapht/gui/KraphtBaseGuiScreen.java",
          "krapht/gui/SmallGuiButton.java", "buildcraft/krapht/pipes/PipeItemsRequestLogistics.java"],
    owns=[(C + "OrderScreen.java", 1), (C + "OrderGeometry.java", 1), (C + "StatsScreen.java", 1), (C + "StatsGeometry.java", 1),
          (C + "LogisticsRequestingClient.java", 0), (TC + "OrderGeometryTest.java", 1), (TC + "StatsGeometryTest.java", 1)],
    may="—", pair="—",
    items=[
        dict(title="The order screen", type="internal", files="OrderScreen, OrderGeometry",
             text=("`OrderScreen extends Screen`: a 220 x 200 panel drawn with fills (the original draws its frame, no image), "
                   "centred; title `…logistics.order.title`; a grid of 10 x 7 cells of 20 pixels showing each entry's item with "
                   "`OrderList.countText` (craftable entries with no stock marked as the original marks them); a click selects "
                   "an entry; `…order.page` with the page and the page count, previous/next page buttons; `…order.amount` with "
                   "the amount and the buttons `--`, `-`, `+`, `++` (`OrderList.step` with -10, -1, +1, +10); the wheel changes "
                   "the amount, with shift it changes the page (the pack keeps both wheel inversions off); `…order.request` "
                   "sends `logistics_order` for the selected entry; `…order.refresh` asks the list again; the filter button "
                   "cycles `…order.filter.both` / `.craft` / `.supply`; `…order.history` only when the open payload said so; "
                   "the item's tooltip under the mouse. The original closes on any key: keep Esc and the inventory key only "
                   "(a decision of this plan: a typed key must not close a screen today), say so in the doc. All cell, button "
                   "and text positions come from the pure `OrderGeometry` (no game class): `cell(index)`, `cellAt(x, y)`, the "
                   "button boxes; JUnit `OrderGeometryTest`: `seventyCellsInTenColumns`, `cellAtFindsTheCellUnderThePoint`, "
                   "`pointBetweenTheGridAndTheButtonsIsNoCell`, `buttonsStayInsideThePanel`, "
                   "`longestPortugueseLabelsFitTheirButtons` (the widths of the pt_br labels of lane base at 6 pixels per "
                   "character against each button's width)."),
             acc=acc(has(TC + "OrderGeometryTest.java"), has(C + "OrderScreen.java"), junit("com.goodoldtimes.client.logisticspipes.OrderGeometryTest"), DATAGEN)),
        dict(title="The history screen", type="internal", files="StatsScreen, StatsGeometry",
             text=("`StatsScreen extends Screen`: a 250 x 200 panel; title `…logistics.history.title` filled with the item's "
                   "name; a line graph of the up-to-20 counts of the `logistics_history_reply`, oldest at the left; axis labels "
                   "`…history.start` and `…history.now`, the maximum at the top of the scale; Esc returns to the order screen. "
                   "Pure `StatsGeometry`: `points(List<Integer> counts, int width, int height)` -> the graph points (x spread "
                   "over the width for the number of samples there are; y scaled to the maximum, a maximum of 0 draws a flat "
                   "line at the bottom); JUnit `StatsGeometryTest`: `oneSampleIsOnePoint`, `twentySamplesSpanTheWidth`, "
                   "`maximumTouchesTheTop`, `allZeroIsFlatAtTheBottom`."),
             acc=acc(has(TC + "StatsGeometryTest.java"), has(C + "StatsScreen.java"), junit("com.goodoldtimes.client.logisticspipes.StatsGeometryTest"), DATAGEN)),
        dict(title="Client receivers of the order payloads", type="internal", files="LogisticsRequestingClient.register",
             text=("In `LogisticsRequestingClient.register()` (keep the `StockScreen` registration of wave 4): receivers for "
                   "`logistics_open_order` (opens `OrderScreen` for that position and asks the list), `logistics_order_reply` "
                   "(gives the entries to the open `OrderScreen`, sorted with `ItemKey.ORDER`; ignored when another screen is "
                   "open or the position differs) and `logistics_history_reply` (opens `StatsScreen` over the order screen). "
                   "Pattern: `" + BCC + "ArchitectScreen.java` (`ClientPlayNetworking`). The client run must still start: "
                   "the datagen check boots the client entry point."),
             acc=acc(grep("OrderScreen", C + "LogisticsRequestingClient.java"), grep("StatsScreen", C + "LogisticsRequestingClient.java"), COMPILE, DATAGEN)),
    ]))

LANES.append(dict(
    name="craft", wave=5, kind="structural",
    context=("The crafting pipe (offers what an adjacent automatic crafting table or machine makes, asks the network for the "
             "inputs) and the satellite pipe (a second delivery point for the last three inputs). Wave 4 gave "
             "`RequestService.Crafts` and `RequestService.request`; wave 1 the pure `CraftTemplate` and the crafting branch of "
             "`RequestRule`, and `RouterNet`'s satellite ids; wave 4 `LogisticsDisplay.show`. BuildCraft's table: "
             "`" + BC + "AutoWorkbenchBlockEntity.java` (`grid()` line 75, `preview()` line 80, `extractForPipe(Direction)` line "
             "110, the pull a wooden pipe does). Spec: `docs/modpack/logistics-pipes-pedidos.md` (sections Fabricação and "
             "Satélite: read first)."),
    refs=["buildcraft/krapht/pipes/PipeItemsCraftingLogistics.java", "buildcraft/krapht/logic/LogicCrafting.java", "buildcraft/krapht/gui/GuiCraftingPipe.java",
          "buildcraft/krapht/pipes/PipeItemsSatelliteLogistics.java", "buildcraft/krapht/logic/LogicSatellite.java", "buildcraft/krapht/gui/GuiSatellitePipe.java",
          "buildcraft/krapht/CraftingTemplate.java", "buildcraft/krapht/ICraftItems.java", "buildcraft/krapht/IRequireReliableTransport.java",
          "buildcraft/krapht/LogisticsOrderManager.java"],
    owns=[(M + "LogisticsCrafting.java", 0), (C + "LogisticsCraftingClient.java", 0), (M + "SatelliteLogic.java", 1), (M + "SatelliteMenu.java", 1),
          (C + "SatelliteScreen.java", 1), (M + "CraftingLogic.java", 1), (M + "CraftingPipeMenu.java", 1), (C + "CraftingPipeScreen.java", 1),
          (G + "LogisticsCraftGameTests.java", 0)],
    may="`" + DOC + "logistics-pipes-pedidos.md` (edit: the crafting and satellite keys appended to the saved-keys section)", pair="—",
    items=[
        dict(title="The satellite pipe with its menu and screen", type="contract",
             files="SatelliteLogic, SatelliteMenu, SatelliteScreen, LogisticsCrafting.register, LogisticsCraftingClient.register",
             text=("`SatelliteLogic extends PipeLogic` for `satellite_logistics_pipe`: `satelliteId` (0 = off; saved in `logic` as "
                   "`satelliteId`); on load and on change it claims the id in the net (`RouterNet.claim`; a saved id that is "
                   "taken becomes 0) and frees it when the pipe leaves; an item that arrives goes to the inventory beside it "
                   "like any delivery; items the original tracks as lost are asked again every 40 ticks (read "
                   "`PipeItemsSatelliteLogistics` and port only what its live code does). `SatelliteMenu` (menu type "
                   "`logistics_satellite`, opening data = position; no slots): one synced value (the id), buttons 0 = next free "
                   "id up, 1 = next free id down (`RouterNet.nextFree`). `SatelliteScreen`: 116 x 70, background "
                   "`textures/gui/container/logistics_satellite.png` (the image is 255 x 255: pass its real size to the blit), "
                   "label `…logistics.satellite.title`, the id, buttons `+` and `-`. Row `menu` in " + IDS + ". Gametests in "
                   "`LogisticsCraftGameTests`: `satelliteIdIsUniqueInTheNetwork`, `plusSkipsAnIdInUse`, "
                   "`minusFromOneTurnsItOff`, `satelliteIdSurvivesSaveAndLoad`, `brokenSatelliteFreesItsId`."),
             acc=acc(has(M + "SatelliteLogic.java"), has(C + "SatelliteScreen.java"), grep("plusSkipsAnIdInUse", G + "LogisticsCraftGameTests.java"), COMPILE, GAMETEST, DATAGEN)),
        dict(title="The crafting pipe and its menu", type="contract", files="CraftingLogic, CraftingPipeMenu, LogisticsCrafting.register",
             text=("`CraftingLogic extends PipeLogic implements RequestService.Crafts` for `crafting_logistics_pipe`: a template "
                   "`GhostContainer(10, 127)` (slots 0 to 8 inputs, 9 the result), `satelliteId` (0 = none), craft orders "
                   "(item, count, destination; not saved) and extras; `template()` = a `CraftTemplate` from the ghosts with "
                   "the router of `net.satellite(id)` when that satellite is reachable. Every 6th tick while there are orders "
                   "or extras to send (read `PipeItemsCraftingLogistics` for the exact cadence and for what counts as a failed "
                   "order): with no inventory beside the pipe the order fails; from an automatic crafting table it takes one "
                   "craft with `extractForPipe`; from any other inventory one item of the result's kind; each item taken goes "
                   "to the first order's destination (`host.send`, ACTIVE), or, with no order left, leaves unrouted at ten "
                   "normal speeds. `CraftingPipeMenu extends GhostMenu` (menu type `logistics_crafting`, opening data = "
                   "position): inputs at (18 + 18 n, 18), result at (90, 64), player inventory as `GuiCraftingPipe`; synced "
                   "value = the satellite id; buttons 0 = next reachable satellite id, 1 = previous (0 = off at both ends), 2 "
                   "= Import (copies the grid of an adjacent automatic crafting table through `grid()`, compacted with "
                   "`CraftTemplate.compact`, result = `preview()`; no table: nothing changes), 3 = Show "
                   "(`LogisticsDisplay.show` of the route to the satellite). Saved in `logic`: `template`, `satelliteId`. Row "
                   "`menu` in " + IDS + "."),
             acc=acc(has(M + "CraftingLogic.java"), has(M + "CraftingPipeMenu.java"), grep("importCopiesTheTableGridCompacted", G + "LogisticsCraftGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The crafting pipe screen", type="internal", files="CraftingPipeScreen, LogisticsCraftingClient.register",
             text=("`CraftingPipeScreen`: 195 x 187, background `textures/gui/container/logistics_crafting.png`; labels "
                   "`…logistics.crafting.inputs`, `.output`, `.inventory`; `.crafting.satellite` filled with the id or with "
                   "`.crafting.off`; buttons `>` and `<` (menu buttons 0 and 1), `.crafting.show` (3), `.crafting.import` (2), "
                   "placed as `GuiCraftingPipe` places them; ghost counts above a stack's maximum drawn from the synced counts. "
                   "Both screens of this lane are registered in `LogisticsCraftingClient.register()`."),
             acc=acc(has(C + "CraftingPipeScreen.java"), grep("CraftingPipeScreen", C + "LogisticsCraftingClient.java"), grep("SatelliteScreen", C + "LogisticsCraftingClient.java"), COMPILE, DATAGEN)),
        dict(title="Gametests of crafting", type="internal", files="LogisticsCraftGameTests",
             text=("`importCopiesTheTableGridCompacted`, `importWithoutATableChangesNothing`, `requestOfACraftedItemSendsTheInputsToTheCrafter` "
                   "(provider with planks, crafting pipe on an automatic crafting table set for sticks, request pipe: order 4 "
                   "sticks -> 2 planks reach the table's side and 4 sticks reach the requester; set `maxTicks`), "
                   "`lastThreeInputsGoToTheSatellite`, `withoutAReachableSatelliteAllInputsGoToTheCrafter`, "
                   "`extraResultsServeTheNextRequest`, `craftingPipeTakesResultsFromAPlainChest`, "
                   "`resultsWithoutAnOrderLeaveUnrouted`, `templateAndSatelliteSurviveSaveAndLoad`, "
                   "`satelliteButtonsStepThroughReachableIds`, `aRecipeNeedingItselfIsRefusedWithTheLoopMessage`. Append the "
                   "crafting and satellite keys to `## Dados salvos` of the doc."),
             acc=acc(grep("requestOfACraftedItemSendsTheInputsToTheCrafter", G + "LogisticsCraftGameTests.java"), grep("lastThreeInputsGoToTheSatellite", G + "LogisticsCraftGameTests.java"),
                     grep("templateAndSatelliteSurviveSaveAndLoad", G + "LogisticsCraftGameTests.java"), GAMETEST)),
    ]))

LANES.append(dict(
    name="supply", wave=5, kind="structural",
    context=("The three pipes that keep something stocked by asking the network on their own, and the two gate statements of the "
             "mod. Wave 4 gave `RequestService.request`, `StockMenu` and `StockScreen` (variants SUPPLIER and LIQUID_SUPPLIER); "
             "wave 1 the pure `SupplierRule` (spec `docs/modpack/logistics-pipes-telas.md`, section Fornecedor: read first), "
             "BuildCraft's `GateStatements.registerPipeProvider`, `registerPipeTrigger`, `Statements.trigger`/`action`, the "
             "`arrived` hook (forwarded as `PipeLogic.takes`) and the gate icons; wave 3 the disabled state "
             "(`LogisticsPipeBlockEntity.DISABLE_ACTION_ID`). BuildCraft: `" + BC + "BuilderBlockEntity.java:170` "
             "(`neededItems()`), `" + BC + "EngineBlockEntity.java:113` (`kind()`, the redstone engine is never supplied), tanks "
             "through `FluidStorage.SIDED`; another mod's statements: `" + BC + "Ic2GateStatements.java`."),
    refs=["buildcraft/krapht/pipes/PipeItemsSupplierLogistics.java", "buildcraft/krapht/logic/LogicSupplier.java", "buildcraft/krapht/gui/GuiSupplierPipe.java",
          "buildcraft/krapht/pipes/PipeItemsBuilderSupplierLogistics.java", "buildcraft/krapht/logic/LogicBuilderSupplier.java",
          "buildcraft/krapht/pipes/PipeItemsLiquidSupplier.java", "buildcraft/krapht/logic/LogicLiquidSupplier.java", "buildcraft/krapht/gui/GuiLiquidSupplierPipe.java",
          "buildcraft/krapht/TriggerSupplierFailed.java", "buildcraft/krapht/ActionDisableLogistics.java", "buildcraft/krapht/LogisticsTriggerProvider.java",
          "buildcraft/krapht/IRequireReliableTransport.java"],
    owns=[(M + "LogisticsSupplying.java", 0), (C + "LogisticsSupplyingClient.java", 0), (M + "SupplierLogic.java", 1), (M + "BuilderSupplierLogic.java", 1),
          (M + "LiquidSupplierLogic.java", 1), (M + "LogisticsGates.java", 0), (G + "LogisticsSupplyGameTests.java", 0)],
    may="`" + DOC + "logistics-pipes-telas.md` (edit: a section of saved keys appended at the end)", pair="—",
    items=[
        dict(title="The supplier pipe", type="contract", files="SupplierLogic, LogisticsSupplying.register (logic, menu type logistics_supplier), LogisticsSupplyingClient.register",
             text=("`SupplierLogic extends PipeLogic` for `supplier_logistics_pipe`: `GhostContainer(9, 127)` (what to keep "
                   "stocked), `partial` (false), what was requested and has not arrived (per item; not saved), `failed`. Every "
                   "`SupplierRule.PERIOD` ticks (the count restarts when an item arrives), not while a player has its menu "
                   "open and not while disabled: for each inventory beside the pipe that is not a pipe and not a redstone "
                   "engine, for each listed item, `SupplierRule.needed(wanted, have, onTheWay)`; a positive need is requested "
                   "with `RequestService.request` (no player: no chat line) following `SupplierRule.attempts`; `failed` is true "
                   "after a round in which some request failed and false after a round with none. `arrived` lowers the "
                   "on-the-way count. Menu type `logistics_supplier` (a `StockMenu`, variant SUPPLIER, button 0 = partial); "
                   "`StockScreen` registered for it in `LogisticsSupplyingClient.register()`. Saved in `logic`: `items`, "
                   "`partial`. Row `menu` in " + IDS + "."),
             acc=acc(has(M + "SupplierLogic.java"), grep("supplierKeepsTheChestStocked", G + "LogisticsSupplyGameTests.java"),
                     grep("partialRequestTakesWhatThereIs", G + "LogisticsSupplyGameTests.java"), COMPILE, GAMETEST, DATAGEN)),
        dict(title="The builder supplier pipe", type="contract", files="BuilderSupplierLogic, LogisticsSupplying.register",
             text=("`BuilderSupplierLogic extends PipeLogic` for `builder_supplier_logistics_pipe`: no screen, no partial "
                   "requests; every `SupplierRule.PERIOD` ticks, for each `BuilderBlockEntity` beside the pipe, what "
                   "`neededItems()` lists minus what the builder's inventory already holds minus what is on the way is "
                   "requested (read `LogicBuilderSupplier` for how the original counts the builder's stock); nothing is saved. "
                   "Its failed flag is not offered to gates (the original's trigger lists only the plain supplier)."),
             acc=acc(has(M + "BuilderSupplierLogic.java"), grep("builderGetsTheBlocksItsBlueprintNeeds", G + "LogisticsSupplyGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The liquid supplier pipe", type="contract", files="LiquidSupplierLogic, LogisticsSupplying.register (menu type logistics_liquid_supplier), LogisticsSupplyingClient.register",
             text=("`LiquidSupplierLogic extends PipeLogic` for `liquid_supplier_logistics_pipe`: `GhostContainer(9, 127)` of "
                   "FILLED containers (a ghost is accepted only when `FluidStorage.ITEM` finds a fluid in that item), "
                   "`partial`. Every `SupplierRule.PERIOD` ticks: per listed container, the fluid and amount it holds; in the "
                   "`FluidStorage.SIDED` tanks beside the pipe, how much of that fluid there is; "
                   "`SupplierRule.containers(count x amount, have, amount, onTheWay)` filled containers are requested. "
                   "`takes(item, face)` (the hook before insertion): when the stack is a filled container and the tank on that "
                   "face accepts the WHOLE content of one (simulate first), each container of the stack that fits is emptied "
                   "into the tank and its empty container (what the item's fluid storage leaves behind, e.g. a bucket) is sent "
                   "back into the network from this pipe with no destination (source set, so the first sink that wants it "
                   "gets it); what does not fit continues as a normal item; returns true when it handled the stack. Menu type "
                   "`logistics_liquid_supplier` (`StockMenu`, variant LIQUID_SUPPLIER); `StockScreen` registered for it. Saved "
                   "in `logic`: `items`, `partial`. Row `menu` in " + IDS + "."),
             acc=acc(has(M + "LiquidSupplierLogic.java"), grep("waterBucketIsEmptiedIntoTheTankAndTheBucketLeaves", G + "LogisticsSupplyGameTests.java"), COMPILE, GAMETEST, DATAGEN)),
        dict(title="The gate trigger and the gate action", type="contract", files="LogisticsGates (SUPPLIER_FAILED, DISABLE_PIPE, register)",
             text=("`LogisticsGates.SUPPLIER_FAILED = Statements.trigger(\"logistics_supplier_failed\", false)` and `DISABLE_PIPE = "
                   "Statements.action(LogisticsPipeBlockEntity.DISABLE_ACTION_ID)` (`logistics_disable_pipe`). `register()`: "
                   "`GateStatements.registerPipeTrigger(SUPPLIER_FAILED, …)` true while the pipe's logic is a `SupplierLogic` "
                   "whose `failed` is set; a `GateStatements.PipeProvider` that offers the trigger only on "
                   "`supplier_logistics_pipe` and the action on every logistics pipe. The action's effect already exists (the "
                   "pipe's `gateActions`). Icons `textures/gui/gate/trigger_logistics_supplier_failed.png` and "
                   "`action_logistics_disable_pipe.png` and the two lang keys exist (wave 1). If BuildCraft keeps a closed list "
                   "of statement ids in a test or doc (`grep -rn 'engine_red' src/test docs/modpack`), add the two there and "
                   "say so in the commit."),
             acc=acc(grep("SUPPLIER_FAILED", M + "LogisticsGates.java"), grep("gateOnASupplierOffersTheFailedTrigger", G + "LogisticsSupplyGameTests.java"),
                     grep("disableActionStopsThePipeFromSinking", G + "LogisticsSupplyGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Gametests of the suppliers and the gates", type="internal", files="LogisticsSupplyGameTests",
             text=("`supplierKeepsTheChestStocked` (wants 10 of an item, chest holds 4, a provider has 64: 6 arrive, then no "
                   "more; set `maxTicks`), `supplierCountsWhatIsOnTheWay`, `withoutPartialNothingComesWhenStockIsShort`, "
                   "`partialRequestTakesWhatThereIs`, `redstoneEngineIsNeverSupplied`, `supplierSettingsSurviveSaveAndLoad`, "
                   "`builderGetsTheBlocksItsBlueprintNeeds`, `waterBucketIsEmptiedIntoTheTankAndTheBucketLeaves`, "
                   "`fullTankLeavesTheBucketFilled`, `liquidSupplierRefusesAnEmptyBucketAsGhost`, "
                   "`gateOnASupplierOffersTheFailedTrigger`, `gateOnABasicPipeOffersNoFailedTrigger`, "
                   "`failedTriggerFollowsTheLastRound`, `disableActionStopsThePipeFromSinking`, "
                   "`removingTheGateEnablesThePipeAgain`. Append `## Dados salvos` (the three pipes' keys) to "
                   "`docs/modpack/logistics-pipes-telas.md`."),
             acc=acc(grep("redstoneEngineIsNeverSupplied", G + "LogisticsSupplyGameTests.java"), grep("removingTheGateEnablesThePipeAgain", G + "LogisticsSupplyGameTests.java"),
                     "grep -q '^## Dados salvos' " + DOC + "logistics-pipes-telas.md", GAMETEST)),
    ]))

LANES.append(dict(
    name="chassis", wave=5, kind="structural",
    context=("The five chassis: a pipe that points at one inventory and acts on it through the modules put in its slots; and the "
             "four modules that only accept items. Wave 2 gave the pure `ChassisRule` and `SinkRules` (spec "
             "`docs/modpack/logistics-pipes-chassis.md`: read first), the module items (`LogisticsItems.module`, "
             "`moduleKind`), the `TARGET` property on the chassis blocks and their target-arm model; wave 4 `ItemSinkMenu` and "
             "`ItemSinkScreen` with the variants WANTED, TERMINATED, KEPT and the module-slot opening data; wave 3 `PipeLogic`, "
             "`PipeHost.target()`. The three acting modules (extractor, quick sort, provider) are lane modules (wave 6) and "
             "plug into `PipeModule` and `Modules.register` defined here. Ported block: the original keeps the pointed face in "
             "the block's metadata (0 to 5) and picks it on the tick after placement; here it is the `TARGET` block-state "
             "property of `GenericPipeBlock` (as wooden and iron pipes)."),
    refs=["buildcraft/krapht/pipes/PipeLogisticsChassi.java", "buildcraft/krapht/pipes/PipeLogisticsChassiMk1.java", "buildcraft/krapht/pipes/PipeLogisticsChassiMk5.java",
          "buildcraft/logisticspipes/ChassiModule.java", "buildcraft/logisticspipes/ChassiTransportLayer.java", "buildcraft/krapht/gui/GuiChassiPipe.java",
          "buildcraft/logisticspipes/modules/ILogisticsModule.java", "buildcraft/logisticspipes/modules/ModuleItemSink.java",
          "buildcraft/logisticspipes/modules/ModuleTerminus.java", "buildcraft/logisticspipes/modules/ModulePolymorphicItemSink.java",
          "buildcraft/logisticspipes/modules/ModulePassiveSupplier.java", "buildcraft/logisticspipes/ItemModule.java", "buildcraft/logisticspipes/IInventoryProvider.java"],
    owns=[(M + "LogisticsChassis.java", 0), (C + "LogisticsChassisClient.java", 0), (M + "ChassisLogic.java", 1), (M + "PipeModule.java", 1),
          (M + "Modules.java", 1), (M + "ChassisMenu.java", 1), (C + "ChassisScreen.java", 1), (M + "SinkModules.java", 1), (G + "LogisticsChassisGameTests.java", 0)],
    may="`" + DOC + "logistics-pipes-chassis.md` (edit: the saved-keys section filled)", pair="—",
    items=[
        dict(title="The chassis logic and the module contract", type="contract", files="ChassisLogic, PipeModule, Modules.register, LogisticsChassis.register",
             text=("`PipeModule` (abstract, one instance per filled slot, built with a `Context`: the `PipeHost`, the slot "
                   "index, and `pointed()` = the storage of the inventory the chassis points at, or null): `void tick()`, "
                   "`@Nullable SinkReply sinks(ItemKey item)`, `void save(ValueOutput)` / `void load(ValueInput)`, `boolean "
                   "open(ServerPlayer player)` (false = no screen). `Modules.register(ModuleKind, Function<Context, PipeModule>)`; "
                   "a kind without one (BLANK always) is an inert module. `ChassisLogic extends PipeLogic` for the five chassis "
                   "(`kind.moduleSlots()` slots): a real inventory of module items, one per slot, only module items accepted; "
                   "a module object is created when its item enters a slot and thrown away when it leaves; `tick` ticks the "
                   "modules in slot order; `sinks` = `ChassisRule.sink` with the room of the pointed inventory "
                   "(`Inventories.room`); `stillWants` and the split of a stack larger than the room as "
                   "`ChassisTransportLayer` (the part that fits is delivered, the rest is routed again); an arriving item is "
                   "delivered to the POINTED face only; if a module is a `RequestService.Provides`, the chassis is one too "
                   "(first such module). Orientation: the `TARGET` state; when it has none or `ChassisRule.valid` says it "
                   "stopped being usable (checked on the first tick and on a neighbour change), `ChassisRule.nextOrientation`; "
                   "sneak + wrench = next orientation; wrench = the chassis menu. Saved in `logic`: `modules` (the item per "
                   "slot) and `slot<i>` (each module's own data). `drops()` = the module items."),
             acc=acc(has(M + "ChassisLogic.java"), has(M + "PipeModule.java"), grep("chassisPointsAtTheOnlyInventory", G + "LogisticsChassisGameTests.java"),
                     grep("brokenChassisDropsItsModules", G + "LogisticsChassisGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The chassis menu and screen", type="contract", files="ChassisMenu, ChassisScreen, LogisticsChassis.register (menu type logistics_chassis), LogisticsChassisClient.register",
             text=("`ChassisMenu` (menu type `logistics_chassis`, opening data = position and the slot count): module slots at "
                   "(19, 9 + 20 i), limit 1, accepting only module items; player inventory as `GuiChassiPipe` places it for "
                   "each size; shift-click moves a module item into the first free slot and back; menu button i = open the "
                   "screen of the module in slot i (the server calls `PipeModule.open`; nothing for a module without one). "
                   "`ChassisScreen`: 194 x 186 (Mk5: 194 x 256), background `textures/gui/container/logistics_chassis_mk<n>.png` "
                   "by slot count; beside each slot a 10 x 10 button `!` at (5, 12 + 20 i), shown only when the slot's module "
                   "has a screen (`ModuleKind.hasScreen`), and the module's item name at (40, 14 + 20 i). Registered in "
                   "`LogisticsChassisClient.register()`. Row `menu` in " + IDS + ". Gametests: `chassisSlotTakesOnlyModules`, "
                   "`chassisSlotHoldsOneModule`, `menuButtonOpensTheModuleMenu`."),
             acc=acc(has(M + "ChassisMenu.java"), has(C + "ChassisScreen.java"), grep("chassisSlotTakesOnlyModules", G + "LogisticsChassisGameTests.java"), COMPILE, GAMETEST, DATAGEN)),
        dict(title="The four sink modules", type="contract", files="SinkModules (ItemSink, Terminus, Polymorphic, PassiveSupplier), LogisticsChassis.register",
             text=("In `SinkModules`, four `PipeModule`s registered with `Modules.register`: ITEM_SINK (`GhostContainer(9, 1)` + "
                   "default route; `SinkRules.itemSink`; opens `ItemSinkMenu` variant WANTED with its slot index), TERMINUS "
                   "(`GhostContainer(9, 1)`; `SinkRules.terminus`; variant TERMINATED), POLYMORPHIC_ITEM_SINK (no data, no "
                   "screen; `SinkRules.polymorphic` over the keys in the pointed inventory), PASSIVE_SUPPLIER "
                   "(`GhostContainer(9, 64)`; `SinkRules.passiveSupplier` with the counts of the pointed inventory; variant "
                   "KEPT). Each saves `items` (and `defaultRoute`) in its `slot<i>` child. The menu reaches a module through "
                   "the opening data's slot index; a module that left its slot closes the menu (`stillValid`)."),
             acc=acc(has(M + "SinkModules.java"), grep("terminusBeatsADefaultRouteAndLosesToAnItemSink", G + "LogisticsChassisGameTests.java"),
                     grep("passiveSupplierStopsAtItsCount", G + "LogisticsChassisGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Gametests of the chassis", type="internal", files="LogisticsChassisGameTests",
             text=("`chassisPointsAtTheOnlyInventory`, `sneakWrenchTurnsToTheNextInventory`, `chassisNeverPointsAtARoutedArm`, "
                   "`removedInventoryMakesTheChassisTurn`, `brokenChassisDropsItsModules`, `modulesAndTheirDataSurviveSaveAndLoad`, "
                   "`itemSinkModuleDeliversToThePointedChestOnly` (a second chest on another face stays empty), "
                   "`fullChestSinksNothing`, `stackLargerThanTheRoomIsSplit`, `firstModuleThatAnswersWins`, "
                   "`terminusBeatsADefaultRouteAndLosesToAnItemSink`, `polymorphicSinkTakesWhatTheChestAlreadyHolds`, "
                   "`passiveSupplierStopsAtItsCount`, `mkFiveHoldsEightModules`, `blankModuleDoesNothing`. Fill `## Dados "
                   "salvos` of `docs/modpack/logistics-pipes-chassis.md`."),
             acc=acc(grep("stackLargerThanTheRoomIsSplit", G + "LogisticsChassisGameTests.java"), grep("modulesAndTheirDataSurviveSaveAndLoad", G + "LogisticsChassisGameTests.java"),
                     grep("mkFiveHoldsEightModules", G + "LogisticsChassisGameTests.java"), "grep -q 'slot<i>' " + DOC + "logistics-pipes-chassis.md", GAMETEST)),
    ]))

LANES.append(dict(
    name="modules", wave=6, kind="structural",
    context=("The three modules that act on the chassis' inventory: the extractor (and its Mk2), the quick sort and the provider. "
             "Wave 5 gave `PipeModule`, its `Context` (`pointed()`, the host, the slot) and `Modules.register`, the chassis menu "
             "that opens a module's screen, and the rule that a chassis is a provider when one of its modules is; wave 4 "
             "`ProviderLogic` (built over a supplier of inventories), `StockMenu`/`StockScreen` (variant PROVIDER, module-slot "
             "opening data); wave 2 the pure `ExtractorRule`, `SneakySide`, `QuickSortRule` (spec "
             "`docs/modpack/logistics-pipes-chassis.md`: read first) and `Inventories.at` for another face of the inventory."),
    refs=["buildcraft/logisticspipes/modules/ModuleExtractor.java", "buildcraft/logisticspipes/modules/ModuleExtractorMk2.java", "buildcraft/logisticspipes/modules/GuiExtractor.java",
          "buildcraft/logisticspipes/modules/SneakyOrientation.java", "buildcraft/logisticspipes/modules/ModuleQuickSort.java",
          "buildcraft/logisticspipes/modules/ModuleProvider.java", "buildcraft/logisticspipes/modules/GuiProvider.java",
          "buildcraft/logisticspipes/modules/ILegacyActiveModule.java", "buildcraft/logisticspipes/modules/ISendRoutedItem.java",
          "buildcraft/logisticspipes/SidedInventoryAdapter.java"],
    owns=[(M + "LogisticsChassis.java", 0), (C + "LogisticsChassisClient.java", 0), (M + "ExtractorModule.java", 1), (M + "ExtractorMenu.java", 1),
          (C + "ExtractorScreen.java", 1), (M + "QuickSortModule.java", 1), (M + "ProviderModule.java", 1), (G + "LogisticsModuleGameTests.java", 0)],
    may="`" + DOC + "logistics-pipes-chassis.md` (edit: the three modules' keys appended to the saved-keys section)", pair="—",
    items=[
        dict(title="The extractor modules with their menu and screen", type="contract",
             files="ExtractorModule, ExtractorMenu, ExtractorScreen, LogisticsChassis.register (menu type logistics_extractor), LogisticsChassisClient.register",
             text=("`ExtractorModule` for EXTRACTOR (every `ExtractorRule.PERIOD` ticks) and EXTRACTOR_MK2 (`PERIOD_MK2`): "
                   "`SneakySide side` (DEFAULT; saved as `side`, the enum name); on its tick it reads the pointed inventory "
                   "through the face `side.face(pointed)` (`Inventories.at`), `ExtractorRule.pick` with `host.hasDestination(key, "
                   "true, true)`, takes ONE item from that slot and sends it with no fixed destination from the chassis (the "
                   "network assigns the sink; source = the chassis so it does not come straight back). `ExtractorMenu` (menu "
                   "type `logistics_extractor`, opening data = position and slot; no slots but the player inventory if the "
                   "original shows it): one synced value (the side), menu buttons 0 to 3 pick DEFAULT, TOP, SIDE, BOTTOM. "
                   "`ExtractorScreen`: 160 x 200, background `textures/gui/container/logistics_extractor.png` (255 x 255: pass "
                   "the real size to the blit), title `…logistics.extractor.title`, four rows with a mark button (the chosen "
                   "one marked) and the labels `.extractor.default`, `.top`, `.side`, `.bottom`, placed as `GuiExtractor`. "
                   "Row `menu` in " + IDS + "."),
             acc=acc(has(M + "ExtractorModule.java"), has(C + "ExtractorScreen.java"), grep("extractorTakesOneItemEveryHundredTicks", G + "LogisticsModuleGameTests.java"),
                     COMPILE, GAMETEST, DATAGEN)),
        dict(title="The quick sort module", type="contract", files="QuickSortModule, LogisticsChassis.register",
             text=("`QuickSortModule` for QUICK_SORT: no data, no screen; a countdown from `QuickSortRule.nextDelay`; on its "
                   "tick `QuickSortRule.pick` over the pointed inventory with `host.hasDestination(key, false, true)`; the "
                   "whole stack of that slot is taken and sent into the network from the chassis."),
             acc=acc(has(M + "QuickSortModule.java"), grep("quickSortIgnoresASmallInventory", G + "LogisticsModuleGameTests.java"),
                     grep("quickSortSendsAWholeStackToItsSink", G + "LogisticsModuleGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The provider module", type="contract", files="ProviderModule, LogisticsChassis.register, LogisticsChassisClient.register",
             text=("`ProviderModule` for PROVIDER: a `PipeModule` that is a `RequestService.Provides` by holding a `ProviderLogic` "
                   "core over the ONE pointed inventory (filter, include/exclude, extraction mode, orders, the 6-tick sending "
                   "cadence counted in the module's own ticks, one item per action as `ModuleProvider`); saved in its `slot<i>` "
                   "child with the provider's keys; opens `StockMenu` variant PROVIDER with its slot index under the existing "
                   "menu type `logistics_provider` (the stock screen is already registered for it). A chassis with this module "
                   "appears in the order list and serves requests."),
             acc=acc(has(M + "ProviderModule.java"), grep("chassisWithAProviderModuleServesARequest", G + "LogisticsModuleGameTests.java"), COMPILE, GAMETEST)),
        dict(title="Gametests of the acting modules", type="internal", files="LogisticsModuleGameTests",
             text=("`extractorTakesOneItemEveryHundredTicks` and `extractorMkTwoTakesOneEveryTwentyTicks` (as a difference "
                   "between two readings over a window; set `maxTicks`), `extractorWaitsWhileNothingWantsTheItem`, "
                   "`extractorNeverSendsToItsOwnChassis`, `extractorTopSideTakesThroughTheTopFace` (a furnace: the top face "
                   "gives the input slot's view, the touching face another), `extractorSideSurvivesSaveAndLoad`, "
                   "`extractorMenuButtonsPickTheSide`, `quickSortIgnoresASmallInventory` (a hopper), "
                   "`quickSortSendsAWholeStackToItsSink`, `quickSortIgnoresADefaultRouteOnly`, "
                   "`chassisWithAProviderModuleServesARequest`, `providerModuleOffersOnlyThePointedChest`, "
                   "`providerModuleSettingsSurviveSaveAndLoad`. Append the three modules' keys to `## Dados salvos` of "
                   "`docs/modpack/logistics-pipes-chassis.md`."),
             acc=acc(grep("extractorTopSideTakesThroughTheTopFace", G + "LogisticsModuleGameTests.java"), grep("providerModuleOffersOnlyThePointedChest", G + "LogisticsModuleGameTests.java"),
                     grep("quickSortIgnoresADefaultRouteOnly", G + "LogisticsModuleGameTests.java"), GAMETEST)),
    ]))
