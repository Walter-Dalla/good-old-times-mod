# RedPower 2: o bloco dos microblocos

Fonte: **RedPower 2 pr5b2** (`RedPowerCore-2.0pr5b2`), lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

O que cabe junto, onde fica cada peça e que caixas se desenham são regras puras, em `redpower-2-microblocos.md`. Aqui está o bloco que guarda as peças: `MicroHostBlock`, `MicroHostBlockEntity`, `MicroPart` e o item `MicroItem`.

## Bloco e formato salvo

Um só bloco (`microblock`), uma só entidade de bloco e um só item servem a todas as formas e materiais. O bloco não tem item próprio: os itens são as peças.

| Propriedade | Valor |
|---|---|
| Dureza e resistência | 0,1 (`RedPowerCore-2.0pr5b2/eloraam/base/BlockMicro.java:12-15`); a de cada peça é a do seu material |
| Luz | passa; o bloco não emite |
| Peças | até 29, uma por lugar (0 a 28) |

**O que o original guarda.** `C/TileCovered.java:10-11` tem dois campos: a máscara dos lugares ocupados (zero ao nascer) e 29 valores, um por lugar. `C/TileCoverable.java` não tem nenhum. Nada roda por tique: a entidade diz que não se atualiza (`C/TileCovered.java:17-19`). O nosso também não.

**Chaves salvas.** O original grava `cvm`, a máscara, e `cvs`, dois bytes por lugar ocupado: o número do material e o da forma (`C/TileCovered.java:117-156`). Esses números dependem da ordem de registro. Aqui se grava a lista `parts`, com um registro por peça:

| Chave | Valor |
|---|---|
| `place` | o lugar, 0 a 28 |
| `shape` | o texto da forma, `cover_1` a `column_3` |
| `material` | o id do material em `MicroMaterials` |

O item leva o componente `good-old-times:microblock` com os mesmos `shape` e `material`. Texto no lugar de número: um material novo na tabela não muda o significado do que já está salvo.

**Ao carregar:**

- um lugar fora de 0 a 28, uma forma desconhecida ou de outra família que a do lugar, um registro sem material e um lugar repetido são pulados, cada um com uma linha de log. O resto carrega;
- um **material desconhecido fica**: é gravado de novo como veio e aparece com a textura de falta do jogo;
- o encaixe não é conferido de novo.

O cliente recebe a mesma lista, com o chunk e a cada mudança.

## Forma

O contorno e a colisão são a soma das caixas inteiras das peças (`MicroGeometry.bounds`; `C/TileCoverable.java:81-172`). A cobertura oca conta inteira: ninguém passa nem mira pelo furo. São dois métodos, `aimShape` e `collisionShape`, iguais sem núcleo; com um, cada método soma as caixas que o núcleo dá para ele.

## Colocação

`MicroPlacement`. O clique pergunta a `Micro.tries` os lugares, em ordem, e fica com o primeiro que o bloco aceita (`C/CoverLib.java:601-608`, `:726-927`; `RedPowerCore-2.0pr5b2/eloraam/base/ItemMicro.java:26-60`):

- um microbloco aceita o que cabe com as peças que já tem, sem olhar criaturas;
- um bloco substituível (ar, água, mato) dá o lugar a um microbloco novo com a peça, se nenhuma criatura toca a caixa dela. Vale também para o próprio bloco clicado;
- qualquer outro recusa. Sem lugar, nada muda e nada se gasta.

Cada clique põe uma peça e gasta uma, menos no criativo. O som é o de colocar pedra, com volume `(v + 1) / 2` e tom `t × 0,8` do bloco do material (`C/CoreLib.java:144-147`).

**Quem age primeiro.** Em 1.2.5 o jogo chama `onItemUseFirst`, depois o bloco clicado, depois `useOn` (`SurvivalInteractionManager.java:154-177`). O item só age no primeiro com o jogador agachado e só no último com ele em pé (`ItemMicro.java:62-72`): agachado, a peça vai antes de o baú abrir; em pé, o baú abre e a peça não é posta. É a ordem do jogo de hoje.

