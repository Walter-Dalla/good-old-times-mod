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

Um motor novo aponta para oeste; a chave o gira (lado do bloco, outra execução).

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

Salvo: tempo de queima (`burnTime`), tempo total (`totalBurnTime`), id do item que queima (`fuelItem`), contador da cinza (`ash`), além de energia, calor e progresso comuns.

## Motor a biogás

Queima fluido em ciclos de 1000 unidades, só quando está quente; tem um tanque de combustível e um tanque de aquecimento, de 10000 unidades cada, e um compartimento para recipientes (balde). Código: `BiogasEngineRule`, com a função de retorno de `BiogasEngineRule.ContainerSlot` (fluido do recipiente no compartimento, esvaziar o recipiente) e os tanques em `BiogasEngineRule.Tank`.

- **Tanques:** cada tanque guarda um só fluido; aceita um fluido quando está vazio ou já guarda o mesmo, até a capacidade (devolve quanto pegou: tudo, ou o espaço que sobrava). Os combustíveis da tabela vão para o tanque de combustível, a lava para o de aquecimento; outro fluido é recusado. Um tanque que esvazia continua marcado com o último fluido (vale para o multiplicador de perda) até outro fluido entrar.
- **Atualização:** se o compartimento tem um recipiente cheio de combustível ou de lava e o tanque certo tem espaço para as 1000 unidades inteiras, o tanque as recebe e o recipiente é esvaziado (o balde vira balde vazio).
- **Queima**, só **com redstone** e com combustível no tanque ou tempo de queima restante:
  1. Calor acima de 1500 com o motor desligado: o desligamento acaba. Senão, desligado e com lava: soma 8 de calor (cortado no máximo) e gasta 1 unidade de lava.
  2. Calor acima de 1000: com tempo de queima, gasta 1 tique e soma o MJ por tique do combustível; sem tempo, começa um ciclo: tempo de queima da tabela e 1000 unidades saem do tanque (nunca abaixo de 0; um ciclo começa mesmo com menos de 1000). O tique que começa um ciclo não dá MJ.
  3. Calor 1000 ou menos: o motor desliga.
- **Perda de calor**, só com calor acima de 0: 1 queimando, 2 sem queimar, vezes o multiplicador do combustível do tanque (água 2, biomassa 1).
- **Ganho de calor**, só com calor acima de 0: 3 acima de 75 % do máximo (2250), 1 acima de um quinto (600), sem corte no máximo.

Um motor novo tem calor 0: no primeiro tique com redstone e combustível, desliga; só a lava o aquece (o calor 0 não perde nem ganha). Passo a passo com água, calor inicial 2000 e 10000 unidades, redstone ligado: o motor desliga depois de 998 tiques, com calor 1000, energia 996 e 9000 unidades; com 1000 de lava, o desligamento acaba depois de mais 73 tiques, com calor 1501, 928 de lava, energia 1068 (acima de 1000 de calor ele queima mesmo desligado) e um novo ciclo já tirou outras 1000 unidades.

Salvo: tempo de queima (`burnTime`), tempo total (`totalBurnTime`), fluido e quantidade do tanque de combustível (`fuel`, `fuelQty`), quantidade do tanque de aquecimento (`heatingQty`), desligado (`shutdown`).

## Motor elétrico

Transforma EU (IndustrialCraft 2) em MJ. Tem um reservatório de EU e não tem tela. Código: `ElectricalEngineRule`.

- **Da rede:** sem redstone, devolve todo EU oferecido. Com redstone, enche o reservatório só até 12 e devolve o resto; aceita pacote de qualquer tamanho (não explode). Pede EU à rede só com redstone e reservatório abaixo de 11. Se o reservatório já está acima de 12 (depois de uma bateria) e chega um pacote com redstone, o reservatório cai para 12 e o motor devolve o pacote mais o excesso, como no original; a rede não chega a fazer isso, porque com 11 ou mais o motor não pede.
- **Da bateria:** um clique com bateria RE, cristal de energia ou cristal lapotron na mão, com o reservatório abaixo de 60000, pede à bateria até o espaço que falta para 60000 (nível 2, sem o limite de transferência) e soma o que ela deu (a chamada à bateria é do bloco, outra execução).
- **Queima**, todo tique, **com ou sem redstone**: com 6 EU ou mais, 6 saem e 2 MJ entram. Está "queimando" enquanto tem 6 ou mais.
- **Calor:** nenhum. Não perde nem ganha: o calor fica 0, o estágio é sempre frio e o pistão anda a 0,03. O original calculava um ganho de 1 enquanto frio mas nunca o aplicava.

Passo a passo: 600 EU em 150 tiques dão 100 queimas, 200 MJ, e o reservatório zera; o calor continua 0.

Salvo: o reservatório de EU (`eu`).

## Diferenças e manias

Manias do original mantidas, porque o jogador as via:

- **Calor negativo do motor a turfa.** Parado e sem redstone, o motor perde 1 de calor por tique sem piso, e o valor negativo é salvo. Efeito: um motor que ficou muito tempo parado continua frio (pistão a 0,03) por tantos tiques de queima a mais quantos foram os de calor negativo, antes de começar a aquecer.
- **Cinza perdida.** Com os quatro compartimentos de resíduo cheios, a cinza dos 7500 tiques se perde (o motor só deixa de pegar combustível novo).
- **Calor acima do máximo no motor a biogás.** O ganho de calor não é cortado: com biomassa acima de 2250, o motor ganha 3 e perde 1 (queimando) ou 2 (parado) por tique, passa de 3000 e não volta a esfriar; acima do máximo o pistão para (velocidade 0). Não explode. Na prática a lava só aquece até pouco acima de 1500 e a queima de biomassa entre 600 e 2250 empata ganho e perda, então esse calor só aparece com um valor carregado.
- **Ciclo com menos de 1000 unidades.** O motor a biogás começa um ciclo inteiro mesmo com o tanque quase vazio.
- **Motor elétrico sempre frio.** O ganho de calor do original nunca era aplicado: o calor fica 0 e o pistão sempre na velocidade mais lenta.
- **Motor elétrico queima sem redstone.** O EU já guardado (de uma bateria, até 60000) continua virando MJ sem sinal; só a entrega pelo pistão precisa de redstone.
- **Reservatório do motor elétrico acima de 12.** Um pacote da rede com redstone derruba um reservatório cheio por bateria para 12 (a rede não chega a isso, ver a seção do motor).

Diferença: o tanque a biogás do original marcava o fluido de um tanque vazio até numa consulta sem encher; aqui só o enchimento real marca o fluido (só afeta o multiplicador de perda de um tanque vazio).

Diferença: o original esquecia, ao carregar o mundo, a energia e o progresso do pistão (escrevia com um nome e lia com outro); aqui os dois são salvos e restaurados (decisão do dono do projeto, 2026-12-13).
