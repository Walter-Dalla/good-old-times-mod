# Forestry: base, recursos e peças

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado.

Esta é a parte 1 de 5 do Forestry: o minério de apatita e a sua geração, o solo de pântano e a turfa, as cinzas, o fertilizante e o composto, as três engrenagens, a máquina robusta, a chave inglesa e os dois fluidos (biomassa e biocombustível) com os seus baldes. Os motores e o gerador biológico ficam em `forestry-energia.md`.

Código: registro em `com.goodoldtimes.forestry.ForestryResources` (blocos e recursos), `ForestryItems` (peças), `ForestryFluids` (fluidos e baldes), chamados de `Forestry.register()`; a regra pura do solo de pântano em `BogEarthRule` e o bloco em `BogEarthBlock`; dados (modelos, loot, etiquetas, receitas, geração) em `ForestryData`, no datagen do cliente; texturas recortadas das folhas originais por `tools/cut-sprites.py`. Os ids ficam na tabela `### Forestry` de `ids.md`.

## Configuração do pacote: comportamento fixo

O arquivo de configuração do Forestry no modpack liga e desliga partes do mod. Aqui esses valores são o comportamento, sem chave de configuração:

- **Apatita gerada no mundo:** sim.
- **Cobre e estanho do Forestry** (minérios, lingotes, bloco de estanho): não existem. O cobre é o do jogo e o estanho é o do núcleo (`good-old-times:tin_ingot`).
- **Receita de bronze do Forestry** (cobre e estanho na bancada): desligada. O bronze continua vindo só do pó de bronze e do bloco de bronze.
- **Solo de pântano gerado no mundo:** não existe. O mod original nem tinha a opção; o solo de pântano só nasce da bancada.

## Minério de apatita

`good-old-times:apatite_ore`: pedra, dureza 3, resistência a explosões 3. A 1.2.5 definia 5, guardava × 3 e lia ÷ 5 na explosão, a mesma conta que fez a resistência 5 do minério de estanho virar 3. Só sai com picareta de pedra ou melhor (`#minecraft:needs_stone_tool`, `#minecraft:mineable/pickaxe`); sem a ferramenta certa não solta nada, como todo bloco de pedra da 1.2.5.

**Drop.** Minerado, dá uma `good-old-times:apatite`. Fortuna não aumenta o drop (a 1.2.5 não tinha esse bônus para ele). Explosões destroem parte dos drops, como nos minérios do jogo.

**Etiquetas.** O bloco e o seu item: `c:ores/apatite`. A apatita: `c:gems/apatite`.

## Solo de pântano

`good-old-times:bog_earth`: dureza 0,5, pá (qualquer nível, e a mão também colhe), som de grama, como o original. Propriedade `maturity` de 0 a 3, que nasce 0.

**Amadurecimento.** O bloco recebe ticks aleatórios. Em cada um, ele olha os nove blocos da sua própria camada (o quadrado 3 × 3 centrado nele, ele incluído). Se algum for água, parada ou corrente, sorteia-se uma chance em 13; se sair, a maturidade sobe 1, até 3. Sem água na camada, nada acontece. Água acima ou abaixo não conta.

**Aparência.** Abaixo de 3, a textura de solo de pântano; em 3, a de turfa.

**Drop.** Maduro (3): uma `good-old-times:peat` e uma terra (`minecraft:dirt`). Antes disso: um solo de pântano novo, com maturidade 0; o progresso se perde.

A regra é pura em `BogEarthRule`: `MAX_MATURITY` = 3; `moistened` diz se há água no 3 × 3; `mature` sobe a maturidade quando o sorteio de 1 em 13 dá 0 e ela está abaixo de 3; `drops` diz o que sai em cada maturidade.

## Itens

