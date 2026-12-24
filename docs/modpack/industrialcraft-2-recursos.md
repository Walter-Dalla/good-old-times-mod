# IndustrialCraft 2: recursos do mundo

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: registro em `com.goodoldtimes.ic2.Ic2Resources` (blocos `RubberWoodBlock` e `RubberLeavesBlock`); dados (etiquetas, loot, modelos, receitas) em `Ic2ResourcesData`, no datagen do cliente; texturas originais, cortadas pelas tabelas de `tools/tables/sprites/`, menos a das folhas da seringueira, que é a do próprio jogo. Os ids são os nomes da 1.2.5 e ficam na tabela `### IC2: recursos` de `ids.md`.

Decisões do dono do projeto: **uma só seringueira para o mod inteiro, esta** (a do RedPower 2 não é recriada); o cobre é o do jogo (não há minério de cobre do IndustrialCraft 2).

## Seringueira

Na aba criativa, nesta ordem, depois dos cabos: madeira, folhas, muda.

| Id | Tipo | Nome |
|---|---|---|
| `good-old-times:rubber_wood` | bloco + item | Rubber Wood (Madeira de Seringueira) |
| `good-old-times:rubber_leaves` | bloco + item | Rubber Tree Leaves (Folhas de Seringueira) |
| `good-old-times:rubber_sapling` | bloco + item | Rubber Tree Sapling (Muda de Seringueira) |

### Madeira

- Dureza 1; a resistência a explosão segue a dureza, como em 1.2.5 (só `strength(1)`). Som de madeira, machado (qualquer nível), cor de mapa de terra.
- **Pega fogo com os números da 1.2.5:** 4 para o fogo chegar e 20 para o bloco se consumir (os troncos do jogo têm 5 e 5; decisão do dono, D14, 2026-12-22). Queima na fornalha como os blocos de madeira do jogo (300 ticks; em 1.2.5 todo bloco de madeira queimava 300 ticks).
- **Não é empurrada por pistão** (em 1.2.5 ela travava o pistão).
- **Estado no lugar da metadata.** A propriedade `resin` tem quatro valores, e `facing` guarda o lado horizontal do furo:

  | `resin` | O que é |
  |---|---|
  | `none` | bloco posto por um jogador: sem furo |
  | `natural` | tronco nascido com a árvore, sem furo (ou com o furo fechado para sempre pela torneira) |
  | `wet` | furo cheio de resina, no lado `facing` |
  | `dry` | furo vazio, no lado `facing` |

- **Aparência.** Em cima e embaixo, os anéis; o lado do furo mostra o furo cheio ou vazio; os outros lados, a casca. Um modelo por aparência (tronco liso, furo cheio, furo vazio), girado por `facing`.
- **Furo vazio enche de novo.** Um furo `dry` é olhado a cada 100 ticks (tique agendado) e também nos tiques aleatórios do bloco, como em 1.2.5; em cada olhada, uma chance em 200 de virar `wet`, senão a próxima olhada é agendada.
- **Quebrada**, solta a si mesma e, em todo estado menos `none`, mais uma resina pegajosa com chance de uma em seis. As duas partes precisam sobreviver à explosão, como em 1.2.5 (tabela de loot com condição, sem código).
- **Etiquetas:** `minecraft:logs` e `minecraft:logs_that_burn`, de bloco e de item. É por `minecraft:logs` que as folhas sabem que há tronco perto.

### Folhas

- A classe de folhas do jogo: dureza 0,2, som de grama, enxada (e tesoura) para quebrar rápido, caem quando ficam a mais de 6 blocos de um tronco (`minecraft:logs`). A 1.2.5 procurava tronco num raio de 4 blocos com a regra de folhas da época; vale a regra de distância de hoje.
- **Aparência.** Como em 1.2.5, a textura das folhas de carvalho do próprio jogo (`minecraft:block/oak_leaves`), pintada com a cor fixa de folhagem da bétula (`0x80A755`, a mesma nas duas versões) em qualquer bioma, no mundo e no inventário. O desenho da folha é o do jogo de hoje, e gráficos rápidos ou bonitos seguem o jogo. As folhinhas que caem dele são do mesmo verde fixo.
- **Quebradas:** com tesoura, soltam a si mesmas; sem tesoura (e ao caírem sozinhas), uma muda com chance de uma em 35, sem bônus de Fortuna e sem gravetos, como em 1.2.5.
- **Fogo:** 30 para o fogo chegar e 20 para a folha se consumir, como na 1.2.5 (as folhas do jogo têm 30 e 60; decisão do dono, D14, 2026-12-22).
- **Etiquetas:** `minecraft:leaves`, de bloco e de item.

