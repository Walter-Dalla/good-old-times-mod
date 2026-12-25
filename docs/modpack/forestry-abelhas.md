# Forestry: abelhas (genes, clima, herança, trabalho, flores e efeitos)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (em `apiculture/genetics/`: `Allele.java`, `AlleleBoolean.java`, `Bee.java`, `Chromosome.java`, `ClimateHelper.java`, `Genome.java`, `MutationEMC.java`, `MutationReqRes.java`, `MutationTimeLimited.java` e `SpeciesTemplates.java`; em `api/apiculture/`: `EnumHumidity.java`, `EnumTemperature.java` e `EnumTolerance.java`; e `config/ConfigureApiculture.java` e `plugins/PluginEE.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.apiculture`, em Java puro (sem classe do jogo), testado sem abrir o jogo.

## Tabelas

Código: `BeeTables`.

As espécies, os alelos, as mutações, as quedas das colmeias e o clima dos biomas são dados, tirados do original por script. Este documento não os repete: a fonte é `BeeTables.java`, que ninguém edita à mão. Para gerar o arquivo de novo, na raiz do repositório:

```bash
python3 -I tools/gen-bee-tables.py           # lê .reference/ e escreve BeeTables.java
python3 -I tools/gen-bee-tables.py --check   # só compara; saída 1 se o arquivo for outro
```

A ferramenta roda `tools/extract/forestry-bees.py` e para em qualquer linha, chave ou item que não conhece. A build não a usa.

| O quê | Quantos |
|---|---|
| Espécies | 32: 10 dominantes, 27 secretas, 25 contadas no total do apicultor, 10 com brilho |
| Alelos, fora as espécies | 66, dos quais 24 dominantes |
| Mutações | 45: 40 podem acontecer, 5 não |
| Mutações presas a biomas | 12 |
| Mutações presas a uma data | 1 |
| Colmeias | 6 |
| Biomas da 1.2.5 com clima | 23 |

Quatro pares de pais têm dois resultados possíveis:

| Pais | Resultados (chance em 100) | No original |
|---|---|---|
| `forest` e `meadows` | `common` 15, `leporine` 10 | `SpeciesTemplates.java:11` e `52-60` |
| `modest` e `wintry` | `common` 15, `darkened` 100 | `SpeciesTemplates.java:16` e `PluginEE.java:52-61` |
| `common` e `cultivated` | `noble` 8, `diligent` 8 | `SpeciesTemplates.java:26` e `29` |
| `modest` e `sinister` | `fiendish` 25, `frugal` 8 | `SpeciesTemplates.java:38` e `41` |

## Genes

Código: `Genome`.

Uma abelha tem 13 genes, sempre nesta ordem: espécie, velocidade, duração da vida, fertilidade, tolerância de temperatura, hábito noturno, tolerância de umidade, voo na chuva, vida em caverna, flor, polinização, território e efeito. O original reserva mais uma posição, a da umidade, que ele mesmo esvazia ao ler a abelha (`Genome.java:39-40`); ela não existe aqui.

Cada gene é um **par ordenado** de alelos, o primário e o secundário. Só um dos dois vale, o **ativo** (`Chromosome.java:48-54`):

1. o primário, se é dominante;
2. senão o secundário, se é dominante;
3. senão o primário.

O outro é o inativo. Como a ordem decide os empates, ela faz parte do que é salvo: o genoma se guarda como 26 ids de alelo, primário e secundário de cada gene. Um id desconhecido, um alelo de outro gene ou um número diferente de 26 é recusado.

Exemplo: `speed_norm` (recessivo) com `speed_slowest` (dominante) dá a velocidade do segundo, em qualquer ordem. Dois recessivos dão a velocidade do primeiro.

**A dominância não segue regra.** Cada alelo tem a sua (`Allele.java:164-229`): entre as velocidades, por exemplo, a normal é recessiva e a rápida é dominante. Nunca se deduz do tipo nem do valor.

**"Sim" e "não" são os dois recessivos** (`AlleleBoolean.java:5-13`). Nos três genes de sim ou não (noturno, voo na chuva e caverna) vale sempre o primário.

## Clima

Código: `ClimateRule`.

Todo bioma tem uma temperatura e uma umidade, e a abelha só trabalha se as duas servem (`Bee.java:202`).

- Temperatura, da mais fria à mais quente: gelada, fria, normal, morna, quente, infernal.
- Umidade, da mais seca à mais úmida: árida, normal, úmida.