| Id | Nome | O que é |
|---|---|---|
| `good-old-times:apatite` | Apatite (Apatita) | drop do minério; `c:gems/apatite` |
| `good-old-times:peat` | Peat (Turfa) | do solo de pântano maduro; queima 1600 ticks na fornalha (oito itens) |
| `good-old-times:bituminous_peat` | Bituminous Peat (Turfa Betuminosa) | combustível de motor; sem receita nesta parte |
| `good-old-times:ash` | Ash (Cinzas) | da turfa na fornalha e dos motores; `c:dusts/ash` |
| `good-old-times:forestry_fertilizer` | Fertilizer (Fertilizante) | o fertilizante do Forestry; o `fertilizer` do IC2 é outro item |
| `good-old-times:compost` | Compost (Composto) | |
| `good-old-times:bronze_gear` | Bronze Gear (Engrenagem de Bronze) | `c:gears/bronze` |
| `good-old-times:copper_gear` | Copper Gear (Engrenagem de Cobre) | `c:gears/copper` |
| `good-old-times:tin_gear` | Tin Gear (Engrenagem de Estanho) | `c:gears/tin` |
| `good-old-times:sturdy_machine` | Sturdy Machine (Máquina Robusta) | |
| `good-old-times:forestry_wrench` | Wrench (Chave Inglesa) | pilha de 64, como o original, que não mudava o tamanho da pilha |

Todos são itens simples, 64 por pilha, e entram na aba criativa.

## Fluidos

`good-old-times:biomass` (Biomassa) e `good-old-times:biofuel` (Biocombustível), como o combustível do BuildCraft: nunca ficam no mundo como bloco, só em baldes, recipientes e tanques. Os baldes `good-old-times:biomass_bucket` e `good-old-times:biofuel_bucket` empilham 1 e devolvem o balde vazio quando usados na bancada. Para os tanques e canos de fluido, um balde cheio guarda um balde (81000 gotas) do seu fluido e um balde vazio aceita um balde de cada um. O fermentador faz a biomassa e o alambique, o biocombustível (`forestry-fermentacao.md`).

## Receitas

Todas na bancada, em forma (posição importa), com ids `good-old-times:<resultado>` ou `<resultado>_from_<o que entra>`. Metais por etiqueta: `#c:ingots/bronze`, `#c:ingots/copper`, `#c:ingots/tin`.

| Id | Resultado | Forma |
|---|---|---|
| `bog_earth` | 6 solos de pântano | terra nos quatro cantos, areia nos quatro lados, balde de água no meio |
| `forestry_fertilizer` | 8 fertilizantes | coluna do meio: areia, apatita, areia |
| `forestry_fertilizer_from_ash` | 2 fertilizantes | 8 cinzas em volta de uma areia |
| `compost` | 4 compostos | trigo acima, abaixo, à esquerda e à direita de uma terra |
| `compost_from_ash` | 1 composto | cinzas no mesmo desenho, em volta de uma terra |
| `sturdy_machine` | 1 máquina robusta | 8 bronzes em anel |
| `bronze_gear`, `copper_gear`, `tin_gear` | 1 engrenagem | 4 do metal em cruz em volta de uma engrenagem de pedra do BuildCraft |
| `forestry_wrench` | 1 chave inglesa | bronze no canto de cima à esquerda, no de cima à direita, no centro e no meio de baixo |

Na fornalha (só fornalha, 200 ticks, sem experiência, como o original): turfa vira cinzas (`ash_from_smelting_peat`).

O balde de água volta vazio na bancada, como na 1.2.5.

## Geração da apatita

Na 1.2.5: em cada chunk, 8 veios de 8 blocos, cada um numa coluna sorteada do chunk e numa altura uniforme de 16 a 91, substituindo só pedra.

Hoje: feature `good-old-times:ore_apatite` (veio do jogo, 8 blocos, só em `#minecraft:stone_ore_replaceables`), placed feature `good-old-times:ore_apatite` (contagem 8, espalhamento no chunk, altura uniforme absoluta 16…91, filtro de bioma) e o modificador `good-old-times:add_apatite_ore` em `#minecraft:is_overworld`, na etapa dos minérios subterrâneos.

## Diferenças

- **Veio.** Usa o veio do jogo, como o estanho. O veio original andava um passo a mais que o seu tamanho; aqui anda o tamanho. A diferença é um passo por veio, que o jogador não mede.
- **Alturas absolutas.** As alturas são as da 1.2.5 (16 a 91), num mundo que hoje desce abaixo de 0 e sobe mais: a apatita fica na mesma faixa de antes, não na mesma proporção do mundo.
- **Só pedra.** O deepslate não está em `#minecraft:stone_ore_replaceables` e não há variante de deepslate: não há apatita em deepslate. Granito, diorito e andesito, que hoje são pedra comum, também recebem.
- **Toque Suave.** Com Toque Suave o minério sai inteiro, a regra de hoje para todos os minérios.

