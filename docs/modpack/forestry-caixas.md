# Forestry: caixas

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`ItemCrated.java`, `api/recipes/ItemGenericCrate.java`, `config/ConfigureItems.java`, `config/OreHandler.java`, `factory/MachineCarpenter.java`, `plugins/PluginIC2.java` e `utils/ShapedRecipe.java`). Este documento descreve o comportamento com as nossas palavras; nenhum código do mod foi copiado.

Código: `forestry/ForestryCrates` (itens), `forestry/CrateItem` (abrir na mão) e `client/datagen/ForestryCratesData` (receitas e modelos). A lista vem da tabela `tools/tables/forestry-crates.json`; os números, os conteúdos e os desenhos foram extraídos por `tools/extract/forestry-crates.py`. As regras da carpinteira estão em `forestry-oficina.md`.

Uma caixa guarda **9 unidades de um item** num item só. São 57 caixas cheias, cada uma de um conteúdo fixo, e a caixa vazia (`crate`). Todas empilham até 64 (`ItemGenericCrate.java:16`, `ItemForestry.java:9`), e estão na aba do Forestry.

## Receitas

As três são da carpinteira. A caixa vazia vai no espaço da caixa; o resto, na grade.

| Receita | Grade | Caixa | Água | Tempo | Resultado | Original |
|---|---|---|---|---|---|---|
| Caixa vazia (`forestry_carpenter/crate`) | 4 troncos em volta do centro vazio, sem os cantos | nenhuma | 1000 | 20 | 24 caixas vazias | `MachineCarpenter.java:652` |
| Encaixotar (`forestry_carpenter/crating_<conteúdo>`) | 9 do conteúdo, um em cada casa | 1 caixa vazia | 100 | 5 | 1 caixa cheia | `MachineCarpenter.java:788` |
| Desencaixotar (`forestry_carpenter/uncrating_<conteúdo>`) | 1 caixa cheia, em qualquer casa | nenhuma | nenhuma | 5 | 9 do conteúdo | `MachineCarpenter.java:789`, tempo em `:794` |

Desencaixotar não devolve a caixa vazia. Como em toda receita, a carpinteira guarda o último item de cada casa da grade como modelo; para usar também os últimos, clica-se no mostrador (`forestry-oficina.md`).

**Tronco da caixa vazia.** O original compara só o id do bloco (`MachineCarpenter.java:834`), então vale todo tronco: `#minecraft:logs`, como nas outras receitas da carpinteira. A etiqueta tem 48 itens: as doze madeiras do jogo (carvalho, abeto, bétula, selva, acácia, carvalho escuro, carvalho pálido, mangue, cerejeira, álamo, carmesim e distorcida), cada uma em tronco, madeira e as duas formas descascadas. As que não existiam na 1.2.5 também servem.

**Conteúdo.** O original compara id e metadado (`utils/ShapedRecipe.java:64-70`, a classe do próprio Forestry que a carpinteira usa, `MachineCarpenter.java:21`), então a caixa de tronco e a de muda são só de carvalho. Os lingotes são a exceção: todo item registrado com o nome no dicionário de minérios entra na caixa (`OreHandler.java:20-50`). Hoje isso é a etiqueta `c:ingots/<metal>`. Neste projeto cada uma tem um item só, o mesmo que a caixa devolve; um lingote de outro mod entra e sai como o nosso, como no original.

## Abrir na mão

Usar a caixa abre **uma** da pilha (`ItemCrated.java:26`) e joga o conteúdo na frente do jogador: uma pilha de 9 (`:27`), que ninguém pega por 40 tiques (`:28`). A caixa vazia não volta.

A pilha sai da altura dos olhos, a 0,3 por tique na direção do olhar, com mais 0,1 para cima. O sorteio soma até 0,02 para o lado e até 0,1 para cima ou para baixo (`:29-38`).

## As 57 caixas

"Entra" é o que a receita de encaixotar aceita. "Desenho" é o quadro de `gfx/items/crated.png`: cada caixa é um desenho pronto, sem camada para o conteúdo (`ItemCrated.java:45-46`). "Original" traz o conteúdo no código e onde ele é definido; depois, onde a caixa ganha a receita.

