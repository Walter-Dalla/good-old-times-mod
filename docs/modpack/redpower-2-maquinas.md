# RedPower 2: máquinas de itens

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `M/` = `RedPowerMachine-2.0pr5b2/eloraam/machine/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`, `B/` = `RedPowerCore-2.0pr5b2/eloraam/base/`, `G/` = `minecraft-1.2.5-forge/net/minecraft/`.

São onze máquinas. Dez são subtipos de um bloco só (`M/BlockMachine.java`); o baú intermediário é um baú com faces, sem motor (`M/TileBufferChest.java`). As regras comuns são Java puro em `com.goodoldtimes.redpower.machine`:

| Classe | Responde |
|---|---|
| `ItemMatch` | dois itens são o mesmo para um filtro? o que falta de um molde? |
| `MachineOutput` | para onde vai o que a máquina solta |
| `MachineBuffer` | o que espera para sair, o entupimento e os dois relógios |
| `MachineWorld` | o que a saída pergunta ao mundo |

## Motor

### Faces

As faces são 0 a 5: baixo, cima, norte, sul, oeste, leste. A máquina guarda uma rotação de 0 a 5:

- **face de saída** = a rotação;
- **face de trabalho** = a oposta (`rotação ^ 1`): de onde tira, onde quebra, onde usa.

**Ao colocar** (`M/TileMachine.java:24-47`), a saída aponta para onde o jogador olha na horizontal, em quatro direções, e a face de trabalho fica virada para ele. Se ele está a menos de 2 blocos nos dois eixos horizontais, conta-se a altura: pés + 1,82 menos a base do bloco. Acima de 2, a saída vai para baixo; abaixo de 0, para cima.

**A chave de fenda** passa à rotação seguinte, de 0 a 5 e de volta a 0. Agachado, não gira (`M/TileMachine.java:57-70`).

O bloco tem dureza 2, é inteiro e sólido nas seis faces, e não conduz redstone (`M/BlockMachine.java:9-33`).

### Os quatro sinais

| Sinal | Significado |
|---|---|
| ativa | está num ciclo de trabalho; muda o desenho e impede outro ciclo |
| energizada | a redstone que lê está ligada. No detector e no regulador é o contrário: o sinal que **emitem** |
| espera | meio passo do pulso do detector; pausa do acendedor |
| carregada | só das máquinas azuis, que são de outra execução |

### Quando trabalha

| Gatilho | Máquinas |
|---|---|
| a redstone liga | transpositor, filtro, ejetor, quebrador |
| a redstone está ligada e a máquina não está ativa | implantador, montador no modo sequencial |
| um canal do cabo está ligado e a máquina não está ativa | montador no modo por canal |
| sozinha, de tempo em tempo | relé, regulador |
| a redstone liga ou desliga | acendedor |
| um item passa | detector |

Um pulso que chega com a máquina ainda ativa se perde: fica anotado como "energizada", e só uma nova subida trabalha.

### Saída

Uma tentativa depois da outra (`C/MachineLib.java:142-168`), na célula diante da face de saída:

1. **Tubo com destino.** Uma busca que parte da máquina, por aquela face, precisa achar um destino; só então o tubo recebe o item (`C/TubeLib.java:102-111`). Uma máquina na frente nunca aceita por aqui.
2. **Inventário.** Entra o que couber. O que sobra segue para a próxima regra.
3. **Há tubo ou inventário na frente:** recusa.
4. **A face da frente é sólida:** recusa.
5. **Senão, joga no mundo**, no centro da célula da frente, com velocidade 0,3 para fora e 10 ticks até poder ser pego (`C/MachineLib.java:111-140`).

Uma pilha vazia conta como entregue, sem perguntar nada.

O transpositor e o filtro tentam antes disso um carrinho com inventário parado num trilho diante da saída (`M/TileTranspose.java:232-250`).

### Buffer e entupimento

