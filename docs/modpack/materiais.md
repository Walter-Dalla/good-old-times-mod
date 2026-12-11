# Materiais compartilhados: estanho e bronze

Fonte: **IndustrialCraft 2 1.95b** e **RedPower 2 (World) 2.0pr5b2**, do modpack FTB Retro SSP (Minecraft 1.2.5), lidos como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/` e `.reference/ftb-retro/decompiled-named/RedPowerWorld-2.0pr5b2/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.core` (`CoreBlocks`, `CoreItems`, `CoreTags`); dados em `CoreData` (datagen do cliente). Vários mods recriados usam estes metais, por isso eles moram no núcleo e não em um mod.

## O que havia no modpack

- **Dois minérios de estanho.** O IndustrialCraft 2 tinha o seu (dureza 3, resistência a explosão 5, picareta de pedra ou melhor para quebrar) e o RedPower 2 tinha outro, uma variante do seu bloco de minérios (mesma dureza e resistência, qualquer picareta). Os dois soltavam o próprio bloco ao serem quebrados e os dois viravam lingote de estanho na fornalha.
- **Lingote e bloco de estanho.** No IndustrialCraft 2, nove lingotes formavam um bloco de estanho (dureza 4, som de metal) e o bloco voltava a nove lingotes na bancada.
- **Bronze.** O lingote de bronze só saía do IndustrialCraft 2, fundindo o pó de bronze, que se fazia na bancada misturando pó de cobre e pó de estanho. O Forestry também tinha uma receita de bronze, desligada na configuração do modpack.

## O que este mod faz

Decisões do dono do projeto (2026-12-11):

1. Um único minério de estanho para o mod inteiro, no lugar dos dois do modpack; a geração soma as duas passadas originais (ver § Geração).
2. O bronze é só o lingote, sem receita e sem bloco: ele passa a ser obtido quando uma execução futura trouxer as máquinas e os pós.
3. O minério de estanho exige picareta de pedra (a regra do IndustrialCraft 2) e é gerado nas alturas absolutas originais, só substituindo pedra comum, sem variante de ardósia profunda.

Nenhum minério solta metal bruto: os dois blocos soltam a si mesmos, como em 1.2.5.

| Id | Tipo | Propriedades |
|---|---|---|
| `good-old-times:tin_ore` | bloco + item | cor de mapa de pedra, dureza 3, resistência 3, picareta de pedra ou melhor, solta a si mesmo |
| `good-old-times:tin_block` | bloco + item | cor de mapa de metal, dureza 4, resistência 4, som de metal, qualquer picareta, solta a si mesmo |
| `good-old-times:tin_ingot` | item | simples |
| `good-old-times:bronze_ingot` | item | simples, sem receita |

Resistência a explosão: a 1.2.5 guardava o valor configurado multiplicado por 3 e o lia dividido por 5; os blocos de hoje guardam o valor efetivo. O 5 do minério vira 3 na escala atual, o mesmo do minério de ferro do jogo (conferido nos jars da 26.4 e no gametest `CoreGameTests.tinOreResistsLikeIronOre`). O bloco de estanho não definia resistência, então ela seguia a dureza (dureza x 5 na escala antiga), o que dá 4 hoje.

Na aba criativa, os quatro aparecem depois do lingote de prata, nesta ordem: minério, bloco, lingote de estanho, lingote de bronze.

### Receitas

| Receita | Tipo | Entrada | Resultado |
|---|---|---|---|
| `tin_ingot_from_smelting_tin_ore` | fornalha, 200 ticks, experiência 0,7 | minério de estanho | 1 lingote de estanho |
| `tin_ingot_from_blasting_tin_ore` | alto-forno, 100 ticks, experiência 0,7 | minério de estanho | 1 lingote de estanho |
| `tin_block` | bancada 3 x 3 | 9 lingotes de estanho (`#c:ingots/tin`) | 1 bloco de estanho |
| `tin_ingot_from_tin_block` | bancada, sem forma | 1 bloco de estanho | 9 lingotes de estanho |

Nenhuma receita produz `good-old-times:bronze_ingot`.

### Etiquetas comuns

| Etiqueta | Itens | Blocos |
|---|---|---|
| `c:ingots/tin` | lingote de estanho | |
| `c:ingots/bronze` | lingote de bronze | |
| `c:ingots` | lingotes de prata, estanho e bronze | |
| `c:ores/tin`, `c:ores` | minério de estanho | minério de estanho |
| `c:ores_in_ground/stone` | | minério de estanho |
| `c:storage_blocks/tin`, `c:storage_blocks` | bloco de estanho | bloco de estanho |

Mineração: `minecraft:mineable/pickaxe` tem os dois blocos; `minecraft:needs_stone_tool` só o minério.

## Diferenças em relação à 1.2.5

- O alto-forno e a experiência da fornalha não existiam em 1.2.5; o mod dá ao estanho os mesmos valores que o jogo dá aos minérios de ferro e cobre.
- O minério do RedPower 2, que qualquer picareta quebrava, deixa de existir; vale a regra da picareta de pedra.
- As receitas de bloco aceitam qualquer lingote da etiqueta `c:ingots/tin`, inclusive os de outros mods instalados.
