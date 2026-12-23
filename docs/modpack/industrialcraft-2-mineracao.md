# IndustrialCraft 2: mineração

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`. Os scanners e o valor de cada minério estão em `docs/modpack/industrialcraft-2-ferramentas.md` § Scanners.

Código: pacote `com.goodoldtimes.ic2.device`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `MinerRule` faz o tick do minerador e pergunta ao mundo por `MinerSite`; `PumpRule` faz o tick da bomba e pergunta ao mundo por `PumpRule.Site`. O lado do mundo (blocos, entidades de bloco, telas) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo).

## Minerador

Máquina elétrica: guarda até **1000 EU**, entrada máxima **32 EU** por pacote (acima disso explode, como as outras máquinas). O compartimento de carga é de nível 1: o cristal lapotron não entra (configuração do modpack, `enableMinerLapotron=false`).

Quatro compartimentos: **carga** (bateria), **scanner**, **cano** (canos de mineração, ou um bloco para repor ao recolher) e **broca** (furadeira ou furadeira de diamante).

Estado guardado: energia, alvo (x, y, z, ou nenhum; o original marcava "sem alvo" com y = -1, o que aqui não serve porque o mundo desce abaixo de 0), contador de mineração (negativo = travado) e o nome do bloco em que travou.

Tela: o nome do bloco no alto, o rótulo do inventário, os quatro compartimentos (broca à esquerda, cano no meio, scanner à direita, carga embaixo do cano) e o medidor de energia entre o cano e a carga, que enche de baixo para cima (energia ÷ 1000; vazio com energia zero ou negativa). O nome do bloco em que o minerador travou é guardado, mas a tela não o mostra: a 1.95b também nunca o mostrava.

Bloco: máquina com frente virada para o jogador ao ser colocada; minerado com picareta cai como uma máquina básica (a chave inglesa salva o próprio minerador). Receita: circuito eletrônico, máquina básica, circuito eletrônico em cima e um cano de mineração no meio de cada uma das duas linhas de baixo. Som: o de operação do minerador toca em laço enquanto o bloco aparece ativo, e o da bomba do mesmo jeito.

Funis: por baixo entram no compartimento de carga, por cima no de cano, pela face anti-horária à frente vista de cima no de broca (oeste para um minerador virado para o norte; à direita de quem olha a frente, como na 1.95b), e pelas outras três no de scanner.

### O cano

O minerador desce uma coluna de canos de mineração logo abaixo dele. A peça mais baixa é a **ponta**; as de cima são **canos**. "A ponta" (a altura dela) é a do último cano ou ponta contínuo abaixo do minerador; sem cano, é a altura do próprio minerador.

Pôr a ponta na altura *h* (quando *h* não é a altura do minerador): toda posição entre o minerador e *h* que não for cano vira cano, e a posição *h* vira ponta.

Os blocos (`MiningPipeBlock`):

- **Cano de mineração** (`ic2_mining_pipe`): uma haste vertical fina, de 0,375 a 0,625 na largura e na profundidade, a altura toda (a forma de colisão e de seleção é a mesma). Dureza 6, resistência a explosão 10 na escala da 1.2.5 (6 na de hoje), metal, cai como ele mesmo quando minerado com qualquer picareta.
- **Ponta** (`ic2_mining_pipe_tip`): um bloco inteiro, com a mesma dureza e resistência; não tem item nem aparece no criativo, e minerada cai como um cano de mineração.
- **Só o minerador põe os dois.** O item do cano não é colocado pela mão do jogador (a 1.95b recusava a colocação de ambos); ele vai no compartimento de cano do minerador e nas receitas. A recusa fica no item, não no bloco: um cano que o minerador pôs não cai quando um vizinho muda.
- **Receita**: 8 canos com lingote de ferro refinado nas duas colunas das pontas, nas três linhas, e uma torneira de seiva no meio da linha de baixo.
- **Receita da bomba**: célula vazia, circuito eletrônico, célula vazia em cima; célula vazia, máquina básica, célula vazia no meio; cano de mineração, torneira de seiva, cano de mineração embaixo.

### Um tick

1. **Trabalhando** quando a energia passa de 100, há canos no compartimento de cano, há uma furadeira ou furadeira de diamante no compartimento de broca e o minerador não está travado. Trabalhando, gasta **1 EU** (e carrega o scanner e a broca, ver "Com scanner").
2. Puxa energia do compartimento de carga até encher.
3. Se estava trabalhando no início do tick, **minera** (abaixo).
4. Se não estava e o compartimento de broca está **vazio**: com pelo menos 2 EU e cano abaixo do minerador, **recolhe**: o alvo some, o contador sobe 1 e gasta **2 EU**; a cada **20** ticks recolhe uma peça. Sem isso, um minerador travado destrava (contador 0).
5. O bloco aparece ativo quando está trabalhando no fim do tick.

### Minerar

- **Sem alvo**: escolhe um (ver "Escolha do alvo") e o tick acaba.
- **Alvo fora de alcance**: o caminho do alvo até a coluna do cano, na camada do alvo, anda um bloco por vez pelo eixo de maior distância (empate: o eixo z). Cada posição do caminho, menos o próprio alvo e a coluna, tem de ser ar, água, lava, cano ou ponta. Se não for, o alvo dá um passo em direção à coluna pela mesma regra e o tick acaba.
- **Alvo que a broca pode minerar** (ver "O que a broca minera"): o contador sobe **1** e gasta **1 EU**; com a furadeira de diamante, sobe mais **3** e gasta mais **14 EU**. Quando o contador chega a **200**, volta a 0 e o bloco é minerado. Um bloco leva **200 ticks** com a furadeira e **50** com a de diamante.
- **Alvo que a broca não pode minerar**: se for água ou lava (parada ou correndo) e houver qualquer bomba encostada no minerador, espera. Senão, **trava**: contador -1 e guarda o nome do bloco.

Diferença conhecida da 1.95b: no caminho do alvo até a coluna, o original também deixava passar por outro minerador. Aqui ele conta como bloco sólido e o alvo dá o passo em direção à coluna. Motivo: o mundo informa o tipo de cada bloco em categorias (ar, cano, ponta, fluido, minerável ou não), e um minerador cabe em "minerável" ou "não minerável" conforme a broca; uma categoria a mais só para esse caso (um segundo minerador enterrado na camada do alvo) não valeu a complexidade.

### O bloco minerado

1. A broca gasta a sua carga: **50 EU** a furadeira, **80 EU** a de diamante.
2. Água ou lava correndo não é tirada. Fonte de água ou de lava: a primeira bomba pronta encostada no minerador fica com ela. Outro bloco: o que ele solta vai para os inventários encostados no minerador e, o que não couber, cai no chão.
3. Se algo foi tirado: gasta **2 EU × a profundidade** (altura do minerador menos a do alvo).
4. Alvo na coluna do cano: um cano do compartimento entra no lugar e gasta mais **10 EU**.
5. A ponta vai para a altura do alvo e o alvo some.

Peculiaridade da 1.95b, mantida: nenhum desses gastos olha a energia que sobra. O minerador só confere a energia no começo do tick (mais de 100), e um bloco fundo (2 EU por bloco de profundidade: centenas de EU num poço que desce da superfície a -64) pode deixar a energia **negativa**. Com energia negativa ele para até a rede ou a bateria trazerem a energia de volta acima de 100.

### Escolha do alvo

Sem scanner (ou sem cano abaixo do minerador): o bloco logo abaixo da ponta.

### Com scanner

- **Varredura de camada.** Com cano abaixo do minerador e um scanner no compartimento, cada escolha de alvo cobra do scanner uma varredura: o scanner de densidade paga **50 EU** e varre um raio de **2** (5 × 5), o de valor paga **250 EU** e varre um raio de **4** (9 × 9). Sem carga para pagar, nada é varrido.
- **A camada** é a da ponta, centrada na coluna do cano, percorrida com x crescente e, dentro de cada x, z crescente. O primeiro bloco que serve vira o alvo: um minério (valor de scanner acima de 0, ver `industrialcraft-2-ferramentas.md` § Scanners) que a broca pode minerar, ou uma fonte de lava quando há qualquer bomba encostada no minerador. Nenhum: o bloco logo abaixo da ponta.
- **Carga.** Trabalhando, logo depois de gastar o 1 EU do tick, o minerador carrega o scanner (como fonte de nível 2) e depois a broca (nível 1) com a própria energia, cada um até o seu limite de transferência e o espaço que tem.

### O que a broca minera

Ar sim. Cano e ponta não. Água e lava só com uma bomba pronta encostada no minerador. Bloco inquebrável não. Bloco que não exige ferramenta sim; teia sim. O resto, o que a broca do compartimento colhe (a checagem de ferramenta certa do jogo).

### Recolher

Tira a peça da ponta (o que ela solta vai para os inventários encostados ou cai). Se o compartimento de cano tem um bloco que não é cano, um dele vai para aquele lugar. A ponta sobe uma altura (sem nada quando chega ao minerador).

## Bomba

Máquina elétrica: guarda até **200 EU**, entrada máxima **32 EU**. Dois compartimentos: **recipiente** (balde ou célula vazia) e **carga**.

Estado guardado: energia e carga da bomba (0 a 200). Pronta = carga 200.

### Um tick

1. Com energia e sem estar pronta: gasta **1 EU** e a carga sobe 1. A primeira bombeada leva **200 ticks** e **200 EU**.
2. Puxa energia do compartimento de carga até encher.
3. Pronta: tenta bombear.
4. Com energia, o bloco aparece ativo enquanto carrega e apagado quando pronta; sem energia, fica como estava.

### Pode colher

Pronta e com um recipiente: balde ou célula vazia no próprio compartimento, ou um balde vazio num baú encostado na bomba. É o que o minerador pergunta antes de entregar água ou lava.

### Bombear

Só quando pode colher. Fonte de água ou de lava logo abaixo: a fonte some e vira o líquido (abaixo). Outra fonte de fluido com um balde no compartimento: o balde do jogo a recolhe, o balde cheio sai (inventários encostados, ou cai) e a carga volta a 0 (decisão desta execução; no 1.2.5 era o balde especial do Forge, que dava o óleo do BuildCraft). Água correndo, lava correndo ou nada embaixo: nada.

### O líquido

Na ordem:

1. Lava: oferece **3000** ao gerador geotérmico encostado (em cima, embaixo, depois os lados); entregue se mais de 20 foram aceitos (sobra menos de 2980).
2. Balde no compartimento: vira balde de água ou de lava e sai (inventários encostados, ou cai).
3. Célula vazia no compartimento: uma célula da pilha vira célula de água ou de lava e sai.
4. Senão, um balde vazio de um baú encostado vira balde cheio ali mesmo.

Qualquer bombeada zera a carga. O minerador usa a mesma regra para a água e a lava que tira.

O original tinha também um chafariz que nunca era chamado: não recriado.
