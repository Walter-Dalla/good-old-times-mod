# Forestry: equipamento (ferramentas de bronze, kits, comida, hidromel e infusor)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/`, com o Minecraft 1.2.5 e o Forge do pacote (`minecraft-1.2.5-forge/`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: `ForestryGear` (registro, comida e efeito do antídoto), `ForestryToolItem` (desgaste das ferramentas, também o do coletor de abelhas), `KitItem`, `InfuserMenu` e, em Java puro, `forestry.storage.InfuserRule`. Tabela dos itens: `tools/tables/forestry-gear.json`.

## Ferramentas de bronze

| Id | Nome | Deixa ao quebrar |
|---|---|---|
| `forestry_bronze_pickaxe` | Picareta de Bronze do Silvicultor | `broken_bronze_pickaxe` |
| `forestry_bronze_shovel` | Pá de Bronze do Silvicultor | `broken_bronze_shovel` |

Os ids `bronze_pickaxe` e `bronze_shovel` são do IndustrialCraft 2.

| | Valor | Original |
|---|---|---|
| Usos | 200 | `ItemForestryTool.java:22` |
| Velocidade nos blocos da ferramenta | 6 (a mão é 1) | `ItemForestryTool.java:21` |
| Nível | 3, o do diamante: a picareta colhe obsidiana | `config/ConfigureItems.java:92, 99`; `forge/ForgeHooks.java:491` |
| Dano ao bater | 1, o da mão | `ItemForestryTool.java:55` |
| Desgaste | 1 por bloco quebrado, até nos que quebram na hora (dureza zero); nada ao bater | `ItemForestryTool.java:49-52` |
| Encantar na mesa | não | `Item.java:404-406` da 1.2.5 |

- **Blocos da picareta:** a etiqueta `minecraft:mineable/pickaxe`. A obsidiana e o minério de redstone (aceso ou não, e o de ardósia) ela colhe, mas na velocidade da mão, porque o Forge os tira da lista rápida (`ForgeHooks.java:502-504`) e a picareta também não os tem (`ItemForestryPickaxe.java:8-36`).
- **Blocos da pá:** a etiqueta `minecraft:mineable/shovel`, que contém os dez blocos da lista do Forge (`ForgeHooks.java:523-525`) e o solo do Forestry.
- **Conserto:** duas ferramentas iguais e gastas se juntam na grade, como qualquer ferramenta. Nenhum material conserta na bigorna.
- **O que sobra:** no último uso, a versão quebrada cai a partir dos olhos do jogador e pode ser pega na hora (`ItemForestryTool.java:40-46`; `ItemEntity.java:19` da 1.2.5, sem espera). Código: ouvinte de `CoreEvents.ITEM_BROKEN`.
- **Com o reabastecimento da mão** (RedPower, `core/HandRefill`): se houver outra ferramenta igual na coluna acima da mão, ela desce para a mão, e a versão quebrada da primeira cai do mesmo jeito. As duas coisas não disputam: a sobra nunca vai direto para a mão; ela é um item no chão, que entra depois no primeiro espaço livre.

## Kits e caixa de papelão

`pickaxe_kit` e `shovel_kit` empilham até **24** (`ItemAssemblyKit.java:19`). Usar um kit na mão gasta um da pilha e solta a ferramenta nova a partir dos olhos do jogador, sem espera para pegar (`:24-46`). `carton` é a caixa de papelão, um item simples.

Receitas da carpinteira (`factory/MachineCarpenter.java`):

| Resultado | Grade | Caixa | Líquido | Tempo | Original |
|---|---|---|---|---|---|
| 2 caixas de papelão | 4 polpas de madeira em losango | — | 1000 de água | 5 | `:643-650` |
| kit de picareta | 3 lingotes de bronze em cima, 2 varetas impregnadas no meio | caixa de papelão | — | 20 | `:653-660` |
| kit de pá | 1 lingote de bronze sobre 2 varetas impregnadas | caixa de papelão | — | 20 | `:661-668` |
| 2 lingotes de bronze | 1 picareta quebrada | — | — | 5 | `:669-674, 793-795` |
| 1 lingote de bronze | 1 pá quebrada | — | — | 5 | `:675, 793-795` |

