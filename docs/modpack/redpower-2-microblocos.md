# RedPower 2: a regra dos microblocos

Fonte: **RedPower 2 pr5b2** (`RedPowerCore-2.0pr5b2`, `RedPowerWorld-2.0pr5b2`), lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`, `B/` = `RedPowerCore-2.0pr5b2/eloraam/base/`.

Este documento descreve só as regras puras, em `com.goodoldtimes.redpower.micro`. O bloco, o item, as receitas e a tela têm os seus próprios documentos. Cada regra roda ao lado do original em `tools/oracle/run.sh` (casos `microblocks`, `redpower-shrink` e `redpower-bench`).

## Formas

Uma peça tem uma **família** e uma **espessura** em oitavos de bloco (`Micro.Shape`). São 31 formas:

| Família | O que é | Oitavos | Texto |
|---|---|---|---|
| cobertura | placa em uma face | 1 a 7 | `cover_1` … `cover_7` |
| oca | a mesma placa com um furo no meio, da metade do lado | 1 a 7 | `hollow_1` … `hollow_7` |
| canto | cubo em um dos oito cantos | 1 a 7 | `corner_1` … `corner_7` |
| tira | barra em uma das doze arestas | 1 a 7 | `strip_1` … `strip_7` |
| coluna | barra pelo centro do bloco | 1 a 3 | `column_1` … `column_3` |

Na coluna, o número é a metade do lado: `column_3` tem 6/8 de lado. O texto é o que se grava no mundo; o número do original não é gravado. Ele não segue a espessura: em coberturas de face a ordem é 1, 2, 4, 3, 5, 6, 7 oitavos, e em cantos e tiras também (`C/CoverLib.java:460-525`). Só o desenho depende dessa ordem.

## Materiais

São 59, cada um com um id nosso, um bloco e uma dureza: 34 de `RedPowerBase.java:258-291` e as 16 lãs de `:294`, em `RedPowerCore-2.0pr5b2`, e 9 de `RedPowerWorld-2.0pr5b2/RedPowerWorld.java:297-376`. `tools/extract/redpower-covers.py` extrai a lista, escreve `tools/tables/redpower-covers.json` e gera `MicroMaterials`; uma linha que o script não conhece é erro.

- O **id** é o que se grava no mundo, junto com o texto da forma. É a chave do original em minúsculas (`marbleBrick` vira `marble_brick`); as lãs usam o nome de cor de hoje (`light_gray_wool`).
- A **dureza** é o nível mínimo da serra: 0, 1 ou 2.
- Só o **vidro** é transparente: não tapa o que está atrás e não serve de apoio.

Blocos de 1.2.5 que hoje são outros ou vários, conferidos no metadado e nas texturas da época:

| Material | 1.2.5 | Hoje |
|---|---|---|
| `pumpkin` | abóbora, com rosto | `minecraft:carved_pumpkin` |
| `slab` | laje de pedra, metadado 0 | `minecraft:smooth_stone` |
| `snow` | bloco de neve (id 80), não a camada | `minecraft:snow_block` |
| `sandstone`, `sandstone1`, `sandstone2` | arenito, metadados 0, 1 e 2 | arenito, cinzelado, cortado |
| `stonebrick`, `stonebrick1`, `stonebrick2`, `stonebrick3` | tijolos de pedra, metadados 0 a 3 | lisos, musgosos, rachados, cinzelados |
| `wood`, `wood1`, `wood2`, `wood3` e `planks`… | troncos e tábuas, metadados 0 a 3 | carvalho, abeto, bétula, selva |
| `rplog` | tronco de seringueira do RedPower | `good-old-times:rubber_wood` |
| `emerald_block` | bloco de esmeralda do RedPower | `minecraft:emerald_block` |

Diferença: no original os lados do material `slab` têm a borda da laje; `minecraft:smooth_stone` tem a mesma face nos seis lados.

## Lugares

São 29 lugares, um por peça:

| Lugares | O que são | Faces que tocam |
|---|---|---|
| 0 a 5 | faces, na ordem y-, y+, z-, z+, x-, x+ | uma |
| 6 a 13 | cantos; o número menos 6 soma 1 se é z+, 2 se é x+ e 4 se é y+ | três |
| 14 a 25 | arestas: y-z-, y-z+, y-x-, y-x+, z-x-, z+x-, z-x+, z+x+, y+z-, y+z+, y+x-, y+x+ | duas |
| 26 a 28 | colunas nos eixos y, z e x | nenhuma |

O lugar 29 é o centro, de fios encapados, tubos e canos. Não é lugar de microbloco.

## O que cabe junto

`Micro.fits` recebe as peças de um bloco, as faces com fio e se há fio encapado. Fonte: `C/CoverLib.java:1008-1660`.

Primeiro, as medidas:

- Duas peças opostas somam no máximo 8 oitavos. Vale para faces opostas, para os quatro cantos de uma mesma face e para as quatro tiras de uma mesma direção.
- **Exceção, mantida:** no grupo das tiras verticais (18 a 21) o original põe o lugar 22 onde a simetria pede o 21. A tira do lugar 21 não é medida contra as outras três; a do 22 é.
- Uma cobertura ou tira somada a um canto ou tira do lado oposto dá no máximo 8. Um canto ou tira no mesmo lado não pode ser mais fino do que a peça maior em que encosta.
- Uma coluna somada a qualquer outra peça dá no máximo 4, menos com as faces do seu próprio eixo.

Depois, a ocupação, da peça mais grossa para a mais fina e, em cada espessura, na ordem faces, tiras, cantos. Cada peça ocupa cantos e arestas do bloco:

- Peças de 4 oitavos ou mais não dividem canto nenhum entre si.
- Peças de 1 a 3 oitavos: a cobertura e a tira só não cabem quando todos os seus cantos já estão tomados por peças grossas; a tira também não divide a sua aresta; o canto exige o seu livre.
- Ocas vêm depois das coberturas de 2 oitavos e antes das de 1. Uma oca não divide canto nem aresta com o que já está posto.
- **Exceção, mantida:** as ocas de 1 oitavo não veem umas às outras.
- Coluna não divide o bloco com fio nem com encapado. O encapado exige que nenhuma peça de 2 oitavos ou mais, fora as ocas, tenha tomado canto ou aresta.
- Uma face com fio não aceita peça de 3 oitavos ou mais que toque os seus cantos, nem oca de 3 ou mais. Uma tira não fica na aresta entre duas faces com fio.

**O que a regra não olha:** uma cobertura de 1 ou 2 oitavos na própria face de um fio passa. No original quem recusa é quem coloca, antes de perguntar (`RedPowerWiring-2.0pr5b2/eloraam/wiring/TileWiring.java:207-214` para a cobertura, `MicroPlacementWire.java:81` para o fio). O hospedeiro de um núcleo faz essa recusa.

## O clique

`Micro.tries` dá, em ordem, os lugares a tentar para uma peça; quem coloca fica com o primeiro que aceita. Fonte: `C/CoverLib.java:610-927`.

O ponto clicado escolhe uma **direção**: no meio da face (menos de 1/4 de bloco do centro, nos dois eixos) é a própria face; fora dele, a face vizinha da borda mais próxima.

O clique é **por fora** quando não há peça atingida, quando a face clicada não é o lado de dentro da peça, ou quando a peça é uma coluna ou o centro. Por fora, a peça vai para o bloco vizinho; por dentro, para o bloco clicado. A cobertura foge a isso, como a tabela mostra.

| Família | Tentativas |
|---|---|
| cobertura e oca, direção na borda | por dentro: a direção, neste bloco e depois no vizinho; por fora: só no vizinho |
| cobertura e oca, no meio | por dentro: a face oposta à clicada, depois a clicada, neste bloco; por fora: a clicada neste bloco, depois a oposta no vizinho |
| canto | o canto mais próximo do ponto, no lado oposto à face clicada; por dentro, em seguida, o da própria face |
| tira | só na borda: a aresta entre a direção e a face oposta à clicada; por dentro, em seguida, a da face clicada |
| coluna | só no meio: a coluna do eixo da face clicada |

O empate na **mira** (duas peças com a mesma superfície) é de quem acha a peça atingida, não desta regra: vence o lugar de número menor (`C/BlockMultipart.java:129-141`).

## Cortar e juntar

Fonte: `C/CoverRecipe.java`. O bloco inteiro conta como 8 oitavos.

Cortar (`Micro.cut`), uma serra e uma peça vizinhas na grade:

- Serra acima ou abaixo da peça: corta a **espessura** em duas metades. Bloco inteiro dá 2 coberturas de 4. Coberturas e ocas de 2, 4 e 6 dão duas da metade. As de espessura ímpar, as tiras, os cantos e as colunas não se cortam assim (`:104-122`).
- Serra ao lado: corta o **comprimento**. Cobertura dá 2 tiras, tira dá 2 cantos, da mesma espessura. Bloco inteiro, oca, canto e coluna não se cortam assim (`:38-103`).

Juntar (`Micro.join`), duas ou mais peças da mesma família e material, em qualquer casa e de espessuras iguais ou não:

- Coberturas, e ocas entre si, somam as espessuras até 8; 8 devolve o bloco inteiro (`:156-193`).
- Tiras: a soma dividida por 2 é a espessura da cobertura (`:194-206`).
- Dois cantos: a soma dividida por 2 é a espessura da tira. Três ou mais: dividida por 4, a da cobertura (`:207-228`).
- Tiras e cantos só se juntam quando o resultado tem 1, 2, 4 ou, para virar bloco, 8 oitavos. Dois cantos param em 4.
- Colunas não se juntam.
- Oito coberturas iguais em anel, com o centro vazio, dão 8 ocas, **só em 1 oitavo**. O original procura a peça por um número que nas outras espessuras nunca é o que ele guarda (`:234-255`, chamado em `:327`): nelas o anel não dá nada.

Virar (`Micro.turn`): uma tira sozinha de 2, 4 ou 6 oitavos vira coluna de 1, 2 ou 3, e a coluna volta a ser tira (`:126-150`).

## Mesa de projeto: a regra da reposição

`BenchRefillRule` decide o que a mesa faz ao tirar o resultado: 9 casas de receita e 18 de estoque. Fonte: `B/SlotCraftRefill.java` e `B/ContainerAdvBench.java:150-182`. O bloco e a tela ficam no documento da bancada.

**O que é "igual".** O original compara o id e, só nos itens que têm subtipos por metadado, o metadado (`C/CoreLib.java:90-98`). O gasto de uma ferramenta e os dados extras não contam: uma ferramenta gasta é igual a uma nova. Hoje a chave de comparação é o item sem o seu dano.

**Último uso** (`B/SlotCraftRefill.java:34-72`): a mesa pergunta se grade e estoque, juntos, bastam para fazer de novo.

1. Uma casa da grade não preocupa quando está vazia, quando o item não empilha ou quando tem mais de um. Ferramenta gasta não empilha.
2. Cada pilha do estoque cobre tantas das outras casas quanto a sua quantidade, na ordem das casas.
3. Se sobra casa descoberta, é o último uso.

Um ingrediente que não empilha, portanto, nunca faz o último uso, mesmo sem outro no estoque.

**Depois do craft** (`:74-121`): no último uso nada é reposto, e a grade esvazia. Fora dele, casa por casa:

- a que ficou vazia recebe **um** item igual da primeira casa do estoque que o tenha;
- a que ficou com o recipiente do ingrediente (um balde vazio) troca de lugar com a primeira pilha igual ao ingrediente no estoque. A troca é da pilha inteira, e o recipiente que entrou no estoque pode repor uma casa seguinte;
- sem igual no estoque, a casa fica como está.

**Onde fica o recipiente em 1.2.5:** o jogo o põe primeiro no inventário do jogador e só o deixa na casa quando não há espaço (`CraftingResultSlot.onItemRemoved`, com `Item.insertable` verdadeiro). Com espaço, a casa fica vazia e é reposta; a troca só acontece com o inventário cheio.

**Shift-craft** (`B/ContainerAdvBench.java:150-182`): repete o craft enquanto o resultado cabe no destino. O primeiro acontece mesmo no último uso. Depois de cada um, para quando, nesta ordem:

1. a quantidade feita chegou ao limite: o tamanho da pilha do resultado, ou 16 se ele não empilha;
2. o próximo craft seria o último uso, então o desenho da receita fica na grade;
3. a grade não faz mais nada;
4. a grade passou a fazer outra coisa.
