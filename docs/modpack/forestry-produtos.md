# Forestry: produtos de abelha (itens, centrífuga e receitas)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`ItemMisc.java`, `ItemOverlay.java`, `ForestryCore.java`, `apiculture/ItemHoneycomb.java`, `config/Config.java`, `config/ConfigureItems.java` e, em `factory/`, `MachineCentrifuge.java`, `MachineSqueezer.java`, `MachineFermenter.java` e `MachineCarpenter.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: `forestry/ForestryBeeProducts` (itens), `client/datagen/ForestryBeeProductsData` (receitas e modelos) e a tabela `tools/tables/forestry-bee-products.json`. As regras das máquinas estão em `forestry-fermentacao.md` e `forestry-oficina.md`.

## Itens

Todos são itens simples, 64 por pilha, na aba do Forestry.

- **15 favos:** mel, cacau, fervente, fibroso, congelado, gotejante, sedoso, ressecado, misterioso, irradiado, poeirento, avermelhado, escurecido, ômega e trigo (metadados 0 a 14, `apiculture/ItemHoneycomb.java:8-24`).
- **Gotas:** de mel, carregada e ômega. **Própolis:** comum, pegajosa, pulsante e sedosa. **Pólen:** comum e cristalino (`config/ConfigureItems.java:126-158`).
- **Cera de abelha, cera refratária, melada, geleia real e fósforo.**
- **Materiais:** pó pulsante, malha pulsante, fiapo de seda e tecido de seda (`ItemMisc.java`, metadados 0 a 3; o 4 é a carga de dissipação, que já existia).

Favos, gotas e pólens são duas camadas com duas cores fixas; a própolis é uma camada com uma cor. As cores são as do original.

## Centrífuga

Tempo em passos de trabalho; cada produto sai com a sua chance. Nas linhas curtas do original, que passam dois produtos e um só número, o primeiro produto sai sempre (100 %) e o número é a chance do segundo (`factory/MachineCentrifuge.java:491-500`). As linhas são `factory/MachineCentrifuge.java:376-437`.

| Entrada | Tempo | Produtos |
|---|---|---|
| Favo de Mel (`honey_comb`) | 20 | Cera de Abelha (`beeswax`) 100 %, Gota de Mel (`honey_drop`) 90 % |
| Favo de Cacau (`cocoa_comb`) | 20 | Cera de Abelha (`beeswax`) 100 %, `minecraft:cocoa_beans` 50 % |
| Favo Fervente (`simmering_comb`) | 20 | Cera Refratária (`refractory_wax`) 100 %, Fósforo (`phosphor`) 90 % |
| Favo Fibroso (`stringy_comb`) | 20 | Própolis (`propolis`) 100 %, Gota de Mel (`honey_drop`) 40 % |
| Favo Gotejante (`dripping_comb`) | 20 | Melada (`honeydew`) 100 %, Gota de Mel (`honey_drop`) 40 % |
| Favo Congelado (`frozen_comb`) | 20 | Cera de Abelha (`beeswax`) 80 %, Gota de Mel (`honey_drop`) 70 %, `minecraft:snowball` 20 %, Pólen Cristalino (`crystalline_pollen`) 20 % |
| Favo Sedoso (`silky_comb`) | 20 | Gota de Mel (`honey_drop`) 100 %, Própolis Sedosa (`silky_propolis`) 80 % |
| Favo Ressecado (`parched_comb`) | 20 | Cera de Abelha (`beeswax`) 100 %, Gota de Mel (`honey_drop`) 90 % |
| Favo Misterioso (`mysterious_comb`) | 20 | Gota de Mel (`honey_drop`) 40 %, Própolis Pulsante (`pulsating_propolis`) 100 % |
| Favo Irradiado (`irradiated_comb`) | 20 | nada: o item é consumido |
| Favo Poeirento (`powdery_comb`) | 20 | Gota de Mel (`honey_drop`) 20 %, Cera de Abelha (`beeswax`) 20 %, `minecraft:gunpowder` 90 % |
| Favo Avermelhado (`reddened_comb`) | 80 | 2 × Gota Carregada (`charged_drop`) 100 % |
| Favo Escurecido (`darkened_comb`) | 80 | Gota Carregada (`charged_drop`) 100 % |
| Favo Ômega (`omega_comb`) | 400 | Gota Ômega (`omega_drop`) 100 % |
| Favo de Trigo (`wheaten_comb`) | 20 | Gota de Mel (`honey_drop`) 20 %, Cera de Abelha (`beeswax`) 20 %, `minecraft:wheat` 80 % |
| Própolis Sedosa (`silky_propolis`) | 5 | Fiapo de Seda (`silk_wisp`) 50 %, Própolis (`propolis`) 50 % |

O favo irradiado não dá nada, como no original. Nenhuma receita da centrífuga produz a própolis pegajosa nem o pó pulsante.

## Espremedor

Todas com tempo 10 (`factory/MachineSqueezer.java:573-586`).

| Ingredientes | Líquido | Resto |
|---|---|---|
| 1 gota de mel | 100 de mel | própolis, 5 % |
| 1 melada | 100 de mel | nenhum |
| 2 fósforos e 1 pedregulho | 1600 de lava | nenhum |
| 2 fósforos e 1 areia | 2000 de lava | nenhum |
| 2 fósforos e 1 terra | 1600 de lava | nenhum |
| cada cápsula de cera cheia (8) | 1000 do líquido dela | cera de abelha, 10 % |
| cada cápsula refratária cheia (9) | 1000 do líquido dela | cera refratária, 10 % |

As cápsulas seguem o mesmo laço das latas: o original cria, para cada recipiente cheio que não é balde, uma receita de tempo 10 com o líquido dele; o resto é o material do recipiente (`ForestryCore.java:492-519`, chamadas em `:133-236` e em `plugins/PluginBuildCraft.java:115-126`).

## Fermentador

Melada com mel vira hidromel: valor 500, modificador 1,0 (`factory/MachineFermenter.java:586-588`).

## Carpinteira

Tecido de seda: 3 × 3 de fiapos de seda, 500 de água, tempo 10 (`factory/MachineCarpenter.java:545-682`).

## Bancada

De `config/Config.java:243-330`.

| Resultado | Forma |
|---|---|
| 2 cápsulas de cera | 3 ceras de abelha em linha |
| 2 cápsulas refratárias | 3 ceras refratárias em linha |
| turfa betuminosa | cinzas em cima e embaixo, turfa à esquerda e à direita, própolis no meio |
| 2 tochas | cera de abelha, cera de abelha e graveto em coluna |
| bola de slime | própolis nas colunas dos lados, pólen na do meio |
| fatia de melancia reluzente | gotas de mel nas colunas dos lados, melada no meio de cima e de baixo, fatia de melancia no centro |
| linha | 3 fiapos de seda em coluna |
| malha pulsante | 5 própolis pulsantes em X |

Onde o original pede própolis, pólen ou gota de mel, só o primeiro de cada família serve.
