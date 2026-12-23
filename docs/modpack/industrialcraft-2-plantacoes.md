# IndustrialCraft 2: plantações

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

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
| cenoura | Carrot | 1 | 1, 1, 1 | 1 |
| batata | Potato | 1 | 1, 1, 1 | 1 |
| sementes de beterraba | Beetroot | 1 | 1, 1, 1 | 1 |
| bagas doces | Sweet Berry | 1 | 1, 1, 1 | 1 |
| bagas brilhantes | Glow Berry | 1 | 1, 1, 1 | 1 |
| bambu | Bamboo | 1 | 1, 1, 1 | 1 |
| sementes de flor-tocha | Torchflower | 1 | 1, 1, 1 | 1 |
| vagem de planta-jarro | Pitcher Plant | 1 | 1, 1, 1 | 1 |

As oito últimas linhas são das espécies modernas (§ Espécies modernas). Na colheita e ao arrancar, elas dão sacos de sementes, nunca o item do jogo: a volta para a semente do jogo é só do trigo, da abóbora e da melancia.

## Espécies modernas (invenção aprovada pelo dono, 2026-12-12)

Plantas do jogo atual que o 1.95b não conhecia entram como espécies novas, com os ids 20 a 27, logo depois das 20 originais (os ids das originais não mudam; uma estaca salva antes continua com a mesma planta). Os números não vêm de nenhum original: são uma invenção no estilo das espécies do 1.95b, aprovada pelo dono, e esta tabela é a decisão. O cacau, que o dono também citou, já é a espécie 12 do 1.95b. O código está em `ModernCropSpecies`; o registro faz parte da preparação estática de `CropSpecies`, para que as oito já estejam na lista quando o bloco monta a propriedade da espécie. Quem a espécie diz ter descoberto: Mojang.

Tempo por tamanho = nível × 200, salvo onde dito. "Luz 9" é a do trigo.

| Id | Espécie | Nível | Números | Atributos | Maior tamanho | Para crescer | Tempo por tamanho | Dá | Depois da colheita |
|---|---|---|---|---|---|---|---|---|---|
| 20 | Carrot (cenoura) | 2 | 0 4 0 0 2 | Orange, Food, Carrot | 3 | luz 9 ou mais | 400 | 1 `minecraft:carrot` no tamanho 3 | 1 |
| 21 | Potato (batata) | 2 | 0 4 0 0 2 | Yellow, Food, Potato | 4 | luz 9 ou mais | 400 | 1 `minecraft:potato` no tamanho 4; 1 vez em 50, 1 `minecraft:poisonous_potato` no lugar | 1 |
| 22 | Beetroot (beterraba) | 1 | 0 4 0 1 2 | Red, Food, Beetroot | 4 | luz 9 ou mais | 200 | 1 `minecraft:beetroot` no tamanho 4 | 1 |
| 23 | Sweet Berry (baga doce) | 3 | 0 3 3 2 0 | Red, Food, Berry, Thorn | 4 | luz 9 ou mais | 600 | a partir do tamanho 3: 1 `minecraft:sweet_berries` (2 no tamanho 4) | 2 |
| 24 | Glow Berry (baga brilhante) | 4 | 1 3 0 3 0 | Yellow, Food, Berry, Light | 3 | nada (cresce no escuro) | 800 | 1 `minecraft:glow_berries` no tamanho 3 | 2 |
| 25 | Bamboo (bambu) | 2 | 0 0 2 0 3 | Green, Reed, Stem | 3 | nada | 200 | tamanho − 1 `minecraft:bamboo`, a partir do tamanho 2 | 1 |
| 26 | Torchflower (flor-tocha) | 5 | 0 0 0 5 1 | Orange, Flower, Light, Ancient | 3 | luz 9 ou mais | 1000 | 1 `minecraft:torchflower` no tamanho 3 | 1 |
| 27 | Pitcher Plant (planta-jarro) | 6 | 1 0 1 4 0 | Cyan, Flower, Stem, Ancient | 5 | luz 9 ou mais | 1200 | 1 `minecraft:pitcher_plant` no tamanho 5 | 2 |

Comportamentos próprios:

- **Baga doce.** A partir do tamanho 2 ela age como o arbusto de bagas doces do jogo: um ser vivo dentro dela fica mais lento e leva 1 de dano, o dano do arbusto, só se andou para o lado desde o último tique (pelo menos 0,003 bloco num dos eixos); parado, não se fere. Raposas e abelhas passam livres, sem lentidão e sem dano. Ninguém a pisoteia. É planta nova, sem original para imitar: não há baga na 1.95b (decisão do dono, D25, 2026-12-22).
- **Baga brilhante.** Cresce com qualquer luz e, no tamanho 3, emite luz 14.
- **Bambu.** O padrão da cana: 200 pontos por tamanho, sem luz, colhe a partir do tamanho 2.

Por que esses números:

- **Níveis** seguem o quanto a planta é difícil de conseguir no jogo de hoje: beterraba 1, como trigo e abóbora; cenoura, batata e bambu 2, como melancia e cana; as bagas 3 e 4, como cacau e venomilia; as duas flores antigas (achadas pelo farejador), 5 e 6, ao lado do fungo do Nether e do trigo vermelho.
- **Números:** as plantas de comida copiam os do trigo (a baga brilhante um pouco de química e cor, a baga doce defesa pelos espinhos), as flores os de flor, pesados em cor, e o bambu os da cana.
- **Atributos** em comum (Food, Flower, Reed, Stem, Light, Berry) as fazem cruzar com os parentes originais: cenoura e batata com o trigo, bambu com a cana, as flores com as flores.

Elas entram no cruzamento como qualquer espécie registrada (§ Cruzamento), então as chances entre as originais mudam: com pais trigo e lúpulo numa estaca dupla em luz plena, o peso total vai de 1213 (as 20 originais) para 1349, e as oito somam 136.

## Crescimento

### O que a estaca guarda

Espécie (−1 = estaca sem planta), tamanho, os três **atributos de cultivo** crescimento, ganho e resistência (de 0 a 31 cada), nível de análise, pontos de crescimento, reservas de nutrientes, de água e de herbicida (weed-ex), se a estaca é dupla, e 16 números livres para a espécie. Esvaziar a estaca tira a planta, o tamanho, os atributos, o nível de análise, os números livres, as leituras do ambiente e a estaca dupla; os pontos de crescimento e as três reservas ficam.

### O tique de plantação

A estaca tem um **tique de plantação** a cada 256 tiques de jogo; cada estaca começa num ponto sorteado da contagem, para não andarem todas juntas.

### Leituras do ambiente

Três números, guardados até a próxima leitura. Cada tique de plantação relê um deles, em rodízio de quatro tiques: umidade, nenhum, ar, nutrientes. Uma leitura pedida quando ainda não há valor (planta recém-posta) é feita na hora.

- **Umidade:** +2 em rio ou pântano; +1 em floresta ou selva; −1 em deserto; +2 com a terra arada de baixo no máximo da molhagem (7); +2 com 5 ou mais de água guardada; mais a água guardada dividida por 25, arredondada para cima.
- **Nutrientes:** +2 em pântano, cogumelo ou selva; +1 em floresta; +1 por bloco de terra (`minecraft:dirt`) seguido logo abaixo da terra arada (2, 3 e 4 blocos abaixo da estaca, parando no primeiro que não é terra); mais os nutrientes guardados divididos por 20, arredondados para cima.
- **Ar:** a altura acima de 64, um ponto a cada 15 blocos, de 0 a 4; mais a metade (para baixo) de uma conta de espaço aberto; +2 se o bloco de cima da estaca vê o céu. A conta de espaço aberto começa em 9 e perde 1 por bloco sólido ou estaca de plantação, mas olha só quatro lugares na altura da estaca: ela mesma, oeste, norte e noroeste. Como a própria estaca sempre conta, a conta fica entre 5 e 8 e soma 2 a 4. É uma falha do original (o laço devia olhar os 9 lugares em volta); mantemos.

No jogo moderno os biomas não são classes: o bloco diz quais desses seis tipos (rio, pântano, floresta, selva, deserto, cogumelo) o bioma tem, e um bioma pode ter mais de um.

### Cada tique

Uma planta na estaca, a cada tique de plantação, nesta ordem:

1. A regra própria da espécie, se houver (as duas verrugas, § Espécies).
2. Se a espécie pode crescer agora (tabela, "Para crescer", e o tamanho abaixo do maior), soma a **taxa de crescimento** aos pontos. Quando os pontos chegam ao tempo de crescimento do tamanho atual, o tamanho sobe 1 e os pontos voltam a 0.
3. A reserva de nutrientes e a de água perdem 1 cada (sem passar de 0).
4. A erva daninha se espalha, se for o caso (§ Ervas daninhas).

### Taxa de crescimento

- Base: 3 + um sorteio de 0 a 6 + o crescimento.
- **Precisa:** (nível − 1) × 4 + crescimento + ganho + resistência (no mínimo 0).
- **Tem:** o peso que a espécie dá às três leituras (§ Espécies, comportamentos próprios; o padrão é a soma) × 5.
- Com tem ≥ precisa, a base é multiplicada por (100 + tem − precisa) / 100.
- Com tem < precisa, a falta vale (precisa − tem) × 4. Acima de 100, a planta morre (a estaca esvazia e o tique dá 0) se um sorteio de 0 a 31 sai maior que a resistência. Senão, a base é multiplicada por (100 − falta) / 100, nunca abaixo de 0.

Todas as contas são inteiras, cortando para baixo.

## Colheita e sementes

### Colher (clique direito)

Só uma planta madura (tabela, coluna "Dá") se colhe. A **chance de colheita** é a da espécie (0,95 por nível, salvo as exceções da tabela) multiplicada por 1,03 para cada ponto de ganho. Dela se tira um número sorteado entre 0 e 1; enquanto o resto fica acima de 0, sai mais um item e se tira outro sorteio. Assim, uma chance de 0,8 dá quase sempre 0 ou 1 item; uma de 2,0 (fungo do Nether) dá em média 2.

Cada item que sai ganha mais 1 unidade com chance (ganho + 1) em 100. Depois, a planta volta ao seu tamanho depois da colheita. A colheita conta como feita mesmo quando não sai nada (o café no tamanho 4, por exemplo).

### Arrancar (clique esquerdo)

Arrancar colhe primeiro, se a planta está madura, e depois sorteia as sementes; no fim a estaca fica vazia (só a planta sai: os pontos de crescimento e as reservas ficam).

- **Chance de semente da espécie:** 0 no tamanho 1; senão 0,5, pela metade no tamanho 2, multiplicada por 0,8 por nível. Ela é lida já com o tamanho de depois da colheita.
- **Primeira chance:** a da espécie × 1,1 por ponto de resistência.
- **Se houve colheita:** uma semente com chance (primeira + 1) × 0,8; outra com chance (a da espécie + crescimento / 100), × 0,8 quando quem arranca é uma máquina, × 0,95 por ponto de ganho acima de 23.
- **Se não houve colheita:** uma semente com chance primeira × 1,5.

Cada semente é um **saco de sementes** (`good-old-times:crop_seed`) com a espécie, o crescimento, o ganho, a resistência e o nível de análise da planta; trigo, abóbora e melancia de atributos de base dão a semente do jogo (§ Espécies, comportamentos próprios). A erva daninha não se arranca assim: o clique esquerdo só a tira (§ Espécies).

### Pisoteio

Um ser vivo que cai sobre a planta ou corre por ela pode pisoteá-la: 1 vez em 100, e só se um sorteio de 0 a 39 sai maior que a resistência. A planta se perde (a estaca fica vazia) e a terra arada de baixo vira terra. Cana, stickreed e erva daninha nunca são pisoteadas; a venomilia, antes, envenena (§ Espécies).

## Cuidados

Itens usados na estaca, com ou sem planta. "Por máquina" é o cultivador automático (crop-matron).

| Cuidado | Efeito |
|---|---|
| Fertilizante (ou farinha de osso) | só com menos de 100 nutrientes guardados: +100 à mão, +90 por máquina |
| Célula de hidratação | à mão, enche a água até 200; por máquina, até 180 e só com menos de 180; nunca mais do que a célula ainda tem, e a célula se gasta no que entregou |
| Herbicida (weed-ex) | +50 guardados, só abaixo de 100 à mão ou abaixo de 150 por máquina (ver abaixo) |
| Balde de água ou célula de água | a água guardada sobe para 10, se estava abaixo disso |
| Sementes de trigo | +25 nutrientes, se havia 50 ou menos |