A espécie **ativa** traz os seus níveis, e os dois alelos ativos de tolerância os alargam: para cima, para baixo ou para os dois lados, por um número de graus. Os níveis vizinhos alcançados passam a servir também. Nas pontas da escala, não há para onde alargar.

Exceções do original, mantidas:

- **Só alguns graus contam.** Na temperatura, só os graus 1 e 2 (`ClimateHelper.java:43-103`); na umidade, só o grau 1 (`ClimateHelper.java:12-34`). Os maiores, que existem como alelos, valem **nenhuma** tolerância (`ClimateHelper.java:35-36` e `104-105`). Uma tolerância de umidade de grau 2 é pior que uma de grau 1.
- **Um passo abaixo de gelada é normal.** A escala do original tem um nível sem nome antes de gelada, e a lista de biomas dele é a dos normais (`EnumTemperature.java:6` e `21-35`). Uma espécie gelada com tolerância para baixo trabalha, então, nos biomas gelados e nos normais, mas não nos frios. Uma espécie fria com dois graus para baixo ganha os normais do mesmo jeito.
- **Isso não acontece na umidade**, cuja escala começa em árida (`EnumHumidity.java:6-8`).
- **Taiga e End são frios** (`ConfigureApiculture.java:49-51`), e a ilha de cogumelos é normal (`ConfigureApiculture.java:61-62`). A umidade de todos eles é normal (`ConfigureApiculture.java:72-74` e `84-85`).

Um bioma sem nível não serve a nenhuma abelha.

## O que não se alcança

A partir das colmeias e da abelha `steadfast` das masmorras, cruzando:

| Contando | Espécies alcançadas |
|---|---|
| só o que acontece em qualquer dia | 25, as mesmas do total do apicultor |
| também a data da `leporine` | 26 |
| também o Equivalent Exchange 2 | 29 |

**A `leporine`** nasce de `meadows` com `forest`, só de 6 a 15 de abril, os dois dias incluídos, pela data do computador (`SpeciesTemplates.java:52-60`, `MutationTimeLimited.java`). Decisão do dono, 2026-12-22: fica assim.

**`vindictive`, `vengeful` e `avenging`** existem, mas nada as produz, nem no original. As cinco mutações que dariam a `vindictive` só são registradas quando uma conferência do ambiente falha (`SpeciesTemplates.java:480-485`), e ela nunca falha (`ClimateHelper.java:109`). As outras duas dependem dela.

**`darkened`, `reddened` e `omega`** nascem só com a ajuda do Equivalent Exchange 2: além dos pais, pedem um bloco de matéria embaixo do apiário e um relé de antimatéria ao lado dele, que paga em EMC. Os blocos (metadado 8 = `dark_matter_block`, 9 = `red_matter_block`) estão em `PluginEE.java:36-37`, os relés em `38-41` e as três mutações, com o custo de cada uma, em `52-61`, `62-71` e `72-83`. O bloco é conferido em `MutationReqRes.java:26-28`, o relé em `MutationEMC.java:35-64`, e o fator 80 está em `MutationEMC.java:53` e `57`:

| Resultado | Pais | Bloco embaixo do apiário (`eeStone`) | Relé encostado num dos quatro lados | Carga que o relé precisa ter, e perde |
|---|---|---|---|---|
| `darkened` | `modest` e `wintry` | metadado 8 | nível 2 | 139.264 × 80 = 11.141.120 |
| `reddened` | `darkened` e `tropical` | metadado 9 | nível 3 | 466.944 × 80 = 37.355.520 |
| `omega` | `darkened` e `reddened` | metadado 9 | nível 3 | 933.888 × 80 = 74.711.040 |

A `omega` pede ainda um bioma: o Nether ou o deserto (`PluginEE.java:82-83`). A chance das três é 100 em 100 (`PluginEE.java:56`, `66` e `76`). O produto especial delas pede o mesmo bloco embaixo do apiário (`PluginEE.java:47-51`).

Como o relé paga:

