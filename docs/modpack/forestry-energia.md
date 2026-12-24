# Forestry: energia (motores)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`energy/Engine.java`, `TileEngine.java`, `EngineCopper.java`, `EngineBronze.java`, `EngineTin.java` e a tabela de combustíveis em `ForestryCore.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.energy`, em Java puro (sem classe do jogo), testado sem abrir o jogo. O mundo entra como parâmetro (sinal de redstone, tempo do mundo, receptor da frente) ou por funções de retorno declaradas em cada regra (o que o motor tira de inventários e tanques). Do BuildCraft o pacote usa só `MjReceiver`, `MjSide` e `MjBuffer` (ver `buildcraft-energia.md` § MJ): os motores do Forestry entregam MJ a qualquer receptor do BuildCraft.

## Motores

Os três motores do Forestry (a turfa, a biogás e elétrico) seguem uma regra comum, em `ForestryEngineRule`; cada um tem a sua classe para o que muda. Diferem dos motores do BuildCraft em três pontos: têm **energia e calor** separados, o **estágio vem do calor** (não da energia) e **nunca explodem**.

### Números

| | A turfa | A biogás | Elétrico |
|---|---|---|---|
| energia máxima | 20000 | 100000 | 10000 |
| máximo entregue por golpe | 200 | 500 | 200 |
| calor máximo | 3000 | 3000 | 3000 |

### Energia

- **Somar** (queima, energia recebida): soma e corta na energia máxima do tipo. Nunca explode.
- **Tirar** para entregar, entre um mínimo e um máximo: nada se a energia está abaixo do mínimo; senão o menor entre o máximo pedido, o limite por golpe do tipo e a energia guardada. Uma consulta sem tirar devolve o mesmo número e não muda nada.

### O motor como receptor

Todo motor do Forestry também recebe MJ de outro motor. O reservatório dele (`MjBuffer`) tem recebimento mínimo 10, máximo 200, ativação 10, capacidade 100000, a perda padrão e não pede energia a canos (pedido 0). O trabalho desse reservatório usa entre 1 e 200 e soma ao motor **95 % disso, arredondado para baixo** (conta em número fracionário, depois truncada): 100 recebidos viram 95, 30 viram 28; de 250 recebidos, 200 passam (viram 190) e 50 ficam no reservatório. Abaixo de 10 guardados o trabalho não roda.

### Estágio pelo calor

O estágio vem do calor dividido pelo calor máximo (`HeatStage`):

| Calor / calor máximo | Estágio | Velocidade do pistão |
|---|---|---|
| abaixo de 0,25 (inclui calor negativo) | `COOL` (frio) | 0,03 |
| de 0,25 a abaixo de 0,5 | `WARMED_UP` (aquecido) | 0,04 |
| de 0,5 a abaixo de 0,75 | `OPERATING` (em operação) | 0,05 |
| de 0,75 até 1, incluído | `OVERHEATING` (superaquecido) | 0,06 |
| acima de 1 | `EXPLODING` | 0 (o pistão para) |

Com calor máximo 3000: frio até 749, aquecido de 750 a 1499, em operação de 1500 a 2249, superaquecido de 2250 a 3000. O último estágio só tem o nome de explosão: o motor não explode, apenas o pistão para.

### Tique do motor

A cada tique do servidor, nesta ordem:

1. **Reservatório.** O tique do receptor, com a passagem de energia acima como trabalho.
2. **Atualização do tipo** (seções abaixo).
3. **Golpe do pistão**, com a velocidade do estágio atual. O golpe tem ida e volta.
   - Com golpe em andamento, o progresso cresce pela velocidade. Na ida, no primeiro tique em que o progresso passa de 0,5, o golpe vira volta e o motor entrega ao bloco da frente: tira entre o mínimo e o máximo de recebimento do receptor e, se tirou algo, o receptor recebe pela face voltada para o motor. Fora isso, quando o progresso chega a 1, o golpe termina (progresso e parte voltam a 0).
   - Sem golpe, um golpe começa só se o bloco tem **sinal de redstone** e há na frente um receptor que aceitaria algo (consulta sem tirar acima de 0). Esse começo é avisado a quem chamou (o cliente precisa ser sincronizado).
   - O golpe que já começou vai até o fim mesmo se o sinal cair ou o receptor sumir; sem receptor na hora da entrega, a energia não sai.