**Só o servidor coloca.** O cliente calcula o mesmo lugar, para responder se o clique valeu, e não muda bloco nenhum: um bloco previsto e recusado ficaria nele sem as peças.

**Avisos.** Cada peça posta ou tirada avisa as 63 posições a até 3 passos, a do bloco incluída (`C/RedPowerLib.java:29-44`, `C/TileCovered.java:57,70`), para que um fio na diagonal saiba. São duas rodadas seguidas, como no original, quando o bloco só tem coberturas ou tem um fio; com uma porta ou uma peça sem fio, uma só. Isso conta: um cabo que perde a fonte mais forte só pega a outra no segundo aviso (`redpower-2-fios.md`). Chunk não carregado não é avisado.

**Bloco vazio.** Um bloco sem peças nem núcleo some, sem soltar nada, um tique depois do primeiro aviso, se continuar vazio (`C/TileCovered.java:27-31`, `C/BlockMultipart.java:19-25`). O original o tira na hora; aqui espera, porque um construtor põe o bloco e só depois carrega as peças. A última peça tirada leva o bloco na hora. Quem põe um bloco novo só avisa os vizinhos depois de pôr a peça.

## Mira

`MicroAim` acha a peça na linha do olhar: a caixa inteira mais próxima, mesmo a da oca. Onde duas caixas têm o mesmo ponto na mesma distância, vence o lugar de número menor (`C/BlockMultipart.java:129-141`). No clique para colocar vale o ponto que o jogo manda, com o mesmo desempate; no original a linha é traçada de novo a partir dos olhos (`C/CoreLib.java:129-135`), e o resultado é o mesmo.

## Mira e prévia

`MicroHighlight` (cliente). O que `C/RenderHighlight.java` faz, e o que é feito aqui:

| Efeito do original | Aqui |
|---|---|
| Contorno do jogo só na peça mirada | desenhado, com a cor e a largura de hoje |
| Grade no lugar do contorno, com um microbloco na mão e sem quebrar nada (`:22-68`) | desenhado; conta só a mão principal |
| Grade de placa, oca, tira e coluna: a borda, o quadrado de 1/4 a 3/4 e as quatro diagonais (`drawSideBox`) | desenhado (`MicroAim.faceRegions`, com teste contra `Micro.tries`) |
| Grade de canto: a borda e uma cruz no meio (`drawCornerBox`) | desenhado |
| Linhas pretas, opacidade 0,9, largura 3, a 0,002 da face, no plano do ponto mirado | desenhado; a largura é 1,5 vez a do contorno do jogo, a razão de então (3 para 2) |
| Prévia: a caixa inteira da peça onde o clique a poria, com a textura do material; nada quando ela não cabe (`drawPreview`) | desenhado, com a mesma regra do clique (`MicroPlacement.find`) |
| Prévia somada ao fundo, a 0,8, com a luz do lugar e a de cada lado | desenhado; a oca aparece cheia, como no original |
| Prévia sem gravar profundidade, puxada para a frente (`glDepthMask`, `glPolygonOffset`) | desenhado a 0,002 da face; grava profundidade, porque o tipo de desenho do jogo que soma cores a grava |
| Rachaduras só na peça mirada (`drawBreaking`) | desenhado; as da quebra de outro jogador não aparecem, como em 1.2.5 |
| Rachaduras próprias em todo bloco do RedPower | não desenhado aqui: os outros blocos usam as do jogo |

Nada disso aparece quando o jogo esconde o contorno dele, como com a interface escondida.

## Quebra

`MicroBreaking`. Quebrar tira só a peça mirada (`C/BlockMultipart.java:49-70`, `C/TileCoverable.java:55-66`):

- cai o item da peça, com a sua forma e o seu material, com qualquer ferramenta ou sem nenhuma;
- a ferramenta gasta um uso, como com um bloco (`SurvivalInteractionManager.java:34-52`);
- com a última peça, o bloco some;
- sem peça na mira, nada sai.

