# IndustrialCraft 2: espuma de construção

Especificação da espuma de construção do IndustrialCraft 2 1.95b, lida no código decompilado do modpack (`.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`, arquivos `BlockFoam`, `BlockWall`, `ItemSprayer`, `ItemArmorCFPack`, `ItemArmorUtility` e `mod_IC2`) e escrita aqui com palavras próprias. O código do mod é escrito a partir deste texto.

Registro: `Ic2Foam`; dados: `Ic2FoamData`; texturas: `tools/textures/ic2_foam.py`; testes: `FoamRuleTest` (regra pura), `Ic2FoamDataTest` (arquivos gerados) e `Ic2FoamGameTests` (no mundo).

## Regra do jato

Regra pura: `FoamRule`.

### Direções

As seis direções têm o número das faces do jogo: 0 para baixo, 1 para cima, 2 norte (z − 1), 3 sul (z + 1), 4 oeste (x − 1), 5 leste (x + 1). Antes de cada jato o pulverizador calcula, pelo olhar do jogador, para quais delas a espuma pode se espalhar. Começam todas abertas.

- **Lados.** Se a inclinação (pitch) está entre −65 e 65, inclusive, o giro (yaw) fecha o lado em que o jogador está, para a espuma não vir na direção dele. O giro usado é o resto da divisão por 360 (`yaw % 360`). As faixas, todas inclusivas:
  - de 300 a 360 ou de 0 a 60 (olhando para o sul): fecha o norte (2);
  - de 30 a 150 (olhando para o oeste): fecha o leste (5);
  - de 120 a 240 (olhando para o norte): fecha o sul (3);
  - de 210 a 330 (olhando para o leste): fecha o oeste (4).

  As faixas se sobrepõem nas diagonais: em 45, por exemplo, fecham norte e leste.
- **Para cima e para baixo.** Inclinação 40 ou mais (olhando para baixo) fecha para cima (1); −40 ou menos (olhando para cima) fecha para baixo (0). Isso vale em qualquer inclinação, também fora da faixa dos lados.
- **Giro negativo.** O resto da divisão guarda o sinal: um giro de −90 dá −90, que não cai em nenhuma faixa. Com giro negativo nenhum lado é fechado; só a regra de cima e de baixo vale. O giro do jogador não é limitado a 0..360 (ele cresce ou diminui conforme o jogador vira), então isso acontece no jogo, como acontecia na 1.2.5, onde o giro também não tinha limite. A peculiaridade é mantida de propósito: depois de virar para a esquerda além do giro 0, o jato pode se espalhar para o lado do jogador.

### Espalhamento

Um jato ocupa no máximo 13 posições. A partir da posição inicial, em largura:

1. Uma fila começa com a posição inicial; cada posição entra na fila uma vez só.
2. Para cada posição da fila, em ordem, enquanto o jato não tiver ocupado 13: se a espuma cabe ali, a posição é ocupada e os seis vizinhos dela entram no fim da fila numa ordem embaralhada; se não cabe, ela é pulada e não espalha nada.
3. O embaralhamento parte da ordem 0 a 5 e faz 16 trocas: em cada uma sorteia duas casas de 0 a 5 (podem ser a mesma) e troca o que está nelas. O sorteio é feito a cada posição ocupada, mesmo que vizinhos sejam descartados depois.
4. Só entram na fila os vizinhos das direções abertas, a não ser no jato sobre andaimes, que ignora as direções.
5. O jato acaba ao ocupar 13 posições ou quando a fila acaba.

Se a posição inicial não serve, o jato não ocupa nada e falha. O que "cabe" é decidido por quem chama: no jato comum, um lugar onde a espuma pode ser posta (ver o bloco de espuma); no jato sobre andaimes, um andaime de madeira. O mundo é lido antes de qualquer troca: as posições só viram espuma depois de escolhidas todas.

### Exemplo

Um vão de 3 × 3 × 3 cercado de pedra, células de (0, 0, 0) a (2, 2, 2). O jogador está ao sul dele, olhando para o norte na horizontal (giro 180, inclinação 0): o sul (3) fica fechado e as outras cinco direções abertas. O jato começa na célula (1, 1, 2), o centro da face voltada para o jogador.