4. **Perda de calor** do tipo.
5. **Ganho de calor** do tipo.
6. **Queima** do tipo.

Passo a passo (contas em número fracionário, como no original): frio, a 0,03 por tique, a entrega acontece na 17ª soma depois do tique do começo e o golpe termina na 34ª; superaquecido, a 0,06, na 9ª e na 17ª. No tique seguinte ao fim pode começar outro.

### O bloco no mundo

Os três motores são um bloco cada (`peat_fired_engine`, `biogas_engine`, `electrical_engine`), da classe `ForestryEngineBlock`; o motor a turfa e o a biogás usam a entidade de bloco `forestry_engine` (`ForestryEngineBlockEntity`) e o elétrico a sua, `electrical_engine` (`ElectricalEngineBlockEntity`, ver a seção dele). Dureza 3,5, de pedra: quebrado com qualquer picareta, cai ele mesmo.

- **Direção.** A direção do motor é uma propriedade do bloco (`facing`, seis valores). Um motor novo aponta para **oeste**. Ao ser colocado, e a cada clique com uma chave, ele gira para a primeira face, depois da atual, cujo vizinho recebe MJ, na ordem cíclica baixo, cima, norte, sul, oeste, leste (de oeste: leste, baixo, cima, norte, sul e por fim oeste). Sem receptor em volta, fica onde está.
- **Chaves.** A do Forestry (`forestry_wrench`), a do BuildCraft (`buildcraft_wrench`) e a do IndustrialCraft 2 (`ic2_wrench`, que passa o clique adiante porque o motor não é um bloco que ela gira por conta própria).
- **Cliques.** Agachado, nenhum clique faz nada. Com uma chave, gira. Com outra coisa ou de mão vazia, abre a tela do motor a turfa ou do a biogás; o elétrico não tem tela (com bateria, ver a seção dele).
- **Pó verde.** Enquanto o bloco recebe sinal de redstone, sobe pó verde nos quatro lados, baixo em cada face.
- **Canos.** Um cano desenha a ligação com todas as faces do motor, menos a da frente.
- **Tique.** O servidor roda um tique da regra por tique, com o sinal de redstone do bloco, o tempo do mundo e o receptor de MJ do bloco da frente. O cliente recebe calor, estágio, golpe, velocidade do pistão e aparência de queima quando um golpe começa e a cada 20 tiques; entre duas sincronizações, move o pistão sozinho.
- **Item.** Mostra o motor inteiro, virado para cima, a um quarto do golpe, como o original: tronco frio, pistão a 3/16 acima da caldeira (2,995/16 no original, arredondado ao pixel) e três fatias do fole, a terceira escondida dentro do pistão.
- **Receptor.** Toda face de um motor responde à busca de MJ com o reservatório dele (o motor como receptor, acima).
- **Salvo**, para os três: energia (`energy`), calor (`heat`, com sinal), progresso do pistão (`progress`), o reservatório de MJ (`mj`) e os compartimentos (`Items`), além das chaves de cada tipo.

Código: `ForestryEngineRule.tick(powered, worldTime, front)` devolve se um golpe começou; `energy`, `heat`, `progress`, `strokePart` (0 parado, 1 ida, 2 volta) e `facing` têm leitura e escrita (para salvar e carregar); `stage()`, `pistonSpeed()`, `burning()` e `buffer()` são lidos pelo bloco.

## Combustíveis

`EngineFuels`, duas tabelas imutáveis, com ids em texto:

| Item (motor a turfa) | MJ por tique | Tiques de queima por item |
|---|---|---|
| `good-old-times:peat` (turfa) | 1 | 5000 |
| `good-old-times:bituminous_peat` (turfa betuminosa) | 2 | 6000 |

