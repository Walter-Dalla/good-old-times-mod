# BuildCraft: fios e portões

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/` (o módulo de transporte, onde ficam fios e portões) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com os gatilhos e ações de uso geral). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código das regras: pacote `com.goodoldtimes.buildcraft.gate`, em Java puro (sem classe do jogo), testado sem abrir o jogo. Os canos em si estão em `buildcraft-canos.md`.

## Tipos de portão

Um cano pode receber um portão. O tipo do portão decide quantos pares gatilho + ação ele tem, como junta os gatilhos de uma mesma ação e que fios ele enxerga. A ordem abaixo é a do original e vale como nível: um tipo "alcança" outro quando vem depois dele na lista.

| Tipo (`GateKind`) | Pares | Junta por | Fios liberados | Parâmetro |
|---|---|---|---|---|
| `NONE` (sem portão) | 0 | - | nenhum | - |
| `SINGLE` (portão simples) | 1 | OU | nenhum | não |
| `AND_2` (ferro, E) | 2 | E | vermelho | não |
| `OR_2` (ferro, OU) | 2 | OU | vermelho | não |
| `AND_3` (ouro, E) | 4 | E | vermelho, azul | sim |
| `OR_3` (ouro, OU) | 4 | OU | vermelho, azul | sim |
| `AND_4` (diamante, E) | 8 | E | os quatro | sim |
| `OR_4` (diamante, OU) | 8 | OU | os quatro | sim |

- Os fios liberados seguem o nível: o vermelho a partir de `AND_2`, o azul a partir de `AND_3`, o verde e o amarelo a partir de `AND_4`. Um portão `OR_2` também enxerga o vermelho, porque vem depois de `AND_2`.
- "Parâmetro": só a tela dos portões de ouro e de diamante tem, ao lado de cada gatilho, a casa onde o jogador põe um item (o item procurado por "contém", por exemplo). Nos outros a casa não existe e o gatilho roda sem item.
- O cano guarda sempre 8 casas de gatilho, 8 de parâmetro e 8 de ação (`GateKind.MAX_SLOTS`), qualquer que seja o tipo.

Código: `GateKind` (`slots()`, `and()`, `parameterSlots()`, `unlocks(WireColor)`).

## Cores de fio

Quatro cores, nesta ordem: vermelho, azul, verde, amarelo (`WireColor`). A cor dá nome aos gatilhos e ações de sinal (`red_signal_active`, `red_signal`…).

## Gatilhos e ações

O portão salva cada casa pelo id do gatilho ou da ação, em texto. Os ids abaixo são permanentes (mudar um apaga a configuração dos portões nos mundos salvos). A ordem é a da numeração do original e é a ordem do registro.

Gatilhos (28):

| Id | Tem parâmetro | Lê |
|---|---|---|
| `redstone_active`, `redstone_inactive` | não | sinal de redstone no cano |
| `machine_active`, `machine_inactive` | não | se a máquina vizinha está trabalhando |
| `inventory_empty` | não | inventário vizinho vazio |
| `inventory_contains` | sim | inventário vizinho tem o item do parâmetro (sem item: tem qualquer coisa) |
| `inventory_space` | sim | inventário vizinho tem lugar para o item do parâmetro (sem item: tem lugar) |
| `inventory_full` | não | inventário vizinho cheio |
| `liquid_empty`, `liquid_contains`, `liquid_space`, `liquid_full` | não, sim, sim, não | o mesmo para o tanque vizinho; o parâmetro é um recipiente com o líquido |
| `pipe_empty` | não | o próprio cano está vazio |
| `pipe_items`, `pipe_liquids` | sim | o próprio cano leva itens / líquido (o parâmetro restringe a um item / líquido) |
| `pipe_energy` | não | o próprio cano leva MJ |
| `red_signal_active` … `yellow_signal_inactive` (8) | não | o fio da cor tem / não tem sinal |
| `engine_blue`, `engine_green`, `engine_yellow`, `engine_red` | não | a etapa de calor do motor vizinho |

Ações (8): `redstone` (o cano emite redstone), `red_signal`, `blue_signal`, `green_signal`, `yellow_signal` (o cano transmite no fio da cor), `on`, `off`, `loop` (comandos para uma máquina vizinha que aceite ações).

Os dois registros (`Statements.TRIGGERS`, `Statements.ACTIONS`) são abertos: outra parte do mod acrescenta os seus depois destes (os do IndustrialCraft 2, com prefixo `ic2_`). Registrar duas vezes o mesmo id é erro. Um id salvo que não está no registro carrega como casa vazia.

Código: `Statements` (os registros, os 36 itens fixos e as listas `BUILDCRAFT_TRIGGERS` e `BUILDCRAFT_ACTIONS`); `GateMachine` (o que uma máquina expõe aos portões: se está trabalhando, se aceita ações e o que faz com elas; por padrão não aceita).

## Sinal nos fios

Cada cano guarda, por cor, uma força de sinal de 0 a 255. Só conta a cor cujo fio o cano tem; um cano sem aquele fio não guarda nem passa sinal daquela cor, e interrompe a linha.

- Um cano cujo portão transmite numa cor fica com força 255 nela.
- Um cano com força acima de 1 passa a sua força menos 1 a cada vizinho que tem o mesmo fio e cujo fio se junta ao dele (quem decide a junção é a entidade do cano: canos ligados, ou um dos dois sendo de estrutura). Três canos em linha, o primeiro transmitindo: 255, 254, 253.
- Um cano só aceita uma força nova se ela não for 0 e não for menor que a que já tem; quando aceita, marca-se para olhar de novo no próximo tick.
- Um cano que não transmite olha os vizinhos ligados pelo fio e aceita a força de cada um menos 1. Se nenhum lhe dá força suficiente, cai para 0 e marca todos os canos vizinhos para olharem de novo no próximo tick. Assim, quando a transmissão para, a linha se apaga um cano por tick.
- Um cano recalcula as quatro cores quando carrega, quando um vizinho muda e quando o portão liga ou desliga uma transmissão; a cada tick, recalcula se foi marcado.
- Dois canos vizinhos que transmitem se marcam um ao outro a cada tick sem fim (cada um repassa ao outro a mesma força); é o comportamento do original e não muda as forças.
- A força não é salva: ao carregar o mundo ela se refaz a partir dos canos que transmitem.

Código: `WireSignal` (um por cano; os vizinhos e os fios vêm de `WireSignal.Host`, que a entidade do cano implementa).

## O que o portão decide

A cada 10 ticks o cano com portão percorre as casas em ordem. Uma casa com gatilho e ação contribui com o valor do gatilho para a sua ação; uma casa sem um dos dois é ignorada. A primeira casa de uma ação dá o valor como está; as seguintes da mesma ação se juntam ao valor acumulado por E nos portões E e por OU nos demais (o portão simples inclusive). Quando a junção já está decidida (OU já verdadeiro, E já falso), o gatilho da casa nem é lido.

O resultado:

- ação `redstone` verdadeira: o cano emite redstone;
- ação de sinal verdadeira: o cano transmite naquela cor (ver "Sinal nos fios");
- as demais ações verdadeiras vão para as máquinas vizinhas, na ordem do registro (no original, a ordem dos números: `on`, depois `off`, depois `loop`; numa máquina que recebe as três, vale a última).

Um cano sem portão não decide nada e não emite nada.

## O que a tela do portão oferece

Ações, nesta ordem: a ação de sinal de cada fio que o cano tem e que o portão libera (vermelho, azul, verde, amarelo); `redstone`, sempre; `on`, `off` e `loop` quando uma máquina vizinha aceita ações.

Gatilhos do próprio cano, nesta ordem: o par ativo/inativo de cada fio que o cano tem e que o portão libera; `pipe_empty` mais o gatilho do que o cano leva (`pipe_items`, `pipe_liquids` ou `pipe_energy`; nada para o cano de estrutura); por fim o par `redstone_active`/`redstone_inactive`. Os gatilhos dos blocos vizinhos (inventário, tanque, máquina, motor) vêm depois e são decididos pela entidade de cada vizinho.

No original o par de redstone vinha dos vizinhos: de um cano vizinho que tivesse portão ou de um bloco vizinho que emite redstone. Aqui o portão do próprio cano já oferece o par (o gatilho sempre leu a redstone que chega ao próprio cano); um bloco vizinho que emite redstone continua oferecendo o mesmo par pela regra dos vizinhos, sem repetir.

Código: `GateLogic` (`resolve`, `PERIOD`, `offeredActions`, `pipeTriggers`); o valor de cada gatilho vem de quem chama (`GateLogic.TriggerValue`, com a casa, para achar o parâmetro).

## Como cada gatilho é lido

Há dois tipos de gatilho, como no original. O **gatilho do cano** lê o próprio cano do portão. O **gatilho de vizinho** lê os blocos em volta: vale quando vale para qualquer um dos seis vizinhos que não seja um cano (um cano vizinho nunca conta). Um gatilho sem leitura registrada nunca é verdadeiro.

Gatilhos do cano:

- `redstone_active` / `redstone_inactive`: chega / não chega redstone ao cano, de qualquer lado;
- os oito de sinal: a força do fio da cor no cano é maior que 0 / é 0;
- `pipe_empty`: no cano de itens, nenhum item viajando; no de líquido, nenhuma das seis seções das faces mostra líquido (a média dos últimos ticks, a mesma que o desenho usa; o centro não conta); no de energia, nenhuma face mostra energia (o mesmo valor que o desenho usa); no de estrutura, nunca;
- `pipe_items`: há item viajando; com parâmetro, um deles é do mesmo item (o item basta, sem olhar componentes);
- `pipe_liquids`: alguma seção de face mostra líquido; com parâmetro que contém líquido (um balde cheio, por exemplo), esse líquido; um parâmetro que não contém líquido aceita qualquer um, como no original;
- `pipe_energy`: alguma face mostra energia.

Um gatilho de conteúdo lido num cano de outro transporte é falso.

Quem oferece: o próprio cano dá os seus gatilhos e ações (ver "O que a tela do portão oferece"); os vizinhos dão os seus por provedores que cada parte do mod registra (`GateStatements.registerNeighbourProvider`), consultados para cada vizinho que não é cano, na ordem das direções, sem repetir. A tela lista os do cano primeiro e os dos vizinhos depois.

Código: `GateStatements` (as leituras, os provedores, as listas oferecidas); `PipeGate.triggerValue` pergunta a ele.

## Gatilhos dos vizinhos

O provedor padrão (o do original, que valia para qualquer bloco) olha cada vizinho pela face que encosta no cano e oferece, nesta ordem:

- os quatro de inventário, quando o vizinho tem armazenamento de itens nessa face com pelo menos uma casa;
- os quatro de líquido, quando tem armazenamento de líquido nessa face com pelo menos um tanque;
- o par de máquina (`machine_active`/`machine_inactive`), quando o vizinho é uma máquina que o portão vê;
- o par de redstone, quando o bloco é uma fonte de sinal (alavanca, botão, tocha, bloco de redstone).

Inventário, sobre as casas vistas dessa face (o original olhava o inventário inteiro; aqui vale o que a face mostra, como os canos):

- "tem itens": alguma casa tem algo; com parâmetro, alguma casa tem o item do parâmetro (o item basta);
- "tem lugar": alguma casa está vazia; com parâmetro, também conta uma casa com o item do parâmetro abaixo da pilha cheia (uma pilha incompleta de outro item não conta);
- `inventory_empty` é "não tem itens"; `inventory_full` é "não tem lugar" (sem parâmetro: nenhuma casa vazia, mesmo que as pilhas não estejam cheias, como no original);
- sem casa nenhuma, os quatro são falsos.

Líquido, sobre os tanques vistos dessa face; o parâmetro é um recipiente, e o líquido dele é o procurado (recipiente vazio ou sem líquido: qualquer líquido):

- `liquid_empty`: nenhum tanque tem líquido;
- `liquid_contains`: algum tanque tem o líquido procurado;
- `liquid_space`: algum tanque está vazio, ou tem o líquido procurado abaixo da capacidade;
- `liquid_full`: todos os tanques estão na capacidade;
- sem tanque, os quatro são falsos.

O par de redstone oferecido por um vizinho é o mesmo gatilho do cano (lê a redstone que chega ao cano); a tela não o repete.

Máquinas que o portão vê, e quando cada uma está "trabalhando":

- pedreira: enquanto constrói a moldura e enquanto ainda acha bloco para cavar. No original a mesma marca ("cavando") era ligada já na fase da moldura e só desligava quando não restava alvo; a moldura conta;
- poço de mineração: até encontrar o que o faz parar (rocha-mãe, lava, fundo do mundo); não volta a ser ativo;
- bomba: sempre;
- refinaria: quando uma receita casou no último tique (com o líquido de entrada, mesmo sem MJ);
- preenchedor (e qualquer outra máquina que exponha `GateMachine`): a regra dela.

Ações `on`, `off`, `loop`: oferecidas quando um vizinho aceita ações (no original, só o preenchedor). Cada vez que o portão resolve uma delas como verdadeira, ela vai para todas as máquinas vizinhas; a que não aceita ações ignora.

Motores: um motor vizinho troca a lista padrão pela sua, como no original: os quatro gatilhos de calor (`engine_blue`, `engine_green`, `engine_yellow`, `engine_red`, cada um verdadeiro quando o estágio do motor é dessa cor; no estágio de explosão nenhum vale), mais os quatro de líquido no motor a combustão ou os quatro de inventário no motor a vapor; o motor de redstone só tem os de calor. Os tanques do motor a combustão (combustível, depois arrefecimento, com a capacidade de cada um) são lidos direto do motor, de qualquer lado: a face dele só recebe líquido e não deixa ver o que tem dentro.

Código: `GateNeighbourStatements` (registrado em `BuildCraftGates.register`).

## Gatilhos e ações do próprio cano

Além dos gatilhos e ações que todo cano tem (ver "O que a tela do portão oferece"), um tipo de cano pode ter os seus. É o caso dos canos do Logistics Pipes, que na 1.2.5 punham no portão um gatilho do cano fornecedor e uma ação que desliga o cano.

- **Oferta.** Um provedor do cano (`GateStatements.registerPipeProvider`) recebe o cano do portão e responde quais gatilhos e ações aquele cano tem a mais. Eles entram na lista depois dos do próprio cano e antes dos vizinhos, cada um uma vez só, e a tela os aceita como os outros. Um cano sem portão não oferece nada. O mesmo provedor registrado duas vezes conta uma.
- **Leitura.** O gatilho é um gatilho do cano: a sua leitura é registrada como a dos outros (`GateStatements.registerPipeTrigger`).
- **Efeito.** A cada decisão do portão (a cada 10 ticks) o cano recebe a lista de todas as ações que valeram, na ordem do registro, inclusive `redstone` e as de sinal, que o portão já aplica sozinho; a lista vem vazia quando nenhuma valeu. Se o cano deixa de ter portão, recebe uma última lista vazia, na decisão seguinte, para desfazer o que a ação fazia. As máquinas vizinhas continuam recebendo as ações como antes.

Exemplo: um cano desligado pela ação do seu portão fica desligado enquanto ela estiver na lista recebida; quando o gatilho deixa de valer, a lista seguinte vem sem a ação e o cano volta a trabalhar, até 10 ticks depois.

Código: `GateStatements.PipeProvider`, `GenericPipeBlockEntity.gateActions` (o que o cano faz com as ações; por padrão, nada), chamado por `PipeGate`.

## A tela do portão: escolhas

O clique que abre o portão abre o menu `good-old-times:buildcraft_gate`, com o nome do portão como título. O menu não tem casa própria de inventário, só as do jogador (inventário em 8,123 e barra em 8,181, como no painel original); shift-clique não move nada.

Os dois lados calculam o que o portão oferece a partir do mundo na posição do cano (gatilhos do cano, depois dos vizinhos; ações do cano, depois dos vizinhos). Cada escolha é um botão do menu, um número que diz o tipo de casa (gatilho, ação, parâmetro), a casa (0 a 7) e a posição na lista oferecida, ou "limpar":

- gatilho ou ação: a casa recebe o item da lista, ou fica vazia; trocar o gatilho de uma casa apaga o seu parâmetro;
- parâmetro: a casa guarda uma cópia de tamanho 1 do que está no cursor, sem gastar nada; com o cursor vazio, o parâmetro é apagado (no original, a mesma coisa). Recusado quando o portão não tem casas de parâmetro (só os de ouro e diamante têm) ou quando o gatilho da casa não usa parâmetro;
- uma casa além do número de casas do portão, ou uma posição fora da lista, é recusada.

As escolhas chegam ao cliente pelo pacote de atualização do cano. O menu fecha quando o cano é quebrado ou perde o portão, ou quando o jogador se afasta.

Código: `GateMenu` (botões, `clickMenuButton`), `BuildCraftGates.gateMenu()`, `PipeGate.open`.

## Fios e portão no cano

Todo cano guarda os seus fios e o seu portão, o de estrutura inclusive (que ganhou uma entidade de bloco só para isso). O cano salva quais dos quatro fios tem, o tipo do portão e, por casa, o gatilho, o item do parâmetro e a ação; um cano salvo antes desta execução carrega sem fio nem portão, e um id de gatilho ou ação que ninguém conhece carrega como casa vazia. As forças dos fios, o que o portão transmite e a saída de redstone não são salvos: voltam no primeiro tick e na primeira decisão do portão.

**Clique com item, na ordem do original:**

1. um item de cano na mão: o clique não faz nada no cano (o item é colocado ao lado);
2. a chave inglesa: vai para o cano, como antes (gira o de madeira e o de ferro); onde ela não faz nada, vale o clique próprio do cano, que no de diamante abre o filtro;
3. um fio de uma cor que o cano não tem: o fio é gasto e fica no cano;
4. um portão num cano sem portão: o portão é gasto e fica no cano; um segundo portão não troca o primeiro;
5. senão, um cano com portão abre o portão (com ou sem item na mão), e só um cano sem portão chega ao seu clique próprio. Num cano de diamante com portão, o filtro abre só com a chave inglesa.

**Quebra.** O cano quebrado solta cada fio que tinha e o seu portão, além de si mesmo.

**Junção dos fios.** O fio de uma cor passa para o cano vizinho que tem o mesmo fio quando um dos dois é de estrutura ou quando os dois canos se ligam (a mesma regra de ligação dos canos). Assim, um cano de estrutura liga o fio de dois canos que não se ligariam entre si, como pedra e pedregulho.

**Ritmo.** A cada tick o cano primeiro faz o seu trabalho de transporte; depois roda a atualização de fio que um vizinho pediu e, a cada 10 ticks, a decisão do portão. A decisão liga ou desliga a saída de redstone e as transmissões nos fios (e refaz o sinal quando uma transmissão mudou); as outras ações vão para as máquinas vizinhas. Uma mudança num bloco vizinho faz o cano refazer o sinal dos fios.

**Redstone.** Todo cano é um componente de redstone, com ou sem portão, como no original: o pó de redstone vira para ele. O cano só dá sinal enquanto a saída de redstone do portão está ligada: força 15, forte (passa pelo bloco ao lado), em todas as faces menos as que dão para um cano ligado a ele. Quando a saída muda, os blocos em volta são avisados.

Código: `PipeGate` (o estado do cano, a gravação, os cliques do portão, a queda dos itens, o tick do portão), `GenericPipeBlock` (a ordem dos cliques, o sinal de redstone), `BuildCraftGates` (os itens).