- A ordem é: bioma e pais, depois o bloco, depois o relé e só então o sorteio da chance (`MutationReqRes.java:17-28`, `MutationEMC.java:26-35`; `Bee.java:473`). O relé perde a carga **antes** do sorteio; com a chance 100 ele nunca falha, então a carga nunca se perde à toa.
- Os lados são olhados nesta ordem: leste, oeste, sul, norte (`MutationEMC.java:35`). Paga o primeiro relé que tem a carga inteira (`53`); as cargas de dois relés não se somam.
- O nível tem de ser exatamente o pedido: um relé de nível 3 não serve à `darkened` (`41`).
- Cada lado que muta paga a sua vez. Um filhote com os dois lados mutados custa o dobro, e a ninhada inteira, a princesa e cada zangão, paga lado a lado, até o relé não ter mais. Sem carga, a mutação não acontece e o par segue com as outras que tiver.

## Herança e mutação

Código: `BreedingRule`. Linhas de `Bee.java`, quando não há outro arquivo.

A rainha morre e deixa **uma princesa** (`403-405`) e **tantos zangões quanto a sua fertilidade ativa**, no mínimo um (`408-432`). O modo do pack é o normal: a chance é a da tabela e a fertilidade não é sorteada (`base.conf:39`, em `original/config/forestry/`; `Mutation.java:75-82`; `Bee.java:415-419`).

Cada filhote é feito à parte, do zero (`435-455`):

1. **Sorteia a mutação do lado da rainha** e depois a do lado do par, cada uma com o seu sorteio.
2. O lado que muta não dá mais nada do pai: **vira o modelo puro da espécie nova**, nos 13 genes. O outro lado segue como estava.
3. **Gene a gene**, sorteia um dos dois alelos de cada lado e depois qual dos dois fica como primário (`483-499`).

**Como a mutação é sorteada** (`458-480`):

1. Um cara ou coroa escolhe o cruzamento: a espécie **primária** de um lado com a **secundária** do outro, ou o contrário. Conta a posição no par, não quem está ativo.
2. As mutações registradas são embaralhadas. Vale a primeira que serve aos dois pais, em qualquer ordem, e passa na sua chance em 100. Quando um par tem dois resultados, cada um faz o seu sorteio, na ordem do embaralhamento.
3. A mutação que sai é avisada pelo id, para o registro de descobertas.

**Condições:**

- **Bioma** (`Mutation.java:71-73`): as 12 mutações presas a biomas comparam a **identidade** do bioma, nunca o clima. Floresta e planície têm o mesmo clima, e uma não vale pela outra. A regra só conhece os seis nomes da 1.2.5 que as mutações citam (`BreedingRule.BIOMES_125`): `hell`, `forest`, `forest_hills`, `desert`, `desert_hills` e `plains`. Os biomas de hoje que respondem por cada um são as tags `good-old-times:bee_biome/<nome>`, em `forestry-colmeias.md`.
- **Data** (`MutationTimeLimited.java:31-41`): a `leporine` vale de 6 a 15 de abril, os dois dias incluídos.
- Nenhuma mutação pede dia ou noite, embora o original saiba conferir isso.

**Primária e secundária têm dois sentidos no original.** Na mutação, são as posições do par. Em todo o resto (clima, produtos, nome e dica do item), `getPrimary` e `getSecondary` devolvem a espécie **ativa** e a **inativa** (`Genome.java:80-87`); neste documento, fora desta seção, é sempre assim que se diz.

## Trabalho, produtos e vida

Código: `BeeRule`. Linhas de `Bee.java`, quando não há outro arquivo. Os genes são sempre os ativos (`Genome.java:89-148`).

**Quando ela trabalha** (`188-198`). A primeira conferência que falha é a resposta, e é ela que a tela mostra:

| Ordem | O que para a abelha | Quem escapa |
|---|---|---|
| 1 | chove | quem voa na chuva; o lugar que dispensa a chuva |
| 2 | não é dia | a noturna |
| 3 | a luz, um bloco **acima** do apiário, é 11 ou menos | a noturna |
| 4 | o céu está tapado sobre o apiário | a que vive em caverna |
| 5 | o clima não serve (seção Clima) | ninguém |

A noturna trabalha também de dia. O que conta como chuva, dia, luz e céu em cada dimensão é do apiário, não desta regra.

**O que ela faz** (`367-398`), ao fim de cada ciclo em que achou flor. Cada linha da tabela de produtos tem o seu sorteio de 0 a 99, nesta ordem:

