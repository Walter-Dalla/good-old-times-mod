# BuildCraft: energia (MJ e motores)

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-A-core-3.1.5/` (o núcleo, com a regra do receptor) e `buildcraft-client-B-energy-3.1.5/` (os motores). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.buildcraft.energy`, em Java puro (sem classe do jogo), testado sem abrir o jogo. O mundo entra como parâmetro: o sinal de redstone como um booleano, o tempo do mundo como um número e a explosão como uma função que recebe o raio. Os blocos que ligam essas regras ao mundo vêm de outra execução.

## MJ

O **MJ** (minecraft joule) é a energia do BuildCraft. Ela anda de um motor para o bloco que está na frente dele, em golpes do pistão; não há cabo nem rede: quem recebe guarda a energia num reservatório próprio e a gasta trabalhando.

**Não há conversão** entre MJ, EU (IndustrialCraft 2) e blutricity (RedPower 2): no modpack original elas não conversavam, e o dono do projeto manteve assim (`docs/design/energia.md`).

Código: `MjReceiver` é o que um bloco expõe para receber MJ; `MjBuffer` é o reservatório padrão, que todo receptor usa; `MjSide` são as seis faces.

### Valores do receptor

Cada receptor declara quatro números:

| Valor | Para que serve |
|---|---|
| recebimento mínimo | o motor só entrega se tiver pelo menos isso |
| recebimento máximo | o motor entrega no máximo isso por golpe (também limitado pelo próprio motor) |
| mínimo de ativação | o receptor só trabalha num tique em que guarda pelo menos isso |
| capacidade | o que passa disso, ao receber, se perde |

No modpack só existe um tipo de receptor (o "pneumático"); nele não há espera entre trabalhos: o receptor pode trabalhar em todo tique.

### Tique do receptor

A cada tique, nesta ordem:

1. **Trabalho.** Se a carga é maior ou igual ao mínimo de ativação, o bloco trabalha neste tique (e gasta energia com a regra de uso abaixo).
2. **Perda.** O receptor perde 1 MJ sempre que se passaram 100 tiques do mundo desde a última perda; a carga nunca fica abaixo de 0. A marca da última perda começa em 0, então a primeira perda acontece no tique 100 do mundo, a seguinte no 200, e assim por diante. Se o tempo do mundo voltar para antes da marca, a marca passa a ser esse tempo, sem perda naquele tique.
3. **Marcas de origem.** Cada face que entregou energia recentemente tem a marca diminuída em 1 (sem passar de 0).

O trabalho vem **antes** da perda: num tique de perda, o bloco ainda trabalha com a carga cheia, e a perda sai do que sobrou. Por isso o trabalho é passado ao tique: `MjBuffer.tick(tempo, trabalho)` executa o trabalho entre o passo 1 e o passo 2 e responde se ele rodou; `MjBuffer.tick(tempo)` é o mesmo tique sem trabalho. Quem gasta energia gasta dentro do trabalho, nunca depois do tique.

### Receber e usar

- **Receber:** marca a face de onde veio com 2, soma a quantidade e corta na capacidade. A face continua sendo "origem" por exatamente dois tiques do receptor (a marca 2 cai para 1 e depois para 0); a consulta de origem de uma face responde sim enquanto a marca dela é maior que 0.
- **Usar** (entre um mínimo e um máximo): com carga abaixo do mínimo, nada. Com carga até o máximo, usa tudo e zera. Acima do máximo, usa o máximo. Uma consulta sem uso devolve o mesmo número e não muda nada.

A carga é fracionária (um número com casas decimais): os motores entregam inteiros, mas quem usa pode tirar frações.

## Motores

Os três motores do BuildCraft 3.1.5 (de redstone, a vapor e a combustão) seguem uma regra comum, em `EngineRule`; cada um tem a sua classe para o que muda. Um motor aponta para uma das seis faces e só entrega MJ ao bloco que está bem na frente, se esse bloco for um receptor.

### Números

| | Redstone | Vapor | Combustão |
|---|---|---|---|
| energia máxima | 1000 | 10000 | 100000 |
| máximo entregue por golpe | 1 | 100 | 500 |
| aceita de outro motor (por tique) | 50 | 200 | 2000 |
| raio da explosão | 1 | 4 | 8 |
| velocidade do pistão azul / verde / amarelo / vermelho | 0,01 / 0,02 / 0,04 / 0,08 | 0,02 / 0,04 / 0,08 / 0,16 | 0,04 / 0,05 / 0,06 / 0,07 |

No estágio de explosão o pistão para (velocidade 0).

### Estágio

O estágio (a cor do motor) vem da energia guardada em relação à máxima, em porcentagem, com o limite de cima incluído:

| Porcentagem da energia máxima | Estágio |
|---|---|
| até 25 | azul |
| acima de 25 até 50 | verde |
| acima de 50 até 75 | amarelo |
| acima de 75 até 100 | vermelho |
| acima de 100 | explosão |

O motor a combustão troca essa conta pelo calor (seção dele).

### Somar e tirar energia