O bronze dos kits é `#c:ingots/bronze`, porque o original os registrava pelo dicionário de minérios (`:660, 668`).

## Comida e bebida

A saturação do original é um modificador: o jogo soma `pontos × modificador × 2`, sem passar dos pontos de fome (`HungerManager.java:20-23` da 1.2.5). O `FoodProperties.Builder` de hoje recebe o mesmo modificador e faz a mesma conta.

| Item | Fome | Modificador | Saturação dada | Uso | Pilha | Original |
|---|---|---|---|---|---|---|
| `honeyed_slice`, Fatia com Mel | 10 | 0,6 | 12 | come | 64 | `config/ConfigureItems.java:176` |
| `honey_pot`, Pote de Mel | 2 | 0,2 | 0,8 | bebe | 64 | `config/ConfigureItems.java:188-189` |
| `ambrosia`, Ambrosia | 8 | 0,6 | 9,6 | bebe, a qualquer hora | 64 | `food/ItemAmbrosia.java:8-10` |
| `short_mead`, Hidromel | 1 | 0,2 | 0,4 | bebe, a qualquer hora | 1 | `config/ConfigureItems.java:182`; `food/ItemBeverage.java:22` |
| `curative_mead`, Hidromel Curativo | 1 | 0,2 | 0,4 | bebe, a qualquer hora | 1 | `config/ConfigureItems.java:183`; `food/ItemBeverage.java:22` |

Todos levam 32 tiques (`food/ItemForestryFood.java:43`; `food/ItemBeverage.java:53`), e nenhum devolve recipiente.

- **Ambrosia:** brilha como item encantado e regenera por 40 segundos (`food/ItemAmbrosia.java:10, 13-15`). O original dava o nível I, que na 1.2.5 curava 1 a cada 25 tiques (`StatusEffect.java:116`): 32 pontos de vida ao todo. O nível I de hoje cura 1 a cada 50, então aqui o efeito é o **nível II**, com os mesmos 32 pontos.
- **Hidromel:** 20 % de chance de 500 tiques de enjoo (`food/BeverageEffect.java:7`; `food/BeverageEffectDrunk.java:16, 21`). A dica do item avisa que embriaga.

Receitas da bancada (`config/Config.java`):

| Resultado | Receita | Original |
|---|---|---|
| 4 fatias com mel | 8 gotas de mel em volta de um pão | `:278` |
| pote de mel | gotas de mel nos quatro cantos, cápsula de cera no centro | `:279` |
| ambrosia | melada nos cantos de cima e na linha de baixo, cápsula de cera em cima no meio, geleia real na linha do meio | `:280-283` |
| infusor | um lingote de ferro entre dois de bronze (`#c:ingots/bronze`), em coluna | `:284-287` |

O hidromel sai da engarrafadora: 1000 de hidromel líquido numa garrafa de vidro (`ForestryCore.java:127-129`). A linha está na tabela de recipientes (`LiquidContainers`); ver `forestry-integracoes.md`.

## Infusor

Usar o `infuser` (pilha de 1) abre a tela dele. Regra: `InfuserRule`. Tela de 176 × 185, com os espaços de `food/ContainerInfuser.java:18-32`:

| Espaço | Posição | Aceita |
|---|---|---|
| 0, bebida | 152, 12 | só hidromel |
| 1, resultado | 152, 72 | qualquer um dos dois hidroméis |
| 2 a 5, ingredientes | 12, e 12 / 32 / 52 / 72 | qualquer item |
| inventário | 8, 103 (barra em 161) | — |

Ao lado de cada ingrediente, a tela diz o que ele faz; um espaço vazio também diz que não faz nada (`food/GuiInfuser.java:26-35`).

