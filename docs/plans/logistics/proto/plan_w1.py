"""Wave 1 of the logistics plan: stubs, assets, BuildCraft openings and the pure rules."""
from plan_common import *

PIPES = [
    ("basic_logistics_pipe", "Basic Logistics Pipe", "Cano Logístico Básico", "logisticspipe.png"),
    ("request_logistics_pipe", "Request Logistics Pipe", "Cano Logístico de Pedido", "logisticspiperequester.png"),
    ("provider_logistics_pipe", "Provider Logistics Pipe", "Cano Logístico Provedor", "logisticspipeprovider.png"),
    ("crafting_logistics_pipe", "Crafting Logistics Pipe", "Cano Logístico de Fabricação", "logisticspipecrafter.png"),
    ("satellite_logistics_pipe", "Satellite Logistics Pipe", "Cano Logístico Satélite", "logisticspipesatellite.png"),
    ("supplier_logistics_pipe", "Supplier Logistics Pipe", "Cano Logístico Fornecedor", "logisticspipesupplier.png"),
    ("builder_supplier_logistics_pipe", "Builder Supplier Logistics Pipe", "Cano Logístico Fornecedor de Construtor", "logisticspipebuildersupplier.png"),
    ("liquid_supplier_logistics_pipe", "Liquid Supplier Logistics Pipe", "Cano Logístico Fornecedor de Líquido", "logisticspipeliquidsupplier.png"),
    ("logistics_chassis_mk1", "Logistics Chassis Mk1", "Chassi Logístico Mk1", "logisticspipechassi1.png"),
    ("logistics_chassis_mk2", "Logistics Chassis Mk2", "Chassi Logístico Mk2", "logisticspipechassi2.png"),
    ("logistics_chassis_mk3", "Logistics Chassis Mk3", "Chassi Logístico Mk3", "logisticspipechassi3.png"),
    ("logistics_chassis_mk4", "Logistics Chassis Mk4", "Chassi Logístico Mk4", "logisticspipechassi4.png"),
    ("logistics_chassis_mk5", "Logistics Chassis Mk5", "Chassi Logístico Mk5", "logisticspipechassi5.png"),
]
# (id, English, Portuguese, tile of item_textures.png)
ITEMS = [
    ("logistics_network_monitor", "Network Monitor", "Monitor de Rede", 0),
    ("logistics_remote_orderer", "Remote Orderer", "Pedidor Remoto", 1),
    ("logistics_module_blank", "Blank Module", "Módulo em Branco", 32),
    ("logistics_module_item_sink", "Item Sink Module", "Módulo Coletor de Itens", 33),
    ("logistics_module_passive_supplier", "Passive Supplier Module", "Módulo Fornecedor Passivo", 34),
    ("logistics_module_extractor", "Extractor Module", "Módulo Extrator", 35),
    ("logistics_module_polymorphic_item_sink", "Polymorphic Item Sink Module", "Módulo Coletor Polimórfico", 36),
    ("logistics_module_quick_sort", "Quick Sort Module", "Módulo Organizador Rápido", 37),
    ("logistics_module_terminus", "Terminus Module", "Módulo Término", 38),
    ("logistics_module_extractor_mk2", "Extractor Module Mk2", "Módulo Extrator Mk2", 51),
    ("logistics_module_provider", "Provider Module", "Módulo Provedor", 80),
]
K = "container.good-old-times.logistics."
SCREEN_KEYS = [
    (K + "item_sink.title", "Items wanted here", "Itens aceitos aqui"),
    (K + "terminus.title", "Items that end here", "Itens que terminam aqui"),
    (K + "passive_supplier.title", "Items to keep here", "Itens a manter aqui"),
    (K + "default_route", "Default route:", "Rota padrão:"),
    (K + "yes", "Yes", "Sim"),
    (K + "no", "No", "Não"),
    (K + "provider.title", "Items to provide (empty: all)", "Itens a fornecer (vazio: todos)"),
    (K + "provider.include", "Include", "Incluir"),
    (K + "provider.exclude", "Exclude", "Excluir"),
    (K + "switch", "Switch", "Trocar"),
    (K + "provider.mode", "Mode: %s", "Modo: %s"),
    (K + "mode.normal", "Normal", "Normal"),
    (K + "mode.leave_first", "Leave first stack", "Deixar a primeira pilha"),
    (K + "mode.leave_last", "Leave last stack", "Deixar a última pilha"),
    (K + "mode.leave_first_and_last", "Leave first and last stacks", "Deixar a primeira e a última"),
    (K + "mode.leave_one", "Leave one item per stack", "Deixar um item por pilha"),
    (K + "supplier.title", "Items to keep stocked", "Itens a manter em estoque"),
    (K + "liquid_supplier.title", "Liquids to keep stocked", "Líquidos a manter em estoque"),
    (K + "supplier.partial", "Partial requests: %s", "Pedidos parciais: %s"),
    (K + "crafting.inputs", "Inputs", "Entradas"),
    (K + "crafting.output", "Output", "Saída"),
    (K + "crafting.inventory", "Inventory", "Inventário"),
    (K + "crafting.satellite", "Satellite: %s", "Satélite: %s"),
    (K + "crafting.off", "Off", "Desligado"),
    (K + "crafting.show", "Show", "Mostrar"),
    (K + "crafting.import", "Import", "Importar"),
    (K + "satellite.title", "Satellite ID", "Id do satélite"),
    (K + "extractor.title", "Extract from", "Extrair de"),
    (K + "extractor.default", "Default", "Padrão"),
    (K + "extractor.top", "Top", "Cima"),
    (K + "extractor.side", "Side", "Lado"),
    (K + "extractor.bottom", "Bottom", "Baixo"),
    (K + "order.title", "Request items", "Pedir itens"),
    (K + "order.page", "Page %s / %s", "Página %s / %s"),
    (K + "order.amount", "Amount", "Quantidade"),
    (K + "order.request", "Request", "Pedir"),
    (K + "order.refresh", "Refresh", "Atualizar"),
    (K + "order.history", "History", "Histórico"),
    (K + "order.filter.both", "Both", "Ambos"),
    (K + "order.filter.craft", "Craft", "Fabricar"),
    (K + "order.filter.supply", "Supply", "Estoque"),
    (K + "history.title", "%s: history", "%s: histórico"),
    (K + "history.start", "20 minutes ago", "Há 20 minutos"),
    (K + "history.now", "Now", "Agora"),
    (K + "stats.inbound", "Inbound:", "Chegando:"),
    (K + "stats.outbound", "Outbound:", "Saindo:"),
    (K + "stats.session", "Session", "Sessão"),
    (K + "stats.lifetime", "Lifetime", "Total"),
    (K + "stats.sent", "Sent:", "Enviados:"),
    (K + "stats.received", "Received:", "Recebidos:"),
    (K + "stats.relayed", "Relayed:", "Repassados:"),
    (K + "stats.close", "Esc closes", "Esc fecha"),
    ("message.good-old-times.logistics.request_done", "Request accepted.", "Pedido aceito."),
    ("message.good-old-times.logistics.request_missing", "Missing: %s", "Faltando: %s"),
    ("message.good-old-times.logistics.request_loop", "Request cancelled: the recipes form a loop.", "Pedido cancelado: as receitas formam um ciclo."),
    ("gate.good-old-times.trigger.logistics_supplier_failed", "Supplier request failed", "Pedido do fornecedor falhou"),
    ("gate.good-old-times.action.logistics_disable_pipe", "Disable pipe", "Desativar cano"),
]


def lang_rows():
    rows = [("block.good-old-times." + i, e, p) for i, e, p, _ in PIPES]
    rows += [("item.good-old-times." + i, e, p) for i, e, p, _ in ITEMS]
    return rows + SCREEN_KEYS


LANG_TABLE = " ".join("`%s` = \"%s\" / \"%s\";" % r for r in lang_rows())

AREAS = ["LogisticsBlocks", "LogisticsItems", "LogisticsRequesting", "LogisticsCrafting", "LogisticsSupplying", "LogisticsChassis", "LogisticsGates"]
CLIENT_AREAS = ["LogisticsCoreClient", "LogisticsRequestingClient", "LogisticsCraftingClient", "LogisticsSupplyingClient", "LogisticsChassisClient"]
GAMETESTS = ["LogisticsNetworkGameTests", "LogisticsKitGameTests", "LogisticsTransportGameTests", "LogisticsRequestGameTests",
             "LogisticsCraftGameTests", "LogisticsSupplyGameTests", "LogisticsChassisGameTests", "LogisticsModuleGameTests"]

LANES = []

