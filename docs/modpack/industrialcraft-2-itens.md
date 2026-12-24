# IndustrialCraft 2: itens elétricos e baterias

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/` (abaixo, `R`). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`. As ferramentas elétricas estão em `industrialcraft-2-ferramentas.md` e as armaduras em `industrialcraft-2-armaduras.md`; a rede de EU, o armazenamento e os transformadores em `industrialcraft-2.md`.

Código: a regra de carga fica no pacote `com.goodoldtimes.ic2.item`, em Java puro (sem classe do jogo), testada sem abrir o jogo: `ElectricSpec` é a ficha de um item elétrico (carga máxima, limite de transferência, nível, se fornece energia) e `ElectricRule` faz a conta de carregar e descarregar. O lado do jogo é `com.goodoldtimes.ic2.Ic2Electric`, o único que lê e escreve a carga de uma pilha; `Ic2ElectricItems` registra as baterias.

**O que é nosso e não do original.**

- **A carga é um componente de dados** do item (`good-old-times:charge`, um inteiro, salvo com a pilha e enviado ao cliente; sem o componente, a carga é 0). Na 1.2.5 ela ficava no NBT da pilha e o desgaste do item servia de barra (27 degraus). Aqui o desgaste não é usado: a barra do item mostra carga ÷ carga máxima, com o número exato, e o item não vira "quebrável" para reparo ou bigorna.
- **Uma só id para a bateria RE.** A 1.2.5 tinha duas (`itemBatREDischarged` vazia, empilhando até 16, e `itemBatRE` carregada, até 1) e trocava a id da pilha quando a carga cruzava 0. Aqui é uma id, `re_battery`: sem carga ela empilha até 16, com carga até 1 (o tamanho máximo da pilha é posto e tirado por pilha quando a carga cruza 0). Os cristais sempre empilham até 1.

Um tick é um tick do jogo (20 por segundo).

## Regra de carga

Lida em `R/ic2/common/ElectricItem.java`. Todo item elétrico tem quatro números: carga máxima, limite de transferência (o máximo que entra ou sai numa transferência), nível (1, 2 ou 3, o mesmo da tensão: baixa, média, alta) e se fornece energia (só as baterias, os cristais e as mochilas de bateria).

**Carregar** uma pilha com uma quantidade, vinda de uma fonte de certo nível, com ou sem o limite de transferência, e de verdade ou só simulando. Devolve quanto EU entrou.

1. Nada entra (devolve 0) quando o item não é elétrico, quando a quantidade é negativa, quando a pilha tem mais de um item ou quando o nível do item é maior que o nível da fonte.
2. A quantidade é cortada ao limite de transferência do item, a menos que o limite seja ignorado.
3. Depois, é cortada ao espaço que falta (carga máxima − carga).
4. Sem simular, a carga passa a ser carga + quantidade.

**Descarregar** é o espelho: as mesmas recusas do passo 1 (o nível do item maior que o da fonte também recusa), o mesmo corte ao limite, e o corte do passo 3 é à carga que o item tem. Devolve quanto EU saiu.

Exemplos com a bateria RE (10000, limite 100, nível 1):

| Situação | Pedido | Entra ou sai |
|---|---|---|
| Carregar, vazia, fonte de nível 1 | 500 | 100 (limite) |
| Carregar, vazia, limite ignorado | 500 | 500 |
| Carregar com 9950, limite ignorado | 500 | 50 (espaço) |
| Descarregar com 30, limite ignorado | 500 | 30 (carga) |
| Carregar o cristal lapotron (nível 3) com fonte de nível 2 | 500 | 0 |
| Pedido negativo | −5 | 0 |

**Pode usar** (`canUse`): a carga é maior ou igual à quantidade. Não puxa nada de ninguém.

**Usar** uma quantidade, com o jogador que segura o item (só no servidor):

