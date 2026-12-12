# IndustrialCraft 2: recursos do mundo

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: registro em `com.goodoldtimes.ic2.Ic2Resources` (blocos `RubberWoodBlock` e `RubberLeavesBlock`); dados (etiquetas, loot, modelos, receitas) em `Ic2ResourcesData`, no datagen do cliente; texturas em `tools/textures/ic2_resources.py`. Os ids são os nomes da 1.2.5 e ficam na tabela `### IC2: recursos` de `ids.md`.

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
- **Pega fogo como os troncos do jogo** (encorajamento 5, inflamabilidade 5) e queima na fornalha como os blocos de madeira do jogo (300 ticks; em 1.2.5 todo bloco de madeira queimava 300 ticks). A 1.2.5 dava à seringueira 4 e 20; vale o valor de hoje, por decisão do plano.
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
- **Cor.** Em 1.2.5 eram pintadas com a cor de folhagem da bétula em qualquer bioma. Aqui a textura já é desse verde e o bloco não recebe tinta do bioma; as folhinhas que caem dele são do mesmo verde fixo.
- **Quebradas:** com tesoura, soltam a si mesmas; sem tesoura (e ao caírem sozinhas), uma muda com chance de uma em 35, sem bônus de Fortuna e sem gravetos, como em 1.2.5.
- **Fogo:** os valores das folhas do jogo (30 e 60). A 1.2.5 dava 30 e 20.
- **Etiquetas:** `minecraft:leaves`, de bloco e de item.

### Muda

- A muda do jogo (`SaplingBlock`): sem colisão, quebra na hora, som de grama. Cresce a seringueira descrita em [Forma da árvore](#forma-da-árvore) (feature `good-old-times:rubber_tree`).
- **Farinha de osso:** vale a regra de hoje das mudas (cada uso avança um estágio, com chance). Em 1.2.5 a farinha de osso fazia a árvore crescer na hora.
- **Crescimento sozinha:** o da muda do jogo (luz 9 ou mais, dois estágios). Em 1.2.5 era um passo só, com chance de uma em 30 por tique aleatório; hoje a muda cresce mais rápido.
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

- 16 usos, pilha de um (`TreetapItem`).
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
- **Gruda:** a cada tique em que uma entidade está dentro dela, a entidade fica com 60 % da velocidade horizontal, 85 % da vertical e 75 % da distância de queda.

### Borracha e receitas

| Receita | Tipo | Entrada | Resultado |
|---|---|---|---|
| `rubber_from_smelting_sticky_resin` | fornalha, 200 ticks, sem experiência; não há alto-forno | resina pegajosa | 1 borracha |
| `treetap` | bancada, ` P ` / `PPP` / `P  ` | tábuas de qualquer madeira (`#minecraft:planks`) | 1 torneira |

Não há etiqueta comum de borracha: o Fabric não tem constante `c:rubbers`, e o plano só a pede se houver. As receitas que usam a borracha e a resina (cabos isolados, tochas, pistão grudento...) são da onda das receitas.
