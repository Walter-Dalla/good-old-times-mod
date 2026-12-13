# IndustrialCraft 2: plantações

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.ic2.crop`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `CropCard` é uma espécie, `CropSpecies` a lista delas, `CropState` o que uma estaca guarda, `CropSite` o mundo em volta da estaca (o bloco implementa), `CropRule` a regra comum e `CrossingRule` o cruzamento. Os itens são nomeados pelo id (`minecraft:wheat`, `good-old-times:hops`).

## Espécies

A tabela é o vocabulário da área. Os ids seguem a ordem de registro do 1.95b (0 a 19); espécies novas entram depois, com o próximo id livre. Um id desconhecido é tratado como a erva daninha, como no original.

Os cinco números de cada espécie são, nesta ordem, **química, comida, defesa, cor e erva**. Eles não mudam o crescimento: servem ao cruzamento (§ Cruzamento) e ao analisador de plantas. O **tempo de crescimento** é o número de pontos de crescimento para passar de um tamanho ao seguinte; o padrão é nível × 200. A **chance de colheita** padrão é 0,95 por nível (§ Colheita e sementes).

| Id | Espécie | Nível | Números | Atributos | Maior tamanho | Para crescer | Tempo por tamanho | Dá | Depois da colheita |
|---|---|---|---|---|---|---|---|---|---|
| 0 | Weed (erva daninha) | 0 | 0 0 1 0 5 | Weed, Bad | 3 | nada | 300 | nada (não se colhe) | — |
| 1 | Wheat (trigo) | 1 | 0 4 0 0 2 | Yellow, Food, Wheat | 7 | luz 9 ou mais | 200 | 1 `minecraft:wheat` no tamanho 7 | 2 |
| 2 | Pumpkin (abóbora) | 1 | 0 1 0 3 1 | Orange, Decoration, Stem | 4 | nada | 200; 600 do 3 para o 4 | 1 `minecraft:pumpkin` no tamanho 4 | 3 |
| 3 | Melon (melancia) | 2 | 0 4 0 2 0 | Green, Food, Stem | 4 | nada | 250; 700 do 3 para o 4 | no tamanho 4: 1 em 3 um `minecraft:melon`, senão 2 a 5 `minecraft:melon_slice` | 3 |
| 4 | Dandelion (dente-de-leão) | 2 | 1 1 0 5 1 | Yellow, Flower | 4 | luz 12 ou mais | 400; 600 do 3 para o 4 | 1 `minecraft:yellow_dye` no tamanho 4 | 3 |
| 5 | Rose (rosa) | 2 | 1 1 0 5 1 | Red, Flower, Rose | 4 | luz 12 ou mais | 400; 600 do 3 para o 4 | 1 `minecraft:red_dye` no tamanho 4 | 3 |
| 6 | Blackthorn (abrunheiro) | 2 | 1 1 0 5 1 | Black, Flower, Rose | 4 | luz 12 ou mais | 400; 600 do 3 para o 4 | 1 `minecraft:ink_sac` (o corante preto do 1.2.5) no tamanho 4 | 3 |
| 7 | Tulip (tulipa) | 2 | 1 1 0 5 1 | Purple, Flower, Tulip | 4 | luz 12 ou mais | 400; 600 do 3 para o 4 | 1 `minecraft:purple_dye` no tamanho 4 | 3 |
| 8 | Cyazint | 2 | 1 1 0 5 1 | Blue, Flower | 4 | luz 12 ou mais | 400; 600 do 3 para o 4 | 1 `minecraft:cyan_dye` no tamanho 4 | 3 |
| 9 | Venomilia | 3 | 3 1 3 3 3 | Purple, Flower, Tulip, Poison | 5 | luz 12 ou mais, até o tamanho 4 | 400; 600 a partir do 3 | tamanho 4: 1 `minecraft:purple_dye`; tamanho 5: 1 `good-old-times:grin_powder` | 3 |
| 10 | Reed (cana) | 2 | 0 0 1 0 2 | Reed | 3 | nada | 200 | tamanho − 1 `minecraft:sugar_cane`, a partir do tamanho 2 | 1 |
| 11 | Stickreed | 4 | 2 0 1 0 1 | Reed, Resin | 4 | nada | 100 | tamanhos 2 e 3: tamanho − 1 `minecraft:sugar_cane`; tamanho 4: 1 `good-old-times:sticky_resin` | do tamanho 4: 1, 2 ou 3 sorteado; dos outros: 1 |
| 12 | Cocoa (cacau) | 3 | 1 3 0 4 0 | Brown, Food, Stem | 4 | nutrientes 3 ou mais | 400; 900 do 3 para o 4 | 1 `minecraft:cocoa_beans` no tamanho 4 | 3 |
| 13 | Ferru | 6 | 2 0 0 1 0 | Gray, Leaves, Metal | 4 | do 3 para o 4: `minecraft:iron_ore` de 1 a 3 blocos abaixo | 800; 2000 do 3 para o 4 | 1 `good-old-times:small_iron_dust` no tamanho 4 (chance de colheita pela metade) | 2 |
| 14 | Aurelia | 8 | 2 0 0 2 0 | Gold, Leaves, Metal | 4 | do 3 para o 4: `minecraft:gold_ore` de 1 a 3 blocos abaixo | 1000; 2200 do 3 para o 4 | 1 `minecraft:gold_nugget` no tamanho 4 | 2 |
| 15 | Redwheat (trigo vermelho) | 6 | 3 0 0 2 0 | Red, Redstone, Wheat | 7 | luz de 5 a 10 | 600 | no tamanho 7: 1 `minecraft:redstone` se a estaca recebe sinal de redstone; senão, meio a meio, `minecraft:redstone` ou `minecraft:wheat` (chance de colheita fixa 0,5) | 2 |
| 16 | Nether Wart (fungo do Nether) | 5 | 4 2 0 2 1 | Red, Nether, Ingredient, Soulsand | 3 | nada | 1000 | 1 `minecraft:nether_wart` no tamanho 3 (chance de colheita fixa 2,0) | 1 |
| 17 | Terra Wart | 5 | 2 4 0 3 0 | Blue, Aether, Consumable, Snow | 3 | nada | 1000 | 1 `good-old-times:terra_wart` no tamanho 3 (chance de colheita fixa 0,8) | 1 |
| 18 | Coffee (café) | 7 | 1 4 1 2 0 | Leaves, Ingrident, Beans | 5 | luz 9 ou mais | 1400; 700 do 3 para o 4; 2100 do 4 para o 5 | tamanho 4: colhe sem dar nada; tamanho 5: 1 `good-old-times:coffee_beans` | 3 |
| 19 | Hops (lúpulo) | 5 | 2 2 0 1 1 | Green, Ingredient, Wheat | 7 | luz 9 ou mais | 600 | 1 `good-old-times:hops` no tamanho 7 | 3 |

O atributo "Ingrident" do café está escrito assim no original e fica assim: os atributos se comparam por texto no cruzamento, então ele não casa com o "Ingredient" do fungo do Nether nem do lúpulo.

Quem a espécie diz ter descoberto (aparece no analisador): Notch para trigo, abóbora, dente-de-leão, rosa, cana, cacau e fungo do Nether; Chao para a melancia; raGan para a venomilia; raa1337 para a stickreed e o trigo vermelho; Snoochy para o café; Alblaka para as demais.

### Comportamentos próprios

- **Trigo, abóbora, melancia.** A semente que sai ao colher a planta (§ Colheita e sementes) é a do jogo, e não um saco de sementes, quando crescimento, ganho e resistência são todos 1 ou menos: 1 `minecraft:wheat_seeds`; 1 a 3 `minecraft:pumpkin_seeds`; 1 ou 2 `minecraft:melon_seeds`.
- **Peso do ambiente.** O padrão soma umidade, nutrientes e ar (§ Crescimento). Abóbora e melancia pesam umidade × 1,1, nutrientes × 0,9 e ar × 1; cana e stickreed, umidade × 1,2, nutrientes × 1 e ar × 0,8; cacau, umidade × 0,8, nutrientes × 1,3 e ar × 0,9; café, umidade × 0,4, nutrientes × 1,4 e ar × 1,2. O resultado é cortado para inteiro.
- **Venomilia.** No 1.95b ela cresce até o tamanho 4 e para: a condição de crescimento aceita "menor que 4 com luz 12 ou mais" ou "exatamente 5", e do 4 nada a leva ao 5. O estágio 5 existe (o pó de sorriso, o veneno, a erva daninha), mas o crescimento não chega nele; mantemos assim. No tamanho 5, um ser vivo que passa por ela ganha veneno (nível I) por 5 a 14 segundos e ela volta ao tamanho 4; um jogador agachado escapa em 49 de 50 vezes. Clicar nela com o botão direito ou o esquerdo sem estar agachado conta como passar por ela. Só é erva daninha no tamanho 5 com crescimento 8 ou mais.
- **Cana, stickreed, erva daninha.** Ninguém as pisoteia (§ Colheita e sementes, pisoteio).
- **Erva daninha.** O clique esquerdo só a arranca: a estaca fica vazia e não sai semente.
- **Trigo vermelho.** No tamanho 7 emite sinal de redstone e luz 7.
- **Fungo do Nether e Terra Wart.** Cada um tem seu bloco: areia das almas (`minecraft:soul_sand`) para o fungo, bloco de neve (`minecraft:snow_block`) para a Terra Wart, de 1 a 3 blocos abaixo da estaca. Sobre o seu bloco, a cada tique de plantação a planta ganha, antes do crescimento normal, metade de um crescimento a mais (a taxa é sorteada à parte; ver § Crescimento). Sobre o bloco do outro, 1 tique em 300 ela vira o outro.
- **Ferru e Aurelia.** Só o minério comum conta (`minecraft:iron_ore`, `minecraft:gold_ore`), como o único que existia no 1.2.5.

"De 1 a 3 blocos abaixo" se lê de cima para baixo e para no primeiro ar: o bloco precisa estar no máximo 3 abaixo, sem ar entre ele e a estaca.

### Sementes de base

Itens do jogo que, usados numa estaca vazia, plantam uma espécie (o bloco aplica):

| Item | Espécie | Tamanho | Crescimento, ganho, resistência | Itens gastos |
|---|---|---|---|---|
| sementes de trigo | Wheat | 1 | 1, 1, 1 | 1 |
| sementes de abóbora | Pumpkin | 1 | 1, 1, 1 | 1 |
| sementes de melancia | Melon | 1 | 1, 1, 1 | 1 |
| fungo do Nether | Nether Wart | 1 | 1, 1, 1 | 1 |
| Terra Wart | Terra Wart | 1 | 1, 1, 1 | 1 |
| grãos de café | Coffee | 1 | 1, 1, 1 | 1 |
| cana-de-açúcar | Reed | 1 | 3, 0, 2 | 1 |
| grãos de cacau | Cocoa | 1 | 0, 0, 0 | 1 |
| rosa | Rose | 4 | 1, 1, 1 | 4 |
| dente-de-leão | Dandelion | 4 | 1, 1, 1 | 4 |
