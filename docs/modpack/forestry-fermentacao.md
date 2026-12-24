# Forestry: fermentação (fermentador, alambique e espremedor)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`factory/MachineFermenter.java`, `factory/MachineDistillation.java`, `factory/MachineSqueezer.java`, `factory/PackagesFactory.java`, `Machine.java`, `TileMachine.java`, `utils/TankSlot.java` e os registros de `ForestryCore.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: `FermenterRule`, `StillRule` e `SqueezerRule`, no pacote `com.goodoldtimes.forestry.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo. Itens e fluidos são ids em texto. Compartimentos, recipientes, receitas e sorteio entram pela interface `Host` de cada regra; os tanques são o `BiogasEngineRule.Tank` dos motores (vazio ou com o mesmo fluido, até a capacidade).

A cadeia: maçãs e sementes viram suco e óleo no espremedor; mudas, trigo, cacto, cana ou cogumelos com um líquido viram biomassa no fermentador; a biomassa vira biocombustível no alambique.

## O que as três têm em comum

- **Atualização** (`update()`), uma vez por tique do servidor, sem gastar MJ: recipientes e busca de receita.
- **Passo de trabalho** (`work()`): roda quando o reservatório de MJ tem a energia de ativação. Se a regra responde que trabalhou, a máquina gasta exatamente essa energia; se responde que não, nada é gasto.
- **Despejar um recipiente** no tanque: só quando o conteúdo inteiro (1000 unidades) cabe. Um balde deixa o balde vazio; uma lata ou cápsula é consumida. Um por tique.
- **Encher um recipiente** com o tanque de produto: precisa de 1000 unidades no tanque e da saída vazia ou com o mesmo item abaixo do limite da pilha. Um por tique.
- **Automação:** a regra dos canos do original vale para todas as faces. A saída entrega um item por vez.

| | MJ mínimo | MJ máximo | Ativação (gasto por passo) | Capacidade |
|---|---|---|---|---|
| fermentador | 5 | 80 | 80 | 500 |
| alambique | 1 | 90 | 18 | 100 |
| espremedor | 5 | 25 | 25 | 100 |

## Fermentador

Transforma um recurso vegetal mais um líquido em biomassa, gastando adubo. Dois tanques de 10000: recurso e produto.

| Compartimento | Uso |
|---|---|
| 0 | recurso |
| 1 | adubo (o combustível da máquina) |
| 2 | recipiente cheio de produto (saída) |
| 3 | recipiente vazio |
| 4 | recipiente cheio de líquido de receita |

**Adubos** (`FermenterRule.FUELS`): cada unidade dá um número de passos e diz quanto cada passo fermenta.

| Item | Unidades por passo | Passos |
|---|---|---|
| `forestry_fertilizer` | 56 | 200 |
| `compost` | 48 | 250 |
| `mulch` | 48 | 250 |

**Atualização:** o recipiente do compartimento 4 despeja no tanque de recurso se o líquido dele serve a alguma receita; depois, o recipiente do compartimento 3 é enchido com o produto, para o 2.

**Passo de trabalho**, o primeiro caso que servir:

1. **Sem lote em andamento:** procura a receita do recurso (0) com o líquido do tanque, que precisa ter pelo menos 1 unidade. Achou: o tempo de fermentação recebe o valor da receita, 1 recurso é gasto, e o passo valeu. Não achou: os tempos zeram e nada é gasto.
2. **Com lote, adubo queimando, líquido no tanque e produto abaixo de 10000:** 1 passo de adubo é gasto. Saem do tanque as unidades por passo (ou o que restar) e o mesmo número sai do tempo de fermentação; entram no produto essas unidades vezes o modificador da receita, arredondadas, com corte em 10000. Quando o tempo chega a 0 ou menos, o lote acabou.
3. **Com lote e sem adubo queimando:** gasta 1 adubo do compartimento 1 e anota os passos e as unidades dele; o passo valeu. Sem adubo, nada é gasto.
4. **Resto** (adubo queimando, mas tanque de recurso vazio ou produto cheio): espera, sem gastar.

