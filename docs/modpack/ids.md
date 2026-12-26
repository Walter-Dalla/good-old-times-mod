# Ids de registro

Tabela de todo id que o mod registra e as regras para dar nome a um id novo. Cada execução que registra algo acrescenta as suas linhas aqui; o teste `IdsDocTest` compara a tabela com o que o `runDatagen` gerou e fica vermelho quando falta uma linha.

## Parte 1: regras

1. **Espaço de nomes.** Todo id vive em `good-old-times:`. Nada é registrado no espaço `minecraft` nem no de outro mod.
2. **Nome genérico com prefixo do mod.** Um id que seria só um substantivo genérico que dois mods recriados compartilham leva a palavra do mod como prefixo: bomba, chave inglesa, motor, tanque, bateria, painel solar, cano, filtro, relé, baú, gerador, transformador, fornalha (`buildcraft_wrench`, `ic2_pump`). Os demais ficam com o nome simples, como `iron_chest` e `tin_ingot`: o qualificativo já distingue.
3. **Id não muda.** Um id, depois do merge, nunca é renomeado: os mundos salvos guardam o id e perderiam o bloco ou o item. Única exceção: os três discos do Portal Gun (`still_alive`, `radio_loop` e `want_you_gone`) foram renomeados por ordem do dono em 2026-12-23, e os discos de mundos anteriores se perdem.
4. **Blocos** se registram por `CoreBlocks.register(path, fábrica, propriedades, ferramenta, nível)`, que anota a ferramenta e o nível; o datagen escreve `minecraft:mineable/*` e `minecraft:needs_*_tool` a partir dessa anotação. Itens e itens de bloco se registram por `CoreItems.register`.
5. **Etiquetas de bloco e de item** só por `CoreData.blockTag` e `CoreData.itemTag`, chamados do `addProviders` do mod; nunca um provedor de etiquetas próprio. Motivo, medido: um segundo provedor de etiquetas do mesmo registro faz o `runDatagen` parar com `Duplicate provider` ou, com outro nome, sobrescreve em silêncio o arquivo que o primeiro escreveu.
6. **Todo outro provedor** do datagen (receitas, loot, modelos) tem o seu `getName()` próprio, com o nome do mod (`"Iron Chests recipes"`, `"Core loot"`).
7. **Geração de mundo** (features de minério, placed features, modificadores de bioma) só pelas três filas de `CoreData`: `features`, `placedFeatures` e `biomeModifiers`. O único escritor é o provedor `"Core worldgen"`. As filas são preenchidas no inicializador estático de `CoreData`, porque o Fabric monta os registros antes de chamar `onInitializeDataGenerator`: um `<Mod>Data` com minérios escreve um `static void worldgen()` que chama as filas e acrescenta uma linha chamando-o nesse inicializador.
8. **Quatro pontos de entrada por mod**, cada um na sua pasta:
   - comum: `com.goodoldtimes.<mod>.<Mod>.register()`, chamado de `GoodOldTimes.onInitialize`;
   - cliente: `com.goodoldtimes.client.<mod>.<Mod>Client.register()`, chamado de `GoodOldTimesClient.onInitializeClient`;
   - datagen: `com.goodoldtimes.client.datagen.<Mod>Data.addProviders(pack)`, chamado de `GoodOldTimesDataGenerator`;
   - gametest: `com.goodoldtimes.gametest.<Mod>GameTests`, listado em `src/gametest/resources/fabric.mod.json`.

   As texturas originais de um mod são cortadas pelas tabelas de `tools/tables/sprites/`; as que continuam desenhadas ficam em `tools/textures/<mod>.py` (`docs/modpack/texturas/README.md`). A especificação fica em `docs/modpack/<mod>.md`.

   O IndustrialCraft 2 é dividido por área. A especificação fica em `industrialcraft-2.md` (rede de EU), `industrialcraft-2-materiais.md`, `industrialcraft-2-maquinas.md`, `industrialcraft-2-geradores.md`, `industrialcraft-2-recursos.md`, `industrialcraft-2-itens.md` (carga e baterias), `industrialcraft-2-ferramentas.md`, `industrialcraft-2-armaduras.md`, `industrialcraft-2-explosivos.md`, `industrialcraft-2-mineracao.md`, `industrialcraft-2-aparelhos.md`, `industrialcraft-2-terraformador.md`, `industrialcraft-2-pessoais.md`, `industrialcraft-2-construcao.md`, `industrialcraft-2-espuma.md`, `industrialcraft-2-reator.md`, `industrialcraft-2-plantacoes.md`, `industrialcraft-2-bebidas.md` e `industrialcraft-2-conquistas.md`. Além dos quatro pontos de entrada acima, ele tem um arquivo de registro (`Ic2Resources`, `Ic2Materials`, `Ic2Machines`, `Ic2Generators`, `Ic2ElectricItems`, `Ic2Tools`, `Ic2Armor`, `Ic2Keys`, `Ic2Laser`, `Ic2Explosives`, `Ic2Mining`, `Ic2Devices`, `Ic2Terraformer`, `Ic2Personal`, `Ic2Construction`, `Ic2Foam`, `Ic2Reactor`, `Ic2Crops`, `Ic2Brewing`, `Ic2Advancements`, chamados de `Ic2.register()`), um de datagen (`Ic2ResourcesData`, `Ic2MaterialsData`, `Ic2MachinesData`, `Ic2GeneratorsData`, mais `Ic2CraftingData` para as receitas de bancada, e `Ic2ItemsData`, `Ic2ToolsData`, `Ic2ArmorData`, `Ic2LaserData`, `Ic2ExplosivesData`, `Ic2MiningData`, `Ic2DevicesData`, `Ic2TerraformerData`, `Ic2PersonalData`, `Ic2ConstructionData`, `Ic2FoamData`, `Ic2ReactorData`, `Ic2CropsData`, `Ic2BrewingData`, `Ic2AdvancementsData`, chamados de `Ic2Data.addProviders`), um de cliente (`Ic2MachinesClient`, `Ic2GeneratorsClient`, `Ic2ItemsClient`, `Ic2ExplosivesClient`, `Ic2MiningClient`, `Ic2PersonalClient`, `Ic2ReactorClient`, `Ic2CropsClient`, chamados de `Ic2Client.register()`) e um de gametest (`Ic2ResourceGameTests`, `Ic2MaterialGameTests`, `Ic2MachineGameTests`, `Ic2GeneratorGameTests`, `Ic2ItemGameTests`, `Ic2ToolGameTests`, `Ic2ArmorGameTests`, `Ic2LaserGameTests`, `Ic2ExplosiveGameTests`, `Ic2MiningGameTests`, `Ic2DeviceGameTests`, `Ic2TerraformerGameTests`, `Ic2PersonalGameTests`, `Ic2ConstructionGameTests`, `Ic2FoamGameTests`, `Ic2ReactorGameTests`, `Ic2CropGameTests`, `Ic2BrewingGameTests`, `Ic2AdvancementGameTests`, listados logo depois de `Ic2GameTests`) por área. Os ids de cada área vão na tabela com o título da área, abaixo da tabela principal.

   O BuildCraft também é dividido por área, como o IC2: os canos têm o arquivo de registro `BuildCraftTransport` (chamado de `BuildCraft.register()`), o de datagen `BuildCraftTransportData` (chamado de `BuildCraftData.addProviders`) e quatro de gametest (`BuildCraftTransportGameTests`, `BuildCraftItemPipeGameTests`, `BuildCraftFluidPipeGameTests`, `BuildCraftPowerPipeGameTests`, listados logo depois de `BuildCraftGameTests`); a especificação fica em `buildcraft-energia.md`, `buildcraft-canos.md` e `buildcraft-canos-fluidos-energia.md`. A área de fábrica tem os arquivos de registro `BuildCraftFactory` e `BuildCraftFactoryMachines`, o de datagen `BuildCraftFactoryData`, dois de gametest (`BuildCraftFactoryGameTests` e `BuildCraftFactoryMachineGameTests`) e a especificação em `buildcraft-fabrica.md`, `buildcraft-pedreira.md` e `buildcraft-fabrica-maquinas.md`.
   As áreas de construtores e portões seguem o mesmo molde. A de construtores tem o arquivo de registro `BuildCraftBuilders` (marcos e preenchedor), o de cliente `BuildCraftBuildersClient`, o de datagen `BuildCraftBuildersData`, dois de gametest (`BuildCraftMarkGameTests` e `BuildCraftFillerGameTests`) e a especificação em `buildcraft-marcos.md` e `buildcraft-preenchedor.md`. A de plantas tem `BuildCraftBlueprints` (molde, planta, mesa do arquiteto, construtor, biblioteca e armazém), `BuildCraftBlueprintsClient`, `BuildCraftBlueprintsData`, dois de gametest (`BuildCraftBlueprintGameTests` e `BuildCraftBuilderGameTests`) e a especificação em `buildcraft-plantas.md`. A de silício tem `BuildCraftSilicon` (laser, mesa de montagem, chips e tipo de receita), `BuildCraftSiliconClient`, `BuildCraftSiliconData`, o gametest `BuildCraftSiliconGameTests` e a especificação em `buildcraft-silicio.md`. A de portões tem `BuildCraftGates` (fios de cano, portões e menu do portão), `BuildCraftGatesClient`, os dados em `BuildCraftSiliconData`, o gametest `BuildCraftGateGameTests` e a especificação em `buildcraft-portoes.md`.
   O Forestry também é dividido por área: os arquivos de registro `ForestryResources`, `ForestryItems`, `ForestryFluids`, `ForestryEnergy`, `ForestryGenerator`, `ForestryContainers`, `ForestryRecipes`, `ForestryBottling`, `ForestryBrewing`, `ForestryWorkshop`, `ForestrySoil`, `ForestryPlanters`, `ForestryHarvesters` e `ForestryMills` (chamados de `Forestry.register()`), os de datagen `ForestryEnergyData`, `ForestryGeneratorData`, `ForestryContainersData`, `ForestryRecipesData`, `ForestryBottlingData`, `ForestryBrewingData`, `ForestryWorkshopData`, `ForestrySoilData`, `ForestryPlantersData`, `ForestryHarvestersData` e `ForestryMillsData` (chamados de `ForestryData.addProviders`), os gametests `ForestryEnergyGameTests` (listado logo depois de `ForestryGameTests`), `ForestryGeneratorGameTests` (logo depois de `ForestryEnergyGameTests`), `ForestryContainersGameTests`, `ForestryRecipesGameTests`, `ForestryBottlingGameTests`, `ForestryBrewingGameTests`, `ForestryWorkshopGameTests`, `ForestryFarmGameTests`, `ForestryPlanterGameTests`, `ForestryHarvesterGameTests` e `ForestryMillGameTests` (nessa ordem, depois de `ForestryGeneratorGameTests`), os arquivos de cliente `ForestryBottlingClient`, `ForestryBrewingClient`, `ForestryWorkshopClient` e `ForestryFarmsClient` e a especificação em `forestry.md`, `forestry-energia.md`, `forestry-liquidos.md`, `forestry-fermentacao.md`, `forestry-oficina.md`, `forestry-cultivo.md`, `forestry-fazendas.md`, `forestry-colhedores.md` e `forestry-moinhos.md`. As abelhas, mochilas, caixas e equipamento acrescentam os arquivos de registro `ForestryBeeProducts`, `ForestryBees`, `ForestryApiary`, `ForestryApiarist`, `ForestryBackpacks`, `ForestryCrates` e `ForestryGear` (chamados de `Forestry.register()`), os de datagen `ForestryBeeProductsData`, `ForestryBeesData`, `ForestryApiaryData`, `ForestryApiaristData`, `ForestryBackpacksData`, `ForestryCratesData` e `ForestryGearData` (chamados de `ForestryData.addProviders`), os gametests `ForestryHiveGameTests`, `ForestryApiaryGameTests`, `ForestryApiaristGameTests`, `ForestryBeeFlowGameTests`, `ForestryBackpackGameTests`, `ForestryGearGameTests` e `ForestryTriggerGameTests` e os arquivos de cliente `ForestryBeesClient`, `ForestryApiaristClient` e `ForestryStorageClient`.
   O Portal Gun também é dividido por área: os arquivos de registro `PortalGunGrab`, `PortalGunGear`, `PortalGunFixtures`, `PortalGunCubes`, `PortalGunEnergy` e `PortalGunTurrets` (chamados de `PortalGun.register()`), os de cliente `PortalGunGearClient`, `PortalGunFixturesClient`, `PortalGunCubesClient`, `PortalGunPelletClient`, `PortalGunBeamClient` e `PortalGunTurretsClient` (chamados de `PortalGunClient.register()`), os de datagen `PortalGunGearData`, `PortalGunFixturesData`, `PortalGunCubesData`, `PortalGunEnergyData` e `PortalGunTurretsData` (chamados de `PortalGunData.addProviders`), os gametests `PortalGunGrabGameTests`, `PortalGunGearGameTests`, `PortalGunFixturesGameTests`, `PortalGunCheckpointGameTests`, `PortalGunCubesGameTests`, `PortalGunEnergyGameTests`, `PortalGunTurretsGameTests`, `PortalGunLinksGameTests` e `PortalGunFlowGameTests` (nessa ordem, listados logo depois de `PortalGunGameTests`), a classe de item compartilhada `PlacedDeviceItem`, as especificações em `portal-gun.md`, `portal-gun-portais.md`, `portal-gun-dispositivos.md`, `portal-gun-energia.md` e `portal-gun-torretas.md`, as texturas em `tools/textures/portalgun.py`, `portalgun_devices.py`, `portalgun_entities.py` e `portalgun_turrets.py` e os sons em `tools/import-portalgun-sounds.py`.
   O RedPower 2 é dividido por área, como o IC2: os arquivos de registro `RedPowerMaterials`, `RedPowerOres`, `RedPowerStone`, `RedPowerPlants`, `RedPowerTools`, `RedPowerPaint`, `RedPowerAlloy`, `RedPowerLighting`, `RedPowerMicro`, `RedPowerCutting`, `RedPowerSaws`, `RedPowerHandTools` e `RedPowerBench` (chamados de `RedPower.register()`), os de datagen `RedPower<Área>Data` mais `RedPowerTweaksData` (chamados de `RedPowerData.addProviders`), os de cliente `RedPowerMicroClient` e `RedPowerBenchClient`, os gametests `RedPower<Área>GameTests` (dezenove classes, fixadas por `EntryPointsTest.REDPOWER_AREA_GAMETESTS`), a especificação em `redpower-2.md` e `redpower-2-<área>.md` e os sprites cortados por `tools/cut-sprites.py`.
   O Wireless Redstone é dividido por área: os arquivos de registro `WirelessItems`, `WirelessFrequency`, `WirelessWorld`, `WirelessDevices`, `WirelessSniffers`, `WirelessMaps` e `WirelessEntities` (chamados de `WirelessRedstone.register()`), os de cliente `Wireless<Área>Client`, os de datagen `Wireless<Área>Data` (chamados de `WirelessRedstoneData.addProviders`), treze classes de gametest `Wireless<Assunto>GameTests`, as regras em Java puro em `wirelessredstone.ether` e a especificação em `wireless-redstone.md`.
   O Logistics Pipes é dividido por área: os arquivos de registro `LogisticsBlocks`, `LogisticsItems`, `LogisticsRequesting`, `LogisticsCrafting`, `LogisticsSupplying`, `LogisticsChassis` e `LogisticsGates` (chamados de `LogisticsPipes.register()`), os de cliente `LogisticsCoreClient`, `LogisticsRequestingClient`, `LogisticsCraftingClient`, `LogisticsSupplyingClient` e `LogisticsChassisClient`, os de datagen `LogisticsBlocksData` e `LogisticsItemsData`, os gametests `LogisticsNetworkGameTests`, `LogisticsKitGameTests`, `LogisticsTransportGameTests`, `LogisticsRequestGameTests`, `LogisticsCraftGameTests`, `LogisticsSupplyGameTests`, `LogisticsChassisGameTests` e `LogisticsModuleGameTests`, e a especificação em `logistics-pipes.md` (índice) e `logistics-pipes-roteamento.md`, `-transporte.md`, `-pedidos.md`, `-telas.md` e `-chassis.md`.
   O Equivalent Exchange 2 é dividido por área: os arquivos de registro `Ee2Materials`, `Ee2Emc`, `Ee2Klein`, `Ee2Power`, `Ee2Passive`, `Ee2Tablet`, `Ee2Stone`, `Ee2Chest` e `Ee2Bag` (chamados de `Ee2.register()`, depois de `Ee2Components` e `Ee2Sounds`), os de cliente `Ee2EmcClient`, `Ee2PowerClient`, `Ee2TabletClient`, `Ee2StoneClient`, `Ee2ChestClient` e `Ee2BagClient` (chamados de `Ee2Client.register()`), os de datagen `Ee2MaterialsData`, `Ee2EmcData`, `Ee2KleinData`, `Ee2PowerData`, `Ee2PassiveData`, `Ee2TabletData`, `Ee2StoneData`, `Ee2ChestData` e `Ee2BagData` (chamados de `Ee2Data.addProviders`), os gametests `Ee2EmcGameTests`, `Ee2KleinGameTests`, `Ee2PowerGameTests`, `Ee2TabletGameTests`, `Ee2StoneGameTests`, `Ee2ChestGameTests`, `Ee2BagGameTests` e `Ee2FlowGameTests` (nessa ordem, listados logo depois de `Ee2GameTests`) e a especificação em `equivalent-exchange-2.md` e `equivalent-exchange-2-<área>.md`. As máquinas e os itens de poder acrescentam os arquivos de registro `Ee2Energy`, `Ee2Machines`, `Ee2Pedestal`, `Ee2Torch`, `Ee2Nova`, `Ee2Tools`, `Ee2Armor`, `Ee2Elements`, `Ee2Rings` e `Ee2Devices` (depois de `Ee2Bag`, nessa ordem), os de cliente `Ee2<Área>Client` e os de datagen `Ee2<Área>Data` das mesmas áreas, e os gametests `Ee2EnergyGameTests`, `Ee2MachineGameTests`, `Ee2PedestalGameTests`, `Ee2TorchGameTests`, `Ee2NovaGameTests`, `Ee2ToolGameTests`, `Ee2ArmorGameTests`, `Ee2ElementGameTests`, `Ee2RingGameTests`, `Ee2DeviceGameTests`, `Ee2AreaGameTests`, `Ee2PedestalEffectGameTests` e `Ee2FinishFlowGameTests` (nessa ordem, depois de `Ee2FlowGameTests`), com os auxiliares comuns em `Ee2FinishKit`.