LANES.append(dict(
    name="base", wave=1, kind="mechanical",
    context=("The skeleton every later lane fills: the registration classes of the seven areas, the module enum, the ids section and "
             "every text of the mod in both languages. Nothing here has behaviour. Stubs today: `" + M + "LogisticsPipes.java` has an "
             "empty `register()`, already called from `GoodOldTimes.onInitialize` (keep the call order: `EntryPointsTest` reads it)."),
    refs=["core_LogisticsPipes.java", "buildcraft/logisticspipes/ItemModule.java"],
    owns=[(M + "LogisticsPipes.java", 0)] + [(M + a + ".java", 1) for a in AREAS] + [(M + "logic/ModuleKind.java", 1), (T + "LogisticsLangTest.java", 1)],
    may="—", pair="—",
    items=[
        dict(title="Area registration classes and the module enum", type="internal",
             files="LogisticsPipes.register, " + ", ".join(AREAS) + ", logic/ModuleKind",
             text=("`LogisticsPipes.register()` calls, in this order, `LogisticsBlocks.register()`, `LogisticsItems.register()`, "
                   "`LogisticsRequesting.register()`, `LogisticsCrafting.register()`, `LogisticsSupplying.register()`, "
                   "`LogisticsChassis.register()`, `LogisticsGates.register()`; each is a new `public final class` in `" + M + "` with a "
                   "private constructor, an empty `public static void register()` and a one-sentence Javadoc saying what the area "
                   "will register (blocks and the block entity; tools and modules; provider and request pipes; crafting and "
                   "satellite pipes; the three supplier pipes; chassis and modules; gate statements). New pure enum "
                   "`logisticspipes.logic.ModuleKind` (no Minecraft import), constants in this order with `id()`: BLANK "
                   "`logistics_module_blank`, ITEM_SINK `logistics_module_item_sink`, PASSIVE_SUPPLIER "
                   "`logistics_module_passive_supplier`, EXTRACTOR `logistics_module_extractor`, EXTRACTOR_MK2 "
                   "`logistics_module_extractor_mk2`, POLYMORPHIC_ITEM_SINK `logistics_module_polymorphic_item_sink`, QUICK_SORT "
                   "`logistics_module_quick_sort`, TERMINUS `logistics_module_terminus`, PROVIDER `logistics_module_provider`; "
                   "`hasScreen()` is true for ITEM_SINK, PASSIVE_SUPPLIER, EXTRACTOR, EXTRACTOR_MK2, TERMINUS, PROVIDER; "
                   "`static ModuleKind byId(String)` returns null for an unknown id."),
             acc=acc(grep("LogisticsGates.register()", M + "LogisticsPipes.java"), has(M + "LogisticsCrafting.java"), has(M + "logic/ModuleKind.java"),
                     junit("com.goodoldtimes.EntryPointsTest"))),
        dict(title="Id table: the Logistics Pipes section", type="internal", files="docs/modpack/ids.md",
             text=("In `docs/modpack/ids.md`: (a) Parte 1, rule 8, after the Forestry paragraph, one paragraph in Portuguese: the "
                   "Logistics Pipes is split by area, registration classes `LogisticsBlocks`, `LogisticsItems`, `LogisticsRequesting`, "
                   "`LogisticsCrafting`, `LogisticsSupplying`, `LogisticsChassis`, `LogisticsGates` (called from "
                   "`LogisticsPipes.register()`), client classes `LogisticsCoreClient`, `LogisticsRequestingClient`, "
                   "`LogisticsCraftingClient`, `LogisticsSupplyingClient`, `LogisticsChassisClient`, datagen `LogisticsBlocksData` and "
                   "`LogisticsItemsData`, gametests " + ", ".join("`%s`" % g for g in GAMETESTS) + ", specs "
                   "`logistics-pipes.md` (index) and `logistics-pipes-roteamento.md`, `-transporte.md`, `-pedidos.md`, `-telas.md`, "
                   "`-chassis.md`; (b) Parte 2, a new section `### Logistics Pipes` after the last BuildCraft section, with the "
                   "table header (`| Id | Tipo | Pacote | Execução |` and its rule line) and no row yet: the lanes that register an "
                   "id append its row."),
             acc=acc("grep -q '^### Logistics Pipes$' docs/modpack/ids.md", grep("LogisticsSupplyingClient", "docs/modpack/ids.md"),
                     junit("com.goodoldtimes.core.IdsDocTest"))),
        dict(title="Every text of the mod in both languages", type="contract",
             files="lang/en_us.json, lang/pt_br.json, LogisticsLangTest",
             text=("Append to `src/main/resources/assets/good-old-times/lang/en_us.json` and `pt_br.json` exactly these keys, in this "
                   "order, value English / Portuguese (written by us; do not take any text from the reference): " + LANG_TABLE +
                   " New JUnit `" + T + "LogisticsLangTest.java` (reads the two files as JSON, no game class): `everyKeyIsInBothFiles` "
                   "(the keys containing `logistics` are the same set in both files and equal the list above, held in the test as a "
                   "closed list), `valuesAreThePlannedOnes` (each value compared by equality with the table), "
                   "`placeholdersMatch` (the same number of `%s` in both languages)."),
             acc=acc(has(T + "LogisticsLangTest.java"), junit("com.goodoldtimes.logisticspipes.LogisticsLangTest"))),
    ]))

LANES.append(dict(
    name="shell", wave=1, kind="mechanical",
    context=("The client and datagen skeleton and the index of the mod's spec. Stubs today: `" + C + "LogisticsPipesClient.java` (empty "
             "`register()`, called from `GoodOldTimesClient`) and `" + D + "LogisticsPipesData.java` (empty `addProviders(pack)`, "
             "package-private like every class of that folder)."),
    refs=["core_LogisticsPipes.java", "mod_LogisticsPipes.java"],
    owns=[(C + "LogisticsPipesClient.java", 0)] + [(C + a + ".java", 1) for a in CLIENT_AREAS] +
         [(D + "LogisticsPipesData.java", 0), (D + "LogisticsBlocksData.java", 1), (D + "LogisticsItemsData.java", 1), (DOC + "logistics-pipes.md", 1)],
    may="—", pair="—",
    items=[
        dict(title="Client area classes", type="internal", files="LogisticsPipesClient.register, " + ", ".join(CLIENT_AREAS),
             text=("`LogisticsPipesClient.register()` calls, in order, `register()` of " + ", ".join("`%s`" % a for a in CLIENT_AREAS) +
                   ": new `public final class`es in `" + C + "`, each with an empty `public static void register()` and a one-sentence "
                   "Javadoc. `LogisticsCoreClient` also gets the two public static helpers `renderers()` and `screens()`, the same "
                   "unchecked casts of `BuiltInClientRegistries.BLOCK_ENTITY_RENDERER` and `MENU_SCREEN` that "
                   "`" + BCC + "BuildCraftClient.java:63-73` keeps package-private (copy the two methods and their comment)."),
             acc=acc(grep("LogisticsChassisClient.register()", C + "LogisticsPipesClient.java"), grep("static .* screens()", C + "LogisticsCoreClient.java"),
                     COMPILE, junit("com.goodoldtimes.EntryPointsTest"))),
        dict(title="Datagen area classes", type="internal", files="LogisticsPipesData.addProviders, LogisticsBlocksData, LogisticsItemsData",
             text=("`LogisticsPipesData.addProviders(pack)` calls `LogisticsBlocksData.addProviders(pack)` then "
                   "`LogisticsItemsData.addProviders(pack)`: two new package-private final classes in `" + D + "` with an empty "
                   "`static void addProviders(FabricDataGenerator.Pack pack)`. The generated folder must not change."),
             acc=acc(grep("LogisticsItemsData.addProviders(pack)", D + "LogisticsPipesData.java"), has(D + "LogisticsBlocksData.java"), COMPILE, DATAGEN)),
        dict(title="Index of the Logistics Pipes spec", type="internal", files="docs/modpack/logistics-pipes.md",
             text=("New `docs/modpack/logistics-pipes.md`, in Portuguese, our own words, with these sections: `## Áreas` (one line "
                   "per area doc: `logistics-pipes-roteamento.md`, `logistics-pipes-transporte.md`, `logistics-pipes-pedidos.md`, "
                   "`logistics-pipes-telas.md`, `logistics-pipes-chassis.md`, written by other lanes); `## O que existe` (the 13 "
                   "pipes, 2 tools, 9 modules with the ids of the Run line; chassis Mk1 to Mk5 hold 1, 2, 3, 4, 8 modules); "
                   "`## Vocabulário` with five tables: sink priorities (DEFAULT_ROUTE 0: item sink with default route on; TERMINUS 1; "
                   "ITEM_SINK 2: item sink and polymorphic sink; PASSIVE_SUPPLIER 3; higher wins), transport modes and speed boost "
                   "(UNKNOWN 1, DEFAULT 10, PASSIVE 20, ACTIVE 30, times the normal pipe speed 0.01), extraction modes (NORMAL, "
                   "LEAVE_FIRST, LEAVE_LAST, LEAVE_FIRST_AND_LAST, LEAVE_ONE), modules (the 9 `ModuleKind` ids), extractor sides "
                   "(DEFAULT, TOP, SIDE, BOTTOM); `## Constantes` (detection: at most 100 pipes visited per search, search every 20 "
                   "ticks, at most 50 pipes between two logistics pipes; an item with no route waits 40 ticks in the pipe); "
                   "`## Identidade de item` (same item and same components, ignoring only wear; decision of 2026-12-14); "
                   "`## Dados salvos` (the destination of an item in flight is saved inside the pipe item, also in BuildCraft pipes; "
                   "orders in progress are not saved, as in the original; each area doc lists its keys); `## Não recriado` (the five "
                   "things of the Run line, each with one sentence of why)."),
             acc=acc(has(DOC + "logistics-pipes.md"), "grep -q '^## Vocabulário' " + DOC + "logistics-pipes.md",
                     "grep -q '^## Não recriado' " + DOC + "logistics-pipes.md", "grep -q '^## Identidade de item' " + DOC + "logistics-pipes.md",
                     grep("logistics-pipes-chassis.md", DOC + "logistics-pipes.md"))),
    ]))