**O herbicida faz mal à planta.** Com uma planta (que não seja a erva daninha) e 75 ou mais guardados depois de aplicar, 1 vez em 5 à mão (1 em 3 por máquina) um sorteio de 0 a 4 tira 1 ponto: com 0, do crescimento, do ganho e da resistência; com 1, do ganho e da resistência; de 2 a 4, só da resistência (nenhum abaixo de 0). A sequência em cascata é a do original. À mão o sorteio de 1 em 3 também é feito, mas quem decide é o de 1 em 5.

## Cruzamento

Só numa **estaca dupla vazia** (sem planta), e só em 1 tique de plantação em 3. Os quatro vizinhos (oeste, leste, norte, sul, nesta ordem) são consultados:

- **Quem entra como pai:** uma estaca vizinha com planta que não seja a erva daninha, de uma espécie que poderia crescer na estaca dupla (a condição da tabela, lida com a estaca dupla, vazia, de tamanho 0) e grande o bastante para cruzar (tamanho 3 ou mais). Ela entra se um sorteio de 0 a 19 não passa da sua **chance de cruzar**: 4, +1 com crescimento 16 ou mais, +1 com crescimento 30 ou mais, e, com resistência 28 ou mais, mais 27 − resistência (ou seja, uma planta muito resistente cruza menos).
- **Menos de 2 pais:** nada acontece; a estaca segue dupla e vazia, e o tique segue como o de uma estaca vazia (§ Ervas daninhas).

### Qual espécie nasce

Para cada espécie registrada (menos a erva daninha) que poderia crescer na estaca dupla, soma-se o **peso** dela para cada pai; a espécie nova é sorteada na proporção dos pesos. O peso da espécie A para um pai da espécie B:

- **A mesma espécie:** 500.
- Senão, para cada um dos cinco números (química, comida, defesa, cor, erva), pela diferença entre A e B:

| Diferença | Soma |
|---|---|
| 0 | +3 |
| 1 | +1 |
| 2 | 0 |
| 3 ou mais | +2 |

  A tabela é a do original como ele roda: os casos da comparação caem um no outro, de modo que diferença 0 soma 3 (e não 2) e diferença grande soma 2 (e não tira 1). Mantemos.
- +5 por atributo em comum, sem diferenciar maiúsculas.
- Pai de nível 2 ou mais abaixo de A (nível de B menor que o de A − 1): −2 por nível de diferença.
- Pai mais de 3 níveis acima de A: − a diferença de níveis.
- Nunca abaixo de 0.

A conta passa por **todas as espécies registradas**, inclusive as que entrarem depois das 20 do 1.95b: cada espécie nova que pode crescer ali soma seu peso e muda as chances das antigas. É o caso das oito espécies modernas (§ Espécies modernas).

### A planta nova

Tamanho 1; a estaca volta a ser simples. Crescimento, ganho e resistência são, cada um, a média dos pais (inteira, cortando para baixo) mais um sorteio de −n a +n, n = número de pais, mantidos entre 0 e 31. O nível de análise fica 0. No mesmo tique, a planta nova já segue o tique normal (crescimento, reservas, erva daninha).

## Ervas daninhas

### Na estaca vazia

Uma estaca sem planta (simples, ou dupla cujo cruzamento não saiu neste tique), a cada tique de plantação, nesta ordem:

1. Sorteia de 0 a 99. Se não sai 0, pula para o passo 3.
2. Saiu 0: se há herbicida guardado, gasta 5 (a reserva pode ficar abaixo de 0) e segue para o passo 3. Sem herbicida, nasce uma **erva daninha** de tamanho 1 (a estaca é esvaziada antes, então uma estaca dupla volta a ser simples), e o tique continua como o de uma planta (§ Crescimento).
3. Com herbicida guardado (acima de 0), 1 vez em 10 a reserva perde mais 1. O tique acaba aqui.

As reservas de nutrientes e de água de uma estaca vazia não diminuem.

### Quem é erva daninha

