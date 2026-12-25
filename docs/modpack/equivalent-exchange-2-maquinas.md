# Equivalent Exchange 2: máquinas

O que as duas fornalhas de matéria e o condensador do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP) fazem a cada tick. As regras ficam em `com.goodoldtimes.ee2.machine`, sem nenhuma classe do jogo, e trabalham sobre as pilhas de quem as chama (`MachineSlots`).

As linhas citadas são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. `DM` é `TileDMFurnace.java` e `RM` é `TileRMFurnace.java`.

A energia das máquinas é guardada em unidades de 1/80 de EMC, a *escala* do original.

## Fornalhas de matéria

`FurnaceRule`, com os números de cada fornalha em `FurnaceLevel`.

| | Matéria escura | Matéria vermelha |
|---|---|---|
| Espaços (DM:21, RM:21) | 19: combustível 0, entradas 1-9, saídas 10-18 | 27: combustível 0, entradas 1-13, saídas 14-26 |
| Ticks por item | 9 (DM:321) | 3 (RM:311) |
| Tempo do combustível dividido por | 16 (DM:298) | 48 (RM:288) |
| Item a mais de um minério | metade das vezes (DM:447, DM:452) | sempre (RM:434, RM:439) |
| Sobra do progresso | zera a cada item (DM:322): no máximo um item por tick | fica (RM:314): pode fazer mais de um por tick |

Só a primeira entrada é fundida e só a primeira saída recebe o produto. As outras entradas esperam a vez e as outras saídas guardam o que sai da primeira.

### O tick, em ordem

O passo do tick é o inverso do fator de tempo, nunca menos que 1 (DM:288, DM:319; RM:278, RM:309). Com o pedestal ou o relógio acelerando o tempo, o fator fica abaixo de 1. `TimeFactor.of` já devolve o inverso, e é ele que `FurnaceRule.tick` recebe.

1. **Fogo.** Se há fogo, perde o passo, e o resto é cortado para inteiro (DM:284-294, RM:274-284). Em zero, o bloco avisa os vizinhos.
2. **Acender.** Sem fogo e podendo fundir, um combustível é gasto (DM:297-313, RM:287-303). Uma estrela de Klein paga e fica no lugar.
3. **Fundir.** Com fogo e podendo fundir, o progresso ganha o passo, também cortado para inteiro. A fornalha escura faz um item ao chegar a 9 (DM:316-326). A vermelha faz itens enquanto o progresso for de 3 ou mais e ela puder fundir (RM:306-317).
4. **Parada.** Senão, cada saída cheia, da segunda em diante, vai para o baú vizinho, e o progresso **e o fogo** vão a zero (DM:327-338, RM:318-329). O combustível que ainda queimava se perde quando a entrada acaba.

Como o corte é para baixo, um fator de 0,9 (passo 1,11) apaga o fogo a 2 por tick e não apressa o item. A pressa só aparece a partir de um passo de 2.

O tick devolve duas respostas: *mudou* (gastou combustível ou fez um item: DM:300, DM:324; RM:290, RM:315), para salvar, e *atualiza* (essas duas e o fogo que acabou: DM:292, DM:301, DM:325; RM:282, RM:291, RM:312), para avisar os vizinhos. O ramo da fornalha parada não marca nenhuma das duas, nem quando manda uma pilha para o baú.

### Poder fundir

A pergunta (DM:351-439, RM:342-426) também move pilhas:

1. Primeira entrada vazia: a próxima ocupada passa para ela. Nenhuma: não.
2. Entrada sem produto: não.
3. Primeira saída vazia: sim.
4. Primeira saída com outro produto: vai inteira para o baú vizinho, ou então para as outras saídas, na ordem dos espaços, completando pilhas iguais ou ocupando a primeira vazia. Se saiu toda: sim.
5. Primeira saída com o mesmo produto e lugar: sim.
6. Cada saída cheia, da segunda em diante, é oferecida ao baú. Depois a primeira saída tenta de novo passar para as outras. Se saiu toda: sim.
7. Senão: não.

