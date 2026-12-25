# Equivalent Exchange 2: áreas

As áreas dos itens de poder do Equivalent Exchange 2 1.4.6.7, em palavras próprias: quais células cada item visita, em que ordem, e quando gasta combustível. A ordem é parte da regra: quando o combustível acaba no meio, é ela que decide quais blocos caem.

Os números `arquivo:linha` apontam para `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. `c` é o nível de carga. Uma unidade de combustível vale 8 EMC.

| Classe (`com.goodoldtimes.ee2.area`) | Papel |
|---|---|
| `Shape` | As formas: um passeio por células, na ordem do original. |
| `AreaAction` | O registro de um uso: forma, filtro, condição e custo. |
| `AreaRule` | Os usos do original como registros, e a conta do combustível. |
| `AreaBinding` | Executa um registro no mundo, para um jogador e o item em uso. |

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

## Combustível

O item guarda um saldo de unidades. A cada célula visitada:

1. o bloco é lido naquele instante, depois do que já foi feito nas anteriores;
2. se o filtro recusa o bloco, nada acontece;
3. com saldo abaixo de 1, **uma** compra de reagente é tentada, nunca várias até o saldo subir;
4. se o saldo continua abaixo de 1, a célula é pulada;
5. senão o bloco cai e o custo dele sai do saldo.

O passeio **nunca para** por falta de combustível (`ItemDarkShears.java:78-107`, `ItemDarkAxe.java:41-61`). A diferença aparece ao pagar uma dívida: cada bloco compra um reagente e fica de pé, até a dívida acabar.

O saldo tem 16 bits, e toda escrita corta para esse tamanho (`ItemModEE.java:71-76`). Uma dívida que passa de -32768 vira +32767 unidades. É um defeito do original, mantido.

## Ações

| Uso | Filtro | Condição | Custo por bloco | Linhas |
|---|---|---|---|---|
| Machado, clique e ar; katar num tronco | troncos e folhas | saldo ≥ 1 | tronco 1, folha 0 | `ItemDarkAxe.java:41-61,116-136`, `ItemRedKatar.java:324-344` |
| Pá, plano; estrela da manhã na terra | o da ferramenta | saldo ≥ 1 | 0: pede uma unidade e não gasta | `ItemDarkSpade.java:226-240`, `ItemRedMace.java:557-571` |
| Pá, veio de cascalho; estrela no cascalho | o bloco do começo | saldo ≥ 1 | 1 | `ItemDarkSpade.java:192-199,268-330`, `ItemRedMace.java:364-430,522-529` |
| Martelo; estrela na pedra | o da ferramenta | saldo ≥ 1 | 1 | `ItemDarkHammer.java:175-198`, `ItemRedMace.java:488-508` |
| Picareta, veio no clique e veios no ar; estrela no minério | o bloco do começo, que é um minério | nenhuma | grátis | `ItemDarkPickaxe.java:169-186,232-247,276-292`, `ItemRedMace.java:344-362` |
| Tesoura no ar; katar numa folha | folhas, trepadeira, teia, grama, arbusto morto | saldo ≥ 1 | 1 | `ItemDarkShears.java:81-107`, `ItemRedKatar.java:179-216` |
| Tesoura, clique | os mesmos | saldo **< 1**, sem comprar | 1, que vira dívida | `ItemDarkShears.java:132-166`, `ItemRedShears.java:143-170` |
| Catalisador de destruição e lente catalítica, clique e ar | dureza de 0 a 10 | saldo ≥ 1 | 1 | `ItemHyperCatalyst.java:180-191,296-306`, `ItemCatalystStone.java:42-53,158-168` |
| Modos de mineração | o da ferramenta | nenhuma | grátis | § Modos de mineração |

- **Tesoura num bloco.** Com saldo de 1 ou mais, o clique não faz nada. É o único uso daqui que deixa o saldo negativo.
- **Catalisadores.** Eles compram antes de olhar o bloco: com saldo abaixo de 1, cada célula visitada tenta uma compra, também a vazia ou a recusada. Só um bloco de verdade gasta a unidade.
- **Veio.** Liga só blocos iguais ao do começo, seja qual for o estado. O ferro não corre para o carvão, e um minério não corre para a variante de ardósia. A redstone acesa e a apagada, dois ids na 1.2.5, são um bloco só hoje, como o original já as tratava (`ItemDarkPickaxe.java:276-292`).

A ferramenta filtra assim (`ItemDarkPickaxe.java:206-230`, `ItemDarkHammer.java:85-113`, `ItemDarkSpade.java:68-92`, `ItemRedMace.java:254-285`):

| Ferramenta | Blocos | Recusa |
|---|---|---|
| Picareta, martelo | os de picareta | rocha-mãe, bloco com entidade, bloco que não é cubo inteiro |
| Pá | os de pá | rocha-mãe, bloco com entidade |
| Estrela da manhã | os de picareta e os de pá | rocha-mãe, bloco com entidade |

Os usos com carga, menos os dos catalisadores e os modos de mineração, pedem carga de 1 ou mais. Quem chama confere.

### Fora do registro

Estes itens usam as formas, mas a conta deles não cabe em `AreaAction` e mora com cada item:

- enxada: tira a planta de cima de graça, com qualquer chão embaixo, e só depois ara; no ar ela não ara sob a planta que acabou de tirar, no clique ara (`ItemDarkHoe.java:56-66,112-122`);
- vara de adivinhação: até duas compras e um custo por uso, mesmo sem saldo (`ItemDiviningRod.java:27-35,57`);
- espada, e o katar ao liberar: custo por nível (`ItemRedKatar.java:64-86,104-121`);
- tosquia de um animal: custo por nível (`ItemDarkShears.java:176-206`);
- amuletos: o de lava paga cada bloco com o inventário e para quando não consegue (`ItemVolcanite.java:166-176`), o de água não paga;
- olho mercurial, anéis de colheita, arcano, zero e de ignição.

A comparação com o original é o caso `ee2-area` de `tools/oracle/`.

## No mundo

Quem usa entrega o nível, o jogador, o item, a leitura e a escrita do saldo, a compra e o destino do que cai. O saldo é lido uma vez, antes, e escrito uma vez, depois.

### Blocos de cada tipo

Os membros são os da 26.4 com o Fabric; outro mod pode acrescentar os seus.

| Tipo | Na 1.2.5 | Aqui | Membros |
|---|---|---|---|
| Tronco | id 17 | `#minecraft:logs` | tronco, madeira e as formas descascadas de carvalho, carvalho-escuro, carvalho-pálido, abeto, bétula, selva, acácia, mangue, cerejeira e choupo; hastes e hifas carmesim e distorcidas |
| Folha | id 18 | `#minecraft:leaves` | as folhas das mesmas árvores, com três de choupo, a azaleia e a azaleia florida |
| Planta de tesoura | folhas e ids 106, 30, 31, 32 | `#minecraft:leaves`, trepadeira, teia, grama baixa, samambaia, arbusto morto | — |
| Minério, começo de veio | ids 14, 15, 16, 21, 56, 73, 74 | `#c:ores` | carvão, cobre, diamante, esmeralda, ouro, ferro, lápis e redstone, de pedra e de ardósia; ouro e quartzo do Nether; detritos ancestrais; deste mod, `tin_ore`, `uranium_ore`, `ruby_ore`, `sapphire_ore`, `silver_ore`, `tungsten_ore` e `nikolite_ore` (`apatite_ore` fica fora) |
| De picareta | lista do item e material pedra | `#minecraft:mineable/pickaxe` | ver abaixo |
| De pá | lista do item e materiais terra, grama, areia, neve e argila | `#minecraft:mineable/shovel` | terras, areias, cascalho, argila, lama, neve e os blocos dela, areia e terra das almas, pó de concreto, areia e cascalho suspeitos; deste mod, `bog_earth` e `humus` |