A erva daninha (espécie 0) a partir do tamanho 2, e qualquer planta com crescimento 24 ou mais a partir do tamanho 2. A venomilia é exceção: só no tamanho 5 e com crescimento 8 ou mais (§ Espécies).

### Espalhar

No fim de cada tique, uma planta que é erva daninha tenta se espalhar quando um sorteio de 0 a 49, menos o seu crescimento, dá 2 ou menos. O lado é um sorteio de 0 a 3 cujos casos caem um no outro no original: 1 cai a oeste, 3 cai ao norte, e 0 e 2 caem na própria erva, onde nada acontece. Na prática, a erva só se espalha para oeste e para norte, e só em metade das tentativas. É uma falha do 1.95b; mantemos.

No lugar sorteado:

- **Uma estaca de plantação** é tomada quando está vazia, ou quando tem uma planta que não é erva daninha, um sorteio de 0 a 31 sai maior ou igual à resistência dela e ela não tem herbicida guardado (se tiver, gasta 5 e escapa). A estaca é esvaziada e recebe uma erva daninha de tamanho 1 com o maior dos dois crescimentos, +1 em metade das vezes enquanto estiver abaixo de 31.
- **Um bloco de ar** sobre terra, grama ou terra arada: o bloco de baixo vira grama e nasce grama alta em cima.
- Qualquer outra coisa: nada.

## O bloco

A **estaca de plantação** (`good-old-times:crop`, bloco e item, "Crop") é o bloco onde tudo acima acontece; a planta e as reservas ficam na entidade de bloco `good-old-times:crop`.

- Só fica em pé sobre terra arada. Se o bloco de baixo deixa de ser terra arada (pisoteio, enxada, qualquer troca), a estaca quebra e solta uma estaca.
- Nada colide com ela: quem anda passa por dentro. Dureza 0,8, resistência a explosão 0,12, som de grama, sem ferramenta; um pistão a quebra.
- Quebrada, solta uma estaca, seja simples ou dupla e com o que tiver plantado (como no 1.2.5, a segunda estaca da dupla e a planta se perdem).
- O que o jogador vê está no estado do bloco: a espécie (0 = sem planta, senão o id + 1), o tamanho (1 até o maior de todas as espécies; um tamanho acima do maior da espécie mostra o maior dela) e se a estaca vazia é dupla. Cada espécie tem uma imagem por tamanho; a estaca simples e a dupla têm a sua. O desenho é o do 1.2.5: quatro planos em forma de cerquilha, um pouco afundados.
- A luz e o sinal de redstone vêm da espécie e do tamanho mostrados: o trigo vermelho maduro dá luz 7 e sinal 15 para todos os lados.
- A entidade de bloco guarda todos os campos da estaca (espécie, tamanho, os três atributos, nível de análise, pontos de crescimento, as três reservas, estaca dupla, os 16 números livres). As três leituras do ambiente não são guardadas: são refeitas depois de carregar.

### Mexer na estaca

- **Tique:** cada estaca conta os tiques de jogo a partir de um ponto sorteado (0 a 255) e roda um tique de plantação em cada múltiplo de 256.
- **Clique direito com uma estaca** numa estaca simples vazia: ela vira dupla e gasta a estaca da mão.
- **Clique direito com uma semente de base** (§ Sementes de base) numa estaca simples vazia: planta a espécie com o tamanho e os atributos da tabela e nível de análise 1, gastando os itens da tabela, só se a mão tiver todos e se a espécie puder crescer ali agora. A erva daninha nunca se planta.
- **Clique direito numa planta** (com a mão vazia ou um item que a estaca não usa): o que a espécie faz com o clique; como regra, colhe (§ Colher). Os itens caem na estaca.
- **Clique esquerdo** (o começo da quebra): numa planta, o que a espécie faz (como regra, arrancar, § Arrancar); numa estaca dupla vazia, ela volta a ser simples e solta a segunda estaca. Segurar o botão continua a quebrar a estaca, que tem dureza 0,8.
- **Passar por dentro:** cada tique em que um ser vivo está dentro da estaca conta como passar pela planta (§ Pisoteio); "caindo" é ter velocidade vertical para baixo, o que vale também para quem só está de pé, como no original. Pisoteada, a planta some e a terra arada vira terra, o que quebra a estaca.
- Gastar itens respeita o modo criativo (nada é gasto), como no jogo atual; o 1.95b só poupava a estaca no criativo.

