# Forestry: abelhas em item, coletor, colmeias e registro de descobertas

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (em `apiculture/`: `ItemBeeGE.java`, `ItemScoop.java`, `BlockBeehives.java`, `MaterialBeehive.java` e `MachineApiary.java`; em `apiculture/genetics/`: `Bee.java`, `Genome.java`, `EnumBeeType.java`, `HiveDrop.java`, `GenomeTracker.java` e `BreedingManager.java`; e `config/Config.java`, `config/ConfigureBlocks.java` e `config/ConfigureItems.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: `forestry/ForestryBees` (registro), `BeeData` (o que a abelha guarda), `BeeItem` (nome, brilho, dica, cor e desenho), `HiveBlock`, `BeeTracker`, `apiculture/HiveDropRule` (a queda, em Java puro) e, no cliente, `ForestryBeesClient` (leva a cor e o desenho ao modelo). Os genes, a dominância e o clima estão em `forestry-abelhas.md`.

## Os três itens

Rainha (`bee_queen`), princesa (`bee_princess`) e zangão (`bee_drone`), um por pilha (`ItemBeeGE.java:23`). A tag de item `good-old-times:bees` tem os três.

Qual abelha é vem do componente `good-old-times:bee`:

| Campo | Conteúdo |
|---|---|
| `genome` | 26 ids de alelo, primário e secundário de cada um dos 13 genes |
| `mate` | o genoma do zangão, no mesmo formato; só existe na rainha fecundada |
| `health` | quanto resta da vida, inteiro, de 0 para cima |
| `analyzed` | se os genes já foram analisados |

Uma abelha nova tem a vida inteira do seu gene de duração (`Bee.java:43-46`; o multiplicador `Config.java:121` é 1 na dificuldade do pacote), não tem par e não foi analisada. A vida para em 0: envelhecer uma abelha morta não muda nada (`Bee.java:93-97`). Um id desconhecido, uma quantidade diferente de 26 ou uma vida negativa no arquivo salvo invalidam o componente: a pilha carrega sem ele e vira uma abelha de espécie desconhecida.

A aba criativa mostra princesa e zangão das 5 espécies que não são secretas (floresta, prados, humilde, tropical e inverno): 10 pilhas. A rainha não aparece (`ItemBeeGE.java:54-58`).

### Desenho

São duas camadas (`ItemBeeGE.java:76-116`):

- embaixo, o contorno, igual para os três tipos, pintado com a cor primária da espécie;
- em cima, o corpo já pintado, sem cor aplicada, um por tipo de abelha e por cor secundária da espécie: comum (28 espécies), lepórea (1) e escura (as três do Equivalent Exchange 2).

As outras sete cores que o original compara não são de nenhuma espécie. Dez espécies têm o brilho de item encantado (`Bee.java:173-175`).

Espécie, aqui, é sempre a do **alelo ativo** (`Genome.java`, `getPrimary`), não o primeiro alelo do par.

### Nome e dica

O nome junta a espécie e o tipo (`ItemBeeGE.java:48-51`). A dica (`Bee.java:321-347`):

- abelha não analisada: uma linha, dizendo isso;
- analisada: os nomes das duas espécies, se forem diferentes; a velocidade e a duração da vida em palavras; a temperatura e a umidade da espécie com a tolerância da abelha; e a flor.

As palavras da velocidade e da vida são as do alelo ativo. O original as escolhe por faixas de valor (`Bee.java:521-555`), e cada alelo cai na sua.

## Coletor

`scoop`, a única ferramenta que colhe uma colmeia. Um por pilha, durabilidade 10, velocidade 4 nas colmeias e 1 no resto (`ItemScoop.java:13-26`). Gasta 1 por bloco quebrado, qualquer que seja (`ItemScoop.java:28-31`); bater em criatura não gasta.

Receita (`Config.java:273`), na bancada: gravetos nos cantos de cima, na fileira do meio inteira e no meio de baixo; lã de qualquer cor no meio de cima.

## Colmeias

Seis blocos, `beehive_<tipo>`: `forest`, `meadows`, `desert`, `jungle`, `end` e `snow` (metadados 1 a 6, `ConfigureBlocks.java:36-41`). O metadado 0 do bloco original era o minério de cobre e não faz parte daqui.

- Dureza 1, resistência 1 (o 5 guardado pela 1.2.5, dividido por 5), luz 12 (0,8 de 15, `BlockBeehives.java:36-41`).
- Pistão não empurra (`MaterialBeehive.java:7-11`).
- Exige a ferramenta certa, que é só o coletor: 8 ticks com ele, 100 com a mão ou com qualquer outra.
- O enxame que sairia da colmeia está desligado no original (`Config.java:38`) e não existe aqui.
- A aba criativa mostra cinco: falta a do End, como no original (`BlockBeehives.java:111-117`).

### Quem recebe as abelhas

| Quem quebra | Resultado |
|---|---|
| Jogador com o coletor | as abelhas; o coletor perde 1 |
| Jogador com a mão ou outra ferramenta | nada |
| Pedreira, poço de mineração, preenchedor e tubo listrado, do BuildCraft | as abelhas, sem coletor |
| Laser de mineração do IC2 | as abelhas, sem coletor, cada uma com 90 % de chance |
| Minerador do IC2 | nada: ele não quebra a colmeia |
| Explosão | as abelhas, com a perda de § Diferenças |

A máquina recebe porque no original a queda não olha a ferramenta: só o jogador passa por essa checagem. Cada uma chega à colmeia assim:

| Quem | No original | Aqui |
|---|---|---|
| Pedreira | `TileQuarry.java:299-301` (cava tudo que não é macio, rocha-mãe nem lava) | `QuarryBlockEntity` |
| Poço de mineração | `TileMiningWell.java:33-39` (para só na rocha-mãe e na lava) | `MiningWellBlockEntity` |
| Preenchedor, no padrão que limpa | `FillerPattern.java:53-68`, por `BuildCraftAPI.java:77` | `FillerBlockEntity` |
| Tubo listrado | `PipeItemsStripes.java:45` | `ItemPipeBlockEntity` |
| Laser de mineração | `EntityMiningLaser.java:30-32` (a lista do que ele não quebra) e `:230` (a queda com 0,9) | `MiningLaserEntity` |
| Quebrador do RedPower | `TileBreaker.java:90` | ainda não existe |

O minerador do IC2 fica de fora nos dois lados. O original só cava o bloco que dispensa ferramenta ou que a broca sabe colher (`TileEntityMiner.java:347-397`), e a colmeia não é nem um nem outro. Aqui `MinerBlockEntity` recusa o bloco que exige ferramenta quando a broca não é a certa.

### O sorteio

Código: `HiveDropRule`. Regra em `BlockBeehives.java:67-108`; as linhas de cada colmeia estão em `BeeTables.HIVES`.

| Colmeia | Linhas (chance em 100) |
|---|---|
| floresta | `forest` 80, `forest` que voa na chuva 8, `valiant` 4 |
| prados | `meadows` 80, `valiant` 4 |
| deserto | `modest` 80, `valiant` 4 |
| selva | `tropical` 80, `valiant` 4 |
| End | `ended` 90 |
| neve | `wintry` 80, `valiant` 4 |

1. As linhas são embaralhadas uma vez.
2. Em cada rodada, todas são sorteadas, cada uma com a sua chance, até saírem duas abelhas. Rodada em que nada passa se repete.
3. O tipo é escolhido **antes** da rodada: princesa se ainda não saiu nenhuma, senão zangão.

Duas consequências do original, mantidas:

- Se duas linhas passam na primeira rodada, saem **duas princesas e nenhum zangão**.
- As duas abelhas levam o **mesmo genoma**, o da última linha que passou, porque o original escreve as duas no mesmo lugar (`BlockBeehives.java:75` e `91-93`).

A chance de duas princesas, calculada por enumeração em `HiveDropRuleTest`:

| Colmeia | Duas princesas |
|---|---|
| floresta | 11,426 % |
| prados, deserto, selva e neve | 3,960 % |
| End | 0 |

## Registro de descobertas

Código: `BeeTracker`, em `<mundo>/data/good-old-times/bee_tracker.dat`. É **um por mundo**, para todos os jogadores e dimensões: `BreedingManager.java:9-17` o guarda nos dados do mundo com um nome fixo. A opção `beebreeding.history.unified` (`base.conf:41`) é lida em `Config.java:110`, mas nada no original a usa.

| Chave | Conteúdo |
|---|---|
| `queens`, `princesses`, `drones` | quantas foram registradas |
| `species` | ids das espécies vistas |
| `mutations` | ids das mutações que aconteceram |

- Princesa e zangão contam e marcam as duas espécies do genoma, a ativa e a inativa (`GenomeTracker.java:109-129`).
- Rainha só conta: não marca espécie (`GenomeTracker.java:98-101`).
- O original guarda a mutação pelo **par de pais**, em qualquer ordem (`GenomeTracker.java:135-139`). Por isso uma mutação revela as outras dos mesmos pais: quem obtém a comum de floresta com prados passa a conhecer também a lepórea. `mutations()` responde assim, só com as que podem acontecer.
- Um id desconhecido é descartado ao carregar, com uma linha no log; o resto carrega.

Quem escreve no registro, em todo o original: o apiário ao formar a rainha (`MachineApiary.java:256`) e ao nascer cada princesa e zangão (`MachineApiary.java:330-345`), e a mutação quando acontece (`Bee.java:474-475`). **A colmeia não escreve**: abelha colhida não é descoberta. Quem lê: o baú do apicultor (`GuiApiaristInventory.java:57`) e o analisador (`GuiBeealyzer.java:52`).

O baú mostra as espécies vistas sobre o total de 25 (`GuiApiaristInventory.java:149`). O primeiro número inclui as que não entram no total, então pode passar dele: é `speciesSeen()`. `speciesCounted()` conta só as que entram.

## Diferenças

- **Cor da princesa da colmeia.** No original ela podia mostrar a cor de outra linha do sorteio. Aqui a cor, o nome e o brilho seguem sempre o genoma (dono, 2026-12-22).
- **Explosão.** No original cada abelha tinha 30 % de chance de sobrar (`Explosion.java:154`). Aqui vale a regra que o jogo de hoje usa nos seus blocos: sobra tudo, ou, na explosão que estraga a queda, uma parte igual a 1 dividido pelo raio. Os explosivos do IC2 não entram nisso: têm a sua própria chance de queda, no original (`ExplosionIC2.java:133-136`) e aqui (`Ic2Explosives`).
- **Usos do coletor.** São 10; na 1.2.5 a ferramenta quebrava um uso depois do número (dono, 2026-12-23).
- **Abelha sem dados.** O original a trata como uma da floresta (`Bee.java:49-52`). Aqui ela aparece como de espécie desconhecida.
- **Nomes.** Os das espécies, dos alelos e das linhas da dica são nossos; o nome científico do original não é usado.
