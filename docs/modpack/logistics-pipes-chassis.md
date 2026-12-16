# Logistics Pipes: chassis e módulos

Fonte: **Logistics Pipes 0.2.5B**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/buildcraft/` (`krapht/pipes/PipeLogisticsChassi.java` e os cinco `PipeLogisticsChassiMk*.java`, `logisticspipes/ChassiModule.java`, `logisticspipes/ChassiTransportLayer.java`, `logisticspipes/ItemModule.java`, `logisticspipes/modules/`). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Código das regras: pacote `com.goodoldtimes.logisticspipes.logic`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `ChassisRule` (a face apontada e a aceitação de itens), `SinkRules` (os quatro módulos que aceitam itens), `ExtractorRule` e `SneakySide` (os extratores) e `QuickSortRule` (o organizador rápido). O módulo provedor usa `ProviderRule` (`logistics-pipes-pedidos.md`).

## Chassi

Um chassi é um cano logístico sem papel próprio: ele aponta para um inventário vizinho e age sobre ele por meio dos módulos encaixados.

| Chassi | Módulos |
|---|---|
| Mk1 | 1 |
| Mk2 | 2 |
| Mk3 | 3 |
| Mk4 | 4 |
| Mk5 | 8 |

Cada slot guarda um módulo, e o mesmo tipo pode se repetir. Os módulos trabalham na ordem dos slots. Tirar um módulo do slot apaga a configuração dele: o item do módulo não a carrega.

**A face apontada.** O chassi aponta para uma face só, e todos os módulos usam o inventário dela. Uma face serve quando o braço dela está ligado a um vizinho (um inventário, uma máquina ou qualquer cano de itens, até um cano comum do BuildCraft) e não é uma saída roteada, isto é, não leva a outro cano logístico.

- **Ordem.** As faces giram na ordem baixo, cima, norte, sul, oeste, leste, e de volta a baixo. A busca começa na face seguinte à atual e passa pelas seis; a atual é a última, então continua escolhida se for a única que serve.
- **Ao ser colocado**, o chassi ainda não tem face e procura como se estivesse em baixo: cima é a primeira testada, e baixo, a última.
- **Quando um vizinho muda**, a face só é trocada se deixou de servir.
- **Agachar e usar a chave** no chassi passa para a próxima face que serve.
- **Nenhuma face serve:** a face fica como está, e os módulos não têm inventário.
- **Vizinho num chunk não carregado:** enquanto houver um, a face não é conferida; a borda de um chunk nunca gira o chassi.

Apontado para um cano, o chassi não aceita nenhum item, e os seus módulos não fazem nada. Um baú colocado depois em outro lado não atrai a face, porque a atual ainda serve: o jogador precisa girá-la, agachado e com a chave.

**Ao quebrar** o chassi, os módulos caem como itens, sem a configuração.

Um chassi desligado por um portão não aceita itens, e os seus módulos param.

## Telas do chassi

A chave, sem agachar, abre a tela dos slots. Cada slot guarda um módulo só e recusa qualquer outro item. Ao lado de um módulo que tem tela, o botão `!` abre a dele.

- **Fechar a tela de um módulo** aberta por esse botão devolve o jogador à tela do chassi; fechar a do chassi encerra. Quem abriu outra tela no lugar, morreu, saiu do jogo, mudou de dimensão ou se afastou não recebe nada.
- **Tirar um módulo do slot**, ou quebrar o chassi, fecha na hora a tela dele para quem a tiver aberta.

Na nossa versão o shift com clique move um módulo por vez para o primeiro slot livre e de volta; no original ele não faz nada nessa tela.

## Como o chassi aceita um item

Quando a rede pergunta se o chassi quer um item:

1. Sem inventário apontado, ou sem espaço nele para ao menos uma unidade do item, a resposta é não, seja qual for o módulo. O espaço é a soma do que cabe nos slots vazios e nas pilhas do mesmo item, vistos pela face que toca o chassi.
2. Os módulos são consultados na ordem dos slots. Vale a resposta do **primeiro que aceita**, mesmo que um módulo depois dele respondesse com prioridade mais alta.
3. A resposta leva a prioridade desse módulo e, como limite de quantidade, o espaço do inventário.

O limite não reduz o que é enviado; ele é usado na chegada. Quando o item chega, o chassi faz a pergunta de novo:

- **resposta não:** a pilha inteira procura outro destino, e o próprio chassi fica de fora;
- **a pilha cabe:** é entregue na face apontada;
- **a pilha é maior que o espaço:** é dividida. A parte que cabe fica no chassi, e o resto procura outro destino, sem contar o chassi. Com espaço para 10, uma pilha de 64 deixa 10 e manda 54 adiante.

No original, a parte que cabe não vai direto ao inventário: ela entra de novo no chassi, pela face apontada e como item sem destino, e a rede escolhe o destino outra vez. O escolhido costuma ser o próprio chassi, que é o mais próximo; um destino de prioridade mais alta ganharia.

## Módulos

| Módulo | O que aceita ou faz | Prioridade | Intervalo (ticks) | Tela |
|---|---|---|---|---|
| Em branco | nada; é ingrediente dos outros | — | — | não |
| Coletor de itens | os itens da lista (9 marcas); com a rota padrão ligada, também todo o resto | `ITEM_SINK` pela lista, `DEFAULT_ROUTE` pelo resto | — | sim |
| Término | os itens da lista (9 marcas) | `TERMINUS` | — | sim |
| Coletor polimórfico | os itens que o inventário já tem | `ITEM_SINK` | — | não |
| Fornecedor passivo | os itens da lista (9 marcas, até 64 cada), enquanto o inventário tem menos que o pedido | `PASSIVE_SUPPLIER` | — | sim |
| Extrator | tira 1 item e manda à rede | — | 100 | sim |
| Extrator Mk2 | igual ao extrator | — | 20 | sim |
| Organizador rápido | tira 1 pilha inteira e manda à rede | — | 100; 6 depois de um envio | não |
| Provedor | oferece o inventário à rede e envia o que foi pedido, 1 item por vez | — | 6 | sim |

A força das prioridades está em `logistics-pipes-transporte.md`. O cano logístico básico se comporta como um módulo coletor de itens, sem a conta do espaço.

- **Coletor de itens.** Um item da lista é aceito como `ITEM_SINK` mesmo com a rota padrão ligada; só o que não está na lista conta como rota padrão.
- **Fornecedor passivo.** Marcas repetidas do mesmo item se somam. Ele compara só o que já está no inventário com o total marcado: não conta o que está a caminho nem limita a quantidade aceita. Por isso, uma pilha que chega quando falta 1 unidade entra inteira, se houver espaço, e passa do total.
- **Extratores.** Percorrem os slots em ordem e tiram 1 unidade do primeiro item que tem destino na rede. A rota padrão conta como destino; o próprio chassi, não. Sem destino para nada, nada sai, e a próxima tentativa é no intervalo seguinte.
- **Organizador rápido.** Só trabalha em inventários de 27 slots ou mais. Percorre os slots em ordem e envia a pilha inteira do primeiro item que algum destino quer sem ser por rota padrão; o próprio chassi não conta. Depois de um envio, a próxima tentativa vem em 6 ticks; quando nada sai, em 100.
- **Provedor.** Segue as regras do cano provedor sobre o único inventário apontado, com o filtro e os modos de extração. Se o chassi gira, os pedidos aceitos ficam com o módulo e passam a sair do novo inventário apontado; um pedido que ele não pode atender é abandonado, sem aviso. Com o chassi desligado, os pedidos esperam. Tirar o módulo do slot joga fora os pedidos dele.

**Diferença: dois provedores no mesmo chassi.** Só o primeiro, na ordem dos slots, fornece; os outros não oferecem nada nem recebem pedidos. Quando o primeiro sai, o seguinte assume com a própria configuração. No original, a lista e as quantidades também vêm só do primeiro, mas cada pedido aceito é entregue a todos os provedores do chassi, e os itens saem uma vez por módulo, em dobro ou mais.

A contagem dos intervalos começa quando o módulo entra no chassi: a primeira ação vem depois de um intervalo inteiro (100 ticks no extrator e no organizador rápido, 20 no extrator Mk2).

## Lados do extrator

O extrator escolhe por qual face do **inventário** ele tira os itens. Isso só faz diferença em blocos que mostram slots diferentes em cada face, como a fornalha; num baú, todas dão no mesmo.

| Lado | Face do inventário |
|---|---|
| Padrão | a que toca o chassi (a oposta à face apontada) |
| Cima | a de cima |
| Lado | a **sul**, sempre a mesma, para onde quer que o chassi aponte |
| Baixo | a de baixo |

Um módulo novo começa no lado padrão. Os outros módulos usam sempre a face que toca o chassi.

## Dados salvos

A face apontada fica no estado do bloco (`target`). O resto fica no filho `logic` dos dados do cano (os outros dados do cano estão em `logistics-pipes-transporte.md`):

| Chave | Conteúdo |
|---|---|
| `modules` | lista com `slot` (a partir de 0) e `item` (o item do módulo) de cada slot ocupado |
| `slot<i>` | um filho por slot ocupado, com a configuração do módulo do slot `i` |

Ao carregar, uma entrada de slot que o chassi não tem, ou de item que não é módulo, é ignorada. No filho `slot<i>`:

| Módulo | Chaves |
|---|---|
| Em branco, coletor polimórfico | nenhuma |
| Coletor de itens | `items` (lista de `slot`, `item` e `count`), `defaultRoute` |
| Término, fornecedor passivo | `items` |
| Extrator, extrator Mk2 | `side`: o lado, `DEFAULT`, `TOP`, `SIDE` ou `BOTTOM`; um nome desconhecido vale `DEFAULT` |
| Organizador rápido | nenhuma |
| Provedor | as do cano provedor: `items`, `exclude`, `mode` e `orders`, os pedidos que faltam enviar (`logistics-pipes-pedidos.md`) |

A contagem dos intervalos não é salva: depois de carregar, o extrator e o organizador rápido esperam um intervalo inteiro.