### O saco de sementes

`good-old-times:crop_seed`, pilha de 1, fora da aba criativa (como no original). Guarda a planta no componente `good-old-times:crop_seed`: espécie, crescimento, ganho, resistência e nível de análise.

- **Nome:** com nível de análise 0, "Unknown Seeds"; de 1 em diante, o nome da espécie seguido de "Seeds" ("Wheat Seeds").
- **Dica:** com nível de análise 4 ou mais, três linhas: crescimento (Gr, verde-escuro), ganho (Ga, dourado) e resistência (Re, azul-petróleo), cada uma com o valor em cinza.
- **Uso:** numa estaca simples vazia, planta a espécie no tamanho 1 com os atributos e o nível de análise do saco, se a espécie puder crescer ali; o saco é gasto. Numa estaca com planta, o clique vai primeiro para a planta (colhe, se madura), como no original.
- Arrancar uma planta dá sacos com os atributos dela (§ Arrancar); trigo, abóbora e melancia de atributos de base dão a semente do jogo.

O cruzamento e as ervas daninhas rodam dentro do tique de plantação: a estaca dá à regra os quatro vizinhos (as estacas de plantação ao lado, na mesma altura). Uma estaca vizinha tomada pela erva ou um cruzamento mudam a planta guardada; cada estaca atualiza o próprio estado do bloco no tique seguinte. Grama alta brota sobre grama nova onde a erva cai num bloco de ar.

### Itens de cuidado

Clique direito na estaca, com ou sem planta, nesta ordem (depois da estaca dupla e das sementes de base numa estaca vazia):

- **Balde de água ou célula de água** (`good-old-times:water_cell`): a água guardada sobe para 10, se estava abaixo. Nem o balde nem a célula são gastos. Com a estaca já molhada, o balde ainda conta como clique feito; a célula deixa o clique seguir.
- **Sementes de trigo** numa estaca onde não plantaram (estaca com planta, ou vazia em que o trigo não pode crescer): +25 nutrientes com 50 ou menos guardados, gastando uma semente; senão nada.
- **Farinha de osso ou fertilizante** (`good-old-times:fertilizer`): +100 nutrientes com menos de 100 guardados, gastando um; senão nada.
- **Célula de hidratação** (`good-old-times:hydration_cell`, pilha de 1, 10000 de água): enche a água como na tabela de § Cuidados; a célula se gasta na água entregue e some vazia.
- **Weed-EX** (`good-old-times:weed_ex`, pilha de 1, 64 usos): +50 de herbicida como em § Cuidados, gastando um uso; recusado, o clique segue para a planta.
- **Pó de sorriso** (`good-old-times:grin_powder`): item raro (nome azul-claro), dado pela venomilia no tamanho 5 e pelo macerador (1 olho de aranha → 2).

A estaca oferece ao cultivador automático `applyFertilizer(porMáquina)`, `applyHydration(porMáquina, célula)` (gasta a célula na água entregue) e `applyWeedEx(porMáquina)`.

**Receitas (as do 1.95b):** 4 gravetos em `S S / S S` dão 2 estacas; sucata + farinha de osso dão 2 fertilizantes; 2 sucatas + 1 fertilizante dão 2 fertilizantes; redstone, pó de sorriso e célula vazia em coluna dão o weed-ex. No extrator, a célula de refrigerante vira célula de hidratação; no macerador, 1 olho de aranha dá 2 pós de sorriso.

### Produtos

- **Terra Wart** (`good-old-times:terra_wart`): item raro (nome azul-claro) que se come a qualquer hora, sem dar fome nem saturação; comer leva o tempo normal de comida do jogo. Ao terminar, tira náusea, cansaço de mineração, fome, lentidão e fraqueza (os outros efeitos ficam). É também a semente de base da Terra Wart.
- **Grãos de café** (`good-old-times:coffee_beans`): colheita do café e semente de base dele.
- **Lúpulo** (`good-old-times:hops`): colheita do lúpulo, para o barril de cerveja.