**Tempo.** É o do bloco do material da peça mirada, com a ferramenta que serve a ele (`C/TileCoverable.java:69-78`, `C/BlockMultipart.java:91-99`). A ferramenta "que colhe" só muda a velocidade: o original pergunta ao bloco do material (`ForgeHooks.blockStrength`) e nunca nega o item. A dureza 0,1 do bloco (`BlockMicro.java:12-15`) só vale para um material desconhecido.

**Qualquer outro que quebre o bloco** (pedreira, minerador, laser, explosão) recebe todas as peças, um item cada (`C/BlockMultipart.java:35-44`), por `MicroHostBlock.getDrops`. A quebra do jogador nunca passa por ali.

**O cliente recebe o bloco de volta.** Ele tira o bloco na hora do clique e perde as peças; no tique seguinte o servidor manda a esse jogador o bloco e, depois, as peças. Provado num cliente de verdade (`MicroDrawClientTest`, caso `mining`).

**Escolher bloco** (botão do meio) dá a peça mirada, e nada sem peça na mira.

## Explosão, raio e pistão

**Resistência.** É a do bloco do material da peça que a linha reta entre a origem e o centro do bloco encontra primeiro; se ela não encontra peça, a do próprio bloco (`C/BlockCoverable.java:21-41`, `C/TileCoverable.java:191-200`). O número do original (`blastResistance / 5`) é o de hoje: pedra 6, obsidiana 1200. `MicroHostBlock.blastResistance` responde a todos os que perguntam:

| Quem | Origem da linha | Onde pergunta |
|---|---|---|
| explosão do jogo (TNT, creeper, cama) | centro da explosão | `ExplosionResistanceMixin` |
| explosões do IC2 | ponto da explosão | `Ic2Explosives.LevelView` |
| laser de mineração | posição do laser | `MiningLaserEntity.hitBlock` |
| raio sem fio | de onde ele saiu | `BoltServer` |

**Itens.** A explosão do jogo tira o bloco inteiro, e cada peça cai se `nextFloat() <= 0.3`, sorteada sozinha (`Explosion.java:153-157`, `Block.java:600-609`). A chance não depende da força. Hoje a TNT solta tudo por padrão, então o sorteio é nosso, em `MicroHostBlock.onExplosionHit`; `getDrops` nunca sorteia. As explosões do IC2 usam a chance delas.

**Pistão.** Não move: em 1.2.5 nenhum bloco com tile entity se movia, e hoje nenhum com block entity se move.

As peças não precisam de apoio: nada cai quando o bloco ao lado sai.

## Desenho

`MicroModels` tem um modelo de bloco e um de item, em código. As caixas, as faces e o recorte da textura vêm de `MicroGeometry`; as texturas são as do modelo do bloco de cada material, face por face, e por isso seguem o pacote de recursos. O modelo lê só os dados da entidade de bloco: antes de eles chegarem não desenha nada.

O que `C/CoverRenderer.java` e `C/RenderCovers.java` fazem, e o que é feito aqui:

| Efeito do original | Aqui |
|---|---|
| Peças encolhidas, na ordem do original, e só as faces que aparecem (`render`, `renderShell`, `renderOthers`) | desenhado (`MicroGeometry.pieces`) |
| Cubo do bloco para as faces de fora, um material por lado (`renderShell`) | desenhado |
| Textura cortada pela caixa, sem esticar nem mudar de lugar (`setTexFlags(55)`, `C/RenderContext.java:321-366`) | desenhado; a face de baixo segue o modelo de hoje, espelhada em relação à de 1.2.5, como a de qualquer bloco |
| Textura por face do material (`setTex`) | desenhado; o rosto da abóbora olha para o sul, como no original |
| Luz de cada lado: 0,5, 1, 0,8 e 0,6 (`setLocalLights`) | desenhado: são os valores do jogo |
| Sombra suave nos cantos (`renderGlobFaces`) | desenhado, pela conta do jogo de hoje |
| Recuo de um milésimo de pixel na borda da textura (`C/RenderContext.java:275-280`) | não desenhado: o atlas de hoje não precisa |
| Desenho com folga em volta (`renderShrink`, `startShrink`) | não desenhado aqui: é da prévia (`C/RenderHighlight.java`) |
| Rachaduras da quebra sobre as peças (`RedPowerWiring-2.0pr5b2/eloraam/wiring/RenderRedwire.java:39-43`) | desenhado por `MicroHighlight`, só na peça mirada (§ Mira e prévia): as do jogo não veem as peças |

