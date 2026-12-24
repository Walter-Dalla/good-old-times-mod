# BuildCraft: moldes, plantas e o construtor

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-A-core-3.1.5/` (o modelo da planta, as listas de construção, o robô) e `buildcraft-client-B-builders-3.1.5/` (a mesa do arquiteto e o construtor). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.buildcraft.builders`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `Blueprint` (o modelo: caixa, células, âncora, giro), `BlueprintBuild` (as listas do construtor, nos modos molde e planta) e `BuildRobot` (a fila e o ritmo do robô). O tipo da célula é genérico: a camada pura nunca vê um bloco; a camada do jogo fornece células que levam o estado do bloco, os dados inteiros da entidade de bloco e os requisitos guardados.

Termos: **molde** (template) guarda só "bloco" ou "sem bloco" por célula; **planta** (blueprint) guarda cada bloco.

## Modelo

Um molde ou uma planta é uma **caixa** de células (tamanhos em x, y e z), uma **âncora** dentro dela, um **nome** (opcional, digitado na tela da mesa) e o **tipo** (molde ou planta). Uma célula pode ser "nada": sem bloco no molde, ar na planta.

### Captura

- **Molde**: cada célula da caixa vira "bloco" se o mundo tem ali um bloco que não é ar, e "sem bloco" se tem ar. Com a mesa do arquiteto **energizada por redstone**, as duas marcas se invertem (o ar vira "bloco" e o resto "sem bloco"). Toda célula recebe uma marca.
- **Planta**: cada célula guarda o que o mundo tem ali, o ar incluído.
- **Âncora** = posição da mesa menos o canto mínimo da caixa. Ex.: mesa em (10, 64, 5), caixa a partir de (8, 63, 3): âncora (2, 1, 2).

### Giro à esquerda

Um giro troca os tamanhos x e z; a célula que estava em (x, z) vai para (tamanho z antigo - 1 - z, x); a âncora segue a mesma regra, então a célula sob a âncora continua sob ela. Visto de cima, o conteúdo gira do +x para o +z (no Minecraft atual, isso é a rotação de 90 graus no sentido horário, `Rotation.CLOCKWISE_90`). Cada célula que não é nada recebe também o seu próprio giro (uma direção, um eixo), dado por quem chama.

Ex.: caixa 2 x 1 x 3 com âncora (1, 0, 2); depois de um giro: caixa 3 x 1 x 2, âncora (0, 0, 1); a célula (0, 2) vai para (0, 0), a (1, 0) vai para (2, 1).

### Giros pela direção da mesa e do construtor

A frente da mesa e a do construtor olham para o jogador que os colocou.

| Frente olhando para | Giros na captura (mesa) | Giros antes de construir (construtor) |
|---|---|---|
| oeste (-x) | 0 | 0 |
| norte (-z) | 3 | 1 |
| leste (+x) | 2 | 2 |
| sul (+z) | 1 | 3 |

Os dois são inversos: capturar e construir com a mesma direção somam 4 giros (ou 0) e devolvem o conteúdo, a âncora e o giro de cada célula como estavam. Ou seja, a planta é guardada "como se a mesa olhasse para oeste" e o construtor a recoloca na sua própria direção.

### Caixa numa posição

Com a âncora posta em (x, y, z), a planta cobre de (x - âncora) até (x + tamanho - âncora - 1) em cada eixo. Ex.: caixa 2 x 1 x 3, âncora (1, 0, 2), em (10, 64, 10): de (9, 64, 8) a (10, 64, 10).

### Igualdade

Duas plantas são iguais quando têm o mesmo tipo, os mesmos tamanhos, a mesma âncora e células iguais em todas as posições ("nada" só é igual a "nada"). O nome não conta. A igualdade serve aos testes e a quem compara plantas; a mesa não a usa.

**Comportamento do original, mantido.** A mesa do original tinha um ramo para reusar o número da última captura quando a nova era igual a ela, mas a comparação de lá tinha a verificação de classe invertida e respondia "diferente" para quaisquer duas plantas do mesmo tipo: o ramo nunca rodava. No pack, então, toda captura ganhava um número novo e um nome repetido ganhava o sufixo `_0`, `_1`… A mesa daqui faz o mesmo: toda captura é gravada de novo (ver § A mesa do arquiteto).

## Construção de um molde

O construtor põe a âncora do molde (já girado para a sua direção) na sua própria posição e anda duas listas, cada célula em coordenadas do mundo. Dentro de uma camada a ordem é x, depois z.

| Lista | Ordem das camadas | Quem entra | Maciez esperada |
|---|---|---|---|
| Limpeza | de cima para baixo | toda célula "sem bloco" (ou nada) | macia |
| Montagem | de baixo para cima | toda célula "bloco" | sólida |