Todo item que uma espécie dá é lido pelo id e precisa existir: um id desconhecido não daria nada (o gametest `everySpeciesGainIsARegisteredItem` confere). O 1.95b não tem receita de bola de planta feita destes produtos: as bolas de planta seguem só com as receitas de `industrialcraft-2-materiais.md`.

## Crop-matron

O cultivador automático: uma máquina elétrica que percorre as estacas em volta e aplica nelas, "por máquina" (§ Cuidados), o fertilizante, as células de hidratação e o weed-ex que guarda. Código: `com.goodoldtimes.ic2.crop.CropmatronRule` (a regra, Java puro) e `CropmatronBlockEntity` (o bloco).

### O bloco

`good-old-times:cropmatron` (bloco, item e entidade de bloco), "Crop-Matron" nas duas línguas. Máquina de metal como as outras: dureza 2, som de metal, só cai quebrada com picareta, e cai uma carcaça de máquina, não ela mesma (a chave inglesa a recolhe inteira). A frente olha para o jogador ao colocar; a chave inglesa não a gira. A dica do item mostra a entrada máxima, 32 EU. A frente e os lados são os quadros originais.

**Receita (a do 1.95b):** circuito eletrônico, baú, circuito eletrônico / estaca, carcaça de máquina, estaca / três estacas.

### Energia

- Guarda até 1000 EU e recebe pacotes de até 32 EU; um pacote maior a explode (a explosão de máquina do IC2).
- Pede energia à rede enquanto tem 968 EU ou menos (cabe um pacote inteiro).
- Não tem espaço de carga: só a rede a alimenta. Guarda a energia ao salvar; a posição da varredura não é salva e recomeça do canto.

### A varredura

A cada tique de jogo, com 31 EU ou mais, a máquina avança uma posição e gasta 1 EU. A caixa varrida vai de -4 a +4 em x e em z e de -1 a +1 em y, contados a partir da máquina: 9 × 9 × 3 = 243 posições por volta, uma volta a cada 243 tiques (pouco mais de 12 segundos).

A posição começa em (x -4, y -1, z -4) e cada passo soma 1 a x **antes** de olhar o bloco: o primeiro bloco olhado é (-3, -1, -4). Quando x passa de 4, volta a -4 e z sobe 1; quando z passa de 4, volta a -4 e y sobe 1; quando y passa de 1, volta a -1. Depois de 9 passos a posição é (-4, -1, -3); depois de 81, (-4, 0, -4); depois de 243, de novo (-4, -1, -4). A própria máquina, no centro, está na caixa mas não é estaca.

Abaixo de 31 EU a máquina para, sem gastar nada; com 31 ela ainda faz um passo completo, que custa no máximo 31 (1 do passo e 10 por cuidado).

### Numa estaca

Quando a posição olhada é uma estaca de plantação (com ou sem planta):

1. **As filas andam.** Os nove espaços são três filas de três: fertilizante (0 a 2), células de hidratação (3 a 5) e weed-ex (6 a 8). Em cada fila, a pilha do espaço 1 passa para o espaço 0 se ele estiver vazio, e depois a do espaço 2 passa para o 1 se ele estiver vazio. É um passo por estaca encontrada: uma pilha no último espaço leva duas estacas para chegar ao primeiro.
2. **Os cuidados**, nesta ordem, cada um só se o primeiro espaço da fila tiver o item da fila e a estaca aceitar (as regras "por máquina" de § Cuidados), e cada um custando 10 EU:
   - fertilizante: gasta um;
   - célula de hidratação: a célula se gasta na água entregue e some vazia;
   - weed-ex: gasta um uso da lata, que some gasta.

Um cuidado recusado não custa nada. Uma volta inteira sobre uma única estaca que aceita os três gasta 243 + 30 = 273 EU.

### Tela

Menu `good-old-times:cropmatron`, 176 × 166, com a tela original. Três colunas de três espaços: fertilizante (os espaços 0 a 2, de cima para baixo), células de hidratação (3 a 5) e weed-ex (6 a 8); o espaço de cima de cada coluna, o que a máquina usa, mostra o contorno do item da coluna. Cada espaço aceita só o item da sua coluna (nem a farinha de osso, que a estaca aceita à mão), na mão, no clique com Shift e por funil. À esquerda, o medidor de energia sobe de baixo para cima em 14 passos (energia × 14 ÷ 1000, arredondado para baixo). Embaixo, o inventário do jogador.

