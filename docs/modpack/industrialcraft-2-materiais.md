# IndustrialCraft 2: materiais

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: registro em `com.goodoldtimes.ic2.Ic2Materials`; dados (etiquetas, receitas de fornalha, modelos) em `Ic2MaterialsData`, no datagen do cliente; texturas originais, cortadas pelas tabelas de `tools/tables/sprites/`. Os ids são os nomes da 1.2.5 e ficam na tabela `### IC2: materiais` de `ids.md`. As receitas de bancada destes itens e as que cruzam as áreas do IndustrialCraft 2 ficam em `Ic2CraftingData` (seção "Receitas de bancada" abaixo).

## Pós e lingotes

Itens simples, empilham até 64. Na aba criativa, nesta ordem, depois dos cabos.

| Id | Nome | De onde vem em 1.2.5 |
|---|---|---|
| `good-old-times:coal_dust` | Coal Dust (Pó de Carvão) | macerador (carvão); secando o pó de carvão hidratado na fornalha |
| `good-old-times:iron_dust` | Iron Dust (Pó de Ferro) | macerador (minério de ferro dá dois; lingote de ferro ou de ferro refinado dá um); bancada, duas pitadas de pó de ferro |
| `good-old-times:gold_dust` | Gold Dust (Pó de Ouro) | macerador (minério de ouro dá dois; lingote dá um) |
| `good-old-times:copper_dust` | Copper Dust (Pó de Cobre) | macerador (minério de cobre dá dois; lingote dá um) |
| `good-old-times:tin_dust` | Tin Dust (Pó de Estanho) | macerador (minério de estanho dá dois; lingote dá um) |
| `good-old-times:bronze_dust` | Bronze Dust (Pó de Bronze) | bancada, três pós de cobre e um de estanho dão dois |
| `good-old-times:silver_dust` | Silver Dust (Pó de Prata) | macerador (minério de prata dá dois; lingote dá um; os dois vinham de outro mod) |
| `good-old-times:clay_dust` | Clay Dust (Pó de Argila) | macerador (um bloco de argila dá dois) |
| `good-old-times:small_iron_dust` | Small Pile of Iron Dust (Pitada de Pó de Ferro) | bancada, pós de cobre e de estanho alternados |
| `good-old-times:hydrated_coal_dust` | Hydrated Coal Dust (Pó de Carvão Hidratado) | bancada, pó de carvão com água (balde ou célula) |
| `good-old-times:refined_iron_ingot` | Refined Iron (Ferro Refinado) | fornalha, a partir do lingote de ferro; bancada, um bloco de máquina desfeito dá oito |
| `good-old-times:mixed_metal_ingot` | Mixed Metal Ingot (Lingote de Metal Misto) | bancada, uma fileira de três lingotes de ferro refinado, uma de bronze e uma de estanho dão dois |
| `good-old-times:uranium_ingot` | Refined Uranium (Urânio Refinado) | compressor (minério de urânio ou o urânio que ele solta) |

### Receitas de fornalha

Cada uma na fornalha (200 ticks) e no alto-forno (100 ticks), sem experiência, salvo o pó de carvão hidratado, que só seca na fornalha. Os ids seguem a forma das receitas de estanho: `<resultado>_from_smelting_<entrada>` e `<resultado>_from_blasting_<entrada>`.

| Entrada | Resultado |
|---|---|
| lingote de ferro do jogo | `refined_iron_ingot` |
| `iron_dust` | lingote de ferro do jogo |
| `gold_dust` | lingote de ouro do jogo |
| `copper_dust` | lingote de cobre do jogo |
| `tin_dust` | `tin_ingot` |
| `bronze_dust` | `bronze_ingot` |
| `silver_dust` | `silver_ingot` |
| `hydrated_coal_dust` (só fornalha) | `coal_dust` |