"Macio" é o ar e os blocos que o construtor pode cobrir (água, por exemplo); a camada do jogo diz quais são.

**Próxima célula.** A limpeza vem antes, enquanto tiver células; depois a montagem. Na lista da vez, a célula da frente:

- se a maciez do mundo ali **já é** a esperada (limpeza sobre um bloco macio, montagem sobre um bloco sólido), ela sai da lista e a próxima é olhada, na mesma chamada;
- senão, uma célula de limpeza sai da lista e vai para o robô como "limpar";
- uma célula de montagem tira **um** item do primeiro espaço de material do inventário que der um (o espaço do molde não é material; depois vêm os inventários vizinhos) e vai para o robô com esse item. Se nenhum espaço dá item, nada sai e a célula **fica na frente** da lista: o construtor espera material.

Qualquer item serve de material: o robô usa o item sobre o topo do bloco de baixo, como um jogador.

**Fim.** O construtor está pronto quando, depois de uma chamada, as duas listas estão vazias (antes da primeira chamada ele nunca está pronto).

Ex.: molde 2 x 2 x 2 com "bloco" em (0, 0) e (1, 1) de cada camada (x, z), âncora na origem, mundo vazio: a primeira chamada anda a limpeza inteira (tudo ar, nada a limpar) e não entrega nada; as seguintes entregam (0,0,0), (1,0,1), (0,1,0), (1,1,1), um item cada.

## Construção de uma planta

Três listas de construção, mais a de pós-processamento, todas em coordenadas do mundo, x e depois z dentro de cada camada:

| Lista | Ordem das camadas | Quem entra | Modo |
|---|---|---|---|
| Limpeza | de cima para baixo | **toda** célula da planta, ar incluído | limpar se inválida |
| Primária | de baixo para cima | as células de bloco sólido (cubo cheio) | construir |
| Secundária | de baixo para cima | o resto: blocos não sólidos (tocha, porta, líquido...) e as células de ar | construir |
| Pós-processamento | de baixo para cima | toda célula que não é ar | rodada no fim |

**Validade.** Uma célula é válida quando o mundo já tem ali o que ela pede (uma célula de ar é válida sobre ar). Uma célula **ignorada** pela regra do seu bloco (camada de neve, grama baixa, gelo, cabeça de pistão, líquido que não é fonte) conta sempre como feita e não custa nada. Validade, ignorar e requisitos vêm da regra do bloco, na camada do jogo.

**Próxima célula.** A limpeza vem antes, depois a primária, depois a secundária: a secundária só começa quando a primária está vazia. Na lista da vez, as células são tiradas da frente uma a uma, na mesma chamada:

- válida ou ignorada: descartada;
- de limpeza: entregue ao robô se o bloco do mundo **não é macio**; senão descartada (o bloco macio é coberto depois pela construção);
- de construção: entregue se o mundo está no modo criativo (nada é gasto), ou se o inventário paga **todos** os requisitos dela (então eles são gastos); senão ela é posta de lado e a próxima é olhada.

As células postas de lado voltam para o **fim** da lista, na ordem em que saíram. Se nenhuma pode ser paga, a lista inteira é olhada nessa chamada e volta na mesma ordem.

**Ar.** Uma célula de ar entra na secundária e "constrói" esvaziando o bloco do mundo; não precisa de item. Assim um bloco macio que a limpeza pulou (água) sai no fim.

**Fim.** Pronto quando as três listas estão vazias depois de uma chamada.

### Requisitos e pagamento

No código, uma quantidade de um item (o conteúdo de um espaço do inventário ou um requisito) é um `BlueprintBuild.ItemCount`: o número do item, a quantidade, o dano, o dano máximo e o recipiente.

- **Requisitos de uma célula** (regra padrão): o que foi guardado na captura (o que o bloco solta ao ser quebrado); se nada foi guardado, um item do próprio bloco. As regras por categoria mudam isso (ver a lane do jogo).
- **Um item paga um requisito** quando é o mesmo item, a pilha não está vazia e o dano é o mesmo, a não ser que o item tenha durabilidade (aí qualquer dano serve).
- **Pagar com durabilidade**: um item com durabilidade paga o requisito inteiro recebendo o dano pedido, se ainda tem esse tanto; quando chega ao dano máximo, some. Ex.: picareta com dano 10 de 100, requisito de dano 30: fica com 40. Requisito de 61 sobre 40: não paga. Requisito de 60: paga e a picareta some.
- **Pagar com itens**: tira da pilha até o que o requisito pede; o que faltar fica para a próxima pilha.
- **Recipiente**: uma pilha que se esvazia e cujo item tem recipiente vira **um** recipiente vazio (o balde de água vira balde).
- **Conferência**: com cópias das pilhas dos espaços de material, os requisitos são pagos em ordem; as cópias gastas por um requisito não servem para o próximo. Se algum fica sem pagar, a célula não sai.
- **Pagamento**: igual, mas nas pilhas de verdade. Como no original, o pagamento olha **todos** os espaços, inclusive o do molde ou planta do construtor, que a conferência não conta (sem efeito prático: um requisito nunca é um item de planta).