| Id | Nome | Conteúdo | Entra | Desenho | Original | Observação |
|---|---|---|---|---|---|---|
| `crated_oak_log` | Caixa de Troncos de Carvalho | `minecraft:oak_log` | o próprio item | 1 | `Block.LOG`, `ConfigureItems.java:269`; `MachineCarpenter.java:684` | só carvalho: metadado 0 |
| `crated_cobblestone` | Caixa de Pedregulho | `minecraft:cobblestone` | o próprio item | 2 | `Block.COBBLESTONE`, `ConfigureItems.java:272`; `MachineCarpenter.java:685` | |
| `crated_dirt` | Caixa de Terra | `minecraft:dirt` | o próprio item | 3 | `Block.DIRT`, `ConfigureItems.java:277`; `MachineCarpenter.java:686` | |
| `crated_stone` | Caixa de Pedra | `minecraft:stone` | o próprio item | 4 | `Block.STONE`, `ConfigureItems.java:280`; `MachineCarpenter.java:687` | |
| `crated_bricks` | Caixa de Tijolos | `minecraft:bricks` | o próprio item | 5 | `Block.BRICKS`, `ConfigureItems.java:283`; `MachineCarpenter.java:688` | |
| `crated_cactus` | Caixa de Cactos | `minecraft:cactus` | o próprio item | 6 | `Block.CACTUS`, `ConfigureItems.java:286`; `MachineCarpenter.java:689` | |
| `crated_sand` | Caixa de Areia | `minecraft:sand` | o próprio item | 7 | `Block.SAND`, `ConfigureItems.java:289`; `MachineCarpenter.java:690` | |
| `crated_obsidian` | Caixa de Obsidiana | `minecraft:obsidian` | o próprio item | 8 | `Block.OBSIDIAN`, `ConfigureItems.java:292`; `MachineCarpenter.java:691` | |
| `crated_netherrack` | Caixa de Netherrack | `minecraft:netherrack` | o próprio item | 9 | `Block.NETHERRACK`, `ConfigureItems.java:297`; `MachineCarpenter.java:692` | |
| `crated_soul_sand` | Caixa de Areia das Almas | `minecraft:soul_sand` | o próprio item | 10 | `Block.SOUL_SAND`, `ConfigureItems.java:302`; `MachineCarpenter.java:693` | |
| `crated_sandstone` | Caixa de Arenito | `minecraft:sandstone` | o próprio item | 11 | `Block.SANDSTONE`, `ConfigureItems.java:307`; `MachineCarpenter.java:694` | só o arenito comum: metadado 0 |
| `crated_bog_earth` | Caixa de Solo de Pântano | `good-old-times:bog_earth` | o próprio item | 12 | `ForestryBlock.soil:1`, `ConfigureItems.java:312`; `MachineCarpenter.java:695` | |
| `crated_humus` | Caixa de Húmus | `good-old-times:humus` | o próprio item | 13 | `ForestryBlock.soil`, `ConfigureItems.java:317`; `MachineCarpenter.java:696` | |
| `crated_nether_bricks` | Caixa de Tijolos do Nether | `minecraft:nether_bricks` | o próprio item | 14 | `Block.NETHER_BRICKS`, `ConfigureItems.java:322`; `MachineCarpenter.java:697` | |
| `crated_peat` | Caixa de Turfa | `good-old-times:peat` | o próprio item | 17 | `ForestryItem.peat`, `ConfigureItems.java:327`; `MachineCarpenter.java:698` | |
| `crated_apatite` | Caixa de Apatita | `good-old-times:apatite` | o próprio item | 18 | `ForestryItem.apatite`, `ConfigureItems.java:330`; `MachineCarpenter.java:699` | |
| `crated_forestry_fertilizer` | Caixa de Fertilizante | `good-old-times:forestry_fertilizer` | o próprio item | 19 | `ForestryItem.fertilizerCompound`, `ConfigureItems.java:335`; `MachineCarpenter.java:700` | |
| `crated_tin_ingot` | Caixa de Lingotes de Estanho | `good-old-times:tin_ingot` | `#c:ingots/tin` | 20 | `ForestryItem.ingotTin`, `ConfigureItems.java:340`; `MachineCarpenter.java:701`, `OreHandler.java:35` | o desenho é o da barra do Forestry; o lingote de hoje é o do projeto |
| `crated_copper_ingot` | Caixa de Lingotes de Cobre | `minecraft:copper_ingot` | `#c:ingots/copper` | 21 | `ForestryItem.ingotCopper`, `ConfigureItems.java:343`; `MachineCarpenter.java:702`, `OreHandler.java:30` | o desenho é o da barra do Forestry; o lingote de hoje é o do jogo |
| `crated_bronze_ingot` | Caixa de Lingotes de Bronze | `good-old-times:bronze_ingot` | `#c:ingots/bronze` | 22 | `ForestryItem.ingotBronze`, `ConfigureItems.java:346`; `MachineCarpenter.java:703`, `OreHandler.java:25` | o desenho é o da barra do Forestry; o lingote de hoje é o do projeto |
| `crated_wheat` | Caixa de Trigo | `minecraft:wheat` | o próprio item | 23 | `Item.WHEAT`, `ConfigureItems.java:349`; `MachineCarpenter.java:704` | |
| `crated_mycelium` | Caixa de Micélio | `minecraft:mycelium` | o próprio item | 15 | `Block.MYCELIUM`, `ConfigureItems.java:352`; `MachineCarpenter.java:705` | |
| `crated_mulch` | Caixa de Palhada | `good-old-times:mulch` | o próprio item | 24 | `ForestryItem.mulch`, `ConfigureItems.java:357`; `MachineCarpenter.java:706` | |
| `crated_silver_ingot` | Caixa de Lingotes de Prata | `good-old-times:silver_ingot` | `#c:ingots/silver` | 25 | `ore.ingotSilver`, `OreHandler.java:39`; `OreHandler.java:40` | o conteúdo era a prata do RedPower (`RedPowerBase.java:121`); hoje é a do projeto |
| `crated_brass_ingot` | Caixa de Lingotes de Latão | `good-old-times:brass_ingot` | `#c:ingots/brass` | 26 | `ore.ingotBrass`, `OreHandler.java:44`; `OreHandler.java:45` | |
| `crated_nikolite` | Caixa de Nikolita | `good-old-times:nikolite` | o próprio item | 27 | `ore.dustNikolite`, `OreHandler.java:49`; `OreHandler.java:50` | entra só este item: o projeto não tem etiqueta para a nikolita; ver § Diferenças |
| `crated_cookie` | Caixa de Biscoitos | `minecraft:cookie` | o próprio item | 28 | `Item.COOKIE`, `ConfigureItems.java:371`; `MachineCarpenter.java:707` | |
| `crated_beeswax` | Caixa de Cera de Abelha | `good-old-times:beeswax` | o próprio item | 30 | `ForestryItem.beeswax`, `ConfigureItems.java:374`; `MachineCarpenter.java:709` | |
| `crated_pollen` | Caixa de Pólen | `good-old-times:pollen` | o próprio item | 31 | `ForestryItem.pollen`, `ConfigureItems.java:379`; `MachineCarpenter.java:710` | |
| `crated_propolis` | Caixa de Própolis | `good-old-times:propolis` | o próprio item | 32 | `ForestryItem.propolis`, `ConfigureItems.java:384`; `MachineCarpenter.java:711` | |
| `crated_honeydew` | Caixa de Melada | `good-old-times:honeydew` | o próprio item | 33 | `ForestryItem.honeydew`, `ConfigureItems.java:389`; `MachineCarpenter.java:712` | |
| `crated_royal_jelly` | Caixa de Geleia Real | `good-old-times:royal_jelly` | o próprio item | 34 | `ForestryItem.royalJelly`, `ConfigureItems.java:394`; `MachineCarpenter.java:713` | |
| `crated_redstone` | Caixa de Pó de Redstone | `minecraft:redstone` | o próprio item | 36 | `Item.REDSTONE`, `ConfigureItems.java:399`; `MachineCarpenter.java:715` | |
| `crated_lapis_lazuli` | Caixa de Lápis-lazúli | `minecraft:lapis_lazuli` | o próprio item | 37 | `Item.DYE:4`, `ConfigureItems.java:404`; `MachineCarpenter.java:716` | |
| `crated_sugar_cane` | Caixa de Canas-de-açúcar | `minecraft:sugar_cane` | o próprio item | 38 | `Item.REEDS`, `ConfigureItems.java:407`; `MachineCarpenter.java:717` | |
| `crated_clay_ball` | Caixa de Bolas de Argila | `minecraft:clay_ball` | o próprio item | 39 | `Item.CLAY`, `ConfigureItems.java:410`; `MachineCarpenter.java:718` | |
| `crated_glowstone_dust` | Caixa de Pó de Pedra Luminosa | `minecraft:glowstone_dust` | o próprio item | 40 | `Item.GLOWSTONE_DUST`, `ConfigureItems.java:413`; `MachineCarpenter.java:719` | |
| `crated_apple` | Caixa de Maçãs | `minecraft:apple` | o próprio item | 41 | `Item.APPLE`, `ConfigureItems.java:418`; `MachineCarpenter.java:720` | |
| `crated_nether_wart` | Caixa de Fungos do Nether | `minecraft:nether_wart` | o próprio item | 42 | `Item.NETHER_WART`, `ConfigureItems.java:421`; `MachineCarpenter.java:721` | |
| `crated_sticky_resin` | Caixa de Resina Pegajosa | `good-old-times:sticky_resin` | o próprio item | 43 | `ic2.resin`, `PluginIC2.java:185`; `PluginIC2.java:189` | |
| `crated_rubber` | Caixa de Borracha | `good-old-times:rubber` | o próprio item | 44 | `ic2.rubber`, `PluginIC2.java:186`; `PluginIC2.java:190` | |
| `crated_scrap` | Caixa de Sucata | `good-old-times:scrap` | o próprio item | 45 | `ic2.scrap`, `PluginIC2.java:187`; `PluginIC2.java:191` | |
| `crated_uu_matter` | Caixa de Matéria UU | `good-old-times:uu_matter` | o próprio item | 46 | `ic2.matter`, `PluginIC2.java:188`; `PluginIC2.java:192` | |
| `crated_honey_comb` | Caixa de Favos de Mel | `good-old-times:honey_comb` | o próprio item | 29 | `ForestryItem.beeComb`, `ConfigureItems.java:436`; `MachineCarpenter.java:708` | |
| `crated_cocoa_comb` | Caixa de Favos de Cacau | `good-old-times:cocoa_comb` | o próprio item | 35 | `ForestryItem.beeComb:1`, `ConfigureItems.java:441`; `MachineCarpenter.java:714` | |
| `crated_simmering_comb` | Caixa de Favos Ferventes | `good-old-times:simmering_comb` | o próprio item | 47 | `ForestryItem.beeComb:2`, `ConfigureItems.java:446`; `MachineCarpenter.java:722` | |
| `crated_stringy_comb` | Caixa de Favos Fibrosos | `good-old-times:stringy_comb` | o próprio item | 48 | `ForestryItem.beeComb:3`, `ConfigureItems.java:451`; `MachineCarpenter.java:723` | |
| `crated_frozen_comb` | Caixa de Favos Congelados | `good-old-times:frozen_comb` | o próprio item | 49 | `ForestryItem.beeComb:4`, `ConfigureItems.java:456`; `MachineCarpenter.java:724` | |
| `crated_dripping_comb` | Caixa de Favos Gotejantes | `good-old-times:dripping_comb` | o próprio item | 50 | `ForestryItem.beeComb:5`, `ConfigureItems.java:461`; `MachineCarpenter.java:725` | |
| `crated_refractory_wax` | Caixa de Cera Refratária | `good-old-times:refractory_wax` | o próprio item | 51 | `ForestryItem.refractoryWax`, `ConfigureItems.java:466`; `MachineCarpenter.java:726` | |
| `crated_phosphor` | Caixa de Fósforo | `good-old-times:phosphor` | o próprio item | 52 | `ForestryItem.phosphor`, `ConfigureItems.java:471`; `MachineCarpenter.java:727` | |
| `crated_ash` | Caixa de Cinzas | `good-old-times:ash` | o próprio item | 53 | `ForestryItem.ash`, `ConfigureItems.java:476`; `MachineCarpenter.java:728` | |
| `crated_charcoal` | Caixa de Carvão Vegetal | `minecraft:charcoal` | o próprio item | 54 | `Item.COAL:1`, `ConfigureItems.java:479`; `MachineCarpenter.java:729` | o mesmo desenho da caixa de carvão, como no original |
| `crated_gravel` | Caixa de Cascalho | `minecraft:gravel` | o próprio item | 55 | `Block.GRAVEL`, `ConfigureItems.java:484`; `MachineCarpenter.java:730` | |
| `crated_coal` | Caixa de Carvão | `minecraft:coal` | o próprio item | 54 | `Item.COAL`, `ConfigureItems.java:487`; `MachineCarpenter.java:731` | o mesmo desenho da caixa de carvão vegetal, como no original |
| `crated_wheat_seeds` | Caixa de Sementes de Trigo | `minecraft:wheat_seeds` | o próprio item | 56 | `Item.WHEAT_SEEDS`, `ConfigureItems.java:490`; `MachineCarpenter.java:732` | |
| `crated_oak_sapling` | Caixa de Mudas de Carvalho | `minecraft:oak_sapling` | o próprio item | 57 | `Block.SAPLING`, `ConfigureItems.java:493`; `MachineCarpenter.java:733` | só carvalho: metadado 0 |

O desenho da caixa vazia é o quadro 32 de `gfx/items/items.png` (`ConfigureItems.java:78`).

## Diferenças

- **Modo criativo.** Abrir uma caixa não a gasta, como nos outros itens do projeto. No original ela era gasta também no criativo (`ItemCrated.java:26`, sem exceção em `ClientPlayerInteractionManager.java:52-58` do jogo).
- **Caixa de nikolita.** No pacote original ela não servia para nada: o conteúdo e as receitas dependiam de um mod registrar `dustNikolite` no dicionário de minérios (`OreHandler.java:48-51`), e nenhum registra; o RedPower só registra gemas e lingotes (`RedPowerBase.java:116-122`). Sem conteúdo, usá-la não fazia nada (`ItemCrated.java:22-24`). Aqui ela funciona como as outras (decisão do orquestrador, 2026-12-24, à espera da revisão do dono).
- **Nomes.** São nossos: dizem o item de hoje (Caixa de Troncos de Carvalho, e não de madeira).
