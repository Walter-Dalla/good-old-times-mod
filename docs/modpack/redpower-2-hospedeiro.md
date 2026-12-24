# RedPower 2: o bloco dos microblocos

Fonte: **RedPower 2 pr5b2** (`RedPowerCore-2.0pr5b2`), lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

O que cabe junto, onde fica cada peça e que caixas se desenham são regras puras, em `redpower-2-microblocos.md`. Aqui está o bloco que guarda as peças: `MicroHostBlock`, `MicroHostBlockEntity`, `MicroPart` e o item `MicroItem`.

## Bloco e formato salvo

Um só bloco (`microblock`), uma só entidade de bloco e um só item servem a todas as formas e materiais. O bloco não tem item próprio: os itens são as peças.

| Propriedade | Valor |
|---|---|
| Dureza e resistência | 0,1 (`RedPowerCore-2.0pr5b2/eloraam/base/BlockMicro.java:12-15`); a de cada peça é a do seu material |
| Luz | passa; o bloco não emite |
| Peças | até 29, uma por lugar (0 a 28) |

**O que o original guarda.** `C/TileCovered.java:10-11` tem dois campos: a máscara dos lugares ocupados (zero ao nascer) e 29 valores, um por lugar. `C/TileCoverable.java` não tem nenhum. Nada roda por tique: a entidade diz que não se atualiza (`C/TileCovered.java:17-19`). O nosso também não.

**Chaves salvas.** O original grava `cvm`, a máscara, e `cvs`, dois bytes por lugar ocupado: o número do material e o da forma (`C/TileCovered.java:117-156`). Esses números dependem da ordem de registro. Aqui se grava a lista `parts`, com um registro por peça:

| Chave | Valor |
|---|---|
| `place` | o lugar, 0 a 28 |
| `shape` | o texto da forma, `cover_1` a `column_3` |
| `material` | o id do material em `MicroMaterials` |

O item leva o componente `good-old-times:microblock` com os mesmos `shape` e `material`. Texto no lugar de número: um material novo na tabela não muda o significado do que já está salvo.

**Ao carregar:**

- um lugar fora de 0 a 28, uma forma desconhecida ou de outra família que a do lugar, um registro sem material e um lugar repetido são pulados, cada um com uma linha de log. O resto carrega;
- um **material desconhecido fica**: é gravado de novo como veio e aparece com a textura de falta do jogo;
- o encaixe não é conferido de novo.

O cliente recebe a mesma lista, com o chunk e a cada mudança.

## Forma

O contorno e a colisão são a soma das caixas inteiras das peças (`MicroGeometry.bounds`; `C/TileCoverable.java:81-172`). A cobertura oca conta inteira: ninguém passa nem mira pelo furo. São dois métodos, `aimShape` e `collisionShape`, hoje iguais.

## Desenho

`MicroModels` tem um modelo de bloco e um de item, em código. As caixas, as faces e o recorte da textura vêm de `MicroGeometry`; as texturas são as do modelo do bloco de cada material, face por face, e por isso seguem o pacote de recursos. O modelo lê só os dados da entidade de bloco: antes de eles chegarem não desenha nada.

O que `C/CoverRenderer.java` e `C/RenderCovers.java` fazem, e o que é feito aqui:

| Efeito do original | Aqui |
|---|---|
| Peças encolhidas, na ordem do original, e só as faces que aparecem (`render`, `renderShell`, `renderOthers`) | desenhado (`MicroGeometry.pieces`) |
| Cubo do bloco para as faces de fora, um material por lado (`renderShell`) | desenhado |
| Textura cortada pela caixa, sem esticar nem mudar de lugar (`setTexFlags(55)`, `C/RenderContext.java:321-366`) | desenhado; a face de baixo segue o modelo de hoje, espelhada em relação à de 1.2.5, como a de qualquer bloco |
| Textura por face do material (`setTex`) | desenhado; o rosto da abóbora olha para o sul, como no original |
| Luz de cada lado: 0,5, 1, 0,8 e 0,6 (`setLocalLights`) | desenhado: são os valores do jogo |
| Sombra suave nos cantos (`renderGlobFaces`) | desenhado, pela conta do jogo de hoje |
| Recuo de um milésimo de pixel na borda da textura (`C/RenderContext.java:275-280`) | não desenhado: o atlas de hoje não precisa |
| Desenho com folga em volta (`renderShrink`, `startShrink`) | não desenhado aqui: é da prévia (`C/RenderHighlight.java`) |
| Rachaduras da quebra sobre as peças (`RedPowerWiring-2.0pr5b2/eloraam/wiring/RenderRedwire.java:39-43`) | pelo jogo, com o mesmo modelo **(a verificar no cliente)** |