`#minecraft:mineable/pickaxe` tem 563 blocos do jogo e 128 deste mod. A regra que decide é a do jogo: está nele o bloco que a picareta minera mais depressa. A lista completa fica nos dados (`data/minecraft/tags/block/mineable/pickaxe.json`, no jar do jogo e em `src/main/generated`). Por família:

- **Do jogo:** pedras e rochas (pedra, granito, diorito, andesito, ardósia, tufo, calcita, basalto, pedra-negra, espeleotema, cinábrio, enxofre, obsidiana, netherrack e nílios, pedra do End, arenitos, prismarinho, purpur, quartzo, magma, ametista, blocos infestados) com tijolos, escadas, lajes e muros; terracota e concreto; todos os minérios e os blocos de minério bruto, metal e gema; cobre em todas as formas; gelo, gelo compactado, gelo azul e pingentes de gelo; corais mortos e blocos de coral; bloco de osso; tijolos de lama e de resina; trilhos, portas e alçapões de metal, grades, correntes, lanternas, para-raios, bigornas, caldeirões, botões e placas de pressão de pedra ou metal; pistões e observador; e os que guardam uma entidade ou não quebram pela área de qualquer jeito (fornalhas, ejetor, funil, gerador de monstros, caixas de shulker, baús de cobre).
- **Deste mod:** os sete minérios da linha de cima e `apatite_ore`; os blocos de estanho, bronze, urânio, rubi, safira, matéria escura e vermelha; `marble`, `basalt` e os tijolos deles; `reinforced_stone`, `reinforced_door`, `iron_fence`, `iron_scaffold`, `construction_foam_wall`; as peças de teste do Portal Gun; e as máquinas, os motores e os baús do IC2, BuildCraft, Forestry, RedPower, Iron Chest, Ender Storage e Equivalent Exchange 2. Uma máquina com entidade é recusada pelas ferramentas.