ARCHIVE_NOTE = ("Archive `/home/walter/good-old-times/.reference/ftb-retro/original/mods/LogisticsPipes-BC3-0.2.5B.zip` (add the "
                "constant `LOGISTICS = \"LogisticsPipes-BC3-0.2.5B.zip\"` beside `BC_CORE`); entries under "
                "`net/minecraft/src/buildcraft/krapht/gui/` unless said. Row shape: read `SPRITES` in `tools/cut-sprites.py` "
                "(destination path under the textures folder -> `_whole(archive, entry)` or `_tile(source, index)`; a 256 x 256 sheet "
                "is a 16 x 16 grid, index = row * 16 + column). Sizes measured with `" + IMPL + "/proto/list_sprites.py`.")
LANES.append(dict(
    name="assets", wave=1, kind="mechanical",
    context=("Every texture of the run, cut from the original archive by `tools/cut-sprites.py` (owner rule of 2026-12-13: original "
             "sprites are reused; read `docs/modpack/README.md`, section \"Regra de uso do material original\"), and the eight empty "
             "gametest classes of the mod. Destination names are a contract with the other lanes: keep them exactly. " + ARCHIVE_NOTE),
    refs=["core_LogisticsPipes.java", "buildcraft/logisticspipes/ItemModule.java", "buildcraft/krapht/TriggerSupplierFailed.java",
          "buildcraft/krapht/ActionDisableLogistics.java"],
    owns=[("tools/cut-sprites.py", 0)] + [(G + g + ".java", 1) for g in GAMETESTS] + [("src/test/java/com/goodoldtimes/EntryPointsTest.java", 0)],
    globs=[TEX + "block/*logistics_*.png", TEX + "item/logistics_*.png", TEX + "gui/gate/*_logistics_*.png", TEX + "gui/container/logistics_*.png"],
    may="—", pair="—",
    items=[
        dict(title="Sprites of the 13 pipes and the five arm textures", type="contract", files="tools/cut-sprites.py (rows), textures/block",
             text=("18 whole 16 x 16 sprites to `block/`: " + ", ".join("`%s` -> `%s.png`" % (s, i) for i, _, _, s in PIPES) +
                   ", `logisticspiperouted.png` -> `logistics_pipe_routed.png`, `logisticspipenotrouted.png` -> "
                   "`logistics_pipe_not_routed.png`, `logisticspipechassirouted.png` -> `logistics_chassis_routed.png`, "
                   "`logisticspipechassinotrouted.png` -> `logistics_chassis_not_routed.png`, `logisticspipechassidirection.png` -> "
                   "`logistics_chassis_direction.png`."),
             acc=acc(has(TEX + "block/basic_logistics_pipe.png"), has(TEX + "block/logistics_chassis_mk5.png"),
                     has(TEX + "block/logistics_chassis_direction.png"), has(TEX + "block/logistics_pipe_routed.png"), SPRITES)),
        dict(title="Sprites of the tools, the modules and the two gate statements", type="contract", files="tools/cut-sprites.py (rows), textures/item, textures/gui/gate",
             text=("From `item_textures.png` (256 x 256), tiles to `item/<id>.png`: " + ", ".join("`%s` = %d" % (i, t) for i, _, _, t in ITEMS) +
                   " (check each index against `ItemModule.getIconFromDamage` and the icon index constants of the reference before "
                   "cutting: module icons are row 2 for ids 0 to 6, row 3 for 100 and up, row 5 for 500 and up). From "
                   "`actiontriggers_textures.png` (256 x 256): tile 0 -> `gui/gate/trigger_logistics_supplier_failed.png`, tile 16 -> "
                   "`gui/gate/action_logistics_disable_pipe.png` (the gate screen loads `textures/gui/gate/<trigger_|action_><id>.png`)."),
             acc=acc(has(TEX + "item/logistics_network_monitor.png"), has(TEX + "item/logistics_module_provider.png"),
                     has(TEX + "gui/gate/trigger_logistics_supplier_failed.png"), has(TEX + "gui/gate/action_logistics_disable_pipe.png"), SPRITES)),
        dict(title="Screen backgrounds", type="contract", files="tools/cut-sprites.py (rows), textures/gui/container",
             text=("Ten whole images to `gui/container/`: `crafting.png` -> `logistics_crafting.png`; `suppliergui.png` -> "
                   "`logistics_stock.png` (provider, supplier, liquid supplier, provider module); `satellitegui.png` (255 x 255) -> "
                   "`logistics_satellite.png`; from `net/minecraft/src/buildcraft/logisticspipes/gui/`: `pipechassi1.png`, "
                   "`pipechassi2.png`, `pipechassi3.png`, `pipechassi4.png`, `pipechassi8.png` -> `logistics_chassis_mk1.png` to "
                   "`logistics_chassis_mk5.png` (the 8-slot image is Mk5); from `net/minecraft/src/buildcraft/logisticspipes/modules/gui/`: "
                   "`GuiItemSink.png` -> `logistics_item_sink.png`, `GuiExtractor.png` (255 x 255) -> `logistics_extractor.png`. "
                   "`filter.png` and `krapht/gui/pipechassi.png` are unused by the original: not copied. If `_whole` refuses a "
                   "255 x 255 image, that is a QUESTION, not a resize."),
             acc=acc(has(TEX + "gui/container/logistics_chassis_mk5.png"), has(TEX + "gui/container/logistics_extractor.png"),
                     has(TEX + "gui/container/logistics_stock.png"), has(TEX + "gui/container/logistics_satellite.png"), SPRITES)),
        dict(title="The eight gametest classes of the mod", type="internal", files=", ".join(GAMETESTS) + ", EntryPointsTest.LOGISTICS_AREA_GAMETESTS",
             text=("New empty classes in `" + G + "` (public class, one-sentence Javadoc, no test yet; copy the shape of "
                   "`LogisticsPipesGameTests.java`): " + ", ".join("`%s`" % g for g in GAMETESTS) + ". List them in "
                   "`src/gametest/resources/fabric.mod.json` right after `com.goodoldtimes.gametest.LogisticsPipesGameTests`, in that "
                   "order. In `src/test/java/com/goodoldtimes/EntryPointsTest.java` add `LOGISTICS_AREA_GAMETESTS` (same order, "
                   "Javadoc like the Forestry list) and the line `expected.addAll(expected.indexOf(\"LogisticsPipesGameTests\") + 1, "
                   "LOGISTICS_AREA_GAMETESTS);` after the Forestry one."),
             acc=acc(grep("LOGISTICS_AREA_GAMETESTS", "src/test/java/com/goodoldtimes/EntryPointsTest.java"), has(G + "LogisticsModuleGameTests.java"),
                     junit("com.goodoldtimes.EntryPointsTest"))),
    ]))