As saídas são completadas até 64 (DM:390, DM:427; RM:380, RM:415), mesmo que a pilha do produto seja menor.

### Fazer o item

- O produto entra na primeira saída (DM:441-480, RM:428-466). O item a mais de um minério entra junto se ainda couber. Se o produto encheu a pilha, o item a mais espera (`bonusApply`, DM:456, RM:443).
- Pilha exatamente cheia: vai para o baú ou, sem ele, para a primeira saída **vazia** (DM:461-480, RM:448-466). Só então o item a mais que esperava aparece na primeira saída, na quantidade da receita. Se a pilha não tem para onde ir, ele se perde.
- A fornalha escura sorteia a cada item, minério ou não, exceto quando nada é somado.
- Um item da entrada é gasto (DM:482-490, RM:468-476).

**O que é minério.** O original lista os minérios do jogo (`EEMaps.java:945-951`), o cobre, o estanho e o urânio do IndustrialCraft 2 (`EEAddonIC2.java:91-93`) e os minérios do RedPower 2 (`EEAddonRP2.java:168`). Aqui valem as tags `#c:ores` e `#c:raw_materials`: hoje o minério solta o material bruto, e o dono decidiu que ele também ganha o item a mais.

O que está nas duas tags hoje:

- `#c:ores`: os minérios de carvão, cobre, diamante, esmeralda, ouro, ferro, lápis-lazúli e redstone, na pedra e na ardósia abissal, o ouro e o quartzo do Nether e os detritos ancestrais; do projeto, `tin_ore`, `uranium_ore`, `ruby_ore`, `sapphire_ore`, `silver_ore`, `tungsten_ore` e `nikolite_ore`. O `apatite_ore` só está em `#c:ores/apatite`, e por isso fica de fora.
- `#c:raw_materials`: `raw_iron`, `raw_copper`, `raw_gold` e `good-old-times:uranium_drop`.

### Combustível

`FurnaceRule.fuelTime` (DM:496-523, RM:482-509), antes da divisão da fornalha:

| Combustível | Tempo |
|---|---|
| bloco de madeira | 300 |
| graveto, muda | 100 |
| carvão, carvão vegetal | 6400 |
| balde de lava (deixa o balde) | 3200 |
| Alchemical Coal | 25 600 |
| Mobius Fuel | 102 400 |
| Aeternalis Fuel | 409 600 |
| estrela de Klein | 1600, por 32 de EMC a cada vez que acende |

**Nada mais queima**, nem o que a fornalha do jogo aceita (bloco de carvão, vara de blaze, ferramentas de madeira) nem os combustíveis dos outros mods. O original pergunta pelos outros a `ModLoader.addAllFuel` (DM:520, RM:506), e no jogo do pacote esse método só devolve 0 (`minecraft-1.2.5-forge/ModLoader.java:54-56`). A consulta que funciona, `FMLCommonHandler.fuelLookup`, só é feita pela fornalha do jogo (`FurnaceBlockEntity.java:250`).

"Bloco de madeira" é todo bloco de id abaixo de 256 com o material madeira (DM:505, RM:491). A lista, conferida contra todos os blocos da 1.2.5 (`Block.java`) e dos outros mods do pacote:

| Na 1.2.5 | Hoje (tag ou id de item) |
|---|---|
| tábuas (5), tronco (17) | `#minecraft:planks`, `#minecraft:logs`, que já inclui `good-old-times:rubber_wood` (IndustrialCraft 2, 243; tronco do RedPower 2, 140) |
| escada de tábuas (53: copia o material das tábuas, `StairsBlock.java:18`) | `#minecraft:wooden_stairs` |
| cerca (85), portão (107) | `#minecraft:wooden_fences`, `#minecraft:fence_gates` |
| alçapão (96), placa de pressão de madeira (72) | `#minecraft:wooden_trapdoors`, `#minecraft:wooden_pressure_plates` |
| bloco musical (25), estante (47), baú (54), bancada (58), toca-discos (84) | `minecraft:note_block`, `minecraft:bookshelf`, `minecraft:chest`, `minecraft:crafting_table`, `minecraft:jukebox` |
| os dois blocos de cogumelo gigante (99, 100) | `minecraft:brown_mushroom_block`, `minecraft:red_mushroom_block` |
| andaime do IndustrialCraft 2 (220, `mod_IC2.java:390`) | `good-old-times:scaffold` |
| bancada automática (152) e biblioteca de projetos (168) do BuildCraft (`BlockAutoWorkbench.java:19`, `BlockBlueprintLibrary.java:15`) | `good-old-times:auto_workbench`, `good-old-times:blueprint_library` |

