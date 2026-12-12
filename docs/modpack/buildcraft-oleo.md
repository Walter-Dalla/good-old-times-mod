# BuildCraft: óleo e combustível

Especificação do óleo, do combustível e da geração de óleo do BuildCraft Energy 3.1.5, a versão do FTB Retro SSP. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-energy-3.1.5/` (classes `BuildCraftEnergy`, `BlockOilFlowing`, `BlockOilStill`, `ItemBucketOil`, `OilBucketHandler`, `OilPopulate`); o texto abaixo descreve o comportamento com palavras próprias.

## Fluidos

Ids: fluido `good-old-times:oil`, fluido `good-old-times:fuel`, bloco `good-old-times:oil`, itens `good-old-times:oil_bucket` e `good-old-times:fuel_bucket`. Código em `BuildCraftFluids`.

### Óleo

Na 1.2.5 o óleo é um par de blocos (parado e corrente) com o material da água. Daí vêm quase todos os seus valores, que aqui são os da água da 26.4:

| Valor | 1.2.5 | Aqui |
|---|---|---|
| Atraso entre passos de fluxo | 5 ticks (material água) | `getTickDelay` 5 |
| Queda de nível por bloco | 1 | `getDropOff` 1 |
| Distância de busca de declive | 4 | `getSlopeFindDistance` 4 |
| Resistência | 100 | `explosionResistance` 100 no fluido, `strength` 100 no bloco |
| Fonte nova entre duas fontes | nunca | `canConvertToSource` falso |

A diferença com a água: o óleo corrente da 1.2.5 contava as fontes vizinhas e nunca usava a contagem, então duas fontes de óleo com um bloco vazio entre elas deixam ali óleo corrente, não uma terceira fonte. O gametest `oilMakesNoNewSource` mostra isso.

O bloco `oil` é um `LiquidBlock`: substituível, sem colisão, empurrado por pistão some, sem tabela de saque, sem som, sem item de bloco, preto no mapa. Na 1.2.5 o óleo era "macio" para as máquinas do BuildCraft (podia ser substituído); aqui ele é substituível como a água.

Entidades se comportam no óleo como na água, porque na 1.2.5 ele tinha o material da água: nadam (o óleo está na etiqueta `minecraft:swimmable`), sofrem o arrasto da água (0,8), perdem a altura de queda ao cair nele, se afogam, e barcos flutuam.

O balde de óleo (`oil_bucket`) é um balde comum do jogo: derrama uma fonte de óleo e recolhe uma fonte. Pilha de 1; ao ser usado numa receita, devolve o balde vazio. Recolher uma fonte de óleo com o balde vazio dá um balde de óleo e deixa ar, como fazia o `OilBucketHandler` da 1.2.5.

### Combustível

Na 3.1.5 o combustível não é bloco: existe só no balde (e, nas execuções seguintes, nos tanques e no motor de combustão). Aqui ele é um fluido que nunca entra no mundo: o bloco dele é o ar, ele é sempre uma fonte cheia, sem forma e sem fluxo.

O balde de combustível (`fuel_bucket`) é um item simples, não um balde do jogo: não derrama nada, como na 3.1.5. Pilha de 1; numa receita, devolve o balde vazio. Para que tanques (deste mod e de outros) leiam o conteúdo, ele está registrado na API de transferência do Fabric como um recipiente cheio com um balde de combustível, e o balde vazio aceita um balde de combustível e vira o balde de combustível. O nome do combustível em tanques e dicas é `fluid.good-old-times.fuel` (Combustível).

### Aparência

Texturas próprias, desenhadas em `tools/textures/buildcraft.py`: óleo preto e opaco, combustível amarelo. Cada fluido tem um sprite parado de 16 × 16 e um corrente de 32 × 32 (o renderizador do jogo amostra só a metade central do sprite corrente). Os dois fluidos têm modelo de fluido registrado no cliente; o do combustível serve ao mostrador do motor de combustão.

### Diferenças com a 1.2.5

- **Lava e óleo.** Na 1.2.5 a lava que encontrava óleo virava pedra, pedregulho ou obsidiana, porque o óleo tinha o material da água. Na 26.4 essa reação está toda no lado da lava (`LiquidBlock` e `LavaFluid`) e só olha a etiqueta `minecraft:water`; nenhum método do óleo a provoca. Pôr o óleo nessa etiqueta faria dele água para o jogo inteiro (apagar fogo, criaturas aquáticas, bolhas). Não reproduzido.
- **Névoa.** Na 1.2.5, com a cabeça dentro do óleo, a tela mostrava a névoa e a sobreposição da água. Aqui o óleo fica sem névoa (o padrão do jogo). Não reproduzido.