Em 1.2.5 o pó de prata só virava lingote quando outro mod do modpack registrava um lingote de prata; aqui o lingote é o do núcleo (`good-old-times:silver_ingot`). O alto-forno e a experiência não existiam em 1.2.5; o alto-forno leva a metade do tempo, como no jogo, e a experiência fica em zero.

### Etiquetas comuns

| Etiqueta | Itens |
|---|---|
| `c:dusts/coal`, `c:dusts/iron`, `c:dusts/gold`, `c:dusts/copper`, `c:dusts/tin`, `c:dusts/bronze`, `c:dusts/silver`, `c:dusts/clay` | o pó de mesmo nome |
| `c:dusts` | os oito pós acima |
| `c:ingots/refined_iron` | ferro refinado |
| `c:ingots/uranium` | urânio refinado |
| `c:ingots` | ferro refinado e urânio refinado, além dos lingotes do núcleo |

## Peças, melhorias e carcaças de máquina

Itens simples, empilham até 64, inclusive as três melhorias (o efeito delas nas máquinas fica com a especificação das máquinas). Na aba criativa, depois dos pós e lingotes, na ordem da tabela.

| Id | Nome | Observação |
|---|---|---|
| `good-old-times:electronic_circuit` | Electronic Circuit (Circuito Eletrônico) | peça de quase toda máquina |
| `good-old-times:advanced_circuit` | Advanced Circuit (Circuito Avançado) | |
| `good-old-times:advanced_alloy` | Advanced Alloy (Liga Avançada) | o compressor faz a partir do lingote de metal misto |
| `good-old-times:carbon_fibre` | Raw Carbon Fibre (Fibra de Carbono Bruta) | |
| `good-old-times:carbon_mesh` | Raw Carbon Mesh (Malha de Carbono Bruta) | |
| `good-old-times:carbon_plate` | Carbon Plate (Placa de Carbono) | |
| `good-old-times:coal_ball` | Coal Ball (Bola de Carvão) | |
| `good-old-times:compressed_coal_ball` | Compressed Coal Ball (Bola de Carvão Comprimida) | |
| `good-old-times:coal_chunk` | Coal Chunk (Pedaço de Carvão) | |
| `good-old-times:plantball` | Plantball (Bola de Plantas) | |
| `good-old-times:compressed_plants` | Compressed Plants (Plantas Comprimidas) | |
| `good-old-times:hydrated_coal` | H. Coal (Carvão H.) | |
| `good-old-times:scrap` | Scrap (Sucata) | |
| `good-old-times:scrap_box` | Scrap Box (Caixa de Sucata) | nove sucatas; usada na mão, dá um item de uma lista (abaixo) |
| `good-old-times:uu_matter` | UU-Matter (Matéria UU) | raridade incomum (nome em amarelo) |
| `good-old-times:iridium_ore` | Iridium Ore (Minério de Irídio) | um item, não um bloco; raridade incomum |
| `good-old-times:overclocker_upgrade` | Overclocker Upgrade (Melhoria de Overclock) | |
| `good-old-times:transformer_upgrade` | Transformer Upgrade (Melhoria de Transformador) | |
| `good-old-times:energy_storage_upgrade` | Energy Storage Upgrade (Melhoria de Armazenamento de Energia) | |

As duas carcaças são blocos simples, sem bloco de entidade:

| Id | Tipo | Propriedades |
|---|---|---|
| `good-old-times:machine_block` | bloco + item | Machine Block (Bloco de Máquina): cor de mapa de metal, dureza 2, som de metal, qualquer picareta, solta a si mesmo |
| `good-old-times:advanced_machine_block` | bloco + item | Advanced Machine Block (Bloco de Máquina Avançado): os mesmos valores |

Resistência a explosão: em 1.2.5 as máquinas só definiam a dureza, e a resistência seguia dela; `strength(2)` sem segundo valor dá a mesma resistência na escala atual. Mineração: os dois estão em `minecraft:mineable/pickaxe`, sem exigência de nível.

## Células e latas

Itens que empilham até 64. Na aba criativa, depois das carcaças, na ordem da tabela.

