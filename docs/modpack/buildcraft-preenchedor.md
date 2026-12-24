# BuildCraft: preenchedor

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-builders-3.1.5/` (o preenchedor e os seus padrões) e `buildcraft-client-A-core-3.1.5/` (as duas rotinas comuns aos padrões, os blocos macios e inquebráveis, o registro das receitas de padrão e os modos de máquina). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.buildcraft.builders`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `FillerCells` (o mundo em volta do preenchedor, como os padrões o enxergam; a entidade de bloco o implementa), `FillerPattern` (os seis padrões), `FillerRecipes` (a grade que escolhe o padrão) e `FillerRule` (o trabalho, a energia e os modos).

## Células

Os padrões perguntam três coisas de cada célula:

- **Macia**: conta como vazia. Ar e os blocos que a entidade de bloco declara macios; na 3.1.5, grama alta, camada de neve e água (parada ou correndo).
- **Inquebrável**: nunca quebrada por um padrão. Rocha-mãe e lava (parada ou correndo).

No jogo atual (`FillerBlockEntity`), macios são: ar, grama baixa, samambaia, grama alta, samambaia alta (a grama alta da 1.2.5 era um bloco só, com grama, samambaia e arbusto seco; as formas altas de hoje entram com elas, o arbusto seco não), camada de neve e água. Inquebráveis: rocha-mãe, lava e todo bloco que não se quebra (barreira, bloco de comando: blocos que a 1.2.5 não tinha). Uma célula num chunk que não está carregado não é macia nem quebrável.
- O resto é um bloco comum.

**Colocar** o material põe um bloco na célula do jeito que um jogador poria: o original usa o item na face de cima da célula de baixo. **Quebrar** solta os itens que o bloco solta e deixa ar.

## Uma chamada, um bloco

Cada chamada de um padrão faz **no máximo um bloco**: coloca um ou quebra um, e responde se o padrão terminou. Nenhum padrão guarda nada entre chamadas: cada chamada lê as células de novo, então um bloco tirado por alguém dentro de uma área já preenchida volta a ser preenchido.

Sem material, um padrão que ainda tem o que preencher acha a célula, não coloca nada e **não termina**.

## As duas rotinas

**Preencher** uma caixa: procura a primeira célula macia andando as alturas de baixo para cima, dentro de cada altura o x e dentro de cada x o z; coloca o material nela. Termina quando nenhuma célula da caixa é macia.

**Esvaziar** uma caixa: procura a camada mais baixa que tem um bloco nem macio nem inquebrável e quebra o **último** desses blocos dessa camada na ordem x e depois z. Termina quando não há nenhum. Rocha-mãe, lava e água ficam onde estão.

## Os padrões

| Número | Padrão | O que faz |
|---|---|---|
| 1 | Preencher (`FILL`) | Preenche a caixa toda. |
| 2 | Aplainar (`FLATTEN`) | Tapa os buracos sob o piso da caixa, depois esvazia acima dele. |
| 3 | Remover (`REMOVE`) | Esvazia a caixa. |
| 4 | Paredes (`WALLS`) | Preenche as seis faces da caixa. |
| 5 | Pirâmide (`PYRAMID`) | Camadas que encolhem um bloco de cada lado por altura. |
| 6 | Escada (`STAIRS`) | Uma escada que sobe (ou desce) a partir do lado do preenchedor. |

O número é o que a entidade sincroniza para a tela; 0 é nenhum padrão. Segue a ordem em que o original registrou as receitas.

### Aplainar

1. **Buracos.** Começa na altura logo abaixo do piso da caixa e desce. Em cada altura olha as colunas da caixa (x e depois z) que ainda estão abertas: um bloco não macio fecha a coluna para as alturas de baixo; uma célula macia é um buraco. A descida para na primeira altura sem buraco nenhum (ou na altura mínima). Se achou buraco, coloca o material no **último buraco da altura mais funda** e não termina. Assim o fundo é tapado antes do que está acima dele.
2. **Esvaziar.** Sem buraco, esvazia da altura do piso da caixa até a altura **128**, sem olhar o topo da caixa: tudo o que estiver acima do piso, dentro das colunas da caixa, até 128, é quebrado. Termina quando não há mais nada.

### Paredes

Preenche as seis faces da caixa, uma de cada vez, só passando à seguinte quando a anterior está cheia: o piso, a parede do x mínimo, a do z mínimo, a do x máximo, a do z máximo e o teto. Cada face é preenchida pela rotina de preencher. Numa caixa de 5 x 3 x 5 são **66** blocos (67 chamadas, a última só responde que terminou).

### Pirâmide

**Sentido.** Se o preenchedor está na altura do piso da caixa ou abaixo dela, a pirâmide começa no piso e sobe; senão começa no topo e desce (fica de cabeça para baixo).

