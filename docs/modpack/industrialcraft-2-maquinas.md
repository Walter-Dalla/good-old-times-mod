# IndustrialCraft 2: máquinas

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`. A rede de EU, os cabos, o armazenamento e os transformadores estão em `docs/modpack/industrialcraft-2.md`.

Código: pacote `com.goodoldtimes.ic2.machine`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `MachineKind` é a fonte única da tabela das máquinas elétricas; `Upgrades` faz a conta das melhorias, `MachineBuffer` guarda a energia de uma máquina e `ProcessCycle` roda o ciclo comum. As máquinas que fogem do ciclo comum têm cada uma a sua regra: `IronFurnaceRule`, `InductionRule`, `CannerRule`, `ElectrolyzerRule`, `MassFabricatorRule` e `RecyclerRule`. `VoltageTier` dá o rótulo do nível de tensão. O lado do mundo (blocos, espaços, telas) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo).

## Máquinas elétricas

| Id | EU por tick | Ticks por operação | Entrada máxima | Armazenamento (EU por tick × ticks) |
|---|---|---|---|---|
| `macerator` | 2 | 400 | 32 | 800 |
| `extractor` | 2 | 400 | 32 | 800 |
| `compressor` | 2 | 400 | 32 | 800 |
| `electric_furnace` | 3 | 130 | 32 | 390 |
| `recycler` | 1 | 45 | 32 | 45 |

Espaços: 0 entrada, 1 o espaço de baixo (pó de redstone, bateria SU ou item elétrico que fornece energia), 2 saída, 3 a 6 melhorias.

### Energia da máquina

- **Teto.** A máquina guarda no máximo armazenamento + 10000 por melhoria de armazenamento + entrada máxima − 1. Sem melhorias, o macerador vai até 800 + 32 − 1 = 831.
- **Pedido.** A máquina pede energia enquanto a carga for menor ou igual ao teto menos a entrada máxima, ou seja, enquanto ainda cabe um pacote inteiro. O macerador pede com 799 EU e deixa de pedir com 800.
- **Pacote.** Um pacote maior que a entrada máxima explode a máquina (a explosão é a de `docs/modpack/industrialcraft-2.md`, força 2,5) e nada é guardado. Um pacote menor ou igual entra; o que passar do teto volta para a rede. Se um pó de redstone tinha deixado a carga acima do teto, o pacote seguinte também devolve essa sobra e a carga volta ao teto, como no original.
- **Melhorias primeiro.** Antes de receber um pacote, a máquina recalcula as melhorias que tem; um pacote de 128 num macerador com uma melhoria de transformador entra sem explodir.
- **Pó de redstone.** O espaço de baixo consome um pó de redstone quando a máquina tem trabalho e a carga está menor ou igual ao EU por tick atual × ticks atuais. O pó soma o armazenamento sem melhorias (EU por tick × ticks da tabela: 800 no macerador) inteiro, mesmo que passe do teto; a carga pode ficar acima do teto até ser gasta. A carga é salva com o bloco e volta inteira ao carregar o mundo, mesmo acima do teto; as melhorias são aplicadas antes dela.
- **Itens no espaço de baixo.** Na mesma consulta e na mesma condição do pó (`R/ic2/common/TileEntityElecMachine.java:60-98`), o espaço de baixo também aceita uma bateria SU e um item elétrico que fornece energia, de qualquer nível. O item elétrico é descarregado até o espaço que falta (teto − carga), como consumidor do nível da máquina (1 + melhorias de transformador) e com o limite de transferência do item: um cristal de energia (nível 2) fica parado num macerador sem melhoria de transformador. A bateria SU soma 1000 EU, mesmo acima do teto, e é consumida. Um item elétrico que não fornece energia (ferramenta, peça de armadura) não entra no espaço e, se estiver lá, não dá nada. Regra geral dos espaços de carga: `industrialcraft-2-itens.md` § Espaços de carga.

### Ciclo de uma operação

A cada tick, nesta ordem:

1. A máquina vê se tem trabalho: há entrada, ela tem resultado e a saída tem lugar para ele. Com trabalho, as melhorias são recalculadas.
2. Com trabalho e carga menor ou igual ao EU por tick × ticks atuais, o espaço de baixo é consultado (ver "Pó de redstone").
3. Se o progresso já chegou aos ticks da operação, a operação termina: a entrada é consumida, o resultado vai para a saída, o progresso volta a 0 e a máquina se apaga.
4. A máquina vê de novo se tem trabalho. Se estava acesa com progresso: sem trabalho ela se apaga e o progresso volta a 0; sem energia para um tick ela se apaga e **o progresso fica** (a operação continua de onde parou quando a energia voltar). Se não estava acesa com progresso: com trabalho e energia para um tick ela acende; sem trabalho o progresso volta a 0.
5. Acesa, ela gasta o EU por tick e soma 1 ao progresso. No código, sem o EU por tick inteiro ela se apaga em vez de deixar a carga negativa, como o original faria no caso raro de uma máquina salva acesa com progresso 0.

Como a operação só termina no passo 3 do tick seguinte ao último passo 5, uma operação de `n` ticks leva `n + 1` ticks do jogo do início ao resultado e gasta exatamente EU por tick × `n`. Um macerador com 800 EU e um item faz uma operação em 401 ticks e gasta os 800 EU.

### Melhorias

Ficam nos quatro espaços de melhoria das máquinas elétricas da tabela acima (as outras máquinas não têm esses espaços). A conta usa o total de cada tipo:

| Melhoria | Limite contado | Efeito |
|---|---|---|
| Overclocker | 32 | EU por tick × 1,6ⁿ, cortado para inteiro; ticks × 0,7ⁿ, arredondado ao inteiro mais próximo, no mínimo 1 |
| Transformador | 10 | entrada máxima × 4ⁿ; nível de tensão n + 1 |
| Armazenamento | sem limite | + 10000 no teto por melhoria |

Exemplos do macerador (2 EU por tick, 400 ticks, entrada 32):

| n | EU por tick com n overclockers | Ticks com n overclockers | Entrada máxima com n transformadores |
|---|---|---|---|
| 0 | 2 | 400 | 32 |
| 1 | 3 | 280 | 128 |
| 2 | 5 | 196 | 512 |
| 3 | 8 | 137 | 2048 |
| 4 | 13 | 96 | 8192 |

Com 32 overclockers a operação dura 1 tick e gasta 6805647 EU nele. O overclocker deixa a máquina mais rápida e mais cara por operação: com um, o macerador gasta 3 × 280 = 840 EU por operação em vez de 800.

### Faces para funis

| Face | Espaço |
|---|---|
| cima | entrada |
| baixo | espaço de baixo |
| lados | saída |

### O que cai ao quebrar

| Máquina | Cai como |
|---|---|
| macerador, extrator, compressor, enlatadora, eletrolisador, reciclador | `machine_block` |
| forno elétrico, forno de ferro | ela mesma |
| forno de indução, fabricador de massa | `advanced_machine_block` |

A chave inglesa, que gira a máquina e a tira inteira ou como a carcaça da tabela, está em `docs/modpack/industrialcraft-2-ferramentas.md` § Chave inglesa.

### No mundo

- **Bloco.** Todas as máquinas são um `MachineBlock`: dureza 2 (a resistência a explosão segue a dureza), metal, só cai quebrada com picareta. A frente (`facing`) é o lado virado para o jogador ao colocar, sempre horizontal; `active` acende a aparência de trabalho. Clique direito sem agachar abre a tela. O conteúdo se espalha ao quebrar, como em qualquer contêiner.
- **Aparência.** Cada face é um quadro original da 1.2.5 (`block/<id>_<front|side|top|bottom>.png`, e `_on` para o quadro de trabalho, onde ele difere); o que muda em cada bloco ao trabalhar está em `texturas/texfaces.md`. O forno de ferro solta fumaça e chamas pela frente enquanto queima.
- **Espaços na tela** (176 × 166): entrada (56, 17), espaço de baixo (56, 53), saída (116, 35, só retira), melhorias (152, 8 + 18 × i), inventário do jogador a partir de (8, 84) e barra rápida em (8, 142). Entre a entrada e o espaço de baixo, o medidor de carga enche de baixo para cima (carga ÷ (teto − entrada máxima + 1), no máximo 1); a seta enche com o progresso ÷ ticks da operação. O forno de ferro usa as mesmas posições, sem melhorias, com uma chama no lugar do medidor.
- **Shift-clique.** O que o espaço de baixo aceita vai para ele, melhoria para os espaços de melhoria, o resto para a entrada; de dentro da máquina, para o inventário. No forno de ferro, combustível vai para o espaço de baixo.
- **Funis.** As faces da tabela acima valem para pôr e tirar; o espaço de baixo aceita o que está em "Itens no espaço de baixo", os de melhoria só as três melhorias, a saída não aceita nada.
- **Sobra de receita.** Uma entrada com sobra de receita (o frasco de mel deixa o frasco de vidro) perde da pilha o que a operação consome; a sobra fica no espaço só quando a pilha acaba (no máximo uma pilha cheia; o que passar cai), senão cai como item em cima do bloco. No 1.2.5 a sobra substituía o espaço inteiro, o que dava no mesmo enquanto esses itens não empilhavam. Vale para as máquinas do ciclo comum, o forno de indução e a enlatadora. O forno de ferro troca o espaço inteiro pela sobra, como o original: nenhum combustível que empilha tem sobra.
- **Dicas de item.** O item de cada máquina elétrica diz a entrada máxima sem melhorias e o nível de tensão dela ("Entrada máxima: 32 EU/t (baixa tensão)"); cada melhoria diz o efeito de uma unidade, com os números de `Upgrades`.
- **Receitas** do macerador, extrator e compressor são dados: `data/good-old-times/recipe/<macerating|extracting|compressing>/<entrada>.json`, com `ingredient`, `count` (1 a 64, padrão 1) e `result`. Minérios e metais brutos dão dois pós, pelas etiquetas `c:` (decisão do dono); a etiqueta `c:ores/silver` existe vazia até um mod pôr nela um minério de prata.

### Sons

Na 1.95b o som de uma máquina elétrica do ciclo comum é o de **uma operação**, não um laço: o arquivo toca uma vez desde o começo quando uma operação começa e é cortado quando ela termina ou é interrompida. Se o arquivo é mais curto que a operação, o resto dela fica em silêncio; a operação seguinte o toca de novo desde o começo. Os momentos, pelo ciclo acima:

- **Começo:** a máquina, acesa ao fim do tick, estava apagada, acabou de terminar uma operação no passo 3 ou estava acesa sem progresso.
- **Fim:** a operação terminou no passo 3 (com ou sem item para processar); o som é cortado.
- **Interrupção:** a máquina estava acesa com progresso e se apagou no passo 4 sem terminar a operação (sem trabalho ou sem energia para um tick); o som é cortado e, nas quatro primeiras da tabela, toca uma vez `interrupt_one`.

| Máquina | Arquivo da operação | Interrupção |
|---|---|---|
| Macerador | `macerator_op` | `interrupt_one` |
| Extrator | `extractor_op` | `interrupt_one` |
| Compressor | `compressor_op` | `interrupt_one` |
| Reciclador | `recycler_op` | `interrupt_one` |
| Forno elétrico | `electro_furnace_loop` | nenhuma |

O forno de ferro, o forno de indução e o eletrolisador não tocam som na 1.95b e ficam em silêncio aqui (decisão do dono, 2026-12-12); os arquivos do pacote que o código nunca toca para eles não são copiados.

Aqui: `ElectricMachineBlockEntity` manda os três eventos por `Ic2Sounds.operation` (um evento de bloco para os clientes perto; o som de interrupção sai do servidor); o cliente toca e corta o som em `Ic2BlockLoopSounds`, que também o corta quando o bloco some ou o chunk descarrega. O registro de cada máquina é `Ic2Sounds.blockOperation`.

## Forno elétrico

Segue o ciclo comum (3 EU por tick, 130 ticks). O trabalho é a receita de fornalha do jogo (`smelting`) do item de entrada: um item entra, o resultado da receita sai. Não dá experiência: no 1.2.5, o espaço de saída das máquinas é o da fornalha do jogo, que ao tirar o item só contava as conquistas e não soltava experiência (conferido no `FurnaceResultSlot` do Minecraft 1.2.5 em `.reference/`).

## Reciclador

Segue o ciclo comum (1 EU por tick, 45 ticks). Tem trabalho com qualquer item na entrada, desde que a saída esteja vazia ou tenha sucata abaixo de uma pilha cheia. Ao terminar, consome um item da entrada e, com chance de 1 em 8, põe uma `scrap` na saída; um item da lista proibida (vidraça, graveto, bola de neve e o andaime de madeira, `scaffold`, e a rainha, a princesa e o zangão do Forestry; o andaime de ferro não está nela) é consumido e nunca vira sucata.

## Forno de ferro

Não usa EU: queima combustível como o forno do jogo.

- Uma operação leva 160 ticks.
- Sem combustível queimando e com trabalho, consome um combustível do espaço de baixo. O balde de lava vale 2000 ticks e deixa o balde; os outros valem o tempo de queima do jogo.
- Queimando e com trabalho, o progresso sobe 1 por tick; em 160 a operação termina e o progresso volta a 0. Sem queimar ou sem trabalho, o progresso volta a 0.
- O combustível cai 1 por tick enquanto queima, com trabalho ou sem.
- Fica aceso enquanto queima. No tick em que a última unidade de combustível acaba ele já se apaga, mesmo tendo trabalhado nesse tick.

Conta: um combustível de 1600 ticks (o carvão) queima 1600 ticks com trabalho e faz 1600 ÷ 160 = 10 itens.

## Forno de indução

Usa EU e esquenta.

- Armazenamento 10000, entrada máxima 128. Aqui o teto é o armazenamento puro, 10000, sem o "+ entrada − 1" das máquinas comuns; pede energia enquanto a carga for menor ou igual a 10000 − 128. No código, `MachineBuffer.plain`.
- Calor máximo 10000.
- O pó de redstone no espaço de baixo é consumido sempre que a carga é menor ou igual ao teto, com trabalho ou sem, e soma 10000. Na mesma condição, uma bateria SU soma 1000 e é consumida, e um item elétrico que fornece energia, de nível até 2, é descarregado até o espaço que falta, como consumidor de nível 2 (o forno não tem melhorias) e com o limite do item. O espaço de baixo aceita só esses itens e o pó; no shift-clique eles vão para ele antes das entradas.
- A cada tick: com energia e (trabalho ou sinal de redstone no bloco), gasta 1 EU e esquenta 1, até o máximo; senão esfria 4, até 0.
- Trabalhando, gasta mais 15 EU por tick e soma calor ÷ 30 (divisão inteira) ao progresso. Em 4000 as duas entradas são processadas juntas, cada uma na sua saída.
- Sem trabalho o progresso volta a 0; sem os 15 EU ele para e o progresso fica.
- Frio (calor 0) fica apagado.
- Ordem do tick: redstone; operação terminada se o progresso chegou a 4000; calor; ligar ou desligar; progresso.

Conta: frio e com energia sobrando, o calor no `k`-ésimo tick de trabalho é `k`, e o progresso depois de `N` ticks é a soma de ⌊k ÷ 30⌋ para `k` de 1 a `N`. Essa soma chega a 4000 em `N` = 504; a primeira operação termina no tick seguinte, o 505º. Quente (calor 10000) soma ⌊10000 ÷ 30⌋ = 333 por tick e chega a 4000 em 13 ticks.

No código, o progresso só anda quando os 15 EU estão lá; o original descontava os 15 EU mesmo sem eles num caso raro (ligado pelo calor com progresso 0) e deixava a carga negativa.

No mundo (`induction_furnace`, cai como `advanced_machine_block`):

- **Trabalho.** Cada entrada vira o resultado da receita de fornalha do jogo (`smelting`) na sua própria saída, sem experiência; há trabalho quando pelo menos uma das duas pode ir para a sua saída, e o fim da operação processa as duas que puderem. Um sinal de redstone no bloco (qualquer vizinho energizado) mantém o forno esquentando sem trabalho.
- **Espaços na tela** (176 × 166): entradas 0 (47, 17) e 1 (63, 17), espaço de baixo 2 (56, 53), saídas 3 (113, 35, recebe a entrada 0) e 4 (131, 35, recebe a entrada 1). O medidor de carga das máquinas elétricas mostra carga ÷ 10000; a seta, progresso ÷ 4000; à esquerda, "Calor:" e o calor em porcentagem do máximo (calor × 100 ÷ 10000, divisão inteira). Sem espaços de melhoria: a classe do original não é a das máquinas com melhoria.
- **Funis.** Cima: as duas entradas; baixo: o espaço de baixo; lados: as duas saídas.
- **Salvo:** `energy`, `heat`, `progress` e os espaços.
- **Aparência.** Os quadros originais: em cima, uma moldura quadrada; na frente, a boca do forno sobre uma grade, que fica vermelha trabalhando.
- **Receita:** "CCC" / "CFC" / "CMC", C lingote de cobre (`c:ingots/copper`), F `electric_furnace`, M `advanced_machine_block`.

## Enlatadora

O modo vem do que está no espaço de latas: `tin_can` é o modo de comida, uma lata de combustível vazia (`fuel_can`) ou o jetpack a combustível (`jetpack`) é o modo de combustível, a mochila CF (`cf_pack`) é o modo de espuma; vazio ou outra coisa, a máquina não trabalha e zera o progresso e o combustível juntado.

### Modo de comida

- Armazenamento 600 (teto 631), entrada máxima 32, 1 EU por tick.
- Valor da comida: pontos de fome ÷ 2, arredondado para cima. O bolo vale 6.
- Uma operação leva 50 ticks × valor da comida, consome uma comida e tantas `tin_can` quanto o valor, e faz o mesmo número de `filled_tin_can`.
- Precisa dessas latas no espaço de latas e de lugar na saída. O ensopado de cogumelo deixa a tigela na entrada quando é o último.
- Pausa e volta ao zero como o ciclo comum: sem energia o progresso fica, sem trabalho volta a 0. Não tem melhorias.
- O pó de redstone é consumido com trabalho e carga menor ou igual a 600, e soma o teto inteiro, 631. Na mesma condição, uma bateria SU soma 1000 e é consumida, e um item elétrico que fornece energia, de nível 1, é descarregado até o espaço que falta, como consumidor de nível 1 e com o limite do item. O espaço de baixo aceita só esses itens e o pó.
- Diferenças do ciclo comum, mantidas: a operação só termina se ainda houver trabalho no começo do tick, e o tick que termina a última comida ainda acende a máquina e gasta 1 EU (ela se apaga e zera no tick seguinte). Por isso o código tem a sua própria regra (`CannerRule`) em vez de `ProcessCycle`.

Conta: uma comida de valor 3 (o pão, 5 pontos de fome) leva 3 × 50 = 150 ticks de trabalho e termina no 151º tick.

### Modo de combustível

- Mesma energia: armazenamento 600, 1 EU por tick, o mesmo espaço de baixo. Um enchimento leva 600 ticks de trabalho.
- Itens de combustível, no espaço de comida, e o que cada um soma ao combustível juntado: célula de combustível de carvão (`coalfuel_cell`) 2548, célula de biocombustível (`biofuel_cell`) 868. Com combustível já juntado, três reforços: pó de redstone soma 20 % do juntado, pó de glowstone 30 %, pólvora 40 %, cada um arredondado para baixo. Sem combustível juntado, um reforço vale 0 e a máquina não trabalha com ele.
- Trabalha enquanto o item do espaço de comida vale mais que 0 e a saída está vazia. A cada 100 ticks de trabalho (100, 200 … 500) consome um item e soma o valor dele; no 600º consome o sexto e termina: seis itens por enchimento.
- No fim, com a lata vazia, uma lata sai do espaço de latas e a saída recebe uma lata cheia (`filled_fuel_can`) com o combustível juntado como valor. Com o jetpack, ele sai do espaço de latas e vai para a saída com o combustível somado ao que já tinha, no máximo 18000. O combustível juntado volta a 0 e o progresso também.
- Sem item de combustível (ou com a saída ocupada) a máquina para mas guarda o progresso e o combustível juntado; volta de onde parou quando o item chega. Sem energia, também pausa, com uma mania do original mantida: se a energia acaba exatamente num múltiplo de 100 (100, 200 … 500), o progresso fica parado nesse número e a cada tick seguinte mais um item é consumido e somado, até a energia voltar ou os itens acabarem. Conta: 200 EU, uma célula de carvão e cinco de biocombustível: o progresso para em 200 e, nos ticks 201 a 205, as cinco células de biocombustível são consumidas uma por tick, 6888 juntados sem lata cheia. Trocar a lata ou o jetpack por outra coisa zera os dois.
- Como no modo de comida, a decisão de trabalhar é lida uma vez no começo do tick: o tick que consome o último item ainda trabalha e gasta 1 EU, e a máquina para no seguinte.

Contas (passos do original): seis células de carvão dão uma lata de 6 × 2548 = 15288 no 601º tick, com os 600 EU de uma carga cheia. Carvão, redstone, glowstone e três pólvoras: 2548 → 3057 → 3974 → 5563 → 7788 → 10903. Um jetpack com 1000 e seis células de biocombustível sai com 1000 + 5208 = 6208. Duas células e nada mais: o progresso para em 201 com 3416 juntados.

O jetpack elétrico não entra no espaço de latas. O jetpack sai como um item novo, como no original: só o combustível passa, o modo de flutuar volta desligado. No original o combustível no limite podia passar 2 do máximo; aqui para em 18000.

### Modo de espuma

Recarrega a mochila CF com bolinhas de espuma de construção (`cf_pellet`).

- Mesma energia dos outros modos: armazenamento 600, 1 EU por tick, o mesmo espaço de baixo.
- A mochila vai no espaço de latas e as bolinhas no espaço de comida. Uma operação leva 50 ticks de trabalho, consome uma bolinha e tira 2 do dano da mochila (o dano conta as bolinhas gastas: 0 é cheia, 259 vazia).
- Trabalha enquanto a mochila tem dano maior que 2, há bolinha na entrada e a saída está vazia. Depois de cada bolinha, a mochila continua no espaço de latas e a próxima operação começa no mesmo tick; ela passa para a saída quando as bolinhas acabam ou quando o dano fica em 1 ou menos. Uma mochila com dano 1 ou 2 não é recarregada.
- Pausa e volta ao zero como no modo de comida: sem energia o progresso fica, sem bolinha (ou sem mochila) volta a 0. O tick que termina a última operação ainda acende a máquina e gasta 1 EU.
- Só a mochila CF. O pulverizador de espuma (`cf_sprayer`) não entra nesse modo, como no original: ele é recarregado pela receita do anel de bolinhas.

Contas (passos do original): com 600 EU, uma bolinha numa mochila com dano 100 a deixa em 98 e a manda para a saída no 51º tick, com 549 EU sobrando. Três bolinhas numa mochila vazia (259): 253, na saída no 151º tick. Uma mochila com dano 7 e 10 bolinhas sai com dano 1 depois de 3 bolinhas, no 151º tick, e sobram 7. Uma mochila vazia com energia à vontade gasta 129 bolinhas e sai com dano 1 no 6451º tick.

No mundo (`canning_machine`, cai como `machine_block`):

- **Valor da comida.** Os pontos de fome vêm do componente de comida do item (`food`). O bolo não tem esse componente: o valor 6 é uma constante (`CannerRule.CAKE_FOOD_VALUE`), lida pelo bloco quando o item é o bolo. Um item de valor 0 não entra no espaço de comida, a não ser um dos itens do modo de combustível (as duas células, pó de redstone, pó de glowstone, pólvora), que entram sempre.
- **Sobra.** Uma comida com sobra de receita segue a regra de "Sobra de receita" (o frasco de mel). Uma comida que deixa um recipiente ao ser comida (os ensopados deixam a tigela) deixa o recipiente da mesma forma: no espaço quando era a última, senão em cima do bloco (só acontece com um ensopado que empilhe, nenhum do jogo empilha). O original só conhecia o ensopado de cogumelo; os ensopados e a sopa que vieram depois seguem a mesma regra.
- **Espaços na tela** (176 × 166): comida 0 (69, 17), espaço de baixo 1 (30, 45), saída 2 (119, 35, só retira), latas 3 (69, 53, só `tin_can`, `fuel_can`, `jetpack` e `cf_pack`; o espaço de comida aceita também `cf_pellet`). Acima do espaço de baixo, o medidor de carga mostra carga ÷ 600 (o trabalho de 12 pontos de valor, como no original); a barra entre a comida e a saída enche com o progresso ÷ ticks da comida que está no espaço, no modo de combustível com o progresso ÷ 600 e no de espuma com o progresso ÷ 50. O original não tem medidor do combustível juntado. Shift-clique: a lata de combustível e o jetpack vão para o espaço de latas; o pó de redstone vai primeiro para o espaço de baixo e o que sobra para o de comida.
- **Funis.** Cima: comida; baixo: latas; o lado à esquerda da frente (olhando para a frente): espaço de baixo; os outros três lados: saída.
- **Salvo:** `energy`, `progress`, `fuel_quality` (o combustível juntado; um mundo salvo antes lê 0) e os espaços.
- **Aparência.** Os quadros originais: na frente, um bico sobre uma abertura escura; trabalhando, muda só a ponta do bico.
- **Receita:** "TCT" / "TMT" / "TTT", T lingote de estanho (`c:ingots/tin`), C `electronic_circuit`, M `machine_block`.

## Eletrolisador

Não recebe nem emite EU pela rede: trabalha com um bloco de armazenamento vizinho.

- Taxa por tick: 2 EU com a BatBox, 8 com o MFE, 32 com o MFSU.
- Com o armazenamento em 70 % ou mais, uma `water_cell` na entrada e lugar na saída, tira a taxa do armazenamento e guarda dentro de si; a cada 20000 EU guardados, uma célula de água vira uma `electrolyzed_water_cell`.
- Com o armazenamento em 30 % ou menos: se tem energia guardada, devolve até a taxa por tick; se não tem e há célula eletrolisada (e lugar para a célula de água), desfaz uma célula e ganha 12000 + 2000 × nível do armazenamento (14000 com a BatBox, 16000 com o MFE, 18000 com o MFSU).
- Entre 30 % e 70 % fica parado. Os limites são a razão carga ÷ capacidade comparada com 0,7 e 0,3: a BatBox (40000) começa a ceder em 28000 e a receber em 12000.
- Fica aceso nos ticks em que move energia ou faz ou desfaz uma célula.
- A energia guardada é salva com o bloco. O original a guardava num inteiro de 16 bits (até 32767). O maior valor que ela alcança é 20000 + taxa − 1 = 20031 com o MFSU, logo antes de virar célula; nunca passa do limite, e o resultado visível é o mesmo de um inteiro comum: uma célula a cada 20000 EU tirados do armazenamento, com a sobra guardada para a próxima.
- Assim, a energia tirada do armazenamento é sempre 20000 × células feitas + energia guardada.

No mundo (`electrolyzer`, cai como `machine_block`):

- **Vizinho.** O eletrolisador não é nó da rede de EU. A cada tick ele procura um bloco de armazenamento (BatBox nível 1, MFE nível 2, MFSU nível 3) encostado nele, nesta ordem: embaixo, em cima, oeste, leste, norte, sul; usa o primeiro que achar. O original refazia essa busca a cada 16 ticks (com uma fase sorteada por bloco) e guardava o achado entre uma busca e outra; aqui a busca é a cada tick, então colocar ou tirar o armazenamento vale no tick seguinte. Sem armazenamento encostado ele fica apagado (o original deixava a aparência como estava). Um vizinho num chunk não carregado não conta.
- **Espaços na tela** (176 × 166): células de água 0 (53, 35, só `water_cell`), células eletrolisadas 1 (112, 35, só `electrolyzed_water_cell`; aceita também do jogador, para devolver energia). A seta entre elas enche com a energia guardada ÷ 20000.
- **Funis.** Baixo: células eletrolisadas; os outros cinco lados: células de água.
- **Item.** Não mostra entrada máxima: o eletrolisador não recebe pacote.
- **Salvo:** `energy` (a energia guardada) e os espaços.
- **Aparência.** Os quadros originais: a frente é igual aos outros três lados, cada um com um tubo vertical cujo traço fica vermelho trabalhando.
- **Receita:** "c c" / "cCc" / "EME", c `copper_cable` (cabo de cobre isolado), C `electronic_circuit`, E `empty_cell`, M `machine_block`.

## Fabricador de massa

- Teto 1100000, entrada máxima 512. Um pacote acima de 512 destrói o bloco com uma explosão de força 15.
- Pede energia enquanto não recebe sinal de redstone e a carga está abaixo do teto.
- Sem sinal e com energia: com o amplificador abaixo de 1000 e uma `scrap` no espaço de sucata, a sucata vira 5000 de amplificador; com 1000000 EU e lugar na saída, faz uma `uu_matter` e gasta 1000000.
- Cada pacote recebido tira do amplificador o menor entre o pacote e o amplificador e soma à carga o pacote mais 5 × isso.
- Aparência e som: parado (com sinal de redstone ou sem energia), trabalhando, e trabalhando com amplificador (amplificador acima de 0 no começo do tick).

Contas, com um pacote de 512 por tick e a saída vazia:

- Sem sucata: 1000000 ÷ 512 arredondado para cima = 1954 pacotes (1953 dão 999936, 1954 dão 1000448); a UU-matter sai no tick desse último pacote.
- Com sucata sempre à mão: o primeiro pacote chega com a máquina vazia, antes de ela ler a primeira sucata, e vale só 512; cada pacote seguinte vale 512 + 5 × 512 = 3072, porque o amplificador é reposto (5000 por sucata) sempre que cai abaixo de 1000 e nunca fica abaixo de 512 na hora do pacote. São 1 + ⌈(1000000 − 512) ÷ 3072⌉ = 1 + ⌈999488 ÷ 3072⌉ = 327 pacotes, perto de seis vezes menos.

No mundo (`mass_fabricator`, cai como `advanced_machine_block`):

- **Explosão.** O pacote acima de 512 tira o bloco sem que ele caia (o conteúdo se espalha, como em qualquer contêiner) e faz a explosão do IC2 (`industrialcraft-2-explosivos.md`) no lugar dele, com força 15 e taxa de queda 0,01: a mesma explosão das outras máquinas, com a força e a taxa próprias do fabricador.
- **Sinal de redstone:** qualquer vizinho energizado. Com sinal, não pede energia, não lê sucata e não faz UU-matter.
- **Aparência:** o bloco tem três estados, pelas propriedades `active` e `scrap`: parado (`active` falso; `scrap` é sempre falso parado), trabalhando (`active`) e trabalhando com amplificador (`active` e `scrap`). Os quadros originais são dois, e os dois estados de trabalho são iguais: na frente, um painel com setas verdes em círculo, o mesmo parado e trabalhando; nas costas e nos lados, um tubo vertical que ganha um traço escuro trabalhando.
- **Espaços na tela** (176 × 166): sucata 0 (114, 54, só `scrap`), saída 1 (114, 18, só retira). À esquerda, "Progresso:" e a carga em porcentagem de 1000000 (carga × 100 ÷ 1000000, no máximo 100); enquanto o amplificador passa de 0, "Amplificador:" e o valor dele.
- **Funis.** Baixo: sucata; cima e os quatro lados: saída. Como no original (lá a sucata entrava por baixo, por cano). Um funil do jogo não enche nada por baixo, então a sucata vem à mão, por vagonete com funil ou por cano de outro mod; o mesmo vale para o espaço de baixo das outras máquinas.
- **Som:** trabalhando, toca em laço `mass_fab_loop`; trabalhando com amplificador, toca também, por cima, o laço `mass_fab_scrap_solo`; parado, nada. Como as outras máquinas, o cliente liga e desliga os laços pelo estado do bloco (`Ic2Sounds.blockLoop`).
- **Salvo:** `energy`, `amplifier` e os espaços.
- **Sem receita** nesta execução: a do 1.95b pede o cristal lapotron (ver "Adiado"). O bloco está na aba criativa.

## Rótulo do nível de tensão

Só rótulo, para dicas de item e telas; nenhuma regra lê o rótulo (`docs/design/energia.md`, decisão 3). As faixas são as dos três transformadores.

| Pacote (EU) | Nível | Id |
|---|---|---|
| 1 a 32 | baixa | `low` |
| 33 a 128 | média | `medium` |
| 129 a 512 | alta | `high` |
| acima de 512 | extrema | `extreme` |

## Adiado para outras execuções

| O quê | Execução |
|---|---|
| Outros amplificadores do fabricador de massa. No 1.95b, a lista de amplificadores (item e valor) existe só como ponto de extensão para outros mods; nem o IC2 nem nenhum mod do FTB Retro SSP registra item nela, então a sucata é o único amplificador do modpack. Ninguém executa isto enquanto nenhum mod recriado registrar um | nenhuma |
