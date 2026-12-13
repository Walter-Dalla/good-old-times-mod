# BuildCraft: moldes, plantas e o construtor

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-A-core-3.1.5/` (o modelo da planta, as listas de construção, o robô) e `buildcraft-client-B-builders-3.1.5/` (a mesa do arquiteto e o construtor). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.buildcraft.builders`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `Blueprint` (o modelo: caixa, células, âncora, giro), `BlueprintBuild` (as listas do construtor, nos modos molde e planta) e `BuildRobot` (a fila e o ritmo do robô). O tipo da célula é genérico: a camada pura nunca vê um bloco; a camada do jogo fornece células que levam o estado do bloco, os dados inteiros da entidade de bloco e os requisitos guardados.

Termos: **molde** (template) guarda só "bloco" ou "sem bloco" por célula; **planta** (blueprint) guarda cada bloco.

## Modelo

Um molde ou uma planta é uma **caixa** de células (tamanhos em x, y e z), uma **âncora** dentro dela, um **nome** (opcional, digitado na tela da mesa) e o **tipo** (molde ou planta). Uma célula pode ser "nada": sem bloco no molde, ar na planta.

### Captura

- **Molde**: cada célula da caixa vira "bloco" se o mundo tem ali um bloco que não é ar, e "sem bloco" se tem ar. Com a mesa do arquiteto **energizada por redstone**, as duas marcas se invertem (o ar vira "bloco" e o resto "sem bloco"). Toda célula recebe uma marca.
- **Planta**: cada célula guarda o que o mundo tem ali, o ar incluído.
- **Âncora** = posição da mesa menos o canto mínimo da caixa. Ex.: mesa em (10, 64, 5), caixa a partir de (8, 63, 3): âncora (2, 1, 2).

### Giro à esquerda

Um giro troca os tamanhos x e z; a célula que estava em (x, z) vai para (tamanho z antigo - 1 - z, x); a âncora segue a mesma regra, então a célula sob a âncora continua sob ela. Visto de cima, o conteúdo gira do +x para o +z (no Minecraft atual, isso é a rotação de 90 graus no sentido horário, `Rotation.CLOCKWISE_90`). Cada célula que não é nada recebe também o seu próprio giro (uma direção, um eixo), dado por quem chama.

Ex.: caixa 2 x 1 x 3 com âncora (1, 0, 2); depois de um giro: caixa 3 x 1 x 2, âncora (0, 0, 1); a célula (0, 2) vai para (0, 0), a (1, 0) vai para (2, 1).

### Giros pela direção da mesa e do construtor

A frente da mesa e a do construtor olham para o jogador que os colocou.

| Frente olhando para | Giros na captura (mesa) | Giros antes de construir (construtor) |
|---|---|---|
| oeste (-x) | 0 | 0 |
| norte (-z) | 3 | 1 |
| leste (+x) | 2 | 2 |
| sul (+z) | 1 | 3 |

Os dois são inversos: capturar e construir com a mesma direção somam 4 giros (ou 0) e devolvem o conteúdo, a âncora e o giro de cada célula como estavam. Ou seja, a planta é guardada "como se a mesa olhasse para oeste" e o construtor a recoloca na sua própria direção.

### Caixa numa posição

Com a âncora posta em (x, y, z), a planta cobre de (x - âncora) até (x + tamanho - âncora - 1) em cada eixo. Ex.: caixa 2 x 1 x 3, âncora (1, 0, 2), em (10, 64, 10): de (9, 64, 8) a (10, 64, 10).

### Igualdade

Duas plantas são iguais quando têm o mesmo tipo, os mesmos tamanhos, a mesma âncora e células iguais em todas as posições ("nada" só é igual a "nada"). O nome não conta. A mesa usa isso para não guardar de novo uma captura igual à última que gravou e reusar o número dela.

**Diferença.** No original a comparação tem a verificação de classe invertida (só compara plantas de classes diferentes), então na prática nunca acha duas iguais e toda captura ganha um número novo. Aqui vale a intenção: igualdade por conteúdo. Quem liga a mesa ao armazenamento decide se reusa o número (lane do jogo).
