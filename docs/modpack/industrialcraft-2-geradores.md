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

Regras em `Wind` (o vento do servidor) e `WindMillRule`; o lugar do moinho, visto do mundo, em `WindSite`.

**Vento.** Uma força só para o servidor inteiro, que começa em 10 + um sorteio de 0 a 9. É atualizada no primeiro tique do jogo e depois a cada **128 tiques** (na 1.95b, no gancho de tique do jogo do mod, uma vez por tique de jogo). Em cada atualização:

- a chance de subir é 10 em 100, menos 1 por unidade acima de 20; a de descer é 10 em 100, menos 1 por unidade abaixo de 10;
- tenta subir primeiro e só tenta descer se não subiu; cada tentativa sorteia de 0 a 99 e tem sucesso com o sorteio **menor ou igual** à chance. Por causa do "igual", uma chance 0 ainda acerta com o sorteio 0: a força pode chegar a 31 e descer até −1, embora fique quase sempre entre 10 e 20.
- A força não é salva com o mundo: volta a ser sorteada quando o jogo abre.

**Moinho.** Buffer 100, pacote inicial 4.

- A cada 128 tiques (o primeiro no primeiro tique, cada moinho numa fase aleatória) calcula um valor em EU por tique: força × (Y − 64 − obstrução) ÷ 750. A obstrução é o número de blocos que não são ar na caixa de 9 de largura, 7 de altura (de 2 abaixo a 4 acima) e 9 de fundo em volta do moinho, menos 1 pelo próprio moinho, recontada a cada 1024 tiques.
- Valor 0 ou menos: não produz nada.
- Com trovoada o valor é multiplicado por 1,5; senão, com chuva, por 1,2.
- **Quebra:** com o valor acima de 5, cada cálculo sorteia de 0 a 4999; um sorteio menor ou igual a (valor − 5) quebra o moinho: o bloco vira um `ic2_generator` e caem de 0 a 4 lingotes de ferro. Valor exatamente 5 nunca quebra.
- A cada tique o valor é somado a um estoque fracionário; a parte inteira é o pacote do tique e sai do estoque. Pacote acima de 0 dá uma unidade de combustível.
- Como a decisão de converter vem antes de ganhar o combustível (regra comum), um tique com pacote 0 ainda queima a unidade ganha no tique anterior, e o pacote positivo seguinte entra sem queimar: cada tique de pacote 0 custa um pacote. Por isso a produção fica um pouco abaixo de valor × tiques, bem abaixo quando o valor está perto de 1. **Medido** (`WindMillRuleTest`, contagem independente da regra), força 20, sem obstrução, 12800 tiques:

| Y | Valor (EU/tique) | Valor × 12800 | Produzido |
|---|---|---|---|
| 100 | 0,96 | 12288 | 11775 |
| 160 | 2,56 | 32768 | 32766 |
| 160, chuva | 3,072 | 39321,6 | 39318 |
| 160, trovoada | 3,84 | 49152 | 49148 |
| 250 | 4,96 | 63488 | 63483 |

**Mundo mais alto.** Na 1.2.5 o mundo ia até Y 255 (força 20: valor 5,09, quase sem risco de quebra). Hoje vai até Y 319, e a fórmula é mantida: em Y 319, sem obstrução, o valor é 3,4 com força 10, **6,8 com força 20** e 10,54 com força 31. Com força 20 ali, cada cálculo tem 2 chances em 5000 de quebrar o moinho (sorteios 0 e 1), o que dá em média uns 320000 tiques, cerca de 4 horas e meia de jogo; com trovoada (valor 10,2) são 6 em 5000.

O medidor do rotor mostra valor ÷ 3, e o de aquecimento, o quanto o valor passa de 5 (cheio em 10).
