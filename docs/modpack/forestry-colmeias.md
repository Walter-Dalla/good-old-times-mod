# Forestry: clima dos biomas, colmeias no mundo e zangão das masmorras

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`ForestryCore.java`, `apiculture/WorldGenHive*.java`, `config/ConfigureApiculture.java`, `config/ConfigureDungeonLoot.java`, `plugins/PluginExtraBiomesXL.java` e `plugins/BiomeInfo.java`) e, para o jogo, em `minecraft-1.2.5-forge/`. Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: `forestry/HiveFeature` (uma tentativa de colmeia), `forestry/ForestryBees` (tipo da feature, tags e zangão das masmorras) e, no datagen, `ForestryBeesData` (tags de bioma e geração). O que cada nível de clima faz com a abelha está em `forestry-abelhas.md` § Clima; o bloco e a colheita, em `forestry-abelhas-itens.md` § Colmeias.

## Clima de cada bioma

São as tags de bioma `good-old-times:bee_temperature/<nível>` e `good-old-times:bee_humidity/<nível>`. Os 68 biomas da 26.4 estão em exatamente uma de cada (`everyBiomeHasOneTemperatureAndOneHumidity` percorre o registro do servidor). Um bioma de outro pacote de dados fica sem nível até alguém o pôr nas tags.

| Temperatura | Umidade | Biomas |
|---|---|---|
| gelada (`icy`) | normal | `snowy_plains`, `ice_spikes`, `frozen_river`, `frozen_ocean`, `deep_frozen_ocean`, `snowy_slopes`, `frozen_peaks`, `jagged_peaks`, `ice_caves` |
| fria (`cold`) | normal | `taiga`, `snowy_taiga`, `old_growth_pine_taiga`, `old_growth_spruce_taiga`, `grove`, `snowy_beach`, `the_end`, `end_highlands`, `end_midlands`, `small_end_islands`, `end_barrens` |
| normal | normal | `plains`, `sunflower_plains`, `meadow`, `cherry_grove`, `forest`, `flower_forest`, `birch_forest`, `old_growth_birch_forest`, `dappled_forest`, `dark_forest`, `pale_garden`, `windswept_hills`, `windswept_gravelly_hills`, `windswept_forest`, `stony_peaks`, `swamp`, `mangrove_swamp`, `mushroom_fields`, `river`, `beach`, `stony_shore`, `ocean`, `deep_ocean`, `cold_ocean`, `deep_cold_ocean`, `lukewarm_ocean`, `deep_lukewarm_ocean`, `warm_ocean`, `dripstone_caves`, `lush_caves`, `sulfur_caves`, `deep_dark`, `the_void` |
| morna (`warm`) | úmida (`damp`) | `jungle`, `sparse_jungle`, `bamboo_jungle` |
| quente (`hot`) | árida (`arid`) | `desert`, `badlands`, `eroded_badlands`, `wooded_badlands`, `savanna`, `savanna_plateau`, `windswept_savanna` |
| infernal (`hellish`) | árida (`arid`) | `nether_wastes`, `soul_sand_valley`, `crimson_forest`, `warped_forest`, `basalt_deltas` |

### Os 23 biomas da 1.2.5

O nível é o do original (`ConfigureApiculture.java:45-90`, em `BeeTables.CLIMATE`).

| Bioma da 1.2.5 | Hoje |
|---|---|
| `ocean` | `ocean` e `deep_ocean` |
| `plains` | `plains` |
| `desert` | `desert` |
| `extreme_hills` | `windswept_hills` |
| `forest` | `forest` |
| `taiga` | `taiga` (a de 1.2.5 tinha neve, como a `snowy_taiga` de hoje: as duas são frias) |
| `swampland` | `swamp` |
| `river` | `river` |
| `hell` | `nether_wastes` |
| `the_end` | `the_end` |
| `frozen_ocean` | `frozen_ocean` |
| `frozen_river` | `frozen_river` |
| `ice_plains` | `snowy_plains` |
| `mushroom_island` | `mushroom_fields` |
| `beach` | `beach` |
| `jungle` | `jungle` |
| `ice_mountains`, `mushroom_island_shore`, `desert_hills`, `forest_hills`, `taiga_hills`, `extreme_hills_edge`, `jungle_hills` | nenhum: não existem mais |