| Fluido (motor a biogás) | MJ por tique | Tiques por ciclo de 1000 unidades | Multiplicador da perda de calor |
|---|---|---|---|
| `minecraft:water` (água) | 1 | 1000 | 2 |
| `good-old-times:biomass` (biomassa) | 5 | 10000 | 1 |
| `good-old-times:milk` (leite) | 2 | 40000 | 1 |
| `good-old-times:seed_oil` (óleo de sementes) | 3 | 10000 | 1 |
| `good-old-times:honey` (mel) | 1 | 10000 | 1 |

Fluido de aquecimento do motor a biogás: `minecraft:lava`, 8 de calor por unidade. 1000 unidades são um balde.

## Motor a turfa

Queima um item de combustível por vez (tabela acima), tirado do compartimento de combustível; tem quatro compartimentos de resíduo, onde cai a cinza. Código: `PeatEngineRule`, com as funções de retorno de `PeatEngineRule.Inventory` (item do compartimento de combustível, tirar um, há resíduo livre, oferecer uma cinza, despejar nos canos).

- **Atualização:** nenhuma.
- **Queima** (último passo do tique):
  - Com tempo de queima restante: gasta 1 tique, conta 1 para a cinza e soma o MJ por tique do item que está queimando. Isso continua **mesmo sem redstone**.
  - Sem tempo restante e **com redstone**: se o compartimento de combustível tem um item da tabela **e** há um compartimento de resíduo livre (vazio, ou com cinza abaixo de 64), tira um item e começa a queimá-lo (tempo de queima e tempo total vêm da tabela). Nesse tique não há MJ. Sem resíduo livre, o motor não pega combustível.
- **Cinza:** a cada 7500 tiques de queima, uma cinza é oferecida aos compartimentos de resíduo; o contador volta a 0 **mesmo que nenhum compartimento a aceite** (a cinza se perde). Em seguida o resíduo é oferecido aos canos de itens vizinhos, menos o da frente.
- **Perda de calor:** 1 quando superaquecido, ou quando não está queimando nem tem redstone; senão 0. **Sem piso:** parado e sem redstone, o calor desce abaixo de 0 sem limite.
- **Ganho de calor:** 1 enquanto queima, exceto no estágio em operação; cortado no calor máximo. Por isso o calor sobe até 1500 e para lá (em operação, pistão a 0,05); o superaquecimento só aparece com um valor carregado.

Passo a passo, com turfa, redstone sempre ligado e combustível à vontade: tique 0 pega a primeira turfa; tiques 1 a 5000 queimam (energia 5000, calor 1500); o tique 5001 pega a segunda, sem MJ; a primeira cinza sai no tique 7501 (7500 tiques de queima), com energia 7500.

- **No mundo:** compartimento 0 de combustível e 1 a 4 de resíduo. A cinza nova é posta no primeiro compartimento de resíduo vazio ou com cinza abaixo de 64. Ao despejar, cada pilha de resíduo entra, até onde couber, nos canos de itens vizinhos (só canos) de todas as faces menos a da frente. O compartimento de combustível aceita só combustível da tabela e os de resíduo não aceitam nada, nem pela mão nem pela automação. Automação (funis, canos, qualquer bloco que use a busca de itens), em todas as faces menos a da frente: entra combustível; sai só cinza, dos compartimentos de resíduo. Quebrado, o motor derruba o que guarda.
- **Tela** (`peat_fired_engine`): os cinco compartimentos nas posições do original, o inventário do jogador e o tempo de queima restante e total (para a chama). O título é o nome do motor.

Salvo: tempo de queima (`burnTime`), tempo total (`totalBurnTime`), id do item que queima (`fuelItem`), contador da cinza (`ash`), além de energia, calor e progresso comuns.

## Motor a biogás

Queima fluido em ciclos de 1000 unidades, só quando está quente; tem um tanque de combustível e um tanque de aquecimento, de 10000 unidades cada, e um compartimento para recipientes. Código: `BiogasEngineRule`, com a função de retorno de `BiogasEngineRule.ContainerSlot` (fluido do recipiente no compartimento, esvaziar o recipiente) e os tanques em `BiogasEngineRule.Tank`.