## Feito na forestry-finish

- **Turfa betuminosa** (cinzas, turfa e própolis): `forestry-produtos.md` § Bancada.
- **Cinzas vindas das abelhas:** não são uma receita; são produto da espécie Fiendish (`apiculture/genetics/Allele.java:74`) e saem do apiário (`forestry-abelhas.md` e `forestry-apiario.md`).
- **Caixas:** `forestry-caixas.md`. **Listas das mochilas:** `forestry-mochilas.md` § Itens e receitas. **Conquistas:** `forestry-apicultor.md` § Conquistas. **Descrições dos itens:** as da abelha em `forestry-abelhas-itens.md`, as do hidromel e do infusor em `forestry-equipamento.md`.

## Parte 2: fábrica e líquidos

A parte 2 traz as oito máquinas de processamento, cinco líquidos novos e os recipientes que os levam. Todas as máquinas são de pedra, dureza 1,5, quebram com qualquer picareta e soltam o conteúdo dos espaços ao quebrar (o líquido dos tanques se perde). Todas, menos o umidificador, usam o MJ que chega dos motores e dos canos.

- **Máquinas (oito):** fermentador (resíduo e líquido viram biomassa, com combustível de fermentação), alambique (biomassa vira biocombustível), engarrafadora (enche e esvazia latas e cápsulas), tanque de chuva (junta água enquanto chove, no clima de hoje do bloco), carpinteira (receita em grade, com líquido e caixa opcionais), umidificador (apodrece o trigo até a palhada, sem gastar MJ), centrífuga (separa um item em produtos por chance) e espremedor (sementes, maçã e latas cheias viram líquido).
- **Líquidos (cinco):** óleo de sementes, suco de maçã, mel, hidromel e leite. Nenhum vira bloco no mundo, como a biomassa. O recipiente do hidromel é a garrafa de vidro (`short_mead`), e o do leite, o balde de leite do jogo.
- **Recipientes:** a lata, a cápsula de cera e a cápsula refratária, vazias e cheias de cada líquido que a versão original aceita. Também entram o trigo mofado, o trigo em decomposição, a palhada, a máquina endurecida, o graveto impregnado e a polpa de madeira.
- **Receitas:** vão em arquivos de dados, com os recursos por etiqueta (`#minecraft:saplings`, `#minecraft:logs`, `#c:seeds`). As receitas da engarrafadora saem da tabela de recipientes, não de arquivos.
- **Combustíveis nos motores:** o motor a biogás também queima leite, óleo de sementes e mel (números em `forestry-energia.md` § Combustíveis). O motor a combustão do BuildCraft queima biocombustível (`buildcraft-energia.md` § Combustíveis) e a refinaria faz biocombustível de biomassa (`buildcraft-fabrica-maquinas.md`).
- **Especificações:** `forestry-liquidos.md` (líquidos, recipientes, engarrafadora e tanque de chuva), `forestry-fermentacao.md` (fermentador, alambique e espremedor) e `forestry-oficina.md` (carpinteira, umidificador e centrífuga).

### Manias e diferenças para revisão

O que o dono do projeto pode querer rever, em uma linha cada. A regra completa está no documento citado, no capítulo `## Diferenças e manias` quando não há outro indicado.

Manias do original, mantidas:

- **Garrafa de água como balde inteiro:** vale 1000 unidades, ao encher e ao esvaziar (`forestry-liquidos.md`).
- **Latas e cápsulas perdidas:** esvaziadas numa máquina, somem; só balde e garrafa voltam vazios (`forestry-liquidos.md`; nos motores, `forestry-energia.md`).
- **Suco não é combustível de motor** (`forestry-liquidos.md` e `forestry-energia.md`).
- **Tanque de chuva em 11 passos:** o passo que começa a encher um recipiente também gasta energia (`forestry-liquidos.md`).
- **Umidificador que recebe MJ e nunca usa** (`forestry-oficina.md`).
- **Carpinteira e umidificador aceitam qualquer líquido por cano** e o gastam só pela quantidade (`forestry-oficina.md`).
- **Alambique parado com a barra cheia:** antes do primeiro lote, a tela mostra a barra inteira. O espremedor e a centrífuga, parados, não mostram barra (detalhe de tela, descrito só aqui).