1. Os produtos da espécie **ativa**: saem quando o sorteio é menor que chance × velocidade (`378`).
2. Os produtos da espécie **inativa**: o mesmo, com **metade** da chance (`384`). A metade é divisão de inteiros (*integer division*): 15 vira 7, e o arredondamento que o original faz depois não muda nada. Numa abelha pura, os produtos da espécie são sorteados duas vezes, uma por inteiro e uma pela metade.
3. As **especialidades** da espécie ativa: só com as **duas** espécies em júbilo, à chance inteira (`389-391`).

Exemplo: `imperial` pura, velocidade 0,6. O favo de chance 20 sai com sorteio abaixo de 12, e de novo abaixo de 6; a geleia real de chance 15, abaixo de 9 e de novo abaixo de 4,2, isto é, de 0 a 4.

O original guarda os produtos num mapa sem ordem (`AlleleBeeSpecies.java:21-22`). Aqui a ordem é a da tabela; as chances não mudam.

**Júbilo** (`JubilanceDefault.java:10-12`): a temperatura e a umidade do bioma são exatamente as da **espécie**. As tolerâncias não contam: uma abelha pode trabalhar num bioma e não dar especialidade nele. As três espécies do Equivalent Exchange 2 não olham o clima: estão em júbilo quando o seu bloco está embaixo do apiário, e só então (`JubilanceReqRes.java:16-25`).

**Vida:**

- Ela nasce com a saúde igual ao gene de duração da vida (`45`, com o fator 1 do modo normal, `Config.java:118-121`), de 10 a 70 (`BeeTables`).
- Cada ciclo com flor gasta 1 (`93-97`; `MachineApiary.java:196-209`). O ciclo é de 550 ticks **trabalhados** (`Config.java:37`): 27,5 segundos.
- Com 0 ela está morta (`168-170`). Uma vida de 20 são 20 ciclos, 11.000 ticks de trabalho.

## Flores

Código: `FlowerRule` (a regra) e `BeeFlowers` (no mundo). Linhas de `Bee.java`, quando não há outro arquivo.

Cada alelo de flor aceita uma família de blocos e sabe fazer uma coisa para ela crescer (`FlowerProvider*.java`, em `apiculture/`):

| Alelo | Aceita, no original | O que faz crescer |
|---|---|---|
| `flowers_vanilla`, `flowers_snow` | papoula e dente-de-leão (`ForestryCore.java:239-240`) | planta uma das duas, no ar, sobre terra ou grama, sem olhar a luz (`FlowerProviderVanilla.java:27-42`) |
| `flowers_nether` | fungo do Nether em qualquer idade | idade 0 → 2, 1 → 2, 2 → 3; maduro (3), falha (`FlowerProviderNetherwart.java:15-35`) |
| `flowers_wheat` | trigo em qualquer idade | idade + 2, até 7; maduro (7), falha (`FlowerProviderWheat.java:15-34`) |
| `flowers_cacti` | cacto | nada, e conta como feito |
| `flowers_end` | ovo do dragão | nada, e conta como feito |
| `flowers_jungle` | trepadeira e samambaia (`FlowerProviderJungle.java:12-14`) | nada, e conta como feito |
| `flowers_mushrooms` | os dois cogumelos | nada, e conta como feito; nenhuma espécie tem este alelo |

As idades do fungo (0 a 3) e do trigo (0 a 7) são os metadados da 1.2.5 e têm hoje os mesmos números na propriedade `age` dos dois blocos. Os blocos aceitos são as tags `good-old-times:bee_flowers/<nome>`, com o nome do alelo sem o `flowers_`.

| Tag | Membros |
|---|---|
| `vanilla`, `snow` | os 17 de `#minecraft:small_flowers` na 26.4 (`dandelion`, `golden_dandelion`, `poppy`, `blue_orchid`, `allium`, `azure_bluet`, as quatro tulipas, `oxeye_daisy`, `cornflower`, `lily_of_the_valley`, `wither_rose`, `torchflower`, `open_eyeblossom`, `closed_eyeblossom`) e a flor índigo do RedPower, que este mod põe na mesma tag |
| `nether` | `nether_wart` |
| `wheat` | `wheat` |
| `cacti` | `cactus` |
| `end` | `dragon_egg` |
| `jungle` | `vine` e `fern` |
| `mushrooms` | `brown_mushroom` e `red_mushroom` |

As duas primeiras são uma lista, não a tag do jogo: uma flor pequena de outro mod não entra sozinha. A samambaia da 1.2.5 era o mato (*tall grass*) de metadado 2, só a pequena (`FlowerProviderJungle.java:14`); a samambaia grande não existia e não serve.