Com a semente 42 do gerador `java.util.Random`, o jato ocupa, nesta ordem: (1, 1, 2), (0, 1, 2), (1, 2, 2), (1, 1, 1), (1, 0, 2), (2, 1, 2), (0, 1, 1), (0, 0, 2), (0, 2, 2), (1, 2, 1), (2, 2, 2), (2, 1, 1) e (1, 0, 1). São 13 das 27 células: toda a face voltada para o jogador (9) e quatro da camada do meio. Nenhuma célula da camada do fundo (z = 0) é alcançada, porque a fila em largura gasta as 13 antes de chegar lá. A primeira troca de ordem com essa semente dá 4, 1, 2, 0, 5, 3: a primeira célula põe na fila oeste, cima, norte, baixo e leste (o sul está fechado).

Numa fileira de 20 andaimes ao longo de x, o jato sobre andaimes que começa na ponta ocupa os 13 primeiros, mesmo que o jogador esteja olhando de modo a fechar essa direção.

## Espuma e parede

**Escala da resistência a explosão:** a mesma de `industrialcraft-2-construcao.md`; cada número abaixo é o que a explosão da 1.2.5 lia (resistência × 3 ÷ 5).

### Espuma de construção (`construction_foam`)

- Dureza 0,01, resistência 10 da 1.2.5 (6 na escala de hoje), som de lã. Não tem colisão: o jogador atravessa a espuma. Deixa a luz passar e não esconde as faces dos vizinhos.
- **Cubo normal.** Mesmo sem colisão, conta como um cubo normal para as regras do jogo, como na 1.95b: conduz redstone (o pó de um lado alimenta uma lâmpada do outro lado através dela) e segura tocha e alavanca nas faces. Ficar dentro dela não sufoca. A parede de espuma, um cubo inteiro, também conduz e segura.
- Não dá nada ao ser quebrada.
- **Endurece com a luz.** A cada tentativa compara a luz do lugar (a maior entre a do céu, já descontada a escuridão da hora, e a dos blocos) vezes 6 com um sorteio de 0 a 999: se a luz × 6 é maior ou igual ao sorteio, vira parede; se não, marca nova tentativa para daqui a 500 ticks. As tentativas começam pelos ticks aleatórios do bloco; a partir da primeira que falha, a espuma também se reagenda sozinha a cada 500 ticks até endurecer. Com luz 15 a chance é de 91 em 1000 por tentativa; no escuro total, 1 em 1000 (o sorteio 0).
- **Endurece com areia.** Clique direito com areia na mão: vira parede na hora e gasta uma areia (no modo criativo não gasta, como os outros blocos do mod).
- **Onde pode ficar.** A espuma só ocupa um lugar de ar, de fogo ou de líquido. É essa a regra que o pulverizador usa para saber onde a espuma "cabe".
- Tem item (`construction_foam`), que aparece na aba criativa e põe o bloco como qualquer bloco.

### Parede de espuma (`construction_foam_wall`)

- Dureza 3, resistência 30 da 1.2.5 (18 na escala de hoje), som de pedra, picareta de pedra ou melhor.
- Não dá nada ao ser quebrada, nem com Toque de Seda.
- Tem uma de 16 cores (propriedade `color`, com os nomes das cores de tinta do jogo) e uma textura para cada cor. A parede que a espuma forma nasce cinza-claro: na 1.2.5 era o valor 7 da cor, que segue a ordem dos corantes (0 preto … 15 branco), o inverso da ordem da lã.
- Não tem item nem aparece na aba criativa, como na 1.2.5.

## Pastilha e pulverizador

### Pastilha de espuma (`cf_pellet`)

Item simples, pilha de 64. É a carga do pulverizador e da mochila CF. Sai do compressor: uma espuma de construção (o item) vira uma pastilha.

### Pulverizador de espuma (`cf_sprayer`)

