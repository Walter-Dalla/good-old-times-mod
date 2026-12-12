# IndustrialCraft 2: geradores

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado. A rede de EU que recebe a energia está em `docs/modpack/industrialcraft-2.md`.

Código: pacote `com.goodoldtimes.ic2.generator`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A tabela `GeneratorKind` é a fonte única dos números abaixo; o tique comum fica em `GeneratorBuffer`, a aparência acesa dos geradores lentos em `ActivityMeter`, e a regra de combustível de cada gerador numa classe própria, citada na sua seção.

Os valores de configuração do modpack (`docs/modpack/README.md` § Valores de jogo) são comportamento fixo, não configuração: energia base do gerador 10, do geotérmico 20, fator 100 do solar, do hídrico e do eólico.

## Tabela

| Gerador | Id | Pacote (EU por tique) | Buffer (EU) |
|---|---|---|---|
| Gerador | `good-old-times:ic2_generator` | 10 | 4000 |
| Gerador geotérmico | `good-old-times:geothermal_generator` | 20 | 100 |
| Moinho de água | `good-old-times:water_mill` | 2 com água no tanque; sem ela, o que a água em volta dá (começa em 2) | 100 |
| Painel solar | `good-old-times:ic2_solar_panel` | 1 | 100 |
| Moinho de vento | `good-old-times:wind_mill` | pela altura e pelo vento (começa em 4) | 100 |

O pacote é também a saída máxima que o gerador declara à rede (a que limita a descoberta dos caminhos). No moinho de água e no de vento ele muda com a regra; vale o do último tique.

## Regra comum

Todo gerador guarda **combustível** em unidades: cada tique que produz queima uma unidade e soma um pacote ao buffer. A cada tique, nesta ordem:

1. **Decide se converte**, pelo estado do começo do tique: por padrão, converte quando há combustível (acima de 0) e um pacote ainda cabe no buffer (carga + pacote ≤ buffer).
2. **Pede combustível** quando precisa: por padrão, quando o combustível acabou (0 ou menos) e um pacote cabe no buffer. Cada gerador tem a sua forma de ganhar combustível (seções abaixo). Como a decisão do passo 1 veio antes, o combustível ganho num tique só começa a queimar no tique seguinte.
3. **Converte**, se o passo 1 decidiu: soma um pacote (o valor atual, depois do passo 2) à carga e queima uma unidade.
4. **Entrega**, com carga acima de 0: primeiro o espaço de carga carrega um item elétrico com o que puder; depois o gerador emite min(pacote, carga) na rede e fica com o que a rede não usou.
5. A carga nunca passa do buffer: o excesso se perde.

**Aparência acesa.** O gerador e o geotérmico ficam acesos no tique em que convertem. O painel solar, o moinho de água e o de vento decidem a cada 256 tiques: ficam acesos se, desde a última decisão, os tiques que produziram foram mais numerosos que os que não produziram. Cada bloco começa numa fase aleatória dessa contagem, para não trocarem todos juntos.

## O que cai ao minerar

Todo gerador cai como um `ic2_generator`, menos o moinho de água, que cai como ele mesmo. O painel solar, o geotérmico e o moinho de vento minerados devolvem, portanto, só o gerador que entrou na receita deles.

## Gerador

Regra em `FuelBurner`; o espaço de combustível, visto do mundo, em `FuelSlot`.

- Pacote 10, buffer 4000.
- Com o combustível acabado e um pacote cabendo no buffer, pega um item do espaço de combustível: o tempo de queima do item na fornalha do jogo, dividido por 4 (arredondado para baixo), vira tiques de combustível. Um item com sobra de receita (o balde de um balde com algo dentro) deixa a sobra no lugar.
- O balde de lava nunca é aceito. Um item cujo valor dá 0 (não é combustível, ou queima menos de 4 tiques) também não.
- Um carvão (1600 tiques na fornalha) dá 400 tiques de combustível, ou seja **4000 EU** quando a rede leva todo pacote: 400 tiques de 10 EU.
- **Continua queimando com o buffer cheio.** Ao contrário dos outros geradores, decide converter só por ter combustível, sem olhar se o pacote cabe; o que passa do buffer se perde. Com a rede sem levar nada, o combustível que já entrou queima até o fim e a energia sobrando some. Um item novo, porém, só entra quando um pacote cabe no buffer.
- O medidor de combustível usa como marca cheia o valor do último item que entrou.
- A lata de combustível cheia (item de outra execução) usa outro valor na 1.95b, e não o da fornalha; fica para quando ela existir.