### Itens que faltam

A tela do construtor lista os itens que a construção ainda pede, recalculados depois de cada chamada: os requisitos das células que restam nas listas primária e secundária, somados por item e dano. Um item com durabilidade aparece uma vez, como um item sem dano. Ordem: maior quantidade primeiro, depois o número do item maior, depois o dano maior. Uma célula ignorada que ainda está na lista conta, como no original. Ex.: duas pedras, uma tocha e duas picaretas com danos diferentes: 2 pedras, 1 picareta, 1 tocha.

### Pós-processamento

Quando a planta termina, o robô roda, para cada célula da lista de pós-processamento (em ordem), o pós-processamento da regra do seu bloco (a regra padrão não faz nada; o cano de madeira e o de ferro o usam, ver § Regras dos blocos do BuildCraft).

## O robô

O construtor não põe blocos direto: entrega cada célula a um **robô**, que tem uma fila de ações.

**Ações.**

| Ação | Quando | O que faz no mundo |
|---|---|---|
| Limpar | célula de limpeza | esvazia a célula, **se** ela ainda não é válida na hora (alguém pode já tê-la acertado) |
| Usar item | célula de molde com o item tirado do inventário | esvazia a célula e usa o item sobre o topo do bloco de baixo, como um jogador |
| Construir | célula de planta | constrói a célula pela regra do seu bloco (uma célula de ar esvazia o mundo ali) |
| Fim da planta | o construtor terminou uma planta | roda o pós-processamento dela |

O que cada ação faz no mundo é da camada do jogo; a fila e o ritmo são regras puras.

**Fila.** O construtor só entrega uma nova célula enquanto a fila tem **menos de 20** ações (e uma chamada que não entrega nada não acrescenta nada). O robô está "pronto" quando a fila está vazia.

**Ritmo.** Em todo tique em que a fila não está vazia, a espera anda: se está em 0, passa a valer `20 - tamanho da fila + 2`; senão, desce 1. Depois, se a espera está em 0, a ação da frente é feita e sai da fila. O fim da planta não espera: é feito assim que chega à frente, e deixa a espera carregada para a próxima ação.

Passos contados a partir das instruções do original (jshell), com a fila parada:

| Fila no começo | Tiques em que as ações saem |
|---|---|
| 1 ação | 22 (a espera carrega 21 no tique 1) |
| 3 ações | 20, 41, 63 |
| 20 ações (cheia), sem reposição | 3, 7, 12, ... (a espera cresce de 1 a cada ação) |
| 1 ação e o fim da planta | ação no 21, fim no 22; a espera fica em 21 |

É o mesmo ritmo do robô da moldura da pedreira (`docs/modpack/buildcraft-pedreira.md`).

### Desenho (para a lane do renderizador)

No original o robô é uma entidade; aqui ele é desenhado a partir do estado sincronizado do construtor (sem entidade, como a pedreira). O que o jogador vê:

- O robô começa no centro da caixa da construção (célula central, mais meio bloco). Quando chega (a menos de 0,1 bloco em cada eixo) ao destino, escolhe ao acaso um novo destino entre as 27 células em volta do destino atual (ele incluso) que estão dentro da caixa alargada de 1 bloco para cada lado e são macias (ar, água...). Se nenhuma serve, fica parado.
- Ele é um cubo de meio bloco com a folha original (`robot.png`), igual no construtor e na pedreira. Segue a luz do lugar em que está (escurece à noite e em caverna), com o mesmo brilho nas seis faces.
- Ele anda em linha reta para o destino a 1/50 de bloco por tique, vezes (1 + a força média do feixe).
- A força do feixe recebe a cada tique `tamanho da fila / 20 x 4`: o robô anda mais rápido e o feixe é mais forte com a fila cheia.
- O feixe vai do robô ao centro da célula da ação da frente; sem ação na fila, ou com o fim da planta na frente, fica escondido.
- A textura do feixe corre ao longo dele, como a do laser de montagem e a do robô da pedreira. As linhas do caminho ficam paradas, como no original. **Diferença** (2026-12-23): a textura avança por tempo, um passo a cada 3 tiques; no original o passo era a cada 10 quadros desenhados, e a velocidade dependia da taxa de quadros.
- Quando o construtor passa para outra caixa (planta ao longo de um caminho), o destino vira o centro da nova caixa.

## Regras por bloco

