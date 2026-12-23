# Materiais compartilhados: estanho e bronze

Fonte: **IndustrialCraft 2 1.95b** e **RedPower 2 (World) 2.0pr5b2**, do modpack FTB Retro SSP (Minecraft 1.2.5), lidos como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/` e `.reference/ftb-retro/decompiled-named/RedPowerWorld-2.0pr5b2/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.core` (`CoreBlocks`, `CoreItems`, `CoreTags`); dados em `CoreData` (datagen do cliente). Vários mods recriados usam estes metais, por isso eles moram no núcleo e não em um mod.

## O que havia no modpack

- **Dois minérios de estanho no mundo.** O IndustrialCraft 2 tinha o seu (dureza 3, resistência a explosão 5, picareta de pedra ou melhor para quebrar) e o RedPower 2 tinha outro, uma variante do seu bloco de minérios (mesma dureza e resistência, qualquer picareta). Os dois soltavam o próprio bloco ao serem quebrados e os dois viravam lingote de estanho na fornalha. O Forestry registrava um terceiro, que o modpack não gerava (ver [Quem registrava cada material](#quem-registrava-cada-material)).
- **Lingote e bloco de estanho.** No IndustrialCraft 2, nove lingotes formavam um bloco de estanho (dureza 4, som de metal) e o bloco voltava a nove lingotes na bancada.
- **Bronze.** O lingote de bronze só saía do IndustrialCraft 2, fundindo o pó de bronze, que se fazia na bancada misturando pó de cobre e pó de estanho. O Forestry também tinha uma receita de bronze, desligada na configuração do modpack.

## Quem registrava cada material

Cada material compartilhado aparece na aba criativa de todo mod do modpack que tinha o seu (regra do dono, 2026-12-13). Quem preenche as abas é `CoreCreativeTab.register()`, antes dos itens de qualquer mod, e por isso os metais vêm primeiro em cada uma.

| Material | Mods do modpack que o registravam | Abas criativas aqui |
|---|---|---|
| Minério de estanho (`good-old-times:tin_ore`) | IndustrialCraft 2, Forestry, RedPower 2 (World) | IndustrialCraft 2, Forestry, RedPower 2 World |
| Lingote de estanho (`good-old-times:tin_ingot`) | IndustrialCraft 2, Forestry, RedPower 2 (Core) | IndustrialCraft 2, Forestry, RedPower 2 Core |
| Bloco de estanho (`good-old-times:tin_block`) | IndustrialCraft 2 | IndustrialCraft 2 |
| Lingote de bronze (`good-old-times:bronze_ingot`) | IndustrialCraft 2, Forestry | IndustrialCraft 2, Forestry |
| Lingote de prata (`good-old-times:silver_ingot`) | RedPower 2 (Core) | RedPower 2 Core |

O Forestry tinha dois minérios de estanho. O antigo, um bloco só dele para mundos de versões anteriores, está desligado na configuração do modpack (`world.register.tinBlock=false`). O outro é uma variante do bloco de recursos, ao lado da apatita e do cobre: era registrado sempre e aparecia no modo criativo, e só a sua geração no mundo estava desligada (`world.generate.tin=false`). É por ele que o minério está na aba do Forestry.

## O que este mod faz

Decisões do dono do projeto (2026-12-11):

1. Um único minério de estanho para o mod inteiro, no lugar dos dois do modpack; a geração soma as duas passadas originais (ver [Geração](#geração)).
2. O bronze é só o lingote, sem receita e sem bloco: ele passa a ser obtido quando uma execução futura trouxer as máquinas e os pós.
3. O minério de estanho exige picareta de pedra (a regra do IndustrialCraft 2) e é gerado nas alturas absolutas originais, só substituindo pedra comum, sem variante de ardósia profunda.

Nenhum minério solta metal bruto: os dois blocos soltam a si mesmos, como em 1.2.5.

| Id | Tipo | Propriedades |
|---|---|---|
| `good-old-times:tin_ore` | bloco + item | cor de mapa de pedra, dureza 3, resistência 3, picareta de pedra ou melhor, solta a si mesmo |
| `good-old-times:tin_block` | bloco + item | cor de mapa de metal, dureza 4, resistência 4, som de metal, qualquer picareta, solta a si mesmo |
| `good-old-times:tin_ingot` | item | simples |
| `good-old-times:bronze_ingot` | item | simples, fundido do pó de bronze (ver [Receitas](#receitas)) |

Resistência a explosão: a 1.2.5 guardava o valor configurado multiplicado por 3 e o lia dividido por 5; os blocos de hoje guardam o valor efetivo. O 5 do minério vira 3 na escala atual, o mesmo do minério de ferro do jogo (conferido nos jars da 26.4 e no gametest `CoreGameTests.tinOreResistsLikeIronOre`). O bloco de estanho não definia resistência, então ela seguia a dureza (dureza x 5 na escala antiga), o que dá 4 hoje.

Cada um aparece na aba criativa de cada mod que o registrava, antes dos itens do próprio mod: ver [Quem registrava cada material](#quem-registrava-cada-material).

### Receitas

| Receita | Tipo | Entrada | Resultado |
|---|---|---|---|
| `tin_ingot_from_smelting_tin_ore` | fornalha, 200 ticks, experiência 0,7 | minério de estanho | 1 lingote de estanho |
| `tin_ingot_from_blasting_tin_ore` | alto-forno, 100 ticks, experiência 0,7 | minério de estanho | 1 lingote de estanho |
| `tin_block` | bancada 3 x 3 | 9 lingotes de estanho (`#c:ingots/tin`) | 1 bloco de estanho |
| `tin_ingot_from_tin_block` | bancada, sem forma | 1 bloco de estanho | 9 lingotes de estanho |