## Gerador geotérmico

Regra em `GeothermalTank`; o espaço do fluido, visto do mundo, em `TankSlot` (o mesmo do moinho de água).

- Pacote 20, buffer 100, tanque de 24000 unidades de lava.
- Um balde de lava (devolve o balde vazio) ou uma `lava_cell` (consumida) acrescenta 1000 unidades, só enquanto cabem 1000 inteiras no tanque.
- Pede combustível a todo tique (sempre que o tanque não passa do máximo), e não só com o tanque vazio: um balde no espaço entra assim que houver lugar.
- Cada tique que produz gasta uma unidade. Um balde dá **1000 tiques** produzindo, ou seja 20000 EU com a rede levando tudo. Com o buffer cheio não produz e não gasta lava.

## Moinho de água

Regra em `WaterMillRule`.

- Buffer 100, tanque de 2000 unidades de água; pacote inicial 2.
- Um balde de água (devolve o balde vazio) ou uma `water_cell` (consumida) acrescenta 500 unidades, só enquanto cabem 500 inteiras. **Só o balde põe o pacote em 2.** A célula acrescenta as 500 unidades e deixa o pacote como estava: depois de um tique seco (sem água em volta) o pacote é 0, e as 500 unidades queimam em 500 tiques sem dar nenhum EU; depois de um balde o pacote continua 2.
- Com o tanque vazio, usa a água em volta: conta os blocos de água (parada ou corrente) no cubo 3×3×3 em volta do moinho, de 0 a 26. A contagem é refeita a cada 128 tiques, a primeira no primeiro tique (cada moinho começa numa fase aleatória). A cada tique em que começa sem água no tanque, soma essa contagem a um pequeno estoque; o pacote passa a ser o estoque ÷ 100 (inteiro) e o resto fica para o tique seguinte. Pacote acima de 0 dá uma unidade de combustível.
- Como a decisão de converter vem antes de ganhar o combustível (regra comum), cada pacote da água só é produzido no tique seguinte, e nesse tique a água não é somada ao estoque. Por isso a média fica abaixo de contagem ÷ 100 por tique. **Medido** (`WaterMillRuleTest`, contagem independente da regra): com 26 blocos de água, 2063 EU em 10000 tiques, cerca de 0,206 EU por tique, e não 0,26.
- Sem água em volta e com o tanque vazio, não produz nada.

## Painel solar

Regra em `SolarRule`.

- Pacote 1, buffer 100.
- Olha para o sol no primeiro tique e depois a cada 128 tiques; cada painel começa numa fase aleatória, para não olharem todos juntos.
- O sol está visível quando: é dia, a dimensão tem céu, o bloco acima do painel vê o céu aberto, e não chove nem troveja, a não ser que o bioma não tenha chuva (o deserto da 1.2.5).
- Sol visível na última olhada: uma unidade de combustível por tique (o fator 100 do modpack quer dizer sempre), ou seja **1 EU por tique**. Sol não visível ao olhar: o combustível acumulado vai a 0 e o painel para.
- Pede combustível a todo tique; o combustível acumula enquanto o buffer está cheio, e só se perde na próxima olhada sem sol.
- Uma nuvem (ou o anoitecer) só é percebida na olhada seguinte: o painel continua produzindo até lá, até 127 tiques a mais. No próprio tique da olhada ainda produz uma vez, porque a decisão de converter vem antes (regra comum); o combustível fica então em −1, e quando o sol volta o primeiro tique de sol só o traz de volta a 0.
- De noite não produz nada.

## Moinho de vento

Regras em `Wind` (o vento do servidor) e `WindMillRule`.
