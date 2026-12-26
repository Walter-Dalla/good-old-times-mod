# RedPower 2: pintura

Especificação das latas de tinta, dos pincéis, da carda de lã e da trefila de diamante do RedPower 2 pr5b2, lida no código decompilado do modpack (`.reference/ftb-retro/decompiled-named/`, arquivos `ItemPaintCan`, `ItemPaintBrush`, `ItemWoolCard`, `ItemDrawplate`, `RedPowerWorld`, `RedPowerBase` e `RedPowerCore`) e escrita aqui com palavras próprias. O código do mod é escrito a partir deste texto.

Regra pura: `PaintRule` (teste `PaintRuleTest`).

As 16 cores são as do jogo, na ordem: branco, laranja, magenta, azul-claro, amarelo, verde-limão, rosa, cinza, cinza-claro, ciano, roxo, azul, marrom, verde, vermelho, preto.

## Itens e usos

| Item | Pilha | Usos | No fim |
|---|---|---|---|
| Lata de tinta vazia | 64 | não gasta | |
| Lata de tinta de uma cor (16) | 1 | 16 | vira a lata vazia |
| Pincel seco | 64 | não gasta | |
| Pincel de uma cor (16) | 1 | 16 | vira o pincel seco |
| Carda de lã | 1 | 64 | quebra |
| Trefila de diamante | 1 | 256 | quebra |

Nenhum dos que gastam pode ser consertado nem encantado.

**Desgaste salvo.** O item guarda só `minecraft:damage`, o número de usos gastos, e não tem `minecraft:max_damage`. Com os dois componentes, o jogo de hoje junta dois itens iguais na bancada, no rebolo e na bigorna, o que o original proíbe; na bancada as duas ferramentas ainda ficariam na grade, e a junção daria uma terceira de graça. Sem a durabilidade do jogo, a barra de desgaste é desenhada pela classe do item (`CraftToolItem`), e a linha de durabilidade das dicas avançadas (F3+H) não aparece.

**Último uso.** Os números são os usos que o item dá, os mesmos da 1.2.5 (decisão do dono, 2026-12-22). O original declara um a menos como dano máximo (15, 15, 63 e 255), mas lá a ferramenta só acabava quando o dano passava dele: a lata e o pincel no 16º uso, a carda no 64º e a trefila no 256º. Vale o mesmo para o alicate do IndustrialCraft 2 (`industrialcraft-2-ferramentas.md`).

## Usar a lata

Com uma lata de cor na mão, o clique direito procura, da primeira à nona casa da barra de atalhos, a primeira que tenha **exatamente um** pincel seco. Esse pincel vira o da cor da lata, novo, na mesma casa, e a lata perde um uso. Uma pilha de dois ou mais pincéis secos é pulada, e as casas fora da barra não são olhadas. Sem um pincel que sirva, nada acontece e a lata não gasta. O braço não balança, e no modo criativo o pincel é pintado mas a lata não gasta.

## Usar o pincel

O pincel pinta um bloco que aceite tinta e gasta um uso só quando a pintura muda algo. O único bloco que aceita tinta é o tubo pneumático, de qualquer dos três tipos (`redpower-2-tubos.md`).

- O clique direito, agachado ou não, pinta o tubo inteiro, e só vale no meio do bloco: numa cobertura do mesmo bloco nada acontece.
- Um tubo que já tem aquela cor fica como está, e o pincel não gasta.
- No 16º uso o pincel vira o pincel seco, na mão.
- No modo criativo ele pinta e não gasta.

**Tirar a tinta.** Não há como limpar um tubo (`RedPowerMachine-2.0pr5b2/eloraam/machine/TileTube.java:156-168`). Outra cor vai por cima da que havia, e um tubo quebrado cai sem pintura.

## Ferramentas que se gastam na bancada

A lata de cor, a carda e a trefila não são consumidas pela receita: ficam na grade com um uso a menos. No último uso, a lata deixa a lata vazia no lugar, e a carda e a trefila somem. Uma ferramenta já gasta serve na receita tanto quanto uma nova.

## Receitas

| Resultado | Receita |
|---|---|
| 1 lata vazia | 7 chapas de estanho em U: as duas laterais inteiras e o meio da linha de baixo |
| 1 lata de uma cor | sem forma: lata vazia, 1 corante da cor, 2 sementes de linho |
| 1 pincel seco | lã em cima à esquerda, graveto embaixo à direita (diagonal de 2 × 2) |
| 1 pincel de uma cor | sem forma: lata da cor (fica na grade) e pincel seco |
| 1 carda de lã | coluna: fio fino de ferro, tábuas, graveto |
| 4 linhas | sem forma: carda de lã (fica na grade) e 1 lã de qualquer cor |
| 1 fio fino de cobre | sem forma: trefila (fica na grade) e 1 barra de cobre |
| 1 fio fino de ferro | sem forma: trefila (fica na grade) e 1 barra de ferro |

A lata azul aceita qualquer corante azul, o índigo incluído.

A receita da própria trefila usa microblocos: ver `redpower-2-serras.md`.