Uma face no lado do bloco que o vizinho tapa não é desenhada; o original a desenhava sem que se visse. O vidro usa a camada translúcida, como o do jogo.

**O item** (`RenderRedwire.java:106-420`) é a peça sozinha no meio do bloco: a placa em pé, a oca com quatro barras, o canto como um cubo, a tira como uma barra em pé e a coluna com uma base e um topo de 1/8 de altura, 0,05 mais largos de cada lado. O original arredonda a metade da espessura para três casas (0,063); aqui é exata.

**Prova** (`MicroOverlapTest` e, num cliente de verdade, `MicroDrawClientTest`): nenhuma peça desenhada se sobrepõe a outra, fora os três casos que o original também tem (`redpower-2-microblocos.md`, § O que ainda se sobrepõe), e nada pisca com a câmera um milésimo de bloco ao lado; com as caixas inteiras o mesmo teste acusa o defeito.

**Custo.** A primeira medida comparava com lajes, que escondem os lados umas das outras e o chão, e descontava o quadro do chão vazio: a conta dividia por quase zero. Agora a comparação é com grades de ferro soltas, uma por posição, que não escondem nada: 90.000 faces desenhadas contra 90.422 dos microblocos, com as 10.000 do chão nos dois. As grades têm menos área (cerca de 0,56 contra 1,6 por bloco) e o poste delas não usa a sombra suave, o que pesa contra os microblocos. Uma rodada de cada cena é descartada e cinco contam, com a ordem trocada; vale a mediana, e rodadas que diferem mais de 25% invalidam a medida. A montagem é o tempo de construir as 49 seções de uma vez, numa só thread; a espera real do jogador, do preenchimento até nada mais esperar, é lida uma vez por quadro e por isso só tem o limite, não a exigência de rodadas iguais. As lajes ficam como informação.

| Medida, desenho por software (llvmpipe), 24/12/2026 | Grades | Microblocos | Razão |
|---|---|---|---|
| Quadro, mediana | 47,1 ms | 45,9 ms | 0,97 |
| Montagem das 49 seções, mediana | 51,9 ms | 174,0 ms | **3,35** |
| Do preenchimento até tudo montado, mediana | 147 ms | 246 ms | 1,67 |

O limite é 2. **Não passou, e a medida não é válida**: outro processo carregou a máquina e uma rodada dos microblocos saiu do dobro ao triplo das outras. Uma segunda execução, com a máquina ainda mais cheia, também não vale (0,98, 4,23 e 0,92). Nas dez rodadas das duas, porém, a montagem dos microblocos nunca ficou abaixo de 2,5 vezes a das grades da mesma rodada. Esses números são de antes da montagem mais barata, descrita abaixo.

**Montagem mais barata.** Um perfil da montagem numa thread só, com as mesmas 10.000 posições, mostrou para onde iam os 193 ms: 47 na luz das faces do próprio microbloco e 16 nos vértices, que ficam; 32 em perguntar a forma de colisão para a sombra dos vizinhos, 25 em calcular caixas, cantos e texturas e 10 em copiar a lista de peças, que saíram. O que mudou, sem mudar o desenho:

- o modelo guarda pronto o desenho de cada combinação de peças (até 4.096; passando disso, refaz todas) e o perde quando os recursos são recarregados;
- a entidade de bloco guarda a cópia das peças que o modelo lê, até a próxima mudança;
- a entidade de bloco já sabe se as peças enchem o bloco inteiro, a única coisa que a sombra pergunta.

| Perfil, **não é a medida que decide** | Grades | Microblocos | Razão |
|---|---|---|---|
| Antes | 64 ms | 193 ms | 3,0 |
| Depois | 60 ms | 115 ms | 1,9 |

A medida que decide, refeita com a máquina quieta e o código final (o limite é 2):