Passo a passo de uma muda (valor 800), contando o passo que pega a muda e o que pega o adubo:

| Adubo | Líquido | Passos | Líquido gasto | Biomassa | Passos de adubo que sobram |
|---|---|---|---|---|---|
| fertilizante | água | 17 | 840 | 840 | 185 |
| fertilizante | suco de maçã | 17 | 840 | 1260 | 185 |
| composto ou palhada | água | 19 | 816 | 816 | 233 |
| composto ou palhada | suco de maçã | 19 | 816 | 1224 | 233 |

**Canos e automação:** um item entra no primeiro compartimento que serve, nesta ordem: adubo no 1, recurso de alguma receita no 0, recipiente vazio no 3, recipiente cheio de líquido de receita no 4; outra coisa é recusada. Sai só do 2. Canos de líquido enchem o tanque de recurso (só líquido de receita) e esvaziam o de produto.

## Alambique

Destila biomassa em biocombustível. Dois tanques de 10000: recurso e produto.

| Compartimento | Uso |
|---|---|
| 0 | recipiente cheio de produto (saída) |
| 1 | recipiente vazio |
| 2 | recipiente cheio de líquido de receita |

Uma receita diz o líquido e as unidades de entrada e de saída de **um passo**, e um tempo em passos. O lote inteiro é o tempo vezes a entrada.

**Atualização:** o recipiente do 2 despeja no tanque de recurso (só líquido de entrada de receita), o recipiente do 1 é enchido para o 0 e a receita do líquido do tanque é procurada de novo.

**Passo de trabalho:**

1. **Com lote em andamento e receita:** a contagem desce as unidades de entrada de um passo e o produto ganha as de saída, com corte em 10000.
2. **Sem lote, com receita:** se a saída de um passo cabe no tanque de produto e o tanque de recurso tem o lote inteiro, o lote sai do tanque de uma vez e vira a contagem. O passo valeu.
3. **Senão:** nada é gasto.

Passo a passo: 1000 de biomassa (um balde) dão **300 de biocombustível em 101 passos** (1 para pegar o lote, 100 de destilação). Com 999 nada começa; 2500 dão dois lotes (600 em 202 passos) e sobram 500.

**Canos e automação:** recipiente cheio de líquido de entrada vai para o 2, recipiente vazio para o 1, o resto é recusado. Sai só do 0. Canos de líquido enchem o tanque de recurso (só líquido de entrada) e esvaziam o de produto.

## Espremedor

Espreme itens em líquido, com chance de um resto. Um tanque de 10000, só de produto.

| Compartimento | Uso |
|---|---|
| 0 a 8 | ingredientes |
| 9 | resto (saída) |
| 10 | recipiente vazio |
| 11 | recipiente cheio (saída) |

Uma receita tem de 1 a 9 ingredientes com quantidades, um tempo em passos, um líquido com quantidade e, opcionalmente, um resto com chance de 0 a 100 %. Ela serve quando **cada ingrediente está, na quantidade pedida, em uma única pilha** dos nove compartimentos, em qualquer posição: duas pilhas de 1 não valem por uma de 2.

**Atualização:** a receita é procurada; se mudou, a contagem recomeça do tempo da nova (0 sem receita). Depois o recipiente do 10 é enchido para o 11.

**Passo de trabalho:**

1. Um produto que ficou pendente é tentado primeiro: o líquido (entra o que couber; o resto do líquido continua pendente) e, se o líquido não terminou de entrar agora, o item que sobrou. Se ainda há algo pendente, nada é gasto.
2. Sem receita, ou com a contagem em 0, nada é gasto.
3. A contagem desce 1. Acima de 0, o passo valeu e nada mais acontece.
4. Em 0: o líquido fica pendente; o resto também, se um sorteio de 0 a 99 fica abaixo da chance; os ingredientes são gastos; a receita é procurada de novo e a contagem recomeça; os pendentes são tentados. O passo valeu.