BCREF = ROOT + "/.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/buildcraft/transport/"
LANES.append(dict(
    name="bckind", wave=1, kind="structural",
    context=("BuildCraft's pipe system is closed around the enum `PipeKind` (17 pipes); Logistics Pipes needs 13 more item pipes that "
             "join every item pipe, with their own block class, block entity type and renderer. This lane opens the kind, the block "
             "and the renderer without changing what BuildCraft does: the 17 pipes, their data and their tests stay as they are "
             "(`runDatagen` leaves `src/main/generated` untouched). In the original, a logistics pipe was an ordinary BuildCraft item "
             "pipe that connected to any item pipe (`" + REF + "buildcraft/krapht/RoutedPipe.java`). The consumers are lanes core "
             "(wave 2) and basic (wave 4). Spec: `docs/modpack/buildcraft-canos.md` (read it first)."),
    refs=["buildcraft/krapht/RoutedPipe.java", "buildcraft/krapht/CoreRoutedPipe.java", "buildcraft/krapht/logic/BaseRoutingLogic.java"],
    extra_refs=[BCREF + "BlockGenericPipe.java (the click order, lines 246-262)"],
    owns=[(BC + "transport/PipeKind.java", 0), (BC + "transport/PipeMaterial.java", 0), (BC + "BuildCraftTransport.java", 0),
          (D + "BuildCraftTransportData.java", 0), (G + "BuildCraftTransportGameTests.java", 0),
          (BT + "transport/PipeKindTest.java", 0), (BT + "transport/PipeConnectionsTest.java", 0), (BC + "GenericPipeBlock.java", 0),
          (BCC + "ItemPipeRenderer.java", 0), (BCC + "PipeOverlayRenderer.java", 0), (DOC + "buildcraft-canos.md", 0)],
    may="`" + BT + "BuildCraftTransportDataTest.java` (only if a test of the 17 pipes goes red) `" + BC + "transport/PipeConnections.java` (only if the default branch does not already let the new material join)",
    pair="—",
    items=[
        dict(title="An eighteenth pipe kind outside BuildCraft's own list", type="contract",
             files="PipeMaterial.LOGISTICS, PipeKind.LOGISTICS_PIPE, PipeKind.buildcraft(), BuildCraftTransport (loops), BuildCraftTransportData (loops)",
             text=("`PipeMaterial.LOGISTICS` (last constant) and `PipeKind.LOGISTICS_PIPE` (last constant: id `logistics_pipe`, "
                   "transport ITEMS, material LOGISTICS, no power store): the kind every logistics block reports from `kind()`, so "
                   "that `PipeConnections.joins` lets it join every item pipe, itself included, and no fluid, power or structure "
                   "pipe (the `default` branch of `refuses` already answers false: add no case). New `PipeKind.buildcraft()`: the "
                   "unmodifiable list of the 17, in today's order. Replace `PipeKind.values()` by it in `BuildCraftTransport.java:43` "
                   "and `:82`, `BuildCraftTransportData.java:66`, `:165`, `:172`, `BuildCraftTransportGameTests.java:166` and "
                   "`PipeKindTest.java:40`: BuildCraft registers no block, item, model, loot or creative entry for the 18th. "
                   "`BuildCraftTransport.block(kind)` and `item(kind)` throw `IllegalArgumentException` naming the kind when asked "
                   "for it. `GenericPipeBlock.hasTarget(PipeKind)` stays false for it; `ItemPipeBlockEntity.java:289` already has a "
                   "default branch. Tests: `PipeKindTest.buildcraftListsTheSeventeenPipes`, "
                   "`PipeKindTest.logisticsKindIsAnItemPipeOutsideTheBuildcraftList`, "
                   "`PipeConnectionsTest.logisticsPipeJoinsEveryItemPipeAndNoOther` (17 + itself checked one by one). Add to "
                   "`docs/modpack/buildcraft-canos.md` a section `## Canos de outros mods` (Portuguese): the 18th kind, who uses it, "
                   "and that the BuildCraft lists never include it."),
             acc=acc(grep("logisticsPipeJoinsEveryItemPipeAndNoOther", BT + "transport/PipeConnectionsTest.java"),
                     grep("buildcraftListsTheSeventeenPipes", BT + "transport/PipeKindTest.java"),
                     "grep -q '^## Canos de outros mods' " + DOC + "buildcraft-canos.md",
                     junit("com.goodoldtimes.buildcraft.*"), DATAGEN)),
        dict(title="The pipe block open to a subclass", type="contract",
             files="GenericPipeBlock (createPipe, pipeType, usedFirst, constructor with target), BuildCraftTransport.pipeProperties",
             text=("In `GenericPipeBlock`: (a) `newBlockEntity` and `getTicker` (lines 354 and 364) go through two protected "
                   "methods, `createPipe(BlockPos, BlockState)` and `pipeType()` (the block entity type the ticker accepts), whose "
                   "default bodies are today's switch on `kind.transport()`; (b) a protected constructor "
                   "`GenericPipeBlock(PipeKind kind, Properties properties, boolean target)` decides whether the block has the "
                   "`TARGET` property (the public constructor passes `hasTarget(kind)`; `hasTarget()` returns the stored flag: it is "
                   "read while the state definition is built, before a subclass field exists); (c) a protected hook "
                   "`@Nullable InteractionResult usedFirst(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, "
                   "InteractionHand hand)` called first in `useItemOn` (after the existing rule that a pipe item in hand passes) and "
                   "in `useWithoutItem` (with `ItemStack.EMPTY`); null, the default, continues with today's order (wrench, wires, "
                   "gates, `opened`). `BuildCraftTransport.pipeProperties()` becomes public. No behaviour of the 17 pipes changes: "
                   "the BuildCraft gametests stay green. Gametest in `BuildCraftTransportGameTests`: "
                   "`everyBuildcraftPipeStillHasItsBlockEntity` (the three `checkBlockEntities` calls of today, through the new list)."),
             acc=acc(grep("InteractionResult usedFirst(", BC + "GenericPipeBlock.java"), grep("createPipe(", BC + "GenericPipeBlock.java"),
                     grep("public static .*pipeProperties()", BC + "BuildCraftTransport.java"),
                     grep("everyBuildcraftPipeStillHasItsBlockEntity", G + "BuildCraftTransportGameTests.java"), COMPILE, GAMETEST)),
        dict(title="The item pipe renderer open to a subclass", type="contract",
             files="ItemPipeRenderer.extraParts, PipeOverlayRenderer.Part",
             text=("`PipeOverlayRenderer` and its record `Part(Identifier texture, float[] bounds)` become public (the record keeps "
                   "its shape: a textured box in block units). `ItemPipeRenderer` gets `protected List<PipeOverlayRenderer.Part> "
                   "extraParts(ItemPipeBlockEntity pipe)` (default: empty list), called in `extractRenderState` and appended to "
                   "`state.overlay` after the wire and gate parts; `LIFT` and the scatter constants stay as they are. A renderer "
                   "of another package can then `extends ItemPipeRenderer` and add boxes. Nothing drawn for the 17 pipes changes. "
                   "Add one paragraph on it to the section `## Canos de outros mods` of `docs/modpack/buildcraft-canos.md`."),
             acc=acc(grep("protected List<PipeOverlayRenderer.Part> extraParts(", BCC + "ItemPipeRenderer.java"),
                     grep("public record Part(", BCC + "PipeOverlayRenderer.java"), COMPILE, DATAGEN)),
    ]))

