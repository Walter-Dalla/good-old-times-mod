# IndustrialCraft 2: rede de EU

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.ic2.energy`, em Java puro (sem classe do jogo), testado sem abrir o jogo. As tabelas `CableType` (cabos), `StorageTier` (armazenamento) e `TransformerTier` (transformadores) são a fonte única dos números abaixo; a regra da rede fica em `EuNetwork`, a do armazenamento em `StorageBuffer` e a do transformador em `TransformerBuffer`. As receitas dos cabos e transformadores ficam em `Ic2Data.Recipes` e o que cada bloco deixa ao ser minerado em `Ic2Data.Loot`, no datagen do cliente.

Ver também, um documento por área do resto do IndustrialCraft 2: `industrialcraft-2-recursos.md` (seringueira, resina, borracha, urânio), `industrialcraft-2-materiais.md` (pós, lingotes, peças, células, caixa de sucata, receitas de bancada que cruzam as áreas, matéria UU, combustível), `industrialcraft-2-maquinas.md` (máquinas de processamento) e `industrialcraft-2-geradores.md` (geradores).

## Rede de EU

A tensão é o tamanho do pacote: um número inteiro de EU. Não existe um tipo de energia por nível; um bloco que recebe um pacote acima do seu limite explode (ver "Explosão e choque").

Cada bloco da rede é um nó, que pode ser fonte (emite EU), destino (recebe EU), condutor (cabo) ou fonte e destino ao mesmo tempo (armazenamento, transformador). Cada nó diz por quais faces emite e por quais aceita; dois nós vizinhos se ligam quando um emite pela face voltada para o outro e o outro aceita pela face oposta.

**Descoberta dos caminhos.** Na primeira vez que uma fonte emite, a rede procura, em largura a partir dela, todos os destinos que ela alcança, testando as seis faces na ordem baixo, cima, norte, sul, oeste, leste. Só a fonte e os cabos passam a energia adiante: um destino que não é cabo encerra o seu ramo. Cada cabo atravessado soma a sua perda por bloco à perda acumulada do caminho (no mínimo 0,0001 por cabo), uma soma por cabo, na ordem do caminho. Um cabo em que a perda acumulada chegaria a ser maior ou igual à saída máxima da fonte não é atravessado. Quando um bloco é alcançado por mais de um caminho, vale o de menor perda. Cada destino alcançado vira um caminho, com perda igual à acumulada (no mínimo 0,1), a face pela qual a energia entra nele, a lista de cabos do caminho e o menor de cada limite desses cabos. A lista de caminhos fica guardada até a rede mudar (um bloco colocado ou retirado perto de algum caminho).

**Emissão.** A fonte emite um pacote de `n` EU. Entram, na ordem da descoberta, os caminhos cujo destino está pedindo energia (destino que não pede não recebe nada), no máximo `n` caminhos. Cada caminho recebe uma parte inversamente proporcional à sua perda: parte = piso de (n ÷ soma dos inversos das perdas ÷ perda do caminho), arredondado antes em 5 casas decimais. Se a parte for maior que o piso da perda, o destino recebe a parte menos o piso da perda; o que ele devolver (por estar cheio) volta para a fonte. O que nenhum destino usou fica com a fonte.

A perda é somada cabo a cabo em ponto flutuante, como no original, e por isso dez cabos de 0,2 dão 1,9999999999999998 e não 2. Exemplos com uma fonte de 32 EU e cabo de cobre isolado (perda 0,2):

| Caminho | Perda | Chega ao destino |
|---|---|---|
| 4 cabos | 0,8 | 32 |
| 5 cabos | 1,0 | 31 |
| 10 cabos | 1,9999999999999998 | 31 |
| 11 cabos | 2,1999999999999997 | 30 |
| 64 cabos | 12,799999999999986 | 20 |
| 160 cabos | 31,99999999999992 | 1 |
| 200 cabos | 40 | nada: a perda passa da saída, não há caminho |
| fonte encostada no destino | 0,1 | 32 |

Bifurcação: um destino a 4 cabos e outro a 10, os dois pedindo energia. As partes são 22 e 9; o primeiro recebe 22, o segundo 9 − 1 = 8, e 1 EU fica na fonte. Com um pacote de 1 EU e dois destinos pedindo, só o primeiro descoberto entra na conta.

**Total conduzido.** Cada caminho soma o que de fato entregou. O total de um bloco é a soma dos caminhos que passam por ele ou terminam nele (e, para uma fonte, de todos os seus caminhos). Quando a rede refaz a descoberta de uma fonte, os totais dos caminhos dela voltam a zero, como no original.

## Cabos

| # | Id | Perda por bloco | Absorção da isolação | Ruptura do condutor | Espessura (/16) |
|---|---|---|---|---|---|
| 0 | `good-old-times:copper_cable` | 0.2 | 32 | 33 | 6 |
| 1 | `good-old-times:uninsulated_copper_cable` | 0.3 | 8 | 33 | 4 |
| 2 | `good-old-times:gold_cable` | 0.5 | 8 | 129 | 3 |
| 3 | `good-old-times:insulated_gold_cable` | 0.45 | 32 | 129 | 5 |
| 4 | `good-old-times:double_insulated_gold_cable` | 0.4 | 128 | 129 | 6 |
| 5 | `good-old-times:hv_cable` | 1.0 | 0 | 2049 | 6 |
| 6 | `good-old-times:insulated_hv_cable` | 0.95 | 128 | 2049 | 8 |
| 7 | `good-old-times:double_insulated_hv_cable` | 0.9 | 512 | 2049 | 10 |
| 8 | `good-old-times:quad_insulated_hv_cable` | 0.8 | 9001 | 2049 | 12 |
| 9 | `good-old-times:glass_fibre_cable` | 0.025 | 9001 | 513 | 4 |
| 10 | `good-old-times:ultra_low_current_cable` | 0.025 | 3 | 6 | 5 |
| 11 | `good-old-times:eu_detector_cable` | 0.5 | 9001 | 2049 | 8 |
| 12 | `good-old-times:eu_splitter_cable` | 0.5 | 9001 | 2049 | 8 |

Os nomes seguem os da 1.2.5: `copper_cable` é o cobre isolado, `uninsulated_copper_cable` o cobre nu, `gold_cable` o ouro nu, `hv_cable` o ferro nu (alta tensão), `ultra_low_current_cable` o de estanho. A ruptura da isolação é 9001 para todos os tipos.

- O cabo se liga a qualquer bloco de EU ao lado, por qualquer face.
- Dureza 0,2. Cai como item com qualquer ferramenta ou com a mão.
- Cabo queimado (condutor rompido) chia, solta fumaça e some sem deixar nada.
- **Cabo detector:** a cada 20 ticks compara a energia conduzida por ele com a leitura anterior; enquanto o total cresceu, fica ativo e dá sinal de redstone fraco em todas as faces.
- **Cabo divisor:** a cada 20 ticks confere se está recebendo sinal forte de redstone; com sinal forte sai da rede, sem sinal conduz normalmente.

Receitas (`Ic2Data.Recipes`; o teste `Ic2CableCraftingDataTest` confere as da ic2-machines, `Ic2DeferredRecipesDataTest` as que levam bateria ou cristal, `Ic2RecipeDataTest` todas). Fileiras da grade separadas por `/`; "sem forma" é receita sem posição. A borracha é `good-old-times:rubber`.

| Arquivo | Grade | Legenda | Resultado |
|---|---|---|---|
| `uninsulated_copper_cable` | `III` | I `#c:ingots/copper` | 6 `uninsulated_copper_cable` |
| `gold_cable` | `III` | I `#c:ingots/gold` | 12 `gold_cable` |
| `ultra_low_current_cable` | `III` | I `#c:ingots/tin` | 9 `ultra_low_current_cable` |
| `glass_fibre_cable` | `GGG/RDR/GGG` | G vidro, R redstone, D diamante | 4 `glass_fibre_cable` |
| `glass_fibre_cable_from_silver_ingot` | `GGG/SDS/GGG` | G `#c:glass_blocks/colorless`, S `#c:ingots/silver`, D `#c:gems/diamond` | 6 `glass_fibre_cable` |
| `copper_cable` | `RRR/CCC/RRR` | R borracha, C `#c:ingots/copper` | 6 `copper_cable` |
| `copper_cable_alt` | `RCR/RCR/RCR` | idem | 6 `copper_cable` |
| `insulated_gold_cable` | ` R /RIR/ R ` | R borracha, I `#c:ingots/gold` | 4 `insulated_gold_cable` |
| `hv_cable` | `III` | I `#c:ingots/refined_iron` | 12 `hv_cable` |
| `insulated_hv_cable` | ` R /RIR/ R ` | R borracha, I `#c:ingots/refined_iron` | 4 `insulated_hv_cable` |
| `eu_detector_cable` | ` C /RIR/ R ` | C `electronic_circuit`, R `#c:dusts/redstone`, I `quad_insulated_hv_cable` | 1 `eu_detector_cable` |
| `eu_splitter_cable` | ` R /ILI/ R ` | R `#c:dusts/redstone`, I `quad_insulated_hv_cable`, L alavanca | 1 `eu_splitter_cable` |
| `copper_cable_from_uninsulated_copper_cable` | sem forma | `uninsulated_copper_cable`, borracha | 1 `copper_cable` |
| `insulated_gold_cable_from_gold_cable` | sem forma | `gold_cable`, borracha | 1 `insulated_gold_cable` |
| `double_insulated_gold_cable` | sem forma | `insulated_gold_cable`, borracha | 1 `double_insulated_gold_cable` |
| `double_insulated_gold_cable_from_gold_cable` | sem forma | `gold_cable`, 2 borrachas | 1 `double_insulated_gold_cable` |
| `insulated_hv_cable_from_hv_cable` | sem forma | `hv_cable`, borracha | 1 `insulated_hv_cable` |
| `double_insulated_hv_cable` | sem forma | `insulated_hv_cable`, borracha | 1 `double_insulated_hv_cable` |
| `double_insulated_hv_cable_from_hv_cable` | sem forma | `hv_cable`, 2 borrachas | 1 `double_insulated_hv_cable` |
| `quad_insulated_hv_cable` | sem forma | `double_insulated_hv_cable`, borracha | 1 `quad_insulated_hv_cable` |
| `quad_insulated_hv_cable_from_insulated_hv_cable` | sem forma | `insulated_hv_cable`, 2 borrachas | 1 `quad_insulated_hv_cable` |
| `quad_insulated_hv_cable_from_hv_cable` | sem forma | `hv_cable`, 3 borrachas | 1 `quad_insulated_hv_cable` |
| `lv_transformer` | `PCP/ccc/PCP` | P `#minecraft:planks`, C `copper_cable`, c `#c:ingots/copper` | 1 `lv_transformer` |
| `mv_transformer` | ` C / M / C ` | C `copper_cable`, M `machine_block` | 1 `mv_transformer` |
| `hv_transformer` | ` c /CED/ c ` | c `copper_cable`, C `electronic_circuit`, E `mv_transformer`, D `energy_crystal` | 1 `hv_transformer` |
| `batbox` | `PCP/BBB/PPP` | P `#minecraft:planks`, C `copper_cable`, B `re_battery` | 1 `batbox` |
| `mfe` | `cCc/CMC/cCc` | c `copper_cable`, C `energy_crystal`, M `machine_block` | 1 `mfe` |
| `mfsu` | `LCL/LML/LAL` | L `lapotron_crystal`, C `advanced_circuit`, M `mfe`, A `advanced_machine_block` | 1 `mfsu` |