Por tentativa, se o líquido terminou de entrar, o item espera a tentativa seguinte (o próximo passo), o que não custa um passo a mais.

Passo a passo: duas maçãs são 20 passos. Com 9900 no tanque, a primeira maçã enche o tanque, deixa 100 unidades pendentes e a máquina para depois de 10 passos, até alguém tirar líquido.

**Tela:** a barra de progresso mostra o que já passou da contagem na proporção do tempo da receita; sem receita (tempo 0), nada é desenhado.

**Canos e automação:** recipiente vazio vai para o 10; qualquer outro item, para os compartimentos 0 a 8. Sai primeiro do 11 e, com ele vazio, do 9. Canos de líquido só esvaziam o tanque.

## Receitas

**Fermentador** (25: oito recursos, cada um com três líquidos, dão biomassa; a melada dá hidromel):

| Recurso | Valor |
|---|---|
| `#minecraft:saplings` | 800 |
| `minecraft:cactus` | 200 |
| `minecraft:sugar_cane` | 200 |
| `minecraft:brown_mushroom` | 200 |
| `minecraft:red_mushroom` | 200 |
| `minecraft:wheat` | 100 |
| `good-old-times:plantball` | 400 |
| `good-old-times:compressed_plants` | 500 |

| Líquido | Modificador |
|---|---|
| `minecraft:water` | 1,0 |
| `good-old-times:apple_juice` | 1,5 |
| `good-old-times:honey` | 1,5 |

**Alambique** (1): por passo, 10 de biomassa viram 3 de biocombustível; tempo 100.

Melada (`honeydew`, valor 500) só com mel, modificador 1,0, vira hidromel em vez de biomassa.

**Espremedor** (36, todas com tempo 10; aqui, as que não são de abelha):

| Ingrediente | Líquido | Resto |
|---|---|---|
| `minecraft:apple` | 200 de suco de maçã | palhada, 40 % |
| `#c:seeds` | 100 de óleo de sementes | nenhum |
| `minecraft:cactus` | 500 de água | nenhum |
| cada uma das nove latas cheias (`forestry_can_<líquido>`) | 1000 do líquido dela | lingote de estanho, 5 % |
| `good-old-times:water_cell`, `good-old-times:lava_cell` | 1000 de água ou de lava | lingote de estanho, 5 % |

As de gota de mel, melada, fósforo com pedregulho, areia ou terra (lava) e as cápsulas cheias de cera e refratárias estão em `forestry-produtos.md` § Espremedor; as duas plantas e as duas células do IndustrialCraft 2, em `forestry-integracoes.md`.

## Campos

O que cada máquina salva e a chave do original. Além destes, a máquina salva o reservatório de MJ e os compartimentos (`Items`). Um tanque guarda o fluido (`liquidId`) e as unidades (`quantity`); o fluido é salvo mesmo com o tanque em 0, porque o alambique em meio a um lote acha a receita por ele.

| Máquina | Campo da regra | Chave do original |
|---|---|---|
| fermentador | `fermentationTime` | `FermentationTime` |
| fermentador | `fermentationTotalTime` | `FermentationTotalTime` |
| fermentador | `fuelBurnTime` | `FuelBurnTime` |
| fermentador | `fuelTotalTime` | `FuelTotalTime` |
| fermentador | `fuelCurrentFerment` (unidades por passo do adubo queimando) | `FuelCurrentFerment` |
| fermentador | `batch().modifier()` (modificador da receita do lote) | nenhuma: o original não salvava (aqui `BatchModifier`) |
| fermentador | `batch().product()` (fluido que o lote produz) | nenhuma: o original não salvava (aqui `BatchProduct`) |
| fermentador | `resourceTank` | `ResourceTank` |
| fermentador | `productTank` | `ProductTank` |
| alambique | `distillationTime` | `DistillationTime` |
| alambique | `distillationTotalTime` | `DistillationTotalTime` |
| alambique | `resourceTank` | `ResourceTank` |
| alambique | `productTank` | `ProductTank` |
| espremedor | `recipeId` (id da receita da contagem) | nenhuma: o original não salvava (aqui `RecipeId`) |
| espremedor | `productionTime` | `ProductionTime` |
| espremedor | `timePerItem` | `TimePerItem` |
| espremedor | `pendingLiquid` | `PendingLiquids` (lista; aqui um só, `PendingLiquid`) |
| espremedor | `pendingRemnant` | `PendingRemnants` (lista; aqui um só, `PendingRemnant`) |
| espremedor | `productTank` | `ProductTank` |