LANES.append(dict(
    name="bcitems", wave=1, kind="structural",
    context=("What an item pipe must let another mod do, taken from how the original Logistics Pipes hooked BuildCraft 3.1.5: decide "
             "the exit of an item at the centre of the pipe (also sending it back, dropping it or holding it), carry private data "
             "on a travelling item through plain pipes, hear an item arriving at an inventory, and let a gate act on its own pipe. "
             "Path today: `ItemPipeBlockEntity.enter` -> `ItemPipeRule.enter` -> `ItemPipeRule.tick` (`chooseExit` at the centre) -> "
             "`ItemPipeBlockEntity.handOut` hands the SAME `TravelingItem` object to the next pipe or inserts in `ItemStorage.SIDED`. "
             "Existing constructors of `TravelingItem` and `ItemPipeRule` keep their signatures (43 call sites in tests). Nothing "
             "the 17 BuildCraft pipes do changes: their JUnit and gametest suites stay green. Consumers: lanes core, transport and "
             "supply. Owner decision Q1: the private data of an item is saved. Specs: `docs/modpack/buildcraft-canos.md`, "
             "`docs/modpack/buildcraft-portoes.md` (read first)."),
    refs=["buildcraft/krapht/PipeTransportLogistics.java", "buildcraft/krapht/routing/RoutedEntityItem.java",
          "buildcraft/krapht/LogisticsTriggerProvider.java", "buildcraft/krapht/ActionDisableLogistics.java"],
    extra_refs=[BCREF + "PipeTransportItems.java (lines 33-377: resolveDestination, allowBouncing, readjustSpeed, groupEntities, travelHook.endReached)",
                BCREF + "pipes/PipeItemsStripes.java (convertPipe, line 89)"],
    owns=[(BC + "transport/TravelingItem.java", 0), (BC + "transport/ItemPipeRule.java", 0), (BC + "ItemPipeBlockEntity.java", 0),
          (BT + "transport/ItemPipeRuleTest.java", 0), (BT + "transport/ItemPipeGroupingTest.java", 0), (BT + "transport/ItemPipeSpeedTest.java", 0),
          (G + "BuildCraftItemPipeGameTests.java", 0), (BC + "GateStatements.java", 0), (BC + "GenericPipeBlockEntity.java", 0),
          (BC + "PipeGate.java", 0), (G + "BuildCraftGateGameTests.java", 0), (DOC + "buildcraft-portoes.md", 0)],
    may="`" + BC + "gate/GateLogic.java` (only if the offered lists cannot be extended in GateStatements alone)", pair="—",
    items=[
        dict(title="Private data on a travelling item", type="contract", files="TravelingItem (tag, setTag), ItemPipeRule.group",
             text=("`TravelingItem` gains `@Nullable Object tag()` and `setTag(@Nullable Object)`; every constructor leaves it null. "
                   "The rule and the plain pipes never read it; it travels with the object. `ItemPipeRule.group()` never joins an "
                   "item whose tag is not null, neither as the one that absorbs nor as the one absorbed (the original never grouped "
                   "items that carried routing data); `clear()` therefore returns them apart. Tests: "
                   "`ItemPipeGroupingTest.taggedItemsNeverJoin`, `ItemPipeGroupingTest.taggedItemDoesNotAbsorbAPlainOne`, "
                   "`ItemPipeRuleTest.tagStaysOnTheItemThroughThePipe`."),
             acc=acc(grep("taggedItemsNeverJoin", BT + "transport/ItemPipeGroupingTest.java"),
                     grep("tagStaysOnTheItemThroughThePipe", BT + "transport/ItemPipeRuleTest.java"),
                     junit("com.goodoldtimes.buildcraft.transport.*"))),
        dict(title="A routing hook in the item pipe rule", type="contract",
             files="ItemPipeRule.Routing, ItemPipeRule.Decision, ItemPipeRule.Event.Held, ItemPipeRule (third constructor, chooseExit, enter)",
             text=("New nested interface `ItemPipeRule.Routing<T>`: `@Nullable Decision route(TravelingItem<T> item, List<MjSide> open)` "
                   "(`open` = every face that is open and accepts the stack, the entry face included when it accepts; null = "
                   "today's random choice) and `default float enteringSpeed(TravelingItem<T> item, float speed, boolean powered)` "
                   "(null routing or the default body = today's `enteringSpeed(material, speed, powered)`). `Decision` is sealed: "
                   "`Exit(MjSide face)` (any face, the entry face too: the original let its pipes bounce an item back), `Drop`, "
                   "`Hold`. New constructor `ItemPipeRule(PipeMaterial, Stacks<T>, @Nullable Routing<T>)`; the two existing ones "
                   "pass null. In `tick`, at the centre: `Drop` -> `Event.Dropped` as today; `Hold` -> the item leaves the rule and "
                   "a new `Event.Held<T>(item)` is emitted (third record of the sealed `Event`: the switch at "
                   "`ItemPipeBlockEntity.java:216` gets its case in the next item; here make it call `dropAtCentre` so the build "
                   "stays green); `Exit` -> that exit. Tests in `ItemPipeRuleTest`: `routingPicksTheExit`, "
                   "`routingMaySendTheItemBack`, `routingDropEmitsDropped`, `routingHoldEmitsHeldAndRemovesTheItem`, "
                   "`nullDecisionKeepsTheRandomChoice`, `openFacesListTheEntryFace`; in `ItemPipeSpeedTest`: "
                   "`routingDecidesTheEnteringSpeed`, `withoutRoutingTheMaterialDecides`."),
             acc=acc(grep("routingHoldEmitsHeldAndRemovesTheItem", BT + "transport/ItemPipeRuleTest.java"),
                     grep("routingDecidesTheEnteringSpeed", BT + "transport/ItemPipeSpeedTest.java"),
                     junit("com.goodoldtimes.buildcraft.transport.*"))),
        dict(title="The item pipe block entity open to a subclass, with saved item data", type="contract",
             files="ItemPipeBlockEntity (protected constructor, routing, enter, held, arrived, TagCodec, setTagCodec, saveAdditional, loadAdditional)",
             text=("In `ItemPipeBlockEntity`: (a) a protected constructor `(BlockEntityType<?> type, BlockPos, BlockState)`; the "
                   "public one passes `BuildCraftTransport.ITEM_PIPE` (line 135); (b) `protected @Nullable ItemPipeRule.Routing<ItemStack> "
                   "routing()` (default null), read EACH time through a forwarding object given to the rule at both places that "
                   "build it (constructor and `convert`, line 433): the rule is built before a subclass field exists; (c) `enter` "
                   "(line 167) becomes protected; (d) `protected void held(TravelingItem<ItemStack> item)` for `Event.Held` "
                   "(default: `dropAtCentre`); (e) `protected boolean arrived(TravelingItem<ItemStack> item, Direction face)`, "
                   "called in `handOut` just before the item is inserted in a storage that is not a pipe; true = the subclass took "
                   "the item, nothing is inserted or dropped; default false; (f) saved data (owner decision): public nested "
                   "interface `TagCodec { void save(ValueOutput out, Object tag); @Nullable Object load(ValueInput in); }` and "
                   "`public static void setTagCodec(TagCodec)` (one registrant; a second call throws); `saveAdditional` writes, for "
                   "an item whose tag is not null and when a codec is set, a child `routing` inside that item's entry of the "
                   "`items` list; `loadAdditional` reads it back when present; an old save (no child) loads as today, and a save "
                   "read without the codec keeps the item and loses the tag. The update tag sent to clients never carries it. "
                   "Gametests in `BuildCraftItemPipeGameTests` (with a codec of the test that writes one string): "
                   "`itemTagSurvivesSaveAndLoadInAPlainPipe`, `itemTagCrossesTwoPipes`, `itemWithoutTagSavesNoRoutingChild`."),
             acc=acc(grep("itemTagSurvivesSaveAndLoadInAPlainPipe", G + "BuildCraftItemPipeGameTests.java"),
                     grep("protected boolean arrived(", BC + "ItemPipeBlockEntity.java"), grep("setTagCodec(", BC + "ItemPipeBlockEntity.java"),
                     COMPILE, GAMETEST)),
        dict(title="The stripes pipe turns into the block of the pipe item", type="internal", files="ItemPipeBlockEntity.convert",
             text=("`convert` (line 419) places `BuildCraftTransport.block(next)`: wrong for a pipe item that is not one of the 17. "
                   "Place the default state of the block of the pipe item itself (`BlockItem.getBlock()`); `convertible` (line 374) "
                   "already accepts every item-transport pipe item but the stripes one, as the original did for every pipe item "
                   "(logistics pipes were BuildCraft pipe items there). The items in the pipe move to the new block entity as "
                   "today (`adopt`). Gametest: `stripesPipeBecomesTheBlockOfThePipeItem` (a golden pipe item through a stripes "
                   "pipe: the block there is the golden pipe's own block instance, items kept); the existing stripes tests stay green."),
             acc=acc(grep("stripesPipeBecomesTheBlockOfThePipeItem", G + "BuildCraftItemPipeGameTests.java"), COMPILE, GAMETEST)),
        dict(title="A gate that offers and applies statements of its own pipe", type="contract",
             files="GateStatements.PipeProvider, GateStatements.registerPipeProvider, GenericPipeBlockEntity.gateActions, PipeGate.resolve",
             text=("Today a pipe's own triggers and actions are the fixed lists of `GateLogic`, and an action other than redstone "
                   "or a wire reaches only the NEIGHBOURING `GateMachine`s (`PipeGate.java:311-324`). New in `GateStatements`: "
                   "`interface PipeProvider { default List<Statements.Trigger> triggers(GenericPipeBlockEntity pipe) {…empty}; "
                   "default List<Statements.Action> actions(GenericPipeBlockEntity pipe) {…empty} }` and "
                   "`registerPipeProvider(PipeProvider)` (the same provider twice is kept once); `pipeTriggers(pipe)` and "
                   "`pipeActions(pipe)` append what the providers answer for THAT pipe, each statement once, after today's lists "
                   "(so `offeredTriggers`/`offeredActions` and the gate menu's validation see them). New "
                   "`GenericPipeBlockEntity.gateActions(List<Statements.Action> active)` (default: nothing): `PipeGate.resolve` "
                   "calls it on every resolution with the actions that resolved true (an empty list too), and once with an empty "
                   "list when the gate is taken off the pipe. A trigger of a provider is read through the existing "
                   "`registerPipeTrigger`. Gametests in `BuildCraftGateGameTests` (a provider of the test that offers one trigger "
                   "and one action only on golden transport pipes): `pipeProviderOffersItsStatementsOnThatPipeOnly`, "
                   "`pipeProviderStatementCanBeChosenInTheGateMenu`. Add to `docs/modpack/buildcraft-portoes.md` a section "
                   "`## Gatilhos e ações do próprio cano` (Portuguese)."),
             acc=acc(grep("pipeProviderOffersItsStatementsOnThatPipeOnly", G + "BuildCraftGateGameTests.java"),
                     grep("void gateActions(", BC + "GenericPipeBlockEntity.java"),
                     "grep -q '^## Gatilhos e ações do próprio cano' " + DOC + "buildcraft-portoes.md", COMPILE, GAMETEST)),
    ]))