| Medida, desenho por software (llvmpipe), 24/12/2026 | Grades | Microblocos | Razão |
|---|---|---|---|
| Quadro, mediana | 37,7 ms | 40,2 ms | 1,07 |
| Montagem das 49 seções, mediana | 46,6 ms | 96,9 ms | **2,08** |
| Do preenchimento até tudo montado, mediana | 175 ms | 277 ms | 1,58 |

**Aceito pelo dono em 24/12/2026.** A montagem passou por pouco do limite de 2 que valia. As rodadas da montagem são firmes (1% e 7% entre a menor e a maior); as de quadro das grades não (49%, com as duas primeiras mais lentas), e só isso já invalida a execução. Os testes de piscar, do item e da quebra passaram nela. Daqui em diante o teste aceita até 2,5 na montagem, para ainda pegar uma piora, e até 2 no quadro e no tempo até tudo montado.

## Contrato do núcleo

**Núcleo** é o que divide o bloco com as coberturas: fio, tubo, porta lógica, peça sem fio, moldura. O contrato é a interface `HostCore`, cujo javadoc diz quando cada método roda. Ele é provado com um núcleo falso que só existe no mod de testes (`RedPowerHostKit`).

| Núcleo | Classe | Onde está |
|---|---|---|
| fio e fio encapado | `WireCore` | `redpower-2-fios.md` |
| porta lógica | `GateCore` | `redpower-2-portas.md` |
| peça sem fio (transmissor, receptor, bloqueador) | `WirelessPartCore` | `wireless-redstone.md` |
| tubo (pneumático, de redstone, de restrição) | `TubeCore` | `redpower-2-tubos.md` |

A porta e a peça sem fio têm a mesma base, `FacePartCore`. A moldura ainda não existe.

**Um núcleo novo** traz, nos arquivos da sua própria execução:

- um bloco que estende `MicroHostBlock`, com `dynamicShape()` e `noOcclusion()` nas propriedades: sem o primeiro, o jogo guarda para sempre a forma que o estado tem sem block entity; sem o segundo, esconde as faces dos vizinhos (e com `MicroHostBlock.LIGHT` se a luz muda, e `coreTicker` se o núcleo roda por tique);
- uma entidade de bloco que estende `MicroHostBlockEntity` e cria o núcleo em `newCore()`;
- o núcleo, que implementa `HostCore`;
- o item, que o coloca com `MicroHostSwap.place` depois de conferir o apoio, e o desenho, registrado com `MicroModels.registerCore`. O blockstate do bloco pede o modelo `good-old-times:microblock`.

Cada tipo tem o seu bloco para que o microbloco sozinho não pague o tique nem os dados de nenhum: ele não tem núcleo, tique nem chave salva a mais.

**As partes do núcleo** têm o número da face em que estão, 0 a 5, ou 29, o centro. A mira, o clique e a quebra passam pelo mesmo caminho das coberturas.

Os testes são de `RedPowerHostGameTests`, e os marcados com (M), de `RedPowerHostMoveGameTests`.

