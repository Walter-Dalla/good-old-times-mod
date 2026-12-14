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