- **Tanques:** cada tanque guarda um só fluido; aceita um fluido quando está vazio ou já guarda o mesmo, até a capacidade (devolve quanto pegou: tudo, ou o espaço que sobrava). Os combustíveis da tabela vão para o tanque de combustível, a lava para o de aquecimento; outro fluido é recusado. Um tanque que esvazia continua marcado com o último fluido (vale para o multiplicador de perda) até outro fluido entrar.
- **Atualização:** se o compartimento tem um recipiente cheio de combustível ou de lava e o tanque certo tem espaço para as 1000 unidades inteiras, o tanque as recebe e o recipiente é esvaziado (o balde vira balde vazio; a lata ou cápsula some).
- **Queima**, só **com redstone** e com combustível no tanque ou tempo de queima restante:
  1. Calor acima de 1500 com o motor desligado: o desligamento acaba. Senão, desligado e com lava: soma 8 de calor (cortado no máximo) e gasta 1 unidade de lava.
  2. Calor acima de 1000: com tempo de queima, gasta 1 tique e soma o MJ por tique do combustível; sem tempo, começa um ciclo: tempo de queima da tabela e 1000 unidades saem do tanque (nunca abaixo de 0; um ciclo começa mesmo com menos de 1000). O tique que começa um ciclo não dá MJ.
  3. Calor 1000 ou menos: o motor desliga.
- **Perda de calor**, só com calor acima de 0: 1 queimando, 2 sem queimar, vezes o multiplicador do combustível do tanque (água 2, os outros 1).
- **Ganho de calor**, só com calor acima de 0: 3 acima de 75 % do máximo (2250), 1 acima de um quinto (600), sem corte no máximo.

Um motor novo tem calor 0: no primeiro tique com redstone e combustível, desliga; só a lava o aquece (o calor 0 não perde nem ganha). Passo a passo com água, calor inicial 2000 e 10000 unidades, redstone ligado: o motor desliga depois de 998 tiques, com calor 1000, energia 996 e 9000 unidades; com 1000 de lava, o desligamento acaba depois de mais 73 tiques, com calor 1501, 928 de lava, energia 1068 (acima de 1000 de calor ele queima mesmo desligado) e um novo ciclo já tirou outras 1000 unidades.

- **No mundo:** os dois tanques recebem fluido (canos de fluido, qualquer bloco que use a busca de fluidos) em todas as faces menos a da frente, só entrada, contados em unidades de 81 gotas (1000 por balde). O compartimento aceita só um recipiente cheio de um líquido que o motor usa (um combustível da tabela ou lava), pela mão, pelo shift-clique e pela automação de itens, esta em todas as faces menos a da frente; suco, biocombustível e recipientes vazios são recusados, e nada sai pela automação, nem o balde vazio. Quem diz o líquido é primeiro a tabela de recipientes (`LiquidContainers`; ver `forestry-liquidos.md`): balde, garrafa de água, lata ou cápsula cheios, 1000 unidades cada. Um item fora da tabela, de qualquer mod, diz ele mesmo o que guarda (`FluidContainers`). Cada recipiente despeja 1000 unidades (um balde) por vez, uma vez por tique, e só quando cabem as 1000; um item fora da tabela que não consegue dar exatamente um balde é recusado, e um que guarda mais dá um balde por tique. O balde deixa o balde vazio e a garrafa de água o frasco de vidro; a lata e a cápsula são gastas, sem devolver a vazia. Um item fora da tabela deixa o que ele mesmo diz que sobra (a célula do IndustrialCraft 2, a célula vazia), só o último de uma pilha; os outros são gastos. Uma pilha de itens que ainda teriam líquido depois de dar um balde não despeja: é preciso pôr um por vez.
- **Tela** (`biogas_engine`): o compartimento na posição do original, o inventário, o tempo de queima restante e total, as unidades e o fluido de cada um dos dois tanques. O título é o nome do motor. Os dois medidores (16 × 58), combustível em (78, 19) e aquecimento em (96, 19), enchem de baixo com o desenho do líquido que o tanque guarda, em ladrilhos de 16; o de cima, cortado, mostra as primeiras linhas do sprite. A escala vem por cima do medidor inteiro, só quando o líquido enche ao menos uma linha.