Cada camada é preenchida inteira antes da seguinte; a primeira ocupa a caixa toda e cada nova camada entra **um bloco de cada lado**. Para quando o recuo passa da metade (arredondada para baixo) da largura ou da profundidade, ou quando sai da caixa. Numa caixa de 5 x 3 x 5: 25 + 9 + 1 = **35** blocos.

### Escada

O sentido (subir a partir do piso ou descer a partir do topo) segue a mesma regra da pirâmide. Uma camada por altura, cada uma preenchida inteira antes da seguinte; para quando a camada sai da caixa em altura ou quando a sua largura sai de 1 ... tamanho da caixa.

**Encostado numa face.** O preenchedor está exatamente um bloco fora de uma face lateral: x mínimo - 1, senão x máximo + 1, senão z mínimo - 1, senão z máximo + 1 (a primeira que bater vale; a outra coordenada não importa).

- **Subindo**: a primeira camada é a caixa toda; a cada altura, o lado voltado para o preenchedor recua um bloco. Os degraus sobem para longe do preenchedor.
- **Descendo**: a primeira camada (no topo) é a fileira de um bloco do lado do preenchedor; a cada altura abaixo, o lado oposto avança um bloco.

**Em diagonal.** Qualquer outra posição. O canto de referência é, em x, o x mínimo se o preenchedor está no x mínimo ou antes, o x máximo se está no x máximo ou depois; em z, o mesmo. Subindo, a primeira camada é a caixa toda e cada altura encolhe um bloco em x e em z, recuando a partir do lado do canto de referência; descendo, a primeira camada é um só bloco no canto de referência e cada altura cresce um bloco em x e em z a partir dele.

**Canto em 0.** Se uma coordenada do preenchedor fica estritamente entre o mínimo e o máximo da caixa (por exemplo, dois blocos fora da face do z mínimo, ou em cima da caixa), o canto de referência nessa coordenada fica em **0**, como no original. Ver Diferenças: no jogo, esse caso termina sem construir nada.

**Estado.** A escada **não guarda nada entre chamadas**: o sentido, as faixas e o canto de referência são recalculados a cada chamada a partir da caixa e da posição do preenchedor, como nos outros padrões.

## Grade de padrão

O preenchedor tem 36 espaços: os 9 de cima (0 a 8) são a grade de padrão, 3 x 3, e os 27 de baixo (9 a 35) são o material. A grade é lida como tijolo (o bloco de tijolos), vidro, vazio ou outra coisa; a quantidade não importa.

| Padrão | Linha de cima | Linha do meio | Linha de baixo |
|---|---|---|---|
| Preencher | tijolo tijolo tijolo | tijolo tijolo tijolo | tijolo tijolo tijolo |
| Aplainar | vazio vazio vazio | vidro vidro vidro | tijolo tijolo tijolo |
| Remover | vidro vidro vidro | vidro vidro vidro | vidro vidro vidro |
| Paredes | tijolo tijolo tijolo | tijolo vazio tijolo | tijolo tijolo tijolo |
| Pirâmide | vazio vazio vazio | vazio tijolo vazio | tijolo tijolo tijolo |
| Escada | vazio vazio tijolo | vazio tijolo tijolo | tijolo tijolo tijolo |

A grade precisa bater **célula por célula**: as seis receitas ocupam o 3 x 3 inteiro, então não há deslocamento (uma pirâmide uma linha acima não vale). Cada receita também vale **espelhada da esquerda para a direita** (só a escada muda com isso). Qualquer outra coisa numa célula, ou uma célula vazia onde a receita pede algo, não bate. As receitas são testadas na ordem da tabela; nenhuma grade bate com duas.

Código: `FillerRecipes`.

## Trabalho

Código: `FillerRule`. O reservatório de MJ é o `MjBuffer` de `docs/modpack/buildcraft-energia.md`, com os valores:

| Valor | MJ |
|---|---|
| Mínimo recebido | 25 |
| Máximo recebido | 100 |
| Ativação | 25 |
| Capacidade | 100 |
| Perda | 25 a cada 40 tiques |

A atualização do reservatório chama o trabalho em **todo tique** em que ele guarda ao menos 25 MJ, independentemente do resto (ver abaixo). O código do preenchedor pede uma espera de 10 tiques entre dois trabalhos, mas ela não vale, porque o sistema de energia do modpack (`PneumaticPowerFramework`, em `buildcraft.cfg`) a zera.

**Terminado.** O preenchedor nasce **terminado** e sem padrão; terminado e fora do modo Laço, ele não pede energia aos canos.

**Padrão.** Toda mudança na grade recalcula o padrão. Se o padrão é o mesmo, nada muda. Um padrão novo põe o preenchedor para trabalhar. Ficar sem padrão o deixa terminado, exceto no modo Laço.

**Tique.** Depois da atualização do reservatório:

1. Terminado: no modo Laço recomeça (deixa de estar terminado); em qualquer outro modo, para aqui.
2. Com **mais de 25 MJ** guardados (25 exatos não bastam), trabalha.