| Id | Nome | Observação |
|---|---|---|
| `good-old-times:empty_cell` | Empty Cell (Célula Vazia) | recolhe água ou lava (abaixo) |
| `good-old-times:water_cell` | Water Cell (Célula de Água) | |
| `good-old-times:lava_cell` | Lava Cell (Célula de Lava) | |
| `good-old-times:hydrated_coal_cell` | H. Coal Cell (Célula de Carvão H.) | |
| `good-old-times:bio_cell` | Bio Cell (Célula Bio) | |
| `good-old-times:coalfuel_cell` | Coalfuel Cell (Célula de Combustível de Carvão) | |
| `good-old-times:biofuel_cell` | Biofuel Cell (Célula de Biocombustível) | |
| `good-old-times:electrolyzed_water_cell` | Electrolyzed Water Cell (Célula de Água Eletrolisada) | |
| `good-old-times:coolant_cell` | Coolant Cell (Célula de Refrigerante) | item simples aqui; o comportamento no reator fica com a especificação do reator |
| `good-old-times:tin_can` | Tin Can (Lata de Estanho) | |
| `good-old-times:filled_tin_can` | Filled Tin Can (Lata de Estanho Cheia) | comida (abaixo) |

### Célula vazia

Usada com o jogador olhando para um bloco de água ou de lava ao alcance da mão, a célula vazia recolhe o líquido quando três condições valem: o bloco é uma **fonte** (água ou lava corrente não serve), o jogador pode mudar aquele bloco, e a célula cheia cabe no inventário (numa pilha com espaço ou num espaço vazio, conferido antes de gastar a célula vazia). Então a fonte some, uma célula vazia é gasta e uma célula de água ou de lava vai para o inventário. A linha de visão só para em fontes: ela atravessa a água ou lava corrente e alcança a fonte que estiver atrás, e um líquido corrente sozinho nunca é recolhido. Não toca som, como em 1.2.5. No modo criativo a célula vazia não é gasta.

### Lata de estanho cheia

Comida de 2 pontos de fome com modificador de saturação 0,95, comida em 20 ticks. Ao terminar de comer, o jogador também recupera 2 pontos de vida e recebe uma lata vazia de volta; se o inventário não tiver espaço, a lata cai aos pés dele.

## Receitas de bancada

As formas são as da 1.95b. Um ingrediente é uma etiqueta `c:` quando existe uma que, no jogo, tem exatamente o item da 1.2.5 (metais, gemas, pós e as etiquetas `normal`/`colorless` de bloco); o próprio item nos demais casos. "Qualquer folha" e "qualquer muda" são `#minecraft:leaves` e `#minecraft:saplings` (a muda de seringueira está nela). Cada receita fica em `good-old-times:<arquivo>`; o teste `Ic2MaterialCraftingDataTest` confere esta tabela.

Em linhas separadas por `/`, as fileiras da grade (forma); "sem forma" é receita sem posição.