9. **Cada execução acrescenta as suas linhas** na tabela abaixo, no mesmo commit do registro.

## Parte 2: tabela

Tipo: `item`, `bloco`, `entidade de bloco`, `menu`, `aba criativa`, `feature`, `placed feature`, `modificador de bioma`, `tipo de dano`, `tipo de receita`, `fluido`, `tipo de ticket`, `encantamento`. Um id que é bloco e item tem duas linhas. Pacote: o de `com.goodoldtimes` que registra o id. Execução: o plano que o criou.

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ironchests` | aba criativa | `core` | technical-fixes |
| `good-old-times:ic2` | aba criativa | `core` | technical-fixes |
| `good-old-times:advancedmachines` | aba criativa | `core` | technical-fixes |
| `good-old-times:compactsolars` | aba criativa | `core` | technical-fixes |
| `good-old-times:buildcraft_core` | aba criativa | `core` | technical-fixes |
| `good-old-times:buildcraft_builders` | aba criativa | `core` | technical-fixes |
| `good-old-times:buildcraft_energy` | aba criativa | `core` | technical-fixes |
| `good-old-times:buildcraft_factory` | aba criativa | `core` | technical-fixes |
| `good-old-times:buildcraft_transport` | aba criativa | `core` | technical-fixes |
| `good-old-times:buildcraft_silicon` | aba criativa | `core` | technical-fixes |
| `good-old-times:logisticspipes` | aba criativa | `core` | technical-fixes |
| `good-old-times:forestry` | aba criativa | `core` | technical-fixes |
| `good-old-times:redpower_core` | aba criativa | `core` | technical-fixes |
| `good-old-times:redpower_world` | aba criativa | `core` | technical-fixes |
| `good-old-times:redpower_lighting` | aba criativa | `core` | technical-fixes |
| `good-old-times:redpower_wiring` | aba criativa | `core` | redpower-signals |
| `good-old-times:redpower_logic` | aba criativa | `core` | redpower-signals |
| `good-old-times:redpower_machine` | aba criativa | `core` | redpower-machines |
| `good-old-times:redpower_control` | aba criativa | `core` | redpower-machines |
| `good-old-times:wireless_redstone` | aba criativa | `core` | redpower-microblocks |
| `good-old-times:enderstorage` | aba criativa | `core` | technical-fixes |
| `good-old-times:portalgun` | aba criativa | `core` | technical-fixes |
| `good-old-times:musicbox` | aba criativa | `core` | technical-fixes |
| `good-old-times:equivalentexchange` | aba criativa | `core` | ee2-transmutation |
| `good-old-times:silver_ingot` | item | `core` | pending-001-014 |
| `good-old-times:tin_ore` | bloco | `core` | core-foundation |
| `good-old-times:tin_ore` | item | `core` | core-foundation |
| `good-old-times:tin_block` | bloco | `core` | core-foundation |
| `good-old-times:tin_block` | item | `core` | core-foundation |
| `good-old-times:tin_ingot` | item | `core` | core-foundation |
| `good-old-times:bronze_ingot` | item | `core` | core-foundation |
| `good-old-times:ore_tin` | feature | `core` | core-foundation |
| `good-old-times:ore_tin_large` | feature | `core` | core-foundation |
| `good-old-times:ore_tin` | placed feature | `core` | core-foundation |
| `good-old-times:ore_tin_large` | placed feature | `core` | core-foundation |
| `good-old-times:add_tin_ore` | modificador de bioma | `core` | core-foundation |
| `good-old-times:iron_chest` | bloco | `ironchests` | pending-001-014 |
| `good-old-times:iron_chest` | item | `ironchests` | pending-001-014 |
| `good-old-times:iron_chest` | menu | `ironchests` | pending-001-014 |
| `good-old-times:iron_chest` | entidade de bloco | `ironchests` | pending-001-014 |
| `good-old-times:gold_chest` | bloco | `ironchests` | pending-001-014 |
| `good-old-times:gold_chest` | item | `ironchests` | pending-001-014 |
| `good-old-times:gold_chest` | menu | `ironchests` | pending-001-014 |
| `good-old-times:diamond_chest` | bloco | `ironchests` | pending-001-014 |
| `good-old-times:diamond_chest` | item | `ironchests` | pending-001-014 |
| `good-old-times:diamond_chest` | menu | `ironchests` | pending-001-014 |
| `good-old-times:silver_chest` | bloco | `ironchests` | pending-001-014 |
| `good-old-times:silver_chest` | item | `ironchests` | pending-001-014 |
| `good-old-times:silver_chest` | menu | `ironchests` | pending-001-014 |
| `good-old-times:crystal_chest` | bloco | `ironchests` | pending-001-014 |
| `good-old-times:crystal_chest` | item | `ironchests` | pending-001-014 |
| `good-old-times:crystal_chest` | menu | `ironchests` | pending-001-014 |
| `good-old-times:iron_to_gold_chest_upgrade` | item | `ironchests` | pending-001-014 |
| `good-old-times:gold_to_diamond_chest_upgrade` | item | `ironchests` | pending-001-014 |
| `good-old-times:copper_to_silver_chest_upgrade` | item | `ironchests` | pending-001-014 |
| `good-old-times:silver_to_gold_chest_upgrade` | item | `ironchests` | pending-001-014 |
| `good-old-times:copper_to_iron_chest_upgrade` | item | `ironchests` | pending-001-014 |
| `good-old-times:diamond_to_crystal_chest_upgrade` | item | `ironchests` | pending-001-014 |
| `good-old-times:batbox` | bloco | `ic2` | ic2-energy |
| `good-old-times:batbox` | item | `ic2` | ic2-energy |
| `good-old-times:mfe` | bloco | `ic2` | ic2-energy |
| `good-old-times:mfe` | item | `ic2` | ic2-energy |
| `good-old-times:mfsu` | bloco | `ic2` | ic2-energy |
| `good-old-times:mfsu` | item | `ic2` | ic2-energy |
| `good-old-times:eu_storage` | entidade de bloco | `ic2` | ic2-energy |
| `good-old-times:eu_storage` | menu | `ic2` | ic2-energy |
| `good-old-times:lv_transformer` | bloco | `ic2` | ic2-energy |
| `good-old-times:lv_transformer` | item | `ic2` | ic2-energy |
| `good-old-times:mv_transformer` | bloco | `ic2` | ic2-energy |
| `good-old-times:mv_transformer` | item | `ic2` | ic2-energy |
| `good-old-times:hv_transformer` | bloco | `ic2` | ic2-energy |
| `good-old-times:hv_transformer` | item | `ic2` | ic2-energy |
| `good-old-times:eu_transformer` | entidade de bloco | `ic2` | ic2-energy |
| `good-old-times:copper_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:copper_cable` | item | `ic2` | ic2-energy |
| `good-old-times:uninsulated_copper_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:uninsulated_copper_cable` | item | `ic2` | ic2-energy |
| `good-old-times:gold_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:gold_cable` | item | `ic2` | ic2-energy |
| `good-old-times:insulated_gold_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:insulated_gold_cable` | item | `ic2` | ic2-energy |
| `good-old-times:double_insulated_gold_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:double_insulated_gold_cable` | item | `ic2` | ic2-energy |
| `good-old-times:hv_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:hv_cable` | item | `ic2` | ic2-energy |
| `good-old-times:insulated_hv_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:insulated_hv_cable` | item | `ic2` | ic2-energy |
| `good-old-times:double_insulated_hv_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:double_insulated_hv_cable` | item | `ic2` | ic2-energy |
| `good-old-times:quad_insulated_hv_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:quad_insulated_hv_cable` | item | `ic2` | ic2-energy |
| `good-old-times:glass_fibre_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:glass_fibre_cable` | item | `ic2` | ic2-energy |
| `good-old-times:ultra_low_current_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:ultra_low_current_cable` | item | `ic2` | ic2-energy |
| `good-old-times:eu_detector_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:eu_detector_cable` | item | `ic2` | ic2-energy |
| `good-old-times:eu_splitter_cable` | bloco | `ic2` | ic2-energy |
| `good-old-times:eu_splitter_cable` | item | `ic2` | ic2-energy |
| `good-old-times:eu_cable` | entidade de bloco | `ic2` | ic2-energy |
| `good-old-times:eu_detector_cable` | entidade de bloco | `ic2` | ic2-energy |
| `good-old-times:eu_splitter_cable` | entidade de bloco | `ic2` | ic2-energy |
| `good-old-times:electricity` | tipo de dano | `ic2` | ic2-energy |

### IC2: materiais

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:coal_dust` | item | `ic2` | ic2-machines |
| `good-old-times:iron_dust` | item | `ic2` | ic2-machines |
| `good-old-times:gold_dust` | item | `ic2` | ic2-machines |
| `good-old-times:copper_dust` | item | `ic2` | ic2-machines |
| `good-old-times:tin_dust` | item | `ic2` | ic2-machines |
| `good-old-times:bronze_dust` | item | `ic2` | ic2-machines |
| `good-old-times:silver_dust` | item | `ic2` | ic2-machines |
| `good-old-times:clay_dust` | item | `ic2` | ic2-machines |
| `good-old-times:small_iron_dust` | item | `ic2` | ic2-machines |
| `good-old-times:hydrated_coal_dust` | item | `ic2` | ic2-machines |
| `good-old-times:refined_iron_ingot` | item | `ic2` | ic2-machines |
| `good-old-times:mixed_metal_ingot` | item | `ic2` | ic2-machines |
| `good-old-times:uranium_ingot` | item | `ic2` | ic2-machines |
| `good-old-times:electronic_circuit` | item | `ic2` | ic2-machines |
| `good-old-times:advanced_circuit` | item | `ic2` | ic2-machines |
| `good-old-times:advanced_alloy` | item | `ic2` | ic2-machines |
| `good-old-times:carbon_fibre` | item | `ic2` | ic2-machines |
| `good-old-times:carbon_mesh` | item | `ic2` | ic2-machines |
| `good-old-times:carbon_plate` | item | `ic2` | ic2-machines |
| `good-old-times:coal_ball` | item | `ic2` | ic2-machines |
| `good-old-times:compressed_coal_ball` | item | `ic2` | ic2-machines |
| `good-old-times:coal_chunk` | item | `ic2` | ic2-machines |
| `good-old-times:plantball` | item | `ic2` | ic2-machines |
| `good-old-times:compressed_plants` | item | `ic2` | ic2-machines |
| `good-old-times:hydrated_coal` | item | `ic2` | ic2-machines |
| `good-old-times:scrap` | item | `ic2` | ic2-machines |
| `good-old-times:scrap_box` | item | `ic2` | ic2-machines |
| `good-old-times:uu_matter` | item | `ic2` | ic2-machines |
| `good-old-times:iridium_ore` | item | `ic2` | ic2-machines |
| `good-old-times:overclocker_upgrade` | item | `ic2` | ic2-machines |
| `good-old-times:transformer_upgrade` | item | `ic2` | ic2-machines |
| `good-old-times:energy_storage_upgrade` | item | `ic2` | ic2-machines |
| `good-old-times:machine_block` | bloco | `ic2` | ic2-machines |
| `good-old-times:machine_block` | item | `ic2` | ic2-machines |
| `good-old-times:advanced_machine_block` | bloco | `ic2` | ic2-machines |
| `good-old-times:advanced_machine_block` | item | `ic2` | ic2-machines |
| `good-old-times:empty_cell` | item | `ic2` | ic2-machines |
| `good-old-times:water_cell` | item | `ic2` | ic2-machines |
| `good-old-times:lava_cell` | item | `ic2` | ic2-machines |
| `good-old-times:hydrated_coal_cell` | item | `ic2` | ic2-machines |
| `good-old-times:bio_cell` | item | `ic2` | ic2-machines |
| `good-old-times:coalfuel_cell` | item | `ic2` | ic2-machines |
| `good-old-times:biofuel_cell` | item | `ic2` | ic2-machines |
| `good-old-times:electrolyzed_water_cell` | item | `ic2` | ic2-machines |
| `good-old-times:coolant_cell` | item | `ic2` | ic2-machines |
| `good-old-times:tin_can` | item | `ic2` | ic2-machines |
| `good-old-times:filled_tin_can` | item | `ic2` | ic2-machines |

Tabela de saque da área: `good-old-times:gameplay/scrap_box` (a lista da caixa de sucata, `ScrapboxItem.LOOT`, pacote `ic2`, execução ic2-machines). Fica fora da tabela porque "tabela de saque" não é um dos tipos que o `IdsDocTest` conhece.

### IC2: recursos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:rubber_wood` | bloco | `ic2` | ic2-machines |
| `good-old-times:rubber_wood` | item | `ic2` | ic2-machines |
| `good-old-times:rubber_leaves` | bloco | `ic2` | ic2-machines |
| `good-old-times:rubber_leaves` | item | `ic2` | ic2-machines |
| `good-old-times:rubber_sapling` | bloco | `ic2` | ic2-machines |
| `good-old-times:rubber_sapling` | item | `ic2` | ic2-machines |
| `good-old-times:sticky_resin` | item | `ic2` | ic2-machines |
| `good-old-times:treetap` | item | `ic2` | ic2-machines |
| `good-old-times:rubber` | item | `ic2` | ic2-machines |
| `good-old-times:resin_sheet` | bloco | `ic2` | ic2-machines |
| `good-old-times:rubber_tree` | feature | `ic2` | ic2-machines |
| `good-old-times:rubber_tree_taiga` | placed feature | `ic2` | ic2-machines |
| `good-old-times:rubber_tree_forest` | placed feature | `ic2` | ic2-machines |
| `good-old-times:rubber_tree_swamp` | placed feature | `ic2` | ic2-machines |
| `good-old-times:add_rubber_tree_taiga` | modificador de bioma | `ic2` | ic2-machines |
| `good-old-times:add_rubber_tree_forest` | modificador de bioma | `ic2` | ic2-machines |
| `good-old-times:add_rubber_tree_jungle` | modificador de bioma | `ic2` | ic2-machines |
| `good-old-times:add_rubber_tree_swamp` | modificador de bioma | `ic2` | ic2-machines |
| `good-old-times:uranium_ore` | bloco | `ic2` | ic2-machines |
| `good-old-times:uranium_ore` | item | `ic2` | ic2-machines |
| `good-old-times:uranium_drop` | item | `ic2` | ic2-machines |
| `good-old-times:ore_uranium` | feature | `ic2` | ic2-machines |
| `good-old-times:ore_uranium` | placed feature | `ic2` | ic2-machines |
| `good-old-times:add_uranium_ore` | modificador de bioma | `ic2` | ic2-machines |

### IC2: máquinas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:macerating` | tipo de receita | `ic2` | ic2-machines |
| `good-old-times:extracting` | tipo de receita | `ic2` | ic2-machines |
| `good-old-times:compressing` | tipo de receita | `ic2` | ic2-machines |
| `good-old-times:macerator` | bloco | `ic2` | ic2-machines |
| `good-old-times:macerator` | item | `ic2` | ic2-machines |
| `good-old-times:extractor` | bloco | `ic2` | ic2-machines |
| `good-old-times:extractor` | item | `ic2` | ic2-machines |
| `good-old-times:compressor` | bloco | `ic2` | ic2-machines |
| `good-old-times:compressor` | item | `ic2` | ic2-machines |
| `good-old-times:electric_furnace` | bloco | `ic2` | ic2-machines |
| `good-old-times:electric_furnace` | item | `ic2` | ic2-machines |
| `good-old-times:recycler` | bloco | `ic2` | ic2-machines |
| `good-old-times:recycler` | item | `ic2` | ic2-machines |
| `good-old-times:electric_machine` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:electric_machine` | menu | `ic2` | ic2-machines |
| `good-old-times:iron_furnace` | bloco | `ic2` | ic2-machines |
| `good-old-times:iron_furnace` | item | `ic2` | ic2-machines |
| `good-old-times:iron_furnace` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:iron_furnace` | menu | `ic2` | ic2-machines |
| `good-old-times:induction_furnace` | bloco | `ic2` | ic2-machines |
| `good-old-times:induction_furnace` | item | `ic2` | ic2-machines |
| `good-old-times:induction_furnace` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:induction_furnace` | menu | `ic2` | ic2-machines |
| `good-old-times:canning_machine` | bloco | `ic2` | ic2-machines |
| `good-old-times:canning_machine` | item | `ic2` | ic2-machines |
| `good-old-times:canning_machine` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:canning_machine` | menu | `ic2` | ic2-machines |
| `good-old-times:electrolyzer` | bloco | `ic2` | ic2-machines |
| `good-old-times:electrolyzer` | item | `ic2` | ic2-machines |
| `good-old-times:electrolyzer` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:electrolyzer` | menu | `ic2` | ic2-machines |
| `good-old-times:mass_fabricator` | bloco | `ic2` | ic2-machines |
| `good-old-times:mass_fabricator` | item | `ic2` | ic2-machines |
| `good-old-times:mass_fabricator` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:mass_fabricator` | menu | `ic2` | ic2-machines |

### IC2: geradores

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ic2_generator` | bloco | `ic2` | ic2-machines |
| `good-old-times:ic2_generator` | item | `ic2` | ic2-machines |
| `good-old-times:ic2_generator` | menu | `ic2` | ic2-machines |
| `good-old-times:ic2_generator` | entidade de bloco | `ic2` | ic2-machines |
| `good-old-times:geothermal_generator` | bloco | `ic2` | ic2-machines |
| `good-old-times:geothermal_generator` | item | `ic2` | ic2-machines |
| `good-old-times:geothermal_generator` | menu | `ic2` | ic2-machines |
| `good-old-times:water_mill` | bloco | `ic2` | ic2-machines |
| `good-old-times:water_mill` | item | `ic2` | ic2-machines |
| `good-old-times:water_mill` | menu | `ic2` | ic2-machines |
| `good-old-times:ic2_solar_panel` | bloco | `ic2` | ic2-machines |
| `good-old-times:ic2_solar_panel` | item | `ic2` | ic2-machines |
| `good-old-times:ic2_solar_panel` | menu | `ic2` | ic2-machines |
| `good-old-times:wind_mill` | bloco | `ic2` | ic2-machines |
| `good-old-times:wind_mill` | item | `ic2` | ic2-machines |
| `good-old-times:wind_mill` | menu | `ic2` | ic2-machines |

### IC2: itens elétricos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:re_battery` | item | `ic2` | ic2-electric-items |
| `good-old-times:energy_crystal` | item | `ic2` | ic2-electric-items |
| `good-old-times:lapotron_crystal` | item | `ic2` | ic2-electric-items |
| `good-old-times:single_use_battery` | item | `ic2` | ic2-electric-items |
| `good-old-times:electric_shaped` | tipo de receita | `ic2` | ic2-electric-items |