Na 1.95b os cabos de ferro com isolação simples, dupla e tripla são os nossos `insulated_hv_cable`, `double_insulated_hv_cable` e `quad_insulated_hv_cable` (tabela de cabos acima, linhas 6 a 8); os cabos detector e divisor levam o de isolação tripla. As formas da 1.95b com diamante industrial no lugar do diamante não foram escritas: o mod ainda não registra o diamante industrial, e a mesma forma com o diamante do jogo existe.

## Armazenamento

| Bloco | Id | Saída (EU por pacote) | Capacidade (EU) |
|---|---|---|---|
| BatBox | `good-old-times:batbox` | 32 | 40000 |
| MFE | `good-old-times:mfe` | 128 | 600000 |
| MFSU | `good-old-times:mfsu` | 512 | 10000000 |

- Emite só pela face de saída e recebe pelas outras cinco. A face de saída é a que ficou virada para o jogador na hora de colocar.
- Pede energia enquanto a carga está abaixo da capacidade.
- Recebe pacotes de até a própria saída; um pacote maior faz o bloco explodir. Mesmo cheio, ainda aceita pacotes até a carga chegar a capacidade + saída − 1, e devolve o resto.
- A cada tick, se a carga for maior ou igual à saída (e o modo de redstone permitir), emite um pacote do tamanho da saída e desconta o que a rede usou.
- Fica ativo (aparência acesa) quando está cheio.
- Dois espaços: o de cima carrega um item elétrico de nível até o do bloco (BatBox 1, MFE 2, MFSU 3); o de baixo descarrega um item elétrico que fornece energia, do mesmo nível no máximo, ou consome um pó de redstone por 500 EU ou uma bateria SU por 1000 EU, só quando o valor cabe inteiro. Regra completa em `industrialcraft-2-itens.md` § Espaços de carga. No shift-clique, um item elétrico vai primeiro para o espaço de cima. Funis alcançam o espaço de baixo pela face de baixo e o de cima pelas demais faces.
- Dureza 1,5; precisa de picareta para cair como item. Minerada, a BatBox cai como ela mesma; a MFE e a MFSU caem como um `machine_block` (a carga se perde), como na 1.95b.

