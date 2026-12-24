# Forestry: integrações com os outros mods

O que liga o Forestry ao IndustrialCraft 2 e ao BuildCraft, e as receitas que as execuções anteriores deixaram para o fim. Referência: `forestry-client-A-1.4.4.5-FTB`, com `F/` = `forestry/`. As receitas daqui estão escritas à mão em `ForestryGearData`, no gerador "Forestry links recipes": elas não registram item nenhum, e o gerador das tabelas (`tools/gen-simple.py`) só escreve classes que registram.

## Portas lógicas do BuildCraft

Onze gatilhos aparecem na porta lógica ao lado de uma máquina do Forestry (`F/triggers/`, `F/plugins/PluginBuildCraft.java:219-221`). A tabela de máquinas, limites e números está em `buildcraft-portoes.md` § Gatilhos do Forestry.

## IndustrialCraft 2

De `F/plugins/PluginIC2.java`:

| Integração | O que faz | Linha |
|---|---|---|
| fermentador | bola de plantas (`plantball`) vale 400 e plantas comprimidas (`compressed_plants`) valem 500 de biomassa; com suco de maçã ou mel, uma vez e meia | `:98-99` |
| solo de pântano | 8 com terra nos cantos, areia dos lados e uma célula de água no meio (`bog_earth_from_water_cell`); a célula é gasta. A receita do balde, que dá 6, continua | `:137` |
| células de água e de lava | recipientes de 1000 unidades sobre a célula vazia, gastos ao esvaziar; a engarrafadora enche em 5 passos | `:135-136`, `:138-139` |
| espremedor | a célula cheia devolve os 1000 do líquido em 10 passos e, com 5 % de chance, um lingote de estanho, como a lata | `:135-136`, `F/ForestryCore.java:500-514` |
| centrífuga | própolis vira resina (`sticky_resin`), 20 passos, sempre | `:162` |
| lata de combustível | a engarrafadora enche uma `fuel_can` com 2000 de biocombustível em 20 passos; a `filled_fuel_can` sai com valor 15288, o mesmo da lista do criativo | `:163-167` |
| reciclador | rainha, princesa e zangão estão na lista proibida (`good-old-times:recycler_blacklist`): são consumidos e nunca viram sucata | `:89-91` |
| chave inglesa | a do IndustrialCraft 2 serve nas máquinas do Forestry | `:119` |
| seringueira e caixas | a muda de seringueira nas plantações e no fermentador, muda e folhas na mochila do silvicultor, caixas de resina, borracha, sucata e matéria UU | `:161`, `:168-170`, `:189-192`; ver `forestry-cultivo.md`, `forestry-mochilas.md` e `forestry-caixas.md` |

A lata de combustível é uma receita só da engarrafadora: fica numa segunda lista (`LiquidContainers.BOTTLED`), que nenhuma outra máquina lê. Uma lata cheia não é esvaziada em máquina nenhuma, e o tanque de chuva não a enche. Uma lata no meio dos 20 passos continua de onde parou depois de carregar o mundo.

O hidromel (`short_mead`) também entrou na tabela de recipientes: 1000 de hidromel líquido numa garrafa de vidro, que sobra quando uma máquina o esvazia; o fermentador, que o produz, também enche a garrafa direto (`F/ForestryCore.java:127-129`).

### O que cada máquina faz com uma célula

As linhas das células estão na mesma tabela das latas (`LiquidContainers.ROWS`), lida por mais de um mod. Mudança visível: antes destas linhas, a última célula de uma pilha voltava vazia; agora ela é gasta, como na 1.2.5, em que as células não tinham item de sobra (`ic2/common/ItemIC2.java`).

| Quem lê | Com uma célula cheia | Com uma célula vazia |
|---|---|---|
| engarrafadora | água ou lava vai para o tanque; a célula é gasta | enche com a água ou a lava do tanque, 5 passos |
| tanque de chuva | nada: não tem entrada de recipiente cheio | enche com água, 10 passos, como faz com o balde |
| fermentador | água vai para o tanque; a célula é gasta | entra no espaço dos vazios, mas não enche: ele não produz água nem lava |
| carpinteira, umidificador | água vai para o tanque; a célula é gasta | recusam |
| motor a biogás | água ou lava entra; a célula é gasta | recusa |
| espremedor | é um ingrediente: ver a receita acima | enche com a água ou a lava do tanque de produto, sem energia |
| alambique | recusa: não usa água nem lava | como o fermentador |
| gerador biológico | recusa | recusa |
| motor a combustão do BuildCraft | água e lava entram; a célula é gasta (na 1.2.5, `Utils.consumeItem`) | recusa |
| geradores do IndustrialCraft 2 | tratam as próprias células antes da tabela: já eram gastas | nada mudou |
| fornecedor de líquido do Logistics Pipes | esvazia no tanque vizinho; a célula é gasta e nada volta para a rede | nada |
| gerador de dados e recipientes do Forestry | pulam a linha: só olham as latas e cápsulas do Forestry | pulam |