Código: `com.goodoldtimes.buildcraft.BlueprintCell` (a célula de uma planta) e `BlueprintBlockRules` (a regra de cada bloco), na camada do jogo. Uma célula guarda o **estado do bloco**, os **dados inteiros da entidade de bloco** (sem posição nem id; ou nenhum, se o bloco não tem entidade) e os **requisitos guardados** na captura. Ar vira "nada". Ao carregar, um bloco cujo id não existe mais vira ar, e a célula vira "nada".

### Regra padrão

Vale para todo bloco sem regra própria (decisão do dono 1: o original fazia o mesmo).

- **Captura**: o estado, os dados da entidade de bloco e o que o bloco solta ao ser quebrado (sem ferramenta), guardado como requisito.
- **Válida** onde o mundo tem o mesmo bloco (o estado pode diferir).
- **Construção**: põe o estado e carrega os dados guardados na entidade de bloco nova, na posição nova. Um baú, barril ou outro recipiente sem regra própria é construído **com o conteúdo** que tinha na captura: o construtor duplica o conteúdo (aceito pelo dono).
- **Giro à esquerda**: o giro do estado do bloco com `Rotation.CLOCKWISE_90` (um giro do original leva o norte ao leste; conferido com uma fornalha no gametest `oneLeftTurnTurnsAFurnaceFromNorthToEast`). **Diferença**: no original, um bloco sem regra própria não girava; hoje o estado de todo bloco gira. O luminador do IC2, que tinha regra própria mas também não girava, gira hoje do mesmo jeito (`buildcraft-ic2.md`). Diferença mantida por decisão do dono (2026-12-23): no original uma planta girada podia sair torta.
- **Requisitos**: os guardados; se nenhum, um item do próprio bloco; um bloco sem item não custa nada.

Outros mods registram a regra de um bloco com `BlueprintBlockRules.register(bloco, regra)`, ou de uma família com `registerFamily`; a regra própria vence a da família.

### Regras dos blocos do Minecraft

As categorias do BuildCraft 3.1.5, levadas aos blocos de hoje pelo que a regra faz. No 1.2.5 um bloco tinha vários "metas"; hoje cada estado tem um bloco só, então a regra vale para os blocos nomeados. Onde um bloco de 1.2.5 virou uma família (toda porta, toda cama, toda placa, toda escada), a regra vale para a família pela classe do bloco. O que não muda o comportamento em relação à regra padrão não aparece.

| Regra | Blocos | O que faz |
|---|---|---|
| Ignorado | camada de neve, grama baixa, samambaia, gelo, cabeça de pistão, pistão em movimento | nunca é construído, vale sempre como feito, não custa nada, não gira |
| Terra | terra, bloco de grama, terra arada | custa 1 terra, constrói terra, vale sobre qualquer um dos três |
| Líquido | água (custa balde de água), lava (balde de lava) | só a fonte é construída (como fonte) e custa o balde; outro nível é ignorado e não custa nada; uma fonte só vale sobre uma fonte do mesmo bloco |
| Custo fixo | pedra (pedra), fio de redstone (redstone), bolo (bolo), trigo (sementes de trigo), caule de abóbora, preso ou não (sementes de abóbora), caule de melancia, preso ou não (sementes de melancia), pedra luminosa (pedra luminosa) | custa o item entre parênteses, seja o que for que o bloco solte |
| Porta | toda porta (`DoorBlock`) | a metade de baixo põe as duas metades e custa 1 porta; a de cima é ignorada |
| Cama | toda cama (`AbstractBedBlock`) | o pé põe o pé e a cabeceira à frente dele e custa 1 cama; a cabeceira é ignorada |
| Placa | toda placa (`SignBlock`: em pé, na parede, pendurada) | custa a placa; o texto vem com os dados da entidade de bloco |
| Recipiente esvaziado | fornalha, baú, baú com armadilha (no lugar do "baú trancado" de 1.2.5), ejetor | construído pela regra padrão e depois esvaziado; custa o item do bloco |
| Recipiente esvaziado | suporte de poções | idem, mas custa o que foi guardado (como a regra padrão) |
| Pistão | pistão, pistão grudento | construído recolhido, sem dados; custa o item do bloco |
| Custo do item | trilho, trilho elétrico, trilho detector, painel de vidro, tocha (de pé e na parede), tocha de redstone (de pé e na parede), escada de mão, trepadeira, alçapão de carvalho, portão de carvalho, alavanca, botão de pedra, repetidor, abóbora de halloween e toda escada (`StairBlock`) | custa o item do bloco (o painel de vidro, a trepadeira e a escada de mão não soltam nada sem ferramenta); o giro do estado faz o que as regras de giro do original faziam |