**Onde ela procura** (`235-274`): uma caixa do tamanho do território ativo, centrada no apiário (metade para cada lado, com divisão de inteiros). Vai primeiro em z, depois em x, depois em y, de baixo para cima, e para na primeira flor. **O canto de onde parte nunca é olhado:** o original anda antes de olhar. No território padrão, de 9 × 3 × 9, são 242 lugares, e o que falta é (-4, -1, -4). Uma flor só nesse canto não serve.

**Como ela planta** (`502-519`), depois dos produtos de um ciclo com flor: o gene de polinização é a chance em 100. Se passa, são até 10 lugares ao acaso na mesma caixa, o canto incluído, e a primeira vez que algo cresce encerra. O território é o mesmo da procura. A papoula e o dente-de-leão têm a mesma chance (`FlowerProviderVanilla.java:38-39`), e o chão é só a terra comum ou o bloco de grama (`33-34`): a terra grossa, o podzol e as outras terras de hoje não existiam e não servem. Com cacto, ovo do dragão, trepadeira ou cogumelo, a primeira tentativa já conta e nada muda.

## Efeitos

Código: `EffectRule` (a regra) e `BeeEffects` (no mundo). Os arquivos são os `AlleleEffect*.java`, em `apiculture/genetics/`; na tabela, só o fim do nome.

O apiário chama o efeito em todo tick de trabalho (`apiculture/MachineApiary.java:178`). Cada efeito conta os seus ticks e age quando completa o intervalo (`AlleleEffectThrottled.java:21-30`).

| Alelo | Intervalo, em ticks | O que faz | Linhas |
|---|---|---|---|
| `effect_none`, `effect_festive_easter` | nunca age | nada | `None.java` |
| `effect_aggressive` | 40 | 4 de dano a tudo o que vive, com a armadura 3, 2, 1 ou 0 | `Aggressive.java:20`, `41-59` |
| `effect_heroic` | 40 | 2 de dano aos monstros | `Heroic.java:18`, `39-41` |
| `effect_misanthrope` | 20 | o dano da agressiva, só aos jogadores | `Misanthrope.java:19`, `40-53` |
| `effect_beatific` | 200 | Regeneração por 100 ticks, que cura 4 de vida, aos jogadores | `Beatific.java:19`, `40-42` |
| `effect_miasmic` | 50 | 5% de chance por jogador: veneno por 2000 ticks, com a armadura 1400, 800, 400 ou nada | `Miasmic.java:23`, `15`, `44-58` |
| `effect_exploration` | 40 | 2 de experiência a cada jogador | `Exploration.java:17`, `38-40` |
| `effect_glacial` | 200 | congela a água | `Glacial.java:17`, `31-55` |
| `effect_radioactive` | 40 | o dano da agressiva e a destruição de um bloco | `Radioactive.java:20`, `35-74` |
| `effect_creeper` | 20 | uma explosão no apiário | `Creeper.java:23`, `47-91` |
| `effect_ignition` | 20 | fogo em tudo o que vive | `Ignition.java:23`, `44-67` |

**A área** é uma caixa do tamanho do território ativo, centrada no apiário como a das flores (`Aggressive.java:35-39`). A da radioativa tem o dobro em cada direção (`Radioactive.java:35`).

**O efeito inativo** só age junto quando os **dois** são combináveis: o radioativo, o creeper e o de ignição (`Bee.java:107-124`). Por isso uma abelha pura de creeper ou de ignição age **duas vezes** por intervalo. Cada um dos dois tem a sua contagem, que passa de uma rainha para a seguinte; a rainha com `effect_none` ou `effect_festive_easter` ativo zera a do ativo e apaga o pavio aceso (`None.java:15-17`).

**A armadura do apicultor** conta de 0 a 4 peças vestidas (`apiculture/ItemArmorApiarist.java:45-64`), as da tag `good-old-times:apiarist_armor`. O jogador com as quatro não sofre dano, veneno, fogo nem provoca a explosão. A chance e a força do creeper e da ignição também mudam:

| Peças | Chance | Fogo, em segundos | Força da explosão |
|---|---|---|---|
| 0 | 5% | 500 | 12 |
| 1 | 3,5% | 350 | 10 |
| 2 | 2% | 200 | 8 |
| 3 | 0,5% | 50 | 6 |
| 4 | nenhuma | nenhum | não provoca |