Uma face no lado do bloco que o vizinho tapa não é desenhada; o original a desenhava sem que se visse. O vidro usa a camada translúcida, como o do jogo.

**O item** (`RenderRedwire.java:106-420`) é a peça sozinha no meio do bloco: a placa em pé, a oca com quatro barras, o canto como um cubo, a tira como uma barra em pé e a coluna com uma base e um topo de 1/8 de altura, 0,05 mais largos de cada lado. O original arredonda a metade da espessura para três casas (0,063); aqui é exata.

**Prova** (`MicroOverlapTest` e, num cliente de verdade, `MicroDrawClientTest`): nenhuma peça desenhada se sobrepõe a outra, fora os três casos que o original também tem (`redpower-2-microblocos.md`, § O que ainda se sobrepõe), e nada pisca com a câmera um milésimo de bloco ao lado; com as caixas inteiras o mesmo teste acusa o defeito.

**Custo.** A primeira medida comparava com lajes, que escondem os lados umas das outras e o chão, e descontava o quadro do chão vazio: a conta dividia por quase zero. Agora a comparação é com grades de ferro soltas, uma por posição, que não escondem nada: 90.000 faces desenhadas contra 90.422 dos microblocos, com as 10.000 do chão nos dois. As grades têm menos área (cerca de 0,56 contra 1,6 por bloco) e o poste delas não usa a sombra suave, o que pesa contra os microblocos. Uma rodada de cada cena é descartada e cinco contam, com a ordem trocada; vale a mediana, e rodadas que diferem mais de 25% invalidam a medida. A montagem é o tempo de construir as 49 seções de uma vez, numa só thread; a espera real do jogador, do preenchimento até nada mais esperar, é lida uma vez por quadro e por isso só tem o limite, não a exigência de rodadas iguais. As lajes ficam como informação.

| Medida, desenho por software (llvmpipe), 24/12/2026 | Grades | Microblocos | Razão |
|---|---|---|---|
| Quadro, mediana | 47,1 ms | 45,9 ms | 0,97 |
| Montagem das 49 seções, mediana | 51,9 ms | 174,0 ms | **3,35** |
| Do preenchimento até tudo montado, mediana | 147 ms | 246 ms | 1,67 |

O limite é 2. **Não passou, e a medida não é válida**: outro processo carregou a máquina e uma rodada dos microblocos saiu do dobro ao triplo das outras. Uma segunda execução, com a máquina ainda mais cheia, também não vale (0,98, 4,23 e 0,92). Nas dez rodadas das duas, porém, a montagem dos microblocos nunca ficou abaixo de 2,5 vezes a das grades da mesma rodada. Esses números são de antes da montagem mais barata, descrita abaixo.

**Montagem mais barata.** Um perfil da montagem numa thread só, com as mesmas 10.000 posições, mostrou para onde iam os 193 ms: 47 na luz das faces do próprio microbloco e 16 nos vértices, que ficam; 32 em perguntar a forma de colisão para a sombra dos vizinhos, 25 em calcular caixas, cantos e texturas e 10 em copiar a lista de peças, que saíram. O que mudou, sem mudar o desenho:

- o modelo guarda pronto o desenho de cada combinação de peças (até 4.096; passando disso, refaz todas) e o perde quando os recursos são recarregados;
- a entidade de bloco guarda a cópia das peças que o modelo lê, até a próxima mudança;
- a entidade de bloco já sabe se as peças enchem o bloco inteiro, a única coisa que a sombra pergunta.

| Perfil, **não é a medida que decide** | Grades | Microblocos | Razão |
|---|---|---|---|
| Antes | 64 ms | 193 ms | 3,0 |
| Depois | 60 ms | 115 ms | 1,9 |

A medida que decide, com a máquina quieta e o limite de 2, ainda não foi refeita **(a verificar no cliente)**.

## Nomes e busca

- O nome do item é o da forma com o nome do bloco do material no meio: "Laje de Mármore". São 31 chaves, `item.good-old-times.microblock.<forma>`. Um material desconhecido mostra o seu id.
- Só têm nome sem número as placas de 1, 2 e 4 oitavos (cobertura, painel e laje, inteiras ou ocas). As outras formas dizem a espessura; a coluna diz o lado, que é o dobro do número da forma: `column_1` é a "Coluna (2/8)", feita da "Tira (2/8)".
- Os microblocos não estão em aba nenhuma do modo criativo. A busca acha os 1.829 (31 formas em 59 materiais), na ordem da tabela de materiais.
- A tabela de saque do bloco é vazia: o que cai são as peças, e quem as conhece é o código.

## Diferenças

- **Bloco vazio.** No original, um bloco sem peças some quando um vizinho muda (`C/TileCovered.java:27-31`). Aqui o bloco sem peças, que só um comando cria, fica: não tem caixa nem desenho.