| Arquivo | Grade | Legenda | Resultado |
|---|---|---|---|
| `machine_block` | `III/I I/III` | I `#c:ingots/refined_iron` | 1 `machine_block` |
| `refined_iron_ingot_from_machine_block` | sem forma | `machine_block` | 8 `refined_iron_ingot` |
| `advanced_machine_block` | ` A /CMC/ A ` | A `advanced_alloy`, C `carbon_plate`, M `machine_block` | 1 `advanced_machine_block` |
| `advanced_machine_block_alt` | ` C /AMA/ C ` | idem | 1 `advanced_machine_block` |
| `electronic_circuit` | `CCC/RIR/CCC` | C `copper_cable`, R `#c:dusts/redstone`, I `#c:ingots/refined_iron` | 1 `electronic_circuit` |
| `electronic_circuit_alt` | `CRC/CIC/CRC` | idem | 1 `electronic_circuit` |
| `advanced_circuit` | `RGR/LCL/RGR` | R `#c:dusts/redstone`, G `#c:dusts/glowstone`, L `#c:gems/lapis`, C `electronic_circuit` | 1 `advanced_circuit` |
| `advanced_circuit_alt` | `RLR/GCG/RLR` | idem | 1 `advanced_circuit` |
| `plantball` | `PPP/P P/PPP` | P `#c:crops/wheat` | 1 `plantball` |
| `plantball_from_sugar_cane` | `PPP/P P/PPP` | P `#c:crops/sugar_cane` | 1 `plantball` |
| `plantball_from_wheat_seeds` | `PPP/P P/PPP` | P `#c:seeds/wheat` | 1 `plantball` |
| `plantball_from_leaves` | `PPP/P P/PPP` | P `#minecraft:leaves` | 1 `plantball` |
| `plantball_from_saplings` | `PPP/P P/PPP` | P `#minecraft:saplings` | 2 `plantball` |
| `plantball_from_short_grass` | `PPP/P P/PPP` | P grama baixa do jogo | 1 `plantball` |
| `carbon_fibre` | `CC/CC` | C `#c:dusts/coal` | 1 `carbon_fibre` |
| `carbon_mesh` | sem forma | 2 `carbon_fibre` | 1 `carbon_mesh` |
| `coal_ball` | `CCC/CFC/CCC` | C `#c:dusts/coal`, F sílex | 1 `coal_ball` |
| `coal_chunk` | `###/#O#/###` | # `compressed_coal_ball`, O `#c:obsidians/normal` | 1 `coal_chunk` |
| `coal_chunk_from_iron_block` | `###/#O#/###` | # `compressed_coal_ball`, O `#c:storage_blocks/iron` | 1 `coal_chunk` |
| `coal_chunk_from_bricks` | `###/#O#/###` | # `compressed_coal_ball`, O bloco de tijolos | 1 `coal_chunk` |
| `small_iron_dust` | `CTC/TCT/CTC` | C `#c:dusts/copper`, T `#c:dusts/tin` | 1 `small_iron_dust` |
| `small_iron_dust_alt` | `TCT/CTC/TCT` | idem | 1 `small_iron_dust` |
| `iron_dust_from_small_iron_dust` | sem forma | 2 `small_iron_dust` | 1 `iron_dust` |
| `hydrated_coal_dust` | `CCC/CWC/CCC` | C `#c:dusts/coal`, W `#c:buckets/water` | 8 `hydrated_coal_dust` |
| `hydrated_coal_dust_from_water_cell` | `CCC/CWC/CCC` | C `#c:dusts/coal`, W `water_cell` | 8 `hydrated_coal_dust` |
| `hydrated_coal_dust_shapeless` | sem forma | `#c:dusts/coal`, `#c:buckets/water` | 1 `hydrated_coal_dust` |
| `hydrated_coal_dust_shapeless_from_water_cell` | sem forma | `#c:dusts/coal`, `water_cell` | 1 `hydrated_coal_dust` |
| `bronze_dust` | sem forma | `#c:dusts/tin`, 3 `#c:dusts/copper` | 2 `bronze_dust` |
| `mixed_metal_ingot` | `III/BBB/TTT` | I `#c:ingots/refined_iron`, B `#c:ingots/bronze`, T `#c:ingots/tin` | 2 `mixed_metal_ingot` |
| `empty_cell` | ` T /T T/ T ` | T `#c:ingots/tin` | 16 `empty_cell` |
| `water_cell` | sem forma | `empty_cell`, `#c:buckets/water` | 1 `water_cell` |
| `lava_cell` | sem forma | `empty_cell`, `#c:buckets/lava` | 1 `lava_cell` |
| `obsidian_from_cells` | sem forma | 2 `water_cell`, 2 `lava_cell` | 1 obsidiana do jogo |
| `hydrated_coal_cell` | sem forma | `empty_cell`, `hydrated_coal` | 1 `hydrated_coal_cell` |
| `bio_cell` | sem forma | `empty_cell`, `compressed_plants` | 1 `bio_cell` |
| `tin_can` | `T T/TTT` | T `#c:ingots/tin` | 4 `tin_can` |
| `sticky_piston_from_sticky_resin` | sem forma | pistão do jogo, `sticky_resin` | 1 pistão grudento do jogo |
| `torch_from_sticky_resin` | `R/I` | R `sticky_resin`, I `#c:rods/wooden` | 4 tochas do jogo |
| `bucket_from_tin_ingot` | `T T/ T ` | T `#c:ingots/tin` | 1 balde do jogo |
| `glowstone_dust_from_gold_dust` | `RGR/GRG/RGR` | R `#c:dusts/redstone`, G `#c:dusts/gold` | 1 pó de pedra luminosa do jogo |
| `gunpowder_from_coal_dust` | `RCR/CRC/RCR` | R `#c:dusts/redstone`, C `#c:dusts/coal` | 3 pólvoras do jogo |
| `rail_from_bronze_ingot` | `B B/BsB/B B` | B `#c:ingots/bronze`, s `#c:rods/wooden` | 8 trilhos do jogo |