Componente de dados da área: `good-old-times:charge` (a carga de um item elétrico, um inteiro; `Ic2Electric.CHARGE`, pacote `ic2`, execução ic2-electric-items). Fica fora da tabela porque "componente" não é um dos tipos que o `IdsDocTest` conhece.

### IC2: ferramentas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:mining_drill` | item | `ic2` | ic2-electric-items |
| `good-old-times:diamond_drill` | item | `ic2` | ic2-electric-items |
| `good-old-times:chainsaw` | item | `ic2` | ic2-electric-items |
| `good-old-times:electric_hoe` | item | `ic2` | ic2-electric-items |
| `good-old-times:electric_treetap` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_pickaxe` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_axe` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_shovel` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_sword` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_hoe` | item | `ic2` | ic2-electric-items |
| `good-old-times:nano_saber` | item | `ic2` | ic2-electric-items |
| `good-old-times:od_scanner` | item | `ic2` | ic2-electric-items |
| `good-old-times:ov_scanner` | item | `ic2` | ic2-electric-items |
| `good-old-times:eu_meter` | item | `ic2` | ic2-electric-items |
| `good-old-times:ic2_wrench` | item | `ic2` | ic2-electric-items |
| `good-old-times:electric_wrench` | item | `ic2` | ic2-electric-items |
| `good-old-times:cutter` | item | `ic2` | ic2-electric-items |

Componentes de dados da área: `good-old-times:saber_active` (o sabre nano ligado, só escrito como verdadeiro; `Ic2Tools.SABER_ACTIVE`), `good-old-times:meter_reading` (a última leitura do medidor de EU: bloco, total conduzido e tempo do mundo; `Ic2Tools.METER_READING`) e `good-old-times:lossless` (o modo sem perda da chave elétrica; `Ic2Tools.LOSSLESS`), pacote `ic2`, execução ic2-electric-items. Ficam fora da tabela pelo mesmo motivo de `good-old-times:charge`.

### IC2: armaduras

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:iridium_plate` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_helmet` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_chestplate` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_leggings` | item | `ic2` | ic2-electric-items |
| `good-old-times:bronze_boots` | item | `ic2` | ic2-electric-items |
| `good-old-times:composite_vest` | item | `ic2` | ic2-electric-items |
| `good-old-times:rubber_boots` | item | `ic2` | ic2-electric-items |
| `good-old-times:nano_helmet` | item | `ic2` | ic2-electric-items |
| `good-old-times:nano_chestplate` | item | `ic2` | ic2-electric-items |
| `good-old-times:nano_leggings` | item | `ic2` | ic2-electric-items |
| `good-old-times:nano_boots` | item | `ic2` | ic2-electric-items |
| `good-old-times:batpack` | item | `ic2` | ic2-electric-items |
| `good-old-times:lappack` | item | `ic2` | ic2-electric-items |
| `good-old-times:solar_helmet` | item | `ic2` | ic2-electric-items |
| `good-old-times:static_boots` | item | `ic2` | ic2-electric-items |
| `good-old-times:fuel_can` | item | `ic2` | ic2-electric-items |
| `good-old-times:filled_fuel_can` | item | `ic2` | ic2-electric-items |
| `good-old-times:jetpack` | item | `ic2` | ic2-electric-items |
| `good-old-times:electric_jetpack` | item | `ic2` | ic2-electric-items |
| `good-old-times:quantum_helmet` | item | `ic2` | ic2-electric-items |
| `good-old-times:quantum_chestplate` | item | `ic2` | ic2-electric-items |
| `good-old-times:quantum_leggings` | item | `ic2` | ic2-electric-items |
| `good-old-times:quantum_boots` | item | `ic2` | ic2-electric-items |

Componente de dados da área: `good-old-times:static_boots_origin` (o bloco x e z lembrado pelas botas estáticas; `StaticBootsItem.ORIGIN`, pacote `ic2`, execução ic2-electric-items). Fica fora da tabela pelo mesmo motivo de `good-old-times:charge`.

Componentes de dados dos jetpacks e das latas, fora da tabela pelo mesmo motivo: `good-old-times:jetpack_fuel` (combustível do jetpack, `JetpackItem.FUEL`), `good-old-times:jetpack_hover` (modo pairar e seu temporizador, `JetpackItem.HOVER`) e `good-old-times:fuel_value` (valor de combustível da lata cheia, `FilledFuelCanItem.FUEL_VALUE`); pacote `ic2`, execução ic2-electric-items.

### IC2: laser

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:mining_laser` | item | `ic2` | ic2-electric-items |

Componente de dados da área: `good-old-times:laser_mode` (o modo do laser, um inteiro de 0 a 6; `Ic2Laser.LASER_MODE`, pacote `ic2`, execução ic2-electric-items). Payload da área: `good-old-times:keys` (as teclas do IC2, do cliente para o servidor, um byte; `Ic2Keys.KeysPayload`, pacote `ic2`, execução ic2-electric-items). Entidade da área: `good-old-times:mining_laser` (o raio do laser, não salvo com o mundo; `Ic2Laser.BEAM`, pacote `ic2`, execução ic2-electric-items).

Eventos de som dos itens elétricos, fora da tabela pelo mesmo motivo: `good-old-times:ic2.wrench`, `ic2.mining_laser`, `ic2.mining_laser_low_focus`, `ic2.mining_laser_long_range`, `ic2.mining_laser_scatter`, `ic2.mining_laser_explosive`, `ic2.od_scanner`, `ic2.insulation_cutters`, `ic2.treetap`, `ic2.chainsaw_use`, `ic2.chainsaw_idle`, `ic2.chainsaw_stop`, `ic2.jetpack_loop`, `ic2.drill_hard`, `ic2.drill_soft`, `ic2.drill_use_loop`, `ic2.nanosabre_powerup`, `ic2.nanosabre_swing`, `ic2.nanosabre_idle`, `ic2.battery_use`, `ic2.quantum_boots` e `ic2.quantum_helmet_loop`, todos no espaço `good-old-times` (`Ic2Sounds`, arquivos em `sounds.json`, pacote `ic2`, execução ic2-electric-items).

Eventos de som das máquinas, dos geradores e dos aparelhos, no mesmo espaço e na mesma classe: `ic2.macerator_op`, `ic2.extractor_op`, `ic2.compressor_op`, `ic2.recycler_op`, `ic2.interrupt_one`, `ic2.miner_op`, `ic2.pump_op`, `ic2.o_mat`, `ic2.electro_furnace_loop`, `ic2.tele_charged_loop`, `ic2.tele_use`, `ic2.generator_loop`, `ic2.geothermal_loop`, `ic2.watermill_loop`, `ic2.wind_gen_loop`, `ic2.mass_fab_loop`, `ic2.mass_fab_scrap_solo`, `ic2.nuclear_reactor_loop`, `ic2.geiger_low_eu`, `ic2.geiger_med_eu`, `ic2.geiger_high_eu`, `ic2.terraformer_loop`, `ic2.painter` e `ic2.dynamite_remote` (execução ic2-rest).

### IC2: explosivos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:industrial_tnt` | bloco | `ic2` | ic2-rest |
| `good-old-times:industrial_tnt` | item | `ic2` | ic2-rest |
| `good-old-times:nuke` | bloco | `ic2` | ic2-rest |
| `good-old-times:nuke` | item | `ic2` | ic2-rest |
| `good-old-times:nuke` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:nuke` | tipo de dano | `ic2` | ic2-rest |
| `good-old-times:dynamite` | bloco | `ic2` | ic2-rest |
| `good-old-times:dynamite_remote` | bloco | `ic2` | ic2-rest |
| `good-old-times:dynamite` | item | `ic2` | ic2-rest |
| `good-old-times:sticky_dynamite` | item | `ic2` | ic2-rest |
| `good-old-times:dynamite_remote_control` | item | `ic2` | ic2-rest |

Entidade da área: `good-old-times:primed_explosive` (um explosivo do IC2 aceso, salvo com o mundo; `Ic2Explosives.PRIMED`, pacote `ic2`, execução ic2-rest). Entidades da dinamite acesa: `good-old-times:dynamite` e `good-old-times:sticky_dynamite` (salvas com o mundo; `Ic2Explosives.DYNAMITE_ENTITY` e `STICKY_DYNAMITE_ENTITY`, pacote `ic2`, execução ic2-rest). Componente de dados da área: `good-old-times:remote_frequency` (a frequência do controle remoto da dinamite, um inteiro de 1 a 9000, ausente até o primeiro uso num bloco; `RemoteItem.FREQUENCY`, pacote `ic2`, execução ic2-rest). Tipo de comportamento de dispensador: `good-old-times:throw_dynamite` e a lista `good-old-times:dynamite` nos dados (`Ic2Explosives.THROW_DYNAMITE` e `DISPENSE_DYNAMITE`, pacote `ic2`, execução ic2-rest).

### IC2: mineração

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ic2_pump` | bloco | `ic2` | ic2-rest |
| `good-old-times:ic2_pump` | item | `ic2` | ic2-rest |
| `good-old-times:ic2_pump` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:ic2_pump` | menu | `ic2` | ic2-rest |
| `good-old-times:ic2_mining_pipe` | bloco | `ic2` | ic2-rest |
| `good-old-times:ic2_mining_pipe` | item | `ic2` | ic2-rest |
| `good-old-times:ic2_mining_pipe_tip` | bloco | `ic2` | ic2-rest |
| `good-old-times:miner` | bloco | `ic2` | ic2-rest |
| `good-old-times:miner` | item | `ic2` | ic2-rest |
| `good-old-times:miner` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:miner` | menu | `ic2` | ic2-rest |

### IC2: aparelhos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:frequency_transmitter` | item | `ic2` | ic2-rest |
| `good-old-times:teleporter` | bloco | `ic2` | ic2-rest |
| `good-old-times:teleporter` | item | `ic2` | ic2-rest |
| `good-old-times:teleporter` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:tesla_coil` | bloco | `ic2` | ic2-rest |
| `good-old-times:tesla_coil` | item | `ic2` | ic2-rest |
| `good-old-times:tesla_coil` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:magnetizer` | bloco | `ic2` | ic2-rest |
| `good-old-times:magnetizer` | item | `ic2` | ic2-rest |
| `good-old-times:magnetizer` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:luminator` | bloco | `ic2` | ic2-rest |
| `good-old-times:luminator` | item | `ic2` | ic2-rest |
| `good-old-times:luminator` | entidade de bloco | `ic2` | ic2-rest |

Componente de dados da área: `good-old-times:teleporter_target` (o teletransportador que o transmissor de frequência lembra, uma posição de bloco; salvo com a pilha e enviado ao cliente; `Ic2Devices.TELEPORTER_TARGET`, pacote `ic2`, execução ic2-rest). Fica fora da tabela pelo mesmo motivo de `good-old-times:charge`.

### IC2: terraformador

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:chilling_blueprint` | item | `ic2` | ic2-rest |
| `good-old-times:cultivation_blueprint` | item | `ic2` | ic2-rest |
| `good-old-times:desertification_blueprint` | item | `ic2` | ic2-rest |
| `good-old-times:flatification_blueprint` | item | `ic2` | ic2-rest |
| `good-old-times:irrigation_blueprint` | item | `ic2` | ic2-rest |
| `good-old-times:mushroom_blueprint` | item | `ic2` | ic2-rest |
| `good-old-times:terraformer` | bloco | `ic2` | ic2-rest |
| `good-old-times:terraformer` | item | `ic2` | ic2-rest |
| `good-old-times:terraformer` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:terraformer_blueprint` | item | `ic2` | ic2-rest |

### IC2: blocos pessoais

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:personal_safe` | bloco | `ic2` | ic2-rest |
| `good-old-times:personal_safe` | item | `ic2` | ic2-rest |
| `good-old-times:personal_safe` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:coin` | item | `ic2` | ic2-rest |
| `good-old-times:trade_o_mat` | bloco | `ic2` | ic2-rest |
| `good-old-times:trade_o_mat` | item | `ic2` | ic2-rest |
| `good-old-times:trade_o_mat` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:trade_o_mat` | menu | `ic2` | ic2-rest |

### IC2: construção

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:bronze_block` | bloco | `ic2` | ic2-rest |
| `good-old-times:bronze_block` | item | `ic2` | ic2-rest |
| `good-old-times:uranium_block` | bloco | `ic2` | ic2-rest |
| `good-old-times:uranium_block` | item | `ic2` | ic2-rest |
| `good-old-times:reinforced_stone` | bloco | `ic2` | ic2-rest |
| `good-old-times:reinforced_stone` | item | `ic2` | ic2-rest |
| `good-old-times:reinforced_glass` | bloco | `ic2` | ic2-rest |
| `good-old-times:reinforced_glass` | item | `ic2` | ic2-rest |
| `good-old-times:reinforced_door` | bloco | `ic2` | ic2-rest |
| `good-old-times:reinforced_door` | item | `ic2` | ic2-rest |
| `good-old-times:iron_fence` | bloco | `ic2` | ic2-rest |
| `good-old-times:iron_fence` | item | `ic2` | ic2-rest |
| `good-old-times:rubber_sheet` | bloco | `ic2` | ic2-rest |
| `good-old-times:rubber_sheet` | item | `ic2` | ic2-rest |
| `good-old-times:scaffold` | bloco | `ic2` | ic2-rest |
| `good-old-times:scaffold` | item | `ic2` | ic2-rest |
| `good-old-times:iron_scaffold` | bloco | `ic2` | ic2-rest |
| `good-old-times:iron_scaffold` | item | `ic2` | ic2-rest |

### IC2: espuma e pintura

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:construction_foam` | bloco | `ic2` | ic2-rest |
| `good-old-times:construction_foam` | item | `ic2` | ic2-rest |
| `good-old-times:construction_foam_wall` | bloco | `ic2` | ic2-rest |
| `good-old-times:cf_pellet` | item | `ic2` | ic2-rest |
| `good-old-times:cf_sprayer` | item | `ic2` | ic2-rest |
| `good-old-times:cf_pack` | item | `ic2` | ic2-rest |
| `good-old-times:painter` | item | `ic2` | ic2-rest |
| `good-old-times:black_painter` | item | `ic2` | ic2-rest |
| `good-old-times:red_painter` | item | `ic2` | ic2-rest |
| `good-old-times:green_painter` | item | `ic2` | ic2-rest |
| `good-old-times:brown_painter` | item | `ic2` | ic2-rest |
| `good-old-times:blue_painter` | item | `ic2` | ic2-rest |
| `good-old-times:purple_painter` | item | `ic2` | ic2-rest |
| `good-old-times:cyan_painter` | item | `ic2` | ic2-rest |
| `good-old-times:light_grey_painter` | item | `ic2` | ic2-rest |
| `good-old-times:dark_grey_painter` | item | `ic2` | ic2-rest |
| `good-old-times:pink_painter` | item | `ic2` | ic2-rest |
| `good-old-times:lime_painter` | item | `ic2` | ic2-rest |
| `good-old-times:yellow_painter` | item | `ic2` | ic2-rest |
| `good-old-times:cloud_painter` | item | `ic2` | ic2-rest |
| `good-old-times:magenta_painter` | item | `ic2` | ic2-rest |
| `good-old-times:orange_painter` | item | `ic2` | ic2-rest |
| `good-old-times:white_painter` | item | `ic2` | ic2-rest |
| `good-old-times:toolbox` | item | `ic2` | ic2-rest |
| `good-old-times:sprayer_refill` | tipo de receita | `ic2` | ic2-rest |

Componente de dados da área: `good-old-times:painter_refill` (o modo de recarga automática do pintor, um booleano, ausente = desligado; salvo com a pilha e enviado ao cliente; `PainterItem.REFILL`, pacote `ic2`, execução ic2-rest). Fica fora da tabela pelo mesmo motivo de `good-old-times:charge`.

### IC2: reator

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:uranium_cell` | item | `ic2` | ic2-rest |
| `good-old-times:reactor_plating` | item | `ic2` | ic2-rest |
| `good-old-times:heat_disperser` | item | `ic2` | ic2-rest |
| `good-old-times:depleted_isotope_cell` | item | `ic2` | ic2-rest |
| `good-old-times:re_enriched_uranium_cell` | item | `ic2` | ic2-rest |
| `good-old-times:near_depleted_uranium_cell` | item | `ic2` | ic2-rest |
| `good-old-times:nuclear_reactor` | bloco | `ic2` | ic2-rest |
| `good-old-times:nuclear_reactor` | item | `ic2` | ic2-rest |
| `good-old-times:nuclear_reactor` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:nuclear_reactor` | menu | `ic2` | ic2-rest |
| `good-old-times:reactor_chamber` | bloco | `ic2` | ic2-rest |
| `good-old-times:reactor_chamber` | item | `ic2` | ic2-rest |
| `good-old-times:reactor_chamber` | entidade de bloco | `ic2` | ic2-rest |

### IC2: plantações

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:crop` | bloco | `ic2` | ic2-rest |
| `good-old-times:crop` | item | `ic2` | ic2-rest |
| `good-old-times:crop` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:crop_seed` | item | `ic2` | ic2-rest |
| `good-old-times:fertilizer` | item | `ic2` | ic2-rest |
| `good-old-times:hydration_cell` | item | `ic2` | ic2-rest |
| `good-old-times:weed_ex` | item | `ic2` | ic2-rest |
| `good-old-times:grin_powder` | item | `ic2` | ic2-rest |
| `good-old-times:terra_wart` | item | `ic2` | ic2-rest |
| `good-old-times:coffee_beans` | item | `ic2` | ic2-rest |
| `good-old-times:hops` | item | `ic2` | ic2-rest |
| `good-old-times:cropmatron` | bloco | `ic2` | ic2-rest |
| `good-old-times:cropmatron` | item | `ic2` | ic2-rest |
| `good-old-times:cropmatron` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:cropmatron` | menu | `ic2` | ic2-rest |
| `good-old-times:cropnalyzer` | item | `ic2` | ic2-rest |
| `good-old-times:cropnalyzer` | menu | `ic2` | ic2-rest |

O saco de sementes guarda a planta no componente de item `good-old-times:crop_seed` (espécie, crescimento, ganho, resistência e nível de análise; salvo com a pilha e enviado ao cliente). O cropnalyzer guarda os seus três espaços no componente do jogo `minecraft:container`, escrito ao fechar a tela.

### IC2: bebidas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:booze_barrel` | bloco | `ic2` | ic2-rest |
| `good-old-times:booze_barrel` | item | `ic2` | ic2-rest |
| `good-old-times:booze_barrel` | entidade de bloco | `ic2` | ic2-rest |
| `good-old-times:empty_mug` | item | `ic2` | ic2-rest |
| `good-old-times:booze_mug` | item | `ic2` | ic2-rest |
| `good-old-times:coffee_powder` | item | `ic2` | ic2-rest |
| `good-old-times:cold_coffee_mug` | item | `ic2` | ic2-rest |
| `good-old-times:dark_coffee_mug` | item | `ic2` | ic2-rest |
| `good-old-times:coffee_mug` | item | `ic2` | ic2-rest |

