# RedPower 2: tubos

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `M/` = `RedPowerMachine-2.0pr5b2/eloraam/machine/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

São três tipos de tubo: pneumático, de redstone e de restrição. A regra é Java puro em `com.goodoldtimes.redpower.machine`: `TubeRouter` (quem se liga e para onde o item vai), `TubeFlow` (os itens de um tubo) e `TubeItem` (um item em viagem). O mundo entra por `TubeWorld`, que só responde fatos de uma célula. As ordens e as somas são da regra.

## Palavras

| Palavra | O que é |
|---|---|
| Porta | tubo ou máquina que se liga a tubos |
| Lado do item | antes do centro, a face por onde ele entrou; depois, a face por onde ele sai |
| Modo 1 | procura um destino. É como todo item começa |
| Modo 2 | foi recusado uma vez e volta |
| Modo 3 | chamado por um recuperador. Nenhum bloco de hoje o usa, mas a regra já o respeita |
| Modo 0 | nunca é o modo de um item. É o modo com que uma máquina empurra um item para o tubo, e com que a busca pergunta a um tubo se pode atravessá-lo |
| Contador | a direção preferida de cada tubo, de 0 a 5. É o que reparte os itens entre as saídas |

As faces são 0 a 5: baixo, cima, norte, sul, oeste, leste.

## Como um item anda

O item percorre cada tubo em duas metades de 128: da face até o centro e do centro até a face. Por tique ele avança 16 mais a sua potência. Ao fim de cada metade perde 1 de potência, até 0 (`C/TubeFlow.java:33-37`). Sem potência, são 8 tiques por metade e 16 por tubo.

O tique de um tubo tem duas fases (`C/TubeFlow.java:20-83`):

1. Todos os itens avançam. Quem chega ao centro escolhe a saída na hora.
2. Só depois, quem chegou ao fim é entregue, na ordem da lista.

Disso saem três efeitos:

- Um item no centro vê os baús como estavam antes das entregas deste tubo neste tique. Ele pode escolher um baú que enche logo em seguida.
- Um item recusado volta para a lista, mas não avança de novo no mesmo tique.
- Um item passado a um tubo que ainda não teve o seu tique neste instante já avança nele. A ordem dos tubos aparece no tempo de viagem.

As faces ligadas são vistas uma vez, no começo do tique.

## O que o centro decide

As saídas são os lados ligados menos o lado por onde o item entrou (`M/TileTube.java:30-91`).

| Saídas | O que acontece |
|---|---|
| nenhuma | o item volta por onde veio |
| uma | sai por ela, sem busca. O modo e o contador não mudam: quem volta continua voltando |
| duas ou mais | o modo volta a 1, salvo o 3, e começam as buscas |

As buscas, nesta ordem. A primeira que acha decide:

| Busca | Por onde | Modo | Direção que parte de graça | Se achar |
|---|---|---|---|---|
| A | as saídas | o do item | a do contador | o contador avança |
| B | todos os lados ligados, a entrada também | 2 | 0, para baixo | o modo do item vira 2; o contador fica |
| C, só para item em modo 3 | todos os lados ligados | 1 | 0 | o modo do item vira 1, mesmo se não achar; o contador fica |

Se nenhuma acha, o item sai pela direção do contador, e o contador avança. Essa direção pode ser a da entrada, ou uma face sem nada (veja [Sem saída](#sem-saída)).

**O contador** avança para a próxima saída acima dele, e volta à mais baixa depois da última. Ele conta todas as saídas, inclusive um ramo que não leva a lugar nenhum. Por isso a divisão entre dois baús deixa de ser igual quando há um ramo morto no mesmo centro. De 64 itens entre dois baús à mesma distância, o original pôs 33 e 31; com um terceiro ramo, morto, 21 e 43.

Nada disso fica guardado no item. A busca é refeita em cada centro com duas ou mais saídas.

## A busca

Procura o destino de menor peso a partir de uma célula e de um conjunto de lados (`C/TubeLib.java:189-298`). Uma máquina que empurra um item faz a mesma busca, a partir da sua própria célula e só pelo lado do tubo.

| Parte | Peso |
|---|---|
| sair pela direção que parte de graça | 0 |
| sair por outra direção | 1 |
| cada tubo atravessado | 2 |
| entrar num tubo de restrição | 1 000 000 |
| entrar numa máquina que recebe um item de volta | as pilhas que esperam nela |

Para cada célula alcançada, nesta ordem:

1. Se a busca não é em modo 3 e há ali um inventário que aceita ao menos um item por aquela face, é um destino. O peso da porta, se a célula também é uma, não conta.
2. Senão, uma porta que aceita o item no modo da busca é um destino, com o seu peso somado.
3. Senão, um tubo que aceita o item em modo 0 é atravessado, com o seu peso somado, uma vez por busca.

Vale o modo da busca, não o do item: a busca B de um item em modo 3 aceita baús.

O menor peso sai primeiro. Em empate decide a fila (`java.util.PriorityQueue`, comparada só pelo peso, com as faces postas de 0 a 5): a ordem dela é parte do comportamento, e outra fila mudaria quem ganha.

Só o tubo atravessado é marcado. Um baú tocado por três tubos entra três vezes na fila.

## A chegada

No fim da segunda metade, se o lado do item está ligado (`C/TubeFlow.java:57-72`):

1. Outro tubo recebe o item sem nenhum teste, nem de cor.
2. Senão, a porta que houver é perguntada, com o modo do item.
3. Se não há porta, ou ela diz não, o inventário é enchido. Ele pode aceitar só uma parte.

Numa célula que é porta e inventário ao mesmo tempo (filtro, regulador, ejetor, relé, detector), a busca olha primeiro o inventário e a chegada pergunta primeiro à porta.

### Recusa e volta

O que não coube vira um item em modo 2 no começo do mesmo tubo, no fim da lista, **com o mesmo lado**. No centro, a face que recusou conta como a entrada, então ele procura outra saída. Se não há outro destino, ele volta a quem o mandou pela busca B, ou sai pelo contador.

O modo 2 só dura enquanto há uma saída só. No próximo centro com duas saídas ou mais ele volta a 1, e a busca pode mandá-lo de novo ao baú, se já couber.

### Sem saída

O lado do item pode não estar ligado: o contador apontava para uma face vazia, ou o vizinho foi tirado durante a viagem.

| Tubo | O que acontece |
|---|---|
| sem nenhum lado ligado | a pilha aparece no meio da célula de cima, subindo a 0,3 bloco por tique, sem movimento para os lados, e só pode ser pega depois de 10 tiques (`C/MachineLib.java:111-140`) |
| com algum lado ligado | o item volta ao centro no tique seguinte, como se tivesse entrado pelo lado ligado mais baixo |

No segundo caso ele não sai pelo lado mais baixo: esse lado passa a contar como entrada, e fica de fora se há outra saída.

## Chunk que não está carregado

Regra nossa, porque o tubo nunca carrega um chunk. Enquanto o vizinho de uma face **ligada** não está carregado, o tubo que tem itens não anda: cada item fica como está, e segue quando o chunk chega. Uma face aberta que não se liga a nada não o para, nem uma fechada por cobertura: uma linha ao longo da divisa continua entregando. Sem isso, um item que espera na divisa veria um caminho a menos, e voltaria ou cairia no chão. Um baú duplo conta como carregado só com as duas metades.

A busca, que vai mais longe, toma uma célula não carregada como vazia.

**Chunk carregado que não roda.** No jogo de hoje, os chunks mais longe do jogador ficam carregados sem rodar; no original, todo chunk carregado rodava, e depois dele não havia nada. Um tubo ali não move o que recebe, então a busca não passa por ele, como se não estivesse lá:

- uma máquina cujo único caminho passa por ele não empurra nada, como com o baú cheio;
- um item com outra saída vai pela outra;
- um baú nesse chunk, ao lado de um tubo que roda, ainda recebe itens;
- um item que já está numa linha com uma saída só entra nele mesmo assim, e espera ali até o chunk rodar.

## Quem se liga a quem

Um lado do tubo está ligado quando o tubo o deixa aberto e o vizinho é uma destas coisas (`C/TubeLib.java:25-85`):

- um inventário, se a classe do tubo combina com a classe 0. Um inventário que distingue faces precisa mostrar ao menos um espaço àquela face;
- uma porta de classe que combina, com a face de frente aberta.

Uma cobertura cheia fecha a face do tubo (`M/TileTube.java:101-111`).

| Classe | Quem é | Combina com |
|---|---|---|
| 0 | tubo sem pintura, todas as máquinas | 0 a 17 |
| 1 a 16 | tubo pintado, uma por cor | 0, a mesma cor, 17 |
| 17 | acelerador (ainda sem bloco) | 0 a 34, todas |
| 18 | tubo magnético sem pintura (ainda sem bloco) | 17 a 34 |
| 19 a 34 | tubo magnético pintado (ainda sem bloco) | 17, 18, a mesma cor |

Um tubo pintado, que não seja magnético, se liga a inventários e máquinas. Dois tubos de cores diferentes nunca se ligam. Dois tubos magnéticos de cores diferentes também não.

## Cor

Uma máquina pode pintar o item. Um item sem cor passa em qualquer tubo, e um tubo sem pintura aceita qualquer item. Fora isso as cores têm de ser iguais.

| Momento | A cor conta? |
|---|---|
| a busca vai atravessar um tubo | sim (`M/TileTube.java:137-139`) |
| uma máquina põe o item num tubo | sim (`M/TileTube.java:121-135`) |
| um tubo passa o item a outro | não (`M/TileTube.java:145-150`) |

Assim um item sem destino, que sai pelo contador, pode entrar num tubo de outra cor.

## Os três tipos

| Tipo | Peso para a busca | Leva sinal de redstone |
|---|---|---|
| pneumático | 0 | não |
| de redstone | 0 | sim |
| de restrição | 1 000 000 | não |

O peso alto faz do tubo de restrição a última escolha, não uma parede: um item passa por ele quando não há outro destino.

A tabela é o `TubeKind`.

## O sinal do tubo de redstone

O tubo de redstone é um fio de liga vermelha que só sai pelo meio, como um fio encapado (`M/TileRedstoneTube.java`). Ele tem força de 0 a 255, que cai de um em um, e se liga pelas mesmas faces por onde passam os itens: só as coberturas que fecham o tubo fecham o sinal.

| Vizinho | O que acontece |
|---|---|
| outro tubo de redstone, fio encapado de liga vermelha | ligados: um dá força ao outro |
| fio deitado numa face | não se liga: ele sai pelas bordas, e o tubo pelo meio |
| alavanca, botão, tocha, bloco de redstone, pistão, ejetor | ligados: o tubo lê o sinal de quem o dá, e dá o seu |
| pó de redstone | ligado, mas o pó não se vira para o tubo. Só recebe sinal de um tubo com força acima de 15 |
| lâmpada, porta e o mais que só recebe sinal | não se liga, e **não recebe nada** |

**A lâmpada ao lado do tubo fica apagada**, mesmo com o tubo aceso, como no original: o tubo só dá sinal aos lados ligados (`M/TileRedstoneTube.java:108-116`), e uma lâmpada não se liga a fio nenhum (`C/RedPowerLib.java:395-437`). O fio de liga vermelha a acende, porque dá sinal também a quem não está ligado. Para acender uma lâmpada com um tubo, ponha entre os dois um fio encapado de liga vermelha.

Um bloco que a 1.2.5 não tinha se liga ao tubo pela mesma regra que já vale para os fios (`WireWorld`).

O tubo não dá sinal forte: nada passa por um bloco sólido. O pneumático e o de restrição não entram na rede de sinais.

## O que é salvo

O original guarda no tubo o contador (`lDir`), a pintura (`pCol`) e os itens. De cada item: a pilha, o lado (`side`), a posição (`pos`, negativa depois do centro), o modo (`mode`), a cor (`col`) e a potência (`pow`) (`M/TileTube.java:244-256`, `C/TubeItem.java`). O tubo de redstone guarda também a força do sinal (`pwr`).

As nossas chaves são outras, no núcleo do bloco:

| Chave | O que é |
|---|---|
| `kind` | o tipo: `pneumatic`, `redstone` ou `restriction`. Um tipo desconhecido vira o pneumático, com os itens |
| `paint` | a pintura: 0 é nenhuma, 1 a 16 é a cor mais 1 |
| `next_exit` | o contador |
| `joined` | os lados ligados, como máscara. É para o cliente desenhar; o servidor olha de novo quando algo muda ao lado |
| `strength` | só no tubo de redstone: a força do sinal, de 0 a 255 |
| `connected` | só no tubo de redstone: onde ele está ligado à rede de sinais, como máscara |
| `items` | os itens, na ordem em que andam |

De cada item: `stack`, `side`, `progress` (0 a 128, dentro da metade em que está), `mode`, `colour`, `power` e `leaving` (já passou do centro).

Isso é o estado inteiro. Um tubo restaurado segue de onde parou, porque a busca não guarda nada.

Tirado o tubo, os itens que estavam nele caem no lugar (`C/TubeFlow.java:91-99`).

## O que o jogador recebe

O tubo manda **todos** os itens que viajam nele (decisão do dono, 2026-12-25); o original mandava os seis primeiros. Vai a mesma coisa que é salva, quando um item entra, chega ao centro ou sai. Entre um envio e outro o cliente move os itens pela mesma regra, e espera no fim de cada metade o que o servidor decidiu.

Medido em 2026-12-25 por `fortyItemsAreAllSent`: um tubo com 40 pilhas diferentes, sem componentes, manda 5 168 bytes; um vazio, 97.

## O que é desenhado

A regra é o `TubeShape`, conferida ao lado do original pelo caso `redpower-tube-draw` de `tools/oracle/run.sh`. O `TubeDraw` só passa as faces ao jogo.

As medidas são em 1/16 de bloco (`M/RenderTube.java:126-238`). A caixa de um lado negativo vai de 0 a 4, e a do lado oposto, de 12 a 16.

| Parte | Quando | Caixa | Faces |
|---|---|---|---|
| Peça inteira | ligado só a dois lados opostos | 4 a 12 nos outros dois eixos, 0 a 16 no da peça | as quatro ao longo dela |
| Centro | qualquer outro caso | 4 a 12 nos três eixos | as dos lados sem braço |
| Braço | um para cada lado ligado, junto com o centro | 4 a 12, por 4 de comprimento | as quatro ao longo dele |

A parede é furada, então cada face é desenhada duas vezes: vista de fora e vista de dentro. A ponta aberta de um braço não tem face. A luz é a do bloco do tubo, sem sombra nos cantos: 0,5 embaixo, 1 em cima, 0,8 em norte e sul, 0,6 em leste e oeste.

O tubo de redstone tem braço também para o lado em que só o sinal se liga, como uma alavanca (`M/RenderRedstoneTube.java:34`).

A folha é a `machine1.png`, 16 por 16 quadros, contados por linha:

| Tipo | Ao longo | Centro | Faixa da pintura ao longo | Faixa no centro |
|---|---|---|---|---|
| pneumático | 64 | 65 | 67 | 66 |
| de redstone, com brilho de 0 a 3 | 68 + brilho | 72 + brilho | 67 | 66 |
| de restrição | 76 | 77 | 79 | 78 |

O brilho é a força do sinal, de 0 a 255, em passos de 85 arredondados para cima. A pintura é uma segunda camada, da cor da tinta, sobre as mesmas caixas. Um tubo que não se liga a nada **não mostra a pintura**, como no original.

O quadro do centro fica virado como o original o deixa. No tubo de redstone, isso lá dependia do que tinha sido desenhado antes; aqui é sempre como no pneumático.

### Os itens que viajam

São desenhados todos (`M/TileTubeRenderer.java:22-67`). O meio do item vai em linha reta da face por onde entrou até o centro, e do centro até a face por onde sai. O original mudava o lugar uma vez por tique; aqui o movimento é contínuo entre os tiques.

Cada um é o item pequeno que fica no chão, parado: o bloco com um quarto do tamanho e 0,025 de bloco abaixo da linha, o item plano com metade do tamanho, na linha e virado para a câmera. Uma pilha de mais de 1, 5 ou 20 mostra 2, 3 ou 4 cópias.

Um bloco que é desenhado plano, como a tocha, a muda e a escada de mão, anda 0,1 de bloco acima da linha. O original só baixava o que tinha número de item, 256 ou mais (`M/TileTubeRenderer.java:45-48`). Por isso não sobe o que na 1.2.5 era um item que coloca um bloco: porta, placa, repetidor, bolo, cana, suporte de poções, caldeirão, pó de redstone, semente. Dos blocos planos dos mods, sobem os que tinham número abaixo de 256 na configuração do pacote: a muda de seringueira, a flor índigo, a tocha de interdição e os dois marcos do BuildCraft.

Um item pintado por uma máquina leva em volta uma marca da cor, com o quadro 3 da folha, numa caixa de 0,26 a 0,74 que anda com ele.

### Na mão e no inventário

Uma peça inteira em pé, fechada em cima e embaixo, e outra igual vista por dentro, 0,01 de bloco menor de cada lado (`M/RenderTube.java:70-94`). O tubo de redstone aparece apagado. O de restrição tem nas pontas o quadro do pneumático, o 65, como no original.

## Custo da busca

O original procura de novo para cada item em cada centro com duas saídas ou mais, sem limite de células nem memória do resultado (`C/TubeLib.java:249-277`). Aqui também não há memória: guardar rotas mudaria a divisão entre os destinos.

Medida em 2026-12-25, com `scripts/gw --fresh test --tests "com.goodoldtimes.redpower.machine.TubeRouterTest" -q --rerun`: 200 buscas de células sorteadas numa rede de 1 000 tubos, 60 junções e 20 baús, num mundo de mentira e com a máquina ocupada por outras tarefas.

| Baús | Tubos atravessados, média | Tubos atravessados, máximo | Tempo médio de uma busca |
|---|---|---|---|
| com espaço | 151 | 413 | 0,29 ms |
| todos cheios | 999 | 999 | 0,70 ms |

**No jogo custa mais**, porque cada célula tem de ser achada no mundo. A mesma rede, montada num chunk que roda, medida em 2026-12-26 por `RedPowerTubeGameTests.searchCostInTheLevel` (o tempo sai no log), em várias execuções com a máquina ocupada:

| Baús | Antes | Agora |
|---|---|---|
| com espaço | 0,46 a 0,83 ms | 0,11 a 0,25 ms |
| todos cheios | 3,4 a 4,0 ms | 0,5 a 0,9 ms |

O que mudou foi olhar cada célula uma vez só por passo (`TubeWorld.look`): antes a mesma célula era achada de novo para cada pergunta, e o inventário era procurado até no ar e nos tubos. Nada é guardado de uma célula para a outra nem de uma busca para a outra. `searchAnswersAsThePlainReading` compara as respostas com a leitura simples, pergunta a pergunta, numa rede sorteada.

Do que resta com os baús cheios, uns dois terços são achar os blocos vizinhos no mundo.

Um tubo é atravessado no máximo uma vez por busca, então o tamanho da rede é o teto (`TubeRouterTest.searchCostIsBounded`). O pior caso é a rede sem destino: a busca passa por ela inteira, e um item sem destino faz duas buscas em cada junção.

## Verificações

A regra foi rodada ao lado do original pelo caso `redpower-tube` de `tools/oracle/run.sh`, com 0 diferenças. Com `--faults`, ele planta 22 regras erradas no `TubeRouter` e pega todas. Outras duas, do `TubeFlow`, são plantadas a cada execução completa.

| O que | Como |
|---|---|
| Lados ligados | todas as células de 60 000 redes sorteadas |
| Lado que a busca escolhe | 24 buscas em cada uma dessas redes, em todos os modos |
| Itens em movimento | 20 000 redes, tique a tique, com vários itens por tubo, tubos em ordem sorteada, baús que enchem e esvaziam, tubos cortados e faces fechadas durante a viagem |
| Cenas com nome | 13 redes pequenas, cada uma em 50 ordens de tubos: destino disputado, recusa, ramos mortos, item sem saída |

A cada tique são comparados o lugar, o lado, a posição, o modo, a cor e a potência de cada item, o contador de cada tubo e o que há em cada inventário e máquina.

Fora desse caso: o enchimento de um baú de hoje e as respostas do mundo do jogo, que são do bloco.

### V2: ao lado de um cano do BuildCraft ou do Logistics Pipes

No original o cano é um inventário, então o tubo se liga a ele. O tamanho desse inventário é o da lógica do cano, 0 para um cano comum (`buildcraft/transport/TileGenericPipe.java:198`), e por isso nada é entregue: o cano nunca é um destino, e um item que chega a ele volta.

Aqui o `ItemStorage` de um cano de itens aceita uma pilha pela face ligada (`ItemPipeBlockEntity.itemStorage`, também o dos canos do Logistics), e os canos de fluido, de energia e estruturais não têm um. Para ficar como no original, o `TubeLevel` não pergunta ao `ItemStorage` deles: todo `GenericPipeBlockEntity`, a classe de que saem os canos dos dois mods, se liga ao tubo e recusa tudo.

O cano, do lado dele, vê o tubo como via: só se liga ao que tem `ItemStorage`, e o tubo não tem.

### V3: fornalha e suporte de poções

O original enchia os espaços que a face mostrava, sem perguntar se o item servia ali (`C/MachineLib.java:58-101`). Hoje quem responde é o `ItemStorage` do jogo, que filtra.

| Bloco | Face | No original | Hoje |
|---|---|---|---|
| fornalha | de cima | entrada, qualquer item | entrada, qualquer item |
| fornalha | de baixo | combustível, qualquer item | combustível, só o que queima |
| fornalha | dos lados | saída, qualquer item | combustível, só o que queima |
| suporte de poções | de cima | ingrediente, qualquer item | ingrediente, só o que é um |
| suporte de poções | de baixo | as 3 garrafas, qualquer item | as 3 garrafas, só garrafas em espaço vazio, e o ingrediente |
| suporte de poções | dos lados | as 3 garrafas, qualquer item | as 3 garrafas, só garrafas em espaço vazio, e o pó de blaze como combustível, que a 1.2.5 não tinha |

O que muda para quem joga: um tubo no lado da fornalha a abastece de carvão, e no original o carvão ia parar na saída. O que não serve em nenhum espaço volta pelo tubo, em vez de entupir a máquina. O tubo não contorna isso: usa as faces do jogo de hoje.

### V4: que coberturas cabem com um tubo

No original o tubo não entra na conta: a cobertura só precisa caber com as outras do bloco (`C/TileCovered.java:39-47`, que chama `checkPlacement` sem fio e sem revestimento). E o tubo entra em qualquer bloco de coberturas.

| Peça | No original | Aqui |
|---|---|---|
| cobertura cheia ou vazada, de 1 a 7 oitavos | cabe | cabe |
| canto e tira | cabem | cabem |
| coluna, que passa pelo meio | cabe, atravessando o tubo | não cabe, nem o tubo entra onde há uma |

A última linha é do hospedeiro: nele uma coluna nunca divide o bloco com um núcleo que ocupa o centro ([contrato do núcleo](redpower-2-hospedeiro.md)).

Só fecham a face do tubo as coberturas cheias de 1, 2 e 4 oitavos. O original testa se o número do tipo é menor que 3 (`M/TileTube.java:101-111`), e as cheias de 3, 5, 6 e 7 oitavos foram numeradas depois das vazadas: um tubo passa por elas.