- **Balde na grade.** Onde o balde de água ou de lava é ingrediente, o balde vazio fica na grade depois da receita (é a sobra de receita do balde, regra do jogo, a mesma da 1.2.5). Uma célula ingrediente é gasta inteira: não deixa célula vazia.
- **Opções do modpack.** As receitas de balde, pó de pedra luminosa, pólvora e trilho só existiam com `enableCraftingBucket`, `enableCraftingGlowstoneDust`, `enableCraftingGunpowder` e `enableCraftingRail` ligadas; o `IC2.cfg` do modpack liga as quatro. A da moeda (`enableCraftingCoin`) também fica ligada no modpack: a moeda é item deste mod (`good-old-times:coin`), com as receitas `good-old-times:coin` e `good-old-times:refined_iron_ingot_from_coin`, descritas em `industrialcraft-2-pessoais.md`.
- **Metal misto.** Na 1.2.5 a mesma forma era registrada três vezes, uma por lingote vindo do dicionário de minérios; com etiquetas, uma receita só cobre todas.

### Máquinas, geradores e melhorias

Mesma forma de tabela; os resultados são as máquinas (`industrialcraft-2-maquinas.md`) e os geradores (`industrialcraft-2-geradores.md`). O teste `Ic2MachineCraftingDataTest` confere esta tabela.