Salvo: tempo de queima (`burnTime`), tempo total (`totalBurnTime`), fluido e quantidade do tanque de combustível (`fuel`, `fuelQty`), quantidade do tanque de aquecimento (`heatingQty`), desligado (`shutdown`).

## Motor elétrico

Transforma EU (IndustrialCraft 2) em MJ. Tem um reservatório de EU e não tem tela. Código: `ElectricalEngineRule`.

- **Da rede:** sem redstone, devolve todo EU oferecido. Com redstone, enche o reservatório só até 12 e devolve o resto; aceita pacote de qualquer tamanho (não explode). Pede EU à rede só com redstone e reservatório abaixo de 11. Se o reservatório já está acima de 12 (depois de uma bateria) e chega um pacote com redstone, o reservatório cai para 12 e o motor devolve o pacote mais o excesso, como no original; a rede não chega a fazer isso, porque com 11 ou mais o motor não pede.
- **Da bateria:** um clique com bateria RE, cristal de energia ou cristal lapotron na mão, com o reservatório abaixo de 60000, pede à bateria até o espaço que falta para 60000 (nível 2, sem o limite de transferência) e soma o que ela deu. É um clique sem estar agachado, sem ser com chave.
- **Queima**, todo tique, **com ou sem redstone**: com 6 EU ou mais, 6 saem e 2 MJ entram. Está "queimando" enquanto tem 6 ou mais.
- **Calor:** nenhum. Não perde nem ganha: o calor fica 0, o estágio é sempre frio e o pistão anda a 0,03. O original calculava um ganho de 1 enquanto frio mas nunca o aplicava.

Passo a passo: 600 EU em 150 tiques dão 100 queimas, 200 MJ, e o reservatório zera; o calor continua 0.

- **No mundo:** é um nó da rede de EU (por isso tem entidade de bloco própria, `electrical_engine`: a rede reconhece um nó pela classe). Aceita EU por todas as faces, não envia por nenhuma, nunca explode.

Salvo: o reservatório de EU (`eu`).

## Gerador

O gerador biológico (`bio_generator`, original `MachineGenerator`) transforma biomassa ou biocombustível em EU para a rede do IndustrialCraft 2. Tem um tanque de 10000 unidades de um só fluido, um reservatório de EU de máximo 30000 e um compartimento para recipientes. Código: `BioGeneratorRule`, com o mesmo `BiogasEngineRule.ContainerSlot` e o mesmo `BiogasEngineRule.Tank` do motor a biogás.

- **Tanque:** aceita só biomassa e biocombustível, um de cada vez (com a mesma regra dos tanques do motor a biogás: vazio ou o mesmo fluido, até a capacidade).
- **Tique**, nesta ordem:
  1. Com fluido no tanque e o reservatório em no máximo 29990 (o máximo menos 10): biocombustível manda um pacote de **32** EU e gasta 1 unidade **a cada dois tiques** (uma marca alterna a cada tique; a unidade sai quando ela já estava ligada); biomassa manda um pacote de **8** EU e gasta 1 unidade **por tique**. O que a rede não pegou entra no reservatório.
  2. Senão, com o reservatório acima de 0: tira até **20** dele, manda esse pacote e põe de volta o que a rede não pegou.
  3. Depois, como no motor a biogás: um recipiente cheio de biomassa ou biocombustível no compartimento despeja as 1000 unidades se elas cabem inteiras no tanque (o balde vira balde vazio; a lata ou cápsula é gasta, uma por tique); outro fluido não entra no compartimento. Leite, óleo de sementes e mel, combustíveis do motor a biogás, não servem ao gerador.
