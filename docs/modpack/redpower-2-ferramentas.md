# RedPower 2: ferramentas

Especificação das ferramentas de gema, das foices, do athame e do encantamento Disjunção do RedPower 2 pr5b2, lida no código decompilado do modpack (`.reference/ftb-retro/decompiled-named/RedPowerWorld-2.0pr5b2/`, arquivos `RedPowerWorld`, `ItemCustomPickaxe` e irmãos, `ItemSickle`, `ItemAthame` e `EnchantmentDisjunction`) e escrita aqui com palavras próprias. O código do mod é escrito a partir deste texto.

Regra pura da foice: `SickleRule` (teste `SickleRuleTest`).

**Durabilidade.** As ferramentas duram o mesmo que na 1.2.5. Lá a ferramenta quebrava só quando o dano passava do número declarado no código; no jogo atual ela quebra quando o dano chega à durabilidade. Por isso os números de uso abaixo são o declarado mais um (501 para 500, 101 para 100), e são a durabilidade do item (decisão do dono, 2026-12-23).

## Ferramentas de gema

Picareta, machado, pá, enxada e espada de rubi, de esmeralda (a do jogo) e de safira. As três gemas são iguais em tudo:

- 501 usos;
- velocidade de escavação 8, a do diamante;
- nível de mineração do ferro: tiram minério de diamante, não tiram obsidiana;
- valor de encantamento 15; o da espada é 10.

| Ferramenta | Dano |
|---|---|
| Picareta | 2 |
| Machado | 3 |
| Pá | 1 |
| Enxada | 1 |
| Espada | 7 |

O dano é o da 1.2.5; a velocidade de ataque é a da ferramenta correspondente do jogo atual.

**Receitas:** as formas do jogo, com a gema no lugar do material e gravetos no cabo.

## Foices

Um item por pilha. Usos:

| Foice | Usos |
|---|---|
| Madeira | 60 |
| Pedra | 132 |
| Ferro | 251 |
| Ouro | 33 |
| Diamante | 1562 |
| Rubi, esmeralda, safira | 501 |

**Corte.** Quando um jogador quebra qualquer bloco com a foice, ela ceifa o quadrado de 5 × 5 centrado nele, só na mesma altura: cada planta ali é retirada e solta o que soltaria se o jogador a tivesse quebrado. Os outros blocos ficam, e o que está acima ou abaixo não é olhado.

- As 25 posições são percorridas com x de −2 a 2 e, para cada x, z de −2 a 2.
- Planta é o que a 1.2.5 tratava como tal: flores, grama, samambaia, arbusto morto, mudas, cogumelos, trigo, hastes de abóbora e melancia, fungo do Nether, vitória-régia, e a flor de índigo e o linho do próprio RedPower. Folhas, trepadeiras e cana-de-açúcar não são.
- Aqui, planta é a classe de vegetação do jogo atual. Ela cobre todas as da lista e também as plantas que a 1.2.5 não tinha, como azaleia, tapete de folhas, pepino-do-mar e ervas marinhas: a foice corta essas também.
- O original só solta os itens quando o jogador pode colher o bloco. Para plantas isso não muda nada: nenhuma exige ferramenta.
- O golpe que cortou alguma planta gasta **1 uso**, não importa quantas. O que não cortou nenhuma não gasta nada.

**Receita** (M = o material: tábuas, pedregulho, barra de ferro, barra de ouro, diamante ou a gema; G = graveto):

```
. M .
. . M
G M .
```

## Athame

Uma adaga de prata com 101 usos, da família das espadas: aceita os encantamentos delas, com valor de encantamento 30.

- Dano 1 em qualquer alvo, o dragão do End incluído, e **25** no enderman.
- O código do original também declara 25 no dragão, mas isso nunca se via no jogo: na 1.2.5 o jogador sempre acerta uma parte do corpo do dragão, que a comparação do mod não reconhecia, e o dano ficava em 1. O mesmo valia para a Disjunção, porque nenhum encantamento de dano agia sobre as partes. Aqui vale o que se via: nenhum dos dois dá dano a mais no dragão (decisão do dono, 2026-12-22). Fora da cabeça, o dragão reduz o golpe, como faz com qualquer arma.
- Escava todo bloco na velocidade da mão, sem a vantagem da espada em teia.

**Receita:** uma barra de prata em cima de um graveto.

## Disjunção

Encantamento de arma contra o enderman: **+6 de dano por nível** nele, nada nos demais. No dragão do End também nada, pelo motivo dito no athame.

- Peso 10, níveis de 1 a 5.
- Custo mínimo 5 + 8 × nível; o máximo é o mínimo mais 20.

| Nível | Custo | Dano a mais |
|---|---|---|
| 1 | 13 a 33 | 6 |
| 2 | 21 a 41 | 12 |
| 3 | 29 a 49 | 18 |
| 4 | 37 a 57 | 24 |
| 5 | 45 a 65 | 30 |

- Não convive com outro encantamento de dano (Afiação, Julgamento, Ruína dos Artrópodes).
- Vai em **qualquer espada**. O código do original o declarava só para o athame, mas a mesa de encantamentos escolhia pelo tipo de arma, então no modpack ele saía em toda espada. Vale o comportamento do modpack (decisão do dono, 2026-12-13).

## Adiado

As serras de mão, incluídas as três de gema, dependem dos microblocos. Ver `redpower-2.md` § Adiado.