O barril de bebida em item e as canecas de bebida guardam a bebida no componente de item `good-old-times:booze` (tipo, litros, as três proporções da cerveja e o progresso do rum; salvo com a pilha e enviado ao cliente). O id leva o qualificativo porque o jogo já tem o seu `barrel`.

### IC2: conquistas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|

Conquistas (avanços) não são um tipo desta tabela. A aba "IndustrialCraft 2" (ic2-rest) escreve, pelo datagen, `good-old-times:ic2/root` e as 29 de `industrialcraft-2-conquistas.md`: `good-old-times:ic2/` + `acquire_resin`, `mine_ore`, `acquire_refined_iron`, `build_cable`, `build_generator`, `build_macerator`, `build_elec_furnace`, `build_ind_furnace`, `build_compressor`, `compress_uranium`, `die_from_own_nuke`, `build_extractor`, `build_bat_box`, `build_drill`, `build_d_drill`, `build_chainsaw`, `kill_creeper_chainsaw`, `build_mfe`, `build_mass_fab`, `acquire_matter`, `build_q_armor`, `starve_with_q_helmet`, `build_mining_laser`, `kill_dragon_mining_laser`, `build_mfs`, `build_teleporter`, `teleport_far_away`, `build_terraformer`, `terraform_end_cultivation`. Como os ids de registro, esses ids não mudam depois do merge: o progresso salvo do jogador os guarda.

### Advanced Machines

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:rotary_macerator` | bloco | `advancedmachines` | addons-chests |
| `good-old-times:rotary_macerator` | item | `advancedmachines` | addons-chests |
| `good-old-times:rotary_macerator` | menu | `advancedmachines` | addons-chests |
| `good-old-times:singularity_compressor` | bloco | `advancedmachines` | addons-chests |
| `good-old-times:singularity_compressor` | item | `advancedmachines` | addons-chests |
| `good-old-times:singularity_compressor` | menu | `advancedmachines` | addons-chests |
| `good-old-times:centrifuge_extractor` | bloco | `advancedmachines` | addons-chests |
| `good-old-times:centrifuge_extractor` | item | `advancedmachines` | addons-chests |
| `good-old-times:centrifuge_extractor` | menu | `advancedmachines` | addons-chests |
| `good-old-times:advanced_machine` | entidade de bloco | `advancedmachines` | addons-chests |
| `good-old-times:refined_iron_dust` | item | `advancedmachines` | addons-chests |

### BuildCraft

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:oil` | bloco | `buildcraft` | bc-energy |
| `good-old-times:oil` | fluido | `buildcraft` | bc-energy |
| `good-old-times:fuel` | fluido | `buildcraft` | bc-energy |
| `good-old-times:oil_bucket` | item | `buildcraft` | bc-energy |
| `good-old-times:fuel_bucket` | item | `buildcraft` | bc-energy |
| `good-old-times:oil_deposit` | feature | `buildcraft` | bc-energy |
| `good-old-times:oil_deposit` | placed feature | `buildcraft` | bc-energy |
| `good-old-times:add_oil_deposit` | modificador de bioma | `buildcraft` | bc-energy |
| `good-old-times:wooden_gear` | item | `buildcraft` | bc-energy |
| `good-old-times:stone_gear` | item | `buildcraft` | bc-energy |
| `good-old-times:iron_gear` | item | `buildcraft` | bc-energy |
| `good-old-times:gold_gear` | item | `buildcraft` | bc-energy |
| `good-old-times:diamond_gear` | item | `buildcraft` | bc-energy |
| `good-old-times:buildcraft_wrench` | item | `buildcraft` | bc-energy |
| `good-old-times:redstone_engine` | bloco | `buildcraft` | bc-energy |
| `good-old-times:redstone_engine` | item | `buildcraft` | bc-energy |
| `good-old-times:steam_engine` | bloco | `buildcraft` | bc-energy |
| `good-old-times:steam_engine` | item | `buildcraft` | bc-energy |
| `good-old-times:combustion_engine` | bloco | `buildcraft` | bc-energy |
| `good-old-times:combustion_engine` | item | `buildcraft` | bc-energy |
| `good-old-times:buildcraft_engine` | entidade de bloco | `buildcraft` | bc-energy |
| `good-old-times:steam_engine` | menu | `buildcraft` | bc-energy |
| `good-old-times:combustion_engine` | menu | `buildcraft` | bc-energy |
| `good-old-times:wooden_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:wooden_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:cobblestone_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:cobblestone_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:stone_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:stone_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:iron_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:iron_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:golden_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:golden_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:diamond_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:diamond_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:obsidian_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:obsidian_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:stripes_transport_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:stripes_transport_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:wooden_waterproof_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:wooden_waterproof_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:cobblestone_waterproof_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:cobblestone_waterproof_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:stone_waterproof_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:stone_waterproof_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:iron_waterproof_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:iron_waterproof_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:golden_waterproof_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:golden_waterproof_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:wooden_conductive_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:wooden_conductive_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:stone_conductive_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:stone_conductive_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:golden_conductive_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:golden_conductive_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:cobblestone_structure_pipe` | bloco | `buildcraft` | bc-transport |
| `good-old-times:cobblestone_structure_pipe` | item | `buildcraft` | bc-transport |
| `good-old-times:pipe_waterproof` | item | `buildcraft` | bc-transport |
| `good-old-times:item_pipe` | entidade de bloco | `buildcraft` | bc-transport |
| `good-old-times:fluid_pipe` | entidade de bloco | `buildcraft` | bc-transport |
| `good-old-times:power_pipe` | entidade de bloco | `buildcraft` | bc-transport |
| `good-old-times:diamond_transport_pipe` | menu | `buildcraft` | bc-transport |
| `good-old-times:mining_well` | bloco | `buildcraft` | bc-factory |
| `good-old-times:mining_well` | item | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_mining_pipe` | bloco | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_mining_pipe` | item | `buildcraft` | bc-factory |
| `good-old-times:quarry` | bloco | `buildcraft` | bc-factory |
| `good-old-times:quarry` | item | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_frame` | bloco | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_frame` | item | `buildcraft` | bc-factory |
| `good-old-times:auto_workbench` | bloco | `buildcraft` | bc-factory |
| `good-old-times:auto_workbench` | item | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_tank` | bloco | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_tank` | item | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_pump` | bloco | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_pump` | item | `buildcraft` | bc-factory |
| `good-old-times:refinery` | bloco | `buildcraft` | bc-factory |
| `good-old-times:refinery` | item | `buildcraft` | bc-factory |
| `good-old-times:mining_well` | entidade de bloco | `buildcraft` | bc-factory |
| `good-old-times:quarry` | entidade de bloco | `buildcraft` | bc-factory |
| `good-old-times:auto_workbench` | entidade de bloco | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_tank` | entidade de bloco | `buildcraft` | bc-factory |
| `good-old-times:buildcraft_pump` | entidade de bloco | `buildcraft` | bc-factory |
| `good-old-times:refinery` | entidade de bloco | `buildcraft` | bc-factory |
| `good-old-times:auto_workbench` | menu | `buildcraft` | bc-factory |
| `good-old-times:refinery` | menu | `buildcraft` | bc-factory |
| `good-old-times:quarry` | tipo de ticket | `buildcraft` | bc-factory |

### BuildCraft: construtores

Marcos e preenchedor.

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:land_mark` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:land_mark` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:land_mark` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:path_mark` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:path_mark` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:path_mark` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:filler` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:filler` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:filler` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:filler` | menu | `buildcraft` | bc-builders-gates |

### BuildCraft: plantas

Molde, planta, mesa do arquiteto, construtor e biblioteca.

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:template` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:blueprint` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:architect_table` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:architect_table` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:architect_table` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:architect_table` | menu | `buildcraft` | bc-builders-gates |
| `good-old-times:builder` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:builder` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:builder` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:builder` | menu | `buildcraft` | bc-builders-gates |
| `good-old-times:blueprint_library` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:blueprint_library` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:blueprint_library` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:blueprint_library` | menu | `buildcraft` | bc-builders-gates |

Componente de dados da área: `good-old-times:blueprint` (a planta escrita num molde ou numa planta, número e nome; `BlueprintItem.WRITTEN`, pacote `buildcraft`, execução bc-builders-gates). Fica fora da tabela pelo mesmo motivo de `good-old-times:charge`. Payload da área: `good-old-times:blueprint_name` (o nome digitado na mesa do arquiteto, do cliente para o servidor; `BuildCraftBlueprints.BlueprintNamePayload`, pacote `buildcraft`, execução bc-builders-gates) e `good-old-times:blueprint_library_page` (a página da lista da biblioteca, do servidor para o cliente; `BlueprintLibraryMenu.PagePayload`, pacote `buildcraft`, execução bc-builders-gates). Dados salvos do mundo da área: `good-old-times:blueprints` (as plantas de cada mundo; `BlueprintStore`, pacote `buildcraft`, execução bc-builders-gates).

### BuildCraft: silício e portões

Laser, mesa de montagem, chips, fios e portões.

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:buildcraft_laser` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:buildcraft_laser` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:buildcraft_laser` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:assembly_table` | bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:assembly_table` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:assembly_table` | entidade de bloco | `buildcraft` | bc-builders-gates |
| `good-old-times:assembly_table` | menu | `buildcraft` | bc-builders-gates |
| `good-old-times:assembly` | tipo de receita | `buildcraft` | bc-builders-gates |
| `good-old-times:redstone_chipset` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:redstone_iron_chipset` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:redstone_golden_chipset` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:redstone_diamond_chipset` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:red_pipe_wire` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:blue_pipe_wire` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:green_pipe_wire` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:yellow_pipe_wire` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:buildcraft_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:iron_and_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:iron_or_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:gold_and_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:gold_or_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:diamond_and_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:diamond_or_gate` | item | `buildcraft` | bc-builders-gates |
| `good-old-times:buildcraft_gate` | menu | `buildcraft` | bc-builders-gates |
| `good-old-times:structure_pipe` | entidade de bloco | `buildcraft` | bc-builders-gates |

### Logistics Pipes

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:logistics_network_monitor` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_remote_orderer` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_blank` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_item_sink` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_passive_supplier` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_extractor` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_extractor_mk2` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_polymorphic_item_sink` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_quick_sort` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_terminus` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_module_provider` | item | `logisticspipes` | logistics |
| `good-old-times:basic_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:basic_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:request_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:request_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:provider_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:provider_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:crafting_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:crafting_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:satellite_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:satellite_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:supplier_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:supplier_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:builder_supplier_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:builder_supplier_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:liquid_supplier_logistics_pipe` | bloco | `logisticspipes` | logistics |
| `good-old-times:liquid_supplier_logistics_pipe` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk1` | bloco | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk1` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk2` | bloco | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk2` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk3` | bloco | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk3` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk4` | bloco | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk4` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk5` | bloco | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis_mk5` | item | `logisticspipes` | logistics |
| `good-old-times:logistics_pipe` | entidade de bloco | `logisticspipes` | logistics |
| `good-old-times:logistics_provider` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_item_sink` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_satellite` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_crafting` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_chassis` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_supplier` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_liquid_supplier` | menu | `logisticspipes` | logistics |
| `good-old-times:logistics_extractor` | menu | `logisticspipes` | logistics |

Payloads da área: `good-old-times:logistics_open_order` (abrir a tela de pedidos de um cano, do servidor para o cliente, posição e se o cano guarda histórico; `OrderPayloads.OpenOrder`), `good-old-times:logistics_order_list` (perguntar o que o cano pode pedir, do cliente para o servidor, posição; `OrderPayloads.ListRequest`), `good-old-times:logistics_order_reply` (a resposta, do servidor para o cliente, posição e, por item, a pilha de um, a quantidade disponível e se alguém o fabrica; `OrderPayloads.ListReply`), `good-old-times:logistics_order` (pedir itens, do cliente para o servidor, posição, pilha e quantidade, levada pelo servidor a 1 a 9999; `OrderPayloads.Order`), `good-old-times:logistics_history` (perguntar o histórico de um item, do cliente para o servidor, posição e pilha; `OrderPayloads.HistoryRequest`) e `good-old-times:logistics_history_reply` (a resposta, só de um cano de pedido, do servidor para o cliente, posição, item e até 20 quantidades, a mais antiga primeiro; `OrderPayloads.HistoryReply`); `good-old-times:logistics_routes` (as rotas a desenhar a partir de um cano, do servidor para o cliente: a posição do cano e os trechos, cada um com as posições dos canos e se leva ao satélite; nenhum trecho apaga o desenho; `LogisticsDisplay.RoutesPayload`) e `good-old-times:logistics_stats` (o que o monitor de rede mostra de um cano, do servidor para o cliente: a chave do nome, os contadores da sessão e de sempre, quantas pilhas que partiram dele estão em trânsito; `LogisticsDisplay.StatsPayload`); pacote `logisticspipes`, execução logistics.

### Compact Solars

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:lv_solar_array` | bloco | `compactsolars` | addons-chests |
| `good-old-times:lv_solar_array` | item | `compactsolars` | addons-chests |
| `good-old-times:mv_solar_array` | bloco | `compactsolars` | addons-chests |
| `good-old-times:mv_solar_array` | item | `compactsolars` | addons-chests |
| `good-old-times:hv_solar_array` | bloco | `compactsolars` | addons-chests |
| `good-old-times:hv_solar_array` | item | `compactsolars` | addons-chests |
| `good-old-times:solar_array` | entidade de bloco | `compactsolars` | addons-chests |
| `good-old-times:solar_array` | menu | `compactsolars` | addons-chests |

### Forestry

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:apatite_ore` | bloco | `forestry` | forestry-core |
| `good-old-times:apatite_ore` | item | `forestry` | forestry-core |
| `good-old-times:bog_earth` | bloco | `forestry` | forestry-core |
| `good-old-times:bog_earth` | item | `forestry` | forestry-core |
| `good-old-times:apatite` | item | `forestry` | forestry-core |
| `good-old-times:peat` | item | `forestry` | forestry-core |
| `good-old-times:bituminous_peat` | item | `forestry` | forestry-core |
| `good-old-times:ash` | item | `forestry` | forestry-core |
| `good-old-times:forestry_fertilizer` | item | `forestry` | forestry-core |
| `good-old-times:compost` | item | `forestry` | forestry-core |
| `good-old-times:bronze_gear` | item | `forestry` | forestry-core |
| `good-old-times:copper_gear` | item | `forestry` | forestry-core |
| `good-old-times:tin_gear` | item | `forestry` | forestry-core |
| `good-old-times:sturdy_machine` | item | `forestry` | forestry-core |
| `good-old-times:forestry_wrench` | item | `forestry` | forestry-core |
| `good-old-times:biomass` | fluido | `forestry` | forestry-core |
| `good-old-times:biofuel` | fluido | `forestry` | forestry-core |
| `good-old-times:biomass_bucket` | item | `forestry` | forestry-core |
| `good-old-times:biofuel_bucket` | item | `forestry` | forestry-core |
| `good-old-times:ore_apatite` | feature | `forestry` | forestry-core |
| `good-old-times:ore_apatite` | placed feature | `forestry` | forestry-core |
| `good-old-times:add_apatite_ore` | modificador de bioma | `forestry` | forestry-core |
| `good-old-times:peat_fired_engine` | bloco | `forestry` | forestry-core |
| `good-old-times:peat_fired_engine` | item | `forestry` | forestry-core |
| `good-old-times:biogas_engine` | bloco | `forestry` | forestry-core |
| `good-old-times:biogas_engine` | item | `forestry` | forestry-core |
| `good-old-times:electrical_engine` | bloco | `forestry` | forestry-core |
| `good-old-times:electrical_engine` | item | `forestry` | forestry-core |
| `good-old-times:forestry_engine` | entidade de bloco | `forestry` | forestry-core |
| `good-old-times:peat_fired_engine` | menu | `forestry` | forestry-core |
| `good-old-times:biogas_engine` | menu | `forestry` | forestry-core |
| `good-old-times:electrical_engine` | entidade de bloco | `forestry` | forestry-core |
| `good-old-times:bio_generator` | bloco | `forestry` | forestry-core |
| `good-old-times:bio_generator` | item | `forestry` | forestry-core |
| `good-old-times:bio_generator` | entidade de bloco | `forestry` | forestry-core |
| `good-old-times:bio_generator` | menu | `forestry` | forestry-core |

### Forestry: recipientes

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:seed_oil` | fluido | `forestry` | forestry-factory |
| `good-old-times:apple_juice` | fluido | `forestry` | forestry-factory |
| `good-old-times:honey` | fluido | `forestry` | forestry-factory |
| `good-old-times:mead` | fluido | `forestry` | forestry-factory |
| `good-old-times:milk` | fluido | `forestry` | forestry-factory |
| `good-old-times:forestry_can` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_water` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_biomass` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_biofuel` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_oil` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_fuel` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_lava` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_seed_oil` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_honey` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_can_juice` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_water` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_biomass` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_biofuel` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_oil` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_fuel` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_seed_oil` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_honey` | item | `forestry` | forestry-factory |
| `good-old-times:wax_capsule_juice` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_water` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_biomass` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_biofuel` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_oil` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_fuel` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_lava` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_seed_oil` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_honey` | item | `forestry` | forestry-factory |
| `good-old-times:refractory_capsule_juice` | item | `forestry` | forestry-factory |

### Forestry: receitas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:mouldy_wheat` | item | `forestry` | forestry-factory |
| `good-old-times:decaying_wheat` | item | `forestry` | forestry-factory |
| `good-old-times:mulch` | item | `forestry` | forestry-factory |
| `good-old-times:hardened_machine` | item | `forestry` | forestry-factory |
| `good-old-times:impregnated_stick` | item | `forestry` | forestry-factory |
| `good-old-times:wood_pulp` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_squeezer` | tipo de receita | `forestry` | forestry-factory |
| `good-old-times:forestry_fermenter` | tipo de receita | `forestry` | forestry-factory |
| `good-old-times:forestry_still` | tipo de receita | `forestry` | forestry-factory |
| `good-old-times:forestry_carpenter` | tipo de receita | `forestry` | forestry-factory |
| `good-old-times:forestry_moistener` | tipo de receita | `forestry` | forestry-factory |
| `good-old-times:forestry_centrifuge` | tipo de receita | `forestry` | forestry-factory |

### Forestry: engarrafamento

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:rain_tank` | bloco | `forestry` | forestry-factory |
| `good-old-times:rain_tank` | item | `forestry` | forestry-factory |
| `good-old-times:rain_tank` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:rain_tank` | menu | `forestry` | forestry-factory |
| `good-old-times:bottler` | bloco | `forestry` | forestry-factory |
| `good-old-times:bottler` | item | `forestry` | forestry-factory |
| `good-old-times:bottler` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:bottler` | menu | `forestry` | forestry-factory |