- **Não queimam, apesar de serem de madeira hoje:** a laje (o material era pedra, `StoneSlabBlock.java:17`) e a escada de mão (`LadderBlock.java:10`). A porta e a placa de texto também não: o item delas tinha id acima de 255. O mesmo vale para o barril do IndustrialCraft 2 (`good-old-times:booze_barrel`): o bloco era de madeira, mas o item que o jogador segurava era outro (29852).
- **Carmesim e distorcida não queimam** (`#minecraft:non_flammable_wood`), mesmo dentro das tags acima. São materiais novos, sem par na 1.2.5, e seguem a fornalha do jogo. As outras madeiras novas queimam como o carvalho.
- A muda é `#minecraft:saplings`.

- A estrela de Klein com menos de 32 de EMC não é combustível.
- A fornalha vermelha gastava 32 de EMC da estrela só para saber se ela era combustível, quando um cano a oferecia (RM:117, RM:487). Aqui a pergunta nunca gasta: decisão do dono.
- Um cano não põe tronco no combustível: ele vai para a entrada, onde vira carvão (DM:117, RM:117).

### Energia de um relé ou coletor

Cada unidade da escala recebida é um tick de fogo a mais, sem limite, aceita só enquanto a fornalha pode fundir (DM:618-628, RM:612-622). A pergunta sem entrega também move pilhas, porque passa por *poder fundir*.

Sem combustível no espaço 0, a energia sozinha precisa passar de 1 por tick. Com 1, o tick começa com fogo 1 e o passo o leva a 0. A fornalha então tenta acender, não acha combustível, grava fogo 0 e cai no ramo parado, que zera o progresso. Números do original, em 900 ticks com entrada sem fim:

| Recebido por tick | Escura | Vermelha |
|---|---|---|
| 1 | 0 itens | 0 itens |
| 2 | 100 | 300 |
| 3 | 100 | 300 |

O que passa de 1 por tick acumula como fogo. Um carvão sozinho faz 44 itens em qualquer das duas.

### Diferenças do original

Três defeitos que perdiam itens não são repetidos. O caso `ee2-furnace` do oráculo monta cada um de propósito e mostra os dois resultados.

| Defeito | Original | Aqui |
|---|---|---|
| Primeira saída com outro produto, abaixo do limite, e as demais ocupadas (DM:375-404 e DM:443-486, RM:366-393 e RM:430-472) | a entrada era gasta e nada era feito | não pode fundir |
| Pilha de combustível ou de entrada cujo item deixa um resto, como o balde (DM:303-304 e DM:482-483, RM:293-294 e RM:468-469) | a pilha inteira virava um resto só | gasta um item; o resto fica quando a pilha acaba, como na fornalha do jogo |
| Saída cheia mandada ao baú pela fornalha parada (DM:331, RM:322) | perdia o metadado: carvão vegetal chegava como carvão | a pilha vai como está |

### Para o bloco