- Um por pilha, 1602 pontos de dano. O dano é a espuma gasta: cada jato custa 100. Acima de 1501 ele não tem espuma para um jato próprio e recusa, a não ser que uma mochila CF vestida pague o jato (ver a mochila). Vazio, o dano fica em 1601.
- Não é encantável nem reparável.
- Na aba criativa aparece cheio (dano 0). Feito na bancada, nasce vazio (dano 1601).
- **Uso num andaime de madeira.** Se o bloco clicado é um andaime de madeira (só o de madeira; o de ferro não), o jato começa nele e ignora as direções: até 13 andaimes de madeira ligados viram espuma, e cada um solta o que soltaria ao ser quebrado (ele mesmo e, se reforçado, os gravetos do reforço).
- **Uso em qualquer outro bloco.** O jato começa no lugar vizinho da face clicada e segue a regra do jato com as direções do olhar; a espuma "cabe" onde a espuma de construção pode ficar (ar, fogo ou líquido). Se o lugar vizinho não serve, nada acontece e o pulverizador não gasta.
- O jato que dá certo custa 100 de dano, a não ser que a mochila pague.

### Receitas

- **Espuma de construção**, sem forma, 3 unidades: pó de argila, balde de água, pedra vermelha e pó de carvão. Outra receita igual troca o balde de água por uma célula de água. O balde volta vazio, como em toda receita do jogo.
- **Pastilha:** compressor, uma espuma de construção dá uma pastilha.
- **Pulverizador**, de bancada, nasce vazio:

  ```
  S S .
  S g .
  . . S
  ```

  `S` pedregulho, `g` graveto.

### Recarga na bancada

Lida nas receitas do `mod_IC2`. Código: `SprayerRefillRecipe` (tipo de receita `good-old-times:sprayer_refill`, um arquivo de receita só, sem campos além do tipo).

- **Uma pastilha**, sem forma: um pulverizador e uma pastilha, em qualquer lugar da grade e nada mais, dão o mesmo pulverizador com 200 de dano a menos. Vale só para os danos da tabela, de 100 em 100, de 1601 (vazio) até 201; um pulverizador com outro dano (cheio, 101, ou um dano fora dos passos de 100) não é recarregado, como na 1.95b. O resultado nunca fica abaixo de 1.

  | Dano antes | Dano depois |
  |---|---|
  | 1601 | 1401 |
  | 1501 | 1301 |
  | 1401 | 1201 |
  | 1301 | 1101 |
  | 1201 | 1001 |
  | 1101 | 901 |
  | 1001 | 801 |
  | 901 | 701 |
  | 801 | 601 |
  | 701 | 501 |
  | 601 | 401 |
  | 501 | 301 |
  | 401 | 201 |
  | 301 | 101 |
  | 201 | 1 |

- **Oito pastilhas** em volta de um pulverizador vazio (dano 1601), com forma, enchem o pulverizador: dano 1.

  ```
  P P P
  P S P
  P P P
  ```

  `P` pastilha, `S` pulverizador vazio. Com oito pastilhas, outro dano no pulverizador não serve.

## Mochila CF

### Mochila CF (`cf_pack`)

- Peça de peito sem proteção nenhuma: não conta armadura, não é encantável, não é reparável e não se gasta ao receber golpes. Vestida, tem a aparência da BatPack, como na 1.2.5 (as duas usavam o mesmo desenho no corpo).
- 260 pontos de dano. O dano conta as pastilhas já entregues: enquanto o dano está abaixo de 259, ela entrega uma carga e o dano sobe 1. Cheia (dano 0) dá 259 jatos.
- **Paga o pulverizador.** Antes de cada uso do pulverizador, se o jogador veste a mochila no peito e ela tem carga, ela entrega uma; aí o jato não gasta o pulverizador e acontece mesmo que ele esteja vazio. A carga é tirada antes de saber se o jato dá certo: um uso que não encontra lugar para a espuma gasta a carga da mochila assim mesmo, como na 1.2.5.
- Na aba criativa aparece cheia. Feita na bancada, nasce pela metade (dano 129).
- **Receita**, de bancada:

  ```
  P C P
  L E L
  L . L
  ```

  `P` pulverizador vazio (dano 1601; um pulverizador com espuma não serve), `C` circuito eletrônico, `E` lingote de estanho, `L` lata de combustível vazia.

## Pintor

Lido em `ItemToolPainter`, `IPaintableBlock`, `BlockWall.colorBlock` e `mod_IC2` (registro e receitas). Código: `PainterItem`; registro em `Ic2Foam`.

### Itens