Todos começam em 0 ou vazios. As listas de pendentes do original nunca têm mais de um elemento (um ciclo novo só termina com as duas vazias), por isso a regra guarda um de cada.

O valor da receita do lote não tem campo próprio: é o `fermentationTotalTime`. Sem lote em andamento, o modificador e o produto não são salvos.

Depois de carregar o mundo, o alambique e o espremedor passam um tique parados, achando a receita de novo; os passos que faltam não mudam.

## Diferenças e manias

Manias do original mantidas:

- **O último passo fermenta inteiro.** O fermentador dá o produto de um passo cheio mesmo quando o valor da receita ou o líquido do tanque já não chega a um passo: uma muda de valor 800 rende 840 com fertilizante, e 100 de água rendem 112 de biomassa.
- **Adubo gasto à toa.** Com um lote em andamento, o fermentador pega um adubo novo mesmo com o tanque de recurso vazio ou o de produto cheio.
- **Produto perdido no tanque cheio.** No fermentador e no alambique, o que passa de 10000 some. O alambique só confere se cabe a saída de um passo antes de pegar o lote inteiro: com 9997 de biocombustível, um lote de 1000 de biomassa rende 3.
- **Cada ingrediente em uma pilha só.** É a regra do original: o espremedor não soma pilhas, então um ingrediente dividido em pilhas menores que a quantidade pedida não serve. Nas receitas atuais, todas de 1 item, não aparece.
- **Ingrediente gasto a mais no espremedor.** Com uma receita que pede 2 de um item, uma pilha de 1 antes de uma de 2 perde as duas (3 itens). Nenhuma receita atual pede mais de 1.

Diferenças:

- **O lote do fermentador continua ao recarregar.** O lote em andamento é salvo e termina nos passos que faltavam, sem gastar outro recurso. O original não o salvava: depois de carregar o mundo, gastava outro recurso e recomeçava o tempo (decisão do dono do projeto, 2026-12-15, para as oito máquinas). O alambique já continuava de onde parou no original.
- **O espremedor continua a contagem ao recarregar.** O id da receita é salvo com a contagem: se a mesma receita ainda serve, ela termina nos passos que faltavam; se mudou, recomeça do tempo da nova. O original sempre recomeçava (mesma decisão).
- **Qualquer recipiente do líquido serve.** O compartimento de recipiente cheio do fermentador e o do alambique esvaziam qualquer item que guarda um líquido de receita e dá exatamente um balde, não só os da tabela do Forestry, e canos e funis também os põem lá (decisão D4 do dono do projeto, 2026-12-22; regras em `forestry-liquidos.md`, § Diferenças e manias).
- **Compartimentos de saída só entregam.** O produto do fermentador, o do alambique e os dois do espremedor não aceitam nada à mão; os do original aceitavam qualquer item.
- **Ordem das receitas.** Quando mais de uma receita serve, vale a primeira pelo id; o original usava a ordem de registro. Só aparece com ingredientes misturados no espremedor.
- **Recursos por etiqueta.** Qualquer muda (`#minecraft:saplings`) e qualquer semente (`#c:seeds`) servem; o original listava as quatro mudas e as três sementes da época (decisão do dono do projeto, 2026-12-14).
- **Resto em pilha.** Um resto de mais de um item só entra quando cabe inteiro na pilha; o original deixava a pilha passar do limite. Os restos atuais são de 1.