As linhas são `Ignition.java:14-15` e `50-67` e `Creeper.java:12-13` e `60-77`. O fogo é mesmo em **segundos**: o original entrega o número a um método que os multiplica por 20 (`Ignition.java:67`; `net/minecraft/entity/Entity.java:333-338`, na 1.2.5).

**Dano:** é o genérico do jogo, que ignora a armadura comum tanto na 1.2.5 (`DamageSource.java:19`) quanto hoje (`minecraft:generic`, na tag `bypasses_armor`).

**Beatífica:** o ícone mostra Regeneração **II**. O original dá o nível I, que na 1.2.5 curava 1 de vida a cada 25 ticks (`StatusEffect.java:114-117`, na 1.2.5): 4 em 100 ticks. O nível I de hoje cura a cada 50, só 2; é o II que cura a cada 25.

**Glacial:** 10 lugares ao acaso na área, e cada um que servir congela (`Glacial.java:47-53`). Serve o bloco de água de qualquer nível, a fonte ou a corrente, com ar em cima: o original só olha o id da água assentada (`52`), e na 1.2.5 a corrente que para de se mover fica com esse id (`FlowingLiquidBlock.java:19`). Um bloco apenas alagado (*waterlogged*) não congela. Nada congela se o bioma **do apiário** é morno, quente ou infernal (`31-41`).

**Radioativa:** até 20 lugares ao acaso, e o primeiro bloco que não é ar some, um por vez (`Radioactive.java:62-74`).

- Nada cai, e o que um baú ou uma máquina guarda se perde: a entidade do bloco sai antes dele (`67-69`).
- A coluna do apiário fica, dele para baixo; o que está acima dele, não (`66`).
- O original não confere a dureza e apaga até a rocha-mãe. Aqui, o que não se quebra (dureza negativa: rocha-mãe, portais, barreira) fica, e a tentativa passa para outro lugar.

**Creeper:** cada jogador na área tem a sua chance. Quando ela sai, ouve-se o creeper ferido (`Creeper.java:76`; `CreeperEntity.java:103`, na 1.2.5) e o pavio dura dois intervalos, 40 ticks; enquanto queima, ninguém mais é sorteado (`47-50`, `84-91`). A explosão nasce no canto do bloco do apiário, quebra blocos e não põe fogo (`World.java:1615-1617`, na 1.2.5). Com vários jogadores, a força é a do **último** olhado, mesmo que outro a tenha provocado, e um com a armadura completa conta como 12 (`61-63`).

## Diferenças

São decisões do dono de 2026-12-22, menos a dos biomas das mutações, que é a leitura mais fiel do original, e as três marcadas com **(O)**, que são do orquestrador, de 2026-12-23, à espera da revisão do dono.

- **Chuva no Nether e no End:** as abelhas nunca param por chuva ali. No original, se chovia no mundo normal quando a dimensão carregava, a chuva ficava presa nela.
- **Biomas sem chuva:** todo bioma em que não chove nem neva dispensa a conferência da chuva. No original, só o deserto e as colinas dele (`Bee.java:189`).
- **Biomas novos:** os que não existiam na 1.2.5 recebem o clima mais próximo. No original, bioma fora da lista ficava sem abelhas.
- **Biomas das mutações:** contam os que hoje são o mesmo bioma da 1.2.5 ou uma variedade dele. A lista, com os que ficam de fora, está em `forestry-colmeias.md` § Biomas das mutações.
- **Flores novas:** a flor comum aceita todas as flores pequenas do jogo atual, mas as abelhas continuam plantando só papoula e dente-de-leão. No original, só essas duas serviam.
- **Regeneração da abelha beatífica (O):** aparece como nível II, para curar o mesmo que o nível I da 1.2.5.
- **Blocos da explosão da abelha creeper (O):** cada bloco quebrado cai com chance de 1 dividido pela força, de 8% a 17%, como nas explosões de hoje. No original, 30% (`Explosion.java:154`, na 1.2.5).
- **Rocha-mãe e radiação (O):** a abelha radioativa não apaga blocos que não se quebram. No original, apaga (`AlleleEffectRadioactive.java:66-71`).
- **Céu do Nether:** conta sempre como aberto. No original, um bloco opaco posto acima do apiário depois do terreno (pedra luminosa, fortaleza, teto do jogador) parava as abelhas.