R = M + "routing/"
TR = T + "routing/"
LANES.append(dict(
    name="rnet", wave=1, kind="structural",
    context=("Pure Java, package `com.goodoldtimes.logisticspipes.routing`: how logistics pipes find each other and the shortest "
             "route between any two. No Minecraft class; nodes are a type parameter, faces are `MjSide`. The game side (lane core, "
             "wave 2) feeds it the world. The original keeps this in world-wide statics; here everything is an object held per "
             "dimension. Prototype of the search with the measured limits: `" + IMPL + "/proto/pathfinder.jsh` (run it with jshell; "
             "extend it for other shapes instead of working numbers out by head)."),
    refs=["buildcraft/krapht/routing/PathFinder.java", "buildcraft/krapht/routing/Router.java", "buildcraft/krapht/routing/RouterManager.java",
          "buildcraft/krapht/routing/ExitRoute.java", "buildcraft/krapht/routing/RouterCost.java", "buildcraft/krapht/SimpleServiceLocator.java",
          "buildcraft/krapht/logic/LogicSatellite.java"],
    owns=[(DOC + "logistics-pipes-roteamento.md", 1), (R + "PathSearch.java", 1), (R + "RouteTable.java", 1), (R + "RouterNet.java", 1),
          (TR + "PathSearchTest.java", 1), (TR + "RouteTableTest.java", 1), (TR + "RouterNetTest.java", 1)],
    may="—",
    pair=("rroute. Lane rroute codes against its own interface `Routes<F>` { `List<UUID> byCost(UUID from)`; `@Nullable F exit(UUID from, "
          "UUID to)` }; `RouterNet` must offer two methods with exactly these names and meanings (F = `MjSide`) so that lane "
          "transport passes `net::byCost` and `net::exit`. Neither lane imports the other's class."),
    items=[
        dict(title="Spec of the network discovery and the route table", type="internal", files="docs/modpack/logistics-pipes-roteamento.md",
             text=("New doc in Portuguese, own words, written before the tests: `## Descoberta` (the walk from a logistics pipe "
                   "through connected item pipes; where it stops; what is recorded), `## Limites medidos` (the table measured with "
                   "the prototype: straight line with n plain pipes between two logistics pipes, n = 0, 1, 48, 49, 50), "
                   "`## Tabela de rotas` (link states, version, shortest paths, the order \"by cost\", the tie rule), "
                   "`## Satélites` (ids, 0 = off, next free id), `## Diferenças para o original` (state per dimension instead of "
                   "world-wide statics; ties by join order instead of hash order; only loaded pipes are walked)."),
             acc=acc(has(DOC + "logistics-pipes-roteamento.md"), "grep -q '^## Limites medidos' " + DOC + "logistics-pipes-roteamento.md",
                     "grep -q '^## Tabela de rotas' " + DOC + "logistics-pipes-roteamento.md", "grep -q '^## Satélites' " + DOC + "logistics-pipes-roteamento.md")),
        dict(title="Pure rule: the search for neighbouring logistics pipes", type="internal", files="routing/PathSearch (search, Graph, Found)",
             text=("`PathSearch.search(N start, Graph<N> graph, int maxVisited, int maxLength)` returns `Map<N, Found<N>>`; constants "
                   "`DETECTION_COUNT = 100`, `DETECTION_LENGTH = 50`, `DETECTION_FREQUENCY = 20`. `Graph<N>`: `List<Step<N>> "
                   "neighbours(N node)` (the connected item pipes of a pipe, in the six-face order of the original's loop, each "
                   "with its `MjSide`), `boolean routed(N node)` (a logistics pipe), `boolean blocks(N node)` (iron and obsidian "
                   "pipes: the original never walks into them, they split networks; read where `PathFinder` tests them). "
                   "`Found<N>(MjSide firstHop, int metric, List<N> path)`: the face of the START pipe the route leaves by, the "
                   "number of pipes walked, and the pipes from the start to the found one (for the route display). Depth-first as "
                   "the original, ONE counter for the whole search: each call first counts down `maxVisited` and stops below 1; "
                   "stops when the walked list is longer than `maxLength` or already holds the pipe; a logistics pipe that is not "
                   "the start is recorded and not walked through; of two routes to the same pipe the lower metric stays. Measured "
                   "(hard targets): n plain pipes in a line between two logistics pipes -> n = 0: metric 1; n = 1: 2; n = 48: 49; "
                   "n = 49: metric 50, found with exactly 100 calls; n = 50: not found. `PathSearchTest`: those five, "
                   "`lowerMetricWinsOnTwoPaths`, `firstHopIsTheFaceOfTheStart`, `aLoopOfPlainPipesEnds`, "
                   "`aBlockingPipeSplitsTheNetwork`, `aLogisticsPipeIsNotWalkedThrough`, `pathListsThePipesInOrder`, "
                   "`theCounterIsSharedByAllBranches` (a comb of branches that exhausts 100 before the far pipe: expected value "
                   "stepped in jshell with the prototype)."),
             acc=acc(has(TR + "PathSearchTest.java"), junit("com.goodoldtimes.logisticspipes.routing.PathSearchTest"))),
        dict(title="Pure rule: shortest routes over the link states", type="internal", files="routing/RouteTable (routes, byCost, Link, Route)",
             text=("`RouteTable.compute(UUID from, Map<UUID, Map<UUID, Link>> linkStates, List<UUID> joinOrder)` -> the routes "
                   "from one router: for every reachable router its total cost (sum of metrics) and the face of `from` its first "
                   "hop leaves by. `Link(MjSide face, int metric)` is one entry of what a router found with `PathSearch`. Dijkstra "
                   "over the directed links as published (a router that published nothing is a dead end). `byCost()`: the router "
                   "itself first, then the others by ascending cost; equal cost -> the one earlier in `joinOrder` (the original "
                   "left ties to hash order). `RouteTableTest`: `selfComesFirst`, `cheaperRouteThroughTwoHopsWins`, "
                   "`firstHopIsTheFaceTowardsTheFirstRouter`, `unreachableRouterHasNoRoute`, `tiesFollowJoinOrder`, "
                   "`oneWayLinkIsNotUsedBackwards`."),
             acc=acc(has(TR + "RouteTableTest.java"), junit("com.goodoldtimes.logisticspipes.routing.RouteTableTest"))),
        dict(title="Pure rule: the network of one dimension", type="contract", files="routing/RouterNet (join, leave, publish, byCost, exit, satellites)",
             text=("`RouterNet`: `join(UUID id)` (remembers the join order), `leave(UUID id)` (drops its link state and its "
                   "satellite id), `boolean publish(UUID id, Map<UUID, RouteTable.Link> found)` (true and `version()` + 1 only when "
                   "the map differs from the last one of that router), `List<UUID> byCost(UUID from)`, `@Nullable MjSide exit(UUID "
                   "from, UUID to)`, `boolean reachable(UUID from, UUID to)`, `Set<MjSide> routedFaces(UUID id)` (the faces used as "
                   "first hop by its own links); tables are computed lazily per router and thrown away when `version()` moved, "
                   "join and leave included. `static boolean due(long gameTime, int offset, boolean first)` = first, or `gameTime % "
                   "20 == offset`; `int offset(UUID id)` = join sequence number modulo 20. Satellites: `boolean claim(UUID router, "
                   "int satelliteId)` (0 is never claimed and frees the router's id; an id held by another router is refused), "
                   "`int nextFree(int from, int step)` (step +1 or -1, skips ids in use, never below 0; going down from 1 gives 0), "
                   "`@Nullable UUID satellite(int id)`, `List<Integer> satellitesReachable(UUID from)` (ascending). "
                   "`RouterNetTest`: `publishingTheSameLinksKeepsTheVersion`, `leavingForgetsTheRoutes`, "
                   "`tablesAreRebuiltAfterAChange`, `dueOnTheFirstTickAndEveryTwentyAtTheOffset`, `satelliteIdIsUniquePerNet`, "
                   "`nextFreeSkipsUsedIds`, `zeroIsOffAndNeverTaken`, `routedFacesAreTheFirstHops`."),
             acc=acc(has(TR + "RouterNetTest.java"), junit("com.goodoldtimes.logisticspipes.routing.RouterNetTest"))),
    ]))