- O que a máquina produz entra no fim da fila (`C/TubeBuffer.java`, `add`). Sai primeiro o que espera há mais tempo.
- **Vários drops de uma vez** (quebrador) entram na frente da fila, e o **último** da lista sai primeiro (`addAll`).
- **Um item que volta pelo tubo** entra pela face de saída, na frente da fila, e entope a máquina (`addBounce`). A volta é sempre aceita.
- **Uma recusa entope.** O que sobrou continua na frente da fila.
- Um item continua na fila enquanto é oferecido. Por isso uma máquina que só aceita com a fila vazia nunca é destino da própria saída, num tubo em laço.
- Sem entupimento, a fila inteira sai de uma vez. Entupida, sai **uma pilha por ciclo**; ao esvaziar, desentope (`M/TileBreaker.java:110-123`).

**Relógio** (`M/TileBreaker.java:129-143`): depois de um ciclo que deixou algo na fila, o próximo vem em 10 ticks; depois de um que a esvaziou, em 5. O ciclo que acha a fila vazia termina o trabalho: a máquina deixa de estar ativa, se a redstone já desligou. Um item que volta marca um ciclo para dali a 5 ticks. Com dois ciclos marcados vale o mais próximo (`C/TileExtended.java`, `scheduleTick`).

**Quem marca o primeiro ciclo** depois de um pulso não é igual em todas:

| Máquina | Depois do pulso |
|---|---|
| quebrador | 5 ticks, se sobrou algo na fila |
| transpositor e filtro, sugando itens soltos | 5 ticks |
| transpositor e filtro, tirando de um inventário; ejetor | nada: o ciclo só é marcado quando a redstone **desliga**, 5 ticks depois. Com o sinal ligado, uma máquina entupida não tenta de novo (`M/TileTranspose.java:91-118`, `M/TileEject.java:12-31`) |

A regra do buffer dá os intervalos; marcar o primeiro ciclo é de cada máquina.

**Itens com dados:** o original juntava duas pilhas do mesmo item e desgaste sem olhar os dados extras, e os de uma delas sumiam (`C/MachineLib.java:65`). Aqui uma pilha com dados nunca se junta a uma sem eles. Quem decide o que é "a mesma pilha" é o mundo (`MachineWorld.insert`).

### O que é salvo

| Original | O que salvamos | Conteúdo |
|---|---|---|
| `rot` | propriedade `facing` do estado do bloco | rotação: a face de saída |
| `ps` | `flags` | os quatro sinais, um bit cada: ativa 1, energizada 2, espera 4, carregada 8 |
| `sched` | `due` | a hora do próximo ciclo, no máximo 1200 ticks à frente |
| `Buffer` | `waiting`: lista de `stack` e `colour` | a fila, na ordem de saída, com a cor de cada item |
| `Plug` | `plugged` | o entupimento |
| `Items` | `Items` | os slots, onde há |
| as chaves próprias | `work` | o que é só de uma máquina, na seção dela |

Depois de recarregar, a máquina continua de onde parou: a fila, o entupimento e o ciclo marcado são os mesmos. `MachineBuffer.waiting()` e `restore` levam a fila inteira, na ordem. As chaves próprias estão na seção de cada máquina.

## Comparação de itens

A regra é `ItemMatch` (`C/MachineLib.java:202-218`). Dois itens são o mesmo quando:

1. o item é o mesmo;
2. o que os distingue é igual. Na 1.2.5 era o número de subtipo (a cor da lã, a poção). Hoje é o que quem chama responder em `distinction`: tudo que separa itens que antes tinham id ou subtipo próprio;
3. o desgaste é igual, ou cai na mesma faixa:

| Faixa | Desgaste |
|---|---|
| nova | 0 ou 1 |
| no fim | exatamente o máximo menos 1 |
| usada | todo o resto, inclusive o próprio máximo |

A primeira faixa vence: um item com máximo 1 ou 2 nunca está "no fim" com desgaste 0 ou 1.

Encantamento e nome não contam (decisão do dono).

**O que distingue hoje** (`SorterWorks.Stacks`). A pergunta feita a cada componente de item: na 1.2.5 isso era o id ou o número do item, e dizia **que coisa** ele era?

