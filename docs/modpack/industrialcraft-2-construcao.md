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

## Grade de ferro

Bloco `iron_fence`: dureza 1,5, resistência 3 (o 5 da 1.2.5 lido como 5 × 3 ÷ 5), som de metal, picareta de qualquer nível; quebrada, cai ela mesma.

**Ligações.** Liga-se a outra grade de ferro como uma cerca e, só no desenho, estende um trilho até uma cerca de madeira encostada (a cerca de madeira não se liga de volta). O desenho é o da cerca do jogo: poste de 0,375 a 0,625 e dois trilhos de dois pixels de largura, de 0,375 a 0,5625 e de 0,75 a 0,9375 de altura; os números da 1.2.5 coincidem com os do modelo do jogo.

**Poste.** Uma grade sem outra grade de ferro em nenhum dos quatro lados (cerca de madeira não conta) é um poste: a caixa de colisão e a de seleção são só o poste, de 0,375 a 0,625 e um bloco de altura. Uma grade com pelo menos uma grade de ferro ao lado colide como a célula inteira, com um bloco e meio de altura, e a seleção é o bloco inteiro.

**Carga.** O estado `power` (0 a 15) é a carga do poste; o magnetizador (aparelhos) a enche. Sem carga, ela fica em 0.

**Jogador no poste.** A cada tick em que um jogador ocupa a célula de um poste:

1. Com carga acima de 0 e botas de metal nos pés, o poste perde 1 de carga e o jogador sobe: a velocidade vertical ganha 0,075; se ficou positiva, é multiplicada por 1,03 e a distância de queda volta a 0; depois ela é limitada a 0,3 se o jogador está agachado, ou a 1,5 se não está.
2. Senão, se o jogador está agachado: caindo mais rápido que 0,25 por tick, a velocidade vertical é multiplicada por 0,9 (ele desliza devagar); caso contrário, a distância de queda volta a 0.

Contam como botas de metal: as de ferro, de ouro e de malha do jogo, e as do IC2 que se declaram de metal, isto é, as de bronze, as nano, as quânticas e as estáticas. As botas de borracha não contam.

A carga só é gasta no servidor; o movimento vale dos dois lados, como o jogador do cliente se move por conta própria.

Receita (bancada): 12 grades de seis lingotes de ferro refinado em duas fileiras de três (`III` / `III`).

## Folha de borracha

Bloco `rubber_sheet`, o "trampolim de borracha" do IC2: uma placa de um oitavo de bloco de altura (0 a 0,125), que é também a caixa de colisão. Dureza 0,8, resistência 1,2 (o 2 da 1.2.5 lido como 2 × 3 ÷ 5), som de lã, sem ferramenta; quebrada, cai ela mesma.

**O que a segura.** Uma folha só fica (e só pode ser posta) se tiver, em pelo menos um dos quatro lados, um bloco sólido opaco inteiro ou outra folha. O que está embaixo não conta. Quando um vizinho muda e nenhum lado a segura mais, ela se solta como item.

**Esticada sobre o vazio.** Todo o efeito abaixo só vale quando o bloco de baixo não é um bloco sólido inteiro (o critério do jogo para conduzir redstone); uma folha deitada no chão é só um tapete.

A cada tick em que uma entidade ocupa a célula da folha:

1. **Peso.** Se a entidade é uma criatura (jogador incluído) e a folha não aguenta peso, a folha some, sem deixar item. Ela aguenta peso quando a fileira de folhas que passa por ela, no eixo x ou no eixo z, está presa nas duas pontas. Em cada sentido, a busca anda de folha em folha a partir dela mesma: acha um bloco sólido opaco na fileira, ou uma folha com bloco sólido opaco embaixo, e aquele sentido está preso; acha qualquer outra coisa, e não está. Basta um dos dois eixos com os dois sentidos presos.
2. **Pulo.** Senão, se a entidade cai a 0,4 por tick ou mais rápido, ela quica: a distância de queda volta a 0, as velocidades em x e em z são multiplicadas por 1,1, e a vertical é multiplicada por −1,3 se for uma criatura pulando, por −0,1 se for um jogador agachado, e por −0,8 em qualquer outro caso (criatura parada, item, flecha).

A folha da 1.2.5 guardava num dado do bloco que já tinha passado na conta de peso, até um vizinho mudar; aqui a conta é feita de novo a cada vez, sem estado (o resultado só difere se uma folha distante da fileira mudar sem tocar nesta).

Receita (bancada): 3 folhas de seis borrachas em duas fileiras de três (`RRR` / `RRR`).
