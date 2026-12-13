# IndustrialCraft 2: reator nuclear

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.ic2.reactor`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `ReactorPart` é a tabela das peças, `ReactorGrid` a grade e a regra de desgaste, `ReactorRule` o tique do reator e `ReactorHeat` as contas do calor do casco. O bloco e as câmaras ligam essas classes ao mundo.

Valores de configuração do modpack, comportamento fixo aqui: **10 EU por pulso** (`energyGeneratorNuclear=10`) e **potência máxima de explosão 45** (`explosionPowerReactorMax=45.0`).

## Grade

- A grade tem **6 linhas** e de **3 a 9 colunas**: 3 colunas mais uma por câmara de reator encostada numa das seis faces do reator (no máximo 6 câmaras, 9 colunas). Esse número é o **tamanho** do reator.
- Guarda até 9 x 6 = 54 lugares; cada lugar ocupado tem a peça, o dano e a quantidade.
- **Ordem de varredura**: linha por linha, de cima para baixo, e dentro da linha da esquerda para a direita, só nas colunas do tamanho atual. O reator faz um **tique de reator** a cada **20 tiques** do jogo.
- No começo de cada tique de reator, o que está numa coluna além do tamanho atual e o que não é peça do reator (tabela abaixo) é jogado para fora, no mundo. Uma pilha com quantidade 0 (peça que se gastou no tique anterior) some sem cair.
- Vizinhos de um lugar são só os quatro lados (direita, esquerda, baixo, cima); fora da grade não há vizinho.

## Peças

| Peça | `ReactorPart` | Dano máximo | Papel |
|---|---|---|---|
| Célula de urânio | `URANIUM_CELL` | 10000 usos | gera energia e calor |
| Célula de refrigerante | `COOLANT_CELL` | 10000 de calor | guarda calor e se resfria sozinha |
| Placa de reator | `REACTOR_PLATING` | 10000 | guarda e repassa calor; cada placa aumenta o calor máximo do casco |
| Dissipador de calor | `HEAT_DISPERSER` | 10000 | troca calor com vizinhos e com o casco |
| Célula de isótopo esgotado | `DEPLETED_ISOTOPE_CELL` | 10000 | reenriquece ao lado de urânio que pulsa |
| Célula de urânio reenriquecido | `RE_ENRICHED_URANIUM_CELL` | não se gasta | aquece o casco |
| Célula de urânio quase esgotado | `NEAR_DEPLETED_URANIUM_CELL` | não se gasta | aquece o casco |
| Gelo | `ICE` | não se gasta | resfria o casco, um por vez |
| Balde de água | `WATER_BUCKET` | não se gasta | resfria o casco quente |
| Balde de lava | `LAVA_BUCKET` | não se gasta | aquece o casco |
| Balde vazio | `EMPTY_BUCKET` | não se gasta | nada; é o que sobra dos baldes |

Qualquer outro item é jogado para fora da grade.

**Desgaste.** Somar dano a uma peça que se gasta (as cinco primeiras): o dano cresce (um valor negativo reduz o dano, e o dano pode ficar abaixo de 0); quando passa do máximo (fica acima de 10000), a pilha perde um item (nunca abaixo de 0) e o dano volta a 0. A peça com quantidade 0 continua na grade até o começo do próximo tique de reator. Peças que não se gastam ignoram dano.
