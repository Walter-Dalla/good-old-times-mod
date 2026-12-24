# Forestry: líquidos, recipientes, engarrafadora e tanque de chuva

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`ForestryCore.java` e `plugins/PluginBuildCraft.java` para a tabela de recipientes, `Machine.java` para encher e esvaziar, `ItemLiquidContainer.java`, `config/ConfigureItems.java`, `factory/MachineBottler.java`, `storage/MachineRaintank.java`, `utils/TankSlot.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo. Itens e fluidos aparecem pelo id em texto. Cada máquina lê e muda o mundo só pela interface `Host` da sua regra. Os tanques são o `BiogasEngineRule.Tank` (ver `forestry-energia.md` § Motor a biogás). Quantidades em unidades: 1000 por balde, 81 gotas por unidade.

## Líquidos

Cinco líquidos novos, além da biomassa e do biocombustível da parte 1. Nenhum deles tem bloco no mundo nem balde próprio: existem só em tanques, canos e recipientes.

| Líquido | Id | Recipientes | Para que serve |
|---|---|---|---|
| óleo de sementes | `good-old-times:seed_oil` | lata e cápsulas | sai do espremedor; combustível do motor a biogás |
| suco de maçã | `good-old-times:apple_juice` | lata e cápsulas | sai do espremedor; líquido do fermentador |
| mel | `good-old-times:honey` | lata e cápsulas | líquido do fermentador; combustível do motor a biogás |
| hidromel | `good-old-times:mead` | garrafa de vidro (`short_mead`) | sai do fermentador; a engarrafadora o põe na garrafa (`forestry-equipamento.md`) |
| leite | `good-old-times:milk` | o balde de leite do jogo | combustível do motor a biogás |

## Recipientes

Três recipientes vazios, cada um com as suas versões cheias: a lata (`forestry_can`), a cápsula de cera (`wax_capsule`) e a cápsula refratária (`refractory_capsule`). Código: `LiquidContainers`, uma tabela imutável de 35 linhas. Todo recipiente guarda 1000 unidades.

| Cheio | Vazio | Líquido | Conta como balde |
|---|---|---|---|
| `minecraft:water_bucket` | `minecraft:bucket` | `minecraft:water` | sim |
| `minecraft:lava_bucket` | `minecraft:bucket` | `minecraft:lava` | sim |
| `minecraft:milk_bucket` | `minecraft:bucket` | `good-old-times:milk` | sim |
| `good-old-times:biomass_bucket` | `minecraft:bucket` | `good-old-times:biomass` | sim |
| `good-old-times:biofuel_bucket` | `minecraft:bucket` | `good-old-times:biofuel` | sim |
| garrafa de água (chave `minecraft:water_bottle`) | `minecraft:glass_bottle` | `minecraft:water` | sim |
| `good-old-times:forestry_can_<f>`, 9 linhas | `good-old-times:forestry_can` | ver abaixo | não |
| `good-old-times:wax_capsule_<f>`, 8 linhas | `good-old-times:wax_capsule` | ver abaixo, **menos lava** | não |
| `good-old-times:refractory_capsule_<f>`, 9 linhas | `good-old-times:refractory_capsule` | ver abaixo | não |
| `good-old-times:water_cell` | `good-old-times:empty_cell` | `minecraft:water` | não |
| `good-old-times:lava_cell` | `good-old-times:empty_cell` | `minecraft:lava` | não |
| `good-old-times:short_mead` | `minecraft:glass_bottle` | `good-old-times:mead` | sim |

O `<f>` e o líquido: `water` e `lava` são os do jogo; `biomass`, `biofuel`, `oil`, `fuel`, `seed_oil` e `honey` são `good-old-times:<f>`; `juice` é `good-old-times:apple_juice`.

`minecraft:water_bottle` não é um item: no jogo a garrafa de água é uma `minecraft:potion` com o conteúdo "água". Quem usa a tabela troca essa poção, e só ela, pela chave.

Os baldes de petróleo e de combustível do BuildCraft não estão na tabela: o original não os registrava no Forestry.

- **Esvaziar numa máquina** (`FactoryMachineBlockEntity.Slots.pour`): só quando as 1000 unidades cabem **inteiras** no tanque, que está vazio ou já tem o mesmo líquido. O recipiente que conta como balde deixa o vazio no lugar. Qualquer outro é gasto, um por vez, e **a lata ou cápsula vazia se perde**. Um recipiente fora da tabela também serve (ver § Diferenças e manias).
- **Encher num tanque** (`bottle`): precisa de 1000 unidades no tanque e de lugar na saída (vazia, ou com o mesmo recipiente cheio abaixo do limite da pilha). Saem 1000 unidades, um vazio é gasto e um cheio aparece na saída. Não custa energia. É o que fazem, um por tique, as máquinas com tanque de produto (`forestry-fermentacao.md`); a engarrafadora e o tanque de chuva têm regra própria, abaixo.
- **Encher no mundo:** lata ou cápsula vazia usada num bloco parado (fonte) de um líquido que ela aceita tira o bloco do mundo e vira uma cheia, no primeiro lugar do inventário do jogador vazio ou com a mesma. Sem lugar no inventário, nada acontece. Uma lata ou cápsula cheia não é despejada no mundo.
- **Beber:** lata e cápsulas de mel e de suco são bebidas: 32 tiques, 2 de fome e 0,2 de saturação, só com fome. O recipiente vazio não volta.

## Engarrafadora

Enche recipientes vazios com o líquido do seu tanque. Código: `BottlerRule`.

| | Valor |
|---|---|
| MJ por recebimento: mínimo, máximo | 5, 30 |
| MJ gastos por passo de trabalho | 30 |
| MJ guardados, no máximo | 100 |
| tanque | 10000 unidades |
| passos por recipiente | 5 (150 MJ); a lata de combustível do IndustrialCraft 2, 20 (600 MJ) e 2000 unidades |

Compartimentos: 0 recipientes vazios, 1 produto, 2 recipientes cheios que abastecem o tanque.

- **Tanque:** aceita qualquer líquido da tabela de recipientes, um de cada vez, também de um recipiente que não está nela. Canos enchem o tanque e não tiram nada dele.
- **A cada tique**, sem energia: o recipiente cheio do compartimento 2 é esvaziado no tanque (§ Recipientes); depois a máquina procura o que fazer com o recipiente do compartimento 0 e o líquido do tanque (pelo menos 1000 unidades). Quando a resposta muda (outro recipiente, outro líquido, acabou um dos dois), a contagem volta ao começo: 5 passos, ou 0 se não há o que encher.
- **Passo de trabalho**, só com energia. O passo que responde "não" não gasta MJ:
  1. Com um produto pendente: tenta pô-lo no compartimento 1. Responde "não", tendo conseguido ou não.
  2. Sem nada para encher: "não".
  3. Desconta um passo. Se ainda faltam passos: "sim".
  4. No último passo: o recipiente cheio fica pendente, sai um vazio do compartimento 0 e 1000 unidades do tanque, a contagem recomeça para o próximo e o pendente é tentado na hora no compartimento 1. "Sim".
- **Saída cheia:** a máquina só descobre que o compartimento 1 está ocupado depois de encher. O recipiente fica pendente e nada mais anda até ele sair.
- **Automação**, por qualquer face: entra no compartimento 0 só um recipiente vazio da tabela; sai do compartimento 1, um por vez. O compartimento 2 é só da mão do jogador, que pode pôr qualquer item no 0 e no 2 (no 2, um item que não é recipiente cheio fica parado); o 1 não recebe nada à mão.

Passo a passo, com 2500 unidades e 3 latas: o 5º passo entrega a primeira lata (1500 no tanque), o 10º a segunda (500), e o 11º responde "não". Com a saída cheia e 3000 unidades: o 5º passo deixa a lata pendente, os seguintes respondem "não"; liberada a saída, um passo sem gasto a entrega e a próxima lata sai 5 passos depois.

## Tanque de chuva

Junta água da chuva e enche recipientes com ela. Código: `RainTankRule`.

| | Valor |
|---|---|
| MJ por recebimento: mínimo, máximo | 5, 30 |
| MJ gastos por passo de trabalho | 30 |
| MJ guardados, no máximo | 100 |
| tanque | 30000 unidades, só água |
| chuva | 10 unidades por tique |
| passos por recipiente | 11 (330 MJ): um para começar e 10 de contagem |

Compartimentos: 0 recipientes vazios, 1 produto.

- **Ordem no tique:** primeiro o passo de trabalho, se houver energia; depois a chuva. A base comum das máquinas usa a mesma ordem em todas.
- **A cada tique**, sem energia, três perguntas nesta ordem; a primeira resposta ruim vira o aviso da tela:

  | Pergunta | Se não | Aviso |
  |---|---|---|
  | pode chover neste lugar? | o tanque nunca enche aqui | `INVALID_BIOME` |
  | há céu aberto acima? | não enche | `NO_SKY` |
  | está chovendo agora? | não enche | `NOT_RAINING` |
  | — | + 10 de água, até a capacidade | `OK` |

- **Passo de trabalho**, só com energia, mesmo sem chuva e com qualquer aviso (basta ter água):
  1. Com um produto pendente: tenta pô-lo no compartimento 1; "sim" se entrou, "não" se não.
  2. Com um enchimento em curso: desconta um passo; no último, o recipiente cheio vai para o compartimento 1, ou fica pendente se não couber. "Sim".
  3. Senão, começa um enchimento se o compartimento 0 tem um recipiente vazio que aceita água, o compartimento 1 pode receber o cheio e o tanque tem 1000 unidades. **A água e o recipiente vazio saem já no começo.** "Sim".
  4. Senão: "não".
- **Canos:** enchem o tanque só com água e podem tirar água dele, por qualquer face.
- **Automação**, por qualquer face: entra no compartimento 0 só um recipiente vazio que aceita água; sai do compartimento 1, um por vez.

Passo a passo: com chuva, 1000 unidades em 100 tiques e o tanque cheio em 3000. Com 2500 unidades e 3 vazios: o 1º passo tira 1000 unidades e um vazio, o 11º entrega o primeiro cheio, o 12º começa o segundo, o 22º o entrega e o 23º responde "não" (sobram 500 unidades).

## Campos

O que cada máquina salva, com o nome que o original usava. Os compartimentos (`Items`) e a energia são salvos pela base comum das máquinas.

**Engarrafadora**

| Campo | Na regra | Chave do original |
|---|---|---|
| líquido e quantidade do tanque | `tank` | `ResourceTank` (`liquidId`, `liquidMeta`, `quantity`) |
| passos que faltam | `fillingTime` | `FillingTime` |
| passos do recipiente atual | `fillingTotalTime` | `FillingTotalTime` |
| o que está enchendo (id do recipiente cheio) | `filling` | nenhuma: o original procurava de novo ao carregar (ver § Diferenças e manias) |
| recipiente cheio pendente | `pendingProduct` | `PendingProducts` (lista, que nunca passava de um; aqui um id só, em `PendingProduct`) |
| — | não existe aqui | `ProductPending` (o original salvava, mas nunca ligava) |

**Tanque de chuva**

| Campo | Na regra | Chave do original |
|---|---|---|
| água no tanque | `tank` | `ResourceTank` (`liquidId`, `liquidMeta`, `quantity`) |
| passos que faltam | `fillingTime` | `FillingTime` |
| passos do enchimento | `fillingTotalTime` | `FillingTotalTime` |
| recipiente vazio em enchimento | `usedEmpty` | `UsedEmpty` |
| recipiente cheio pendente | `pendingProduct` | nenhuma: o original o perdia (ver § Diferenças e manias) |
| — | não existe aqui: perguntado a cada tique | `IsValidBiome` |

O aviso (`Status`) não é salvo: o primeiro tique depois de carregar o refaz. Uma máquina nova começa com tudo vazio e em 0.

## Diferenças e manias

Manias do original mantidas, porque o jogador as via:

- **A garrafa de água vale um balde inteiro.** Uma garrafa põe 1000 unidades num tanque, e encher uma garrafa gasta 1000.
- **Latas e cápsulas se perdem.** Esvaziada numa máquina, a lata ou cápsula some; só balde e garrafa voltam vazios.
- **Suco não é combustível de motor.** O original tentava registrar o suco como combustível do motor a biogás, mas o gravava no lugar do mel; o suco nunca queimou.
- **A engarrafadora enche um a mais.** Com a saída cheia ela ainda enche um recipiente, que fica pendente. O tanque de chuva olha a saída antes de começar.
- **O passo de começo do tanque de chuva também gasta energia**, por isso são 11 passos e não 10.

Diferença: no original, o tanque de chuva era recusado nos biomas de gelo e de deserto, por uma lista fixa vista quando o bloco era posto; nos outros, bastava chover no mundo. Aqui vale o tempo de hoje no próprio bloco: é recusado onde o bioma não tem precipitação ou onde cai neve (decisão do dono do projeto, 2026-12-14).

Diferença: no original, a engarrafadora recomeçava ao carregar o mundo: a contagem do recipiente em curso voltava aos 5 passos, e a energia já gasta nele se perdia. Aqui ela continua de onde parou; a contagem só recomeça se o que há para encher mudou (decisão do dono do projeto, 2026-12-15, para todas as máquinas).

Diferença: o recipiente pendente do tanque de chuva não era salvo no original, e sair do mundo nessa hora o perdia. Aqui ele é salvo e restaurado (mesma decisão).

Diferença: no original, o compartimento de produto do tanque de chuva e o da engarrafadora aceitavam qualquer item posto à mão. Aqui eles só entregam.

Diferença: a automação do original seguia a regra dos canos do BuildCraft, que alcançavam qualquer face; aqui a mesma regra vale, em qualquer face, para todo bloco que use a busca de itens e de fluidos do Fabric, funis incluídos.

Diferença: qualquer item que guarda um líquido da máquina abastece a engarrafadora, o fermentador, o alambique, a carpinteira e o umidificador, não só os recipientes da tabela (decisão D4 do dono do projeto, 2026-12-22). O item precisa dar exatamente um balde (1000 unidades), e elas precisam caber inteiras no tanque. O último da pilha deixa o recipiente vazio; os outros são gastos. Uma pilha de recipientes que ainda teriam líquido depois de um balde não é esvaziada, para nada se perder. A tabela continua valendo para os itens dela. As células de água e de lava do IndustrialCraft 2 estão na tabela: são gastas como a lata, e a engarrafadora e o tanque de chuva enchem a célula vazia (`forestry-integracoes.md`).

Diferença: no original, um tanque vazio passava a marcar o líquido até numa consulta sem encher; aqui só o enchimento real marca o líquido.

As células do IndustrialCraft 2, a sua lata de combustível (2000 de biocombustível em 20 passos, só na engarrafadora) e a garrafa de hidromel estão em `forestry-integracoes.md`; os gatilhos das duas máquinas para as portas lógicas, em `buildcraft-portoes.md`.