A infusão é **imediata**: acontece a cada mudança nos espaços, sem tempo nem energia (`food/ItemInfuser.java:46-82, 103-107`). Ela pede um hidromel no espaço 0, o resultado **vazio** e pelo menos um pólen:

| Pólen | Antídoto | Texto na tela | Original |
|---|---|---|---|
| `pollen` | 100 % | sempre cura | `food/ItemInfuser.java:36`; `food/BeverageEffect.java:9` |
| `crystalline_pollen` | 50 % | pode curar | `food/ItemInfuser.java:37`; `food/BeverageEffect.java:8` |

- Cada infusão gasta 1 hidromel e 1 de **cada tipo** de pólen presente, do primeiro espaço que o tiver (`:56-75`). O mesmo pólen em dois espaços conta uma vez só.
- Os dois tipos juntos somam: 150 %. No original cada um fazia a sua própria tentativa, uma de 100 % e outra de 50 %, o que também cura sempre.
- O resultado guarda o nome que o hidromel tinha.
- Fechar a tela joga no chão tudo o que está nela (`food/ContainerInfuser.java:36-46`).

### Antídoto

A força fica no componente `good-old-times:antidote` (inteiro, em porcentagem), e a dica do item a mostra, até 100 %. Ao beber o hidromel curativo, primeiro vale o enjoo de 20 % do próprio hidromel, que a infusão **não tira** (`food/ItemInfuser.java:322`), e só depois o antídoto. Se ele funciona, o jogador perde **todos** os efeitos, o enjoo recém-dado também (`food/BeverageEffectAntidote.java:18-22`; `Proxy.java:47-49`). Se não funciona, fica tudo como estava.

## Diferenças

- **Um hidromel só, sempre com o enjoo** (decisão do dono, 2026-12-22). No original, o tirado do modo criativo não tinha efeito nenhum; só o engarrafado embriagava (`ForestryCore.java:127-129`). Pelo mesmo motivo, o hidromel curativo do modo criativo tem o antídoto de 100 % em vez de nenhum efeito.
- **200 usos, e não 201** (decisão do dono, 2026-12-23). A durabilidade é o mesmo número, 200, mas a 1.2.5 quebrava a ferramenta no uso seguinte ao último, o 201, e o jogo de hoje quebra no 200. As ferramentas de bronze do IndustrialCraft 2 seguem a regra contrária, também por decisão do dono (2026-12-23): duram os 351 usos que tinham na 1.2.5.
- **A picareta colhe todo bloco de picareta** (decisão do orquestrador, 2026-12-23, a confirmar pelo dono). No original, os blocos de pedra ou metal sem nível no Forge, como tijolos, tijolos de pedra e do Nether, escadas, fornalha, ejetor e porta de ferro, quebravam **sem soltar nada** (`ForgeHooks.java:454-456`; `Item.java:269` da 1.2.5), e os que também faltam na lista da picareta (`ItemForestryPickaxe.java:8-36`) quebravam na velocidade da mão. Aqui todos os de `mineable/pickaxe` são rápidos, menos os da seção acima, e soltam o que soltam com a picareta do jogo.
- **A pá faz caminho** na grama, com o desgaste do jogo, como toda pá de hoje. Na 1.2.5 isso não existia.
- **A dica do antídoto** mostra a chance em porcentagem; o original usava níveis em algarismos romanos (`food/BeverageEffectAntidote.java:25-31`).

## Manias mantidas

- **O antídoto limpa também os efeitos bons** (decisão do dono, 2026-12-22): o original pedia para tirar o veneno, mas a rotina chamada tira tudo (`Proxy.java:47-49`).
- O espaço do resultado aceita um hidromel posto à mão, e com ele ali o infusor não trabalha.
- O pote de mel e a ambrosia têm o mesmo desenho (`config/ConfigureItems.java:187-191`).
- A colmeia está na lista da picareta (`ItemForestryPickaxe.java`), mas só o coletor de abelhas a colhe: com a picareta ela quebra na velocidade da mão e não solta nada.