- **Baú vizinho** (`TileEE.java:117-148`): em cima, embaixo, x+1, x-1, z+1, z-1. Vale o primeiro baú (do jogo ou alquímico) nessa ordem, mesmo cheio. A pilha entra inteira ou não entra: primeiro numa pilha igual com lugar para toda ela, depois num espaço vazio (`TileEE.java:70-115`). Nada é puxado do baú.
- **Canos e funis:** o item escolhe o espaço, não o lado. O BuildCraft pergunta primeiro ao `ISpecialInventory` e nem chega ao `ISidedInventory` (`StackUtil.java:29,54-59`, `PipeItemsWood.java:97-98`).
  - Entra (DM:107-178, RM:109-178): combustível que não é tronco, no espaço 0; o que tem produto e não é combustível, ou é tronco, nas entradas, em ordem. O resto é recusado.
  - Sai (DM:180-217, RM:180-207): as saídas, em ordem, por qualquer lado. Entrada e combustível não saem.
  - Escura, por cima: com uma estrela de Klein no combustível, só ela sai; com o espaço do combustível vazio, nada sai; com outro combustível, saem as saídas.
  - Estrela de Klein: a escura aceita qualquer uma do cano, até vazia; a vermelha, só com 32 de EMC ou mais.
- **Lados do `ISidedInventory`**, que canos e funis não usam. Ficam anotados para os tubos do RedPower. Escura: em cima o espaço 0, nos outros lados 1-18 (DM:536-542). Vermelha: embaixo o 0, em cima 1-13, nos lados 14-26 (RM:522-536).
- **Salvo:** `Items`, `BurnTime`, `CookTime`, `TimeFactor`, `direction` e `player` (DM:224-261, `TileEE.java:31-44`). Ao carregar, o original recalcula a altura da chama pelo espaço 1, que é a entrada (DM:240, RM:230). `FurnaceRule.load` recebe também o tempo do último combustível, para a chama voltar igual. Aqui são `Items`, `BurnTime`, `CookTime` e `FuelTime` (novo); a direção fica no estado do bloco, `TimeFactor` é perguntado a cada tick e `player` não é lido por nada.
- **Tela:** a chama é fogo × altura / tempo do último combustível, com 10 no lugar de 0 (DM:267-273). A seta é progresso × largura / 10 na escura, e por isso nunca enche (DM:263-265), e (progresso + 1 enquanto funde) × largura / 3 na vermelha (RM:253-255).

### O bloco das fornalhas

- **Dureza e resistência** 3 na escura e 4,5 na vermelha (`BlockEEStone.java:58-86,207-209`), material pedra, picareta. **Luz** 15 com fogo e 0 sem (DM:565-566, RM:559-560).
- **Clique** abre a tela; agachado, não. A frente olha para quem pôs o bloco.
- **Desenho:** só a frente é própria, a mesma com ou sem fogo; as outras faces são as do bloco da matéria (DM:554-562, RM:548-556).
- **Partículas com fogo** (DM:570-614, RM:564-608): uma fumaça e uma chama na frente, a 0,52 do centro, até 6/16 de altura e até 0,3 para os lados; e quatro de portal, que voam para longe no eixo x, ou no z quando há uma fornalha **escura** em x-1 ou x+1. A vermelha também procura a escura.
- **Receitas** (`EEMaps.java:1182-1183`): escura, 8 blocos de Dark Matter em volta de uma fornalha; vermelha, fornalha escura com um bloco de Red Matter em cima e um de cada lado.
- **Ao quebrar**, solta tudo o que tem dentro.

### A tela das fornalhas

`ContainerDMFurnace.java`, `ContainerRMFurnace.java`, `GuiDMFurnace.java` e `GuiRMFurnace.java`.

| Peça | Escura (178 × 165) | Vermelha (209 × 165) |
|---|---|---|
| combustível | 49, 53 | 65, 53 |
| primeira entrada | 49, 17 | 65, 17 |
| outras entradas, 4 por coluna, passo 18 | a partir de 13, 8 (2 colunas) | a partir de 11, 8 (3 colunas) |
| primeira saída | 109, 35 | 125, 35 |
| outras saídas, 4 por coluna | a partir de 131, 8 | a partir de 147, 8 |
| inventário e barra de atalhos | 8, 84 e 8, 142 | 24, 84 e 24, 142 |
| "DM Furnace" ou "RM Furnace" | 57, 5 | 76, 5 |
| "Inventory" | 57, 71 | 76, 71 |
| chama (só com fogo), 14 × (chama + 2) | 49, 48 - chama | 65, 48 - chama |
| seta, 16 de altura | 73, 34, largura seta + 1 | 88, 34, largura seta |