### Forestry: fermentação

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:fermenter` | bloco | `forestry` | forestry-factory |
| `good-old-times:fermenter` | item | `forestry` | forestry-factory |
| `good-old-times:fermenter` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:fermenter` | menu | `forestry` | forestry-factory |
| `good-old-times:still` | bloco | `forestry` | forestry-factory |
| `good-old-times:still` | item | `forestry` | forestry-factory |
| `good-old-times:still` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:still` | menu | `forestry` | forestry-factory |
| `good-old-times:squeezer` | bloco | `forestry` | forestry-factory |
| `good-old-times:squeezer` | item | `forestry` | forestry-factory |
| `good-old-times:squeezer` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:squeezer` | menu | `forestry` | forestry-factory |

### Forestry: oficina

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:carpenter` | bloco | `forestry` | forestry-factory |
| `good-old-times:carpenter` | item | `forestry` | forestry-factory |
| `good-old-times:carpenter` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:carpenter` | menu | `forestry` | forestry-factory |
| `good-old-times:moistener` | bloco | `forestry` | forestry-factory |
| `good-old-times:moistener` | item | `forestry` | forestry-factory |
| `good-old-times:moistener` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:moistener` | menu | `forestry` | forestry-factory |
| `good-old-times:forestry_centrifuge` | bloco | `forestry` | forestry-factory |
| `good-old-times:forestry_centrifuge` | item | `forestry` | forestry-factory |
| `good-old-times:forestry_centrifuge` | entidade de bloco | `forestry` | forestry-factory |
| `good-old-times:forestry_centrifuge` | menu | `forestry` | forestry-factory |

### Forestry: solo

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:humus` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:humus` | item | `forestry` | forestry-cultivation |
| `good-old-times:sapling_germling` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:mushroom_germling` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:rubber_germling` | bloco | `forestry` | forestry-cultivation |

### Forestry: fazendas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:arboretum` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:arboretum` | item | `forestry` | forestry-cultivation |
| `good-old-times:forestry_farm` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:forestry_farm` | item | `forestry` | forestry-cultivation |
| `good-old-times:pumpkin_farm` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:pumpkin_farm` | item | `forestry` | forestry-cultivation |
| `good-old-times:peat_bog` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:peat_bog` | item | `forestry` | forestry-cultivation |
| `good-old-times:mushroom_farm` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:mushroom_farm` | item | `forestry` | forestry-cultivation |
| `good-old-times:netherwart_farm` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:netherwart_farm` | item | `forestry` | forestry-cultivation |
| `good-old-times:rubber_plantation` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:rubber_plantation` | item | `forestry` | forestry-cultivation |
| `good-old-times:forestry_planter` | entidade de bloco | `forestry` | forestry-cultivation |
| `good-old-times:forestry_planter` | menu | `forestry` | forestry-cultivation |

### Forestry: colhedores

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:logger` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:logger` | item | `forestry` | forestry-cultivation |
| `good-old-times:combine` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:combine` | item | `forestry` | forestry-cultivation |
| `good-old-times:pumpkin_harvester` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:pumpkin_harvester` | item | `forestry` | forestry-cultivation |
| `good-old-times:turbary` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:turbary` | item | `forestry` | forestry-cultivation |
| `good-old-times:cacti_harvester` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:cacti_harvester` | item | `forestry` | forestry-cultivation |
| `good-old-times:mushroom_picker` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:mushroom_picker` | item | `forestry` | forestry-cultivation |
| `good-old-times:sugar_cane_harvester` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:sugar_cane_harvester` | item | `forestry` | forestry-cultivation |
| `good-old-times:infernal_combine` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:infernal_combine` | item | `forestry` | forestry-cultivation |
| `good-old-times:rubber_harvester` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:rubber_harvester` | item | `forestry` | forestry-cultivation |
| `good-old-times:forestry_harvester` | entidade de bloco | `forestry` | forestry-cultivation |

### Forestry: moinhos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:forester` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:forester` | item | `forestry` | forestry-cultivation |
| `good-old-times:forester` | entidade de bloco | `forestry` | forestry-cultivation |
| `good-old-times:forester` | menu | `forestry` | forestry-cultivation |
| `good-old-times:rainmaker` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:rainmaker` | item | `forestry` | forestry-cultivation |
| `good-old-times:rainmaker` | entidade de bloco | `forestry` | forestry-cultivation |
| `good-old-times:forestry_treetap` | bloco | `forestry` | forestry-cultivation |
| `good-old-times:forestry_treetap` | item | `forestry` | forestry-cultivation |
| `good-old-times:forestry_treetap` | entidade de bloco | `forestry` | forestry-cultivation |
| `good-old-times:catalyst` | item | `forestry` | forestry-cultivation |
| `good-old-times:iodine_charge` | item | `forestry` | forestry-cultivation |
| `good-old-times:dissipation_charge` | item | `forestry` | forestry-cultivation |

### Forestry: produtos de abelha

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:honey_comb` | item | `forestry` | forestry-finish |
| `good-old-times:cocoa_comb` | item | `forestry` | forestry-finish |
| `good-old-times:simmering_comb` | item | `forestry` | forestry-finish |
| `good-old-times:stringy_comb` | item | `forestry` | forestry-finish |
| `good-old-times:frozen_comb` | item | `forestry` | forestry-finish |
| `good-old-times:dripping_comb` | item | `forestry` | forestry-finish |
| `good-old-times:silky_comb` | item | `forestry` | forestry-finish |
| `good-old-times:parched_comb` | item | `forestry` | forestry-finish |
| `good-old-times:mysterious_comb` | item | `forestry` | forestry-finish |
| `good-old-times:irradiated_comb` | item | `forestry` | forestry-finish |
| `good-old-times:powdery_comb` | item | `forestry` | forestry-finish |
| `good-old-times:reddened_comb` | item | `forestry` | forestry-finish |
| `good-old-times:darkened_comb` | item | `forestry` | forestry-finish |
| `good-old-times:omega_comb` | item | `forestry` | forestry-finish |
| `good-old-times:wheaten_comb` | item | `forestry` | forestry-finish |
| `good-old-times:honey_drop` | item | `forestry` | forestry-finish |
| `good-old-times:charged_drop` | item | `forestry` | forestry-finish |
| `good-old-times:omega_drop` | item | `forestry` | forestry-finish |
| `good-old-times:propolis` | item | `forestry` | forestry-finish |
| `good-old-times:sticky_propolis` | item | `forestry` | forestry-finish |
| `good-old-times:pulsating_propolis` | item | `forestry` | forestry-finish |
| `good-old-times:silky_propolis` | item | `forestry` | forestry-finish |
| `good-old-times:pollen` | item | `forestry` | forestry-finish |
| `good-old-times:crystalline_pollen` | item | `forestry` | forestry-finish |
| `good-old-times:beeswax` | item | `forestry` | forestry-finish |
| `good-old-times:refractory_wax` | item | `forestry` | forestry-finish |
| `good-old-times:honeydew` | item | `forestry` | forestry-finish |
| `good-old-times:royal_jelly` | item | `forestry` | forestry-finish |
| `good-old-times:phosphor` | item | `forestry` | forestry-finish |
| `good-old-times:pulsating_dust` | item | `forestry` | forestry-finish |
| `good-old-times:pulsating_mesh` | item | `forestry` | forestry-finish |
| `good-old-times:silk_wisp` | item | `forestry` | forestry-finish |
| `good-old-times:woven_silk` | item | `forestry` | forestry-finish |

### Forestry: abelhas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:bee_queen` | item | `forestry` | forestry-finish |
| `good-old-times:bee_princess` | item | `forestry` | forestry-finish |
| `good-old-times:bee_drone` | item | `forestry` | forestry-finish |
| `good-old-times:scoop` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_forest` | bloco | `forestry` | forestry-finish |
| `good-old-times:beehive_forest` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_meadows` | bloco | `forestry` | forestry-finish |
| `good-old-times:beehive_meadows` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_desert` | bloco | `forestry` | forestry-finish |
| `good-old-times:beehive_desert` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_jungle` | bloco | `forestry` | forestry-finish |
| `good-old-times:beehive_jungle` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_end` | bloco | `forestry` | forestry-finish |
| `good-old-times:beehive_end` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_snow` | bloco | `forestry` | forestry-finish |
| `good-old-times:beehive_snow` | item | `forestry` | forestry-finish |
| `good-old-times:beehive_forest` | feature | `forestry` | forestry-finish |
| `good-old-times:beehive_jungle` | feature | `forestry` | forestry-finish |
| `good-old-times:beehive_meadows` | feature | `forestry` | forestry-finish |
| `good-old-times:beehive_desert` | feature | `forestry` | forestry-finish |
| `good-old-times:beehive_end` | feature | `forestry` | forestry-finish |
| `good-old-times:beehive_snow` | feature | `forestry` | forestry-finish |
| `good-old-times:beehive_forest` | placed feature | `forestry` | forestry-finish |
| `good-old-times:beehive_jungle` | placed feature | `forestry` | forestry-finish |
| `good-old-times:beehive_meadows` | placed feature | `forestry` | forestry-finish |
| `good-old-times:beehive_desert` | placed feature | `forestry` | forestry-finish |
| `good-old-times:beehive_end` | placed feature | `forestry` | forestry-finish |
| `good-old-times:beehive_snow` | placed feature | `forestry` | forestry-finish |
| `good-old-times:add_beehive_forest` | modificador de bioma | `forestry` | forestry-finish |
| `good-old-times:add_beehive_jungle` | modificador de bioma | `forestry` | forestry-finish |
| `good-old-times:add_beehive_meadows` | modificador de bioma | `forestry` | forestry-finish |
| `good-old-times:add_beehive_desert` | modificador de bioma | `forestry` | forestry-finish |
| `good-old-times:add_beehive_end` | modificador de bioma | `forestry` | forestry-finish |
| `good-old-times:add_beehive_snow` | modificador de bioma | `forestry` | forestry-finish |

Rainha, princesa e zangão guardam a abelha no componente de item `good-old-times:bee` (genoma, par, vida e se foi analisada; salvo com a pilha e enviado ao cliente; `forestry-abelhas-itens.md`). Tag de item: `good-old-times:bees`, com os três.

### Forestry: apiário

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:apiary` | bloco | `forestry` | forestry-finish |
| `good-old-times:apiary` | item | `forestry` | forestry-finish |
| `good-old-times:apiary` | entidade de bloco | `forestry` | forestry-finish |
| `good-old-times:apiary` | menu | `forestry` | forestry-finish |
| `good-old-times:beealyzer` | item | `forestry` | forestry-finish |
| `good-old-times:beealyzer` | menu | `forestry` | forestry-finish |
| `good-old-times:habitat_locator` | item | `forestry` | forestry-finish |
| `good-old-times:habitat_locator` | menu | `forestry` | forestry-finish |

O localizador guarda o alvo no componente de item `good-old-times:habitat_target` (dimensão e posição, no formato `GlobalPos` do jogo; ausente quando não há alvo; salvo com a pilha e enviado ao cliente). Ele e o analisador guardam o mel no componente do jogo `minecraft:container`.

### Forestry: apicultor

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:apiarist_chest` | bloco | `forestry` | forestry-finish |
| `good-old-times:apiarist_chest` | item | `forestry` | forestry-finish |
| `good-old-times:apiarist_chest` | entidade de bloco | `forestry` | forestry-finish |
| `good-old-times:apiarist_chest` | menu | `forestry` | forestry-finish |
| `good-old-times:apiarist_helmet` | item | `forestry` | forestry-finish |
| `good-old-times:apiarist_chestplate` | item | `forestry` | forestry-finish |
| `good-old-times:apiarist_leggings` | item | `forestry` | forestry-finish |
| `good-old-times:apiarist_boots` | item | `forestry` | forestry-finish |

Conquistas (avanços) não são um tipo desta tabela. A aba das abelhas (forestry-finish) escreve, pelo datagen, `good-old-times:forestry/bees/` + `craft_scoop` (a raiz), `first_bee`, `tropical_bee`, `wintry_bee`, `modest_bee`, `ended_bee`, `valiant_bee`. Como os ids de registro, esses ids não mudam depois do merge: o progresso salvo do jogador os guarda.

### Forestry: mochilas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:miner_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:digger_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:forester_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:hunter_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:adventurer_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:builder_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:woven_miner_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:woven_digger_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:woven_forester_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:woven_hunter_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:woven_adventurer_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:woven_builder_backpack` | item | `forestry` | forestry-finish |
| `good-old-times:apiarist_bag` | item | `forestry` | forestry-finish |
| `good-old-times:backpack` | menu | `forestry` | forestry-finish |

As mochilas guardam o modo no componente de item `good-old-times:backpack_mode` e o contador do reabastecimento em `good-old-times:backpack_resupply`; os itens ficam no componente do jogo `minecraft:container` (`forestry-mochilas.md`). Tags de item: `good-old-times:backpack/<tipo>`, o que cada uma aceita. Tag de bloco: `good-old-times:apiarist_bag_targets`, as máquinas com que a bolsa do apicultor troca itens.

### Forestry: caixas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:crate` | item | `forestry` | forestry-finish |
| `good-old-times:crated_oak_log` | item | `forestry` | forestry-finish |
| `good-old-times:crated_cobblestone` | item | `forestry` | forestry-finish |
| `good-old-times:crated_dirt` | item | `forestry` | forestry-finish |
| `good-old-times:crated_stone` | item | `forestry` | forestry-finish |
| `good-old-times:crated_bricks` | item | `forestry` | forestry-finish |
| `good-old-times:crated_cactus` | item | `forestry` | forestry-finish |
| `good-old-times:crated_sand` | item | `forestry` | forestry-finish |
| `good-old-times:crated_obsidian` | item | `forestry` | forestry-finish |
| `good-old-times:crated_netherrack` | item | `forestry` | forestry-finish |
| `good-old-times:crated_soul_sand` | item | `forestry` | forestry-finish |
| `good-old-times:crated_sandstone` | item | `forestry` | forestry-finish |
| `good-old-times:crated_bog_earth` | item | `forestry` | forestry-finish |
| `good-old-times:crated_humus` | item | `forestry` | forestry-finish |
| `good-old-times:crated_nether_bricks` | item | `forestry` | forestry-finish |
| `good-old-times:crated_peat` | item | `forestry` | forestry-finish |
| `good-old-times:crated_apatite` | item | `forestry` | forestry-finish |
| `good-old-times:crated_forestry_fertilizer` | item | `forestry` | forestry-finish |
| `good-old-times:crated_tin_ingot` | item | `forestry` | forestry-finish |
| `good-old-times:crated_copper_ingot` | item | `forestry` | forestry-finish |
| `good-old-times:crated_bronze_ingot` | item | `forestry` | forestry-finish |
| `good-old-times:crated_wheat` | item | `forestry` | forestry-finish |
| `good-old-times:crated_mycelium` | item | `forestry` | forestry-finish |
| `good-old-times:crated_mulch` | item | `forestry` | forestry-finish |
| `good-old-times:crated_silver_ingot` | item | `forestry` | forestry-finish |
| `good-old-times:crated_brass_ingot` | item | `forestry` | forestry-finish |
| `good-old-times:crated_nikolite` | item | `forestry` | forestry-finish |
| `good-old-times:crated_cookie` | item | `forestry` | forestry-finish |
| `good-old-times:crated_beeswax` | item | `forestry` | forestry-finish |
| `good-old-times:crated_pollen` | item | `forestry` | forestry-finish |
| `good-old-times:crated_propolis` | item | `forestry` | forestry-finish |
| `good-old-times:crated_honeydew` | item | `forestry` | forestry-finish |
| `good-old-times:crated_royal_jelly` | item | `forestry` | forestry-finish |
| `good-old-times:crated_redstone` | item | `forestry` | forestry-finish |
| `good-old-times:crated_lapis_lazuli` | item | `forestry` | forestry-finish |
| `good-old-times:crated_sugar_cane` | item | `forestry` | forestry-finish |
| `good-old-times:crated_clay_ball` | item | `forestry` | forestry-finish |
| `good-old-times:crated_glowstone_dust` | item | `forestry` | forestry-finish |
| `good-old-times:crated_apple` | item | `forestry` | forestry-finish |
| `good-old-times:crated_nether_wart` | item | `forestry` | forestry-finish |
| `good-old-times:crated_sticky_resin` | item | `forestry` | forestry-finish |
| `good-old-times:crated_rubber` | item | `forestry` | forestry-finish |
| `good-old-times:crated_scrap` | item | `forestry` | forestry-finish |
| `good-old-times:crated_uu_matter` | item | `forestry` | forestry-finish |
| `good-old-times:crated_honey_comb` | item | `forestry` | forestry-finish |
| `good-old-times:crated_cocoa_comb` | item | `forestry` | forestry-finish |
| `good-old-times:crated_simmering_comb` | item | `forestry` | forestry-finish |
| `good-old-times:crated_stringy_comb` | item | `forestry` | forestry-finish |
| `good-old-times:crated_frozen_comb` | item | `forestry` | forestry-finish |
| `good-old-times:crated_dripping_comb` | item | `forestry` | forestry-finish |
| `good-old-times:crated_refractory_wax` | item | `forestry` | forestry-finish |
| `good-old-times:crated_phosphor` | item | `forestry` | forestry-finish |
| `good-old-times:crated_ash` | item | `forestry` | forestry-finish |
| `good-old-times:crated_charcoal` | item | `forestry` | forestry-finish |
| `good-old-times:crated_gravel` | item | `forestry` | forestry-finish |
| `good-old-times:crated_coal` | item | `forestry` | forestry-finish |
| `good-old-times:crated_wheat_seeds` | item | `forestry` | forestry-finish |
| `good-old-times:crated_oak_sapling` | item | `forestry` | forestry-finish |