- **Somar** (queima de combustível, energia recebida): soma; se o estágio passou a ser explosão, o motor explode com o raio do tipo; depois a energia é cortada na máxima.
- **Tirar** para entregar, entre um mínimo e um máximo: nada se a energia está abaixo do mínimo; senão o menor entre o máximo pedido, o limite por golpe do tipo e a energia guardada. Uma consulta sem tirar devolve o mesmo número e não muda nada.

### O motor como receptor

Todo motor é também um receptor de MJ (um motor pode alimentar outro). O reservatório dele é o padrão, com recebimento mínimo 1, máximo igual ao "aceita" da tabela, ativação 1 e capacidade igual à energia máxima. O trabalho desse reservatório é passar para o motor o que recebeu: usa até o "aceita" e soma ao motor **95 % disso, arredondado para baixo** (a conta é feita em número fracionário e depois truncada).

### Tique do motor

A cada tique do servidor, nesta ordem:

1. **Reservatório.** O tique do receptor (seção MJ), com a passagem de energia acima como trabalho.
2. **Atualização do tipo.** Regra comum: sem sinal de redstone e com energia acima de 1, perde 1. Cada tipo acrescenta a sua (seções abaixo).
3. **Golpe do pistão.** O golpe tem duas partes: ida e volta.
   - Com golpe em andamento, o progresso cresce pela velocidade do estágio atual. Na ida, no primeiro tique em que o progresso passa de 0,5, o golpe vira volta e o motor entrega ao bloco da frente: tira entre o mínimo e o máximo de recebimento do receptor e, se tirou algo, o receptor recebe pela face voltada para o motor. Fora isso, quando o progresso chega a 1, o golpe termina (progresso e parte voltam a 0).
   - Sem golpe, se o motor tem sinal de redstone, está ativo e há um receptor na frente que aceitaria algo (consulta sem tirar acima de 0), começa um golpe (ida, progresso 0). Esse começo é avisado a quem chamou, porque o cliente precisa ser sincronizado.
   - O golpe que já começou vai até o fim mesmo se o sinal cair ou o receptor sumir; sem receptor na hora da entrega, a energia não sai.
4. **Queima** do tipo (seções abaixo).

Passo a passo, com o pistão a 0,01 por tique (redstone, azul): o golpe começa num tique; o progresso soma 0,01 a cada tique seguinte; a entrega acontece no 51º tique depois do começo (progresso 0,51; com 50 somas o valor em número fracionário não passa de 0,5) e o golpe termina no 101º (com 100 somas o valor fica logo abaixo de 1). No tique seguinte pode começar outro.

## Motor de redstone

Regra em `RedstoneEngineRule`. Nome no 3.1.5: Redstone Engine (o motor de madeira).

- Com sinal de redstone, nos tiques em que o tempo do mundo é múltiplo de 20, ganha 1 de energia. Esse ganho é direto: não passa pela regra de somar, então não explode nem é cortado na máxima.
- Sem sinal, perde 1 por tique até ficar em 1 (regra comum).
- Fica "queimando" (aceso) enquanto tem sinal de redstone. Não tem combustível nem queima.

## Motor a vapor

Regra em `SteamEngineRule`. Nome no 3.1.5: Steam Engine (o motor de pedra).

**Combustível:** qualquer combustível da fornalha, pelo tempo de queima dele. O 3.1.5 fixava cinco valores, que são os mesmos da fornalha da 1.2.5:

| Item | Tiques de queima |
|---|---|
| bloco de madeira | 300 |
| graveto | 100 |
| carvão | 1600 |
| balde de lava | 20000 |
| muda | 100 |

Os demais vinham da tabela de combustíveis do jogo. A regra não conhece a tabela: quem liga o motor ao bloco consome o item do espaço de combustível e diz quantos tiques ele queima (0 sem combustível).

**Queima**, no fim de cada tique, nesta ordem:

1. Se ainda há tempo de queima, ele diminui 1 e o motor soma 1 de energia (pela regra de somar: pode explodir, raio 4).
2. Depois, se o tempo de queima é 0 e o motor tem sinal de redstone, pega um item novo: o tempo de queima e o tempo total passam a ser os tiques desse item (os dois ficam 0 se não havia combustível).

Consequências:

- Um item de N tiques dá exatamente N de energia, um por tique, a partir do tique seguinte ao que ele entrou. Um carvão dá 1600.
- Sem sinal, o combustível que já está queimando queima até o fim (a energia entra, mas a perda comum de 1 por tique também corre), e nenhum item novo é pego.
- Com o motor cheio (10000) e queimando, a próxima soma passa da máxima e o motor explode.
- Fica "queimando" (aceso) enquanto há tempo de queima.

**Medidor de queima:** tempo restante ÷ tempo total × escala, truncado. Com tempo total 0 (nunca queimou, ou o último pedido de item não achou combustível) o medidor dá 0. O original dividia por zero e o resultado, convertido para inteiro, também dava 0; aqui o 0 é explícito.

O tempo de queima e o tempo total são guardados com o bloco.
