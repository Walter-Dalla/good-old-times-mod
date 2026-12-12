# IndustrialCraft 2: recursos do mundo

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: registro em `com.goodoldtimes.ic2.Ic2Resources` (blocos `RubberWoodBlock` e `RubberLeavesBlock`); dados (etiquetas, loot, modelos, receitas) em `Ic2ResourcesData`, no datagen do cliente; texturas em `tools/textures/ic2_resources.py`. Os ids são os nomes da 1.2.5 e ficam na tabela `### IC2: recursos` de `ids.md`.

Decisões do dono do projeto: **uma só seringueira para o mod inteiro, esta** (a do RedPower 2 não é recriada); o cobre é o do jogo (não há minério de cobre do IndustrialCraft 2).

## Seringueira

Na aba criativa, nesta ordem, depois dos cabos: madeira, folhas, muda, resina pegajosa.

| Id | Tipo | Nome |
|---|---|---|
| `good-old-times:rubber_wood` | bloco + item | Rubber Wood (Madeira de Seringueira) |
| `good-old-times:rubber_leaves` | bloco + item | Rubber Tree Leaves (Folhas de Seringueira) |
| `good-old-times:rubber_sapling` | bloco + item | Rubber Tree Sapling (Muda de Seringueira) |
| `good-old-times:sticky_resin` | item | Sticky Resin (Resina Pegajosa) |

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