### Forestry: equipamento

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:forestry_bronze_pickaxe` | item | `forestry` | forestry-finish |
| `good-old-times:forestry_bronze_shovel` | item | `forestry` | forestry-finish |
| `good-old-times:broken_bronze_pickaxe` | item | `forestry` | forestry-finish |
| `good-old-times:broken_bronze_shovel` | item | `forestry` | forestry-finish |
| `good-old-times:pickaxe_kit` | item | `forestry` | forestry-finish |
| `good-old-times:shovel_kit` | item | `forestry` | forestry-finish |
| `good-old-times:carton` | item | `forestry` | forestry-finish |
| `good-old-times:honeyed_slice` | item | `forestry` | forestry-finish |
| `good-old-times:honey_pot` | item | `forestry` | forestry-finish |
| `good-old-times:ambrosia` | item | `forestry` | forestry-finish |
| `good-old-times:short_mead` | item | `forestry` | forestry-finish |
| `good-old-times:curative_mead` | item | `forestry` | forestry-finish |
| `good-old-times:infuser` | item | `forestry` | forestry-finish |
| `good-old-times:infuser` | menu | `forestry` | forestry-finish |

Componente de dados da área: `good-old-times:antidote` (a chance do antídoto de um hidromel curativo, em porcentagem, um inteiro positivo; salvo com a pilha e enviado ao cliente; `ForestryGear.ANTIDOTE`, pacote `forestry`, execução forestry-finish). Tipo de efeito de consumo da área: `good-old-times:antidote` (o que o hidromel curativo faz ao ser bebido). Ficam fora da tabela pelo mesmo motivo de `good-old-times:charge`.

### Portal Gun

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:portal_gun` | item | `portalgun` | portalgun-core |
| `good-old-times:portal` | bloco | `portalgun` | portalgun-core |
| `good-old-times:portal` | entidade de bloco | `portalgun` | portalgun-core |
| `good-old-times:portal_spawner` | item | `portalgun` | portalgun-devices |

Componentes de dados da arma, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:portal_gun_channel` (o par de portais da arma, `def`, `coop_a`, `coop_b` ou `self`; `PortalGun.CHANNEL`), `good-old-times:portal_gun_single` (se a arma dispara uma cor só, `none`, `blue` ou `orange`; `PortalGun.SINGLE`) e `good-old-times:portal_gun_last` (a última cor disparada, `blue` ou `orange`; `PortalGun.LAST`); pacote `portalgun`, execução portalgun-core.

Entidade da área: `good-old-times:portal_projectile` (o disparo da arma, não salvo com o mundo; `PortalGun.PORTAL_PROJECTILE`, pacote `portalgun`, execução portalgun-core). Tipo de partícula da área: `good-old-times:portal_spark` (as faíscas de um disparo que não abre portal, na cor do disparo; `PortalGun.PORTAL_SPARK`, pacote `portalgun`, execução portalgun-core).

Payloads da área: `good-old-times:portal_fire` (disparar uma cor, do cliente para o servidor, um byte; `PortalGunActions.FirePayload`), `good-old-times:portal_reset` (fechar os portais do par da arma, do cliente para o servidor, vazio; `PortalGunActions.ResetPayload`) e `good-old-times:portal_open` (quais portais do par da arma na mão estão abertos, do servidor para o cliente, um byte: 1 azul, 2 laranja; `PortalGunActions.OpenPortalsPayload`); pacote `portalgun`, execução portalgun-core. Da execução portalgun-devices: `good-old-times:portal_spawner_open` (abrir a tela do criador de portais, do servidor para o cliente: posição, fechar sem sinal, cor e canal; `PortalSpawnerPayloads.Open`) e `good-old-times:portal_spawner_set` (a resposta da tela, do cliente para o servidor: posição, fechar sem sinal e o botão, de 0 a 7, ou -1 para mudar só a opção; `PortalSpawnerPayloads.Set`).

Eventos de som da arma, fora da tabela pelo mesmo motivo: `good-old-times:portalgun.fire_blue`, `portalgun.fire_orange`, `portalgun.open_blue`, `portalgun.open_orange`, `portalgun.invalid_surface`, `portalgun.close`, `portalgun.enter`, `portalgun.exit`, `portalgun.equip` e `portalgun.reset`, todos no espaço `good-old-times` (`PortalGunSounds`, arquivos em `sounds.json`, pacote `portalgun`, execução portalgun-core).

### Portal Gun: agarrar e lua

| Id | Tipo | Pacote | Execução |
|---|---|---|---|

Entidade da área: `good-old-times:grabbed_block` (um bloco fora do lugar, solto, preso pela arma ou puxado; salvo com o mundo, chaves `state` e, se o bloco tinha entidade de bloco, `block_entity`; `PortalGunGrab.GRABBED_BLOCK`, pacote `portalgun`, execução portalgun-devices).

Payloads da área: `good-old-times:portal_grab` (a tecla de agarrar ou a de zoom com algo preso, do cliente para o servidor, um byte: 0 alterna, 1 só solta; `GrabHolding.GrabPayload`) e `good-old-times:portal_holding` (se o jogador segura algo, do servidor para o cliente, um booleano, enviado quando muda; `GrabHolding.HoldingPayload`) e `good-old-times:portal_moon` (o jogador chegou a um portal ligado à lua: a câmera vira para ela, do servidor para o cliente, vazio; `PortalGunActions.MoonPayload`); pacote `portalgun`, execução portalgun-devices.

### Portal Gun: equipamento

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:portal_gun_pedestal` | item | `portalgun` | portalgun-devices |
| `good-old-times:fall_boot` | item | `portalgun` | portalgun-devices |
| `good-old-times:fall_boots` | item | `portalgun` | portalgun-devices |

Entidade da área: `good-old-times:portal_gun_pedestal` (o pedestal da arma; chaves salvas `gun`, a arma guardada com seus componentes, `owner`, o nome de quem a guardou, `firing` e `firing_timer`, o ciclo de disparo; `PortalGunGear.PEDESTAL`); pacote `portalgun`, execução portalgun-devices.

### Portal Gun: instalações

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:dissolving_field_emitter` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:dissolving_field_emitter` | item | `portalgun` | portalgun-devices |
| `good-old-times:dissolving_field` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:signal_indicator` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:signal_indicator` | item | `portalgun` | portalgun-devices |
| `good-old-times:launch_plate` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:launch_plate` | item | `portalgun` | portalgun-devices |
| `good-old-times:launch_plate` | entidade de bloco | `portalgun` | portalgun-devices |
| `good-old-times:test_checkpoint` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:test_checkpoint` | item | `portalgun` | portalgun-devices |
| `good-old-times:test_checkpoint` | entidade de bloco | `portalgun` | portalgun-devices |

Payloads da área: `good-old-times:launch_plate_open` (do servidor para o cliente, abre as opções de uma plataforma de salto), `good-old-times:launch_plate_set` (do cliente para o servidor, as opções escolhidas), `good-old-times:test_checkpoint_open` (do servidor para o cliente, abre as opções de um ponto de controle) e `good-old-times:test_checkpoint_set` (do cliente para o servidor, as opções escolhidas).

Tag de bloco da área: `good-old-times:portal_support_below` (blocos que deixam o bloco de baixo responder pelo apoio de um portal; o ponto de controle, `PortalNetwork.SUPPORT_BELOW`).

### Portal Gun: cubos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:weight_cube` | item | `portalgun` | portalgun-devices |
| `good-old-times:friendly_cube` | item | `portalgun` | portalgun-devices |
| `good-old-times:prism_cube` | item | `portalgun` | portalgun-devices |
| `good-old-times:cube_vent` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:cube_vent` | entidade de bloco | `portalgun` | portalgun-devices |
| `good-old-times:weight_cube_vent` | item | `portalgun` | portalgun-devices |
| `good-old-times:friendly_cube_vent` | item | `portalgun` | portalgun-devices |
| `good-old-times:prism_cube_vent` | item | `portalgun` | portalgun-devices |
| `good-old-times:test_radio` | item | `portalgun` | portalgun-devices |
| `good-old-times:still_alive` | item | `portalgun` | pending-061-103 |
| `good-old-times:radio_loop` | item | `portalgun` | pending-061-103 |
| `good-old-times:want_you_gone` | item | `portalgun` | pending-061-103 |

Entidades da área: `good-old-times:test_cube` (os três cubos, com o tipo nos dados; chaves salvas `kind`, que é `weight`, `friendly` ou `prism`, `bouncy`, `from_vent` e, num cubo de duto, `vent`, a posição do duto; `PortalGunCubes.TEST_CUBE`) e `good-old-times:test_radio` (o rádio; chaves salvas `on` e `piece`, o próximo trecho, de 1 a 22; `PortalGunCubes.TEST_RADIO`); pacote `portalgun`, execução portalgun-devices.

Música de vitrola da área: `good-old-times:radio_loop` (em `data/good-old-times/jukebox_song/`); pacote `portalgun`, execução pending-061-103. Os outros dois discos tocam as músicas da caixa de música, `good-old-times:still_alive` e `good-old-times:want_you_gone`.

### Portal Gun: energia

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:pellet_launcher` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:pellet_launcher` | item | `portalgun` | portalgun-devices |
| `good-old-times:pellet_catcher` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:pellet_catcher` | item | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_emitter` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_emitter` | item | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_receiver` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_receiver` | item | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_sensor` | bloco | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_sensor` | item | `portalgun` | portalgun-devices |
| `good-old-times:pellet_device` | entidade de bloco | `portalgun` | portalgun-devices |
| `good-old-times:heat_beam_device` | entidade de bloco | `portalgun` | portalgun-devices |

Entidade da área: `good-old-times:energy_pellet` (a esfera de energia que o lançador solta, salva com o mundo; `PortalGunEnergy.ENERGY_PELLET`, pacote `portalgun`, execução portalgun-devices).

### Portal Gun: torretas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:guard_turret` | item | `portalgun` | portalgun-devices |
| `good-old-times:singing_turret` | item | `portalgun` | portalgun-devices |
| `good-old-times:faulty_turret` | item | `portalgun` | portalgun-devices |

Entidades da área: `good-old-times:test_turret` (as três torretas, com o tipo nos dados; chaves salvas `kind`, que é `guard`, `singing` ou `faulty`, e `body_yaw`, o ângulo do corpo em graus; `PortalGunTurrets.TEST_TURRET`) e `good-old-times:turret_bullet` (a bala da torreta de guarda, não salva com o mundo; `PortalGunTurrets.TURRET_BULLET`); pacote `portalgun`, execução portalgun-devices.

### MusicBox

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:music_box` | bloco | `musicbox` | storage-music |
| `good-old-times:music_box` | item | `musicbox` | storage-music |
| `good-old-times:music_box` | entidade de bloco | `musicbox` | storage-music |

Payloads da área: `good-old-times:music_box_open` (abrir a tela da caixa, do servidor para o cliente, posição e música; `MusicBoxPayloads.OpenScreen`), `good-old-times:music_box_play` (tocar a música de uma caixa, do servidor para o cliente, posição e música; `MusicBoxPayloads.Play`) e `good-old-times:music_box_select` (escolher a música de uma caixa, do cliente para o servidor, posição e música; `MusicBoxPayloads.SelectSong`); pacote `musicbox`, execução storage-music.

As três músicas do jar original: eventos de som `good-old-times:musicbox.still_alive`, `good-old-times:musicbox.want_you_gone` e `good-old-times:musicbox.oot_secret` (`MusicBoxSounds`, arquivos em `sounds/musicbox/`) e músicas de toca-discos `good-old-times:still_alive`, `good-old-times:want_you_gone` e `good-old-times:oot_secret` (dados em `data/good-old-times/jukebox_song/`); pacote `musicbox`, execução storage-music.

### EnderStorage

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ender_chest` | bloco | `enderstorage` | storage-music |
| `good-old-times:ender_chest` | item | `enderstorage` | storage-music |
| `good-old-times:ender_chest` | entidade de bloco | `enderstorage` | storage-music |
| `good-old-times:ender_pouch` | item | `enderstorage` | storage-music |
| `good-old-times:ender_chest_dye` | tipo de receita | `enderstorage` | storage-music |

Componente de dados da área: `good-old-times:ender_frequency` (a frequência de um baú do Ender como item, um inteiro de 0 a 4095; salvo com a pilha e enviado ao cliente; `EnderStorage.FREQUENCY`). Dados salvos do mundo da área: `good-old-times:ender_storage` (os inventários de todas as frequências, guardados com o Overworld; `EnderStorageState`). Payload da área: `good-old-times:ender_open` (do servidor para o cliente, quando uma frequência passa a ter alguém com ela aberta ou deixa de ter; `EnderOpenPayload`). Pacote `enderstorage`, execução storage-music. Ficam fora da tabela pelo mesmo motivo de `good-old-times:charge`. Ids só do cliente: o renderizador de modelo especial `good-old-times:ender_chest` (o item do baú desenhado como o baú; `EnderChestItemRenderer`) e as propriedades de modelo de item `good-old-times:ender_colour` (a cor de um botão da frequência; `EnderPouchModelProperties.Colour`) e `good-old-times:ender_open` (a frequência aberta, segundo o payload `good-old-times:ender_open`; `EnderPouchModelProperties.Open`).

### RedPower 2: materiais

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:red_alloy_ingot` | item | `redpower` | redpower-world |
| `good-old-times:blue_alloy_ingot` | item | `redpower` | redpower-world |
| `good-old-times:brass_ingot` | item | `redpower` | redpower-world |
| `good-old-times:silicon_boule` | item | `redpower` | redpower-world |
| `good-old-times:silicon_wafer` | item | `redpower` | redpower-world |
| `good-old-times:blue_doped_wafer` | item | `redpower` | redpower-world |
| `good-old-times:red_doped_wafer` | item | `redpower` | redpower-world |
| `good-old-times:tinplate` | item | `redpower` | redpower-world |
| `good-old-times:fine_copper_wire` | item | `redpower` | redpower-world |
| `good-old-times:fine_iron_wire` | item | `redpower` | redpower-world |
| `good-old-times:silver_nugget` | item | `redpower` | redpower-world |
| `good-old-times:tin_nugget` | item | `redpower` | redpower-world |
| `good-old-times:white_lumar` | item | `redpower` | redpower-world |
| `good-old-times:orange_lumar` | item | `redpower` | redpower-world |
| `good-old-times:magenta_lumar` | item | `redpower` | redpower-world |
| `good-old-times:light_blue_lumar` | item | `redpower` | redpower-world |
| `good-old-times:yellow_lumar` | item | `redpower` | redpower-world |
| `good-old-times:lime_lumar` | item | `redpower` | redpower-world |
| `good-old-times:pink_lumar` | item | `redpower` | redpower-world |
| `good-old-times:gray_lumar` | item | `redpower` | redpower-world |
| `good-old-times:light_gray_lumar` | item | `redpower` | redpower-world |
| `good-old-times:cyan_lumar` | item | `redpower` | redpower-world |
| `good-old-times:purple_lumar` | item | `redpower` | redpower-world |
| `good-old-times:blue_lumar` | item | `redpower` | redpower-world |
| `good-old-times:brown_lumar` | item | `redpower` | redpower-world |
| `good-old-times:green_lumar` | item | `redpower` | redpower-world |
| `good-old-times:red_lumar` | item | `redpower` | redpower-world |
| `good-old-times:black_lumar` | item | `redpower` | redpower-world |
| `good-old-times:copper_coil` | item | `redpower` | redpower-machines |
| `good-old-times:blulectric_motor` | item | `redpower` | redpower-machines |

### RedPower 2: minérios

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ruby_ore` | bloco | `redpower` | redpower-world |
| `good-old-times:ruby_ore` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_ore` | bloco | `redpower` | redpower-world |
| `good-old-times:sapphire_ore` | item | `redpower` | redpower-world |
| `good-old-times:silver_ore` | bloco | `redpower` | redpower-world |
| `good-old-times:silver_ore` | item | `redpower` | redpower-world |
| `good-old-times:tungsten_ore` | bloco | `redpower` | redpower-world |
| `good-old-times:tungsten_ore` | item | `redpower` | redpower-world |
| `good-old-times:nikolite_ore` | bloco | `redpower` | redpower-world |
| `good-old-times:nikolite_ore` | item | `redpower` | redpower-world |
| `good-old-times:ruby_block` | bloco | `redpower` | redpower-world |
| `good-old-times:ruby_block` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_block` | bloco | `redpower` | redpower-world |
| `good-old-times:sapphire_block` | item | `redpower` | redpower-world |
| `good-old-times:ruby` | item | `redpower` | redpower-world |
| `good-old-times:sapphire` | item | `redpower` | redpower-world |
| `good-old-times:nikolite` | item | `redpower` | redpower-world |
| `good-old-times:ore_ruby` | feature | `redpower` | redpower-world |
| `good-old-times:ore_sapphire` | feature | `redpower` | redpower-world |
| `good-old-times:ore_silver` | feature | `redpower` | redpower-world |
| `good-old-times:ore_tungsten` | feature | `redpower` | redpower-world |
| `good-old-times:ore_nikolite` | feature | `redpower` | redpower-world |
| `good-old-times:ore_ruby` | placed feature | `redpower` | redpower-world |
| `good-old-times:ore_sapphire` | placed feature | `redpower` | redpower-world |
| `good-old-times:ore_silver` | placed feature | `redpower` | redpower-world |
| `good-old-times:ore_tungsten` | placed feature | `redpower` | redpower-world |
| `good-old-times:ore_nikolite` | placed feature | `redpower` | redpower-world |
| `good-old-times:add_redpower_ores` | modificador de bioma | `redpower` | redpower-world |