| Componente | Era na 1.2.5 |
|---|---|
| conteúdo de poção | subtipo da poção |
| material e forma do microbloco | subtipo |
| frequência do baú e da bolsa do Ender | subtipo |
| espécie da abelha (só ela; os outros genes eram dados) | subtipo |
| canal, cor única e última cor da arma de portal | dois ids, azul e laranja, e o subtipo |
| número do mapa, número da planta ou do modelo, bebida do barril e da caneca, frequência do rádio e do controle de dinamite | número do item |

- **Na última linha somos mais exatos que o original.** Esses itens não eram marcados como tendo subtipos, e o original lia o número como desgaste: dois mapas de número 2 ou mais eram iguais para o filtro. Aqui o número precisa ser o mesmo.
- **Não contam** o que era dado (encantamentos, nome, sementes do IC2, conteúdo de bolsas) nem o que é estado, e não tipo: modo da mochila, item ligado ou desligado, carga dos itens do EE2, combustível do jetpack. O que o jogo criou depois (livro encantado, cor da armadura de couro, desenho do estandarte) também não conta. Lã, corantes, discos e ovos de criatura já são itens separados.
- **A carga do IC2 é desgaste**, como no original (`ic2/common/ElectricItem.java`): 1 com carga cheia, 26 vazio, de um máximo de 27. Um filtro separa cheio, vazio e parcial, e não dois parciais.

**Molde** é uma lista de slots com o que se quer e quanto:

- **Vazio** aceita tudo no filtro e no detector. No regulador não: sem molde de entrada ele não aceita nada.
- **Aceitar um item** olha só o tipo, não a quantidade.
- **Primeiro que se completa:** a varredura soma as pilhas do inventário, na ordem dos slots, e vence o primeiro molde cuja quantidade foi atingida. Não é a ordem do molde que decide (`C/MachineLib.java`, `matchAnyStack`).
- **Dois slots com o mesmo item:** cada um pede a quantidade do **primeiro** deles, e o que chega só é descontado do primeiro. O segundo nunca é satisfeito. No regulador, um item repetido no molde o deixa para sempre incompleto. É a conta do original (`genMatchCounts`, `decMatchCount`), mantida.

**O montador compara diferente** (`C/CoreLib.java:90-98`): item e subtipo, sem olhar o desgaste. É `ItemMatch.sameKind`.

## As onze máquinas

Todas são da classe de tubo 0: ligam-se a qualquer cor. "Eixo" = a face de saída e a de trabalho.

| Id | Gatilho | Face de trabalho | Face de saída | Tubos | Slots, e por onde se alcançam | Tela | Redstone que emite |
|---|---|---|---|---|---|---|---|
| good-old-times:deployer | redstone ligada e máquina inativa; não lê a face de trabalho | usa um item, como um jogador faria | nada | nenhum | 9, por todas as faces menos a de trabalho | 9 slots | nenhuma |
| good-old-times:block_breaker | redstone liga; não lê a face de trabalho | quebra o bloco | solta os drops | saída | nenhum | não tem | nenhuma |
| good-old-times:transposer | redstone liga; sem redstone, itens que o tocam ou chegam por tubo | tira 1 item do inventário, ou suga as pilhas soltas | solta o que pegou | eixo | nenhum | não tem | nenhuma |
| good-old-times:redpower_filter | o do transpositor | o do transpositor, só o que casa com o molde e na quantidade dele; sem molde, uma pilha inteira | solta com a cor escolhida | eixo | 9 de molde, pelas quatro faces fora do eixo | 9 slots e cor | nenhuma |
| good-old-times:item_detector | item que chega por tubo na face de trabalho | recebe do tubo | passa adiante | eixo | 9 de molde, pelas quatro faces fora do eixo | 9 slots e modo | pulsos, ou aviso de entupimento; em todas as faces |
| good-old-times:regulator | sozinho, a cada 10 ticks, e 2 ticks depois de um item chegar por tubo | recebe do tubo o que falta do molde de entrada | solta o conjunto, com a cor escolhida | eixo | 27: molde de entrada, estoque, molde de saída; só o estoque se alcança, pelas quatro faces fora do eixo | 27 slots, cor e modo | ligada quando o destino está completo; em todas as faces menos a de saída |
| good-old-times:ejector | redstone liga | nada | solta 1 item dos seus slots | saída | 9, por todas as faces menos a de saída | 9 slots | nenhuma |
| good-old-times:redpower_relay | sozinho: procura a cada 10 ticks | nada | solta uma pilha dos seus slots | saída | 9, por todas as faces menos a de saída | 9 slots | nenhuma |
| good-old-times:buffer_chest | nenhum | mostra os 20 slots | é uma face comum, com 4 slots | nenhum | 20: todos pela face de trabalho, 4 por cada outra | 20 slots | nenhuma |
| good-old-times:igniter | redstone liga ou desliga | acende fogo no ar, ou apaga fogo e portal do Nether | nada | nenhum | nenhum | não tem | nenhuma |
| good-old-times:assembler | sequencial: o do implantador. Por canal: um canal do cabo ligado e máquina inativa | usa um item, como o implantador | nada | nenhum | 34: 16 de molde e 18 de estoque; só o estoque se alcança, por todas as faces menos a de trabalho | 34 slots, modo e casas puladas | nenhuma |

