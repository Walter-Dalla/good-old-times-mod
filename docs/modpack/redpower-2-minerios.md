# RedPower 2: minérios e gemas

Especificação dos minérios, das gemas e dos blocos de gema do módulo World do RedPower 2.0pr5b2, a versão do FTB Retro SSP. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/RedPowerWorld-2.0pr5b2/` (`RedPowerWorld`; em `eloraam/world/`, `BlockCustomOre`, `BlockStorage` e `WorldGenCustomOre`); o texto abaixo descreve o comportamento com palavras próprias.

Código: `com.goodoldtimes.redpower.RedPowerOres`; dados em `RedPowerOresData` (datagen do cliente).

## O que havia no original

Um bloco de minérios com oito variantes (rubi, esmeralda, safira, prata, estanho, cobre, tungstênio e nikolita) e um bloco de gemas com três (rubi, esmeralda e safira).

Três dos oito minérios não são recriados aqui: o estanho é o do núcleo (`materiais.md`, que já soma a passada do RedPower) e o cobre e a esmeralda são os do jogo, sem geração extra (decisão do dono). O bloco de esmeralda também é o do jogo.

## Blocos

| Id | Nome | Dureza | Resistência (1.2.5 → hoje) | Picareta mínima | Deixa cair |
|---|---|---|---|---|---|
| `ruby_ore` | Minério de Rubi | 3 | 5 → 3 | ferro | 1 rubi |
| `sapphire_ore` | Minério de Safira | 3 | 5 → 3 | ferro | 1 safira |
| `silver_ore` | Minério de Prata | 3 | 5 → 3 | pedra | ele mesmo |
| `tungsten_ore` | Minério de Tungstênio | 3 | 5 → 3 | ferro | ele mesmo |
| `nikolite_ore` | Minério de Nikolita | 3 | 5 → 3 | ferro | 4 ou 5 nikolitas |
| `ruby_block` | Bloco de Rubi | 5 | 10 → 6 | ferro | ele mesmo |
| `sapphire_block` | Bloco de Safira | 5 | 10 → 6 | ferro | ele mesmo |

Sem a picareta mínima o bloco quebra e não solta nada. Os minérios têm som de pedra; os blocos de gema, som de metal. A conta da resistência está em `materiais.md`.

**Fortuna.** No rubi e na safira, com Fortuna de nível `n` sorteia-se um número de 0 a `n + 1` e o drop é o maior entre ele e 1: é a mesma regra dos minérios de gema do jogo (`ore_drops`). Na nikolita, somam-se de 0 a `n` unidades, todas com a mesma chance (`uniform_bonus_count`, como a redstone do jogo). Nos outros a Fortuna não muda nada.

**Toque Suave.** Os minérios que soltam gema ou nikolita soltam o próprio bloco.

**Experiência.** Nenhum destes minérios dá experiência ao ser quebrado, como em 1.2.5.

## Itens

`ruby` (Rubi), `sapphire` (Safira) e `nikolite` (Nikolita), itens simples.

Nas abas do criativo: os cinco minérios e os dois blocos na do RedPower 2 World; as duas gemas e a nikolita na do RedPower 2 Core, que é quem as cria no original. A ordem é a das tabelas.

## Receitas

| Receita | Tipo | Entrada | Resultado |
|---|---|---|---|
| `silver_ingot_from_smelting_silver_ore` | fornalha, 200 ticks, experiência 0,7 | minério de prata | 1 lingote de prata |
| `silver_ingot_from_blasting_silver_ore` | alto-forno, 100 ticks, experiência 0,7 | minério de prata | 1 lingote de prata |
| `ruby_block` | bancada 3 x 3 | 9 rubis (`#c:gems/ruby`) | 1 bloco de rubi |
| `ruby_from_ruby_block` | bancada, sem forma | 1 bloco de rubi | 9 rubis |
| `sapphire_block` | bancada 3 x 3 | 9 safiras (`#c:gems/sapphire`) | 1 bloco de safira |
| `sapphire_from_sapphire_block` | bancada, sem forma | 1 bloco de safira | 9 safiras |

O lingote de prata é o do núcleo, o que faz os baús de prata. No triturador do IndustrialCraft 2, o minério de prata dá 2 pós de prata, pela etiqueta `c:ores/silver`. O tungstênio não tem uso em 1.2.5: nem a fornalha nem receita alguma do módulo o aceita.

## Etiquetas

| Etiqueta | Itens | Blocos |
|---|---|---|
| `c:ores` e `c:ores/<ruby, sapphire, silver, tungsten, nikolite>` | o minério | o minério |
| `c:ores_in_ground/stone` | | os cinco minérios |
| `c:gems` e `c:gems/<ruby, sapphire>` | a gema | |
| `c:storage_blocks` e `c:storage_blocks/<ruby, sapphire>` | o bloco de gema | o bloco de gema |

## Geração

### Em 1.2.5

Cada veio começa numa coluna sorteada do chunk e numa altura sorteada, e só troca pedra comum:

| Minério | Veios por chunk | Tamanho do veio | Altura da origem |
|---|---|---|---|
| Rubi | 2 | 7 | 0 a 47 |
| Safira | 2 | 7 | 0 a 47 |
| Prata | 4 | 8 | 0 a 31 |
| Tungstênio | 1 | 4 | 0 a 15 |
| Nikolita | 4 | 10 | 0 a 15 |

A prata podia ser desligada na configuração; no modpack ela está ligada. O gerador de veio é o do RedPower: igual ao do jogo, mas ergue o veio 2 a 4 blocos acima da origem, enquanto o do jogo o baixa de 0 a 2.

### Hoje

Em todo bioma do mundo normal (`#minecraft:is_overworld`), na etapa dos minérios subterrâneos, com o veio do jogo trocando só `#minecraft:stone_ore_replaceables`, sem descarte por exposição ao ar. Cada linha é uma feature e uma placed feature de mesmo id:

| Id | Veios por chunk | Tamanho do veio | Altura da origem |
|---|---|---|---|
| `ore_ruby` | 2 | 7 | uniforme, Y absoluto 4 a 51 |
| `ore_sapphire` | 2 | 7 | uniforme, Y absoluto 4 a 51 |
| `ore_silver` | 4 | 8 | uniforme, Y absoluto 4 a 35 |
| `ore_tungsten` | 1 | 4 | uniforme, Y absoluto 4 a 19 |
| `ore_nikolite` | 4 | 10 | uniforme, Y absoluto 4 a 19 |

A origem sobe 4 para compensar a diferença entre os dois geradores, como na passada do estanho (`materiais.md`). O modificador de bioma `add_redpower_ores` junta as cinco. Ordem dos posicionamentos: contagem, espalhamento no chunk, faixa de altura, filtro de bioma.

## O que não pode ser igual

- A ardósia profunda ocupa o fundo do mundo a partir de mais ou menos Y 8 para baixo e não é trocada por minério, e o subsolo de hoje tem mais cavernas. O tungstênio e a nikolita, que nascem entre Y 4 e 19, são os que mais perdem.
- O fundo do mundo desceu para Y -64. As alturas ficam as absolutas do original, então estes minérios não ficam mais junto da rocha-mãe.
- Em 1.2.5 o sorteio dos veios do RedPower usava só a posição do chunk, sem a semente do mundo: o mesmo chunk tentava os mesmos veios em todos os mundos. Aqui vale o sorteio do jogo, que muda com a semente.
- O alto-forno não existia em 1.2.5; os tempos e a experiência da prata são os do estanho do núcleo.