- **Sem consumidor:** todo pacote volta, o reservatório sobe 32 (ou 8) por tique e o combustível para de ser gasto quando ele passa de 29990. Passo a passo com 10000 de biocombustível e nenhum consumidor: depois de 938 tiques o reservatório tem 30016 e o tanque 9531; daí em diante os pacotes de 20 voltam inteiros e nada muda. Com biomassa: 3749 tiques, 29992 no reservatório, 6251 no tanque.
- **Escoamento:** sem combustível (ou com o reservatório cheio), 50 EU guardados saem em pacotes de 20, 20 e 10, se a rede pega tudo. Com o reservatório cheio e combustível, o gerador escoa 20 num tique e no tique seguinte, já abaixo de 29990, volta a queimar.
- **Nível do tanque** (visto de fora): vazio abaixo de 5 % do tanque, baixo abaixo de 30 %, médio abaixo de 60 %, alto abaixo de 90 %, máximo a partir daí (porcentagem inteira, arredondada para baixo).

- **No mundo:** dureza 1,5, quebrado com qualquer picareta, deixa cair a si mesmo e espalha o conteúdo do compartimento. É uma fonte da rede de EU: envia por todas as faces, não recebe por nenhuma; declara à rede pacote máximo 20 (ver § Diferenças e manias). O tanque recebe biomassa e biocombustível por qualquer face (só entrada, unidades de 81 gotas); o compartimento aceita, pela mão e pela automação de itens (por qualquer face), só recipientes cheios desses dois fluidos, com a mesma leitura do motor a biogás, e nada sai pela automação. Motores podem apontar para ele: o gerador se apresenta como receptor de MJ que não aceita nada (mínimo 0, máximo 0, pedido 0), então o motor nunca começa um golpe (o original o configurava assim). Está virado para um lado (`facing`, horizontal): colocado por um jogador, aponta de volta para ele; o lado só muda o desenho.
- **Tela** (`bio_generator`): o compartimento na posição do original, o inventário, as unidades e o fluido do tanque, o reservatório e o seu máximo. O título é o nome do gerador e é o único texto (sem o rótulo do inventário). A barra de energia, de 18 de altura, cresce para a direita com o reservatório em escala de 49; o medidor do tanque (16 × 58) é desenhado como os do motor a biogás.
- **Desenho no mundo:** a máquina inteira é desenhada pelo renderizador: duas placas de 16 × 4 × 16 e dois tanques de 12 × 16 × 6 lado a lado entre elas (o de recurso no desenho do seu nível, o de produto sempre vazio). Em pé (como no item), as placas ficam embaixo e em cima; no mundo a máquina está deitada: virada para oeste, as placas são as paredes leste e oeste, e para as outras direções esse desenho gira em torno do eixo vertical, um quarto de volta no sentido horário (visto de cima) para norte, meia volta para leste, três quartos para sul.
- **Receita:** lingotes de ouro nas colunas da esquerda e da direita, vidro no centro de cima e de baixo, máquina robusta no meio.

Salvo: o reservatório (`eu`), fluido e quantidade do tanque (`fuel`, `fuelQty`) e a marca do meio tique (`halfTick`).

## Diferenças e manias

Manias do original mantidas, porque o jogador as via:

- **Calor negativo do motor a turfa.** Parado e sem redstone, o motor perde 1 de calor por tique sem piso, e o valor negativo é salvo. Efeito: um motor que ficou muito tempo parado continua frio (pistão a 0,03) por tantos tiques de queima a mais quantos foram os de calor negativo, antes de começar a aquecer.
- **Cinza perdida.** Com os quatro compartimentos de resíduo cheios, a cinza dos 7500 tiques se perde (o motor só deixa de pegar combustível novo).
- **Calor acima do máximo no motor a biogás.** O ganho de calor não é cortado: com biomassa acima de 2250, o motor ganha 3 e perde 1 (queimando) ou 2 (parado) por tique, passa de 3000 e não volta a esfriar; acima do máximo o pistão para (velocidade 0). Não explode. Na prática a lava só aquece até pouco acima de 1500 e a queima de biomassa entre 600 e 2250 empata ganho e perda, então esse calor só aparece com um valor carregado.
- **Ciclo com menos de 1000 unidades.** O motor a biogás começa um ciclo inteiro mesmo com o tanque quase vazio.
- **Suco de maçã não queima.** O original registrava o suco como combustível do motor a biogás na chave do mel, com os mesmos números; só o mel vale e o suco é recusado.
- **Motor elétrico sempre frio.** O ganho de calor do original nunca era aplicado: o calor fica 0 e o pistão sempre na velocidade mais lenta.
- **Motor elétrico queima sem redstone.** O EU já guardado (de uma bateria, até 60000) continua virando MJ sem sinal; só a entrega pelo pistão precisa de redstone.
- **Reservatório do motor elétrico acima de 12.** Um pacote da rede com redstone derruba um reservatório cheio por bateria para 12 (a rede não chega a isso, ver a seção do motor).
- **Pacote do gerador maior que o declarado.** O gerador biológico declara à rede um pacote máximo de 20 EU, mas com biocombustível manda pacotes de 32 (e com biomassa, de 8). O 20 declarado só limita a busca de caminhos da rede (um caminho com perda que chegaria a 20 não é seguido); os pacotes de 32 saem assim mesmo.
- **Reservatório do gerador acima do máximo.** O teste do reservatório é feito antes do pacote: com 29990 guardados e nenhum consumidor, um pacote de 32 volta inteiro e o reservatório chega a 30022.
- **Lata perdida.** O motor a biogás e o gerador biológico gastam a lata ou a cápsula que esvaziam: a vazia não volta (só o balde e a garrafa deixam o recipiente). Nos tanques e canos de outros mods, a lata vazia volta.

