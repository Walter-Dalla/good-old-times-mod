# RedPower 2: portas lógicas

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `L/` = `RedPowerLogic-2.0pr5b2/eloraam/logic/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

São 25 portas num só bloco (`redpower_gate`), com um item cada. O que cada uma faz é Java puro em `com.goodoldtimes.redpower.logic`. `GateMachine` junta a regra, o tique marcado e as entradas; `GateCore` a hospeda no mundo. Os fios estão em `redpower-2-fios.md`.

## Peça de face

A porta é uma placa de 2/16 deitada numa face do bloco. A base é `FacePartCore`, a mesma das peças sem fio (`wireless-redstone.md`).

- **Uma por bloco.** Ela só divide o bloco com uma cobertura fina (1/8, cheia) na face oposta, posta depois. Não entra num bloco que já tem coberturas.
- **Pôr** (`FacePlace`): vai sempre na frente do bloco clicado. Pede um cubo inteiro e opaco ou uma cobertura cheia. Laje, escada, terra arada, pistão e andaime recusam (`L/ItemLogic.java:49-125`).
- **Ficar** pede menos: tudo o que segura um fio segura a porta (`WireSupport.holds`). Sem apoio, ela cai como item.
- **Frente.** Aponta para onde o jogador olha. Numa parede, quem olha reto para ela põe a frente para cima; olhando 45 graus ou mais para baixo, a frente fica para baixo.
- **Quebra** com dureza 0,1.
- **Luz** 9, menos o sensor de luz, que não emite.

### Lados

Os quatro lados são da peça, não da bússola: direita (D), trás (T), esquerda (E) e frente (F), em `FaceFrame`.

- **Entrada** (`FacePartCore.input`). Ao lado de um fio ou de outra peça, vale só o que chega àquele lugar. Ao lado de outro bloco, vale o sinal dele; se é sólido, vale também o sinal forte que ele recebe dos outros cinco lados. Pó ao lado conta com qualquer nível, aponte ou não para a porta. O que veio de um chunk que não está carregado fica como estava até ele chegar, e então a porta lê de novo (`redpower-2-fios.md`).
- **Saída.** Um lado aceso dá 15, fraco e forte, e 255 ao fio do RedPower. Quando a saída muda, as 63 posições a até 3 passos são avisadas.
- O pó só se vira para uma porta no chão. Portas não contornam cantos.

### Girar e configurar

De pé, a chave de fenda gira a placa, em quatro posições. Para isso o jogador mira a placa. Agachado, ela troca a configuração, na placa ou na cobertura fina. O clique da mão age em três casos: troca o alternador, avança o atraso da repetidora e abre a tela de quem tem uma (`GateCore.use`).

## As 25 portas

"Conf." é o número de configurações da chave de fenda. O atraso é em tiques.

| Porta | Entradas | Saídas | Regra | Conf. | Atraso |
|---|---|---|---|---|---|
| NOR | D T E | F | acende sem nenhuma entrada acesa | 7: desligam nada, D, T, E, TE, DE ou DT | 2 |
| OR | D T E | F | acende com alguma | as mesmas 7 | 2 |
| NAND | D T E | F | acende se falta alguma | as mesmas 7 | 2 |
| AND | D T E | F | acende com todas | as mesmas 7 | 2 |
| XNOR | D E | F | acende com as duas iguais | — | 2 |
| XOR | D E | F | acende com as duas diferentes | — | 2 |
| NOT | T | D E F | acende com T apagado | 7: desligam as saídas nenhuma, D, F, E, FE, DE ou DF | 2 |
| Buffer | T | D E F | copia T | 4: desligam nenhuma, D, E ou DE | 2 |
| Multiplexador | D T E | F | T apagado copia D; aceso copia E | 2: trocam D e E | 2 |
| Trava transparente | T E | F D | T aceso copia E; apagado, segura | 2: trocam D e E | 2 |
| Sensor de luz | a luz do bloco | F | acende com luz acima de 0, 4, 8 ou 12 | 4: os limites | ver abaixo |
| Trava RS | D E | conforme o modo | ver abaixo | 4 modos | 2 |
| Formador de pulso | T | F | T sobe: F acende na hora, por 2. Só rearma quando T apaga | — | 0 |
| Trava alternadora | D E | F ou T | uma entrada sobe sozinha: troca o lado aceso. As duas juntas não trocam. O clique troca na hora | — | 2 |
| Repetidora | T | F | copia T depois do atraso | — | 2, 4, 6, 8, 16, 32, 64, 128 ou 256, pelo clique |
| Sincronizador | D T E | F | depois que D e E subiram, em qualquer ordem, F acende por 2. T limpa e bloqueia | — | 2 |
| Aleatorizador | T | D E F | T sobe: sorteia as três saídas, e de novo a cada 4 enquanto T segue aceso. Sem T, fica o último sorteio | — | 2 |
| Temporizador | D T E | D E F | pulso de 2 a cada intervalo; qualquer entrada o segura e zera | — | intervalo |
| Sequenciador | nenhuma | um lado por vez | anda um lado a cada intervalo, pela hora do dia | 2: os sentidos | intervalo |
| Célula de estado | D T | E, depois F | T dispara; 2 tiques depois E acende pelo intervalo, e então F por 2. D ou T acesos seguram a conta no zero | 2: trocam D e E | 2 e o intervalo |
| Contador | D E | T F | D soma, E subtrai. T aceso em 0, F aceso no máximo | 2: trocam D e E | 2 |
| Célula nula | duas linhas que se cruzam | as mesmas | não junta as linhas | — | — |
| Célula inversora | T-F | D-E | alimenta D-E quando T-F está apagada | — | 2 |
| Célula não inversora | T-F | D-E | alimenta D-E quando T-F está acesa | — | 2 |
| Transceptor de barramento | D E, cabos em T e F | cabos em T e F | ver abaixo | 2: trocam D e E | 2 |

Onde está cada regra: `GateKind` lista as portas; `GateTable`, as onze de tabela; `EdgeRules`, as que respondem à subida de uma entrada; `LatchRule`, a trava RS; `ClockRules`, as de ponteiro; `CounterRule`, o contador; `ArrayRule` e `BusRule`, as matrizes e o transceptor.

A repetidora não vê o que muda durante a espera; só olha de novo no fim dela.

**Tique marcado.** Cada porta guarda um só. Um pedido mais cedo vence um mais tarde, e nenhum passa de 1200 tiques.

### Sensor de luz

Olha a luz do próprio bloco a cada 8 tiques, já descontados a noite e o tempo. Liga-se a fio nos quatro lados, embora só acenda a frente. Uma cobertura que não é de vidro o cega.

**Diferença:** ao anoitecer e ao amanhecer, o céu de hoje escurece por outra curva. A leitura fica no máximo um nível distante da de 1.2.5, por até cerca de 18 tiques. De dia, na noite fechada, na chuva e na tempestade é igual.

### Trava RS

`LatchRule`. D e E escolhem um lado, e a trava fica nele. Soltas juntas, há sorteio.

| Modo | D acesa deixa | E acesa deixa |
|---|---|---|
| 0 | D e T | E e F |
| 1 | D e F | E e T |
| 2 | T | F |
| 3 | F | T |

Os modos 0 e 1 acendem também a própria entrada escolhida, e a trava lê de volta o fio que acende. Os modos 2 e 3 não. Com as duas entradas acesas até o fim da troca, tudo apaga; nos modos 0 e 1 a trava olha as entradas a cada 4 tiques, até uma soltar. A trava nasce no modo 0, com D e T acesos.

Manias mantidas:

- Durante os 2 tiques da troca, nos modos 0 e 1, só a entrada vencedora fica acesa. Frente e trás ficam apagadas.
- **A trava que morre.** Com as duas entradas acesas, passar pelos modos 0, 2, 3 e de volta a 0 a deixa apagada para sempre, mesmo soltando as entradas. O estado de "apagada" sobrevive à troca de modo e não sobra tique marcado (`L/TileLogicSimple.java:92-98`).

### Sincronizador que trava

Se D e E sobem as duas durante o pulso de 2 tiques, a porta para de responder até receber sinal em T. É do original e foi mantido por decisão do dono (2026-12-22).

### Contador

Começa em 0, com máximo 10, soma 1 e subtração 1. Manias mantidas:

- baixar o máximo não corrige o número: ele fica acima até a próxima subida de uma entrada;
- a saída que muda por causa da tela não avisa ninguém: o vizinho a vê no próximo aviso que receber.

### Matrizes e transceptor

As três células de matriz fazem parte da rede de fios. Cada uma leva duas linhas que se cruzam sem se tocar, T-F embaixo e D-E por cima, cada uma com a sua força. A alimentada recebe 255, então o fio ao lado dela fica com 254. O fio de cima fica alto: a caixa da célula vai a 12/16 no chão e nas paredes norte e oeste, e a 0,85 nas outras três faces, como no original.

O transceptor junta dois cabos, de 16 canais, em T e F. D aceso deixa passar de T para F; E aceso, de F para T. Com os dois acesos, cada lado copia o outro e um sinal se mantém sozinho, como no original.

**Diferença:** o original faz a conta dos fios por uma fila única do jogo inteiro. Um transceptor deixa cabos nela. Se nenhum outro fio muda no jogo inteiro, eles ainda estão lá no tique seguinte, e o original deixa de marcar um tique que marcaria. Aqui não há fila comum: um transceptor sozinho age como o do original quando há outros fios em movimento.

## Relógio

Em 1.2.5 havia um só relógio, que saltava quando os jogadores dormiam. Os tiques marcados venciam ao acordar. Hoje o tempo de jogo não salta. `RedPowerClock` junta os dois: é o tempo de jogo mais tudo o que o dia andou além dos tiques.

- Vale para todo tique marcado: temporizador, célula de estado e repetidora de 256 vencem ao acordar.
- Adiantar o dia por comando também é um salto. Atrasá-lo não muda nada. Um dia que corre mais rápido por regra do jogo também não: as portas mantêm o passo.
- A soma dos saltos é salva em `good-old-times:redpower_clock`.
- O **sequenciador** segue a hora do dia (hora + 6000, dividida pelo intervalo). Com intervalo de 6000 ele acompanha o sol. Com o ciclo do dia parado, ele para.

O **temporizador** conta desde o tempo 0 do mundo, então bate assim que é posto. Num mundo mais novo que o intervalo, espera até completá-lo. É assim no original. O intervalo inicial é de 40 tiques, e o mínimo na tela é 4.

**Diferença:** o sequenciador conta em inteiros. O original usa números quebrados e perde tiques em mundos antigos.

## Telas

`GateScreen` abre no clique, com `GatePayloads` levando os valores e `GateSettings` com os limites.

| Tela | Portas | Botões | Quando vale |
|---|---|---|---|
| Intervalo | temporizador, sequenciador, célula de estado | −10s, −1s, −50ms, +50ms, +1s, +10s | ao fechar |
| Contador | contador (máximo, soma, subtração) | −25, −5, −1, +1, +5, +25, uma fileira por valor | a cada clique |

O jogo não pausa. Agachado, a tela do contador não abre; a do temporizador abre. A do contador fecha se a porta some ou fica longe.

**Diferença:** o servidor confere o alcance, o jogador e os mínimos (4 tiques, contador 1). O original aceitava qualquer número.

## Desenho

- **Placa.** `GateIndex` diz a folha e o desenho de cada estado: `logic1`, `logic2` e `sensor`, em `textures/block/redpower/`.
- **Peças** (`GateParts`): tochas, chips, ponteiros, alavanca e sensor, com o lugar de cada um.
- `GateGeometry` monta as faces e `GateDraw` as põe no chunk. O ponteiro que anda (temporizador, sequenciador, célula de estado) é girado a cada quadro por `GatePointerRenderer`. O do contador só muda com o número.
- `GateItemModel` desenha o item, com as tochas e o ponteiro que o item do original mostra.
- Uma tocha acesa, sorteada, solta pó vermelho (`GateBlock.animateTick`).

**Os dois modelos 3D.** As células de matriz e o transceptor são os únicos que o original desenha de um modelo (`arraycells.obj` e `busxcvr.obj`). Os dois são reaproveitados, por decisão do dono (2026-12-25). `tools/extract/redpower-gate-models.py` os converte para `assets/good-old-times/redpower/gate_models.json`.

Manias mantidas:

- o aleatorizador troca os traços da esquerda e da frente;
- a buffer com D e E desligados mostra por 2 tiques o desenho de outra configuração;
- no teto, as pontas de uma fileira de células de matriz aparecem trocadas: a ponta é desenhada onde a fileira continua.

**Diferença:** o pó de quebra é o da pedra da placa.

## Som

Nenhum. O original tinha um clique em travas e temporizadores, e o pacote o desliga (`redpower.cfg:145`). Sem som por decisão do dono (2026-12-22).

## Receitas

### Peças

| Id | Nome | Receita |
|---|---|---|
| `stone_wafer` | Pastilha de Pedra | pedra lisa na fornalha: 2 |
| `stone_wire` | Fio de Pedra | redstone sobre pastilha |
| `stone_anode` | Ânodo de Pedra | 4 redstones em T invertido sobre 3 pastilhas: 3 |
| `stone_cathode` | Cátodo de Pedra | tocha de redstone sobre pastilha |
| `stone_pointer` | Ponteiro de Pedra | pedra, tocha de redstone e pastilha, em coluna |
| `stone_redwire` | Fio Vermelho de Pedra | fio de liga vermelha sobre pastilha |
| `plate_assembly` | Conjunto de Placas | lingote de liga vermelha no centro, gravetos dos lados, cátodo embaixo, pastilhas em cima e nos cantos de baixo |
| `silicon_chip` | Chip de Silício | pastilha dopada vermelha sobre 3 pastilhas de pedra: 3 |
| `tainted_silicon_chip` | Chip de Silício Contaminado | chip e pó de glowstone |
| `stone_bundle` | Feixe de Pedra | cabo agrupado sobre pastilha |

**Diferença** (decisão do dono, 2026-12-22): no original, a pastilha saía da pedra comum. Hoje a pedra assada dá pedra lisa, que o alto-forno usa. Então é a pedra lisa que dá as 2 pastilhas, com uma fornada a mais.

### Portas

Cada grade dá uma porta. As letras: `P` pastilha de pedra, `f` fio de pedra, `a` ânodo, `c` cátodo, `x` ponteiro, `s` chip, `t` chip contaminado, `v` fio vermelho de pedra, `k` conjunto de placas, `m` feixe, `r` pastilha dopada vermelha, `b` pastilha dopada azul, `l` alavanca.

| Porta | Fileiras, de cima para baixo |
|---|---|
| Temporizador | `PfP` `fxf` `aca` |
| Sequenciador | `PcP` `cxc` `PcP` |
| Célula de Estado | `Pac` `fsx` `PfP` |
| Trava RS | `ffa` `cPc` `aff` |
| Porta NOR | `PaP` `fcf` `PfP` |
| Porta OR | `PcP` `fcf` `PfP` |
| Porta NAND | `aaa` `ccc` `PfP` |
| Porta AND | `aca` `ccc` `PfP` |
| Porta XNOR | `aca` `cac` `fcf` |
| Porta XOR | `afa` `cac` `fcf` |
| Formador de Pulso | `aca` `cac` `ffP` |
| Trava Alternadora | `PcP` `flf` `PcP` |
| Porta NOT | `PaP` `aca` `PfP` |
| Porta Buffer | `aca` `fcf` `PfP` |
| Multiplexador | `aca` `cPc` `acf` |
| Porta Repetidora | `Pcf` `Paf` `Pfc` |
| Sincronizador | `fcf` `sas` `fff` |
| Aleatorizador | `PtP` `fff` `tft` |
| Trava Transparente | `acf` `ccc` `cfP` |
| Sensor de Luz | `PfP` `PbP` `PPP` |
| Célula Nula | `PvP` `vvv` `PvP` |
| Célula Inversora | `PvP` `vkv` `PvP` |
| Célula Não Inversora | `PvP` `vkv` `Pvc` |
| Contador | `PfP` `cxc` `PfP` |
| Transceptor de Barramento | `mmm` `rPr` `mmm` |

As tabelas de origem são `tools/tables/redpower-logic-parts.json` e `tools/tables/redpower-logic.json`.

## O que não foi copiado

`TileConverter` e as suas 16 filhas (`TileAnd`, `TileOr` e as outras) só trocam portas de mundos antigos pelas novas. Não há mundo antigo aqui.

## Como é conferido

| Caso de `tools/oracle/run.sh` | O que compara com o original |
|---|---|
| `redpower-gate-table` | as onze portas de tabela, em todos os estados |
| `redpower-gates` | as portas com memória, sozinhas, e as 25 entre fios, depois de cada acontecimento e de cada tique |
| `redpower-gate-draw` | as faces, os desenhos, a luz e os ponteiros |

`redpower-gates` separa 600 mundos sorteados em que o resultado difere do original. Neles, o próprio original depende da posição. Em 581, ele faz tudo como o nosso quando o mesmo conjunto é girado ou movido. Nos outros 19, ele dá cada passo do nosso em algum lugar, mas não todos no mesmo. Os 600 estão fixados: um a mais ou a menos acusa erro.

No jogo: `RedPowerGateGameTests`, `RedPowerGateClockGameTests` e `RedPowerGateNetGameTests`.