- **Pintor em branco** (`painter`): item simples, pilha de 64, sem uso.
- **16 pintores de cor**, um por cor, com os nomes dos campos da 1.2.5. Na 1.2.5 a cor era o número do corante (0 preto … 15 branco); hoje cada um tem a cor de tinta correspondente:

  | Id | Número na 1.2.5 | Cor de hoje |
  |---|---|---|
  | `black_painter` | 0 | preto |
  | `red_painter` | 1 | vermelho |
  | `green_painter` | 2 | verde |
  | `brown_painter` | 3 | marrom |
  | `blue_painter` | 4 | azul |
  | `purple_painter` | 5 | roxo |
  | `cyan_painter` | 6 | ciano |
  | `light_grey_painter` | 7 | cinza-claro |
  | `dark_grey_painter` | 8 | cinza |
  | `pink_painter` | 9 | rosa |
  | `lime_painter` | 10 | lima |
  | `yellow_painter` | 11 | amarelo |
  | `cloud_painter` | 12 | azul-claro ("cloud" na 1.2.5) |
  | `magenta_painter` | 13 | magenta |
  | `orange_painter` | 14 | laranja |
  | `white_painter` | 15 | branco |

- Um por pilha, 32 usos (pontos de dano). Todos, o em branco também, se chamam só "Pintor", como na 1.2.5; a dica mostra o nome do corante da cor.

### Uso

- **Num bloco.** Clique direito:
  - **parede de espuma** de outra cor: ela fica com a cor do pintor (a de mesma cor recusa);
  - **cabo**: pela regra de "Cor do cabo" (`CableBlock.paint`);
  - **lã** de outra cor: vira a lã da cor do pintor (na 1.2.5, o valor de dano da lã 15 − cor; hoje o bloco de lã daquela cor).

  Qualquer outro bloco, ou um bloco que recusa, não gasta nada. Cada pintura que dá certo toca o som do pintor e gasta um uso. Um jogador com materiais infinitos (modo criativo) não gasta, como nos outros itens do mod.
- **Último uso.** Quando o pintor já gastou 31 usos, a pintura seguinte não o gasta mais: se o modo de recarga está ligado e o inventário principal (as 36 casas) tem um corante da cor dele, um corante é consumido e o pintor volta novo (dano 0); senão, o pintor vira um pintor em branco. Na 1.2.5 o pintor em branco tomava a casa selecionada da barra; aqui toma a mão que usou o pintor (a mesma casa no uso normal).
- **Modo de recarga.** Clique direito com a tecla de modo do IC2 apertada liga ou desliga o modo, guardado no componente `good-old-times:painter_refill` (booleano; ausente = desligado), e avisa o jogador: "The painter now refills itself from dyes" ou "The painter no longer refills itself". Vale no ar e também num bloco em que o pintor não pinta nada (pedra, um bloco já da cor): a 1.2.5 usava o item sempre que o clique no bloco não fazia nada; um clique que pinta não troca o modo.

### Receitas

- **Pintor em branco**, de bancada (`L` lã de qualquer cor, `F` lingote de ferro):

  ```
  . L L
  . F L
  F . .
  ```

- **Pintor de cor**, sem forma: um pintor em branco e um corante da cor. O pintor azul aceita qualquer corante azul (etiqueta `c:dyes/blue`), como a 1.95b aceitava os corantes que o dicionário de minérios chamava de azuis.

## Cor do cabo

Lido em `BlockCable` e `TileEntityCable` (troca de cor e regra de ligação). Código: `CableBlock` (propriedade `color`, `paint`, `connectsTo`) e `CableBlockEntity` (`emitsTo`, `acceptsFrom`).