1. Primeiro o item puxa energia das peças de armadura vestidas (ver abaixo).
2. Simula a descarga da quantidade inteira, sem nível e sem limite. Se não sair tudo, nada é gasto e o uso falha.
3. Saindo tudo, a quantidade é descontada de verdade, o item puxa energia das peças vestidas outra vez e o uso dá certo.

**Carga levada pela receita** (`R/ic2/common/AdvRecipe.java`). Toda receita de bancada do IC2 que tem um item elétrico como resultado faz o resultado nascer com a soma das cargas dos ingredientes elétricos, cortada à carga máxima dele (sem nível e sem limite): o cristal lapotron fica com a carga do cristal de energia usado; uma ferramenta feita com uma bateria RE carregada nasce carregada. Aqui isso é o tipo de receita `good-old-times:electric_shaped`: uma receita moldada com os mesmos campos da receita moldada do jogo, usada para todo resultado elétrico. Na 1.95b, um ingrediente elétrico também só servia com a id exata pedida (bateria RE vazia e carregada eram duas ids, por isso certas receitas existiam em dobro); com uma id só para a bateria, essa regra não tem efeito e não foi mantida: qualquer bateria, com qualquer carga, serve.

**Alimentação pela armadura vestida.** Para cada uma das quatro peças vestidas, na ordem pés, pernas, peito, cabeça: se a peça é elétrica, fornece energia e o nível dela é maior ou igual ao do item, ela dá ao item o que cabe nele (sem limite de transferência e sem nível), até o que ela tem. Na prática, a mochila de bateria ou de lapotron vestida enche a ferramenta da mão antes e depois de cada uso. Sem jogador, nada é puxado.

## Baterias

Valores em `R/mod_IC2.java:552-558`. As três recarregáveis fornecem energia (servem para descarregar em máquinas e armazenamento).

| Id | Carga máxima | Limite de transferência | Nível | Empilha |
|---|---|---|---|---|
| `re_battery` | 10000 | 100 | 1 | 16 sem carga, 1 com carga |
| `energy_crystal` | 100000 | 250 | 2 | 1 |
| `lapotron_crystal` | 1000000 | 600 | 3 | 1 |
| `single_use_battery` | — (não é elétrica) | — | — | 64 |

**Ícone pela carga.** As três recarregáveis têm cinco desenhos, do vazio ao cheio. No original, o desenho sai do desgaste da pilha (`R/ic2/common/ItemBattery.java`, a escolha pelo desgaste), e cada carga ou descarga grava nela 1 mais a carga que falta, medida em 25 degraus e arredondada para baixo (`R/ic2/common/ElectricItem.java:39` e `:78`). O desenho cheio vale com desgaste 1; o seguinte até 8, depois até 14, até 20, e daí em diante o vazio. Em carga: cheio acima de 96 % do máximo, depois acima de 68 %, de 44 % e de 20 %; com 20 % ou menos, o vazio (na bateria RE, 9601, 6801, 4401 e 2001 EU são os primeiros valores de cada desenho). A classe da bateria traz também uma versão da conta que arredonda para o mais próximo, que nada no mod chama: não é a que o jogador via. Aqui a conta usa a carga exata (`BatteryChargeProperty`). A bateria SU tem um desenho só.

**Bateria RE na mão** (`R/ic2/common/ItemBattery.java`). Clique direito com uma bateria RE que tem carga: ela passa pelos nove espaços da barra de atalhos, em ordem, pulando a si mesma. Para cada item elétrico achado, ela oferece até 2 × 100 = 200 EU (cortado à carga que tem) e o item recebe o que cabe, sem limite de transferência; o que entrou sai da bateria. As duas pontas recusam por nível: a bateria só dá a um item do mesmo nível que o dela (nível 1). No primeiro item que não recebe nada, a passagem para. Os cristais não fazem nada no clique direito. Uma pilha de várias baterias não é carregada (pilha maior que um), então nunca tem carga.