### Muda

- A muda do jogo com ritmo próprio (`RubberSaplingBlock`): sem colisão, quebra na hora, som de grama. Cresce a seringueira descrita em [Forma da árvore](#forma-da-árvore) (feature `good-old-times:rubber_tree`).
- **Farinha de osso:** vale a regra de hoje das mudas (cada uso avança um estágio, com chance). Em 1.2.5 a farinha de osso fazia a árvore crescer na hora.
- **Crescimento sozinha:** como na 1.2.5 (decisão do dono, D10, 2026-12-22). A cada tique aleatório, com luz 9 ou mais no bloco acima dela, contada a escuridão da noite, uma chance em 30 de a árvore nascer inteira, sem estágio no meio. À noite, só com luz de tocha ou parecida. As mudas do jogo têm uma chance em 7 e dois estágios. As máquinas que fazem mudas crescer (terraformador, fazenda do Forestry) seguem a regra delas.
- **Combustível:** 80 ticks na fornalha, como em 1.2.5.
- **Etiquetas:** `minecraft:saplings`, de bloco e de item.

### Receitas da madeira

| Receita | Tipo | Entrada | Resultado |
|---|---|---|---|
| `jungle_log_from_smelting_rubber_wood` | fornalha, 200 ticks, sem experiência | madeira de seringueira | 1 tronco de selva |
| `jungle_planks_from_rubber_wood` | bancada, sem forma | madeira de seringueira | 3 tábuas de selva |

## Torneira, resina e borracha

Na aba criativa, depois da muda: torneira, resina pegajosa, borracha.

| Id | Tipo | Nome |
|---|---|---|
| `good-old-times:treetap` | item | Treetap (Torneira de Seiva) |
| `good-old-times:sticky_resin` | item | Sticky Resin (Resina Pegajosa) |
| `good-old-times:rubber` | item | Rubber (Borracha) |
| `good-old-times:resin_sheet` | bloco, sem item | Sticky Resin Sheet (Camada de Resina Pegajosa) |

### Torneira

- 17 usos, como durava na 1.2.5 (16 declarados; quebrava quando o dano passava disso), pilha de um (`TreetapItem`).
- **Usada no lado do furo de uma madeira de seringueira:**
  - furo `wet`: vira `dry`; saem de uma a três resinas pegajosas do meio do bloco, um pouco para fora do lado do furo, que o jogador só pega depois de 10 ticks; a olhada do furo vazio é agendada (100 ticks);
  - furo `dry`: uma chance em cinco de o furo fechar para sempre (o bloco vira `natural`) e, sorteada à parte, uma chance em cinco de sair uma resina.
- **Qualquer uso numa madeira de seringueira gasta um uso da torneira**, até num lado sem furo ou num bloco sem furo. Em qualquer outro bloco, nada acontece e a torneira não gasta.
- Sem som: a 1.2.5 tocava um som próprio, que não foi recriado.
- O uso no barril (de fermentação) é das culturas do IndustrialCraft 2, numa execução futura.

### Resina pegajosa e a camada

- **Usada no topo de um bloco** com ar em cima e topo cheio e sólido, a resina vira uma **camada de resina** (`resin_sheet`) no ar de cima e uma resina é gasta. Em outra face, nada.
- **A camada** (`ResinSheetBlock`): 2 pixels de altura, sem colisão, dureza 1,6, resistência 0,3 (a 1.2.5 dava 0,5 depois da dureza; guardado x 3 e lido / 5), som de areia, nenhuma ferramenta, quebrada pelo pistão. Não tem item próprio.
- **Quebra quando o apoio sai** e então, como quando é quebrada, devolve a resina com chance de quatro em cinco (0,8).
- **Gruda:** a cada tique em que uma entidade está dentro dela, a entidade fica com 60 % da velocidade horizontal, 85 % da vertical e 75 % da distância de queda. "Dentro" é o bloco inteiro, não só os 2 pixels: a 1.2.5 chamava o bloco para toda célula que a caixa da entidade tocava, qualquer que fosse a forma do bloco, e o jogo de hoje faz o mesmo quando o bloco não diz outra forma de contato. Uma entidade na célula de cima não é afetada.

### Borracha e receitas

| Receita | Tipo | Entrada | Resultado |
|---|---|---|---|
| `rubber_from_smelting_sticky_resin` | fornalha, 200 ticks, sem experiência; não há alto-forno | resina pegajosa | 1 borracha |
| `treetap` | bancada, ` P ` / `PPP` / `P  ` | tábuas de qualquer madeira (`#minecraft:planks`) | 1 torneira |

Não há etiqueta comum de borracha: o Fabric não tem constante `c:rubbers`, e o plano só a pede se houver. As receitas que usam a borracha e a resina estão em `industrialcraft-2.md` (cabos isolados) e em `industrialcraft-2-materiais.md` (tochas, pistão grudento, extrator: a resina dá 3 borrachas, a muda e a madeira de seringueira 1).

## Forma da árvore

A mesma árvore sai da muda e da geração do mundo: a feature `good-old-times:rubber_tree`, do tipo de feature `good-old-times:rubber_tree` (`RubberTreeFeature`, registrado em `BuiltInRegistries.FEATURE_TYPE`; o tipo não tem linha em `ids.md`, que não conhece esse tipo de id).

1. **Chão e base.** Precisa de terra ou grama embaixo (`#minecraft:dirt` ou `#minecraft:grass_blocks`: terra, terra grossa, terra enraizada, grama, podzol e micélio; em 1.2.5, só grama ou terra) e de ar, ou da própria muda, na base.
2. **Espaço.** Conta 1 pela base e mais 1 por bloco de ar logo acima, até 8: é o espaço `h`. Com `h` menor que 2, nada cresce (a muda continua lá).
3. **Altura do tronco.** `h ÷ 2` mais um sorteio de 0 a `h − h ÷ 2` (divisão inteira): entre metade do espaço e o espaço inteiro.
4. **Furos.** Cada bloco do tronco nasce `natural` ou, se um sorteio de 0 a 99 der no máximo a chance atual, com um furo cheio (`wet`) num lado horizontal sorteado. A chance começa em 25 e cai 10 a cada furo (25, 15, 5, depois nenhum): no máximo três furos por árvore.
5. **Folhas em volta do tronco.** Em troncos de 1 a 3 blocos, em volta de todos os blocos; de 4 a 6, a partir do terceiro bloco (de baixo para cima); de 7 ou 8, a partir do quarto. Em cada um desses blocos, o quadrado 5 × 5 em volta, sem os cantos: o 3 × 3 de dentro sempre; cada bloco da borda com chance de um em `c` (um sorteio pelo eixo em que ele está na borda), sendo `c` = índice do bloco no tronco (o de baixo é 0) + 4 − altura do tronco, no mínimo 1. Nos blocos de cima `c` cresce e as bordas ficam mais raras.
6. **Ponta.** Acima do tronco, uma coluna de folhas de `altura ÷ 4 + 1` ou `+ 2` blocos (sorteio).
7. **Só troca ar.** Folha nenhuma substitui outro bloco.
8. As folhas já nascem com a distância do jogo até o tronco, para nenhuma cair antes da primeira atualização.

## Geração

### O que a 1.2.5 fazia

Em cada chunk, olhando o bioma de um ponto fixo do chunk, sorteava um número `n` de árvores pelo nome do bioma: com "taiga", de 0 a 2; com "forest" ou "jungle", de 1 a 5; com "swamp", de 5 a 14 (um nome em dois grupos somava). Depois, com chance de `2n` em 100, plantava um aglomerado: partindo de uma coluna sorteada no chunk, tentava `n` árvores, cada uma no primeiro ar acima do bloco mais alto da coluna, andando até 7 blocos em cada eixo entre uma tentativa e a próxima; uma tentativa que falhava gastava 3 tentativas a mais.

### O que este mod gera

Na etapa da vegetação (`vegetal_decoration`), uma placed feature por grupo de biomas. Cada chunk passa pela raridade (uma chance em `r`) e então tenta `n` árvores, `n` sorteado com peso `n` e o 0 completando o resto; cada tentativa numa coluna sorteada do chunk, no primeiro ar acima do bloco mais alto (`WORLD_SURFACE`), com o filtro de bioma. Ordem dos posicionamentos: raridade, contagem, espalhamento no chunk, mapa de altura, filtro de bioma.

| Placed feature | Biomas (modificador) | Raridade `r` | Contagem: `n` (peso) | Árvores por chunk, em média |
|---|---|---|---|---|
| `good-old-times:rubber_tree_taiga` | `#minecraft:is_taiga` (`add_rubber_tree_taiga`) | 50 | 1 (1), 2 (2) | 1/30 ≈ 0,033 |
| `good-old-times:rubber_tree_forest` | `#minecraft:is_forest` (`add_rubber_tree_forest`) e `#minecraft:is_jungle` (`add_rubber_tree_jungle`) | 10 | 0 (10), 1 (1), 2 (2), 3 (3), 4 (4), 5 (5) | 0,22 |
| `good-old-times:rubber_tree_swamp` | `#c:is_swamp` (`add_rubber_tree_swamp`) | 5 | 0 (5), e cada `n` de 5 a 14 com peso `n` | 1,97 |

**Por que esses números:** a chance de um chunk tentar exatamente `n` árvores é a mesma da 1.2.5. Na taiga, por exemplo, `n` = 2 saía com chance 1/3 × 4/100 = 1/75; aqui, 1/50 × 2/3 = 1/75. A média por chunk é a da 1.2.5 contando todas as tentativas como bem-sucedidas.

### O que não pode ser igual

- **Aglomerado.** As tentativas de um chunk se espalham pelo chunk inteiro, cada uma numa coluna sorteada, em vez de andar a partir da anterior (até 7 blocos por eixo, o que podia sair do chunk). As árvores ficam juntas do mesmo jeito, mas não em fila.
- **Tentativa que falha.** Hoje uma tentativa que falha (sobre folhas, água, pedra, ou sem espaço) custa só ela mesma; em 1.2.5 custava mais 3. Em terreno ruim nascem um pouco mais de árvores que em 1.2.5.
- **Bioma.** O filtro de bioma vale para cada tentativa; em 1.2.5 um ponto do chunk decidia o bioma do chunk todo. Um bioma em dois grupos recebe as duas placed features (a soma das médias), não a soma dos `n` antes do sorteio. Nos biomas do jogo, nenhum está em dois desses grupos.
- **Grupos de hoje.** As etiquetas de bioma incluem biomas que não existiam: a floresta de bétulas, a floresta escura, o jardim pálido e o bosque (`grove`) estão em `#minecraft:is_forest`; o pântano de mangue está em `#c:is_swamp`.
- A quantidade de seringueiras no mundo e a aparência das árvores precisam da conferência visual do dono, em jogo.

## Minério de urânio

### Bloco

`good-old-times:uranium_ore`: cor de pedra no mapa, dureza 4, resistência a explosões 3,6 (a 1.2.5 definia 6, guardava × 3 e lia ÷ 5; a mesma conta que fez a resistência 5 do minério de estanho virar 3), só sai com picareta de ferro ou melhor (`#minecraft:needs_iron_tool`, `#minecraft:mineable/pickaxe`), bumbo grave no bloco de notas.

**Drop.** Minerado, dá um `good-old-times:uranium_drop`, um item que se chama "Minério de Urânio", como o bloco (em 1.2.5 o bloco soltava um item à parte com o mesmo nome). Fortuna não aumenta o drop (a 1.2.5 não tinha esse bônus). Explosões destroem parte dos drops, como nos minérios do jogo.

**Diferença:** com Toque Suave, o bloco sai inteiro. É a regra de hoje para todos os minérios; a 1.2.5 não tinha Toque Suave.

**Etiquetas.** O bloco e o item do bloco: `c:ores/uranium` e `c:ores`; o bloco também `c:ores_in_ground/stone`. O drop: `c:raw_materials/uranium` e `c:raw_materials`.

### Geração

Como o estanho (`CoreData`): em cada chunk, um número de veios sorteado por uma normal de média 20 e desvio √20, arredondada, limitada a 0…256; cada veio numa coluna sorteada do chunk, numa altura uniforme de 0 a 63, com 3 blocos, substituindo só a pedra comum (`#minecraft:stone_ore_replaceables`: pedra, granito, diorito, andesito). Hoje: feature `good-old-times:ore_uranium` (tamanho 3, sem descarte por exposição ao ar), placed feature `good-old-times:ore_uranium` (contagem normal de média 20,5 e desvio √20 ≈ 4,472136, limitada a 0…256: o jogo trunca, por isso a média sobe 0,5; espalhamento no chunk; altura uniforme absoluta 0…63; filtro de bioma) e o modificador `good-old-times:add_uranium_ore` em `#minecraft:is_overworld`, na etapa dos minérios subterrâneos.

**Diferença:** o mundo de hoje desce abaixo de 0, mas o urânio fica em 0…63 como na 1.2.5; o deepslate não está em `#minecraft:stone_ore_replaceables`, então não há urânio em deepslate.