Modos de redstone (o botão da tela passa para o seguinte e volta ao primeiro depois do último):

| Modo | Efeito |
|---|---|
| 0 | nada |
| 1 | dá sinal de redstone quando a carga é maior ou igual à capacidade |
| 2 | dá sinal quando a carga é maior que a saída e menor que a capacidade |
| 3 | dá sinal quando a carga é menor que a saída |
| 4 | não emite energia enquanto recebe sinal forte de redstone |
| 5 | como o 4, a não ser que esteja cheio |

O sinal forte é o de uma alavanca presa no próprio bloco ou de um pó de redstone que corre para dentro dele; uma tocha ao lado não conta.

## Transformadores

| Bloco | Id | Baixa (EU por pacote) | Alta (EU por pacote) | Buffer (EU) |
|---|---|---|---|---|
| Transformador LV | `good-old-times:lv_transformer` | 32 | 128 | 256 |
| Transformador MV | `good-old-times:mv_transformer` | 128 | 512 | 1024 |
| Transformador HV | `good-old-times:hv_transformer` | 512 | 2048 | 4096 |

- **Sem sinal de redstone, abaixa a tensão:** recebe pela face de saída (a virada para o jogador na colocação) e emite pelas outras cinco. A cada tick emite até quatro pacotes da baixa, enquanto houver carga para um pacote inteiro. Explode com pacote acima da alta, exceto o HV, que aceita qualquer tamanho.
- **Com sinal de redstone, eleva a tensão:** recebe pelas outras cinco faces e emite só pela face de saída. A cada tick emite um pacote da alta, se a carga já chegar a ela. Explode com pacote acima da baixa.
- Pede energia enquanto a carga está abaixo do buffer; aceita até buffer + alta − 1 e devolve o resto.
- Fica ativo (aparência acesa) enquanto eleva a tensão.
- Minerado, o transformador LV cai como ele mesmo; o MV e o HV caem como um `machine_block`, como na 1.95b.
- O transformador muda de modo com qualquer vizinho energizado (o teste fraco). Já o armazenamento e o cabo divisor só reagem a sinal forte: uma alavanca presa no bloco ou um pó de redstone que corre para dentro dele conta, uma tocha ao lado não.