**Diferenças.** A grama baixa de 1.2.5 incluía a samambaia (mesmo bloco, outro meta): as duas são ignoradas. O caule preso (hoje outro bloco) segue a regra do caule. A placa pendurada não existia; entrou na família das placas. Os trilhos não giravam no original (a regra deles não mexia na direção); hoje giram com o estado, diferença mantida por decisão do dono (2026-12-23) pelo mesmo motivo da regra padrão. A laje dupla de pedra (custo fixo de 2 lajes no original) é hoje uma laje com tipo duplo, e a regra padrão já cobra as 2 lajes que ela solta.

### Regras dos blocos do BuildCraft

Código: `com.goodoldtimes.buildcraft.BuildCraftBlueprintRules`, registrado junto com as regras do Minecraft. Lidas de `BptBlockEngine`, `BptBlockPipe` (com `BptItemPipeWodden`, `BptItemPipeIron` e `BptItemPipeDiamond`), `BptBlockAutoWorkbench`, `BptBlockFrame`, `BptBlockRefinery` e `BptBlockTank` do 3.1.5. Onde o bloco de hoje guarda no estado o que o original guardava na entidade de bloco (a direção do motor, da refinaria; o alvo do cano de madeira e de ferro), o giro vem do estado; a tabela diz, bloco a bloco, como ficou.

| Bloco | O que a planta guarda | Giro | Custo |
|---|---|---|---|
| Motor (os três, família `EngineBlock`) | só o estado: a direção; nem combustível (nem o do espaço do motor a vapor), calor ou energia | a direção (`FACING`, no estado) gira | o motor |
| Cano (toda a família `GenericPipeBlock`) | o estado, os fios, o portão com seus gatilhos, parâmetros e ações; no cano de diamante, o filtro. Nunca o que viaja dentro dele, os líquidos nem a energia | os braços e o alvo do cano de madeira e de ferro (`TARGET`, no estado; o bloco não gira o estado sozinho, a regra gira); no cano de diamante, as linhas do filtro dos quatro lados trocam de lado (baixo e cima ficam) | o cano, cada fio e o portão; o filtro não custa nada |
| Mesa de trabalho automática | o conteúdo da grade (os dados inteiros, que são só a grade) | nenhum (não tem direção) | a mesa e cada pilha da grade, com que ela é construída |
| Armação | o estado | — | nada |
| Refinaria | a direção (no estado) e os dois filtros de líquido; não os líquidos nem a energia | a direção (`FACING`, no estado) gira | a refinaria |
| Tanque | só o estado; o líquido não vem | — | o tanque |

Os blocos desta execução, lidos do registro do `BuildCraftBuilders` e do `BuildCraftSilicon` do 3.1.5 e de `BptBlockFiller`:

| Bloco | Regra | Giro | Custo |
|---|---|---|---|
| Mesa do arquiteto, construtor | recipiente esvaziado: a regra padrão, depois todo espaço vazio | a direção (`FACING`, no estado) gira | o item do bloco |
| Biblioteca de plantas, mesa de montagem | recipiente esvaziado | — | o guardado (como a regra padrão) |
| Marco, marco de caminho | regra padrão (são blocos de parede) | a direção (`FACING`, no estado) gira | o item do bloco |
| Laser | regra padrão | a direção (`FACING`, no estado) gira | o item do bloco |
| Preenchedor | guarda a caixa, como distância ao preenchedor, e a grade do padrão (os 9 primeiros espaços); nem os materiais, nem o modo, nem a energia. Construído parado, com a caixa recolocada em volta do lugar novo e a grade preenchida | a caixa gira em volta do preenchedor | o preenchedor e cada pilha da grade |

Conferido no gametest `fillerIsRebuiltWithItsPatternGrid`: o preenchedor volta com a grade, sem materiais e com a caixa girada; o laser vira de norte para leste; a biblioteca volta vazia. **Diferença**: o original guardava a caixa em relação ao canto da planta e a girava em volta dela; aqui a distância é ao próprio preenchedor, que gira junto, e o resultado é o mesmo.

**Pós-processamento do cano.** Quando a planta termina, o cano de madeira e o de ferro recebem de volta o alvo guardado, sem avisar os vizinhos (como o original): enquanto o baú ao lado ainda não existia, o cano pode ter escolhido outro lado. Conferido no gametest `enginePipeAndTankAreRebuiltTurned`: o cano de madeira volta a puxar do baú que ficou a leste depois do giro, e não do baú ao sul.

**Motor.** O motor, ao ser posto, procura um receptor de MJ e vira para ele; a construção põe a direção guardada por cima, como o original fazia ao gravar a orientação depois de pôr o bloco.

## Onde as plantas ficam

Código: `com.goodoldtimes.buildcraft.BlueprintStore`. No original, cada molde ou planta era um arquivo numa pasta comum do jogo, com um índice geral numerado e uma lista por jogador. Aqui (decisão do dono 2) ficam **no save do mundo**, nos dados guardados do overworld (`good-old-times:blueprints`).

