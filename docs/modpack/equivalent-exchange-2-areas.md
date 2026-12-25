# Equivalent Exchange 2: áreas

As áreas dos itens de poder do Equivalent Exchange 2 1.4.6.7, em palavras próprias: quais células cada item visita, em que ordem, e quando gasta combustível. A ordem é parte da regra: quando o combustível acaba no meio, é ela que decide quais blocos caem.

Os números `arquivo:linha` apontam para `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. `c` é o nível de carga. Uma unidade de combustível vale 8 EMC.

| Classe (`com.goodoldtimes.ee2.area`) | Papel |
|---|---|
| `Shape` | As formas: um passeio por células, na ordem do original. |

## Faces, olhar e célula da cabeça

As faces usam a numeração do jogo: 0 baixo, 1 cima, 2 norte (-z), 3 sul (+z), 4 oeste (-x), 5 leste (+x).

O olhar tem outra numeração (`EEBase.java:446-456`): 0 baixo, 1 cima, 2 sul (+z), 3 oeste (-x), 4 norte (-z), 5 leste (+x). De 55 graus em diante, inclusive, para cima ou para baixo, ele é vertical; senão vale o quarto de volta mais próximo da direção do corpo. O "rumo" é esse quarto de volta, seja qual for a inclinação.

A célula da cabeça é o piso das coordenadas do jogador (`EEBase.java:458-468`). O y de um jogador na 1.2.5 era o dos olhos, 1,62 acima dos pés também agachado, então aqui é `floor(getY() + 1.62)`.

Os catalisadores no ar somam 0,12 a esse piso e cortam a fração (`ItemHyperCatalyst.java:38`, `ItemCatalystStone.java:204`). Acima de y 0 o resultado é o próprio piso. Abaixo, onde a 1.2.5 não tinha mundo, o corte subiria o túnel um bloco; usamos o piso.

## Formas

"x, y, z" é a ordem dos laços, do de fora para o de dentro, sempre crescendo salvo indicação.

| Forma | Células | Ordem | Linhas |
|---|---|---|---|
| Martelo, uso | cubo de lado 2c+1, da face clicada para dentro | x, y, z, seja qual for a face | `ItemDarkHammer.java:158-169`, `ItemRedMace.java:474-482` |
| Túnel dos catalisadores, clique | 3 × 3 × (c+1)², a partir do bloco clicado, para dentro | profundidade, de perto para longe; depois x, z (faces 0 e 1), x, y (2 e 3) ou z, y (4 e 5) | `ItemHyperCatalyst.java:176-289`, `ItemCatalystStone.java:39-152` |
| Túnel dos catalisadores, no ar | o mesmo, pelo olhar, começando a 1 célula da cabeça, ou a 2 com olhar vertical | a mesma | `ItemHyperCatalyst.java:40-155`, `ItemCatalystStone.java:206-320` |
| Pá, plano | quadrado horizontal de lado 2c+1; numa face lateral anda `c` para dentro | x, z | `ItemDarkSpade.java:210-223`, `ItemRedMace.java:540-553` |
| Machado | x e z de -(2c-1) a 2c-1, y de -2 a 2c+1 | x, **y de cima para baixo**, z | `ItemDarkAxe.java:34-36,109-111`, `ItemRedKatar.java:317-319` |
| Tesoura | cubo de raio c+2 | x, y, z | `ItemDarkShears.java:78-80,129-131`, `ItemRedKatar.java:176-178` |
| Enxada | quadrado de raio c²+1; no ar, dois blocos abaixo da cabeça | x, z | `ItemDarkHoe.java:38-50,105-106` |
| Anel zero, rajada | x e z de -(c+1) a c+1, y de -2 a 1 | z, y, x | `ItemZeroRing.java:29-31` |
| Vara de adivinhação | 3 × 3, de um bloco fora da face até 3, 16 ou 64 dentro: 5, 18 ou 66 de fundo | x, y, z | `ItemDiviningRod.java:34,69-71` |
| Plantio | quadrado de raio 5 ou 8, uma célula a cada 1, 4 ou 5 contadas do centro | x, z | `ItemHarvestRing.java:417-418,443-448,476-495` |
| Amuletos | olhar para baixo: quadrado 3 × 3 em qualquer carga; senão linha de c+1 pelo olhar, a partir da célula ao lado da face | x, z; de perto para longe | `ItemVolcanite.java:165-223`, `ItemEvertide.java:61-132` |
| Olho mercurial, parede | plano atravessado ao olhar, `c` para cada lado; clicado numa face que não é a do olhar, sobe 2c a partir dela | x, y, z | `ItemMercurialEye.java:233-311,457-459` |
| Olho mercurial, pilar | 3 × 3 colunas de 3+3c para dentro da face | coluna por coluna: x, z (faces 0 e 1), x, y (2 e 3) ou y, z (4 e 5) | `ItemMercurialEye.java:321-410` |

A profundidade do túnel vai até 16 no catalisador de destruição (carga 3) e até 64 na lente catalítica (carga 7). Com carga 0 ele ainda alcança 9 células.

A meia-largura do quadrado dos amuletos é c/7+1 com divisão inteira. A carga deles para em 4, então ela é sempre 1. Um amuleto que não consegue pagar para ali; um pilar encerra só a coluna em que foi recusado. As outras formas seguem até o fim.

### Modos de mineração

Agem em volta do bloco que o jogador quebrou, sem custo, e seguem o olhar, não a face. Nenhum inclui o bloco quebrado.

| Modo | Células, na ordem | Linhas |
|---|---|---|
| 3 × 3 | as oito em volta, atravessadas ao olhar: x, z (vertical), x, y (norte e sul) ou y, z (leste e oeste) | `ItemDarkHammer.java:115-140`, `ItemRedMace.java:182-208` |
| Alto | embaixo, em cima; com olhar vertical, atrás e à frente no eixo do rumo | `ItemDarkPickaxe.java:141-166`, `ItemDarkSpade.java:160-185` |
| Largo | os dois lados, atravessados ao rumo | `ItemDarkPickaxe.java:116-139`, `ItemDarkSpade.java:135-158` |
| Longo | as duas seguintes pelo olhar | `ItemDarkPickaxe.java:75-114`, `ItemDarkSpade.java:94-133` |

### Veio

O bloco do começo é tratado primeiro. Depois vêm os 26 vizinhos, x, y e z de -1 a 1, e cada um que ainda servir naquele instante é tratado com os vizinhos dele antes do próximo (`ItemDarkSpade.java:268-330`, `ItemDarkPickaxe.java:276-292`). Não há limite de tamanho. O original chama a si mesmo a cada bloco; aqui a fila de espera é uma pilha, com a mesma ordem, porque um veio longo estouraria a recursão.

A picareta no ar olha as 5 × 5 × 5 células em volta da cabeça, em x, y, z, e começa um veio em cada minério que ainda estiver de pé (`ItemDarkPickaxe.java:169-186`).