### Regras

- **Permissão.** Uma célula é recusada fora da borda do mundo, na proteção do ponto de partida e no modo aventura, pela mesma regra da pedra filosofal (`AreaBinding.mayChange`). A recusa não compra nem gasta; o catalisador, que compra antes de olhar, pode ter comprado. Um chunk que não está carregado não é carregado para isso.
- **Queda.** O que o bloco dá vai para o destino do item, como a lista de quedas do original. A tesoura escura dá o próprio bloco: o item passa a mudança dele.
- **Recipiente.** Só os catalisadores os quebram. O recipiente vai para o destino do item, e o que ele guardava cai no chão onde ele estava (`ItemCatalystStone.java:162-168`).
- **Lava.** O catalisador tira a lava que corre, por 1 unidade e sem queda, e deixa a fonte e toda a água. Na 1.2.5 a lava que corre tinha dureza 0, e a fonte e a água 100 (`Block.java:70-88`). Hoje toda lava tem 100, então o filtro a nomeia.
- **Bloco dentro d'água.** Ele sai e a água fica, como quando o jogador o quebra. A 1.2.5 não tinha isso.
- **Fumaça.** Um bloco em 8 solta fumaça e um em 8 uma nuvem, em sorteios separados, no canto do bloco (`ItemCatalystStone.java:169-175`). No veio de cascalho as duas saem um bloco acima (`ItemDarkSpade.java:293-299`): o item usa `take` e põe a sua com `puff`.
- **Minérios do RedPower.** O original compara só o id do bloco (`ItemDarkPickaxe.java:276-292`), e os minérios do RedPower eram um id só (`EEAddonRP2.java:168`, `RedPowerWorld.java:302`). Por isso `ruby_ore`, `sapphire_ore`, `silver_ore`, `tungsten_ore` e `nikolite_ore` se ligam num veio, com o `emerald_ore` do jogo, que aqui faz o papel da safira verde e não existia na 1.2.5. Qualquer outro bloco se liga só a si mesmo: o estanho e o cobre, que têm um minério só para o pacote todo, e as variantes de ardósia, a da esmeralda também.
- **Tamanho do veio.** Sem limite, e todo num tick só.
