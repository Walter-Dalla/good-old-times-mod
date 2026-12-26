# RedPower 2: fios e cabos

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `W/` = `RedPowerWiring-2.0pr5b2/eloraam/wiring/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

São quatro tipos de fio: liga vermelha, isolado (16 cores), cabo agrupado (sem cor e 16 cores) e liga azul. Três deles existem também encapados. O cabo de fita do computador é um quinto, com seção própria. As regras são Java puro em `com.goodoldtimes.redpower.wiring`; o mundo entra por `WireWorld` e o bloco é o dos microblocos (`redpower-2-hospedeiro.md`), com o núcleo `WireCore`.

## Ligação

### Lugares

Um fio deitado numa face oferece quatro bordas. Um fio encapado oferece os seis centros. São 24 bordas e 6 centros por bloco, numerados por `WireMask`: face × 4 + giro, e 24 + face.

Dois fios se ligam quando os dois oferecem o mesmo lugar e as classes combinam (`SignalEngine.joined`, `WireClass.joins`). Todos os fios de um bloco são um fio só, mesmo em faces que não se tocam: a força é uma.

### Classes

| Classe | Quem é | Liga com |
|---|---|---|
| 0 | redstone do jogo, portas e células de matriz | 0, 1, qualquer isolado, 65 |
| 1 | liga vermelha | 0, 1, qualquer isolado, 65 |
| 2 a 17 | isolado, uma por cor | 0, 1, a mesma cor, qualquer cabo, 65 |
| 18 | cabo sem cor; lado de cabo do transceptor | qualquer isolado, qualquer cabo |
| 19 a 34 | cabo de cor | qualquer isolado, 18, a mesma cor |
| 64 | liga azul | 64, 65 |
| 65 | máquina azul (ainda sem bloco) | 0, 1, qualquer isolado, 64, 65 |
| 66 | cabo de fita e peças do computador | 66 |

Duas cores de isolado nunca se ligam, nem duas cores de cabo. Um isolado de qualquer cor entra em qualquer cabo e usa nele o canal da sua cor.

### Coberturas e cantos

| Caso | O que acontece |
|---|---|
| Vizinho reto | liga borda com borda, ou centro com centro |
| Canto interno (duas faces do mesmo bloco) | é o mesmo fio |
| Canto externo | o fio contorna se o bloco do canto é ar, água ou só coberturas (`WireWorld.cornerOpen`). Lava, tocha e qualquer outro bloco fecham |
| Porta depois de um canto | não liga: portas não contornam cantos |
| Cobertura numa face | corta todas as bordas que saem por aquela face, mesmo sendo oca |
| Tira numa aresta | corta as duas bordas daquela aresta |
| Coberturas no bloco do canto | fecham a passagem (`WireMask.closesCorner`). Em quatro das faces, cantos e tiras que parecem fora do caminho também fecham: é a conta do original (`C/RedPowerLib.java:470-490`), mantida |
| Canto fechado de um lado só | cada ponta pergunta por si. Um fio pode ler o outro sem ser lido |
| Fio encapado | cobertura cheia fecha o centro daquela face. A oca deixa passar; com a de 4/8 só resta o eixo que passa por ela |

As regras dos lugares estão em `WireMask.offered` (`W/TileWiring.java:75-153`).

## Sinal

### Por tipo

| | Liga vermelha | Isolado | Cabo | Liga azul |
|---|---|---|---|---|
| Canais | 1 | 1, e o da sua cor num cabo | 16, um por cor | nenhum |
| Lê alavanca, pó e outras fontes | sim | sim | não, só de fios | não |
| Lê e alimenta o bloco em que se apoia | sim, com força forte | não | não | não |
| Alimenta os blocos dos lados | sim, fraco | sim, fraco | não | não |
| Avisa quando muda | as 63 posições a até 3 passos | as 63 posições | só os vizinhos ligados | não muda |
| Altura × largura, em 1/16 | 2 × 2 | 3 × 4 | 4 × 6 | 3 × 4 |
| Pode ser encapado | sim | não | sim, sem cor | sim |

A tabela é o `WireKind`.

### Força

- Junto da fonte a força é 255. Cada fio seguinte tem 1 a menos. A linha acende até 255 fios.
- Tudo acontece no mesmo tique, qualquer que seja o tamanho da linha.
- O pó conta pelo nível. Pó em 15 deixa 14 no primeiro fio, e a linha apaga depois de 14 fios.
- Um fio aceso devolve 15 à redstone do jogo. Ao pó ele só dá sinal com força acima de 15 (`WireCore.weakPower`; `W/TileRedwire.java:27-40`).
- Para alimentar um bloco basta o fio apontar para ele, sem desenho de ligação: uma lâmpada ao lado de um fio que não liga com ela acende.

Quem calcula é `SignalEngine`. Ele acha a rede, parte das fontes mais fortes e escreve a força de cada fio. Nada além da força de cada bloco é salvo: não há objeto de rede. Quando a força salva já combina com os vizinhos, nada é recalculado. Enquanto calcula, os fios respondem 0 ao jogo (`SignalEngine.searching`), para nenhum se alimentar de si mesmo.

### Manias mantidas

- **O cabo que perde a fonte mais forte vai a 0.** Se há outra, mais fraca, ele só a pega no próximo aviso que receber.
- **Um par de faces opostas espera.** Quando sobra só um fio no chão e outro no teto, o par inteiro cai no próximo aviso, não na hora (`WireCore.unheld`).
- **O vizinho de uma face caída espera.** Se um fio de face cai e outro continua no bloco, quem era alimentado só pela face caída fica como estava até o próximo aviso. Quem cai só avisa em volta se a força mudou.

### Diferenças

- **Sem apagão de um instante** (decisão do dono, 2026-12-22). Com duas fontes na linha, tirar uma fazia o original, em certas posições, mostrar o fio apagado a um vizinho e acender de novo no mesmo tique. Aqui o vizinho só vê o resultado.
- **Laços sempre apagam** (decisão do dono, 2026-12-25). Veja abaixo.
- **Um fio nunca carrega um chunk** (decisão do dono, 2026-12-25). O original carregava o vizinho ao procurar a fonte (`C/CoreLib.java:59-61`). Aqui o sinal que veio de um chunk ausente fica guardado: o fio, a porta ou a peça sem fio que o recebia continua como estava, mesmo que um bloco vizinho o avise (`WireWorld.held`). No fim do tique em que o chunk chega a linha é calculada de novo, e só uma mudança de verdade é avisada (`WireWorld.healBorders`). Ir embora e voltar não conta no contador nem troca o biestável. O que vem de chunks carregados não fica guardado: tirada a fonte, apaga na hora. Se a fonte carregada dava mais do que a ausente, a linha também apaga na hora, e a ausente só volta a valer quando o seu chunk chega.
- **Na beira de um chunk ausente** nada nosso o carrega. Dentro do evento de um chunk que chega ou sai, nada do mundo é lido: cada fio ou porta a até 2 blocos da borda guarda de onde veio o seu sinal (`Feeds`, só em memória). Um fio lido do disco não sabe: guarda o sinal pelos lados em que estava ligado, e pelo bloco onde se apoia só se nenhum outro lado podia ser a fonte; na dúvida, apaga. Um bloco do jogo é consultado por `LoadedLevel`, que só mostra chunks presentes; se a resposta dependia do ausente, vale a anterior, e o pó responde pelo próprio nível e forma. Um bloco do jogo que olharia para o chunk ausente só recebe o aviso quando ele chega (`WireWorld.tell`). Essa espera não sobrevive ao fechamento do mundo.

## Fronteira com a redstone

O que um bloco do jogo oferece ao fio está em `WireWorld.offeredBy`, e o que ele dá, em `WireWorld.outside`. As regras seguem `C/RedPowerLib.java:388-438`; os blocos que não existiam estão decididos na tabela. O cabo e a liga azul ficam fora: nenhum bloco do jogo se liga a eles.

| Bloco | Regra |
|---|---|
| Pó | vira-se para a liga vermelha e para o isolado, por todos os lados; nunca para o cabo e a liga azul. Conta pelo nível, aponte para onde apontar |
| Alavanca, botão, tocha e outras fontes | ligam por todos os lados e valem 255 |
| Repetidor | só na frente e atrás, com o fio no chão |
| Comparador | igual ao repetidor (decisão do dono, 2026-12-22). De lado ele não leria nada do fio, então o desenho não promete a ligação |
| Sinal fraco | vira cheio (decisão do dono, 2026-12-22). Um comparador em 1 acende a linha com 255, como toda fonte no original (`W/TileRedwire.java:89-95`) |
| Observador | liga só na face de trás, por onde dá sinal. Olhar para um fio não o dispara: a força fica na entidade de bloco, não no estado |
| Pistão | todos os lados, menos o que empurra. Um pistão em movimento só liga pela base, enquanto recolhe |
| Ejetor e liberador | todos os lados |
| Bloco sólido embaixo da liga vermelha | o fio lê o sinal forte que chega ao bloco pelos outros cinco lados. O pó e os nossos fios não contam ali, ou o fio se seguraria sozinho. Sólido é o que o jogo chama de condutor (`isRedstoneConductor`) |
| Bloco cheio de coberturas | não passa sinal forte |

O isolado ignora o bloco em que se apoia. Os demais blocos respondem ao fio o mesmo que respondem ao pó.

### Laços de pó

Um fio, o bloco em que ele se apoia e uma trilha de pó de volta ao fio formam um laço. No original, tirada a fonte, ele ficava aceso ou apagado conforme a posição dos blocos. Aqui **sempre apaga**: laços de fio, de pó e de células de matriz, por uma rede só ou por várias.

Como é feito:

1. Uma rede perde força e só o pó ainda a segura. O `SignalEngine` a leva a 0.
2. `WireWorld.settleDust` refaz em silêncio o nível do pó em volta e das suas trilhas inteiras. As outras redes que esse pó segurava caem junto.
3. O que tem fonte própria acende de novo, dentro da mesma conta. Ninguém vê piscar.
4. Só então os vizinhos são avisados, uma vez cada.

Falta o caso em que a fonte some do lado do pó. O pó do laço não muda e não avisa ninguém. Para achá-lo:

- um fio com força de 1 a 14 toma nota quando é um pó que lhe pergunta o sinal (`WireWorld.noteAsked`);
- `DustNoticeMixin` conta ao `WireWorld` que um pó perdeu nível, foi tirado, ou recebeu um aviso e continuou aceso. O mixin não muda o pó. Só conta o pó a até dois chunks de um fio, uma porta ou uma peça sem fio;
- no fim do tique, `WireWorld` sobe desse pó até o mais forte da trilha e pergunta quem o alimenta. O fio achado vai para `SignalEngine.settle`, que refaz a rede.

Por isso esse laço apaga no fim do tique. Um fio que mudou no próprio tique espera o seguinte. O pó a até 2 blocos de um chunk não carregado mantém o nível até o chunk chegar. Um laço salvo aceso apaga ao carregar.

## Colocação e apoio

`WireItem` põe o fio na frente do bloco clicado, na face que toca nele. Um bloco guarda um só tipo e uma só cor de fio, até seis faces. Um par de faces opostas sozinho é recusado (`WireCore.canAdd`). O fio entra num bloco que só tem coberturas.

Quem segura está em `WireSupport.holds`:

| Segura | Não segura |
|---|---|
| cubo inteiro e opaco, laje dupla | vidro, folhas, pedra luminosa, dinamite e explosivos do IC2 |
| topo da laje de cima e da escada invertida | a face de baixo de laje e de escada |
| costas da escada | os outros lados da escada |
| os quatro lados da terra arada | o topo da terra arada |
| pistão, menos pela face que empurra, mesmo recolhido | a face que empurra |
| pistão em movimento e chunk não carregado | |
| gerador de criaturas, ponto de controle da Portal Gun, espuma, cabo do IC2 com espuma, topo e base do andaime do IC2 | cabo do IC2 sem espuma |
| face coberta por microblocos cheios e opacos | cobertura oca ou de vidro |

A recusa do vidro e das faces abertas foi confirmada pelo dono (2026-12-22): o pó de hoje aceita algumas delas, o fio não.

Sem apoio, cai só o fio daquela face, como item. As coberturas ficam. A caixa de mira é a face inteira, com a altura do fio, e o fio não tem colisão. A quebra é rápida, com dureza 0,1.

## Fios encapados

- `JacketItem` põe o fio no meio do bloco. Ele não precisa de apoio e tem colisão: um cubo de 8/16.
- O clique tenta primeiro o bloco clicado, se é um bloco de microblocos com o meio livre. Depois, o da frente.
- Vale para liga vermelha, cabo sem cor e liga azul.
- A capa pode ser de qualquer material dos microblocos, menos vidro. Há um item por tipo; o material vai no componente `good-old-times:microblock`, como a cobertura fina de que a capa é feita, e aparece no nome.
- Convive com fios de face do mesmo tipo. Das coberturas cheias, só a de 1/8 cabe junto. As ocas cabem todas quando não há fio de face; com ele, só as de 1/8 e 2/8.
- No criativo aparecem só na busca.

## Fio de liga azul

Por enquanto só se liga: não tem canal, não lê nem dá sinal. A eletricidade azul fica para uma parte seguinte.

## Cabo de fita

É o cabo que une as peças do computador. O original o traz no módulo de controle (`RedPowerControl-2.0pr5b2/eloraam/control/`: `TileRibbon`, `MicroPlacementRibbon`, `RenderRibbon`).

- Coloca-se, cai e contorna cantos como os outros fios, e divide o bloco com coberturas.
- Liga-se só à classe 66: outro cabo de fita ou uma peça do computador.
- Não tem cor nem canal. Não lê alavanca nem pó, e não alimenta nada.
- Não pode ser encapado.
- É desenhado com 1/16 de altura e 8/16 de largura. A caixa de mira tem 2/16 (`WireKind.aimHeight`), porque o original não a mudou.
- O desenho vem da folha do computador, `textures/block/redpower/control.png`.
- Receita: 3 fios de cobre fino em coluna dão 8. Não volta a lingote na fornalha de liga.

O que passa por ele é o barramento do computador, que não é um sinal: a força desses fios não existe.

Um bloco comum, sem coberturas, também pode ser um nó da rede de fios: a sua entidade de bloco implementa `WireWorld.PlainNode` e chama `WireWorld.plainNodeChanged` quando é posta, sai ou muda o que oferece. Enquanto responde `null`, os fios a tratam como um bloco qualquer do jogo.

## Formato salvo

Sob a chave do núcleo: tipo, cor, faces, capa, força (um número por fio: o encapado guarda um só, o cabo em feixe guarda 16) e as duas máscaras de ligação. Um tipo ou uma cor que esta versão não conhece vira um núcleo vazio: some no próximo aviso e as coberturas ficam.

## Desenho

`WireGeometry` (Java puro) diz as caixas, o desenho de cada face e a luz. `WireDraw` as põe no chunk e `WireItemModel` desenha o item. A folha é a do original, `textures/block/redpower/wiring.png`.

- A liga vermelha vai do vermelho escuro (0,3) ao cheio (1,0) com a força.
- O isolado tem dois aspectos: apagado e aceso.
- O cabo não mostra sinal.
- A capa é um cubo do material, com o fio aparecendo nas saídas.
- A luz das faces é a do original: topo 1, lados 0,7, base 0,5, contadas a partir da face em que o fio se deita. Não há sombra nos cantos.
- O lado encostado no apoio não é desenhado, então falta quando visto através do vidro. É assim no original.
- O item aparece como um fio ligado nos quatro lados, com a liga vermelha acesa. O encapado aparece com as seis saídas.

**Diferença:** o pó de quebra usa o desenho do próprio tipo de fio; o do original não seguia o tipo.

## Receitas

| Resultado | Receita |
|---|---|
| 12 fios de liga vermelha | 3 lingotes de liga vermelha em coluna |
| 12 isolados de uma cor | 3 lingotes de liga vermelha em coluna, lã da cor dos dois lados |
| 12 fios de liga azul | 3 lingotes de liga azul em coluna, lã de qualquer cor dos dois lados |
| 2 cabos agrupados | 5 isolados da mesma cor em cruz, linha nos quatro cantos |
| 1 cabo de cor | cabo sem cor, corante e papel |
| 1 isolado ou cabo de outra cor | um de cor diferente e o corante |
| 4 fios encapados | lingote de liga vermelha rodeado de 8 coberturas finas de um só material |
| 4 fios de liga azul encapados | o mesmo, com lingote de liga azul |
| 1 cabo encapado | o mesmo, com um cabo sem cor |

As três últimas são uma receita só, `JacketRecipe`.

Na fornalha de liga os fios voltam a ser lingote: 4 fios (liga vermelha, isolado, encapado ou liga azul) dão 1, e 8 cabos dão 5. Os encapados derretem um material por vez.

## O que não foi copiado

- **O defeito do pistão como apoio.** O original compara a face do pistão com a coordenada X do bloco (`C/RedPowerLib.java:141-142`), então o apoio dependia do lugar no mundo. Aqui conta a face.
- **O apagão de um instante** e os **laços que dependem da posição**, descritos acima.

## Como é conferido

| Caso de `tools/oracle/run.sh` | O que compara com o original |
|---|---|
| `redpower-wire` | a tabela de classes, os lugares que cada bloco oferece, os cantos e a força de cada fio depois de cada acontecimento |
| `redpower-wire-draw` | as caixas, o desenho e a luz das faces |

No jogo: `RedPowerWireGameTests` (fios, apoio, encapados, chunks), `RedPowerWireRedstoneGameTests` (fronteira com a redstone e laços) e `RedPowerVisitGameTests` (chunks que saem e voltam).