Diferenças do original:

- **Primeira receita pelo id:** quando mais de uma serve, vale a ordem dos ids, não a de registro (`forestry-fermentacao.md`).
- **Recursos por etiqueta:** mudas e sementes (`forestry-fermentacao.md`) e troncos (`forestry-oficina.md` § Receitas).
- **Tanque de chuva pelo tempo de hoje:** recusado onde o bioma não tem precipitação ou onde cai neve (`forestry-liquidos.md`).
- **Canos em todas as faces:** a regra dos canos do original vale para qualquer bloco que use a busca de itens e de fluidos do Fabric, funis incluídos (`forestry-liquidos.md`).
- **Máquinas continuam ao recarregar o mundo:** o que estava em andamento segue de onde parou, também nas que recomeçavam no original (`forestry-liquidos.md`, `forestry-fermentacao.md` e `forestry-oficina.md`). Vale também para as fazendas: plantadores, colhedores e moinhos (`forestry-fazendas.md`, `forestry-colhedores.md` e `forestry-moinhos.md`).
- **Compartimento de produto só entrega:** nada entra nele à mão; o original aceitava qualquer item (`forestry-liquidos.md`, `forestry-fermentacao.md` e `forestry-oficina.md`). Exceção: o do umidificador, que também recebe a água (`forestry-oficina.md`).
- **A carpinteira não passa do limite da pilha** ao puxar de um vizinho; o original passava (`forestry-oficina.md`). Ela puxa só dos quatro lados, como no original (`forestry-oficina.md` § Carpinteira).
- **Recipientes de outros mods também abastecem o motor a biogás e o gerador biológico**, quando dão exatamente um balde de um líquido da máquina; no original, só os da tabela (`forestry-energia.md` § Motor a biogás; a tabela em `forestry-liquidos.md` § Recipientes).
- **Dica do medidor:** com o mouse sobre o tanque, a tela mostra o líquido e a quantidade; as telas da 1.2.5 não mostravam (detalhe de tela, descrito só aqui).

## Fazendas automáticas

A parte 3 traz as fazendas que trabalham sozinhas, com o MJ do BuildCraft. Um plantador prepara o terreno e planta, um colhedor corta o que está no ponto e os moinhos ajudam em volta.

- **Solo e mudas** (`forestry-cultivo.md`): o húmus, que se gasta até virar areia, e as três mudas de fazenda, que viram árvore, seringueira ou cogumelo. O mesmo capítulo traz a varredura da área e a regra de saída por canos e baús.
- **Sete plantadores** (`forestry-fazendas.md`): arboreto, plantação de seringueiras, fazenda, fazenda de abóboras, de turfa, de cogumelos e de fungo do Nether. Cada um limpa o terreno uma vez, põe o solo e a água e planta; a de turfa não planta.
- **Nove colhedores** (`forestry-colhedores.md`): lenhador, colheitadeira, turfeira, colheitadeira infernal e os de abóboras, cactos, cogumelos, cana-de-açúcar e borracha. O lenhador também corta seringueiras e recolhe do chão as mudas delas e a resina.
- **Três moinhos** (`forestry-moinhos.md`): o silvicultor faz crescer uma planta por catalisador, o fazedor de chuva liga ou desliga a chuva e o moinho de seiva tira resina das seringueiras. O fazedor de chuva é o único que não usa MJ.

A plantação de seringueiras e o colhedor de borracha não têm receita: só aparecem na lista do criativo. Na sobrevivência, quem planta a muda de seringueira é o arboreto, e quem corta a árvore é o lenhador.

O silvicultor se faz na bancada com diamante nos quatro cantos, vidro no meio de cada lado e qualquer um dos sete plantadores (`#good-old-times:planters`) no centro. O original tinha uma segunda receita, com o diamante industrial do IC2, que não existe aqui.