No código decompilado, a classe da planície tem o nome trocado, `StoneBeachBiome` (`Biome.java:35`). Não é o litoral pedregoso.

### Os biomas novos

Recebem o clima mais próximo, pelos valores de temperatura e precipitação do próprio jogo (entre parênteses). Onde o valor não basta, vale a família do bioma e o modo como o original classificou os biomas do ExtraBiomesXL (`PluginExtraBiomesXL.java:20-59`; sem indicação, normal e normal, `BiomeInfo.java:11-17`).

- **Neve e gelo, gelados.** `ice_spikes` (0,0) e `ice_caves` (0,0) têm a temperatura da planície de gelo; `snowy_slopes` (−0,3), `frozen_peaks` e `jagged_peaks` (−0,7) são mais frios, e o original tinha os Alpes e a geleira como gelados. `deep_frozen_ocean` marca 0,5, mas com o mesmo ajuste de congelamento do `frozen_ocean`.
- **Pinheiros, frios.** `old_growth_*_taiga` (0,25 e 0,3), `snowy_taiga` (−0,5) e `grove` (−0,2) são taigas: no original a taiga com neve era fria, e a floresta nevada do ExtraBiomesXL também. `snowy_beach` (0,05) tem a temperatura exata da taiga da 1.2.5 (`Biome.java:48-54`).
- **End, frio.** As quatro ilhas novas têm os valores do `the_end`.
- **Campos e florestas, normais.** `sunflower_plains` (0,8), `meadow` e `cherry_grove` (0,5) e as florestas (0,6 e 0,7) ficam entre as colinas (0,2) e a planície (0,8) de então, todas normais.
- **Montanha sem neve, normal.** `windswept_*_hills`, `windswept_forest` e `stony_shore` têm os valores exatos das colinas da 1.2.5 (0,2 e 0,3). `stony_peaks` (1,0) está mais perto da ilha de cogumelos (0,9), normal, que da selva de então (1,2).
- **Mangue, normal.** `mangrove_swamp` (0,8 e 0,9) tem os valores exatos do pântano, que era normal; os pântanos do ExtraBiomesXL também eram.
- **Oceanos sem gelo, normais.** Todos marcam 0,5, como o oceano.
- **Selvas, mornas e úmidas.** `sparse_jungle` e `bamboo_jungle` (0,95) acompanham a selva.
- **Savanas e ermos, quentes e áridos.** Marcam 2,0 e 0,0, os valores do deserto; a savana do ExtraBiomesXL era quente e árida.
- **Nether, infernal e árido.** Os quatro novos têm os valores do `nether_wastes`.
- **Cavernas, normais.** `dripstone_caves`, `sulfur_caves` e `deep_dark` têm os valores da planície (0,8 e 0,4); `lush_caves`, os do rio (0,5 e 0,5).
- **`the_void`, normal.** Só existe em mundo plano; marca 0,5 e 0,5, como o rio.

## Biomas das mutações

Doze mutações pedem um bioma, e comparam a **identidade** dele, nunca o clima (`Mutation.java:71-73`). As tags `good-old-times:bee_biome/<nome>` dizem que biomas de hoje respondem por cada nome:

| Tag | Biomas |
|---|---|
| `hell` | `nether_wastes`, `soul_sand_valley`, `crimson_forest`, `warped_forest`, `basalt_deltas` (os de `#minecraft:is_nether`) |
| `forest` | `forest`, `flower_forest`, `birch_forest`, `old_growth_birch_forest`, `dappled_forest`, `dark_forest`, `pale_garden` |
| `desert` | `desert` |
| `plains` | `plains`, `sunflower_plains` |
| `forest_hills`, `desert_hills` | nenhum: os dois biomas não existem mais |

Ficam de fora:

- `windswept_forest`: é a antiga colina extrema com árvores, outro bioma na 1.2.5;
- `meadow` e `cherry_grove`: são biomas de montanha;
- `snowy_plains`: é a antiga planície de gelo, que tinha id próprio;
- `badlands`, `eroded_badlands`, `wooded_badlands` e as savanas: têm o clima do deserto, mas são outros biomas;
- `crimson_forest` e `warped_forest`, apesar do nome, só respondem por `hell`.

