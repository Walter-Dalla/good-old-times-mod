# Logistics Pipes: pedidos, provedores e fabricação

Fonte: **Logistics Pipes 0.2.5B**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/` (`buildcraft/krapht/LogisticsManager.java`, `LogisticsRequest.java`, `LogisticsTransaction.java`, `CraftingTemplate.java`, `LogisticsOrderManager.java`, `pipes/PipeItemsProviderLogistics.java`, `pipes/PipeItemsCraftingLogistics.java`, `logic/LogicProvider.java`, `logic/LogicCrafting.java`, `krapht/InventoryUtil.java`, `krapht/CroppedInventory.java`). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Código das regras: pacote `com.goodoldtimes.logisticspipes.request`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `ProviderRule` e `ExtractionMode` (o que um provedor oferece), `RequestRule` (o pedido) e `CraftTemplate` (a receita de um cano de fabricação). Os números dos exemplos foram medidos passo a passo com um protótipo das regras originais.

## Pedido

Um pedido é "N unidades do item X para este cano". Quem pede é um jogador (cano de pedido ou pedidor remoto) ou um cano que se abastece sozinho.

- **Fontes.** São os provedores e os canos de fabricação alcançados por quem pediu, numa lista só, na ordem "por custo" da tabela de rotas (`logistics-pipes-roteamento.md`). Um cano de fabricação que tem extras guardados (resultados feitos e que ninguém pediu) os oferece como se fosse um provedor, no seu lugar da ordem: se está mais perto que o baú, os extras saem primeiro.
- **Promessa.** É o compromisso de uma fonte de enviar uma quantidade de um item a um destino. Enquanto o pedido é calculado, nada se move: as promessas só são entregues aos canos, como ordens de envio, se o pedido inteiro puder ser atendido.
- **Estoque compartilhado.** O que uma fonte já prometeu conta para o pedido inteiro, subpedidos incluídos: dois subpedidos do mesmo item dividem o estoque do provedor, que nunca promete mais do que tem.

O cálculo anda em passadas, até tudo estar coberto ou nada mais poder ser feito:

1. Cada fonte, na ordem de custo, promete o que pode para cada pedido em aberto. A passada para assim que tudo está coberto.
2. Para cada pedido ainda em aberto, na ordem em que surgiram: primeiro são usados os extras feitos **dentro deste mesmo pedido**; depois, se ainda falta, fabrica-se em rodadas. Em cada rodada, **todos** os canos de fabricação daquele item fazem uma fabricação, na ordem de custo, e só então se olha se já basta. Os ingredientes viram subpedidos.
3. Se algo foi acrescentado, volta ao passo 1.

Por causa das rodadas, pedir 1 item quando dois canos o fabricam faz os dois fabricarem: os ingredientes são pedidos duas vezes e o segundo resultado vira extra do segundo cano. É o comportamento do original.

**Falha.** É tudo ou nada: se um só subpedido fica em aberto, nenhuma promessa é mantida e nada sai do lugar. São informados os itens que faltaram, com a quantidade, somada por item: são as "folhas", o que nem as fontes têm nem ninguém fabrica. O original listava esses itens em ordem imprevisível; aqui é a ordem em que os pedidos surgiram.

## Provedor

O cano provedor (e o módulo provedor) oferece à rede o que há nos inventários encostados nele.

### Filtro

Nove itens marcados e uma chave incluir/excluir:

- filtro vazio: tudo é oferecido, nas duas posições da chave;
- incluir: só os itens marcados;
- excluir: tudo, menos os marcados.

### Modos de extração

O modo decide o que fica sempre no inventário. "Primeiro" e "último" são **slots do inventário**, seja qual for o conteúdo deles: se o primeiro slot está vazio ou guarda outro item, o modo não protege nenhuma pilha do item pedido.

Exemplo, num inventário de cinco slots: ferro 10, pedregulho 4, ferro 1, vazio, ferro 20.

| Modo | O que esconde | Ferro oferecido | Pedregulho oferecido | Slot de onde sai o próximo ferro (o primeiro é 0) |
|---|---|---|---|---|
| NORMAL | nada | 31 | 4 | 0 |
| LEAVE_FIRST | o primeiro slot | 21 | 4 | 2 |
| LEAVE_LAST | o último slot | 11 | 4 | 0 |
| LEAVE_FIRST_AND_LAST | o primeiro e o último | 1 | 4 | 2 |
| LEAVE_ONE | um item de cada pilha | 28 | 3 | 0 |

O botão da tela passa pelos modos nessa ordem e volta ao primeiro. Com LEAVE_ONE, uma pilha de 1 não oferece nada e é pulada na retirada.

**Diferença para o original: baú duplo.** Aqui ele é um inventário só: o primeiro e o último slot são os do baú inteiro. No original isso valia em NORMAL e LEAVE_ONE, mas nos três modos que escondem slots o cano só enxergava a metade encostada nele.

### Reserva

O provedor guarda as ordens aceitas e ainda não enviadas. O que ele oferece é a soma dos inventários encostados (já com o modo e o filtro) menos o total dessas ordens, descontado uma vez só da soma. Um item de que não sobra nada não aparece na oferta.

### Envio

A cada 6 ticks (`SEND_PERIOD`) o provedor atende a **primeira** ordem da fila: tira um item de cada inventário encostado que ainda o tenha, respeitando o modo, até o que falta na ordem. Dois baús com o item enviam dois itens por vez. Se nenhum inventário tem mais o item, a ordem é abandonada, o cano de destino é avisado e a fila segue. Enquanto algum bloco vizinho não está carregado, nada é enviado nem abandonado.

**Ordem abandonada.** O aviso vai ao cano que receberia os itens, se ele está carregado e na rede. Só os três canos fornecedores fazem algo com ele: descontam a quantidade do que está a caminho e pedem de novo na próxima conta; o que se perde sem aviso eles esquecem depois de 5 minutos sem nenhuma chegada (`logistics-pipes-telas.md` § Fornecedor). Um cano de pedido, de fabricação ou satélite não pede de novo, como no original, que não avisava ninguém. O módulo fornecedor passivo não tem o que descontar: ele não pede nada à rede.

## Fabricação

O cano de fabricação guarda uma receita de **9 entradas** (item e quantidade, ou vazia) e um **resultado** (item e quantidade). Ele não fabrica: pede os ingredientes à rede, que chegam à máquina ou bancada encostada, e recolhe o resultado.

- **Subpedidos.** Cada fabricação pede a quantidade de cada entrada usada, uma por entrada, com entrega no próprio cano (ou no satélite, abaixo). Um ingrediente pode, por sua vez, ser fabricado por outro cano.
- **Quantas fabricações.** Com um só cano, o que falta dividido pelo rendimento, arredondado para cima. Faltando 9 tábuas e rendendo 4, são 3 fabricações: promessas de 4, 4 e 1, e 3 extras.
- **Extras.** O que passa do necessário fica registrado como extra daquele cano quando o pedido é aceito, e atende pedidos futuros antes de se fabricar de novo. Dentro do mesmo pedido, o extra de uma fabricação já serve aos subpedidos seguintes.
- **Extra guardado e extra novo.** Uma promessa feita com extras que o cano já tinha antes do pedido (`EXTRA`) baixa o contador dele. Uma promessa feita com uma sobra nascida no próprio pedido é uma promessa de fabricação comum (`CRAFT`): essa sobra nunca chegou a entrar no contador.
- **Proteção contra ciclos.** Antes de cada fabricação, se aquele cano já prometeu **mais de 800** unidades do seu resultado neste pedido, o pedido é cancelado como ciclo. Com rendimento 1, 801 unidades passam e a 802ª cancela, mesmo que a receita não tenha ciclo nenhum.
- **Importar.** O botão copia a grade da bancada automática encostada e a compacta: itens iguais se somam no primeiro slot em que aparecem, e os espaços vazios são fechados, mantendo a ordem.
- **Recolher.** A cada 6 ticks, enquanto há ordem ou extra, o cano recolhe de **cada** inventário encostado: da bancada automática, uma fabricação inteira; de qualquer outro, um item do resultado. Cada item viaja sozinho, para o destino da primeira ordem. Sem ordem, sai sem destino, a 10 vezes a velocidade normal, e baixa os extras. Sem nenhum inventário encostado, a primeira ordem é abandonada, uma por vez, e o cano de destino dela é avisado. Enquanto algum bloco vizinho não está carregado, o cano não recolhe nem abandona nada.

Diferenças para o original:

- **Nenhuma promessa de zero itens.** Quando o resultado inteiro de uma fabricação virava extra (o segundo cano do exemplo acima), o original ainda guardava uma promessa de 0. Com ela, o cano enviava aquele item a quem pediu **e** o contava como extra guardado: o item valia por dois e um pedido futuro contava com algo que já tinha saído. Aqui a sobra é só o extra.
- **Cancelamento imediato.** Depois do aviso de ciclo, o original ainda tentava os outros subpedidos; aqui o cálculo para ali e o pedido falha. O resultado só difere num caso raro: se a proteção dispara no meio de uma rodada em que os canos anteriores já tinham coberto o que faltava, o original avisava do ciclo e mesmo assim podia atender o pedido.
- **Ordem dos ingredientes.** Os subpedidos saem na ordem dos slots da receita; no original a ordem era imprevisível.

## Satélite

Um cano de fabricação pode ser ligado a um cano satélite, pelo número dele. Com a ligação, os ingredientes das entradas **7, 8 e 9** são entregues no satélite, e os das entradas 1 a 6 continuam indo para o cano de fabricação. Sem satélite (número 0, ou satélite fora do alcance), todos vão para o cano de fabricação. Serve para máquinas que recebem certos ingredientes por outro lado.

## Mensagens

Quem pede pela tela recebe no chat uma destas mensagens:

| Chave | Quando |
|---|---|
| `message.good-old-times.logistics.request_done` | o pedido foi aceito e as ordens foram distribuídas |
| `message.good-old-times.logistics.request_missing` | faltou algo; leva a lista do que falta, com as quantidades |
| `message.good-old-times.logistics.request_loop` | o pedido foi cancelado pela proteção contra ciclos |

O servidor só atende quem está ao alcance do cano e só no cano cuja tela ele abriu por último para aquele jogador (com a chave, num cano de pedido, ou com o pedidor remoto, em qualquer cano logístico). Num cano que não é de pedido, o pedidor remoto tem de continuar numa das mãos a cada mensagem. Cada jogador tem também um limite de 10 mensagens da tela (lista, pedido ou histórico), que se refaz à razão de uma a cada tick. O que foge disso é ignorado em silêncio. **Diferença** (decisão do dono de 2026-12-23: o mais perto do original possível): o original não tinha limite nenhum. Ninguém o alcança clicando na tela do mod (cada clique manda no máximo duas mensagens): ele existe contra clientes modificados, num servidor com outros jogadores.

## Trabalho em andamento

O pedido em si é decidido de uma vez e não guarda estado. O que ele deixa nos canos são as ordens ainda por enviar, os extras dos canos de fabricação e a lista do que se perdeu a caminho de um cano de fabricação ou satélite. Os três **sobrevivem** a fechar e reabrir o mundo: o trabalho continua de onde parou (decisão do dono em 2026-12-15). É uma diferença: o original perdia tudo isso. As chaves salvas são descritas junto de cada cano.

## Dados salvos

O cano provedor (`ProviderLogic`) grava, no filho `logic` dos dados do cano:

| Chave | Conteúdo | Ausente ou ilegível |
|---|---|---|
| `items` | o filtro: lista de `slot`, `item` (pilha de 1) e `count` | filtro vazio |
| `exclude` | `true` = excluir os marcados | incluir |
| `mode` | nome do modo de extração (`NORMAL`, `LEAVE_FIRST`...) | `NORMAL` |
| `orders` | as ordens por enviar, na ordem da fila: `item` (pilha de 1), `count` (o que ainda falta enviar) e `destination` (id do roteador que recebe) | nenhuma ordem |

- Uma ordem sem item legível, sem destino ou com `count` menor que 1 é ignorada; as outras carregam.
- O destino não é conferido ao carregar, porque o cano dele pode estar num chunk que ainda não carregou. Se ele não existe mais, os itens saem assim mesmo e ganham outro destino no centro do primeiro cano logístico, como quando o cano de destino é quebrado.
- Depois de carregado, o cano espera 20 ticks antes de voltar a enviar.

O cano de pedido (`RequestLogic`) não salva nada: o histórico de disponibilidade (uma amostra a cada 1200 ticks, no máximo 20) recomeça vazio, como no original.

O cano satélite (`SatelliteLogic`) grava, no mesmo filho `logic`:

| Chave | Conteúdo | Ausente ou ilegível |
|---|---|---|
| `satelliteId` | o número do satélite | 0, desligado |
| `heldSince` | o tempo de jogo em que o satélite pegou o número ou foi confirmado como dono dele | 0, nunca |
| `lost` | o que se perdeu no caminho e ainda será pedido de novo: lista de `item` (pilha de 1) e `count` | nada a pedir |

- Cada número tem um só dono por dimensão; os botões pulam os números em uso.
- Se, ao carregar, dois satélites têm o mesmo número, o dono é o que o pegou por último (o maior `heldSince`), mesmo que o outro comece a trabalhar primeiro; com valores iguais, como num mundo salvo antes dessa chave, é o primeiro a começar, que fica confirmado como dono. O outro continua mostrando o número, mas não recebe nada por ele; quando o dono o larga (muda de número ou sai da rede), passa a ser o dono. No original os dois ficavam com o mesmo número, e qual deles recebia era imprevisível.
- O que se perde no caminho é pedido de novo a cada 40 ticks, até a rede ter mandado tudo: a pilha inteira num pedido só e, a cada recusa, a metade, até chegar a um item; o que nem assim a rede atende fica para a próxima vez. É uma diferença: o original pedia um só item por pilha perdida, e o resto de uma pilha que o cano tinha juntado nunca voltava. Essa lista é salva (chave `lost`), para que a fabricação já aceita termine depois de reabrir o mundo, e volta a ser pedida 20 ticks depois de carregar, como o resto do trabalho; o original a perdia, junto com as ordens.

O cano de fabricação (`CraftingLogic`) grava, no mesmo filho `logic`:

| Chave | Conteúdo | Ausente ou ilegível |
|---|---|---|
| `template` | a receita: lista de `slot` (0 a 8 as entradas, 9 o resultado), `item` (pilha de 1) e `count` (até 127) | receita vazia |
| `satelliteId` | o número do satélite ligado | 0, nenhum |
| `orders` | as ordens por enviar, como as do provedor | nenhuma ordem |
| `extras` | quantos resultados serão feitos além do que foi pedido | 0 |
| `lost` | o que se perdeu no caminho e ainda será pedido de novo, como no satélite | nada a pedir |

- As ordens ilegíveis e os destinos que não existem mais são tratados como no provedor.
- `extras` nunca fica abaixo de 0. No original, uma máquina que entregava mais do que o previsto deixava o contador negativo, e ele descontava dos extras seguintes.
- Um satélite recém-carregado recebe as entradas dele mesmo antes de voltar a trabalhar: ele assume o seu número ao entrar na rede, antes de haver rota até ele. O cano de fabricação cujo satélite falta o procura na rede no máximo uma vez por segundo (20 ticks).