### Implantador

`M/TileDeploy.java`, `M/TileDeployBase.java`. Percorre os 9 slots e para no primeiro cujo uso funciona. Fica ativo enquanto houver redstone; 5 ticks depois de um aviso sem redstone volta a poder trabalhar. Salva só os slots, além do comum. Não tem fila.

### Quebrador de blocos

`M/TileBreaker.java`. Quebra tudo menos o ar e o inquebrável, água e lava inclusive, na hora. Os drops vão para a fila. Salva a fila. Lê redstone pelas cinco faces que não são a de trabalho (`M/TileBreaker.java:32-34,76`).

- **Que drops.** O original chamava o método de drops do próprio bloco, sem jogador nem ferramenta: pedra dava pedregulho e obsidiana dava obsidiana, porque a exigência de picareta só era conferida para quem minera. Hoje é igual com a tabela de loot do bloco lida **sem ferramenta** (`Block.getDrops` com a mão vazia): a exigência de ferramenta continua fora da tabela. O que a própria tabela pede (tesoura, Toque Suave) não vem: vidro não dá nada, folhas dão muda por sorte.
- **O inquebrável fica**: tempo de quebra abaixo de 0 (rocha-mãe, barreira, bloco de comando, portal). A máquina nem fica ativa.
- **Água e lava** somem sem drop, fonte ou corrente.
- **Um baú** sai pela máquina, e o que tinha dentro cai no lugar onde estava, como em qualquer quebra.
- Com a fila ocupada a máquina está ativa, então o pulso se perde e nada é quebrado.

### Transpositor

`M/TileTranspose.java`.

- **No pulso:** com um bloco sólido, um inventário ou um tubo diante da face de trabalho, tira 1 item do primeiro slot ocupado. Sem nada disso (`canSuck`), suga as pilhas soltas, inteiras, de uma caixa que vai até 2,05 blocos além da face e 1,55 para cada lado do centro. Um carrinho não conta no pulso.
- **Sem pulso:** com a fila vazia e sem redstone, suga o que encosta na face de trabalho (0,05 além dela, 0,55 para cada lado do centro). Só assim tira de um carrinho, 1 item.
- **Por tubo:** aceita um item pela face de trabalho com a fila vazia e sem redstone. Com redstone é uma válvula fechada.
- **Carrinho na saída:** com um trilho diante da face de saída, os carrinhos com inventário numa caixa de 1,05 além dela e 0,8 para cada lado recebem primeiro; o resto segue a saída comum. O que cabe inteiro num carrinho não espera o relógio: mesmo entupida, a máquina esvazia a fila nele de uma vez (`drainBuffer`).
- **De que slots:** os que o bloco mostra na face virada para a máquina. Na 1.2.5 era a faixa de slots daquela face; hoje são as faces dos blocos atuais (a fornalha dá o resultado por baixo).

