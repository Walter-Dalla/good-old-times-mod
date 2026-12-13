# BuildCraft: fios e portões

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/` (o módulo de transporte, onde ficam fios e portões) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com os gatilhos e ações de uso geral). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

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
