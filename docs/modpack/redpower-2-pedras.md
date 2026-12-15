# RedPower 2: pedras, mármore e vulcão

Especificação das pedras do módulo World do RedPower 2.0pr5b2, a versão do FTB Retro SSP, e da geração delas no mundo. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/RedPowerWorld-2.0pr5b2/` (`RedPowerWorld`, método `GenerateSurface`; em `eloraam/world/`, `BlockCustomStone`, `WorldGenMarble`, `WorldGenVolcano`); o texto abaixo descreve o comportamento com palavras próprias.

## Blocos

| Id | Nome | Dureza | Resistência (1.2.5 → hoje) | Deixa cair |
|---|---|---|---|---|
| `marble` | Mármore | 1 | 10 → 6 | ele mesmo |
| `marble_brick` | Tijolo de Mármore | 1 | 10 → 6 | ele mesmo |
| `basalt` | Basalto | 2,5 | 10 → 6 | `basalt_cobblestone` |
| `basalt_cobblestone` | Pedregulho de Basalto | 2,5 | 10 → 6 | ele mesmo |
| `basalt_brick` | Tijolo de Basalto | 2,5 | 10 → 6 | ele mesmo |

Qualquer picareta serve para os cinco.

Receitas:

- 4 mármores em 2 × 2 dão 4 tijolos de mármore.
- 4 basaltos em 2 × 2 dão 4 tijolos de basalto.
- O pedregulho de basalto volta a ser basalto na fornalha.

O `basalt` é um bloco nosso, mostrado como "Basalt" / "Basalto", ao lado do basalto do próprio jogo, que tem outra aparência e outra origem (decisão do dono).

## Mármore

Regra em `MarbleVein` (sem classe do Minecraft, testada em `MarbleVeinTest`), levada ao mundo por `MarbleFeature` na etapa de minérios subterrâneos, em todo bioma da superfície (Overworld). Pedra é a etiqueta `minecraft:stone_ore_replaceables` (pedra, granito, diorito e andesito; a ardósia profunda fica de fora); ar é qualquer ar, o das cavernas também.

São 4 tentativas por chunk. Cada uma sorteia um ponto do chunk na altura 32 a 63 e um orçamento de 0 a 4095 blocos.

1. **Começo.** O ponto precisa ser ar; senão a tentativa falha. Dele a regra sobe até a primeira pedra. Pedra até a altura 97 ainda serve; se não houver, a tentativa falha e nada é escrito.
2. **Espalhamento.** A partir dessa pedra o mármore se espalha de vizinho em vizinho (os seis lados), na ordem em que as posições entraram na fila. Cada posição entra na fila uma vez só. Uma posição que não é pedra é descartada sem custo; uma pedra vira mármore e gasta 1 do orçamento.
3. **Alcance.** A primeira pedra tem alcance 6. Cada passo passa aos vizinhos 1 a menos, e um bloco de alcance 0 não passa adiante. Um bloco que toca ar em qualquer dos seis lados passa adiante o alcance 6 inteiro, sem desconto.
4. **Fim.** Acaba quando a fila ou o orçamento termina.

O alcance renovado é o que dá a forma do veio: ele acompanha as paredes das cavernas por onde houver ar e entra poucos blocos na rocha maciça. O limite de altura vale só para a subida do começo: o espalhamento não tem limite de altura, e um veio que começa perto do 97 passa dele.

Valores conferidos nos testes, com orçamento de sobra: uma única célula de ar em pedra maciça dá 732 mármores, o mais longe a 9 passos do começo; um túnel de 31 blocos dá 5052.

## Vulcão

Regra em `Volcano` (sem classe do Minecraft, testada em `VolcanoTest`), levada ao mundo por `VolcanoFeature` logo depois do mármore, na mesma etapa e nos mesmos biomas.

O que a regra lê do mundo de hoje:

- **Lava parada:** uma fonte de lava. Toda lava que o vulcão escreve também é fonte.
- **Superfície:** o mapa de alturas `WORLD_SURFACE`, o bloco logo acima do mais alto que não é ar; a regra desce dali pelos blocos substituíveis.
- **Substituível:** ar, água, troncos (`minecraft:logs`), folhas (`minecraft:leaves`), trepadeira, camada de neve, gelo comum e as plantas da classe `VegetationBlock` (flores, grama, mudas, cogumelos, plantações). Gelo compactado, bloco de neve, cacto, cana, bambu e kelp não são, e o cone passa por cima deles.
- **Fora do alcance:** além dos nove chunks ou dos limites de altura do mundo, um bloco conta como rocha-mãe: nada ali é lido como ar nem escrito.
- **Escoamento:** a lava do topo recebe um tique de fluido agendado, que corre quando o chunk passa a funcionar; o original a fazia correr na hora.

O número de tentativas por chunk é sorteado: 1 em 8 de cada 10 chunks, 4 em 1 de cada 10 e 9 em 1 de cada 10. Cada tentativa sorteia um ponto do chunk e um orçamento de 0 a 65535 blocos.

1. **Começo.** O ponto precisa ser lava parada; senão a tentativa falha.
2. **Chaminé.** A superfície da coluna é achada de cima para baixo, pulando o que o vulcão pode substituir: ar, água, troncos, folhas, trepadeiras, camada de neve, gelo e plantas. Da lava do começo até ali a coluna vira lava, com basalto nos quatro lados.
3. **Sorteios do cone.** A força da cratera é 3 a 6 e o espalhamento mínimo, 0 a 2.
4. **Cratera.** Enquanto há orçamento, sempre que a fila está vazia a coluna sobe um bloco de lava e começa uma camada nova: os quatro vizinhos da coluna entram na fila com a força da cratera.
5. **Encosta.** Cada posição da fila acha o chão da sua coluna do mesmo jeito que a chaminé. Se o chão está acima da altura de onde a posição veio, ela é descartada. Senão vira basalto logo acima do chão, gasta 1 do orçamento e põe os quatro vizinhos na fila. Se o basalto caiu abaixo da altura de onde veio, a força sobe pelo menos até o espalhamento mínimo: a encosta corre um pouco mais ao descer um degrau.
6. **Perda de força.** Cada vizinho perde 1 de força com chance de 1 em 2, e um sorteio só, de 16 valores, decide os quatro. Força 0 não entra na fila. Na mesma camada, uma coluna só volta à fila com força maior que a anterior.
7. **Árvores e neve.** Antes de virar basalto, a posição come a árvore que está ali: troncos, folhas e trepadeiras, bloco a bloco para cima, até o primeiro que não seja um deles. Uma camada de neve some sozinha, sem comer o que está acima.
8. **Fim.** Acaba quando o orçamento termina ou a cratera chega ao limite de altura. Um último bloco de lava fecha o topo, e cada lava do topo até o segundo bloco acima da superfície original recebe um tique, para escorrer pela encosta.

Com orçamento 0 sobra só a chaminé, com um bloco de lava acima da superfície.

## Diferenças

- **Altura da lava.** O original procurava a lava na altura 0 a 31, o fundo do mundo da 1.2.5. Aqui a procura é na altura -64 a -33, o fundo do mundo de hoje (decisão do dono). As tentativas por chunk são as mesmas.
- **Corte.** O mármore e o vulcão são cortados no chunk de origem e nos oito vizinhos, porque o passo de geração da 26.4 só escreve ali (a mesma regra do óleo, em `buildcraft-oleo.md`). O original escrevia em qualquer chunk carregado.
- **Topo da cratera.** O original parava a cratera na altura 125, 3 abaixo do topo do mundo de 128. Aqui ela para 3 abaixo do topo do mundo de hoje.
- **Resistência a explosões de outros mods.** O original também informava uma resistência própria (6 nos mármores, 12 nos basaltos), lida só pelas explosões de outros mods, nunca pelas do jogo. Aqui vale uma resistência só, 6 para os cinco.
- **Frequência.** Quanto mármore e quantos vulcões aparecem nas cavernas de hoje não foi medido; a conferência é visual, do dono.