Salva a fila.

### Filtro

`M/TileFilter.java`. Um transpositor com molde e cor.

- **Do inventário:** com molde, tira a quantidade exata do primeiro que se completa, e nada se nenhum se completa (105-133). Sem molde, tira a primeira **pilha inteira**, não 1 item. A quantidade pode vir de vários slots. O que difere em dados sai em pilhas separadas; o original juntava tudo e ficava com os dados da primeira.
- **Solto ou por tubo:** passa se o tipo casa, em qualquer quantidade.
- **Entupido por um pulso**, só tenta de novo depois que a redstone desliga, como o transpositor.
- **Os 9 slots guardam itens de verdade**: caem quando o bloco é quebrado, e outras máquinas os enchem pelas quatro faces fora do eixo.
- **Cor:** tudo o que sai leva a cor da tela, também o que chegou por tubo com outra.

**Tela** (`M/GuiFilter.java`, `M/ContainerFilter.java`), folha `filter9.png`: slots em 3 × 3 a partir de (62, 17); botão da cor em (118, 55), 12 × 12; inventário do jogador em (8, 84).

Salva a fila, `Items` e a cor: `color` no original, `colour` aqui (0 nenhuma, 1 a 16).

### Detector de itens

`M/TileItemDetect.java`; a regra do sinal é `DetectorRule`. Aceita um item pela face de trabalho com a fila vazia, com ou sem redstone, e o passa adiante com a cor que ele já tem. O molde escolhe o que **conta**, não o que passa; vazio, conta tudo. Só o tipo importa, não a quantidade pedida.

| Modo (`mode`) | O que conta | Sinal |
|---|---|---|
| 0, por item | cada item da pilha | um pulso por item |
| 1, por pilha | cada pilha | um pulso por pilha |
| 2, entupido | nada | ligado enquanto a fila não esvazia |

- **Pulso:** 2 ticks ligado e 2 desligado. Os que faltam ficam contados: três itens dão `##..##..##` (cada letra é um tick). O que chega logo depois do último pulso começa sem esperar os 2 ticks escuros.
- **Modo 2:** o sinal muda quando a máquina tenta soltar: na chegada, 5 ticks depois e então a cada 10. Entupir neste modo esquece os pulsos que faltavam.
- **Trocar de modo** não mexe no sinal. Ao entrar no modo 2 ele fica como estava até a próxima tentativa de soltar.
- **Onde:** força 15, fraca, nas seis faces (V1).
- **Ativa** é só o desenho: apaga 5 ticks depois de a fila esvaziar.

**Tela** (`M/GuiItemDetect.java`, `M/ContainerItemDetect.java`), folha `itemdet.png`: os slots do filtro; botão do modo em (117, 54), 14 × 14, com os três desenhos em (176, 0), um abaixo do outro.

Salva a fila, `Items`, `mode` e os pulsos que faltam: `cnt` no original, `pulses` aqui. O meio passo do pulso é o sinal "espera".

### Regulador

`M/TileRegulator.java`; a regra é `RegulatorRule`. Slots 0 a 8: molde de entrada; 9 a 17: estoque; 18 a 26: molde de saída. Todos guardam itens de verdade.

**Entrada por tubo** (47-91). Recebe só o que ainda falta do molde de entrada; o resto da pilha volta pelo tubo. Sem molde de entrada não recebe nada. Quando tudo o que faltava daquele item coube, pede uma verificação para 2 ticks depois.

**Verificação** (265-314), a cada 10 ticks. "Falta" é o que o inventário diante da saída não tem do molde de saída. Sem inventário na frente (um tubo não é um) ou sem molde de saída, não há o que comparar.