O clique com Shift leva o item para a coluna dele, do inventário ou da barra; no 1.95b ele ia sempre para o primeiro espaço, sem conferir o item, e a barra só trocava com o inventário.

## Cropnalyzer

O analisador de plantas de mão: lê o saco de sementes um nível de análise por vez, pagando com a energia de uma bateria posta nele, e diz o que há numa estaca. Código: `com.goodoldtimes.ic2.crop.ScanRule` (a regra, Java puro), `CropnalyzerItem` e `CropnalyzerMenu`.

### A análise

Cada nível custa EU tirados do item elétrico do espaço de energia; o nível 4 é o mais alto e não se analisa mais.

| Do nível | Para | Custo (EU) |
|---|---|---|
| 0 | 1 | 10 |
| 1 | 2 | 90 |
| 2 | 3 | 900 |
| 3 | 4 | 9000 |

O que cada nível mostra: 0, "desconhecido"; 1, o nome da espécie; 2, também o nível da espécie em algarismos romanos (I a XVI; fora disso, "0") e quem a descobriu, o que a carta da espécie diz ("Mojang" nas oito espécies modernas); 3, também os atributos em duas linhas (a primeira com os dois primeiros separados por vírgula e uma vírgula no fim se houver mais; a segunda com o terceiro e o quarto); 4, também crescimento, ganho e resistência.

### O item

`good-old-times:cropnalyzer`, pilha de 1, na aba criativa. Não é um item elétrico: não guarda carga nem mostra barra. Usado no ar, abre a tela (menu `good-old-times:cropnalyzer`) com três espaços e, embaixo, só a barra de atalhos do jogador, como no 1.95b:

- **Entrada** (à esquerda): só saco de sementes.
- **Saída** (ao lado): nada entra; o saco analisado sai por ela.
- **Energia** (à direita): um item elétrico que dá energia, redstone ou bateria de uso único (as duas últimas ficam ali sem que se tire energia delas).

A cada tique com a tela aberta, um saco na entrada com a saída livre: no nível 4, passa para a saída sem custo; abaixo, se o espaço de energia tem um item elétrico, tira dele o custo do nível (§ A análise; fonte de nível 2, sem o limite de transferência do item) e, se veio o custo inteiro, sobe um nível e passa para a saída. Como no 1.95b, a energia é tirada antes de conferir: uma bateria com menos que o custo é esvaziada e o saco fica na entrada.

Os três espaços ficam guardados no próprio cropnalyzer ao fechar a tela e voltam ao abrir. O cropnalyzer aberto não sai da mão enquanto a tela está aberta (nenhum clique o pega ou troca); no 1.95b, ele se soltava no chão se o jogador o pusesse num dos espaços.

**Numa estaca com planta**, o clique direito com o cropnalyzer não colhe: a estaca diz ao jogador, no chat, "Unknown Crop" com nível de análise 0; o nome da espécie de 1 a 3; e de 4 em diante o nome seguido de " - Gr: <crescimento> Ga: <ganho> Re: <resistência>". Numa estaca vazia o clique segue como com qualquer outro item.

**Receita (a do 1.95b):** dois cabos de cobre isolados e um espaço vazio / redstone, vidro, redstone / redstone, circuito eletrônico, redstone.

### Tela

176 × 166, com a tela original: em cima, o espaço de entrada, uma seta, o de saída, o nome "Cropnalyzer" em preto e, na direita, o espaço de energia; no meio, um painel preto onde aparecem as linhas da análise do saco que está na saída; embaixo, a barra de atalhos. Com a saída vazia o painel fica em branco.

- À esquerda, em branco: "UNKNOWN" no nível 0; senão o nome; do nível 2, "Tier: <nível>", e mais abaixo "Discovered by:" com o descobridor na linha seguinte; do nível 3, as duas linhas de atributos.
- À direita, do nível 4, cada rótulo com o valor na linha de baixo: "Growth:" em verde-claro, "Gain:" em dourado e "Resis.:" em ciano.