## Colmeias no mundo

O modpack gera colmeias (`base.conf:64`). Em cada chunk são estas as tentativas, as do original (`ForestryCore.java:422-464`; a do End, ver § Diferenças), depois de tudo o que o jogo gera, neve incluída (`ChunkCache.java:138-139`):

| Colmeia | Tentativas | Altura do sorteio | Onde | Apoio |
|---|---|---|---|---|
| floresta | 3 | 42 a 91 | temperatura normal (não olha a umidade) | embaixo de folhas que não sejam da selva, 1 de ar abaixo |
| selva | 2 | 62 a 111 | morno e úmido | embaixo de qualquer folha, 2 de ar abaixo |
| prados | 1 | 42 a 91 | planície, colinas e pântano, por bioma | sobre bloco de grama, ar em cima |
| deserto | 2 | 42 a 91 | quente e árido | sobre areia, ar em cima |
| End | 2 | 42 a 91 | biomas do End (`#minecraft:is_end`) | sobre pedra do End, ar em cima |
| neve | 2 | 42 a 91 | gelado ou frio | no lugar de uma camada de neve sobre terra ou grama, ar em cima |

Cada tentativa sorteia a coluna no chunk e a altura, e lê o **bioma desse ponto**. Só depois o ponto anda: em x e z, a diferença de dois sorteios de 0 a 7; em y, a de dois sorteios de 0 a 3 (`WorldGenHiveForest.java:18-20`, igual nas seis). A colmeia pode, então, ficar até 7 blocos dentro do bioma vizinho, e no máximo na altura 94 (selva, 114). Se o ponto final não serve, a tentativa se perde.

A colmeia da neve empurra a neve para cima de si (`WorldGenHiveSnow.java:24-25`).

Hoje: o tipo de feature `good-old-times:beehive`, uma feature e uma placed feature `beehive_<tipo>` por colmeia e um modificador `add_beehive_<tipo>`, na última etapa da geração (`top_layer_modification`), depois das plantas e da neve. O filtro final é da própria feature: clima pelas tags de cima, biomas da colmeia dos prados listados na feature.

Os biomas da colmeia dos prados: `plains`, `sunflower_plains`, `windswept_hills`, `windswept_gravelly_hills`, `windswept_forest`, `meadow`, `cherry_grove`, `swamp` e `mangrove_swamp`. São as três famílias que o original testa (`WorldGenHiveMeadows.java:16`), com os biomas novos de montanha e de pântano que têm grama e clima normal.

### Blocos de apoio

O original compara ids da 1.2.5; hoje:

- **Folhas.** O bloco era um só, com a árvore no metadado: 0 carvalho, 1 pinheiro, 2 bétula, 3 selva. A floresta pede metadado menor que 3 (`WorldGenHiveForest.java:25-29`); a selva só olha o id (`WorldGenHiveJungle.java:19`). Hoje valem as de `#minecraft:leaves`: `oak_leaves`, `spruce_leaves`, `birch_leaves`, `jungle_leaves` (só para a colmeia da selva) e, das que não existiam, `acacia_leaves`, `dark_oak_leaves`, `pale_oak_leaves`, `azalea_leaves`, `flowering_azalea_leaves`, `mangrove_leaves`, `cherry_leaves`, `red_poplar_leaves`, `orange_poplar_leaves` e `yellow_poplar_leaves`, todas aceitas nas duas.
- **Areia**, só o id: `#minecraft:sand`, que tem `sand`, a da 1.2.5, e `red_sand` e `suspicious_sand`, que não existiam nela e também são aceitas. Com a areia vermelha, os ermos têm colmeia.
- **Grama**, na colmeia dos prados: só `grass_block`.
- **Terra ou grama**, na colmeia da neve: `#minecraft:dirt` (`dirt`, `coarse_dirt`, `rooted_dirt`) e `#minecraft:grass_blocks` (`grass_block`, `podzol`, `mycelium`). O podzol é o chão das taigas antigas; o micélio não aparece em bioma frio.
- **Neve:** a camada `minecraft:snow`, de qualquer altura. A que fica em cima da colmeia tem uma camada.