- **Propriedade `color`** em todos os 13 cabos: `none` (sem cor, o padrão) ou uma das 16 cores de tinta do jogo. Um cabo salvo antes de a propriedade existir carrega sem cor.
- **Quem aceita tinta.** Os cabos com isolamento comum: cobre isolado, ouro isolado e duplamente isolado, HV isolado, duplamente e quadruplamente isolado, e a fibra de vidro. Os nus (cobre, ouro, HV, estanho) e os cabos detector e divisor (cuja aparência mostra o estado) recusam a tinta.
- **Troca de cor.** O pintor numa cor que o cabo já tem é recusado e não gasta o pintor. Na 1.2.5 a cor do cabo era um número em que 0 queria dizer "sem cor", e 0 é também o número do corante preto: por isso **o pintor preto tira a tinta** do cabo (ele volta a `none`) e é recusado num cabo sem cor. Um cabo preto não sai do pintor; se aparecer (por comando), tem a aparência do cabo sem cor e se liga como um cabo de cor preta.
- **Ligação.** Dois cabos vizinhos se ligam, no desenho (os braços) e na rede de EU, só quando um deles não tem cor ou os dois têm a mesma cor. A cor não muda nada entre um cabo e um bloco que não é cabo (máquina, armazenamento, transformador): o braço até um bloco desses só aparece na face pela qual ele recebe ou entrega energia. Todas as máquinas da 1.95b usam todas as faces; o luminador só recebe pelas costas, e só nelas o cabo desenha o braço (`CableBlock.linksToNode`). Ao mudar de cor, o cabo refaz os braços na hora e a rede procura de novo os caminhos que passam por ele.
- **Alicate.** Pôr ou tirar isolamento com o alicate mantém a cor, mesmo quando o cabo fica nu (a 1.2.5 guardava a cor no cabo ao trocar o tipo). Um cabo nu com cor continua se ligando pela regra acima, mas tem a aparência do cabo nu.
- **Aparência.** Cada cabo que aceita tinta tem uma textura por cor (15, sem o preto): a superfície do cabo com duas marcas pequenas da cor, como os cabos coloridos da 1.2.5 (desenho novo em `tools/textures/ic2_foam.py`). O estado do bloco escolhe, para cada cor, o centro e os braços com essa textura (modelos `<cabo>_centre_<cor>` e `<cabo>_arm_<cor>`).

## Cabo com espuma

Lido em `BlockCable` (aparência, caixas, clique com areia, dureza, resistência, o que cai), `TileEntityCable` (`changeFoam`, `changeColor`) e no ramo de cabos do `ItemSprayer`. Código: `CableBlock` (propriedade `foam`, `foam`, `harden`, `explosionResistance`), `CableBlockEntity` (a cor do cabo guardada) e `SprayerItem`.

- **Propriedade `foam`** em todos os 13 cabos: `none` (padrão), `soft` (espuma mole) ou `hard` (espuma dura). Com espuma, a propriedade `color` passa a ser a cor da espuma, e a cor do cabo fica guardada na entidade do cabo (salva como `cable_color`); é ela que continua valendo para as ligações e para a rede de EU, que segue passando pelo cabo coberto.
- **O "tipo 13" da 1.2.5.** O bloco de cabo da 1.2.5 tinha os tipos 0 a 12 nos metadados; ao endurecer a espuma, o cabo passava o metadado para 13, guardando o tipo verdadeiro na entidade. O metadado 13 é, portanto, "cabo com espuma dura": é o que o pulverizador recusa e o que dá dureza 3. Aqui isso é `foam=hard`.
- **Pulverizador.** No jato comum, além dos lugares onde a espuma de construção cabe, cabe também um cabo sem espuma dura (sem espuma ou com espuma mole). O cabo conta como uma das 13 posições e espalha para os vizinhos como qualquer outra. Um cabo sem espuma recebe espuma mole, que nasce cinza-clara (`color=light_gray`); um cabo que já tem espuma mole conta, mas não muda. O jato sobre andaimes não pega cabos.
- **Espuma mole.** Tem a aparência do bloco de espuma; a caixa de seleção é o cubo inteiro, mas a colisão continua a do cabo (o jogador atravessa o resto, como atravessa a espuma). Endurece sozinha: a cada tick, com chance de 1 em 500, faz a mesma conta de luz da espuma de construção (luz × 6 maior ou igual a um sorteio de 0 a 999). Aqui o tempo até a próxima chance de 1 em 500 é sorteado de uma vez (mesma distribuição que sortear tick a tick). Clique direito com areia endurece na hora e gasta uma areia (no modo criativo não gasta, como na espuma de construção).
- **Espuma dura.** Tem a aparência da parede de espuma da sua cor e é um cubo inteiro para seleção e colisão. O pintor muda a cor da espuma (mole ou dura) sem olhar o tipo do cabo nem a cor dele; é recusado se a espuma já tem a cor do pintor. A cor dada à espuma mole aparece quando ela endurece. Aqui o pintor preto pinta a espuma de preto (na espuma, a cor 0 é preta).
- **Dureza e resistência.** Dureza 3 com espuma dura, 0,2 sem espuma ou com espuma mole. A 1.2.5 dava resistência a explosão 90 ao cabo com espuma dura e 6 aos outros; aqui também: o cabo com espuma dura tem 90 (`CableBlock.explosionResistance`) e os outros cabos (sem espuma ou com espuma mole) têm 6, a resistência do próprio bloco, na mesma escala (`Ic2.cableProperties`). As duas explosões leem esse valor por estado: a do IC2 (`Ic2Explosives`) e a do jogo (TNT, creeper), esta pelo `ExplosionResistanceMixin`, como na 1.2.5 com o Forge, em que a explosão do jogo perguntava ao bloco.
- **Cubo normal.** Com espuma, mole ou dura, o cabo conta como um cubo normal para as regras do jogo: conduz redstone (o pó de um lado alimenta uma lâmpada do outro lado através dele) e segura tocha e alavanca nas faces. Não conta como cubo para o desenho nem para a luz: as faces dos vizinhos continuam desenhadas e a luz passa, como na 1.95b. A colisão da espuma mole continua a do cabo, e ficar dentro dela não sufoca. Sem espuma, o cabo não conduz redstone nem segura nada. Código: o predicado `isRedstoneConductor` de `Ic2.cableProperties` e `CableBlock.getBlockSupportShape`.
- **O que cai.** Quebrado, o cabo com espuma solta só o próprio cabo; a espuma não cai.
- **Alicate.** O alicate mantém a espuma e a cor guardada, como a 1.2.5 mantinha os campos do cabo ao trocar o tipo.