| # | O que o hospedeiro garante | Método | Teste |
|---|---|---|---|
| 1 | No máximo um núcleo por bloco; outro, de qualquer tipo ou cor, é recusado (`C/CoverLib.java:950-959`) | `MicroHostSwap.canPlace` | `aSecondCoreIsRefused` |
| 2 | O encaixe é o de `Micro.fits` com os fios e o encapado; fio e cobertura nunca na mesma face, nos dois sentidos; coluna nunca com fio, encapado ou centro ocupado; o núcleo só pode recusar mais | `canAdd`, `coversAccept`, `HostCore.wires`, `jacket`, `occupied`, `acceptsCover` | `aCoverOnTheFaceOfAWireIsRefusedByTheHost`, `aWireOnTheFaceOfACoverIsRefusedByTheHost`, `aColumnNeverSharesWithAWire` |
| 3 | O núcleo que entra leva as coberturas para o bloco dele, e o que sai as deixa num microbloco, sem soltar nada (`C/CoverLib.java:929-977`); porta e peça sem fio não entram onde já há cobertura | `MicroHostSwap.place`, `HostCore.entersCoveredBlock` | `theCoversGoAlongBothWays`, `aSwapShowsItsCoversToTheFirstNotice`, `aFacePartIsRefusedWhereACoverIs` |
| 4 | Quebrar o núcleo deixa as coberturas, e quebrar uma cobertura deixa o núcleo; o que perde o apoio sai do mesmo modo, com o item no chão; de um núcleo de várias partes sai só a mirada | `HostCore.stays`, `breakPart` | `miningTheCoreLeavesTheCovers`, `miningACoverLeavesTheCore`, `aCoreThatLostItsSupportLeavesTheCovers`, `aCoreThatLostTheBlockBelowLeavesTheCovers`, `miningOneWireLeavesTheOther`, `anExplosionGivesEachItemOnceAndRemovesTheCore`; no cliente, `coreMining` de `MicroDrawClientTest` |
| 5 | Cada face está livre, com oca ou tampada | `faceState` | `line05AFaceIsFreeHollowOrClosed` |
| 6 | Só apoia a cobertura de face cheia e não transparente (`C/TileCoverable.java:32-41`); quando colocar e quando ficar são duas perguntas, a primeira do item e a segunda do núcleo | `supports`, `HostCore.stays` | `line06OnlyAFullOpaqueCoverSupports` |
| 7 | O núcleo lê a cobertura e o material de cada lugar | `coverAt`, `materialAt` | `line07TheCoreReadsTheMaterialOfACover` |
| 8 | Mira e colisão são listas separadas | `HostCore.aimBoxes`, `collisionBoxes` | `line08AimAndCollisionAreApart` |
| 9 | O clique, o tempo de quebra, o item e o botão do meio recebem a parte atingida | `HostCore.use`, `destroyTime`, `drops` | `line09TheClickTheTimeAndTheItemAreOfThePart` |
| 10 | A chave de fenda gira a parte mirada; a cobertura não gira | `Rotatable`, em `MicroHostBlockEntity`; `HostCore.rotate` | `line10TheScrewdriverTurnsThePartAimedAt` |
| 11 | O redstone é perguntado por lado e por borda, fraco e forte em separado, e o pó pergunta se liga, no servidor e no cliente | `HostCore.weakPower`, `strongPower`, `connectsRedstone` | `line11RedstoneIsAskedBySideAndByEdge` |
| 12 | Classe de conexão por lado: 0 redstone, 18 cabo, 66 fita | `HostCore.connectClass` | `line12TheClassOfConnectionIsBySide` |
| 13 | Um núcleo pode ser várias coisas e ter várias redes: cada comportamento é uma interface que ele também implementa, e o vizinho pergunta por ela em `core()`; duas redes iguais se distinguem pelo lado e pela borda | javadoc de `HostCore` | compila em `RedPowerHostKit.TwoNetworksCore` |
| 14 | O núcleo ouve cada cobertura que entra ou sai e cada aviso ao bloco; as 63 posições em volta são avisadas a cada mudança de cobertura, e a pedido do núcleo | `HostCore.coverChanged`, `neighbourChanged`; `notifyAround` | `line14TheCoreHearsOfTheCoversAndMayTellAround`, `aCoreThatLostTheBlockBelowLeavesTheCovers` |
| 15 | Seis avisos distintos: colocado, carregado, descarregado, removido, levantado e pousado; descarregar não é remover | `HostCore.placed`, `loaded`, `unloaded`, `removed`, `lifted`, `landed` | `aSwapSendsTheExactNotices`, `line15UnloadIsNotRemoval`, `line15AFakeThatLeavesOnSetRemovedIsCaught`, `line15DataWrittenInPlaceIsALoad`, `line15DataWrittenInPlaceLightsAgain`, `line15DataWithoutTheCoreIsARemoval` |
| 16 | Tique, gravação e dados para o cliente por núcleo | `HostCore.tick`, `save`, `load`; `MicroHostBlock.coreTicker` | `line16TheCoreTicksIsSavedAndReachesTheClient` |
| 17 | O bloco todo é salvo sem posição, sai sem soltar nada e volta igual em outro lugar | `lift`, `MicroHostSwap.land` | `aMovedCoreIsLiftedAndLandedAndNeverRemoved` (M), `aBlockEntityIsLiftedOnlyOnce` (M) |
| 18 | As coberturas são desenhadas primeiro e o núcleo depois, com as faces tampadas, ocas e livres prontas; tudo sai só dos dados salvos, e por isso se desenha fora do lugar | `CoreRenderData`, `Lifted.renderData`, `MicroModels.CoreGenerator` | `line18TheDrawingIsTheSameOutOfPlace` (M) |
| 19 | A luz é a do núcleo | `HostCore.light`, `MicroHostBlock.LIGHT` | `line19TheLightIsTheCores`, `theLightLandsWithTheCore` (M) |
| 20 | Para a moldura, cobertura (1/8) e painel (mais grosso) são coisas diferentes: `faceState` diz os oitavos | `FaceState.eighths` | `line20ACoverAndAPanelAreDifferent` (M) |
| 21 | Um tipo novo não edita `MicroHostBlock` nem `MicroHostBlockEntity` | os quatro pontos acima | o núcleo falso está todo em `RedPowerHostKit` |