## Colheita

Só o coletor (`scoop`) colhe a colmeia; com outra ferramenta ela quebra e nada cai. O sorteio das duas abelhas e o que acontece com máquinas e explosões estão em `forestry-abelhas-itens.md` § Colmeias.

## Zangão das masmorras

A abelha `steadfast` não sai de colmeia: só vem, como zangão puro, dos baús de masmorra (`ConfigureDungeonLoot.java:20-25`).

Na 1.2.5, cada baú faz 8 sorteios (`MinecraftForge.java:32`), cada um numa lista com pesos (`MinecraftForge.java:325-344`), e põe o resultado num dos 27 espaços, por cima do que já estiver ali (`DungeonFeature.java:93-98`). O modpack deixa a raridade comum (`base.conf:52`), que dá peso 0,1 ao zangão; a sela tem 1,0 (`MinecraftForge.java:590`).

| Pesos no modpack | Soma |
|---|---|
| os 12 do Forge (`MinecraftForge.java:590-601`) | 8,61 |
| disco do RedPower Control (`RedPowerControl.java:144`) | 1,0 |
| zangão | 0,1 |
| Portal Gun | 0: desligado no pacote (`mod_PortalGun.properties:87`) |
| **total** | **9,71** |

Por sorteio, 1,03 em 100 para o zangão e 10,3 em 100 para a sela. Nos 8 sorteios, contando os que são cobertos por outro, 7,02 em 100 baús ficam com um zangão.

Hoje: um grupo próprio na tabela `minecraft:chests/simple_dungeon`, um zangão com chance de 7 em 100 (`ForestryBees.DUNGEON_DRONE_CHANCE`). O resto do baú é o do jogo atual. Um pacote de dados que troque a tabela fica sem o zangão.

## Diferenças

- **Biomas novos** (dono, 2026-12-22): recebem o clima mais próximo, pela tabela acima. No original, bioma fora da lista ficava sem abelhas e sem as colmeias que dependem de clima.
- **Biomas das mutações:** a lista de § Biomas das mutações é a leitura por identidade; o original comparava o id da 1.2.5.
- **Alturas mantidas.** As alturas são as da 1.2.5, num mundo que hoje sobe muito mais: as montanhas acima de 94 ficam sem colmeia, como a apatita fica na sua faixa (`forestry.md` § Diferenças).
- **Taigas sem neve não têm colmeia.** `taiga`, `old_growth_pine_taiga` e `old_growth_spruce_taiga` são frias, e a colmeia dos biomas frios é a da neve, que precisa de uma camada de neve no chão. A taiga da 1.2.5 tinha neve (temperatura 0,05, `Biome.java:48-54`); essas três marcam 0,25, 0,3 e 0,25, e o jogo só põe neve abaixo de 0,15. A altura esfria pouco (0,00125 por bloco, a partir de 80): na altura 94, a mais alta de uma colmeia, ainda chove. Só na divisa uma tentativa dali pode andar até um bioma nevado. A abelha `wintry` vem, então, dos biomas com neve no chão: `snowy_taiga`, `grove`, `snowy_beach` e os gelados.
- **Bioma em três dimensões.** O original lia o bioma da coluna; hoje ele também muda com a altura, e vale o do ponto sorteado, que pode ser o de uma caverna.
- **Folhas:** `#minecraft:leaves` no lugar do bloco único, menos as da selva na colmeia da floresta.
- **Zangão das masmorras:** no máximo um por baú. No original podiam sair dois, em menos de 3 em 1000 baús.
- **Colmeia do End:** é gerada (dono, 2026-12-23), como o autor do original a escreveu (`ForestryCore.java:451-456`, `WorldGenHiveEnd.java`). Na 1.2.5 ela nunca aparecia: a geração dos mods na superfície só era chamada quando o gerador do chunk era o do mundo normal (`BaseMod.java:112-120`). A abelha `ended` passa, então, a ser encontrada em sobrevivência.