**Trabalho.** No modo Desligado, nada. Senão:

1. Tira **25 MJ**, inteiros ou nada; sem 25, para.
2. Se tem caixa, tem padrão e não terminou: segura o **primeiro espaço de material com itens** (de 9 a 35) e dá um passo do padrão (um bloco); o padrão diz se terminou. Sem material, o passo não coloca nada e não termina.
3. Se ainda guarda **mais de 25 MJ**, repete.

Os 25 MJ são tirados mesmo sem caixa, sem padrão ou já terminado: o que sobra no reservatório é queimado em passos vazios até ficarem 25 MJ ou menos. Exemplos passados em jshell: com 100 MJ, um tique coloca 3 blocos e deixa 25; com 60, coloca 2 e deixa 10; com 40 e já terminado, a atualização do reservatório tira 25 e deixa 15.

**Modos.** Uma ação de portão muda o modo: Desconhecido (o inicial), Ligado, Desligado, Laço. Ligado e Desconhecido trabalham igual. Desligado não trabalha e não pede energia. Laço recomeça sempre que termina, então uma área já pronta tem os buracos tapados de novo.

**Ativo** é não terminado e fora do modo Desligado. Ativo, o preenchedor pede **100 MJ** (o máximo recebido) aos canos de energia; senão, nenhum.

## O bloco

Bloco `good-old-times:filler` (`FillerBlock`, `FillerBlockEntity`, tela `FillerMenu`): metal, dureza 0,5. O clique abre a tela: a grade de padrão 3 x 3 em cima, os 27 espaços de material embaixo e o inventário do jogador, nas posições da tela da 3.1.5. Canos e funis só alcançam os espaços de material (9 a 35), para pôr e para tirar. Quebrado, solta o que guarda.

No primeiro tique (também depois de carregar, como no original), o preenchedor pergunta aos seis vizinhos por uma área (`buildcraft-marcos.md` § A área para as máquinas), toma a caixa do primeiro e tira os marcos do mundo; sem caixa, os passos de trabalho só gastam MJ. Como a pergunta se repete a cada carregamento, uma área ao lado troca a caixa salva: um marco de caminho encostado no preenchedor (que nunca sai do mundo) volta a dar, a cada carregamento, a caixa de um bloco só dele, e um marco de terreno posto ao lado de um preenchedor que já trabalha passa a valer no próximo carregamento. Assim no original. A grade é lida a cada tique; depois o reservatório se atualiza (e chama o trabalho de 10 em 10 tiques, se guarda 25 MJ ou mais) e então vem o tique do preenchedor (§ Trabalho).

Colocar: o material segurado é usado por um jogador falso na face de cima do bloco abaixo da célula; quando esse bloco também é substituível (ar, grama), na própria célula, para que o bloco caia nela como na 1.2.5. Quebrar: solta o que o bloco solta, sem ferramenta, e deixa ar.

O estado `active` do bloco acompanha **ativo** (§ Trabalho): a textura do topo e da base mostra se o preenchedor trabalha. Um portão vizinho vê o preenchedor como máquina (ativo) e as ações Ligado, Desligado e Laço mudam o modo.

## O que é salvo

Além dos itens (`Items`), da caixa (`box`, seis inteiros) e do MJ guardado (`mj`): se está **terminado** (`done`) e o **modo** (`mode`, pelo nome: `UNKNOWN`, `ON`, `OFF`, `LOOP`). O cliente recebe a caixa, o número do padrão (`pattern`, 0 sem padrão) e `done`. Um preenchedor salvo terminado continua terminado quando, ao carregar, reencontra o padrão da grade (só nesse primeiro recálculo; no modo Laço ele recomeça).

## Diferenças

- **Altura mínima do aplainar.** Os buracos são procurados até a altura mínima do mundo atual, não até a altura 0 da 1.2.5 (a mesma adaptação da profundidade da pedreira). A entidade de bloco a passa como `FillerCells.bottomY()`.
- **Teto do aplainar.** O esvaziar do aplainar vai até a altura 128, o número do original, e não até o topo do mundo atual: um morro acima de 128 sobrevive ao aplainar, como na 1.2.5. A entidade de bloco a passa como `FillerCells.topY()`.
- **Escada fora da caixa.** No original, a escada em diagonal de um preenchedor com uma coordenada estritamente entre o mínimo e o máximo da caixa era feita em volta da coordenada 0 do mundo, longe da caixa (exemplo passado em jshell: caixa com x de 10 a 14, preenchedor em (12, 0, -3): os blocos iam para x de 0 a 4). A regra pura `FillerPattern.STAIRS` mantém esse cálculo, mas, com o padrão escada, a entidade de bloco responde **não macia** para toda célula fora da caixa, então esse caso termina na hora sem construir nada. A recusa vale só para a escada: o aplainar trabalha de propósito abaixo do piso e acima do topo da caixa, nas colunas dela. Decisão do dono do projeto de 2026-12-13.