O lingote de bronze (`good-old-times:bronze_ingot`) sai só da fornalha e do alto-forno, a partir do pó de bronze do IndustrialCraft 2 (receitas `bronze_ingot_from_smelting_bronze_dust` e `bronze_ingot_from_blasting_bronze_dust`, em `industrialcraft-2-materiais.md`).

### Prata

O lingote de prata (`good-old-times:silver_ingot`) também mora no núcleo. Ele sai da fornalha e do alto-forno a partir do minério de prata do RedPower 2 (`good-old-times:silver_ore`); o minério, as receitas e a geração estão em `redpower-2-minerios.md`.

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

## Geração

### As duas passadas de 1.2.5

- **IndustrialCraft 2.** Em cada chunk, sorteava um número de veios por uma normal de média 25 e desvio 5, arredondado (os dois números saem do nível do mar, 63, e valem para o mundo normal). Cada veio começava numa altura aleatória abaixo de 40, numa coluna aleatória do chunk, e tinha tamanho 6, o gerador de minério do próprio jogo.
- **RedPower 2.** Em cada chunk, 10 veios de tamanho 8, cada um começando numa altura aleatória abaixo de 48. O RedPower usava um gerador de veio próprio, igual ao do jogo exceto pela altura: ele erguia o veio 2 a 4 blocos acima da origem, enquanto o do jogo o baixa 0 a 2.
- Os dois só trocavam pedra comum.

### O que este mod gera

Em todo bioma do mundo normal (`#minecraft:is_overworld`), na etapa dos minérios subterrâneos, trocando só blocos de `minecraft:stone_ore_replaceables` por minério de estanho, sem descarte por exposição ao ar (`discard_chance_on_air_exposure` 0):

| Feature e placed feature | Veios por chunk | Tamanho do veio | Altura da origem | Passada original |
|---|---|---|---|---|
| `good-old-times:ore_tin` | normal limitada: média 25,5, desvio 5, de 0 a 256 | 6 | uniforme, Y absoluto 0 a 39 | IndustrialCraft 2 |
| `good-old-times:ore_tin_large` | 10 | 8 | uniforme, Y absoluto 4 a 51 | RedPower 2 |

O modificador de bioma `good-old-times:add_tin_ore` junta as duas. Ordem dos posicionamentos de cada uma: contagem, espalhamento no chunk, faixa de altura, filtro de bioma.

- **Por que 25,5:** o original arredondava a amostra da normal; o provedor do jogo a trunca. Média 25,5 truncada dá a mesma distribuição que média 25 arredondada.
- **Por que 4 a 51:** o veio do RedPower subia 2 a 4 blocos e o do jogo desce 0 a 2; a origem 0 de lá corresponde à origem 4 daqui, e a 47 à 51.

### O que não pode ser igual

- O subsolo de hoje tem muito mais cavernas, e a ardósia profunda ocupa o fundo do mundo a partir de mais ou menos Y 8 para baixo. O estanho não substitui ardósia (decisão do dono), então perto do fundo da faixa sai menos estanho por chunk do que em 1.2.5.
- Medido para registro, em pedra maciça: média de blocos por veio 4,4 (tamanho 6) e 5,8 (tamanho 8) no algoritmo de 1.2.5, contra cerca de 4,0 e 5,8 hoje.
- A quantidade de estanho no mundo e as texturas precisam da conferência visual do dono, em jogo.

## Diferenças em relação à 1.2.5

- O alto-forno e a experiência da fornalha não existiam em 1.2.5; o mod dá ao estanho os mesmos valores que o jogo dá aos minérios de ferro e cobre.
- O minério do RedPower 2, que qualquer picareta quebrava, deixa de existir; vale a regra da picareta de pedra.
- As receitas de bloco aceitam qualquer lingote da etiqueta `c:ingots/tin`, inclusive os de outros mods instalados.