Na imagem, a chama e a seta ficam à direita da tela, em x 179 ou 210: a chama a partir de y 12 - chama, a seta em y 14. A chama vai até 12 e a seta até 24. Acima disso o original desenha só a parte vazia da imagem, e o servidor corta os números antes de mandar. O texto é `0x404040`. Os nomes do bloco em português não cabem no lugar do título, e a tela usa um nome curto (`container.good-old-times.*`).

**Clique com shift**, com as manias do original (linhas 76-165 das duas):

- Das saídas, vai para o inventário de trás para a frente. O último espaço da barra de atalhos nunca é preenchido.
- Do inventário e da barra, vai para as entradas, menos a última. O que sobra vai do inventário para a barra ou da barra para o inventário. Combustível não se move.
- Do resto (combustível, entradas e um último espaço do jogador), vai para o inventário.
- **Defeito não repetido:** na vermelha, o último espaço do inventário era movido para uma faixa em que ele mesmo está, e a pilha se juntava consigo: cada clique a dobrava, até meia pilha cheia. Aqui o próprio espaço fica de fora.

## Condensador

`CondenserRule`. As linhas são de `TileCondenser.java`.

São 92 espaços (linha 23): o 0 é o alvo e os de 1 a 91 guardam o resto. O condensador transforma energia, e um item do próprio conteúdo por tick, em cópias do alvo. Nada pergunta se um jogador conhece o alvo.

### Poder condensar

Só com um alvo de valor diferente de zero e com lugar (linhas 321-337): um espaço vazio, contando o do alvo, ou uma pilha igual ao alvo onde caiba a pilha **inteira** do alvo. Com o condensador cheio, um alvo de 2 itens pede lugar para 2.

O valor do alvo (linhas 308-319) é o EMC do item. Para um item que se gasta, a fração de durabilidade é cortada para inteiro antes da conta, e qualquer desgaste leva o valor a zero. **Um alvo gasto para o condensador.**

### O tick, em ordem

1. **Fazer.** Enquanto houver energia para o alvo (EMC × 80) e lugar, um item do alvo entra e a energia desce (linhas 630-634). São tantos por tick quantos couberem.
2. **Comer.** Um item, só um, da primeira pilha dos espaços 1 a 91 que tenha EMC, não seja o item do alvo com o mesmo desgaste, não seja estrela de Klein e cujo valor caiba no limite (linhas 636-647). Red Matter e blocos com conteúdo, como o baú, **são comidos**. A lista que os poupa é só da gema (linhas 256-273). Aqui um item gasto vale a sua fração, e não zero.
3. **Gema ou Void Ring** dentro dele: condensam como no baú alquímico (linha 652), com uma diferença: o alvo entra na soma que diz se um produto pode ser pago (`AnalyzeTier` começa no espaço 0, linhas 190-219), mas não é comido nem recebe produto, e não conta como o material mais barato (essas buscas começam no 1). Com 8 lingotes de ferro de alvo, a gema já come 10 pedregulhos por tick a caminho do ouro. É o parâmetro `first` de `CondenseRule.step`.
4. **Black Hole Band ou Void Ring** dentro dele: atraem (linha 656).

Os passos 1 e 2 dependem de poder condensar; os passos 3 e 4, não. O item comido num tick só vira alvo no tick seguinte.

A procura do lugar (linhas 210-226, 812-831) é a do baú: o primeiro espaço vazio ou com pilha igual onde caiba tudo.

### Energia

Guarda até 800 000 000 na escala, ou 10 000 000 de EMC. Uma entrega é aceita inteira ou recusada, e só enquanto pode condensar (linhas 340-350).