**Bateria de uso único** (bateria SU, `R/ic2/common/ItemBatterySU.java`). Não é item elétrico: não tem carga nem barra. Clique direito: 1000 EU são repartidos pelos itens elétricos da barra de atalhos, em ordem, pulando a própria pilha; cada item recebe o que cabe, como fonte de nível 1 e sem limite de transferência (um item de nível 2 ou 3 não recebe nada). Para quando os 1000 EU acabam. Se algum EU foi entregue, uma bateria da pilha é gasta; o que sobrou dos 1000 se perde. Nada entregue, nada gasto. Sem som: a 1.2.5 pedia ao jogo, a cada 32 usos, um som chamado "battery" que, ao que o código mostra, nenhum arquivo atendia (o arquivo de uso de bateria do jar é tocado pela bateria RE, ver "Sons").

## Espaços de carga

O que as máquinas fazem com os itens elétricos nos seus espaços. "Nível do bloco" é o nível de tensão dele.

**Armazenamento** (BatBox nível 1, MFE nível 2, MFSU nível 3; `R/ic2/common/TileEntityElectricBlock.java:100-133`). A cada tick:

1. **Espaço de cima (carga).** Com energia guardada e um item elétrico no espaço, o bloco carrega o item com toda a energia que tem, como fonte do seu nível e **com** o limite de transferência do item; a energia que entrou sai do bloco.
2. **Espaço de baixo (descarga).** Enquanto o bloco pede energia (cabe mais um pacote): se o item é elétrico e fornece energia, o bloco o descarrega até o espaço que falta, como fonte do seu nível e com o limite do item; se é um pó de redstone, ganha 500 EU, e se é uma bateria SU, 1000 EU, consumindo um item, só quando o valor inteiro cabe. Um item elétrico que não fornece energia fica parado.

**Geradores** (gerador a combustível, geotérmico, moinho de água, painel solar, moinho de vento; `R/ic2/common/TileEntityBaseGenerator.java:83`). Com carga, o espaço de carga carrega o item com o que o gerador tem, como fonte de nível 1 e com o limite do item, antes de o gerador emitir na rede.

**Máquinas** (`R/ic2/common/TileEntityElecMachine.java:71-94`). Quando a máquina consulta o espaço de baixo (as regras de quando estão em `industrialcraft-2-maquinas.md`): um item elétrico que fornece energia é descarregado até o espaço que falta na máquina, como fonte do nível da máquina e com o limite do item; um item elétrico que não fornece dá nada; um pó de redstone soma a energia de sempre; uma bateria SU soma 1000 EU e é consumida. Nível da máquina: macerador, extrator, compressor, fornalha elétrica e reciclador têm 1 + o número de melhorias de transformador; o forno de indução, 2; a enlatadora, 1.

**Quais itens cada espaço aceita** (`R/ic2/common/SlotCharge.java`, `SlotDischarge.java`).

| Espaço | Aceita |
|---|---|
| Carga (armazenamento, geradores) | item elétrico de nível menor ou igual ao do bloco (geradores: nível 1) |
| Descarga (armazenamento, forno de indução) | pó de redstone, bateria SU ou item elétrico que fornece energia, de nível menor ou igual ao do bloco |
| Descarga (macerador, extrator, compressor, fornalha elétrica, reciclador) | pó de redstone, bateria SU ou item elétrico que fornece energia, de qualquer nível (o nível só conta na descarga) |
| Descarga (enlatadora) | pó de redstone, bateria SU ou item elétrico que fornece energia, de nível 1 |

## Sons

O clique direito da bateria RE que passou carga para ao menos um item da barra toca o som de uso de bateria do IC2, uma vez, do servidor, no jogador; o clique que não passou nada é calado. O 1.95b trazia esse arquivo sem tocá-lo: o momento é escolha deste projeto, por decisão do dono (exceção dos arquivos em `docs/modpack/README.md`). Os cristais, o medidor e a bateria SU não fazem som.

## Receitas