- **Numeração**: moldes e plantas dividem uma numeração só, a partir de 1; cada nova gravação recebe o número seguinte ao último já dado (um número nunca é reusado). Toda captura da mesa é gravada de novo, mesmo igual a uma anterior, como no pack (ver § Igualdade).
- **Nome único**: o nome digitado; sem nome, "unnamed". Se o nome já existe na loja, recebe o primeiro sufixo livre de `_0`, `_1`… Ex.: "casa", "casa" e "casa" viram "casa", "casa_0" e "casa_1". **Diferença**: no original a dica do item mostrava o nome digitado (ou "#número" sem nome) e o sufixo só valia para o arquivo; aqui o item e a biblioteca mostram o nome único.
- **Tamanho máximo**: 64 células em cada eixo; maior que isso, a gravação é recusada e, ao carregar o mundo, a entrada é descartada.
- **Biblioteca de cada jogador**: mostrada em ordem de nome. Na primeira vez que a lista de um jogador é pedida, ela nasce com **todos** os números já gravados na loja, como a lista do original ao ser criada; depois disso, só o bloco da biblioteca põe números nela; gravar uma planta não a põe em lista nenhuma. Uma lista esvaziada continua salva (vazia), para não renascer cheia. Não se guarda autor (o original não guardava).
- **Forma salva**: por entrada, o número, o tipo, os tamanhos, a âncora, o nome e as células em ordem x, y, z: no molde, 1 para "bloco" e 0 para "sem bloco"; na planta, o índice numa paleta das células diferentes, ou -1 para nada.
- **Dado velho ao carregar**: um requisito guardado cujo item não existe mais é descartado (a célula fica com os outros requisitos, ou cobra o item do bloco); uma entrada ou lista de biblioteca que não se lê é descartada; uma célula da paleta que não se lê vira nada. O resto da loja carrega e o próximo salvamento o mantém.

## Os itens

Código: `com.goodoldtimes.buildcraft.BlueprintItem`, registrado como `template` (molde) e `blueprint` (planta). Pilha de 1, como no original. Um item **em branco** não tem o componente `good-old-times:blueprint`; um item **escrito** leva o número da sua entrada na loja e o nome dela (no original o número ia no dano do item). A dica do item mostra o nome. Na aba do modo criativo, os dois itens em branco.

## A mesa do arquiteto

Código: `com.goodoldtimes.buildcraft.ArchitectBlock`, `ArchitectBlockEntity` e `ArchitectMenu`, registrados como `architect_table` (bloco, item, entidade de bloco e menu). Metal, resistência 0,5. Colocada, a frente olha para o jogador; um clique com a chave inglesa gira a mesa um quarto para a esquerda (oeste vira sul, sul vira leste...), qualquer outro clique abre a tela.

- **Caixa**: no primeiro tique, a mesa pega a caixa do primeiro vizinho que oferece uma área (x+1, x-1, z+1, z-1, y+1, y-1: os marcos) e tira esse vizinho do mundo (os marcos caem como itens). Sem vizinho, fica sem caixa e não trabalha. A caixa fica guardada na mesa.
- **Dois espaços**, de um item cada: o 0 recebe o molde ou a planta em branco, o 1 devolve o item escrito.
- **Trabalho**: com caixa, um item em branco no espaço 0 e o espaço 1 vazio, a mesa conta 200 tiques e captura. Tirar o item em branco do espaço 0 zera a contagem; ocupar o espaço 1 durante a contagem não a para, mas a captura espera o espaço 1 esvaziar. Um item já escrito no espaço 0 não começa trabalho.
- **Captura**: molde pela regra de § Captura (invertido com a mesa energizada); planta com cada bloco pela regra do bloco (§ Regras por bloco). A captura leva o nome digitado, a âncora na mesa e os giros pela frente da mesa (§ Giros), e é **sempre gravada de novo** na loja do mundo (§ Igualdade). O item escrito, com o número e o nome único, vai para o espaço 1 e o espaço 0 esvazia. Nenhum jogador entra nisso: a planta só entra na lista de um jogador pela biblioteca.
- **Caixa grande demais** (mais de 64 em algum eixo): a loja recusa, o item em branco fica no espaço 0 e a mesa para.
- **Nome**: a tela manda o texto inteiro do campo a cada mudança (pacote `good-old-times:blueprint_name`, do cliente para o servidor), que só vale para quem está com a tela de uma mesa aberta. O servidor tira os caracteres de controle e o sinal de formatação do jogo (§), apara os espaços das pontas e corta em 88 caracteres (o original limitava o campo a 88 pixels de largura, e nenhum nome de 88 pixels tem mais de 88 letras). Vazio fica vazio e a loja dá o nome "unnamed". **Diferença**: o original só aceitava letras, dígitos e espaço no campo; aqui o servidor aceita qualquer caractere visível.
- **Salvo**: o último número gravado (`lastTemplateId`, guardado como no original, sem uso), a contagem, se está trabalhando, a caixa, os itens e o nome. O cliente recebe a caixa e o nome pela atualização do bloco e a contagem pelo menu.
- Quebrada, a mesa solta os itens.

