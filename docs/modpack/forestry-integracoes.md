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