### Para o bloco

- **Canos e funis:** entram e saem pelos espaços 1-91, por qualquer lado. Só sai o que é igual ao alvo; sem alvo, sai qualquer coisa (linha 437, `CondenserRule.givesOut`). É o `ISpecialInventory` do original (linhas 380-452), que o BuildCraft consulta antes do `ISidedInventory` (linhas 858-864: todos os lados, espaço 1 em diante). O funil não existia na 1.2.5 e vê o mesmo que o cano.
- **Gema, anel e faixa:** o original os procura em todos os espaços, o do alvo entre eles, e guarda o último na ordem (linhas 526-572). Procura na primeira vez que roda e a cada mudança do conteúdo.
- **Condensador cheio e bola de saque** (decisões do dono): o original apagava o item atraído que não cabia (linhas 745-757) e pulava a primeira pilha da bola (linha 730). Aqui o item fica no mundo e a bola entrega todas. `StorageAdapter.attract` já faz as duas coisas.
- **Salvo:** `Items`, `scaledEnergy`, `eternalDensity`, `direction` e `player` (linhas 460-497).
- **Tela:** o EMC inteiro (energia / 80) e a barra, que é cheia quando o EMC passa do valor do alvo e senão é EMC × largura / valor (linhas 574-580).

Diferença nossa: o nome ou outra marca do alvo não conta. O produto sai sem ela, como no original, e continua sendo reconhecido como o alvo.

### O bloco

- **Dureza** 3,5 (`BlockEEChest.java:64-73`, metadado 1), material pedra, sem resistência própria a explosões, como o baú alquímico. **Luz** 10, sempre (linhas 895-897).
- **Clique** com a mão ou com um item abre a tela; agachado, não (`BlockEEChest.java:180-187`). A frente olha para quem pôs o bloco (`TileEE.java:177-201`).
- **Desenho** (`TileCondenserRenderer.java:13-58`): o modelo do baú do jogo com a pintura própria, girado conforme a direção (2: 180 graus, 3: 0, 4: 90, 5: -90). A tampa abre 0,1 por tick (linhas 589-628) e o ângulo é 1 - (1 - abertura)³ de 90 graus. Sons de baú a 0,5, com tom de 0,9 a 1.
- **No espaço e na mão** é um cubo: ladrilhos 3 (frente), 4 (lados) e 5 (em cima e embaixo, linhas 884-893) de `eqexterra.png` (`EEBase.java:87-89`, `mod_EE.java:505-530`).
- **Ao quebrar**, solta tudo o que tem dentro (`BlockEEChest.java:136-166`).
- **Receita** (`EEMaps.java:1189`): baú alquímico no meio, 4 diamantes nos lados, 4 obsidianas nos cantos.
- **Salvo aqui:** `Items` e `scaledEnergy`, com os nomes do original. A direção fica no estado do bloco. `eternalDensity` é procurado de novo, e `player`, o nome de quem pôs o bloco, não é lido por nada nesta máquina.

### A tela

`ContainerCondenser.java` e `GuiCondenser.java`: 255 × 233 pixels.

| Peça | Posição |
|---|---|
| alvo (espaço 0) | 12, 6 |
| espaços 1-91, 13 por linha, 7 linhas | a partir de 12, 26, passo 18 |
| inventário do jogador | a partir de 48, 154 |
| barra de atalhos | a partir de 48, 212 |
| EMC inteiro, o único texto da tela | 140, 10, cor 0x404040 |
| barra | 33, 9, até 102 × 10; na figura, em 0, 234 |

O EMC passa de 16 bits e viaja em duas metades, como no original (`ContainerCondenser.java:49-55`).

**Shift + clique** (`ContainerCondenser.java:74-122`): do conteúdo para o jogador e do jogador para o conteúdo, sempre a partir do primeiro espaço. O alvo não se move. As faixas terminam um espaço antes do fim, então o último espaço do condensador e o último da barra de atalhos nunca são enchidos assim. Repetimos.