## A biblioteca de plantas

Código: `com.goodoldtimes.buildcraft.BlueprintLibraryBlock`, `BlueprintLibraryBlockEntity` e `BlueprintLibraryMenu`, registrados como `blueprint_library` (bloco, item, entidade de bloco e menu). Madeira, resistência 0,7. Quem coloca a biblioteca é o **dono**; trancada, só o dono abre a tela; destrancada, qualquer um. Quem abre a tela é o **usuário**: é a lista dele que a tela mostra e que a biblioteca preenche (sem ninguém ter aberto desde que o bloco carregou, vale o dono).

- **Quatro espaços**: 0 (entrada), 1 (guardado), 2 (em branco), 3 (saída).
- **Entrada**: um molde ou uma planta posta no espaço 0 conta 100 tiques; então, com o espaço 1 livre, passa para ele, e o número escrito no item entra na lista do usuário (um item em branco só passa, sem mexer na lista).
- **Saída**: um molde ou uma planta posta no espaço 2 conta 100 tiques; então, com o espaço 3 livre, sai no espaço 3 um item do mesmo tipo escrito com a entrada selecionada, ou em branco sem seleção. O item do espaço 2 é consumido (mesmo um já escrito, como no original). **Diferença**: a entrada selecionada precisa ser do tipo do item (molde num molde, planta numa planta); senão o item sai em branco. O original escrevia qualquer entrada em qualquer item e o construtor depois falhava nele.
- **Lista**: a do usuário (§ Onde as plantas ficam), em páginas de 12 nomes. Botões da tela, pelo clique de botão do menu: página anterior, próxima página (não passa da última; o original mostrava uma página vazia depois da última e voltava ao começo), selecionar uma linha, apagar a selecionada da lista do jogador (a entrada continua na loja) e trancar/destrancar. A seleção é da biblioteca, não do jogador, como no original.
- **Como a página chega ao cliente**: o servidor manda a página mostrada num pacote próprio (`good-old-times:blueprint_library_page`, do servidor para o cliente: o menu, o índice da primeira linha, o tamanho da lista, a seleção e até 12 linhas com número, nome e tipo) sempre que ela muda. As duas contagens e a tranca vão como dados do menu.
- **Salvo**: os itens, o dono e a tranca, como no original. A seleção, as contagens e o usuário não são salvos; ao carregar, um item já posto no espaço 0 ou 2 recomeça a contagem (no original ficava parado até alguém mexer no espaço).
- Quebrada, a biblioteca some com os itens dos quatro espaços, como no original (o bloco não tinha gancho de remoção).

## O construtor

Código: `com.goodoldtimes.buildcraft.BuilderBlock`, `BuilderBlockEntity`, `BuilderInventory` e `BuilderMenu`, registrados como `builder` (bloco, item, entidade de bloco e menu). Metal, resistência 0,7. Colocado, a frente olha para o jogador; a chave inglesa gira um quarto para a esquerda, como a mesa; qualquer outro clique abre a tela. O trabalho é o de § Construção de um molde, § Construção de uma planta e § O robô; o construtor é o mundo em que eles rodam.