LANES.append(dict(
    name="rroute", wave=1, kind="structural",
    context=("Pure Java, package `com.goodoldtimes.logisticspipes.routing`: what a logistics pipe decides for an item at its centre, "
             "who gets an item that has no destination, how fast it travels and what happens when it cannot go on. The game side "
             "(lane transport, wave 3) plugs it into BuildCraft's routing hook. Vocabulary tables: Run line and "
             "`docs/modpack/logistics-pipes.md` (lane shell)."),
    refs=["buildcraft/logisticspipes/RouteLayer.java", "buildcraft/logisticspipes/PipeTransportLayer.java", "buildcraft/logisticspipes/TransportLayer.java",
          "buildcraft/krapht/PipeTransportLogistics.java", "buildcraft/krapht/routing/RoutedEntityItem.java", "buildcraft/logisticspipes/IRoutedItem.java",
          "buildcraft/krapht/logistics/LogisticsManagerV2.java", "buildcraft/logisticspipes/modules/SinkReply.java", "buildcraft/krapht/CoreRoutedPipe.java"],
    owns=[(DOC + "logistics-pipes-transporte.md", 1), (R + "SinkPriority.java", 1), (R + "TransportMode.java", 1), (R + "SinkReply.java", 1),
          (R + "SinkChooser.java", 1), (R + "RoutedTag.java", 1), (R + "Routes.java", 1), (R + "RouteDecision.java", 1), (R + "TransitRule.java", 1),
          (TR + "SinkChooserTest.java", 1), (TR + "RouteDecisionTest.java", 1), (TR + "TransitRuleTest.java", 1)],
    may="—",
    pair=("rnet. This lane owns the interface `Routes<F>` { `List<UUID> byCost(UUID from)`; `@Nullable F exit(UUID from, UUID to)` }; "
          "lane rnet's `RouterNet` offers two methods with exactly these names and meanings (F = `MjSide`). Neither lane imports "
          "the other's class."),
    items=[
        dict(title="Spec of the routed item", type="internal", files="docs/modpack/logistics-pipes-transporte.md",
             text=("New doc in Portuguese, own words: `## Item roteado` (what an item carries: source, destination, mode, the "
                   "do-not-wait flag; saved with the item, a difference from the original that lost it on reload), `## Escolha do "
                   "destino` (order of the candidates, priority classes, ties), `## Decisão no centro do cano` (every branch), "
                   "`## Velocidade` (table mode -> speed, never slower than it came), `## Espera no cano` (40 ticks, re-entry from "
                   "above, then dropped, drop speed cap), `## Chegada` (which face receives it)."),
             acc=acc(has(DOC + "logistics-pipes-transporte.md"), "grep -q '^## Decisão no centro do cano' " + DOC + "logistics-pipes-transporte.md",
                     "grep -q '^## Espera no cano' " + DOC + "logistics-pipes-transporte.md", "grep -q '^## Velocidade' " + DOC + "logistics-pipes-transporte.md")),
        dict(title="Pure rule: the shared vocabulary and the choice of a sink", type="contract",
             files="routing/SinkPriority, TransportMode, SinkReply, SinkChooser.best",
             text=("`SinkPriority` in this order (higher ordinal wins): DEFAULT_ROUTE, TERMINUS, ITEM_SINK, PASSIVE_SUPPLIER. "
                   "`TransportMode` with `boost()`: UNKNOWN 1, DEFAULT 10, PASSIVE 20, ACTIVE 30. `SinkReply(SinkPriority priority, "
                   "boolean isDefault, int maxItems)`. `SinkChooser.best(List<Candidate> inCostOrder)`: `Candidate(UUID router, "
                   "boolean enabled, @Nullable SinkReply reply)`; disabled pipes and pipes that answer null are skipped; the "
                   "highest priority wins; among equals the first of the list (the nearest); returns the router, its reply and "
                   "the mode the item takes: DEFAULT when `reply.isDefault`, otherwise PASSIVE; null when nobody wants it. The "
                   "original also compares a custom priority after the class: read `LogisticsManagerV2.getBestReply` and port it "
                   "only if some module of 0.2.5B sets it (say which in the doc). `SinkChooserTest`: `higherClassWins`, "
                   "`nearestWinsATie`, `disabledPipeIsSkipped`, `defaultRouteGivesDefaultMode`, `nobodyGivesNull`."),
             acc=acc(has(TR + "SinkChooserTest.java"), junit("com.goodoldtimes.logisticspipes.routing.SinkChooserTest"))),
        dict(title="Pure rule: the decision at the centre of a logistics pipe", type="contract",
             files="routing/RoutedTag, Routes, RouteDecision.decide",
             text=("`RoutedTag`: mutable, `@Nullable UUID source`, `@Nullable UUID destination`, `TransportMode mode` (UNKNOWN at "
                   "first), `boolean doNotBuffer`; `copy()`. `Routes<F>`: the Pair block. `RouteDecision.decide(RoutedTag tag, UUID "
                   "here, Routes<F> routes, Sinks sinks)` -> sealed result `Exit<F>(F face)`, `Deliver` (this pipe is the "
                   "destination and still wants the item), `Hold` (no route, not yet waited), `Drop`. `Sinks`: `@Nullable Assigned "
                   "assign(boolean excludeHere)` (lane's `SinkChooser` result as destination + mode) and `boolean stillWanted()`. "
                   "Branches, as `RouteLayer.getOrientationForItem`: no destination and a source -> Drop (a returned item nobody "
                   "wants); no destination -> assign (source = here); a destination with no route -> assign again; still none -> "
                   "Hold when `doNotBuffer` is false, else Drop; destination == here -> `stillWanted()` ? Deliver : assign "
                   "excluding here and decide again (once); otherwise Exit(routes.exit(here, destination)). The function mutates "
                   "the tag (destination, mode, and `doNotBuffer = true` when it delivers). `RouteDecisionTest`: one test per "
                   "branch, named after it (`noDestinationWithSourceDrops`, `freshItemGetsTheBestSink`, "
                   "`unreachableDestinationIsReassigned`, `noSinkHoldsOnce`, `noSinkAfterWaitingDrops`, "
                   "`destinationHereDelivers`, `destinationHereNotWantedGoesElsewhere`, `otherDestinationTakesTheRouteExit`)."),
             acc=acc(has(TR + "RouteDecisionTest.java"), junit("com.goodoldtimes.logisticspipes.routing.RouteDecisionTest"))),
        dict(title="Pure rule: speed, the wait in the pipe and the arrival face", type="internal",
             files="routing/TransitRule (speed, dropSpeed, Buffer, arrivalFace)",
             text=("`TransitRule.NORMAL_SPEED = 0.01F`; `speed(float current, TransportMode mode)` = the larger of `current` and "
                   "`NORMAL_SPEED * mode.boost()` (a logistics pipe never slows an item); `dropSpeed(float speed)` = at most 5 "
                   "normal speeds. `TransitRule.Buffer<T>`: `add(T stack)` starts a count of `BUFFER_TICKS = 40`; `tick()` returns "
                   "the stacks whose count ended (they re-enter the pipe from above, flagged do-not-buffer); `contents()` for "
                   "saving and for the drops; `load(T)` puts one back with the count at 40 again (as the original on load). "
                   "`arrivalFace(List<MjSide> inventories, List<MjSide> otherArms, IntUnaryOperator random)`: a random face among "
                   "the connected inventories; with none, a random one among the connected arms that are not routed; with none, "
                   "null (the item drops). Floats expected by the tests are stepped in jshell from the reference statements. "
                   "`TransitRuleTest`: `fastItemKeepsItsSpeed`, `eachModeHasItsFloor`, `dropSpeedIsCapped`, "
                   "`bufferReleasesAfterFortyTicks`, `loadedBufferStartsAgain`, `arrivalPrefersInventories`, "
                   "`arrivalFallsBackToPlainArms`, `arrivalWithNothingIsNull`."),
             acc=acc(has(TR + "TransitRuleTest.java"), junit("com.goodoldtimes.logisticspipes.routing.TransitRuleTest"))),
    ]))

Q = M + "request/"
TQ = T + "request/"
LANES.append(dict(
    name="rrequest", wave=1, kind="structural",
    context=("Pure Java, package `com.goodoldtimes.logisticspipes.request`: what happens when a player or a supplier pipe asks the "
             "network for N of an item. Items are a type parameter `K` with `equals` (the game side uses its item key, owner "
             "decision Q2). The game side (lanes request and craft, waves 4 and 5) collects providers and crafters in route-cost "
             "order and applies the result. The original builds a tree of requests and promises inside `LogisticsManager.Request`; "
             "step it in jshell for the expected numbers of the tests (copy the reference statements into a `.jsh` in the "
             "scratchpad, never into the repo)."),
    refs=["buildcraft/krapht/LogisticsManager.java", "buildcraft/krapht/LogisticsRequest.java", "buildcraft/krapht/LogisticsPromise.java",
          "buildcraft/krapht/LogisticsTransaction.java", "buildcraft/krapht/CraftingTemplate.java", "buildcraft/krapht/LogisticsOrderManager.java",
          "buildcraft/krapht/IProvideItems.java", "buildcraft/krapht/ICraftItems.java", "buildcraft/krapht/logic/LogicProvider.java",
          "buildcraft/krapht/pipes/PipeItemsProviderLogistics.java", "buildcraft/krapht/logic/LogicCrafting.java",
          "buildcraft/logisticspipes/ExtractionMode.java", "krapht/InventoryUtil.java", "krapht/ItemIdentifier.java"],
    owns=[(DOC + "logistics-pipes-pedidos.md", 1), (Q + "ExtractionMode.java", 1), (Q + "ProviderRule.java", 1), (Q + "RequestRule.java", 1),
          (Q + "CraftTemplate.java", 1), (TQ + "ProviderRuleTest.java", 1), (TQ + "RequestRuleTest.java", 1), (TQ + "CraftRequestTest.java", 1)],
    may="—", pair="—",
    items=[
        dict(title="Spec of requests, providers and crafting", type="internal", files="docs/modpack/logistics-pipes-pedidos.md",
             text=("New doc in Portuguese, own words: `## Pedido` (order of the providers, what a promise is, when the request "
                   "fails and what is reported), `## Provedor` (filter include/exclude, the five extraction modes with one worked "
                   "example each on a chest of three stacks, what is reserved, the sending cadence: every 6th tick, one item per "
                   "adjacent inventory), `## Fabricação` (template of 9 inputs and a result, sub-requests, extras, the 800 guard), "
                   "`## Satélite` (which inputs go to the satellite), `## Mensagens` (the three chat lines, by lang key), "
                   "`## O que não é salvo` (orders in progress)."),
             acc=acc(has(DOC + "logistics-pipes-pedidos.md"), "grep -q '^## Provedor' " + DOC + "logistics-pipes-pedidos.md",
                     "grep -q '^## Fabricação' " + DOC + "logistics-pipes-pedidos.md", "grep -q '^## Mensagens' " + DOC + "logistics-pipes-pedidos.md")),
        dict(title="Pure rule: what a provider may give", type="contract", files="request/ExtractionMode, request/ProviderRule",
             text=("`ExtractionMode`: NORMAL, LEAVE_FIRST, LEAVE_LAST, LEAVE_FIRST_AND_LAST, LEAVE_ONE, with `next()` in that "
                   "cycle. `ProviderRule.available(List<Slot<K>> slotsInOrder, ExtractionMode mode, Set<K> filter, boolean "
                   "exclude, Map<K, Integer> reserved)` -> `Map<K, Integer>`: per item, what the inventory holds under the mode "
                   "(read `InventoryUtil` for exactly which stacks each mode leaves: \"first\" and \"last\" are stacks of THAT "
                   "item in slot order; LEAVE_ONE leaves one item in every stack), an empty filter lets everything through, a "
                   "filter keeps (include) or removes (exclude) its items, and the reserved amounts (orders accepted and not yet "
                   "sent) are subtracted, never below 0. `ProviderRule.takeFrom(slots, mode, K item)` -> the slot index one item "
                   "is taken from next, or -1. `SEND_PERIOD = 6`. `ProviderRuleTest`: one test per mode on the same three-stack "
                   "chest (expected counts stepped in jshell), `emptyFilterProvidesEverything`, `excludeRemovesTheListed`, "
                   "`reservedIsSubtracted`, `takeFromRespectsTheMode`."),
             acc=acc(has(TQ + "ProviderRuleTest.java"), junit("com.goodoldtimes.logisticspipes.request.ProviderRuleTest"))),
        dict(title="Pure rule: a request served by providers", type="contract", files="request/RequestRule (request, Provider, Promise, Result)",
             text=("`RequestRule.request(K item, int count, List<Provider<K>> providersInCostOrder, List<Crafter<K>> "
                   "craftersInCostOrder)` -> `Result<K>`: `boolean success`, `List<Promise<K>> promises` (who sends how many of "
                   "what, in the order they were made), `Map<K, Integer> missing` (insertion order), `boolean loop`. `Provider<K>`: "
                   "`UUID router()`, `int available(K item)` (already net of its reservations). Providers are asked in the given "
                   "order until the count is met; a provider never promises more than it has across the whole request tree (two "
                   "branches asking the same provider share its stock). With no crafter the request fails with `missing = "
                   "{item: what is left}` and no promise is kept (all or nothing, as the original: read `LogisticsTransaction`). "
                   "`RequestRuleTest`: `nearestProviderIsAskedFirst`, `twoProvidersShareARequest`, "
                   "`notEnoughFailsAndPromisesNothing`, `missingCountsWhatIsLeft`, `aProviderIsNeverPromisedTwice`."),
             acc=acc(has(TQ + "RequestRuleTest.java"), junit("com.goodoldtimes.logisticspipes.request.RequestRuleTest"))),
        dict(title="Pure rule: crafting inside a request", type="contract", files="request/CraftTemplate, RequestRule (Crafter, crafting branch)",
             text=("`CraftTemplate<K>(List<Input<K>> inputs, K result, int resultCount, @Nullable UUID satellite)`: `inputs` are "
                   "the 9 template slots in order (item + count, or empty); `static compact(List<Input<K>>)` merges equal items "
                   "into the first slot that holds them and closes the gaps, as the Import button does. `Crafter<K>`: `UUID "
                   "router()`, `CraftTemplate<K> template()`, `int extras(K item)` (results made and not yet claimed). What the "
                   "providers cannot give is crafted: extras first, then `ceil(left / resultCount)` crafts; each craft asks, for "
                   "each used slot, that slot's count as a sub-request delivered to the crafter, except slots 7, 8 and 9 (indexes "
                   "6 to 8) which are delivered to the satellite when the template has one; sub-requests may themselves be "
                   "crafted. Results beyond the need are extras of that crafter. More than 800 of one item promised by one crafter "
                   "in one request = `loop` (the request fails, nothing is kept). A failure lists every leaf that is missing. "
                   "`CraftRequestTest` (numbers stepped in jshell from `LogisticsManager.Request`): `craftsWhatProvidersLack`, "
                   "`extrasAreUsedBeforeCrafting`, `resultCountRoundsUpAndLeavesExtras`, `lastThreeSlotsGoToTheSatellite`, "
                   "`withoutSatelliteAllInputsGoToTheCrafter`, `nestedCraftingAsksItsOwnInputs`, `missingListsTheLeaves`, "
                   "`aRecipeThatNeedsItselfIsALoop`, `compactMergesEqualInputs`."),
             acc=acc(has(TQ + "CraftRequestTest.java"), junit("com.goodoldtimes.logisticspipes.request.CraftRequestTest"))),
    ]))

