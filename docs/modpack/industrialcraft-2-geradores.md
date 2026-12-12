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

Regra em `GeothermalTank`.

## Moinho de água

Regra em `WaterMillRule`.

## Painel solar

Regra em `SolarRule`.

## Moinho de vento

Regras em `Wind` (o vento do servidor) e `WindMillRule`.