- **28 espaços**: o 0 recebe o molde ou a planta escrita; 1 a 27 são materiais. Canos e funis só alcançam os materiais.
- **Energia**: estoque de 25 MJ (recebe de 25 a 25, ativa com 25), perde 1 MJ a cada 100 tiques. Em todo tique com 25 MJ guardados o estoque chama o trabalho (a espera de 10 tiques que o código do construtor pede não vale, porque o sistema de energia do modpack, `PneumaticPowerFramework` em `buildcraft.cfg`, a zera), que gasta os 25 MJ e, se o construtor não está pronto e a fila do robô tem vaga, entrega ao robô a próxima célula da construção. Os canos de energia só são chamados enquanto há construção (ou caminho) e o construtor não está pronto.
- **Espaço 0**: pôr um item nele zera o "pronto" e monta a construção do item, com a âncora no construtor e girada pela frente dele (§ Giros). Um item em branco, um número que a loja não tem ou um tipo que não bate com o item (um molde gravado lido por um item de planta) deixam o construtor parado e pronto. Sem molde nem planta no espaço 0, a construção, o robô e a caixa são largados.
- **Materiais**: os espaços do próprio construtor (o 0 não conta), depois o inventário de cada vizinho, na ordem baixo, cima, norte, sul, oeste, leste, como uma fila única de espaços. Um baú conta junto com o baú grudado nele. Um vizinho que é outro construtor não dá o seu espaço 0. Um vizinho num chunk não carregado fica de fora.
- **Ações do robô**: limpar esvazia a célula sem soltar nada (como no original); usar item esvazia a célula e um jogador falso usa o item tirado sobre o topo do bloco de baixo (se o bloco de baixo também é substituível, sobre a própria célula, para o bloco cair nela como no 1.2.5); construir segue a regra do bloco (§ Regras por bloco); nenhuma regra deste mod tem pós-processamento.
- **Criativo**: o mundo é criativo quando o modo de jogo padrão do servidor é o criativo; aí a planta não gasta material. O mundo dos gametests é criativo; os testes que pagam material dizem ao construtor que não é (`setCreativeOverride`, nunca salvo).
- **Portão**: ativo enquanto não está pronto; não aceita ações.
- **Salvo**: os itens, a caixa, o "pronto", o MJ, o caminho e os itens que o robô leva (`robotItems`, ausente sem nenhum). As listas e a fila do robô não são salvas: ao carregar, a construção recomeça do início, e as células já certas são puladas pela regra. **Diferença** (decisões do dono: de 2026-12-22, a construção recomeça ao carregar; de 2026-12-23, um defeito que perde coisas é corrigido): o "pronto" só é salvo depois que o robô esvazia a fila; o original o salvava assim que a última célula entrava nela, e a construção carregada ficava incompleta.
- **Itens com o robô**: um item tirado para uma célula fica com o robô até a célula ser feita, no molde (o item a usar) e na planta (os requisitos pagos). **Diferença** (decisão do dono de 2026-12-22): na 1.2.5 esses itens sumiam quando o mundo fechava ou o chunk descarregava; aqui são salvos e, no primeiro tique depois de carregar, voltam aos espaços de material do construtor, e o que não couber cai no chão ali. Eles não dependem de mais nada salvo (nem da célula, nem da fila), então não ficam desatualizados: a construção refaz a conta do que falta e os gasta de novo. Um pagamento que não tira um item inteiro não volta: a durabilidade gasta, e o líquido de um balde (o balde vazio já ficou no espaço).
- **Quebrado**: solta os 28 espaços e, junto, os itens que o robô leva (**diferença**: no original eles sumiam). Tirar o molde ou a planta do espaço 0 no meio da construção larga o robô com o que ele leva, como no original.
- **Cliente**: recebe a caixa, o "pronto", a célula em que o robô trabalha, o tamanho da fila, os itens que faltam e o caminho. O robô e o feixe não são entidades: são desenhados a partir disso (§ Desenho).

### Construção ao longo de um caminho

- **Pegar o caminho**: no primeiro tique, o construtor olha os 27 blocos do cubo 3 x 3 x 3 em volta dele (x, depois y, depois z) atrás de um marco de caminho. Achando um, pega o caminho dele (§ Marco de caminho, em `buildcraft-marcos.md`), tira todos os marcos desse caminho do mundo e os solta como itens. Como no original, só o laço de dentro para no marco achado: outro marco mais adiante no cubo trocaria o caminho. O primeiro ponto do caminho passa a ser o próprio construtor. Um caminho de um ponto só não é caminho (no original ele travava o construtor). Posições em chunk não carregado ficam de fora, e a busca de área dos vizinhos (`AreaProvider.nearby`) também não carrega chunk.
- **Andar um trecho**: de um ponto ao seguinte, em passos de um décimo de bloco na direção do próximo ponto, com a distância andada guardada em ponto flutuante simples e arredondada, como no original. **Diferença**: o original guardava a posição do mundo em ponto flutuante; longe do centro do mundo o passo de um décimo se perdia no arredondamento e o construtor travava num laço sem fim. Aqui a distância é contada a partir do começo do trecho, e um passo que não move nada encerra o trecho. Em cada posição arredondada o molde ou a planta é posto (âncora ali) se a sua caixa não encosta na caixa da última cópia posta; senão o passo segue. O trecho acaba quando um passo afasta do próximo ponto. O trecho seguinte começa no ponto de chegada e lembra a última caixa.
- **Giro das cópias**: pela direção principal do trecho: nenhum para +x, um para +z, dois para -x, três para -z (o eixo x só vence com passo estritamente maior que o do z).
- **Fim**: depois do último trecho, o construtor está pronto. Ex.: construtor em x = 1, marco em x = 6 na mesma linha, molde de uma célula: as cópias caem em x = 1, 2, 3, 4, 5 e 6 (passos contados no jshell, iguais em coordenadas grandes).
- **Salvo**: o caminho; a caminhada não: ao carregar, recomeça do primeiro ponto, e as cópias já feitas são puladas célula a célula.