Diferença: o tanque a biogás do original marcava o fluido de um tanque vazio até numa consulta sem encher; aqui só o enchimento real marca o fluido (só afeta o multiplicador de perda de um tanque vazio).

Diferença: a automação do original seguia a regra dos canos (combustível entra, cinza sai, por qualquer face menos a frente); aqui a mesma regra vale para qualquer bloco que use a busca de itens do Fabric, funis incluídos (funis não existiam).

Diferença: cada compartimento do motor a turfa, do motor a biogás e do gerador só aceita o que a máquina usa ali, também pela mão e pelo shift-clique, e os de resíduo não aceitam nada. No original a mão punha qualquer item, e só os canos eram filtrados (decisão D1 do dono do projeto, 2026-12-22). Um item que já estava no compartimento num mundo salvo antes fica lá até ser tirado.

Diferença: qualquer item que guarda um líquido da máquina abastece o motor a biogás e o gerador, não só os recipientes da tabela do Forestry (decisão D4 do dono do projeto, 2026-12-22). A tabela continua valendo para os itens dela: a garrafa de água vale um balde, a lata e a cápsula se perdem. As células de água e de lava do IndustrialCraft 2 também estão nela e são gastas como a lata, como no original (`forestry-integracoes.md`).

Diferença: canos e funis põem recipientes cheios no motor a biogás, em todas as faces menos a da frente, mas só os líquidos que o motor usa. O original aceitava pelos canos qualquer recipiente com líquido, mesmo de um que o motor não usa, e o espaço entupia (decisão D20 do dono do projeto, 2026-12-22).

Diferença: um gerador biológico colocado sem jogador (por exemplo, por um construtor) fica virado para oeste; o original escolhia o lado pelos blocos sólidos vizinhos.

Plantas: os motores não têm regra de planta própria; o construtor do BuildCraft os copia pela regra padrão (estado girado com a planta, dados salvos incluídos; `buildcraft-plantas.md` § Regra padrão).

Diferença: o original esquecia, ao carregar o mundo, a energia e o progresso do pistão (escrevia com um nome e lia com outro); aqui os dois são salvos e restaurados (decisão do dono do projeto, 2026-12-13).

## Feito na forestry-finish

- **Solo de pântano × 8 com a célula de água do IndustrialCraft 2:** `forestry-integracoes.md`.
- **Receita da turfa betuminosa (com própolis) e cinzas vindas das abelhas:** `forestry-produtos.md` § Bancada e `forestry-abelhas.md`.
- **Gatilho de combustível baixo (25 %) para as portas lógicas do BuildCraft**, que só o motor a turfa oferece: `buildcraft-portoes.md` § Gatilhos do Forestry. **Caixas, mochilas e conquistas:** `forestry-caixas.md`, `forestry-mochilas.md` e `forestry-apicultor.md`.
