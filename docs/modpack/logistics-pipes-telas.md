# Logistics Pipes: telas e fornecedores

Fonte: **Logistics Pipes 0.2.5B**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/` (`krapht/gui/DummyContainer.java`, `krapht/SimpleInventory.java`, `buildcraft/krapht/gui/GuiOrderer.java`, `buildcraft/logisticspipes/statistics/GuiStatistics.java`, `buildcraft/krapht/pipes/PipeItemsRequestLogistics.java`, `buildcraft/krapht/logic/LogicSupplier.java`, `LogicBuilderSupplier.java`, `LogicLiquidSupplier.java`, `BaseRoutingLogic.java`). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Código das regras: pacote `com.goodoldtimes.logisticspipes.logic`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `GhostSlots` (o clique num slot fantasma), `SupplierRule` (o que um fornecedor pede), `OrderList` (a lista da tela de pedido) e `StatsHistory` (o histórico de disponibilidade).

## Slots fantasma

Um slot fantasma guarda só a ideia de um item e um número. Clicar nele nunca tira nem devolve itens: a pilha na mão do jogador fica como estava. Shift+clique não transfere itens em nenhuma tela com slots fantasma.

| Mão | Slot | Botão | Sem shift | Com shift |
|---|---|---|---|---|
| vazia | vazio | qualquer | continua vazio | continua vazio |
| vazia | com item | esquerdo | esvazia | esvazia |
| vazia | com item | direito | metade, arredondada para baixo; de 1 fica vazio | dobro, até 127 e até o limite do slot |
| com item | vazio | esquerdo | copia o item com a quantidade da mão, até o limite | igual |
| com item | vazio | direito | copia o item com quantidade 1 | igual |
| com item | mesmo item | esquerdo | menos 1; chegando a 0, esvazia | menos 10; chegando a 0 ou menos, esvazia |
| com item | mesmo item | direito | mais 1, se couber no limite | mais 10, só se os 10 couberem no limite |
| com item | outro item | qualquer | troca pelo item da mão, com a quantidade da mão, até o limite | igual |

O acréscimo que não cabe inteiro é recusado, não cortado: com limite 64, shift+direito leva 54 a 64, mas deixa 55 em 55. Já o dobro é cortado: 64 vira 127.

Limite por slot:

| Limite | Onde |
|---|---|
| 1 | cano básico, módulos coletor de itens e término, cano e módulo provedor |
| 64 | módulo fornecedor passivo |
| 127 | canos fornecedor e fornecedor de líquido, cano de fabricação |

## Tela de pedido

Aberta pela chave no cano de pedido e pelo pedidor remoto em qualquer cano logístico. Lista o que a rede alcançada pelo cano tem guardado e o que ela sabe fabricar; um item que está nos dois grupos aparece uma vez.

- **Ordem.** Pelo item. O original usa o id numérico e depois o dano; aqui vale a ordem de registro do item.
- **Páginas.** 70 itens por página, em 10 colunas e 7 linhas. Sempre existe pelo menos uma página. Se a lista encolhe, a tela vai para a última página que existe.
- **Quantidade sob o item.** 1 não mostra texto; 0 (só se fabrica) mostra `0`; de 2 a 999, o número; a partir de 1000, os milhares com `K`; a partir de 1000000, os milhões com `M`. A divisão é inteira, sem arredondar: 1500 é `1K` e 999999 é `999K`.
- **Quantidade a pedir.** Começa em 1 e fica entre 1 e 9999. Quatro botões: menos 10, menos 1, mais 1, mais 10.
- **Roda do mouse.** Para cima diminui a quantidade, para baixo aumenta, 1 por passo da roda. Com shift, para cima volta uma página e para baixo avança uma. As duas opções do original que invertem a roda ficam desligadas no modpack.
- **Filtros.** Um botão percorre, nesta ordem: ambos, só fabricáveis, só estoque, e volta a ambos. Em "só fabricáveis" o estoque não é consultado, então todo item aparece com `0`, mesmo o que também está guardado. Em "só estoque" só entra o que tem pelo menos 1.

A lista não se atualiza sozinha: muda ao abrir, ao trocar o filtro, no botão de atualizar depois de um pedido, aceito ou não, e ao voltar do histórico.

- **Item escolhido.** Fica escolhido ao trocar de página ou de filtro; um clique numa casa vazia, ou uma lista nova sem ele, desfaz a escolha. Sem item escolhido, os botões de pedir e de histórico não fazem nada.
- **Botão de histórico.** Só aparece no cano de pedido, aberto pela chave ou pelo pedidor remoto.

## Histórico

Só o cano de pedido guarda histórico. A cada 1200 ticks (um minuto) ele anota quanto há disponível de cada item na rede que alcança. Ficam as 20 anotações mais novas; a 21ª apaga a mais antiga. Um item ausente de uma anotação conta como 0 nela.

O histórico não é salvo: recomeça vazio quando o mundo é aberto.

A tela mostra um item por vez, em linha, da anotação mais antiga (esquerda) para a mais nova. No original a escala vertical vai do menor ao maior valor anotado, não de 0 ao maior, e os dois valores e a média deles aparecem ao lado do eixo. Cada anotação fica a um passo fixo da anterior (a largura dividida por 19), então poucas anotações ocupam só a esquerda.

## Monitor de rede e rotas

Um clique com o monitor de rede num cano logístico mostra os contadores dele, como estavam na hora do clique: enviados, recebidos e repassados, da sessão e de sempre. "Saindo" é o número de pilhas em viagem que partiram do cano. "Chegando" é sempre 0, como no original, que tem esse contador e nunca o alimenta. Num chassi, "recebidos" também é sempre 0.

Agachar e clicar com a mão vazia desenha, só para aquele jogador, os caminhos do cano até todos os canos logísticos que ele alcança. O botão do cano de fabricação desenha, em vermelho, só o caminho até o satélite. Há um desenho por jogador: outro cano o substitui, e pedir o mesmo cano de novo o apaga. As rotas são conferidas a cada 20 ticks e aparecem a até 64 blocos.

## Fornecedor

Três canos pedem itens à rede por conta própria: o fornecedor, o fornecedor de construtor e o fornecedor de líquido. A conta é refeita a cada 100 ticks, e a contagem recomeça quando chega um item pedido. Enquanto a tela do cano está aberta ele não pede nada.

Para cada inventário encostado e cada item da lista:

> falta = desejado − o que o inventário já tem − o que foi pedido e ainda não chegou

Se a falta é menor que 1, nada é pedido. O que está a caminho é uma conta só do cano, descontada em cada inventário encostado.

Saem dessa conta:

- o item que chega ao cano;
- o item que um cano logístico do caminho desvia para outro destino, ou deixa esperando ou cair por falta de rota;
- o que um provedor ou cano de fabricação ainda devia de uma ordem que abandonou.

Continua na conta, e por isso só é pedido de novo depois da espera descrita abaixo, o que some sem que nenhum cano logístico avise:

- o item que cai de um cano comum, por exemplo porque o cano seguinte foi quebrado;
- o que estava dentro de um cano que foi quebrado ou explodiu, comum ou logístico, e as ordens de um provedor, módulo provedor ou cano de fabricação que foi retirado;
- o que um provedor ou cano de fabricação abandonou enquanto o fornecedor não estava carregado;
- o resultado de uma fabricação cujos ingredientes nunca chegam.

**Esquecer o que não vem.** Se há algo a caminho e nenhum item chega ao cano por **6000 ticks** (5 minutos), a conta inteira daquele cano é esquecida, e a próxima conta pede de novo o que falta. Qualquer chegada recomeça a espera, então uma entrega lenta não perde a conta enquanto os itens cheguem com menos de 5 minutos entre um e outro. Uma fonte mais lenta que isso por item (uma fabricação demorada, um provedor com uma fila longa) recebe outro pedido a cada espera vencida, e o que ela ainda devia chega como estoque. Um item atrasado que ainda chegue depois disso é só estoque. Valem apenas os ticks em que o próprio cano está carregado: com o chunk descarregado os itens a caminho também ficam parados nos canos, e contar esse tempo faria o cano pedir duas vezes o que ainda vem. Se só um trecho do caminho está descarregado, os itens param nele enquanto o cano continua esperando, e então podem ser pedidos de novo.

No fornecedor e no fornecedor de líquido, tirar o item da lista e reabrir o mundo zera a conta dele; no original bastava reabrir o mundo.

- **Pedido inteiro.** Sem pedidos parciais, o cano tenta só a falta inteira; se a rede não a atende, nada é pedido nesta vez.
- **Pedidos parciais.** A cada recusa o cano tenta a metade, em divisão inteira, até tentar 1. Para uma falta de 37: 37, 18, 9, 4, 2, 1. A primeira quantidade aceita encerra as tentativas; o resto fica para a próxima conta.
- **Fornecedor.** A lista são os 9 slots fantasma, somados por item. Ignora outros canos e o motor de redstone. Um pedido recusado até o fim liga o gatilho de portão "pedido do fornecedor falhou".
- **Fornecedor de construtor.** Não tem tela nem pedidos parciais. O desejado é o que o construtor encostado ainda precisa para a planta.
- **Fornecedor de líquido.** A lista tem recipientes cheios. O desejado é a quantidade de recipientes vezes o conteúdo de um, e o que há é o líquido nos tanques da máquina encostada. O recipiente que chega é esvaziado no tanque quando cabe inteiro; o balde vazio volta para a rede, e a lata, a cápsula ou a célula do IndustrialCraft 2 é gasta. O que não cabe segue cheio, como um item qualquer. Só se pedem recipientes inteiros, os que cabem sem passar do desejado, menos os que estão a caminho. Com 5 baldes desejados: tanque com 1 unidade, pede 4; com 1500, pede 3; com 1500 e 2 baldes a caminho, pede 1; com 4001, não pede. Os pedidos parciais valem como no fornecedor.

## Telas

Tamanhos em pixels. Os fundos ficam em `assets/good-old-times/textures/gui/container/`.

| Tela | Tamanho | Fundo | Classe |
|---|---|---|---|
| cano básico, módulos coletor de itens, término e fornecedor passivo | 175 × 142 | `logistics_item_sink.png` | `ItemSinkScreen` |
| cano e módulo provedor, canos fornecedor e fornecedor de líquido | 194 × 186 | `logistics_stock.png` | `StockScreen` |
| cano de fabricação | 195 × 187 | `logistics_crafting.png` | `CraftingPipeScreen` |
| cano satélite | 116 × 70 | `logistics_satellite.png` | `SatelliteScreen` |
| chassis Mk1 a Mk4 | 194 × 186 | `logistics_chassis_mk1.png` a `logistics_chassis_mk4.png` | `ChassisScreen` |
| chassi Mk5 | 194 × 256 | `logistics_chassis_mk5.png` | `ChassisScreen` |
| módulos extrator e extrator Mk2 | 160 × 200 | `logistics_extractor.png` | `ExtractorScreen` |
| pedido | 220 × 200 | desenhado, sem imagem | `OrderScreen` |
| histórico | 250 × 200 | desenhado, sem imagem | `StatsScreen` |
| estatísticas do monitor de rede | 170 × 200 | desenhado, sem imagem | `RoutingStatsScreen` |

## Diferenças para o original

- **Item escolhido no pedido.** No original a escolha é da casa da grade: ao trocar de página ou de filtro, o item que cai ali passa a ser o escolhido. Aqui a escolha é do item.
- **Teto do pedido.** O original não tem limite; aqui a tela e o servidor param em 9999.
- **Saindo.** No original só contam as pilhas que saíram da fila do próprio cano. Aqui contam também as que só ganharam destino nele, como as trazidas por um cano comum.
- **Desenho das rotas.** No original há um só para o jogo inteiro; aqui, um por jogador.
- **Limite sempre respeitado.** No original, trocar um item por outro num slot já ocupado copia a quantidade da mão sem olhar o limite, e o dobro só para em 127. Aqui nenhum clique passa do limite do slot.
- **Metade de 1.** No original sobra no slot um item com quantidade 0, que some ao salvar. Aqui o slot fica vazio na hora.
- **Lista vazia.** No original a tela de pedido sem nenhum item mostra "página 0 de 0". Aqui mostra a página 1 de 1.
- **Líquidos a caminho.** No original, um recipiente a caminho desconta de todos os líquidos da lista, mesmo com outro líquido dentro. Aqui a conta recebe só os recipientes do próprio item.
- **Tanque sem casas de item.** Um cano de itens só se liga a um bloco que tem casas para itens, então o tanque do BuildCraft não se liga ao fornecedor de líquido. O original ainda assim contava o líquido de um tanque encostado e pedia recipientes para ele, que caíam no chão sem parar. Aqui esse vizinho é ignorado. Também é ignorado um vizinho que aceita líquido mas não deixa ver quanto tem; os motores com tanque, o gerador a bio e a refinaria são lidos por dentro, como no original.
- **Lista de líquidos.** No original qualquer item entra na lista do fornecedor de líquido e é ignorado na conta. Aqui só entra um recipiente cheio de pelo menos um balde; outro item deixa a casa como estava.
- **Falha do fornecedor.** No original cada inventário encostado apaga a falha do anterior, e só o último decide o gatilho. Aqui o gatilho vale quando qualquer pedido da última conta foi recusado.
- **Fechar a tela de pedido.** Aqui só Esc e a tecla do inventário a fecham. No original qualquer tecla digitada sem Shift a fechava.
- **A caminho.** No original, o que foi pedido e ainda não chegou era esquecido ao fechar o mundo, e o cano pedia tudo de novo. Aqui essa conta é salva e o trabalho continua de onde parou (decisão do dono em 2026-12-15). Por isso, quando um provedor ou um cano de fabricação abandona uma ordem, ele avisa o cano de destino, e um fornecedor tira da conta o que não foi enviado e pede de novo na próxima vez. No original ninguém era avisado, e a conta só se acertava ao reabrir o mundo. Como ela aqui não some com o mundo, o que se perde sem aviso é esquecido depois de 5 minutos sem nenhuma chegada (seção "Fornecedor"; decisão do dono em 2026-12-22).

## Dados salvos

Os três canos fornecedores gravam, no filho `logic` dos dados do cano:

| Chave | Canos | Conteúdo | Ausente ou ilegível |
|---|---|---|---|
| `items` | fornecedor, fornecedor de líquido | a lista: `slot`, `item` (pilha de 1) e `count` | lista vazia |
| `partial` | fornecedor, fornecedor de líquido | `true` = aceita pedidos parciais | só o pedido inteiro |
| `onTheWay` | os três | o que foi pedido e ainda não chegou: lista de `item` (pilha de 1) e `count` | nada a caminho |
| `sinceArrival` | os três | com algo a caminho, há quantos ticks o cano espera sem nenhuma chegada (só os ticks em que esteve carregado) | 0: a espera começa ao carregar |

- Uma entrada de `onTheWay` sem item legível ou com `count` menor que 1 é ignorada; as outras carregam.
- No fornecedor e no fornecedor de líquido, a conta de um item que saiu da lista continua enquanto o mundo está aberto, como no original, até a espera de 5 minutos, e é esquecida ao carregar.
- A conta não diz de que cano os itens vêm. Se quem os devia não existe mais, nada acontece ao carregar: ela só diminui, ou é esquecida, nos casos da seção "Fornecedor".
- A falha do último pedido não é salva. Depois de carregado, o cano espera 20 ticks e refaz a conta.