### RedPower 2: pedras

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:marble` | bloco | `redpower` | redpower-world |
| `good-old-times:marble` | item | `redpower` | redpower-world |
| `good-old-times:basalt` | bloco | `redpower` | redpower-world |
| `good-old-times:basalt` | item | `redpower` | redpower-world |
| `good-old-times:marble_brick` | bloco | `redpower` | redpower-world |
| `good-old-times:marble_brick` | item | `redpower` | redpower-world |
| `good-old-times:basalt_cobblestone` | bloco | `redpower` | redpower-world |
| `good-old-times:basalt_cobblestone` | item | `redpower` | redpower-world |
| `good-old-times:basalt_brick` | bloco | `redpower` | redpower-world |
| `good-old-times:basalt_brick` | item | `redpower` | redpower-world |
| `good-old-times:marble` | feature | `redpower` | redpower-world |
| `good-old-times:marble` | placed feature | `redpower` | redpower-world |
| `good-old-times:volcano` | feature | `redpower` | redpower-world |
| `good-old-times:volcano` | placed feature | `redpower` | redpower-world |
| `good-old-times:add_redpower_stone` | modificador de bioma | `redpower` | redpower-world |

### RedPower 2: plantas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:indigo_flower` | bloco | `redpower` | redpower-world |
| `good-old-times:indigo_flower` | item | `redpower` | redpower-world |
| `good-old-times:indigo_dye` | item | `redpower` | redpower-world |
| `good-old-times:flax` | bloco | `redpower` | redpower-world |
| `good-old-times:flax_seeds` | item | `redpower` | redpower-world |
| `good-old-times:indigo_flower` | feature | `redpower` | redpower-world |
| `good-old-times:indigo_flower_plains` | placed feature | `redpower` | redpower-world |
| `good-old-times:indigo_flower_woods` | placed feature | `redpower` | redpower-world |
| `good-old-times:add_indigo_flower_plains` | modificador de bioma | `redpower` | redpower-world |
| `good-old-times:add_indigo_flower_woods` | modificador de bioma | `redpower` | redpower-world |

### RedPower 2: ferramentas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ruby_pickaxe` | item | `redpower` | redpower-world |
| `good-old-times:ruby_axe` | item | `redpower` | redpower-world |
| `good-old-times:ruby_shovel` | item | `redpower` | redpower-world |
| `good-old-times:ruby_sword` | item | `redpower` | redpower-world |
| `good-old-times:ruby_hoe` | item | `redpower` | redpower-world |
| `good-old-times:emerald_pickaxe` | item | `redpower` | redpower-world |
| `good-old-times:emerald_axe` | item | `redpower` | redpower-world |
| `good-old-times:emerald_shovel` | item | `redpower` | redpower-world |
| `good-old-times:emerald_sword` | item | `redpower` | redpower-world |
| `good-old-times:emerald_hoe` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_pickaxe` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_axe` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_shovel` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_sword` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_hoe` | item | `redpower` | redpower-world |
| `good-old-times:wooden_sickle` | item | `redpower` | redpower-world |
| `good-old-times:stone_sickle` | item | `redpower` | redpower-world |
| `good-old-times:iron_sickle` | item | `redpower` | redpower-world |
| `good-old-times:golden_sickle` | item | `redpower` | redpower-world |
| `good-old-times:diamond_sickle` | item | `redpower` | redpower-world |
| `good-old-times:ruby_sickle` | item | `redpower` | redpower-world |
| `good-old-times:emerald_sickle` | item | `redpower` | redpower-world |
| `good-old-times:sapphire_sickle` | item | `redpower` | redpower-world |
| `good-old-times:athame` | item | `redpower` | redpower-world |
| `good-old-times:disjunction` | encantamento | `redpower` | redpower-world |

### RedPower 2: pintura

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:diamond_drawplate` | item | `redpower` | redpower-world |
| `good-old-times:wool_card` | item | `redpower` | redpower-world |
| `good-old-times:paint_can` | item | `redpower` | redpower-world |
| `good-old-times:white_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:orange_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:magenta_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:light_blue_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:yellow_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:lime_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:pink_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:gray_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:light_gray_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:cyan_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:purple_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:blue_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:brown_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:green_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:red_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:black_paint_can` | item | `redpower` | redpower-world |
| `good-old-times:paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:white_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:orange_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:magenta_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:light_blue_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:yellow_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:lime_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:pink_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:gray_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:light_gray_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:cyan_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:purple_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:blue_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:brown_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:green_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:red_paint_brush` | item | `redpower` | redpower-world |
| `good-old-times:black_paint_brush` | item | `redpower` | redpower-world |

### RedPower 2: fornalha de liga

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:alloy_smelting` | tipo de receita | `redpower` | redpower-world |
| `good-old-times:alloy_furnace` | bloco | `redpower` | redpower-world |
| `good-old-times:alloy_furnace` | item | `redpower` | redpower-world |
| `good-old-times:alloy_furnace` | entidade de bloco | `redpower` | redpower-world |
| `good-old-times:alloy_furnace` | menu | `redpower` | redpower-world |

Conquistas (avanços) não são um tipo desta tabela. A aba "RedPower 2" (redpower-world) escreve, pelo datagen, `good-old-times:redpower/` + `root`, `alloy_furnace`, `red_alloy`, `blue_alloy`, `brass`. Como os ids de registro, esses ids não mudam depois do merge: o progresso salvo do jogador os guarda.

### RedPower 2: lâmpadas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:white_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:white_lamp` | item | `redpower` | redpower-world |
| `good-old-times:orange_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:orange_lamp` | item | `redpower` | redpower-world |
| `good-old-times:magenta_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:magenta_lamp` | item | `redpower` | redpower-world |
| `good-old-times:light_blue_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:light_blue_lamp` | item | `redpower` | redpower-world |
| `good-old-times:yellow_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:yellow_lamp` | item | `redpower` | redpower-world |
| `good-old-times:lime_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:lime_lamp` | item | `redpower` | redpower-world |
| `good-old-times:pink_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:pink_lamp` | item | `redpower` | redpower-world |
| `good-old-times:gray_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:gray_lamp` | item | `redpower` | redpower-world |
| `good-old-times:light_gray_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:light_gray_lamp` | item | `redpower` | redpower-world |
| `good-old-times:cyan_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:cyan_lamp` | item | `redpower` | redpower-world |
| `good-old-times:purple_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:purple_lamp` | item | `redpower` | redpower-world |
| `good-old-times:blue_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:blue_lamp` | item | `redpower` | redpower-world |
| `good-old-times:brown_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:brown_lamp` | item | `redpower` | redpower-world |
| `good-old-times:green_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:green_lamp` | item | `redpower` | redpower-world |
| `good-old-times:red_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:red_lamp` | item | `redpower` | redpower-world |
| `good-old-times:black_lamp` | bloco | `redpower` | redpower-world |
| `good-old-times:black_lamp` | item | `redpower` | redpower-world |

### RedPower 2: ajustes

| Id | Tipo | Pacote | Execução |
|---|---|---|---|

### Equivalent Exchange 2

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:ee2_covalence_repair` | tipo de receita | `ee2` | ee2-transmutation |

Componentes de dados dos itens, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:ee2_klein_points` (o EMC guardado numa estrela de Klein; `Ee2Components.KLEIN_POINTS`), `good-old-times:ee2_stored_emc` (o que a Gem of Eternal Density e o Void Ring guardam entre condensações; `Ee2Components.STORED_EMC`), `good-old-times:ee2_charge` (o nível de carga de um item carregável, de 0 ao máximo dele; `Ee2Components.CHARGE`), `good-old-times:ee2_mode` (o modo de forma da pedra filosofal, 0 a 2; `Ee2Components.MODE`), `good-old-times:ee2_active` (se um item passivo está ligado; `Ee2Components.ACTIVE`), `good-old-times:ee2_charge_goal` (o nível até onde o item vai carregar; `Ee2Components.CHARGE_GOAL`) e `good-old-times:ee2_charge_ticks` (os ticks contados para o próximo nível; `Ee2Components.CHARGE_TICKS`); pacote `ee2`, execução ee2-transmutation. Da execução ee2-finish, `good-old-times:ee2_fuel` (o combustível que resta num item de poder, em 16 bits, negativo quando ele deve; ausente = 0; `Ee2Components.FUEL`) e `good-old-times:ee2_density_target` (o id do item que a Gem of Eternal Density ou o Void Ring está consumindo na barra rápida; ausente = nenhum; `Ee2Passive.DENSITY_TARGET`), pacote `ee2`.

Payloads da área: `good-old-times:ee2_key` (uma tecla do Equivalent Exchange 2 apertada, do cliente para o servidor, um VarInt: 0 função extra, 1 carregar, 2 alternar, 3 liberar, 4 botão de ataque; `Ee2Power.KeyPayload`), pacote `ee2`, execuções ee2-transmutation e ee2-finish; e `good-old-times:ee2_held` (as teclas de pulo e de agachar seguradas, do cliente para o servidor quando mudam, um byte: 1 pulo, 2 agachar; `Ee2Power.HeldPayload`), pacote `ee2`, execução ee2-finish; e `good-old-times:ee2_armor_moves` (os poderes da armadura que movem o jogador e estão ligados, do servidor para o cliente quando mudam, um byte: 1 botas, 2 mergulho das calças; `RedPlusPassives.MovesPayload`), pacote `ee2.armor`, execução ee2-finish.

### Equivalent Exchange 2: materiais

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:low_covalence_dust` | item | `ee2` | ee2-transmutation |
| `good-old-times:medium_covalence_dust` | item | `ee2` | ee2-transmutation |
| `good-old-times:high_covalence_dust` | item | `ee2` | ee2-transmutation |
| `good-old-times:alchemical_coal` | item | `ee2` | ee2-transmutation |
| `good-old-times:mobius_fuel` | item | `ee2` | ee2-transmutation |
| `good-old-times:aeternalis_fuel` | item | `ee2` | ee2-transmutation |
| `good-old-times:dark_matter` | item | `ee2` | ee2-transmutation |
| `good-old-times:red_matter` | item | `ee2` | ee2-transmutation |
| `good-old-times:dark_matter_block` | bloco | `ee2` | ee2-transmutation |
| `good-old-times:dark_matter_block` | item | `ee2` | ee2-transmutation |
| `good-old-times:red_matter_block` | bloco | `ee2` | ee2-transmutation |
| `good-old-times:red_matter_block` | item | `ee2` | ee2-transmutation |
| `good-old-times:iron_band` | item | `ee2` | ee2-transmutation |

### Equivalent Exchange 2: estrelas de Klein

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:klein_star_ein` | item | `ee2` | ee2-transmutation |
| `good-old-times:klein_star_zwei` | item | `ee2` | ee2-transmutation |
| `good-old-times:klein_star_drei` | item | `ee2` | ee2-transmutation |
| `good-old-times:klein_star_vier` | item | `ee2` | ee2-transmutation |
| `good-old-times:klein_star_sphere` | item | `ee2` | ee2-transmutation |
| `good-old-times:klein_star_omega` | item | `ee2` | ee2-transmutation |
| `good-old-times:ee2_klein_merge` | tipo de receita | `ee2` | ee2-transmutation |

### Equivalent Exchange 2: itens passivos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:talisman_of_repair` | item | `ee2` | ee2-transmutation |
| `good-old-times:gem_of_eternal_density` | item | `ee2` | ee2-transmutation |
| `good-old-times:black_hole_band` | item | `ee2` | ee2-transmutation |
| `good-old-times:void_ring` | item | `ee2` | ee2-transmutation |

### Equivalent Exchange 2: mesa de transmutação

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:transmutation_tablet` | bloco | `ee2` | ee2-transmutation |
| `good-old-times:transmutation_tablet` | item | `ee2` | ee2-transmutation |
| `good-old-times:portable_transmutation_tablet` | item | `ee2` | ee2-transmutation |
| `good-old-times:alchemical_tome` | item | `ee2` | ee2-transmutation |
| `good-old-times:ee2_transmutation` | menu | `ee2` | ee2-transmutation |

Dados salvos do mundo, fora da tabela: `good-old-times:ee2_transmutation` (a energia latente, a trava e o conhecimento de cada jogador; `TransmutationState`), pacote `ee2`, execução ee2-transmutation.

### Equivalent Exchange 2: pedra filosofal

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:philosophers_stone` | item | `ee2` | ee2-transmutation |

Componente de dados da pedra, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:ee2_stone_ready` (o tempo do jogo a partir do qual ela pode ser usada de novo; ausente, já pode; `Ee2Stone.READY`), pacote `ee2`, execução ee2-transmutation.

Entidade da área: `good-old-times:philosopher_essence` (o projétil que transmuta criaturas, não salvo com o mundo; `Ee2Stone.PHILOSOPHER_ESSENCE`), pacote `ee2`, execução ee2-transmutation.

### Equivalent Exchange 2: baú alquímico

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:alchemical_chest` | bloco | `ee2` | ee2-transmutation |
| `good-old-times:alchemical_chest` | item | `ee2` | ee2-transmutation |
| `good-old-times:alchemical_chest` | entidade de bloco | `ee2` | ee2-transmutation |
| `good-old-times:ee2_alchemical_storage` | menu | `ee2` | ee2-transmutation |

### Equivalent Exchange 2: bolsas alquímicas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:white_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:orange_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:magenta_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:light_blue_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:yellow_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:lime_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:pink_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:gray_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:light_gray_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:cyan_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:purple_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:blue_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:brown_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:green_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:red_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:black_alchemy_bag` | item | `ee2` | ee2-transmutation |
| `good-old-times:loot_ball` | item | `ee2` | ee2-transmutation |
| `good-old-times:combustion` | tipo de dano | `ee2` | ee2-finish |

Dado salvo com o mundo, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:ee2_alchemy_bags` (o conteúdo das bolsas alquímicas, por jogador e cor; `AlchemyBagState`), pacote `ee2`, execução ee2-transmutation.

Tipo de entidade: `good-old-times:loot_ball` (`Ee2Bag.LOOT_BALL_ENTITY`). Componente de dados do item `loot_ball`: `good-old-times:ee2_loot` (a lista das pilhas que ele carrega; `Ee2Bag.LOOT`). Ambos: pacote `ee2`, execução ee2-transmutation.

### Equivalent Exchange 2: pedestal

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:dark_matter_pedestal` | bloco | `ee2` | ee2-finish |
| `good-old-times:dark_matter_pedestal` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_pedestal` | entidade de bloco | `ee2` | ee2-finish |
| `good-old-times:ee2_pedestal` | menu | `ee2` | ee2-finish |

### Equivalent Exchange 2: energia

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:energy_collector` | bloco | `ee2` | ee2-finish |
| `good-old-times:energy_collector` | item | `ee2` | ee2-finish |
| `good-old-times:energy_collector_mk2` | bloco | `ee2` | ee2-finish |
| `good-old-times:energy_collector_mk2` | item | `ee2` | ee2-finish |
| `good-old-times:energy_collector_mk3` | bloco | `ee2` | ee2-finish |
| `good-old-times:energy_collector_mk3` | item | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay` | bloco | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay` | item | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay_mk2` | bloco | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay_mk2` | item | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay_mk3` | bloco | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay_mk3` | item | `ee2` | ee2-finish |
| `good-old-times:energy_collector` | entidade de bloco | `ee2` | ee2-finish |
| `good-old-times:antimatter_relay` | entidade de bloco | `ee2` | ee2-finish |
| `good-old-times:ee2_collector` | menu | `ee2` | ee2-finish |
| `good-old-times:ee2_relay` | menu | `ee2` | ee2-finish |

### Equivalent Exchange 2: máquinas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:energy_condenser` | bloco | `ee2` | ee2-finish |
| `good-old-times:energy_condenser` | item | `ee2` | ee2-finish |
| `good-old-times:energy_condenser` | entidade de bloco | `ee2` | ee2-finish |
| `good-old-times:ee2_condenser` | menu | `ee2` | ee2-finish |
| `good-old-times:dark_matter_furnace` | bloco | `ee2` | ee2-finish |
| `good-old-times:dark_matter_furnace` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_furnace` | bloco | `ee2` | ee2-finish |
| `good-old-times:red_matter_furnace` | item | `ee2` | ee2-finish |
| `good-old-times:ee2_matter_furnace` | entidade de bloco | `ee2` | ee2-finish |
| `good-old-times:ee2_matter_furnace` | menu | `ee2` | ee2-finish |

### Equivalent Exchange 2: pedestal

| Id | Tipo | Pacote | Execução |
|---|---|---|---|

### Equivalent Exchange 2: tocha

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:interdiction_torch` | bloco | `ee2` | ee2-finish |
| `good-old-times:interdiction_wall_torch` | bloco | `ee2` | ee2-finish |
| `good-old-times:interdiction_torch` | item | `ee2` | ee2-finish |
| `good-old-times:interdiction_torch` | entidade de bloco | `ee2` | ee2-finish |

### Equivalent Exchange 2: novas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:nova_catalyst` | bloco | `ee2` | ee2-finish |
| `good-old-times:nova_catalyst` | item | `ee2` | ee2-finish |
| `good-old-times:nova_cataclysm` | bloco | `ee2` | ee2-finish |
| `good-old-times:nova_cataclysm` | item | `ee2` | ee2-finish |
| `good-old-times:nova` | entidade de bloco | `ee2` | ee2-finish |

Tipo de entidade: `good-old-times:nova_primed` (as duas novas acesas; chaves salvas `level`, `catalyst` ou `cataclysm`, `fuse` e `player`, o nome de quem colocou; `Ee2Nova.NOVA_PRIMED`), pacote `ee2`, execução ee2-finish.

### Equivalent Exchange 2: ferramentas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:dark_matter_pickaxe` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_axe` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_shovel` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_hoe` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_sword` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_shears` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_hammer` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_pickaxe` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_axe` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_shovel` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_hoe` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_sword` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_shears` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_hammer` | item | `ee2` | ee2-finish |
| `good-old-times:red_katar` | item | `ee2` | ee2-finish |
| `good-old-times:red_morning_star` | item | `ee2` | ee2-finish |

### Equivalent Exchange 2: armaduras

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:dark_matter_helmet` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_chestplate` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_leggings` | item | `ee2` | ee2-finish |
| `good-old-times:dark_matter_boots` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_helmet` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_chestplate` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_leggings` | item | `ee2` | ee2-finish |
| `good-old-times:red_matter_boots` | item | `ee2` | ee2-finish |
| `good-old-times:abyss_helmet` | item | `ee2` | ee2-finish |
| `good-old-times:infernal_armor` | item | `ee2` | ee2-finish |
| `good-old-times:gravity_greaves` | item | `ee2` | ee2-finish |
| `good-old-times:hurricane_boots` | item | `ee2` | ee2-finish |

### Equivalent Exchange 2: elementos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:destruction_catalyst` | item | `ee2` | ee2-finish |
| `good-old-times:hyperkinetic_lens` | item | `ee2` | ee2-finish |
| `good-old-times:catalytic_lens` | item | `ee2` | ee2-finish |
| `good-old-times:evertide_amulet` | item | `ee2` | ee2-finish |
| `good-old-times:volcanite_amulet` | item | `ee2` | ee2-finish |
| `good-old-times:swiftwolfs_rending_gale` | item | `ee2` | ee2-finish |
| `good-old-times:ring_of_ignition` | item | `ee2` | ee2-finish |
| `good-old-times:zero_ring` | item | `ee2` | ee2-finish |