## Explosão e choque

- **Explosão:** um bloco que recebe um pacote acima do seu limite é retirado sem deixar nada e faz a explosão do IC2 (`industrialcraft-2-explosivos.md`) com força 2,5 e taxa de queda 0,75.
- **Choque:** depois de cada entrega, se a energia entregue for maior que a absorção da isolação de algum cabo do caminho, quem estiver encostado nesse cabo leva choque igual à diferença (de vários cabos vale a maior diferença). Exemplos com uma fonte de 32 EU e um cabo até o destino: cabo de estanho, choque de 29; cobre nu, 24; cobre isolado, nenhum.
- **Isolação:** se a energia entregue chegar à ruptura da isolação, a isolação dos cabos com esse limite se rompe. Como a ruptura é 9001 para todos, isso não acontece com os blocos desta execução.
- **Cabo queimado:** se a energia entregue chegar à ruptura do condutor de algum cabo do caminho, todos os cabos do caminho com ruptura menor ou igual à energia queimam. Exemplos: 32 EU queimam o cabo de estanho (ruptura 6); 128 EU queimam o cobre isolado (ruptura 33) e ainda dão choque de 96.

## Adiado para outras execuções

| O quê | Execução |
|---|---|
| Cor do cabo (cabos de cores diferentes não se ligam), espuma, ligação com o luminador | ic2-devices |
| Receitas que levam ou fazem grade de ferro, cano de mineração, bomba (a receita da bomba espera o cano de mineração), magnetizador, moeda, espuma de construção, andaime e os blocos de metal (cobre, estanho, bronze, urânio), e as dos aparelhos de mundo, explosivos e blocos de construção | ic2-devices |
| Receita do capacete quântico (pede vidro reforçado), mochila CF (pacote de espuma) e o modo de espuma da enlatadora | ic2-devices |
| As quatro conquistas dos itens elétricos (montar o peitoral quântico, passar fome com o capacete quântico descarregado, matar o dragão com o laser de mineração, matar um creeper com a motosserra), com as outras conquistas do IC2 (ver `industrialcraft-2-armaduras.md` e `industrialcraft-2-ferramentas.md` § Adiado) | ic2-devices |
| Receitas das células de urânio e as do reator | ic2-reactor-crops |
| Célula de hidratação e bola de planta feita dos itens das plantações, e as receitas das plantações | ic2-reactor-crops |
