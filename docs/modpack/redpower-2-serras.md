# RedPower 2: serras e receitas dos microblocos

Fonte: **RedPower 2 pr5b2** (`RedPowerCore-2.0pr5b2`, `RedPowerWorld-2.0pr5b2`), lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

O que cada corte e cada junção dá é regra pura (`Micro`), descrita em `redpower-2-microblocos.md` § Cortar e juntar. Aqui fica o que está em volta dela: como a grade é lida, as serras e as receitas que usam microblocos.

## Cortar, juntar e virar

Uma receita só, `good-old-times:microblock_crafting` (`MicroCraftingRecipe`), cobre os três casos. O arquivo dela tem apenas o tipo. Fonte: `C/CoverRecipe.java:264-339`.

**Como a grade é lida.** O original percorre as 9 casas de uma grade de 3 × 3. Na grade de 2 × 2 do inventário as casas que faltam contam como vazias, então tudo que cabe nela também funciona lá. Cada casa ocupada é uma serra ou uma peça, e a quantidade da pilha não importa: cada casa gasta um item.

| Na grade | O que acontece |
|---|---|
| uma serra e uma peça | corte |
| uma peça, sem serra | virar |
| duas ou mais peças, sem serra | junção |
| duas serras, ou uma serra e duas peças | nada |
| qualquer item que não é serra, microbloco ou, no corte, bloco inteiro de um material | nada |

- **Corte.** A peça é um microbloco ou o bloco inteiro de um dos 59 materiais. Serra e peça têm de se tocar por um lado: acima ou abaixo corta a espessura, ao lado corta o comprimento. Em diagonal ou com uma casa de distância, nada. A posição das duas na grade é livre.
- **Afiação.** A serra corta o material se a sua afiação é igual ou maior do que a dureza dele. A serra de ferro tem 0 e não corta nem pedra: só o que tem dureza 0, como terra, madeira e lã. É assim no original.
- **Junção.** Só microblocos, todos da mesma família e do mesmo material; as espessuras podem ser diferentes. As casas são livres.
- **Anel.** Oito peças iguais em volta do centro vazio da grade de 3 × 3 são o anel que abre o furo. Vale só para coberturas de 1 oitavo. Com o centro ocupado, ou com outra casa vazia, é uma junção comum.
- **Material desconhecido.** Uma peça de um material que esta versão não conhece fica como está: não corta, não junta e não vira.

A serra fica na grade com um uso a menos; o resto é consumido.

**Nada sai de graça.** Nenhum corte, junção ou virada devolve mais do que recebeu, contando quanto de um bloco é preciso para cortar cada peça (`RedPowerCuttingDataTest.nothingComesOutBiggerThanItWentIn`).

## As cinco serras

Fonte: `RedPowerBase.java:337-346`, `RedPowerWorld.java:322-342`, `eloraam/base/ItemHandsaw.java`. Tabela: `tools/tables/redpower-saws.json`; classe `SawItem`.

| Serra | Afiação | Usos | Fio (`F`) |
|---|---|---|---|
| Ferro | 0 | 321 | `minecraft:iron_ingot` |
| Rubi | 1 | 641 | `#c:gems/ruby` |
| Esmeralda | 1 | 641 | `#c:gems/emerald` |
| Safira | 1 | 641 | `#c:gems/sapphire` |
| Diamante | 2 | 1281 | `minecraft:diamond` |

Receita, com graveto (`G`) e barra de ferro (`I`):

```
G G G
. I I
. F F
```

- **Usos.** São os do original (320, 640 e 1280) mais um: a 1.2.5 só quebrava a ferramenta quando o dano passava do máximo (decisão do dono, 2026-12-22). Cada craft gasta um uso (`C/CoverLib.java:112-114`, `RedPowerCore.java:86-104`), e depois do último a casa da grade fica vazia.
- **Sem conserto.** Duas serras gastas não se juntam, nem na grade, nem na bigorna, nem no rebolo. O item não tem `minecraft:max_damage`; a barra de desgaste é desenhada por `CraftToolItem`.
- **Na mão.** A serra é segurada como ferramenta e virada ao contrário, como a vara de pesca: na 1.2.5 as duas pediam o mesmo giro de meia volta (`isFlippedWhenWielded`). O jogo atual dá esse giro à vara com o modelo `item/handheld_rod`, e as serras usam o mesmo.
- **Conquista.** "Um Corte Mais Fino" (`redpower/saw`) vem de ter uma serra de diamante. No original ela pendia da conquista dos diamantes do jogo (`RedPowerBase.java:300`, `:307`); aqui fica na aba RedPower 2, abaixo da raiz.

## Receitas com microblocos

Fonte: `RedPowerBase.java:347`, `:351-354` e `:361-364`. O original dá cada peça por um número: o byte de cima é a forma e o de baixo, o material (`C/CoverLib.java:116` em diante). A forma sai de `damageToCoverData`, onde os bits a partir do 20 são a família (0 cobertura, 16 tira) e os quatro seguintes, os oitavos. O material sai de `tools/tables/redpower-covers.json`.

| Número | Em hexadecimal | Valor da forma em `damageToCoverData` | Forma | Material |
|---|---|---|---|---|
| 5649 | `0x1611` | 22: 16908544 = `0x1020200`, família 16, 2 oitavos | `strip_2` | 17, `iron` |
| 4115 | `0x1013` | 16: 131328 = `0x20100`, família 0, 2 oitavos | `cover_2` | 19, `diamond` |
| 19 | `0x0013` | 0: 65536 = `0x10000`, família 0, 1 oitavo | `cover_1` | 19, `diamond` |
| 4113 | `0x1011` | 16: 131328 = `0x20100`, família 0, 2 oitavos | `cover_2` | 17, `iron` |
| 17 | `0x0011` | 0: 65536 = `0x10000`, família 0, 1 oitavo | `cover_1` | 17, `iron` |

- **Trefila de Diamante** (`diamond_drawplate`): quatro tiras de ferro de 2 oitavos em cruz, com uma cobertura de diamante de 2 oitavos no meio. Nenhuma outra espessura serve.
- **Pastilha de Silício** (`silicon_wafer`): um Tarugo de Silício e uma serra de diamante, em qualquer lugar da grade, dão 16. Só a de diamante, com qualquer desgaste; ela fica com um uso a menos.
- **De volta ao material**, uma peça sozinha na grade:

| Peça | Dá | Arquivo |
|---|---|---|
| cobertura de diamante de 2 oitavos | 2 diamantes | `diamonds_from_panel` |
| cobertura de diamante de 1 oitavo | 1 diamante | `diamond_from_cover` |
| cobertura de ferro de 2 oitavos | 2 barras de ferro | `iron_ingots_from_panel` |
| cobertura de ferro de 1 oitavo | 1 barra de ferro | `iron_ingot_from_cover` |

Um bloco cortado em coberturas de 1 oitavo devolve 8 dos 9 diamantes ou barras de que foi feito.