| Arquivo | Grade | Legenda | Resultado |
|---|---|---|---|
| `iron_furnace` | `III/I I/III` | I `#c:ingots/iron` | 1 `iron_furnace` |
| `iron_furnace_from_furnace` | ` I /I I/IFI` | I `#c:ingots/iron`, F `#c:player_workstations/furnaces` | 1 `iron_furnace` |
| `electric_furnace` | ` C /RFR` | C `electronic_circuit`, R `#c:dusts/redstone`, F `iron_furnace` | 1 `electric_furnace` |
| `macerator` | `FFF/SMS/ C ` | F sílex, S `#c:cobblestones/normal`, M `machine_block`, C `electronic_circuit` | 1 `macerator` |
| `extractor` | `TMT/TCT` | T `treetap`, M `machine_block`, C `electronic_circuit` | 1 `extractor` |
| `compressor` | `S S/SMS/SCS` | S pedra do jogo, M `machine_block`, C `electronic_circuit` | 1 `compressor` |
| `recycler` | ` G /DMD/IDI` | G `#c:dusts/glowstone`, D terra, M `compressor`, I `#c:ingots/refined_iron` | 1 `recycler` |
| `geothermal_generator` | `gCg/gCg/IGI` | g `#c:glass_blocks/colorless`, C `empty_cell`, I `#c:ingots/refined_iron`, G `ic2_generator` | 1 `geothermal_generator` |
| `water_mill` | `SPS/PGP/SPS` | S `#c:rods/wooden`, P `#minecraft:planks`, G `ic2_generator` | 2 `water_mill` |
| `ic2_solar_panel` | `CgC/gCg/cGc` | C `#c:dusts/coal`, g `#c:glass_blocks/colorless`, c `electronic_circuit`, G `ic2_generator` | 1 `ic2_solar_panel` |
| `wind_mill` | `I I/ G /I I` | I `#c:ingots/iron`, G `ic2_generator` | 1 `wind_mill` |
| `overclocker_upgrade` | `CCC/WEW` | C `coolant_cell`, W `copper_cable`, E `electronic_circuit` | 1 `overclocker_upgrade` |
| `transformer_upgrade` | `GGG/WTW/GEG` | G `#c:glass_blocks/colorless`, W `double_insulated_gold_cable`, T `mv_transformer`, E `electronic_circuit` | 1 `transformer_upgrade` |
| `ic2_generator` | `B/M/F` | B `re_battery`, M `machine_block`, F `#c:player_workstations/furnaces` | 1 `ic2_generator` |
| `ic2_generator_alt` | ` B /III/ F ` | B `re_battery`, I `#c:ingots/refined_iron`, F `iron_furnace` | 1 `ic2_generator` |
| `energy_storage_upgrade` | `www/WBW/wEw` | w `#minecraft:planks`, W `copper_cable`, B `re_battery`, E `electronic_circuit` | 1 `energy_storage_upgrade` |
| `mass_fabricator` | `GCG/ALA/GCG` | G `#c:dusts/glowstone`, C `advanced_circuit`, A `advanced_machine_block`, L `lapotron_crystal` | 1 `mass_fabricator` |

As quatro últimas levam a bateria RE ou o cristal lapotron (`Ic2DeferredRecipesDataTest`). Na 1.95b cada receita com a bateria RE estava escrita duas vezes, com a bateria vazia e com a carregada; aqui a bateria é um item só, e a receita é uma. A carga da bateria ou do cristal usado se perde, como no original. O fabricador de massa tem uma forma só na 1.95b.

### Máquinas sobre os recursos

Receitas de extrator e compressor que esperavam os recursos, no formato de `industrialcraft-2-maquinas.md` (arquivo `recipe/<processo>/<entrada>.json`), escritas pelo provedor `"IndustrialCraft 2 machine recipes over resources"` de `Ic2CraftingData`; o teste `Ic2MachineRecipeDataTest` as tem na sua tabela.

| Arquivo | Entrada | Resultado |
|---|---|---|
| `extracting/sticky_resin` | `sticky_resin` | 3 `rubber` |
| `extracting/rubber_sapling` | `rubber_sapling` | 1 `rubber` |
| `extracting/rubber_wood` | `rubber_wood` | 1 `rubber` |
| `compressing/uranium_drop` | `#c:raw_materials/uranium` | 1 `uranium_ingot` |
| `compressing/uranium_ore` | `#c:ores/uranium` | 1 `uranium_ingot` |

## Matéria UU

Receitas de bancada só de matéria UU (`uu_matter`), na ordem da 1.95b, escritas pelo provedor `"IndustrialCraft 2 UU-matter recipes"` em `recipe/uu_matter/<resultado>.json`; o teste `Ic2UuMatterDataTest` confere esta tabela, e o gametest `uuMatterGridIsCutToItsShape`, o corte da grade.