## Feito na forestry-finish: o que a parte 2 e a parte 3 deixaram

- **Receitas de abelha nas máquinas:** a centrífuga, o espremedor de gota de mel, melada, fósforo e cápsulas, o hidromel feito da melada e as duas cápsulas vazias (`forestry-produtos.md`).
- **Húmus pela carpinteira, catalisador, fazedor de chuva e as duas cargas** (`forestry-integracoes.md` § As receitas que faltavam). Com o catalisador na bancada, o silvicultor funciona na sobrevivência.
- **Caixas e as suas receitas** (`forestry-caixas.md`), **kits e ferramentas de bronze** (`forestry-equipamento.md`) e **mochilas de nível 2** (`forestry-mochilas.md`).
- **Gatilhos das portas lógicas** (`buildcraft-portoes.md` § Gatilhos do Forestry) e **células e lata de combustível do IndustrialCraft 2**, com os 8 solos de pântano feitos com uma célula de água (`forestry-integracoes.md`).

Continua em aberto:

- **Três mutações de abelha e o seu júbilo** (`darkened`, `reddened` e `omega`): esperam os relés do Equivalent Exchange 2 (P-040); os blocos de matéria escura e vermelha sobre os quais o apiário fica já existem (`dark_matter_block` e `red_matter_block`). Ver `forestry-abelhas.md` § O que não se alcança.
- **Segunda receita do silvicultor**, com o diamante industrial do IndustrialCraft 2, que não existe aqui.

## Abelhas, mochilas e o resto (partes 4 e 5)

- `forestry-abelhas.md`: as espécies, os genes, o clima, a herança, o trabalho, as flores e os efeitos.
- `forestry-apiario.md`: o apiário, o analisador de abelhas e o localizador de habitat.
- `forestry-colmeias.md`: o clima de cada bioma, as colmeias no mundo e o zangão das masmorras.
- `forestry-produtos.md`: favos, gotas, ceras e o que as máquinas e a bancada fazem com eles.
- `forestry-apicultor.md`: o baú do apicultor, a armadura e as conquistas.
- `forestry-abelhas-itens.md`: a abelha como item, o coletor, o bloco da colmeia e o registro de descobertas.
- `forestry-mochilas.md`: as mochilas, os modos, a coleta, a troca com um baú e o reabastecimento.
- `forestry-caixas.md`: as 57 caixas.
- `forestry-equipamento.md`: ferramentas de bronze, kits, comida, hidromel e infusor.
- `forestry-integracoes.md`: o que liga o Forestry ao IndustrialCraft 2 e ao BuildCraft, e a tabela de todas as receitas.

### Manias e diferenças para revisão

Uma linha cada; a regra completa está no documento citado, no capítulo de diferenças ou de manias quando não há outro indicado.

Decididas pelo dono do projeto:

- **Biomas novos com o clima mais próximo** (`forestry-colmeias.md`).
- **Flor comum aceita toda flor pequena**, mas as abelhas só plantam papoula e dente-de-leão (`forestry-abelhas.md`).
- **Queda da colmeia:** os itens dividem o mesmo genoma, podem sair duas princesas, e a cor da princesa segue o genoma dela (`forestry-abelhas-itens.md`).
- **`darkened`, `reddened` e `omega` existem sem as suas mutações** (`forestry-abelhas.md` § O que não se alcança).
- **`vindictive`, `vengeful` e `avenging` existem e nada as produz**, como no original (mesma seção).
- **`leporine` só de 6 a 15 de abril**, pela data do computador (mesma seção).
- **Céu sempre aberto no Nether** (`forestry-apiario.md`).
- **Abelhas do Nether e do End nunca param por chuva** (`forestry-apiario.md`).
- **Bioma sem precipitação dispensa a conferência da chuva**, não só o deserto (`forestry-apiario.md`).
- **Um hidromel só, sempre com o enjoo** (`forestry-equipamento.md`).
- **Mochilas aceitam por etiqueta**, com as famílias de hoje (`forestry-mochilas.md`).
- **Mochila travada ainda se esvazia num baú** (`forestry-mochilas.md`).
- **O antídoto limpa também os efeitos bons** (`forestry-equipamento.md`).
- **Sem a barraca** do original.
- **A colmeia do End é gerada;** na 1.2.5 o código existia e nunca rodava (`forestry-colmeias.md`).
- **200 usos nas ferramentas de bronze e 10 no coletor**, um a menos que na 1.2.5 (`forestry-equipamento.md` e `forestry-abelhas-itens.md`).