## Caixa de ferramentas

Lida em `ItemToolbox`, na interface `IBoxable` e nos itens que a implementam, e na receita de `mod_IC2`. Código: `ToolboxRule` (regra pura, `ToolboxRuleTest`), `ToolboxItem` e `Ic2Foam.TOOLBOX`.

### Caixa de ferramentas (`toolbox`)

- Uma por pilha. Guarda até 8 pilhas da barra de atalhos e tem duas aparências: aberta quando vazia, fechada quando guarda algo.
- **Usar vazia** (clique direito no ar) guarda: passa pelos espaços 0 a 8 da barra de atalhos, da esquerda para a direita, pulando o espaço da própria caixa, e leva cada pilha que cabe, até 8. Se nenhuma cabe, nada muda. A 1.2.5 só usava a caixa da mão principal; aqui, usada na outra mão, nenhum espaço é pulado e a nona pilha que caberia fica na barra.
- **Usar cheia** devolve: a primeira pilha guardada vai para o primeiro espaço vazio da barra a partir da esquerda, a segunda para o seguinte, e assim por diante; o que não acha espaço vazio cai no chão junto ao jogador. A caixa fica vazia.
- **Nome.** Cheia, a caixa tem o nome do item da primeira pilha guardada (o nome do item, não um nome dado na bigorna); vazia, "Caixa de ferramentas".
- **O que cabe.** Um item que se declara decide sozinho. Os outros cabem quando o limite da pilha é 1, ou quando são o andaime de madeira (`scaffold`) ou o cano de mineração (`ic2_mining_pipe`). O andaime de ferro não está nessa exceção.
- **Itens que se declaram**, como na 1.95b:
  - dizem que cabem (etiqueta `good-old-times:boxable`): os 13 cabos, a bateria RE (`re_battery`; na 1.95b a descarregada se declarava e a carregada cabia pelo limite 1), a bateria descartável (`single_use_battery`), a dinamite e a dinamite adesiva (`dynamite`, `sticky_dynamite`), o fertilizante (`fertilizer`) e a célula de hidratação (`hydration_cell`);
  - dizem que não cabem (etiqueta `good-old-times:not_boxable`): a própria caixa, as latas de combustível vazia e cheia (`fuel_can`, `filled_fuel_can`) e as peças de reator que a 1.95b fazia da mesma classe da célula de hidratação: célula de urânio, célula de resfriamento, célula de isótopo esgotada, placa e dispersor de calor (`uranium_cell`, `coolant_cell`, `depleted_isotope_cell`, `reactor_plating`, `heat_disperser`).
- Guardadas no componente de contêiner do jogo (`minecraft:container`), presente só enquanto a caixa está cheia.
- **Receita**, de bancada:

  ```
  F B F
  F F F
  ```

  `F` lingote de ferro refinado (`c:ingots/refined_iron`), `B` baú.
