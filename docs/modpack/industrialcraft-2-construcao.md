# IndustrialCraft 2: blocos de construção

Especificação dos blocos de construção do IndustrialCraft 2 1.95b, lida no código decompilado do modpack (`.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`) e escrita aqui com palavras próprias. O código do mod é escrito a partir deste texto.

Registro: `Ic2Construction`; dados: `Ic2ConstructionData`; texturas: `tools/textures/ic2_construction.py`; testes: `Ic2ConstructionDataTest` (arquivos gerados), `ScaffoldRuleTest` (regra pura) e `Ic2ConstructionGameTests` (no mundo).

**Escala da resistência a explosão.** Na 1.2.5, `setStrength(d)` dava ao bloco uma resistência guardada de pelo menos `d × 5`, `setBlastResistance(r)` a trocava por `r × 3`, e a explosão lia o valor guardado dividido por 5. O jogo atual guarda o valor que a explosão lê. Por isso cada número abaixo é o que a explosão da 1.2.5 lia: dureza 4 sem resistência própria dá 4; resistência 150 dá 150 × 3 ÷ 5 = 90.

## Blocos de metal

A 1.2.5 tinha um só bloco com quatro variantes: cobre, estanho, bronze e urânio. Aqui:

- O bloco de cobre é o do jogo (`minecraft:copper_block`), decisão do projeto; ele não precisa de receita nova.
- O bloco de estanho já existe no núcleo (`tin_block`).
- Novos: `bronze_block` e `uranium_block`.

Os dois novos: dureza 4, resistência 4, som de metal, picareta de qualquer nível (o material ferro da 1.2.5 exige ferramenta, mas o mod não pedia nível). Cada um se quebra em si mesmo.

Aparência: o bloco de bronze tem a mesma textura nos seis lados; o de urânio tem uma textura no topo e no fundo e outra nas quatro laterais.

Receitas, de bancada: nove lingotes (3 × 3) fazem um bloco, e um bloco sozinho na grade devolve nove lingotes, para o bronze e para o urânio.

Etiquetas: `c:storage_blocks/bronze` e `c:storage_blocks/uranium` (bloco e item), e as duas também em `c:storage_blocks`.

## Pedra, vidro e porta reforçados

Os três têm a resistência a explosão 150 da 1.2.5, que a explosão lia como 90 (150 × 3 ÷ 5); é o valor que a explosão do IC2 e a do jogo leem aqui.

| Bloco | Id | Dureza | Resistência | Som | Ferramenta |
|---|---|---|---|---|---|
| Pedra reforçada | `reinforced_stone` | 80 | 90 | metal | picareta de ferro ou melhor |
| Vidro reforçado | `reinforced_glass` | 5 | 90 | vidro | nenhuma |
| Porta reforçada | `reinforced_door` | 50 | 90 | metal | picareta de ferro ou melhor |

- **Pedra reforçada.** Bloco cheio comum; quebrada com a ferramenta certa, cai ela mesma.
- **Vidro reforçado.** É o vidro do jogo com outros números: transparente, sem desenhar a face entre dois vidros reforçados encostados, não deixa criatura nascer em cima, não sufoca nem conduz redstone. Como o vidro da 1.2.5 (a classe do mod herda a do vidro sem mudar o drop), quebrado não dá nada, a não ser com Toque Suave, que devolve o bloco.
- **Porta reforçada.** É a porta de ferro do jogo com a dureza e a resistência acima: a mão não a abre (o clique não faz nada), só a redstone. Ocupa dois blocos; quebrada, dá um item (pela metade de baixo). Um pistão a destrói, como a porta de ferro. A porta da 1.2.5 era um bloco e um item com ids diferentes; aqui, como as portas do jogo, o bloco e o item têm o mesmo id.

Receitas (bancada):

- 8 pedras reforçadas: pedra em volta, liga avançada no centro (`SSS` / `SAS` / `SSS`).
- 7 vidros reforçados, em duas formas: `GAG` / `GGG` / `GAG` e `GGG` / `AGA` / `GGG` (G vidro, A liga avançada).
- 1 porta reforçada: seis pedras reforçadas em duas colunas de três (`SS` / `SS` / `SS`).

A porta entra na etiqueta de bloco `minecraft:doors`, como a porta de ferro (a 26.4 não tem mais a etiqueta de item).
