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