As formas são as da 1.95b (`R/mod_IC2.java`). Ingredientes como em `industrialcraft-2-materiais.md` § Receitas de bancada: etiqueta `c:` quando existe uma com exatamente o item da 1.2.5, o próprio item nos demais casos. A forma com o diamante industrial (cristal de energia) não é escrita: o item não existe. Cada receita fica em `good-old-times:<arquivo>`; o teste `Ic2BatteriesDataTest` confere esta tabela.

Em linhas separadas por `/`, as fileiras da grade.

| Arquivo | Grade | Legenda | Resultado |
|---|---|---|---|
| `re_battery` | ` C /TRT/TRT` | C `copper_cable`, T `#c:ingots/tin`, R `#c:dusts/redstone` | 1 `re_battery` |
| `single_use_battery` | `C/R/D` | C `copper_cable`, R `#c:dusts/redstone`, D `#c:dusts/coal` | 5 `single_use_battery` |
| `single_use_battery_alt` | `C/D/R` | idem | 5 `single_use_battery` |
| `single_use_battery_from_hydrated_coal_dust` | `C/D/R` | C `copper_cable`, D `hydrated_coal_dust`, R `#c:dusts/redstone` | 8 `single_use_battery` |
| `single_use_battery_from_hydrated_coal_dust_alt` | `C/R/D` | idem | 8 `single_use_battery` |
| `energy_crystal` | `RRR/RDR/RRR` | R `#c:dusts/redstone`, D `#c:gems/diamond` | 1 `energy_crystal` |
| `lapotron_crystal` | `LCL/LDL/LCL` | L `#c:gems/lapis`, C `electronic_circuit`, D `energy_crystal` | 1 `lapotron_crystal` |

Uma bateria RE ou um cristal de energia como ingrediente vale com qualquer carga. As receitas de resultado elétrico (bateria RE, cristal de energia, cristal lapotron) são do tipo `good-old-times:electric_shaped` (ver "Carga levada pela receita"): o cristal lapotron nasce com a carga do cristal de energia usado. As da bateria SU, que não é elétrica, são receitas moldadas comuns.

## Adiado

| O quê | Execução |
|---|---|
| Forma do cristal de energia com o diamante industrial | quando o diamante industrial existir |

## Escolhas de fidelidade mantidas (dono, 2026-12-12)

O dono decidiu manter as onze como a 1.95b faz, sem mudança de código.

| # | O que o mod faz | Decisão | Especificação detalhada |
|---|---|---|---|
| 1 | O golpe do sabre nano ligado destrói as peças nano vestidas | mantida | `industrialcraft-2-ferramentas.md` |
| 2 | O jetpack a combustível gasta 13 voando e 10 flutuando, e o elétrico quase não perde força perto do teto | mantida | `industrialcraft-2-armaduras.md` |
| 3 | As ferramentas de bronze cavam e batem como as de ferro (351 usos, encantabilidade 13) | mantida | `industrialcraft-2-ferramentas.md` |
| 4 | O laser atravessa lava e some na água, sem explodir | mantida | `industrialcraft-2-ferramentas.md` |
| 5 | As botas de borracha agem em todo dano de queda da 26.4 | mantida | `industrialcraft-2-armaduras.md` |
| 6 | A chave inglesa funciona no modo aventura | mantida | `industrialcraft-2-ferramentas.md` |
| 7 | A motosserra tosquia com o som do jogo | mantida | `industrialcraft-2-ferramentas.md` |
| 8 | A bateria de uso único é silenciosa | mantida | este arquivo |
| 9 | Uma pilha de baterias RE vazias é aceita no espaço de carga e nunca carregada | mantida | `industrialcraft-2-maquinas.md` |
| 10 | A enlatadora sem energia consome um item de combustível por tick no passo de 100 ticks | mantida | `industrialcraft-2-maquinas.md` |
| 11 | Os momentos dos onze sons que a 1.95b não tocava ficam como estão até a conferência do dono (P-047) | mantida | este arquivo |