| Sinal até agora | O que acha | Modo 0 | Modo 1 |
|---|---|---|---|
| qualquer | não falta nada | liga | liga |
| apagado | falta algo, estoque completo | solta o estoque inteiro e liga | solta só o que falta e liga |
| apagado | falta algo, estoque incompleto | nada | solta o que tiver do que falta e liga |
| apagado | nada a comparar, estoque completo | solta o estoque inteiro e liga | igual |
| ligado | falta algo, estoque completo | solta o estoque inteiro | solta só o que falta |
| ligado | falta algo, estoque incompleto | apaga | apaga |
| ligado | nada a comparar | apaga; o estoque sai na verificação seguinte | igual |

- "Estoque completo" é o molde de entrada satisfeito pelos slots 9 a 17. Sem molde de entrada nunca está completo.
- No modo 1, se o estoque não tem nada do que falta, nada muda, nem o sinal.
- Depois de soltar, fica ativo: a próxima verificação vem em 5 ticks. Se a saída entupiu, o sinal fica ligado e ele só tenta a fila, uma pilha a cada 10 ticks, sem comparar nada.

**Exemplo**, tirado do original em execução. Molde de entrada: 8 A e 4 B. Molde de saída: 16 A e 4 B. O baú tem 10 A e 4 B, então faltam 6 A.

| Estoque | Modo 0 solta | Modo 1 solta | Fica no estoque, modo 1 |
|---|---|---|---|
| 8 A e 4 B | 8 A e 4 B | 6 A | 2 A e 4 B |
| 5 A e 1 B | nada | 5 A | 1 B |

Com 5 A no estoque, uma pilha de 10 A deixa 3 e devolve 7.

**Diferente do original, de propósito.** Se a pilha era maior do que faltava e o estoque não tinha lugar, o original apagava a parte que faltava: de 10 A, 8 sumiam e 2 voltavam. Aqui as 10 voltam. A comparação com o original (`tools/oracle`, caso `redpower-machine`) separa esses casos e confere que a diferença é só essa. E o que difere em dados sai em pilhas separadas.

**Sinal:** força 15, fraca, em todas as faces **menos a de saída** (V1).

**No mundo.** O inventário da frente é o que ele mostra na face virada para o regulador. Com a célula da frente fora dos chunks carregados, a verificação não decide nada e o sinal fica como está.

**Tela** (`M/GuiRegulator.java`, `M/ContainerRegulator.java`), folha `regulator.png`: três grades de 3 × 3 a partir de (8, 18), (80, 18) e (152, 18); botão do modo em (135, 19), 14 × 14, com os dois desenhos em (216, 0); botão da cor em (136, 56), 12 × 12; inventário do jogador em (26, 86).

Salva a fila, `Items`, `mode` e a cor: `col` no original, `colour` aqui.

### Ejetor e relé

`M/TileEjectBase.java`, `M/TileEject.java`, `M/TileRelay.java`. Os dois têm 9 slots e soltam do primeiro ocupado: o ejetor, 1 item por pulso; o relé, a pilha inteira, sem redstone. Salvam a fila e `Items`.

- **Ejetor:** o pulso o deixa ativo mesmo sem item. Entupido, só tenta de novo 5 ticks depois que a redstone desliga.
- **Relé:** vazio, olha os slots a cada 10 ticks. Com itens e saída livre, solta uma pilha a cada 5. Entupido, tenta a mesma pilha a cada 10, e não tira outra dos slots enquanto ela espera. A redstone não muda nada nele.
- **Entrada:** os dois recebem itens pelas cinco faces que não são a de saída, de funis e de máquinas. Um tubo só se liga à face de saída, e por ali só entra um item que volta.
- **Tela:** a do dispensador do jogo, como no original.

### Baú intermediário

`M/TileBufferChest.java:158-163`. Não é uma máquina: não tem motor, sinais, fila nem porta de tubo; um tubo o vê como inventário. É posto e girado como as máquinas. Slots que cada face alcança, por rotação:

| Rotação | baixo | cima | norte | sul | oeste | leste |
|---|---|---|---|---|---|---|
| 0 baixo | 0-3 | todos | 8-11 | 4-7 | 16-19 | 12-15 |
| 1 cima | todos | 16-19 | 4-7 | 0-3 | 12-15 | 8-11 |
| 2 norte | 16-19 | 12-15 | 0-3 | todos | 8-11 | 4-7 |
| 3 sul | 12-15 | 8-11 | todos | 16-19 | 4-7 | 0-3 |
| 4 oeste | 8-11 | 4-7 | 16-19 | 12-15 | 0-3 | todos |
| 5 leste | 4-7 | 0-3 | 12-15 | 8-11 | todos | 16-19 |

A tela tem os 20 slots em 5 colunas de 4, uma coluna por janela: a primeira coluna são os slots 0 a 3.

Salva `Items` e a rotação.

### Acendedor

`M/TileIgniter.java`. Quando a redstone liga, põe fogo na célula da face de trabalho, se for ar. Quando desliga, apaga ali o fogo ou o portal do Nether. Depois de agir espera 5 ticks; se nesse meio a redstone mudou, age de novo no fim. Ativo e com a saída para baixo, o fogo em cima dele não se apaga sozinho (`M/BlockMachine.java:52-59`). Não salva nada além do comum.

### Montador

`M/TileAssemble.java`. Slots 0 a 15: molde; 16 a 33: estoque. No modo sequencial cada pulso usa o item da casa atual e passa à próxima que não é pulada; a casa 0 nunca é pulada. No modo por canal, o menor canal ligado escolhe a casa. Salva `Items`, `mode`, `sel` (casa atual), `ssl` (casas puladas) e `psex` (canais ligados).

## Telas

Uma tela só para todas (`MachineMenu`, `MachineScreen`), montada com os dados que cada máquina dá (`MachineWork.Layout`). Fontes: os pares `M/Gui*.java` e `M/Container*.java`.

- **Abrir:** clique direito sem agachar. O transpositor, o quebrador e o acendedor não têm tela.
- **Botões:** o clique esquerdo passa ao estado seguinte, qualquer outro volta ao anterior, em círculo. O original não tinha dica ao passar o mouse; aqui cada botão tem uma.
- **Cor:** um quadrado de 4 × 4 no meio do botão, com uma das 16 tintas; sem cor, o quadrado vazio da folha.
- **Shift-clique:** da máquina vai para o jogador, a partir do fim. Do jogador vai para todos os slots da máquina, menos no regulador (só o estoque) e no montador (só o estoque).
- **Todos os slots guardam itens de verdade**, os de molde também.
- **O servidor confere** que a tela aberta é aquela, que o jogador ainda alcança a máquina e que o botão existe. O original aceitava o valor que o cliente mandasse.

O título é o nome do bloco e começa onde o original o punha. Um nome mais longo que o espaço começa mais à esquerda, e termina a 8 da borda. A conferir na tela pelo dono, em português:

| Máquina | Título | Começa em | Largura da tela |
|---|---|---|---|
| implantador | Implantador | 60 | 176 |
| filtro | Filtro | 60 | 176 |
| detector de itens | Detector de Itens | 60 | 176 |
| regulador | Regulador | 79 | 212 |
| ejetor | Ejetor | 60 | 176 |
| relé | Relé | 60 | 176 |
| baú intermediário | Baú Intermediário | 70 | 176 |
| montador | Montador | 65 | 176 |

## Verificações

### V1: para onde a redstone se vira

**`g()` de `M/BlockMachine.java:39` é a pergunta "este bloco é fonte de sinal?".** O `BlockMicro` do mesmo mod traz o método com o nome `g()` em `decompiled/` e `isSignalSource()` em `decompiled-named/` (`B/BlockMicro.java`); é o `isSignalSource` de `G/block/Block.java:786`. Em `BlockMachine` o tradutor de nomes não o alcançou.

Quem pergunta, e o que segue disso:

- **O pó de redstone** (`G/block/RedstoneWireBlock.java:397`): vira-se para o bloco que diz sim, só na horizontal. Logo, o pó se vira para **as dez máquinas**, embora só o detector e o regulador emitam. Em 26.4: `shouldRedstoneWireConnectTo` responde sim sempre que `direction` não é nula.
- **Os fios do RedPower** (`C/RedPowerLib.java:388-437`): os que leem a redstone (liga vermelha e isolado) ligam-se em qualquer face da máquina. O quebrador, o implantador e o montador respondem por si, e a **face de trabalho não liga** (`M/TileBreaker.java:32-34`, `M/TileDeployBase.java`, `getConnectableMask`).
- **O baú intermediário** é outro bloco (`B/BlockAppliance.java`), que não diz sim: nem o pó nem os fios se viram para ele.

**Quem emite** (`M/BlockMachine.java:43-50`): só o detector (4) e o regulador (10), com força fraca. A forte é sempre nenhuma (`C/TileExtended.java`, `isBlockStrongPoweringTo`): o sinal não atravessa um bloco sólido.

**O lado mudo do regulador é a face de saída.** `isPoweringTo` recebe a direção de quem pergunta até a máquina: quem está acima pergunta com 0 (`G/world/World.java:2622-2633`). A resposta é não para `rotação ^ 1` (`M/TileRegulator.java:127-129`), isto é, para quem está do lado da saída. A direção de `getSignal` em 26.4 tem o mesmo sentido.

### V1b: quando a máquina está energizada

`C/RedPowerLib.java:221-244`, chamado com todas as bordas e todas as faces. Para cada vizinho, vale uma destas:

1. ele dá sinal fraco na direção da máquina;
2. é um bloco condutor que recebe sinal forte de outro lado;
3. é pó de redstone aceso, ao lado ou em cima, mesmo que o desenho não aponte para ela. Pó embaixo não conta.

Em 26.4 é a mesma pergunta de `level.hasNeighborSignal(pos)`: 1 e 2 são `SignalGetter.getSignal`, e 3 dá no mesmo porque, por V1, o pó ao lado sempre se vira para a máquina.

O quebrador, o implantador e o montador ignoram a face de trabalho: são as outras cinco, uma a uma, com `level.hasSignal(pos.relative(d), d)`.

### V1c: que face mostra o quê

`M/RenderMachine.java:24-77`, `M/RenderBreaker.java`, `M/RenderBufferChest.java`, e o giro em `C/RenderContext.java:384-424`. As contas dos giros foram executadas, não deduzidas.

O desenho tem quatro papéis: a face de saída, a face de trabalho e dois pares de lados.

| Saída | Par A | Par B |
|---|---|---|
| para baixo ou para cima | norte e sul | oeste e leste |
| na horizontal | os dois lados horizontais | cima e baixo |

**Giro:** nos quatro lados, o topo do sprite aponta para a face de **trabalho**. Nas faces de saída e de trabalho, o topo aponta para cima quando a máquina está na horizontal; com a saída para baixo aponta para leste, e com ela para cima, para oeste.

Sprites de `machine1.png` (16 por linha), parada → ativa:

| Máquina | Saída | Trabalho | Par A | Par B |
|---|---|---|---|---|
| implantador | 48 | 53 → 54 | 56 | 55 |
| quebrador de blocos | 58 | 49 → 50 | 51 → 52 | 51 → 52 |
| transpositor | 58 | 57 | 59 → 60 | 59 → 60 |
| filtro | 58 | 57 | 61 → 62 | 61 → 62 |
| detector de itens | 102 | 103 | 96 → 97 | 98 → 99; emitindo, 100 → 101 |
| regulador | 102 | 103 | 104 → 105 | 106 → 107; emitindo, 108 → 109 |
| acendedor | 48 | 164 → 165 | 167 | 166 |
| montador | 172 → 173 | 168 → 169 | 171 | 170 |
| ejetor | 58 | 89 | 91 → 92 | 90 |
| relé | 58 | 89 | 93 → 94 | 90 |
| baú intermediário | 87 | 89 | 88 | 88 |

A frente que o jogador reconhece (a broca, a mão, a boca do acendedor) é a de **trabalho**, que ao colocar fica virada para ele.

**Na mão e no inventário** o desenho é o da máquina parada com a saída para baixo. O detector e o regulador trocam os pares: 98 em A e 96 em B; 106 em A e 104 em B.