| Arquivo | Grade (M = matéria UU) | Resultado |
|---|---|---|
| `uu_matter/stone` | `M` | 16 × pedra |
| `uu_matter/glass` | ` M /M M/ M ` | 32 × vidro |
| `uu_matter/grass_block` | `M/M` | 16 × bloco de grama |
| `uu_matter/mossy_cobblestone` | ` M /M M` | 16 × pedregulho com musgo |
| `uu_matter/sandstone` | ` M/M ` | 16 × arenito |
| `uu_matter/snow_block` | `M M` | 4 × bloco de neve (o bloco inteiro, id 80 na 1.2.5, não a camada) |
| `uu_matter/iron_ore` | `M M/ M /M M` | 2 × minério de ferro |
| `uu_matter/gold_ore` | ` M /MMM/ M ` | 2 × minério de ouro |
| `uu_matter/obsidian` | `M M/M M` | 12 × obsidiana |
| `uu_matter/netherrack` | `  M/ M /M  ` | 16 × netherrack |
| `uu_matter/glowstone` | ` M /M M/MMM` | 8 × pedra luminosa |
| `uu_matter/cactus` | ` M /MMM/M M` | 48 × cacto |
| `uu_matter/vine` | `M/M/M` | 24 × trepadeira |
| `uu_matter/white_wool` | `M M/   / M ` | 12 × lã branca |
| `uu_matter/coal` | `  M/M  /  M` | 20 × carvão |
| `uu_matter/diamond` | `MMM/MMM/MMM` | 1 × diamante |
| `uu_matter/redstone` | ` M /MMM` | 24 × redstone |
| `uu_matter/lapis_lazuli` | `M /M /MM` | 9 × lápis-lazúli (corante 4) |
| `uu_matter/feather` | ` M / M /M M` | 32 × pena |
| `uu_matter/snowball` | `MMM` | 16 × bola de neve |
| `uu_matter/gunpowder` | `MMM/M  /MMM` | 15 × pólvora |
| `uu_matter/clay_ball` | `MM/M /MM` | 48 × argila (o item) |
| `uu_matter/cocoa_beans` | `MM /  M/MM ` | 32 × sementes de cacau (corante 3) |
| `uu_matter/ink_sac` | `MM/MM/M ` | 48 × bolsa de tinta (corante 0) |
| `uu_matter/sugar_cane` | `M M/M M/M M` | 48 × cana-de-açúcar |
| `uu_matter/flint` | ` M/MM/MM` | 32 × sílex |
| `uu_matter/bone` | `M /MM/M ` | 32 × osso |
| `uu_matter/sticky_resin` | `M M/   /M M` | 21 × `sticky_resin` |
| `uu_matter/iridium_ore` | `MMM/ M /MMM` | 1 × `iridium_ore` |
| `uu_matter/mycelium` | `M M/MMM` | 24 × micélio |
| `uu_matter/copper_ore` | `  M/M M` | 5 × minério de cobre do jogo |
| `uu_matter/tin_ore` | `M M/  M` | 5 × `tin_ore` |

### O que não pode ser igual

Na 1.2.5 estas receitas eram **posições na grade 3 × 3**: uma matéria UU no centro dava pedra, uma no meio de cima dava tronco. Hoje o jogo entrega à receita a grade já cortada ao retângulo ocupado (`CraftingInput.of`; a posição só fica em `CraftingInput.Positioned`, que a receita não recebe), e uma receita com forma casa também com a forma espelhada. Cada receita é, então, o retângulo ocupado da grade da 1.2.5 (a forma acima) e vale em qualquer posição da grade. Daí:

- **Tronco** (8, uma matéria no meio de cima): mesma forma da pedra; fica de fora, decisão do dono (2026-12-12): vale a primeira da ordem da 1.95b.
- **Tijolos de pedra talhados** (48, `MM /MM /M  `): mesma forma da bolsa de tinta depois do corte; ficam de fora pela mesma decisão.
- **Água e lava** (um bloco de cada, como item): o jogo de hoje não tem item desses blocos; ficam de fora.
- As outras 32 continuam diferentes entre si, contando o espelho; o teste confere.

## Caixa de sucata

`good-old-times:scrap_box` (`ScrapboxItem`): feita com nove `scrap` na bancada (arquivo `scrap_box`, grade `SSS/SSS/SSS`; o teste `Ic2ScrapboxDataTest` confere a receita). Usada com o botão direito, gasta uma caixa (nenhuma no modo criativo, como na 1.2.5, que só não descontava a caixa do jogador criativo) e joga à frente do jogador, como um item que ele solta, um item sorteado da lista abaixo. Mesmo no modo criativo o item sai.

