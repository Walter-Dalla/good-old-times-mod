# BuildCraft: pedreira

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-factory-3.1.5/` (a pedreira e o braço) e `buildcraft-client-A-core-3.1.5/` (a planta da moldura e o robô que a monta). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.buildcraft.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `QuarryArea` (a caixa, a moldura, os chunks), `QuarryFrameBuild` (a fase da moldura), `QuarryScan` (o próximo bloco a cavar), `QuarryArm` (o braço e o ciclo de escavação) e `DigKind` (como cada bloco é tratado). O reservatório de MJ é o `MjBuffer` de `docs/modpack/buildcraft-energia.md`. No mundo: `QuarryBlock` e `QuarryBlockEntity` (a pedreira, que liga essas regras ao nível) e `FrameBlock` (a moldura), em `com.goodoldtimes.buildcraft`.

## Colocação e caixa

A pedreira trabalha numa **caixa** de 11 x 5 x 11 blocos (largura x altura x profundidade). A frente do bloco fica virada para o jogador; a caixa fica do lado oposto, encostada na pedreira e centrada nela:

| Jogador olhando para | x mínimo | z mínimo |
|---|---|---|
| +X (leste) | x + 1 | z - 5 |
| -X (oeste) | x - 11 | z - 5 |
| +Z (sul) | x - 5 | z + 1 |
| -Z (norte) | x - 5 | z - 11 |

A base da caixa fica na altura da pedreira; o topo, 4 blocos acima. A pedreira não fica dentro da caixa.

A **moldura** ocupa as bordas da caixa: o anel da camada de baixo, o anel da camada de cima e os quatro pilares dos cantos. Na caixa padrão são **92** dos 605 blocos. O que a pedreira cava é o interior dos anéis: 9 x 9 = **81 colunas**.

A caixa padrão vale quando a pedreira não encontra marcos de terreno ligados ao lado dela. Com marcos, a caixa é a deles, onde estiver (a direção do jogador não a move); se tiver menos de 3 de largura ou de profundidade, volta a padrão, e se tiver menos de 5 de altura, o topo sobe até 4 blocos acima da base. Ver `buildcraft-marcos.md` § Caixa da pedreira. A caixa escolhida é salva com a pedreira.

## Fase da moldura

Antes de cavar, a pedreira esvazia a caixa e monta a moldura, um bloco por vez.

**Duas listas** de todos os blocos da caixa são percorridas, cada uma **uma vez**:

1. **Limpeza**, da camada de cima para baixo, x e depois z dentro de cada camada. Um bloco entra quando está errado para a planta (numa posição de moldura, qualquer coisa que não seja moldura; nas outras, qualquer coisa que não seja ar) e **não é macio** (ver Os três tipos). Rocha-mãe e lava dentro da caixa também são limpas, como no original.
2. **Montagem**, da camada de baixo para cima, na mesma ordem x e z. Numa posição de moldura sem moldura, ela é colocada; em qualquer outra posição que não seja ar, o bloco vira ar. É aqui que somem os blocos macios que a limpeza pulou (água, plantas, camada de neve).

Limpar e esvaziar **não dão itens**: o bloco some, como no original.

A lista é andada uma vez só: a água que volta a correr para dentro da caixa depois que sua posição passou fica lá. Um bloco que a limpeza enfileirou é lido de novo na hora de agir; se já está certo (alguém o tirou), a ação é descartada.

**Energia.** O reservatório da pedreira nesta fase recebe no mínimo 25 MJ, no máximo 25 por golpe, trabalha a partir de 25 e guarda até 7000. Cada tique de trabalho gasta **exatamente 25 MJ** (sem 25 MJ, nada acontece) e, se a fila tem menos de **20** ações, a próxima posição que precisa de trabalho entra nela; as posições que não precisam de nada são puladas de graça na mesma chamada. Os 25 MJ são gastos mesmo com a fila cheia. Todo tique com 25 MJ guardados é de trabalho: a latência de 20 tiques que o código da pedreira pede não vale, porque o sistema de energia do modpack (`PneumaticPowerFramework`, em `buildcraft.cfg`) a zera. A passagem da lista de limpeza para a de montagem consome uma chamada.

**A espera.** Em todo tique em que a fila não está vazia, a espera anda: se está em 0, passa a valer `20 - tamanho da fila + 2`; senão, desce 1. A primeira ação da fila é feita no tique em que a espera chega a 0. Com uma ação na fila, ela sai 21 tiques depois; com a fila cheia, uma ação a cada 3 tiques.

A fase termina quando as duas listas foram percorridas e a fila está vazia. Então o reservatório passa aos valores da escavação.

## Fase de escavação

### Ordem

A busca vai de 3 blocos acima da pedreira até a **altura mínima do mundo**. Em cada camada:

- camada de altura par: x da primeira coluna para a última; ímpar: da última para a primeira;
- dentro de cada x, z para a frente quando x (contado a partir da primeira coluna da área) e a camada têm a mesma paridade, senão para trás.

A paridade usa o resto sempre positivo (`Math.floorMod`), então abaixo de zero o zigue-zague continua igual.

### Os três tipos

Cada bloco é de um de três tipos (`DigKind`):

| Tipo | Quais | Na escavação | Na moldura |
|---|---|---|---|
| Bloqueante | rocha-mãe, lava (parada ou corrente), todo bloco que não se pode quebrar | fecha a coluna: nada abaixo dele é cavado | limpo, se estiver na caixa |
| Macio | ar, plantas substituíveis, camada de neve, todo fluido menos lava | pulado | pulado na limpeza, vira ar na montagem |
| Sólido | o resto | cavado | limpo |

O primeiro bloco sólido encontrado é o alvo. Se na chegada o alvo virou bloqueante (lava escorreu para lá), a coluna é fechada, como uma busca nova faria.

### Energia e velocidade

Nesta fase o reservatório recebe no mínimo 30 MJ, no máximo 200 por golpe, trabalha a partir de 50 e guarda até 7000.

Num tique de trabalho sem movimento pendente, a pedreira pede o próximo alvo e manda a **cabeça do braço** para **um bloco acima** dele. A direção no plano XZ é fixada nesse momento, a partir de onde a cabeça está.

Em todo tique com movimento pendente, o braço tenta tirar `2 + guardado / 1000` MJ do reservatório (tudo ou nada). Se tirou, a cabeça anda `0,015 + tirado / 200` blocos no plano XZ, ao longo da linha fixada, e metade disso na vertical. Cada eixo encaixa no alvo quando fica mais perto que o dobro do passo. Com o reservatório cheio (7000 MJ) o passo é de cerca de 0,06 bloco por tique; quase vazio, 0,025. A cabeça parte de cima do primeiro canto interno da caixa, 2 blocos abaixo do topo da moldura.

Ao chegar, se o bloco ainda é sólido, os itens que ele daria saem pela saída da máquina e o bloco vira ar. No tique de trabalho seguinte, a busca continua.

Sem alvo, a cabeça volta para casa (`x mínimo + 4,75`, altura da pedreira + 2, `z mínimo + 4,75` na caixa padrão; a fórmula do original usa a profundidade da caixa nas duas coordenadas) e a pedreira fica **inativa**: para de pedir energia e não volta a cavar.

## Saída

Os itens de cada bloco cavado vão, nesta ordem, para um inventário vizinho, para um cano vizinho, ou são jogados no mundo em cima da pedreira (um ponto ao acaso dentro do bloco, meio bloco acima, com um impulso para cima).

## O que é salvo

A caixa, a fase, as posições nas duas listas da moldura, a fila e a espera, o ponto de retomada da busca e as colunas fechadas, o alvo, a posição e o destino da cabeça (com a direção fixada) e o MJ guardado. Um conserto da moldura salvo no meio guarda os dois lados: as listas da moldura e o braço que espera.

## Chunks carregados

Escolha do dono do projeto (2026-12-13), diferente da 1.2.5, onde a pedreira não mantinha chunk nenhum carregado e parava longe do jogador.

Enquanto **trabalha** (fase da moldura, ou escavação com blocos ainda por achar, até a cabeça voltar para casa) e não fica 5 minutos sem energia, a pedreira segura um tíquete de chunk do tipo `quarry` em cada chunk que a caixa toca e no seu próprio. O tíquete tem raio 2: o chunk fica no nível 31, com entidades e blocos ativos, o mesmo nível dos chunks forçados do jogo; os anéis em volta também carregam (o primeiro ainda processa blocos, então um motor ou cano logo depois da borda continua andando). O tipo não expira e é salvo com o mundo.

1. **Colocada.** No primeiro tique, já com a caixa definida, os tíquetes são postos; depois são postos de novo a cada 100 tiques enquanto ela trabalha. Pôr de novo não duplica nada (o jogo guarda um tíquete por tipo e nível em cada chunk) e devolve o chunk a uma pedreira cuja vizinha, ao terminar, tirou o tíquete que as duas dividiam.
2. **Terminou.** Quando a busca não acha mais alvo e a cabeça chega em casa, os tíquetes saem.
3. **Quebrada.** Ao ser removida, os tíquetes saem (a moldura fica). Descarregar o chunk não tira nada.
4. **Sem energia.** Depois de 6000 tiques seguidos (5 minutos) sem receber MJ e sem fazer trabalho nenhum, os tíquetes saem (decisão do dono do projeto de 2026-12-22). Só os tíquetes mudam: a fase, a cabeça e as listas ficam como estavam. No primeiro tique em que chega MJ de novo, a contagem zera e os tíquetes voltam. Sem os tíquetes, a pedreira só processa com um jogador por perto, então a energia que volta longe do jogador não a acorda. A contagem não é salva: um mundo recarregado dá à pedreira parada mais 6000 tiques com os chunks carregados.
5. **Mundo recarregado.** Os tíquetes salvos carregam os chunks com o mundo; no primeiro tique a pedreira os põe se ainda trabalha e os tira se não.

Num tique em que algum desses chunks não está carregado (logo depois de posta ou do mundo recarregado, ou quando uma vizinha tirou um tíquete dividido), a pedreira **espera**: não anda a moldura nem a escavação, só o reservatório enche e perde, e ela põe os tíquetes de novo na hora. Assim nenhuma posição é pulada nem coluna fechada por estar fora de alcance; as listas da moldura e a busca andam uma vez só e são salvas.

Uma caixa dada por marcos de terreno (`buildcraft-marcos.md` § Caixa da pedreira) chega a 64 x 64 blocos: até 25 chunks com tíquete (16 se alinhada às bordas dos chunks), mais os anéis em volta, contra no máximo 4 da caixa padrão de 11 x 11.

Limite conhecido: uma pedreira apagada sem passar pela remoção do bloco (um chunk editado fora do jogo) deixa seus tíquetes para trás.

## Diferenças

- **Chunks carregados.** Enquanto está ativa, a pedreira mantém carregados os chunks da sua caixa e o seu próprio, por decisão do dono do projeto de 2026-12-13, e os solta depois de 5 minutos sem energia, por decisão de 2026-12-22. Na 1.2.5 ela não mantinha nenhum: longe do jogador, parava. Ver Chunks carregados.
- **Profundidade.** A busca desce até a altura mínima do mundo atual, não até a altura 0 da 1.2.5.
- **Ponto de retomada.** O original refazia a busca do topo a cada bloco. Aqui ela continua logo depois do último alvo, então as camadas já esvaziadas não são lidas de novo. Consequência: um bloco que volta a ficar sólido atrás desse ponto (areia que cai, algo colocado) só é encontrado quando a pedreira começa uma busca nova (recarregada sem ponto salvo, ou reiniciada).
- **Moldura refeita ao recarregar só quando falta peça.** Na 1.2.5, cada carregamento criava um construtor novo da moldura, então toda pedreira recarregada voltava à fase da moldura: repunha as peças que faltavam, limpava a caixa e só então retomava o braço. Aqui, por decisão do dono do projeto de 2026-12-22, uma pedreira salva na fase de escavação confere as posições da moldura no primeiro tique em que todos os chunks da caixa estão carregados. Se alguma não tem o bloco de moldura, ela volta à fase da moldura, com a energia e a limpeza dessa fase, e no fim o braço continua da posição, do alvo e do ponto de busca salvos; com a moldura inteira, vai direto ao braço. Vale também para a pedreira que já terminou, como no original: ela conserta a moldura e volta a ficar inativa. Uma moldura quebrada com a pedreira carregada continua quebrada até o próximo carregamento.
- **Sem entidades.** O braço, o contorno da caixa e o robô que monta a moldura são desenhados a partir do estado sincronizado do bloco, não como entidades. O feixe do robô é o laser de energia do original: a cor segue a fila de ações, de `energy_laser_1` a `energy_laser_4`, pela média dos últimos 100 tiques de `tamanho da fila / 20 x 4` (até 1, até 2, até 3, acima de 3), e a textura corre ao longo do feixe. Com até cerca de 1,4 MJ por tique a fila é curta e a cor é a mais fraca. Sem ação na fila não há feixe. **Diferença** (2026-12-23): a textura avança por tempo, um passo a cada 3 tiques, como no laser de montagem; no original o passo era a cada 10 quadros desenhados, e a velocidade dependia da taxa de quadros.