**A ordem de uma troca**, e de levantar e pousar (`C/CoverLib.java:929-942,944-977`): o bloco muda calado, a entidade nova recebe as coberturas e o núcleo, o núcleo ouve o seu aviso, e só então os vizinhos. O cliente recebe o bloco e, depois, os dados; ele não prevê troca nenhuma.

**O que o hospedeiro guarda.** As caixas, a colisão, a luz e o que se desenha são calculados uma vez por mudança. Um núcleo que muda algo disso chama `coreChanged()`; o giro pela chave de fenda já chama. O desenho pronto das coberturas é o mesmo com qualquer núcleo ou sem nenhum.

**Descarregar.** O aviso vem antes de o chunk ser salvo. Um comando que reescreve os dados de um bloco no lugar conta como descarregar e carregar, e a luz do bloco acompanha; se os dados novos não têm núcleo, o que estava ouve `removed`, e não `unloaded`. Um bloco trocado por algo que pula todos os avisos do jogo (`/setblock … strict`) não avisa ninguém.

**Em aberto:**

- as **rachaduras** da quebra de um núcleo não são desenhadas; só as das coberturas são. No fio é assim também no original; na porta e na peça sem fio falta conferir **(a verificar)**. O contorno já é o da parte mirada;
- ao pousar, o núcleo é perguntado na hora se fica: quem move vários blocos juntos pousa antes o que apoia, ou os pousa todos antes de avisar. É assunto da execução das molduras.

## Nomes e busca

- O nome do item é o da forma com o nome do bloco do material no meio: "Laje de Mármore". São 31 chaves, `item.good-old-times.microblock.<forma>`. Um material desconhecido mostra o seu id.
- Só têm nome sem número as placas de 1, 2 e 4 oitavos (cobertura, painel e laje, inteiras ou ocas). As outras formas dizem a espessura; a coluna diz o lado, que é o dobro do número da forma: `column_1` é a "Coluna (2/8)", feita da "Tira (2/8)".
- Os microblocos não estão em aba nenhuma do modo criativo. A busca acha os 1.829 (31 formas em 59 materiais), na ordem da tabela de materiais.
- A tabela de saque do bloco é vazia: o que cai são as peças, e quem as conhece é o código.

## Diferenças

- **Agachado, sem lugar para a peça.** Em 1.2.5 o bloco clicado ainda agia (o baú abria), porque o jogo de então não olhava se o jogador estava agachado. Hoje nada acontece, como com qualquer item.
- **Criativo.** O original solta o item da peça também no criativo; aqui, nada cai.
- **Escolher bloco.** Em 1.2.5 o jogo só conhecia o número do bloco e não sabia dizer a peça (`Minecraft.java:1779-1812`). Era um limite de então, não uma regra.
- **Criatura no caminho.** O original mede a caixa que o bloco compartilhado teve por último, de outra peça em outro lugar. Aqui se mede a da peça nova.
