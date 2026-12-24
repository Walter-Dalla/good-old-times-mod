# Forestry: mochilas (modos, coleta, troca com baú, reabastecimento e tela) e caixas

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`PickupHandler.java`, `ForestryClient.java`, `utils/Utils.java`, `apiculture/ItemApiaristBackpack.java`, `apiculture/ContainerApiaristInventory.java` e, em `storage/`, `ItemBackpack.java`, `ItemBackpackMiner.java`, `ResupplyHandler.java` e `ContainerBackpack.java`), com o inventário, os espaços de tela e a coleta do Minecraft 1.2.5 (`PlayerInventory.java`, `InventorySlot.java`, `ItemEntity.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.storage` (`BackpackRule` e `ResupplyRule`), em Java puro (sem classe do jogo), testado sem abrir o jogo. As regras leem e escrevem os inventários por uma interface pequena, e nenhuma cria ou perde item: o que não cabe fica onde estava.

## Tipos e tamanhos

Há seis tipos de mochila, cada um com a sua lista de itens aceitos: minerador, escavador, silvicultor, caçador, aventureiro e construtor. Cada tipo tem dois níveis, que só diferem no tamanho. A bolsa do apicultor é a mesma mochila, com um nível só, e aceita apenas zangão, princesa e rainha (`ItemApiaristBackpack.java:28-30`).

| Mochila | Espaços | Original |
|---|---|---|
| Nível 1 | 15 | `ItemBackpack.java:341-343` |
| Nível 2 (tecida) | 45 | `ItemBackpack.java:344-345` |
| Bolsa do apicultor | 125 | `ItemBackpack.java:339-340` |

Uma mochila não empilha (`ItemBackpack.java:34`).

## Modos

Código: `BackpackRule.Mode`.

Agachar e usar a mochila no ar troca o modo, sempre nesta ordem: **normal → travada → receber → reabastecer → normal** (`ItemBackpack.java:42-52`).

| Modo | Coleta do chão | Agachado num baú | Reabastece o jogador |
|---|---|---|---|
| normal | guarda | esvazia no baú | não |
| travada | **não guarda** | esvazia no baú | não |
| receber | guarda | puxa do baú | não |
| reabastecer | guarda | esvazia no baú | sim |

Só o modo travado recusa a coleta (`ItemBackpack.java:267-269`), e só o modo receber muda o sentido da troca com o baú (`:116-120`). A dica do item mostra o modo, menos o normal, e os espaços ocupados sobre o total (`:241-250`).

## Coleta

Código: `BackpackRule.pickUp` e `BackpackRule.store`.

Ao pegar do chão um item que uma mochila aceita:

1. **Com uma tela de mochila aberta**, nada é guardado: a pilha segue inteira para a coleta normal do jogo (`PickupHandler.java:37-39`, igual para cada tipo).
2. Primeiro enchem as **pilhas que o jogador já tem**, na ordem dos espaços (`:41, 150-166`). Isso acontece mesmo que a mochila esteja travada ou cheia.
3. O que sobra vai para as mochilas que aceitam o item, uma por vez, até acabar (`:42-51`). Mochilas travadas são puladas. A primeira guarda tudo o que couber nela, mesmo que outra já tenha uma pilha do item.
4. O que nenhuma mochila guardou segue para a coleta normal do jogo (`:144`; `ItemEntity.java:135-148`).

**Ordem das mochilas:** por tipo (minerador, escavador, silvicultor, caçador, aventureiro, construtor: `PickupHandler.java:36, 54, 72, 90, 108, 126`) e, dentro do tipo, pela ordem no inventário, com os dois níveis misturados (`ItemBackpack.java:253-263`; `ItemBackpackMiner.java:14-16`). Só contam as que estão nos 36 espaços do jogador.

**Dentro de uma mochila:** primeiro enchem **todas** as pilhas iguais; só o resto ocupa o primeiro espaço vazio (`ItemBackpack.java:274-305`).

**Bolsa do apicultor:** segue a mesma regra, menos o passo de completar antes as pilhas do jogador (`PickupHandler.java:19-34`; sem efeito visível, porque uma abelha não empilha), mas é outra a tela que a impede de guardar: a da própria bolsa ou a do baú do apicultor (`PickupHandler.java:19-34`). Com a bolsa aberta, um minério ainda vai para a mochila do minerador; com a do minerador aberta, uma abelha ainda vai para a bolsa.

**Espaços do jogador:** para encher pilhas, aqui e no reabastecimento, contam os 36 espaços e depois os 4 da armadura (`PlayerInventory.java:13-14, 340-342`). Os da armadura não fazem diferença na prática: nenhuma mochila aceita algo que se vista e empilhe.

## Troca com um baú

Código: `BackpackRule.exchange` e `BackpackRule.serves`.

Agachar e usar a mochila num baú troca os itens entre os dois, sem abrir tela (`ItemBackpack.java:80-128`):

- No modo **receber**, a mochila puxa do baú só o que ela aceita (`:160-188`).
- Em **qualquer outro modo, até travada**, a mochila se esvazia no baú (`:130-158`).

Cada pilha percorre os espaços do destino em ordem. Um espaço vazio recebe a pilha inteira; uma pilha igual recebe o que couber, e o resto segue adiante. Por isso **o primeiro espaço vazio ganha de uma pilha igual mais à frente**, ao contrário da coleta. Vale nos dois sentidos (`:134-155` e `:164-185`).

| Onde | Troca? | Original |
|---|---|---|
| Baú do jogo, simples ou duplo | sempre | `ItemBackpack.java:96-97` |
| Outro inventário | só com mais de 26 espaços | `:103-107` |
| Máquina do Forestry | nunca, qualquer que seja o tamanho | `:98-102` |
| Bolsa do apicultor no baú do apicultor | sim | `:100-102` |

**Baú duplo:** é visto como um inventário só, de 54 espaços, que começa pela **metade em que o jogador clicou**; a outra vem depois (`Utils.java:18-39`). Assim, o lado clicado enche primeiro, seja o esquerdo ou o direito.

## Reabastecimento

Código: `ResupplyRule`. Original: `storage/ResupplyHandler.java`, chamado uma vez por tique (`ForestryClient.java:60, 63-66`).

Uma mochila no modo reabastecer devolve itens às pilhas que o jogador já tem:

1. **Espera:** cada mochila tem o seu contador, que começa em 3 ao entrar no modo (`ItemBackpack.java:46-47`) e sobe 1 por tique até 40, sem mover nada (`ResupplyHandler.java:24-25`). São 37 tiques, um pouco menos de 2 segundos. O tique 38 é o primeiro que move.
2. **Depois, a cada tique:** cada pilha da mochila entrega **uma unidade** à primeira pilha igual do jogador que não esteja cheia (`:32-44, 54-66`). O contador não volta: todo tique seguinte também move.
3. **Nunca cria uma pilha:** um item que o jogador não tem no inventário fica na mochila.

O contador é guardado com a mochila, então continua ao recarregar o mundo. No original ele é o mesmo número que guarda o modo; por isso, sair do modo reabastecer e voltar recomeça em 3.

Isto cabe a quem chama a regra:

- As mochilas são servidas na mesma ordem da coleta: por tipo e, no tipo, pela ordem no inventário (`:12-17, 22`).
- A bolsa do apicultor nunca reabastece (`:12-17`).
- Com a tela de uma das seis mochilas aberta, nada acontece, nem a contagem (`:11`).
- Antes da primeira mudança do inventário, nada acontece (`ForestryClient.java:64`). A marca de mudança só é ligada quando um item é movido num espaço do inventário por uma tela (`InventorySlot.java:38, 55-59`; `PlayerInventory.java:430-431`), e nasce desligada a cada entrada no mundo (`PlayerInventory.java:18`). Ou seja, ao entrar no mundo o reabastecimento fica parado até o jogador mover algo numa tela.

## Tela

Usar a mochila sem agachar abre a tela (`ItemBackpack.java:53-55`).

| Mochila | Grade | Primeiro espaço (x, y) | Inventário do jogador | Barra rápida | Original |
|---|---|---|---|---|---|
| Nível 1 | 5 colunas × 3 linhas | 44, 19 | 8, 84 | 8, 142 | `ContainerBackpack.java:21-25, 48-56` |
| Nível 2 | 9 × 5 | 8, 8 | 8, 109 | 8, 167 | `ContainerBackpack.java:26-30, 48-56` |
| Bolsa do apicultor | 5 × 5, em 5 páginas | 100, 21 | 18, 120 | 18, 178 | `ContainerApiaristInventory.java:16-29`; `GuiApiaristInventory.java:40-47` |

- **Só entra o que a mochila aceita** (`ContainerBackpack.java:32-39`). Por isso uma mochila não entra em outra.
- **Ao fechar**, o que estiver dentro e a mochila não aceitar cai no chão (`:68-76`).
- Se a mochila sair do inventário do jogador, a tela fecha (`ContainerBackpack.java`, `onClickSlot`).

## Itens e receitas

Código: `ForestryBackpacks`, `BackpackItem` e, para os dados, `ForestryBackpacksData`; a tabela é `tools/tables/forestry-backpacks.json`. Original: `config/Config.java:298-323` e `config/ForestryItem.java`.

São 13 itens: `good-old-times:<tipo>_backpack` (nível 1), `good-old-times:woven_<tipo>_backpack` (nível 2) e `good-old-times:apiarist_bag`. O desenho tem duas camadas: o pano, pintado com a cor do tipo, e as alças do nível por cima, sem cor. As duas mudam com o modo.

| Tipo | Id | Cor do pano | Item dos lados na receita |
|---|---|---|---|
| Minerador | `miner` | `36187D` | barra de ferro |
| Escavador | `digger` | `363CC5` | pedra lisa (`minecraft:stone`) |
| Silvicultor | `forester` | `347427` | qualquer tronco |
| Caçador | `hunter` | `412215` | pena |
| Aventureiro | `adventurer` | `7FB8C2` | osso |
| Construtor | `builder` | `DD3A3A` | bola de argila |
| Apicultor | `apiarist` | `C4923D` | graveto |

**Nível 1**, na bancada: linha nos quatro cantos, lã no meio de cima e no de baixo, um baú no centro e o item do tipo nos dois lados. **A bolsa do apicultor** tem a mesma forma, com o baú do apicultor no centro (`plugins/PluginForestryApiculture.java:21`).

**Nível 2**, na carpintaria: 1000 mB de água, tempo 200, sem caixa. Um diamante no meio de cima, a mochila de nível 1 no centro e seda tecida nos outros sete espaços.

### O que cada uma guarda

Cada tipo aceita a etiqueta `good-old-times:backpack/<tipo>`: a lista do original, com o nome que cada item tem hoje, mais as famílias marcadas com `#`. Cada família entra inteira, com os membros que não existiam na 1.2.5 e os que uma versão nova do jogo ou outro mod acrescentar; por isso eles não estão listados aqui (decisão FC1 do dono, 2026-12-22).

| Tipo | Itens | Famílias |
|---|---|---|
| Minerador | obsidiana; carvão, diamante, redstone, lápis-lazúli, pó de pedra luminosa; barras de ouro, ferro, cobre, estanho e bronze; os minérios da 1.2.5; urânio do IC2 (`uranium_drop`) | `#c:ores`, `#c:gems`, `#c:ingots`, `#c:raw_materials`, `#c:ores/apatite`, `#c:gems/apatite` |
| Escavador | terra, pedregulho, areia, arenito, cascalho, sílex, netherrack, bola de argila, areia das almas | |
| Silvicultor | cogumelos vermelho e marrom, sementes de trigo, cacto, grama, samambaia, arbusto morto, trepadeira, maçã, maçã dourada, muda e folhas de seringueira | `#minecraft:logs`, `#minecraft:saplings`, `#minecraft:leaves`, `#minecraft:small_flowers` |
| Caçador | pena, pólvora, pó e vara de blaze, osso, linha, carne podre, lágrima de ghast, pepita de ouro, flecha, carnes cruas de porco, vaca e galinha, couro, ovo, pérola do ender, olho de aranha, bola de slime, bolsa de tinta | `#minecraft:wool` |
| Aventureiro | nada, como no original | |
| Construtor | tocha, os quatro tijolos de pedra, pedra, tijolos, tijolos do Nether e a sua cerca, lajes de pedra e de pedra lisa, escadas de pedregulho, tijolo, tijolo do Nether e tijolo de pedra, vidro, painel de vidro, barras de ferro; tábuas, escadas, cercas e portões de carvalho, pinheiro, bétula e selva | |
| Apicultor | | `#good-old-times:bees` |

O carvão vegetal não entra na do minerador: na 1.2.5 ele era uma variação do carvão, e a lista só tinha o mineral. Os ovos marrom e azul contam como o ovo. Das madeiras, o construtor guarda as quatro que existiam.

## Dados salvos

Tudo fica na pilha da mochila, em componentes de item, e vai para o cliente.

| Componente | Conteúdo | Quando existe |
|---|---|---|
| `minecraft:container` | os itens guardados, por espaço | quando há algum item |
| `good-old-times:backpack_mode` | o modo: `normal`, `locked`, `receive` ou `resupply` | fora do modo normal |
| `good-old-times:backpack_resupply` | o contador do reabastecimento, um inteiro de 3 a 40 | só no modo reabastecer; sair do modo o apaga |

A marca de mudança do inventário não é salva: é a contagem de mudanças do próprio inventário do jogo (`Inventory.getTimesChanged()`), que nasce em 0 ao entrar no mundo e ao renascer, como a do original (`PlayerInventory.java:18, 472-479`).

## Caixas

## Diferenças

- **Aceitação por etiqueta** (decisão do dono, 2026-12-22): cada mochila aceita os itens da lista original, e as do minerador e do silvicultor também as famílias de hoje (minérios, gemas, barras, metais brutos, troncos, mudas, folhas e flores), inclusive itens que não existiam na 1.2.5.
- **A tela segue sempre a regra do jogo solo.** Num servidor, o original deixava entrar qualquer item que não fosse uma mochila (`ContainerBackpack.java:40-46`) e jogava no chão ao fechar o que ela não aceitava.
- **Pilhas com dados diferentes não se juntam.** O original comparava só o item e a variação (`ItemStack.java:254-256` da 1.2.5), e juntar duas pilhas apagava os dados de uma delas, como um nome ou um encantamento. Aqui só se juntam pilhas iguais em tudo (decisão da execução `forestry-finish`, 2026-12-23).
- **O que liga a marca de mudança.** Além de mover um item num espaço de tela, hoje também a ligam o livro de receitas e a troca de itens com uma prateleira (`ServerPlaceRecipe` e `ShelfBlock`), que não existiam na 1.2.5.
- **Itens trocados com um baú trancado.** O baú com o cadeado do jogo (`lock`) não troca nada com a mochila de quem não tem a chave, mesmo que só uma das metades de um baú duplo esteja trancada, e avisa como ao tentar abri-lo. Na 1.2.5 não havia cadeado.
- **O cofre pessoal só troca com quem pode abri-lo.** Na 1.2.5 a mochila de qualquer jogador tirava e punha itens no cofre de outro; aqui o cofre recusa, nos dois sentidos, e avisa de quem é. Um cofre ainda sem dono passa a ser de quem faz a primeira troca, como ao abri-lo (decisão do orquestrador, 2026-12-24, a confirmar pelo dono).
- **A mochila aberta não sai do lugar.** Nenhum clique, nem a tecla de número, a tira do espaço; se outra coisa mudar o conteúdo dela, a tela fecha.
- A mão secundária não existia na 1.2.5. A pilha que está nela não é enchida pela mochila (decisão da execução `forestry-finish`, 2026-12-23, a confirmar pelo dono).

## Manias mantidas

- Fazer a mochila de nível 2 na carpintaria **apaga o que está na de nível 1**, o nome e o modo também: a carpintaria entrega sempre uma mochila nova (`factory/MachineCarpenter.java`).
- Uma mochila travada ainda se esvazia num baú (decisão do dono, 2026-12-22).
- Na troca com um baú, o primeiro espaço vazio ganha de uma pilha igual mais adiante, então a troca pode deixar duas pilhas incompletas do mesmo item.
- A marca de mudança do inventário, uma vez ligada, nunca é desligada: o reabastecimento passa a rodar em todo tique, não só quando algo muda.
- O contador do reabastecimento não recomeça depois de mover itens.
- A mochila na mão não balança quando coleta, reabastece ou conta; só ao trocar de modo.