L = M + "logic/"
TL = T + "logic/"
LANES.append(dict(
    name="rlogic", wave=1, kind="structural",
    context=("Pure Java, package `com.goodoldtimes.logisticspipes.logic`: the small rules behind the screens and the supplier "
             "pipes. Items are a type parameter `K`. Consumers: lanes kit (ghost slots), supply, request and reqscreens. Screen "
             "texts are lang keys (lane base); nothing here formats a sentence except the short count text of the order grid."),
    refs=["krapht/gui/DummyContainer.java", "krapht/gui/DummySlot.java", "krapht/SimpleInventory.java", "buildcraft/krapht/logic/LogicSupplier.java",
          "buildcraft/krapht/logic/LogicLiquidSupplier.java", "buildcraft/krapht/logic/LogicBuilderSupplier.java", "buildcraft/krapht/gui/GuiOrderer.java",
          "buildcraft/logisticspipes/statistics/GuiStatistics.java", "buildcraft/krapht/pipes/PipeItemsRequestLogistics.java"],
    owns=[(DOC + "logistics-pipes-telas.md", 1), (L + "GhostSlots.java", 1), (L + "SupplierRule.java", 1), (L + "OrderList.java", 1),
          (L + "StatsHistory.java", 1), (TL + "GhostSlotsTest.java", 1), (TL + "SupplierRuleTest.java", 1), (TL + "OrderListTest.java", 1),
          (TL + "StatsHistoryTest.java", 1)],
    may="—", pair="—",
    items=[
        dict(title="Spec of the screens' rules and of the supplier", type="internal", files="docs/modpack/logistics-pipes-telas.md",
             text=("New doc in Portuguese, own words: `## Slots fantasma` (a table: hand empty or not, slot empty / same item / "
                   "other item, left or right button, with or without shift -> result; the limit per slot), `## Tela de pedido` "
                   "(sorting, 70 per page, how a count is abbreviated, the amount buttons, the wheel, the three filters), "
                   "`## Histórico` (a sample every 1200 ticks, 20 samples, not saved), `## Fornecedor` (every 100 ticks, the "
                   "formula, partial requests, the liquid version in whole containers), `## Telas` (one line per screen: size, "
                   "background file of lane assets, who writes it)."),
             acc=acc(has(DOC + "logistics-pipes-telas.md"), "grep -q '^## Slots fantasma' " + DOC + "logistics-pipes-telas.md",
                     "grep -q '^## Fornecedor' " + DOC + "logistics-pipes-telas.md", "grep -q '^## Tela de pedido' " + DOC + "logistics-pipes-telas.md")),
        dict(title="Pure rule: a click on a ghost slot", type="contract", files="logic/GhostSlots.click",
             text=("`GhostSlots.click(@Nullable Ghost<K> slot, @Nullable K carried, int carriedCount, boolean rightButton, boolean "
                   "shift, int limit)` -> the new `Ghost<K>(K item, int count)` or null (empty); the player's stack is never "
                   "touched. As `DummyContainer` decides: empty hand: left clears, right halves (shift + right doubles, at most "
                   "127 and the limit); an item on an empty slot: copies it with the carried count (right button: 1), capped at "
                   "the limit; the same item: right +1 (shift +10) up to the limit, left -1 (shift -10), reaching 0 clears; "
                   "another item: replaces. Limits used by the screens: 1, 64 and 127. Step the reference for the edge values. "
                   "`GhostSlotsTest`: one test per row of the doc's table plus `countNeverPassesTheLimit`, "
                   "`limitOneKeepsOne`, `doublingStopsAtOneHundredTwentySeven`."),
             acc=acc(has(TL + "GhostSlotsTest.java"), junit("com.goodoldtimes.logisticspipes.logic.GhostSlotsTest"))),
        dict(title="Pure rule: what a supplier asks for", type="contract", files="logic/SupplierRule (needed, attempts, containers)",
             text=("`SupplierRule.PERIOD = 100`. `needed(int wanted, int have, int onTheWay)` = wanted - have - onTheWay, never "
                   "below 0. `attempts(int needed, boolean partial)`: the amounts to request in turn until one succeeds: without "
                   "partial requests only the whole amount; with them the amount is halved (integer division) after each failure "
                   "down to 1 (read `LogicSupplier` for where exactly it stops; e.g. step 37 in jshell). `containers(long wanted, "
                   "long have, long perContainer, int onTheWay)` for the liquid supplier: the whole containers that still fit "
                   "under the wanted amount, minus those on the way, never below 0. `SupplierRuleTest`: "
                   "`neededSubtractsStockAndTransit`, `neededIsNeverNegative`, `withoutPartialOnlyTheWholeAmount`, "
                   "`partialHalvesDownToOne`, `containersAreWholeOnly`, `containersOnTheWayCount`."),
             acc=acc(has(TL + "SupplierRuleTest.java"), junit("com.goodoldtimes.logisticspipes.logic.SupplierRuleTest"))),
        dict(title="Pure rule: the order list", type="internal", files="logic/OrderList (sorted, page, pages, countText, step, Filter)",
             text=("`OrderList<K>`: built from `Entry<K>(K item, int available, boolean craftable)` and a `Comparator<K>` (the "
                   "game side passes registry-id order, the stand-in for the original's numeric id then damage); `Filter` BOTH, "
                   "CRAFT (craftable only), SUPPLY (available > 0 only) with `next()` in the button's cycle; `PAGE = 70` (10 "
                   "columns x 7 rows); `pages()` is at least 1; `page(int index)` returns that page's entries. `countText(int)`: "
                   "the short text drawn under an item (plain below a thousand, then K and M: step the reference's formatting "
                   "for 999, 1000, 1500, 999999, 1000000). `step(int amount, int delta)`: the amount buttons and the wheel "
                   "(-10, -1, +1, +10), never below 1. `OrderListTest`: `sortsByTheComparator`, `seventyPerPage`, "
                   "`emptyListHasOnePage`, `craftFilterKeepsCraftable`, `supplyFilterKeepsStocked`, `countTextAbbreviates`, "
                   "`amountNeverBelowOne`."),
             acc=acc(has(TL + "OrderListTest.java"), junit("com.goodoldtimes.logisticspipes.logic.OrderListTest"))),
        dict(title="Pure rule: the availability history", type="internal", files="logic/StatsHistory",
             text=("`StatsHistory<K>`: `PERIOD = 1200` ticks, `SAMPLES = 20`; `sample(Map<K, Integer> availableNow)` appends one "
                   "sample and forgets the oldest beyond 20; `series(K item)` -> the counts oldest to newest (0 where the item "
                   "was absent), always as long as the samples taken; `max(K item)`. Not saved. `StatsHistoryTest`: "
                   "`keepsTheLastTwenty`, `absentItemCountsZero`, `seriesIsOldestFirst`, `maxOfAnUnknownItemIsZero`."),
             acc=acc(has(TL + "StatsHistoryTest.java"), junit("com.goodoldtimes.logisticspipes.logic.StatsHistoryTest"))),
    ]))