A lista é a tabela de saque `good-old-times:gameplay/scrap_box` (tipo presente, uma rodada). Cada peso é a chance da 1.2.5 × 10, inteiro; cada entrada dá um item. A ordem é a da 1.95b. O teste lê esta tabela e a compara com o JSON gerado.

| Item | Peso | Observação |
|---|---|---|
| `minecraft:wooden_hoe` | 50 | enxada de madeira (5,01 na 1.2.5) |
| `minecraft:dirt` | 50 |  |
| `minecraft:stick` | 40 |  |
| `minecraft:grass_block` | 30 |  |
| `minecraft:gravel` | 30 |  |
| `minecraft:netherrack` | 20 |  |
| `minecraft:rotten_flesh` | 20 |  |
| `minecraft:apple` | 15 |  |
| `minecraft:bread` | 15 |  |
| `good-old-times:filled_tin_can` | 15 |  |
| `minecraft:wooden_sword` | 10 |  |
| `minecraft:wooden_shovel` | 10 |  |
| `minecraft:wooden_pickaxe` | 10 |  |
| `minecraft:soul_sand` | 10 |  |
| `minecraft:oak_sign` | 10 | a placa da 1.2.5 |
| `minecraft:leather` | 10 |  |
| `minecraft:feather` | 10 |  |
| `minecraft:bone` | 10 |  |
| `minecraft:cooked_porkchop` | 9 |  |
| `minecraft:cooked_beef` | 9 |  |
| `minecraft:pumpkin` | 9 |  |
| `minecraft:cooked_chicken` | 9 |  |
| `minecraft:minecart` | 9 |  |
| `minecraft:redstone` | 9 |  |
| `good-old-times:rubber` | 8 |  |
| `minecraft:glowstone_dust` | 8 |  |
| `good-old-times:coal_dust` | 8 |  |
| `good-old-times:copper_dust` | 8 |  |
| `good-old-times:tin_dust` | 8 |  |
| `good-old-times:plantball` | 7 |  |
| `good-old-times:single_use_battery` | 7 | bateria SU |
| `good-old-times:iron_dust` | 7 |  |
| `good-old-times:gold_dust` | 7 |  |
| `minecraft:slime_ball` | 6 |  |
| `minecraft:iron_ore` | 5 |  |
| `minecraft:golden_helmet` | 5 |  |
| `minecraft:gold_ore` | 5 |  |
| `minecraft:cake` | 5 |  |
| `minecraft:diamond` | 1 |  |
| `minecraft:copper_ore` | 7 | o minério de cobre do jogo |
| `good-old-times:tin_ore` | 7 |  |

Soma dos pesos: **528**. A chance de um item é o peso ÷ 528 (o diamante: 1 em 528). Na 1.2.5 a soma era 52,11 e a enxada pesava 5,01; ×10 e inteiro, a enxada fica com 50 e a soma perde 0,1.

## Combustível

Valores que o mod dá a itens para toda fornalha (a do jogo, a de ferro) e para o gerador a combustível, que usa um quarto deles:

| Item | Tiques na fornalha | Tiques no gerador (÷ 4) |
|---|---|---|
| `scrap` | 350 | 87 |
| `rubber_sapling` | 80 | 20 |
| cana-de-açúcar do jogo | 50 | 12 |
| cacto do jogo | 50 | 12 |

A sucata recebe o valor no registro (`Ic2Materials.SCRAP_BURN_TICKS`), a muda de seringueira no dela (`Ic2Resources.SAPLING_BURN_TICKS`, no lugar do valor que as mudas do jogo têm), a cana e o cacto pelo evento de componentes padrão do Fabric, chamado de `Ic2Materials.register()` (`PLANT_BURN_TICKS`). O gametest `scrapBurnsLikeTheSpecSays` confere os quatro.