Tipos de entidade, os projéteis: `good-old-times:hyperkinesis` (`Ee2Elements.HYPERKINESIS`), `good-old-times:water_essence` (`Ee2Elements.WATER_ESSENCE`), `good-old-times:lava_essence` (`Ee2Elements.LAVA_ESSENCE`), `good-old-times:wind_essence` (`Ee2Elements.WIND_ESSENCE`) e `good-old-times:pyrokinesis` (`Ee2Elements.PYROKINESIS`). Componentes de dados dos itens: `good-old-times:ee2_catalyst_ready` (o tempo de jogo a partir do qual um catalisador cava de novo; ausente = agora; `ElementComponents.READY`) e `good-old-times:ee2_pushing` (se o Swiftwolf's Rending Gale empurra monstros; ausente = não; `ElementComponents.PUSHING`). Pacote `ee2`, execução ee2-finish.

### Equivalent Exchange 2: anéis

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:harvest_goddess_band` | item | `ee2` | ee2-finish |
| `good-old-times:archangels_smite` | item | `ee2` | ee2-finish |
| `good-old-times:ring_of_arcana` | item | `ee2` | ee2-finish |

Entidade da área: `good-old-times:grim_arrow` (a flecha do Archangel's Smite, salva com o mundo como as do jogo; `Ee2Rings.GRIM_ARROW`), pacote `ee2`, execução ee2-finish.

Componente de dados da área, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:ee2_arcane_mode` (o elemento do Ring of Arcana: `ice`, `fire`, `wind` ou `earth`; ausente = um anel que nunca esteve num inventário; `Ee2Rings.ARCANE_MODE`), pacote `ee2`, execução ee2-finish. O anel reusa `good-old-times:ee2_catalyst_ready` para a espera do seu raio.

### Equivalent Exchange 2: dispositivos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|

### RedPower 2: microblocos, serras e bancada

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:iron_handsaw` | item | `redpower` | redpower-microblocks |
| `good-old-times:ruby_handsaw` | item | `redpower` | redpower-microblocks |
| `good-old-times:emerald_handsaw` | item | `redpower` | redpower-microblocks |
| `good-old-times:sapphire_handsaw` | item | `redpower` | redpower-microblocks |
| `good-old-times:diamond_handsaw` | item | `redpower` | redpower-microblocks |
| `good-old-times:microblock` | bloco | `redpower` | redpower-microblocks |
| `good-old-times:microblock` | item | `redpower` | redpower-microblocks |
| `good-old-times:microblock` | entidade de bloco | `redpower` | redpower-microblocks |
| `good-old-times:microblock_crafting` | tipo de receita | `redpower` | redpower-microblocks |
| `good-old-times:screwdriver` | item | `redpower` | redpower-microblocks |
| `good-old-times:project_table` | bloco | `redpower` | redpower-microblocks |
| `good-old-times:project_table` | item | `redpower` | redpower-microblocks |
| `good-old-times:project_table` | entidade de bloco | `redpower` | redpower-microblocks |
| `good-old-times:project_table` | menu | `redpower` | redpower-microblocks |

Componente de dados da área, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:microblock` (o que o item de microbloco carrega), pacote `redpower`, execução redpower-microblocks.

### RedPower 2: fios

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:redpower_wire` | bloco | `redpower` | redpower-signals |
| `good-old-times:redpower_wire` | entidade de bloco | `redpower` | redpower-signals |
| `good-old-times:red_alloy_wire` | item | `redpower` | redpower-signals |
| `good-old-times:white_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:orange_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:magenta_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:light_blue_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:yellow_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:lime_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:pink_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:gray_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:light_gray_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:cyan_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:purple_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:blue_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:brown_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:green_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:red_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:black_insulated_wire` | item | `redpower` | redpower-signals |
| `good-old-times:bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:white_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:orange_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:magenta_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:light_blue_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:yellow_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:lime_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:pink_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:gray_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:light_gray_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:cyan_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:purple_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:blue_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:brown_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:green_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:red_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:black_bundled_cable` | item | `redpower` | redpower-signals |
| `good-old-times:blue_alloy_wire` | item | `redpower` | redpower-signals |
| `good-old-times:jacketed_wire` | item | `redpower` | redpower-signals |
| `good-old-times:jacketed_cable` | item | `redpower` | redpower-signals |
| `good-old-times:jacketed_blue_alloy_wire` | item | `redpower` | redpower-signals |
| `good-old-times:redpower_jacket` | tipo de receita | `redpower` | redpower-signals |
| `good-old-times:ribbon_cable` | item | `redpower` | redpower-machines |

### RedPower 2: lógica

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:stone_wafer` | item | `redpower` | redpower-signals |
| `good-old-times:stone_wire` | item | `redpower` | redpower-signals |
| `good-old-times:stone_anode` | item | `redpower` | redpower-signals |
| `good-old-times:stone_cathode` | item | `redpower` | redpower-signals |
| `good-old-times:stone_pointer` | item | `redpower` | redpower-signals |
| `good-old-times:stone_redwire` | item | `redpower` | redpower-signals |
| `good-old-times:plate_assembly` | item | `redpower` | redpower-signals |
| `good-old-times:silicon_chip` | item | `redpower` | redpower-signals |
| `good-old-times:tainted_silicon_chip` | item | `redpower` | redpower-signals |
| `good-old-times:stone_bundle` | item | `redpower` | redpower-signals |
| `good-old-times:redpower_gate` | bloco | `redpower` | redpower-signals |
| `good-old-times:redpower_gate` | entidade de bloco | `redpower` | redpower-signals |
| `good-old-times:redpower_timer` | item | `redpower` | redpower-signals |
| `good-old-times:sequencer` | item | `redpower` | redpower-signals |
| `good-old-times:state_cell` | item | `redpower` | redpower-signals |
| `good-old-times:rs_latch` | item | `redpower` | redpower-signals |
| `good-old-times:nor_gate` | item | `redpower` | redpower-signals |
| `good-old-times:redpower_or_gate` | item | `redpower` | redpower-signals |
| `good-old-times:nand_gate` | item | `redpower` | redpower-signals |
| `good-old-times:redpower_and_gate` | item | `redpower` | redpower-signals |
| `good-old-times:xnor_gate` | item | `redpower` | redpower-signals |
| `good-old-times:xor_gate` | item | `redpower` | redpower-signals |
| `good-old-times:pulse_former` | item | `redpower` | redpower-signals |
| `good-old-times:toggle_latch` | item | `redpower` | redpower-signals |
| `good-old-times:not_gate` | item | `redpower` | redpower-signals |
| `good-old-times:buffer_gate` | item | `redpower` | redpower-signals |
| `good-old-times:multiplexer` | item | `redpower` | redpower-signals |
| `good-old-times:redpower_repeater` | item | `redpower` | redpower-signals |
| `good-old-times:synchronizer` | item | `redpower` | redpower-signals |
| `good-old-times:randomizer` | item | `redpower` | redpower-signals |
| `good-old-times:transparent_latch` | item | `redpower` | redpower-signals |
| `good-old-times:light_sensor` | item | `redpower` | redpower-signals |
| `good-old-times:null_cell` | item | `redpower` | redpower-signals |
| `good-old-times:invert_cell` | item | `redpower` | redpower-signals |
| `good-old-times:non_invert_cell` | item | `redpower` | redpower-signals |
| `good-old-times:redpower_counter` | item | `redpower` | redpower-signals |
| `good-old-times:bus_transceiver` | item | `redpower` | redpower-signals |

### Wireless Redstone

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:obsidian_stick` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:stone_bowl` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:rether_pearl` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_transceiver` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:blaze_transceiver` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:receiver_dish` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:blaze_receiver_dish` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_triangulator` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_remote` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_sniffer` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:private_sniffer` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_map` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_tracker` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:rep` | item | `wirelessredstone` | redpower-microblocks |
| `good-old-times:bolt` | tipo de dano | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_wake` | tipo de ticket | `wirelessredstone` | redpower-microblocks |
| `good-old-times:wireless_transmitter` | bloco | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_transmitter` | entidade de bloco | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_receiver` | bloco | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_receiver` | entidade de bloco | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_jammer` | bloco | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_jammer` | entidade de bloco | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_transmitter` | item | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_receiver` | item | `wirelessredstone` | redpower-signals |
| `good-old-times:wireless_jammer` | item | `wirelessredstone` | redpower-signals |

Componente de dados da área, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:wireless_frequency` (a frequência guardada no item), pacote `wirelessredstone`, execução redpower-microblocks.

Componente de dados da área, fora da tabela pelo mesmo motivo: `good-old-times:wireless_remote_on` (o controle remoto ligado, uma marca sem conteúdo; salvo com a pilha e enviado ao cliente; `RemoteItem.LIT`), pacote `wirelessredstone`, execução redpower-microblocks.

Payloads da área: do servidor para o cliente, `good-old-times:wireless_frequency_open` (abrir a tela da frequência, a mão) e `good-old-times:wireless_names` (a tabela de nomes e cores); do cliente para o servidor, `good-old-times:wireless_frequency_set` (mão e frequência), `good-old-times:wireless_name_set` (frequência e nome), `good-old-times:wireless_name_remove` (frequência) e `good-old-times:wireless_colour_set` (frequência e lugar do lumar no inventário). Classe `FrequencyPayloads`, pacote `wirelessredstone`, execução redpower-microblocks. Os da peça sem fio colocada, na mesma classe, execução redpower-signals: do servidor para o cliente, `good-old-times:wireless_part_open` (abrir a tela da frequência do bloco: posição e frequência); do cliente para o servidor, `good-old-times:wireless_part_set` (posição e frequência). Id só do cliente: o tipo de modelo de item `good-old-times:wireless_part` (a peça desenhada em código; `WirelessPartItemModel`).

Payloads dos farejadores: do servidor para o cliente, `good-old-times:wireless_sniffer_open` (abrir a tela, e se é a do Farejador Privado), `good-old-times:wireless_sniffer_state` (o estado de todas as frequências, um bit para cada), `good-old-times:wireless_sniffer_change` (uma frequência que ligou ou desligou) e `good-old-times:wireless_sniffer_jammed` (o jogador está bloqueado); do cliente para o servidor, `good-old-times:wireless_sniffer_closed` (a tela fechou). Classe `SnifferPayloads`, pacote `wirelessredstone`, execução redpower-microblocks.

Payload do mapa sem fio: do servidor para o cliente, `good-old-times:wireless_map_nodes` (os pontos dos mapas nas mãos do jogador; `MapNodesPayload`), pacote `wirelessredstone`, execução redpower-microblocks.

Payloads do triangulador e do controle remoto: do servidor para o cliente, `good-old-times:wireless_needle` (a leitura nova da agulha de uma frequência; `DevicePayloads.NeedlePayload`); do cliente para o servidor, `good-old-times:wireless_remote_release` (o jogador soltou o botão do controle; `DevicePayloads.ReleasePayload`). O id `good-old-times:wireless_needle` é também, no cliente, a cor da agulha e a propriedade que escolhe o desenho dela no modelo do item (`WirelessDevicesClient`). Pacote `wirelessredstone`, execução redpower-microblocks.

Tipos de entidade, fora da tabela pelo mesmo motivo: `good-old-times:wireless_tracker` (o rastreador lançado ou preso a um alvo) e `good-old-times:rep` (o REP em voo), pacote `wirelessredstone`, execução redpower-microblocks.

Payload da área, fora da tabela pelo mesmo motivo: `good-old-times:wireless_bolt` (um raio a desenhar, do servidor para o cliente: as duas pontas e a semente; `BoltServer.BoltPayload`), pacote `wirelessredstone`, execução redpower-microblocks.

Dado salvo com o mundo, fora da tabela pelo mesmo motivo: `good-old-times:wireless_ether` (as frequências e os transmissores), pacote `wirelessredstone`, execução redpower-microblocks.

Grupo de recarga, fora da tabela pelo mesmo motivo: `good-old-times:rep_throw` (o intervalo entre dois lançamentos do REP; `RepItem`). Tipo de modelo de item, no cliente: `good-old-times:moving` (o do rastreador, que se move também no inventário; `WirelessEntitiesClient`). Ambos: pacote `wirelessredstone`, execução redpower-microblocks.

### Equivalent Exchange 2: pedras, relógio, olho e varas

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:body_stone` | item | `ee2` | ee2-finish |
| `good-old-times:soul_stone` | item | `ee2` | ee2-finish |
| `good-old-times:life_stone` | item | `ee2` | ee2-finish |
| `good-old-times:mind_stone` | item | `ee2` | ee2-finish |
| `good-old-times:watch_of_flowing_time` | item | `ee2` | ee2-finish |
| `good-old-times:mercurial_eye` | item | `ee2` | ee2-finish |
| `good-old-times:low_divining_rod` | item | `ee2` | ee2-finish |
| `good-old-times:medium_divining_rod` | item | `ee2` | ee2-finish |
| `good-old-times:high_divining_rod` | item | `ee2` | ee2-finish |
| `good-old-times:mercurial_eye` | menu | `ee2` | ee2-finish |

Componente de dados da área, fora da tabela pelo mesmo motivo dos do laser: `good-old-times:ee2_stored_experience` (os pontos de experiência guardados na pedra da mente; ausente = 0; `Ee2Devices.STORED_EXPERIENCE`), pacote `ee2`, execução ee2-finish. As varas de adivinhação reusam `good-old-times:ee2_mode` (o alcance, 0 a 2) e `good-old-times:ee2_stone_ready` (o fim da espera).

Dados salvos do mundo, fora da tabela: `good-old-times:ee2_mercurial_eye` (a estrela e o bloco alvo dos olhos mercuriais de cada jogador; `MercurialState`), pacote `ee2`, execução ee2-finish.

### RedPower 2: computador

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:redpower_cpu` | bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_cpu` | item | `redpower` | redpower-machines |
| `good-old-times:redpower_cpu` | entidade de bloco | `redpower` | redpower-machines |
| `good-old-times:backplane` | bloco | `redpower` | redpower-machines |
| `good-old-times:backplane` | item | `redpower` | redpower-machines |
| `good-old-times:backplane` | entidade de bloco | `redpower` | redpower-machines |
| `good-old-times:ram_module` | item | `redpower` | redpower-machines |
| `good-old-times:redpower_monitor` | bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_monitor` | item | `redpower` | redpower-machines |
| `good-old-times:redpower_monitor` | entidade de bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_monitor` | menu | `redpower` | redpower-machines |
| `good-old-times:redpower_cpu` | menu | `redpower` | redpower-machines |
| `good-old-times:io_expander` | bloco | `redpower` | redpower-machines |
| `good-old-times:io_expander` | item | `redpower` | redpower-machines |
| `good-old-times:io_expander` | entidade de bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_bus_id` | menu | `redpower` | redpower-machines |

Payloads da área: do servidor para o cliente, `good-old-times:redpower_monitor_rows` (o cursor e as linhas que mudaram, a quem está com a tela aberta); do cliente para o servidor, `good-old-times:redpower_monitor_key` (uma tecla), `good-old-times:redpower_cpu_set` (um endereço ou um dos três botões da tela do processador; `CpuMenu.Set`) e `good-old-times:redpower_bus_id_set` (o endereço de uma parte do barramento; `BusIdMenu.Set`). Os outros são da classe `DisplayPayloads`, pacote `redpower`, execução redpower-machines.

### RedPower 2: tubos

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:redpower_tube` | bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_tube` | entidade de bloco | `redpower` | redpower-machines |
| `good-old-times:pneumatic_tube` | item | `redpower` | redpower-machines |
| `good-old-times:redstone_tube` | item | `redpower` | redpower-machines |
| `good-old-times:restriction_tube` | item | `redpower` | redpower-machines |

### RedPower 2: máquinas de itens

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:deployer` | bloco | `redpower` | redpower-machines |
| `good-old-times:deployer` | item | `redpower` | redpower-machines |
| `good-old-times:block_breaker` | bloco | `redpower` | redpower-machines |
| `good-old-times:block_breaker` | item | `redpower` | redpower-machines |
| `good-old-times:transposer` | bloco | `redpower` | redpower-machines |
| `good-old-times:transposer` | item | `redpower` | redpower-machines |
| `good-old-times:redpower_filter` | bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_filter` | item | `redpower` | redpower-machines |
| `good-old-times:item_detector` | bloco | `redpower` | redpower-machines |
| `good-old-times:item_detector` | item | `redpower` | redpower-machines |
| `good-old-times:regulator` | bloco | `redpower` | redpower-machines |
| `good-old-times:regulator` | item | `redpower` | redpower-machines |
| `good-old-times:ejector` | bloco | `redpower` | redpower-machines |
| `good-old-times:ejector` | item | `redpower` | redpower-machines |
| `good-old-times:redpower_relay` | bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_relay` | item | `redpower` | redpower-machines |
| `good-old-times:buffer_chest` | bloco | `redpower` | redpower-machines |
| `good-old-times:buffer_chest` | item | `redpower` | redpower-machines |
| `good-old-times:igniter` | bloco | `redpower` | redpower-machines |
| `good-old-times:igniter` | item | `redpower` | redpower-machines |
| `good-old-times:assembler` | bloco | `redpower` | redpower-machines |
| `good-old-times:assembler` | item | `redpower` | redpower-machines |
| `good-old-times:redpower_machine` | entidade de bloco | `redpower` | redpower-machines |
| `good-old-times:redpower_machine` | menu | `redpower` | redpower-machines |

Payload da área, do cliente para o servidor: `good-old-times:redpower_machine_press` (apertar um botão da tela aberta: menu, botão e sentido). Classe `MachinePayloads`, pacote `redpower`, execução redpower-machines.

### RedPower 2: disco

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:floppy_disk` | item | `redpower` | redpower-machines |
| `good-old-times:forth_boot_disk` | item | `redpower` | redpower-machines |
| `good-old-times:disk_drive` | bloco | `redpower` | redpower-machines |
| `good-old-times:disk_drive` | item | `redpower` | redpower-machines |
| `good-old-times:disk_drive` | entidade de bloco | `redpower` | redpower-machines |

Componentes de item da área: `good-old-times:disk_serial` (a série de um disquete, que dá nome ao arquivo dele) e `good-old-times:disk_label` (o nome que um programa deu a ele), dois textos de até 64 letras, salvos com a pilha e enviados ao cliente (`RedPowerDisks.SERIAL` e `LABEL`; `redpower-2-disco.md`).
