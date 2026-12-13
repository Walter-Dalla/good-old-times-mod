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

## Construção de um molde

O construtor põe a âncora do molde (já girado para a sua direção) na sua própria posição e anda duas listas, cada célula em coordenadas do mundo. Dentro de uma camada a ordem é x, depois z.

| Lista | Ordem das camadas | Quem entra | Maciez esperada |
|---|---|---|---|
| Limpeza | de cima para baixo | toda célula "sem bloco" (ou nada) | macia |
| Montagem | de baixo para cima | toda célula "bloco" | sólida |

"Macio" é o ar e os blocos que o construtor pode cobrir (água, por exemplo); a camada do jogo diz quais são.

**Próxima célula.** A limpeza vem antes, enquanto tiver células; depois a montagem. Na lista da vez, a célula da frente:

- se a maciez do mundo ali **já é** a esperada (limpeza sobre um bloco macio, montagem sobre um bloco sólido), ela sai da lista e a próxima é olhada, na mesma chamada;
- senão, uma célula de limpeza sai da lista e vai para o robô como "limpar";
- uma célula de montagem tira **um** item do primeiro espaço de material do inventário que der um (o espaço do molde não é material; depois vêm os inventários vizinhos) e vai para o robô com esse item. Se nenhum espaço dá item, nada sai e a célula **fica na frente** da lista: o construtor espera material.

Qualquer item serve de material: o robô usa o item sobre o topo do bloco de baixo, como um jogador.

**Fim.** O construtor está pronto quando, depois de uma chamada, as duas listas estão vazias (antes da primeira chamada ele nunca está pronto).

Ex.: molde 2 x 2 x 2 com "bloco" em (0, 0) e (1, 1) de cada camada (x, z), âncora na origem, mundo vazio: a primeira chamada anda a limpeza inteira (tudo ar, nada a limpar) e não entrega nada; as seguintes entregam (0,0,0), (1,0,1), (0,1,0), (1,1,1), um item cada.