Mantidas do original:

- **Alturas das colmeias:** as da 1.2.5; montanha acima de 94 fica sem colmeia (`forestry-colmeias.md`).
- **Produtos perdidos:** o que não cabe no apiário some, e os filhotes à espera se perdem quando o bloco quebra (`forestry-apiario.md`).
- **A contagem de descobertas passa do total de 25** (`forestry-abelhas-itens.md` § Registro de descobertas).
- **O primeiro espaço vazio ganha** de uma pilha igual mais adiante, na troca da mochila com um baú (`forestry-mochilas.md`).
- **A marca de mudança do reabastecimento nunca é desligada** (`forestry-mochilas.md`).
- **Tecer a mochila de nível 2 apaga** o conteúdo, o nome e o modo da de nível 1 (`forestry-mochilas.md`).
- **As ferramentas de bronze do Forestry não se encantam**, e a picareta minera obsidiana (`forestry-equipamento.md`).
- **A centrífuga aceita qualquer item:** filhotes que um funil leve do apiário a ela ficam na entrada (`forestry-oficina.md`).
- **O localizador procura até 240 blocos;** mais longe, só em chunks carregados (`forestry-apiario.md`).
- **Pouco combustível ou recurso numa máquina que não os tem:** a porta lógica lê como pouco (`buildcraft-portoes.md` § Gatilhos do Forestry).

À espera da revisão do dono do projeto:

- **A abelha beatífica dá Regeneração II**, que cura hoje o que a I curava (`forestry-abelhas.md`).
- **A explosão da abelha creeper solta de 8 % a 17 % dos blocos;** na 1.2.5, 30 % (`forestry-abelhas.md`).
- **A abelha radioativa poupa blocos que não se quebram;** na 1.2.5 apagava até a rocha-mãe (`forestry-abelhas.md`).
- **Biomas de hoje que servem às mutações** (`forestry-colmeias.md` § Biomas das mutações).
- **Taigas sem neve não têm colmeia** (`forestry-colmeias.md`).
- **Lista do criativo:** mostra 8 favos, 2 gotas e a própolis pulsante que a 1.2.5 escondia, enquanto as abelhas secretas continuam fora dela (`forestry-produtos.md` e `forestry-abelhas-itens.md`).
- **A mochila não enche a mão secundária** nem troca com o cofre pessoal de outro jogador ou com um baú trancado (`forestry-mochilas.md`).
- **A picareta de bronze solta tijolos, fornalhas e escadas;** na 1.2.5 quebravam sem soltar nada (`forestry-equipamento.md`).
- **A caixa de nikolita funciona;** na 1.2.5 não tinha conteúdo. **No criativo, abrir uma caixa não a gasta** (`forestry-caixas.md`).
- **O analisador não mostra o nome científico**, e a ferramenta de mão aberta fica presa no seu espaço (`forestry-apiario.md`).
- **As partículas das abelhas** usam a mistura comum e somem com as partículas em "mínimas" (`forestry-apiario.md`).
- **A armadura do apicultor se conserta com seda tecida, se encanta e recebe enfeites** (`forestry-apicultor.md`).
- **Células do IndustrialCraft 2 esvaziadas numa máquina são gastas**, como na 1.2.5; antes desta execução voltavam vazias (`forestry-integracoes.md`).
- **O clique com uma célula cheia num tanque ou numa refinaria do BuildCraft ainda devolve a célula vazia;** na 1.2.5 ela era gasta. Fica assim, ou passa a ser gasta como nas máquinas? (`forestry-integracoes.md`)

Limite dos testes: o mundo de teste é um mundo normal, então as dimensões de verdade do Nether e do End ficam para a conferência no jogo (`forestry-apiario.md` § Testes).
