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

Entidades se comportam no óleo como na água, porque na 1.2.5 ele tinha o material da água: nadam (o óleo está na etiqueta `minecraft:swimmable`), sofrem o arrasto da água (0,8), perdem a altura de queda ao cair nele, se afogam, e barcos flutuam. Com a cabeça dentro dele, o jogador vê a névoa azul da água (`fogType(FogType.WATER)`), decisão do dono do projeto de 2026-12-22.

O balde de óleo (`oil_bucket`) é um balde comum do jogo: derrama uma fonte de óleo e recolhe uma fonte. Pilha de 1; ao ser usado numa receita, devolve o balde vazio. Recolher uma fonte de óleo com o balde vazio dá um balde de óleo e deixa ar, como fazia o `OilBucketHandler` da 1.2.5.

### Combustível

Na 3.1.5 o combustível não é bloco: existe só no balde (e, nas execuções seguintes, nos tanques e no motor de combustão). Aqui ele é um fluido que nunca entra no mundo: o bloco dele é o ar, ele é sempre uma fonte cheia, sem forma e sem fluxo.

O balde de combustível (`fuel_bucket`) é um item simples, não um balde do jogo: não derrama nada, como na 3.1.5. Pilha de 1; numa receita, devolve o balde vazio. Para que tanques (deste mod e de outros) leiam o conteúdo, ele está registrado na API de transferência do Fabric como um recipiente cheio com um balde de combustível, e o balde vazio aceita um balde de combustível e vira o balde de combustível. O nome do combustível em tanques e dicas é `fluid.good-old-times.fuel` (Combustível).

### Aparência

O original não tem imagem para os dois líquidos: repinta o sprite a cada tique, óleo quase preto e combustível amarelo, ambos opacos. Aqui esses quadros vêm dos efeitos do próprio original, gravados por `tools/liquid-frames.py` em tiras animadas de 32 quadros, um por tique. **Diferença:** a animação se repete a cada 32 tiques; a do original é sorteada e nunca se repete (2026-12-23). Cada fluido tem um sprite parado de 16 × 16 e um corrente de 32 × 32, o quadro repetido 2 × 2 (o renderizador do jogo amostra só a metade central do sprite corrente). O combustível corrente não existe no original e repete os quadros do parado. Os dois fluidos têm modelo de fluido registrado no cliente; o do combustível serve ao mostrador do motor de combustão.

### Diferenças com a 1.2.5

- **Lava e óleo.** Na 1.2.5 a lava que encontrava óleo virava pedra, pedregulho ou obsidiana, porque o óleo tinha o material da água. Na 26.4 essa reação está toda no lado da lava (`LiquidBlock` e `LavaFluid`) e só olha a etiqueta `minecraft:water`; nenhum método do óleo a provoca. Pôr o óleo nessa etiqueta faria dele água para o jogo inteiro (apagar fogo, criaturas aquáticas, bolhas). Não reproduzido.
- **Sobreposição da água.** Na 1.2.5, com a cabeça dentro do óleo, a tela mostrava, além da névoa, a textura da água por cima da visão. Na 26.4 essa textura só aparece para um fluido da etiqueta `minecraft:water`, onde o óleo não pode estar (ver Lava e óleo). Não reproduzido.

## Geração

Regra em `OilDeposit` (sem classe do Minecraft, testada em `OilDepositTest`), chamada uma vez por chunk com o canto do chunk como origem. A ordem dos passos e dos sorteios é a do original; um sorteio que o original sempre fazia continua sempre feito.

1. **Poça do deserto.** Só se o bioma no canto do chunk é o deserto. Um sorteio decimal; acima de 0,97 (3 % dos chunks), dois inteiros de 0 a 9, mais 2, escolhem uma coluna dentro do chunk. Descendo a coluna, o primeiro bloco que não é ar decide: se é areia acima da altura 65, uma poça de raio 3 ali; qualquer outra coisa, nada.
2. **Depósito.** Sempre dois sorteios: um de até 0,0015 dá um depósito médio, outro de até 0,00005 dá um grande (o grande vence quando os dois saem). Nenhum dos dois: acabou.
3. **Esfera.** Centro na altura 20 a 29, nas coordenadas do canto do chunk. Raio: grande 8 a 16, médio 4 a 7. Todo bloco a distância até o raio vira óleo, seja o que for.
4. **Superfície.** Descendo a coluna do centro até a altura da esfera, o primeiro bloco que não é ar, folhas, tronco nem bloco de grama é a superfície. Ali, uma poça (grande: raio 20 a 39, limitado a 16, o sorteio feito mesmo assim; médio: raio 5 a 9); acima dela, um jorro de óleo de 30 blocos (grande) ou 4 (médio); abaixo, a coluna inteira até a altura da esfera vira óleo.
5. **Poça.** O centro é forçado. Depois, anel a anel, do raio 1 ao raio da poça, cada bloco do anel tem a chance (raio − anel + 4) ÷ (raio + 4). O sorteio de um bloco é feito sempre, antes de olhar o bloco dois abaixo; o bloco entra se o sorteio passa e o bloco dois abaixo não é ar, ou se é forçado. Ele ainda precisa de óleo logo abaixo ou ao lado do bloco de baixo, a menos que seja forçado. Então o bloco de baixo vira óleo, e o próprio bloco vira óleo se era água ou óleo, ar se era outra coisa (a poça fica um degrau abaixo da superfície). Por fim, todo bloco da área da poça cujo bloco de baixo não é óleo mas tem óleo nos quatro vizinhos de baixo é forçado, para tapar buracos.

Valores conferidos nos testes: esfera de raio 4 com 257 blocos, raio 7 com 1419, raio 8 com 2109; jorros de 4 e 30; poça grande sem nada além de 16 blocos do centro.

### Adaptações

- **Começo das descidas.** O original descia da altura 128; aqui as descidas começam no bloco mais alto da coluna. O mundo de hoje vai muito acima de 128, e partir do topo acha o mesmo primeiro bloco que não é ar.
- **Jorro.** O original cortava o jorro na altura 128; aqui não há corte, pelo mesmo motivo.
- **Raio da poça grande.** Limitado a 16 (o original ia de 20 a 39). O passo de geração da 26.4 só escreve no próprio chunk e nos oito vizinhos (`ChunkPyramid`, raio de escrita 1), e a origem é o canto do chunk; decisão do dono.
- **Mundo.** O original guardava um gerador aleatório próprio para todo o mundo; aqui os sorteios vêm do gerador do passo de geração do chunk, então o mesmo mundo dá o mesmo óleo.
- **Bioma do deserto.** A 1.2.5 lia o bioma do canto do chunk num mapa plano; os biomas de hoje variam com a altura, então o bioma lido é o da superfície no canto do chunk (`OilDepositFeature`).
- **Alcance.** A feature (`OilDepositFeature`, colocada uma vez por chunk no canto, na última etapa de decoração, em todo bioma do Overworld) lê e escreve só no chunk e nos oito vizinhos; fora disso um bloco é lido como ar e nunca é escrito. Com o limite de 16, isso só toca a leitura dos vizinhos na última passada da poça grande, na borda.