O clique com uma célula na mão numa refinaria ou num tanque não passa pela tabela e continua devolvendo a célula vazia.

## BuildCraft

A cera de abelha vira impermeabilizante de cano (`pipe_waterproof`), 1 por 1, como o corante verde já virava (`F/plugins/PluginBuildCraft.java:171`, `pipe_waterproof_from_beeswax`).

## As receitas que faltavam

Todas as receitas de `F/config/Config.java:243-330` e `F/factory/MachineCarpenter.java:538-733`, com o nome da nossa. As marcadas com **novo** entraram com esta parte; as outras já existiam.

Bancada:

| Linha de `Config.java` | O que faz | Nossa receita |
|---|---|---|
| 243-246 | 3 catalisadores: três cápsulas de cera sobre fertilizante, osso, fertilizante | `catalyst` **novo** |
| 247-250 | o mesmo com latas | `catalyst_from_can` **novo** |
| 251-253 | cápsulas, com pólen no lugar do fertilizante | `catalyst_from_pollen` **novo** |
| 254-256 | latas e pólen | `catalyst_from_can_and_pollen` **novo** |
| 257-260 | 1 catalisador: gotas de mel em cima e embaixo, fertilizante dos lados, cápsula no centro | `catalyst_from_honey` **novo** |
| 261-264 | o mesmo com lata | `catalyst_from_honey_and_can` **novo** |
| 265-268 | cápsula e pólen | `catalyst_from_honey_and_pollen` **novo** |
| 269-272 | lata e pólen | `catalyst_from_honey_can_and_pollen` **novo** |
| 273 | coletor | `scoop` |
| 274 | bola de slime | `slime_ball_from_propolis` |
| 275-277 | melancia reluzente | `glistering_melon_slice_from_honey_drop` |
| 278 | fatia com mel | `honeyed_slice` |
| 279 | pote de mel | `honey_pot` |
| 280-283 | ambrosia | `ambrosia` |
| 284-287 | infusor | `infuser` |
| 288 | cápsula de cera | `wax_capsule` |
| 289-292 | turfa betuminosa | `bituminous_peat` |
| 293 | tocha de cera | `torch_from_beeswax` |
| 294 | cápsula refratária | `refractory_capsule` |
| 295-298 | localizador de habitat | `habitat_locator` |
| 299-304 | bolsa do apicultor | `apiarist_bag` |
| 306-324 | seis mochilas | `miner_backpack`, `digger_backpack`, `forester_backpack`, `hunter_backpack`, `adventurer_backpack`, `builder_backpack` |
| 325-328 | roupa do apicultor | `apiarist_helmet`, `apiarist_chestplate`, `apiarist_leggings`, `apiarist_boots` |
| 329 | malha pulsante | `pulsating_mesh` |
| 330 | linha | `string_from_silk_wisp` |

Carpinteira (`forestry_carpenter/<nome>`):

| Linha de `MachineCarpenter.java` | O que faz | Nossa receita |
|---|---|---|
| 539-544 | gravetos impregnados, polpa de madeira, papel | `impregnated_stick`, `wood_pulp`, `paper` |
| 545-552 | 9 de húmus: palhada no centro, oito terras em volta, 1000 de água, 5 passos | `humus` **novo** |
| 553-560 | solo de pântano | `bog_earth` |
| 561-568 | máquina endurecida | `hardened_machine` |
| 569-576 | carga de iodo: pólen nos quatro lados, gotas de mel em cima e pólvora embaixo nos cantos, lata vazia no centro, 1000 de água, 5 passos | `iodine_charge` **novo** |
| 577-584 | carga de dissipação: igual, com geleia real no lugar do pólen e melada no lugar das gotas | `dissipation_charge` **novo** |
| 585-632 | seis mochilas de seda | `woven_<nome>_backpack` |
| 633-634 | 1 pérola do Ender: cinco malhas pulsantes em cruz, sem líquido, 100 passos | `ender_pearl` **novo** |
| 635-642 | seda tecida | `woven_silk` |
| 643-650 | papelão | `carton` |
| 651-652 | caixa | `crate` |
| 653-668 | kits de picareta e de pá | `pickaxe_kit`, `shovel_kit` |
| 669-675 | bronze das ferramentas quebradas | `bronze_ingot_from_broken_bronze_pickaxe`, `bronze_ingot_from_broken_bronze_shovel` |
| 676-683 | analisador de abelhas | `beealyzer` |
| 684-733 | encher e abrir as caixas | `crating_<nome>`, `uncrating_<nome>`; ver `forestry-caixas.md` |

O fazedor de chuva não está nesses dois arquivos: a sua receita de bancada vem com a máquina (`F/factory/PackagesFactory.java:118`): vidro nos lados, engrenagens de estanho (`#c:gears/tin`) nos cantos e uma máquina endurecida no centro, `rainmaker` **novo**.

A segunda receita do silvicultor, com diamante industrial do IndustrialCraft 2 (`F/cultivation/PackagesCultivation.java:271-273`), continua de fora.
