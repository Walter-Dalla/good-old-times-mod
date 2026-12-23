# Advanced Machines: comportamento recriado

Fonte: **Advanced Machines 4.1**, complemento do IndustrialCraft 2 1.95b, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/AdvancedMachines_4.1_client/`, com a configuração do pacote em `.reference/ftb-retro/original/config/IC2AdvancedMachine.cfg` (nomes e sons iguais aos padrões do código). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.advancedmachines`. As regras são Java puro, sem classe do jogo: `AdvancedKind` (as três máquinas), `AdvancedBuffer` (energia), `SpinRule` (o tick da rotação) e `RotarySupplement` (o suplemento do macerador rotativo). O lado do mundo usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo).

## As máquinas

Três versões rápidas das máquinas do IC2. Cada uma lê as receitas da máquina comum correspondente (`docs/modpack/industrialcraft-2-maquinas.md`) e respeita a quantidade de entrada da receita.

| Máquina | Id | Receitas que lê | Saídas | Leitura na tela |
|---|---|---|---|---|
| Rotary Macerator | `good-old-times:rotary_macerator` | macerador (`macerating`) | 2 | "Speed:" e velocidade em `RPM` (`%5d RPM`, velocidade × 1) |
| Singularity Compressor | `good-old-times:singularity_compressor` | compressor (`compressing`) | 1 | "Pressure:" e pressão em `PSI` (`%6d PSI`, velocidade × 10) |
| Centrifuge Extractor | `good-old-times:centrifuge_extractor` | extrator (`extracting`) | 3 | "Speed:" e velocidade em `M/S` (`%5d M/S`, velocidade × 1) |

Espaços de cada máquina: uma entrada, o espaço de baixo, as saídas da tabela e quatro espaços de melhoria. O macerador rotativo tem mais um, o do suplemento, e o espaço de baixo dele nunca é lido e não aceita nada (ver "Energia").

O resultado de uma operação vai para as saídas em ordem: enche a primeira que aceita o item, o que sobra vai para a seguinte. A operação só começa quando o total que as saídas aceitam cabe o resultado inteiro.

## Rotação

A máquina não tem um tempo fixo por operação: ela gira. A velocidade sobe enquanto ela tem energia e algo que a faz girar, e o progresso soma uma fração da velocidade a cada tick. Uma operação termina quando o progresso chega a 4000.

A cada tick, nesta ordem:

1. **Espaço de baixo.** Se a carga está menor ou igual ao teto, o espaço de baixo é consultado (ver "Energia").
2. **Fim de operação.** Se o progresso chegou a 4000: a operação termina (entrada consumida, resultado nas saídas, se ainda couber), o progresso volta a 0 e a máquina se apaga.
3. **Trabalho.** A máquina vê se tem trabalho (entrada com resultado e lugar para ele), uma vez, depois do passo 2.
4. **Giro.** Com carga maior que 0 e (trabalho ou sinal de redstone): a velocidade sobe a aceleração e a máquina gasta o custo de aceleração; já na velocidade máxima, fica nela e gasta 3 EU. A máquina acende. Sem isso, a velocidade cai 4 por tick (sem passar de 0) e, quando chega a 0, a máquina se apaga.
5. **Progresso.** Acesa com progresso, ela perde o progresso se o trabalho sumiu. Sem trabalho e sem progresso, o progresso fica em 0. Com trabalho e velocidade, ela soma ao progresso a velocidade ÷ 30 (divisão inteira).

Consequências:

- **Sinal de redstone aquece a máquina.** Com sinal e sem trabalho ela gira, gasta energia e acende, mas o progresso fica em 0. Quando chega a entrada, a máquina já está rápida.
- **A máquina embala.** Sem energia ela continua acesa enquanto a velocidade cai, e o progresso continua subindo, sem gastar nada, até a velocidade chegar a 0.
- **O gasto pode deixar a carga negativa.** A máquina gira com qualquer carga maior que 0 e gasta o custo inteiro: com 1 EU e custo 3 a carga fica em −2, e a máquina para de girar até receber energia.

Melhorias, contadas como nas máquinas do IC2 (`Upgrades`: overclocker até 32, transformador até 10, armazenamento sem limite):

| Overclockers (n) | Custo de aceleração, EU por tick (3 × 2ⁿ, inteiro) | Aceleração por tick (1,6ⁿ, inteiro) | Velocidade máxima (7500 + 500 n) | Ticks até a 1ª operação | Ticks até a velocidade máxima | Na velocidade máxima: ticks por operação | EU por operação |
|---|---|---|---|---|---|---|---|
| 0 | 3 | 1 | 7500 | 505 | 7500 | 16 | 48 |
| 1 | 6 | 1 | 8000 | 505 | 8000 | 16 | 48 |
| 2 | 12 | 2 | 8500 | 354 | 4250 | 15 | 45 |
| 3 | 24 | 4 | 9000 | 249 | 2250 | 14 | 42 |
| 4 | 48 | 6 | 9500 | 203 | 1585 | 13 | 39 |

As colunas de ticks partem da máquina parada, com energia sobrando e entrada sempre presente. Sem melhorias a máquina leva 505 ticks e 1515 EU até a primeira operação e 7500 ticks e 22500 EU até a velocidade máxima; daí em diante faz uma operação a cada 16 ticks por 48 EU. Na velocidade máxima o gasto é sempre 3 EU por tick, com ou sem overclockers: eles encurtam a subida e encarecem cada tick dela. Um overclocker sozinho só piora (mesma aceleração, custo dobrado, máximo mais alto).

A velocidade e o progresso são números de 16 bits com sinal, como no original. Com muitos overclockers a aceleração passa de 32767 e a velocidade estoura para negativo; o comportamento que resulta é o do original, sem correção.

A melhoria de transformador muda só a entrada máxima e o nível de descarga (ver "Energia"); a de armazenamento, só o teto.

## Energia

| Grandeza | Valor |
|---|---|
| Entrada máxima | 32 × 4ⁿ, n = transformadores |
| Teto | 5000 + 5000 × armazenamentos + entrada máxima − 1 (5031 sem melhorias) |
| Pedido | a máquina pede energia enquanto a carga é menor ou igual ao teto menos a entrada máxima |
| Pacote acima da entrada máxima | explode a máquina e nada é guardado; a explosão é a das máquinas do IC2 (`docs/modpack/industrialcraft-2.md` § Explosão e choque) |
| Pacote aceito | soma à carga; o que passar do teto volta para a rede e a carga fica no teto |

**Espaço de baixo** (consultado no passo 1 da rotação, sempre que a carga está menor ou igual ao teto, com ou sem trabalho):

- **Pó de redstone:** soma um teto inteiro (o teto atual, 5031 sem melhorias), mesmo passando do teto, e é consumido.
- **Bateria de uso único (bateria SU):** soma 1000 EU, mesmo passando do teto, e é consumida.
- **Item elétrico recarregável que fornece energia:** é descarregado até o que falta para o teto, como consumidor de nível igual ao número de melhorias de transformador. Sem transformador o nível é 0 e nenhum item descarrega; um item de nível 1 precisa de pelo menos um transformador.
- O macerador rotativo nunca lê o espaço de baixo: só recebe energia pela rede. Por isso o espaço recusa qualquer item, da mão do jogador ou de um funil (decisão do dono, D2, 2026-12-22). Um item que já estava ali num mundo salvo continua e pode ser tirado.

A carga é salva com o bloco e volta como estava, mesmo acima do teto ou negativa.

## Suplemento do macerador rotativo

O macerador rotativo tem um espaço a mais, o do suplemento. Certos pares de resultado normal e suplemento trocam o resultado por outro, durante um lote de resultados:

| Resultado normal | Suplemento | Resultado especial | Quantidade | Lote |
|---|---|---|---|---|
| pó de ferro | carvão ou carvão vegetal | pó de ferro refinado (`refined_iron_dust`) | a do resultado normal | 128 |
| pó de cobre | qualquer item cujo resultado no macerador é pó de estanho | pó de bronze | a do resultado normal | 4 |
| pó de carvão | célula de água | pó de carvão hidratado | 1 | 8 |

- **Início do lote.** Sem lote em andamento e com um par da tabela, a máquina dá o resultado especial e o lote começa com o tamanho da tabela.
- **Durante o lote.** O resultado é sempre o especial do par atual. Se o suplemento trocado não forma par com a entrada, não há resultado: a máquina para, como no original, até o par voltar ou o suplemento sair.
- **Sem suplemento** o resultado é o normal.
- **Contagem.** Cada saída que recebe itens de uma operação conta um resultado do lote; um resultado que se divide entre as duas saídas conta dois. Quando falta só um, o suplemento perde um item. Assim um carvão serve exatamente 128 colocações de pó de ferro refinado.
- **Suplemento tirado no meio do lote.** Na próxima colocação o lote acaba, sem consumir nada.
- **Clique no espaço do suplemento** com um lote em andamento: o suplemento perde um item e o lote acaba.
- A contagem do lote não é salva com o bloco: ao carregar o mundo, o lote recomeça do zero.

## O bloco

- Dureza 2, som de metal. Precisa de picareta para cair; sem ela não dá nada.
- Colocado com a frente virada para o jogador, sempre na horizontal.
- Aparência acesa enquanto a máquina está acesa (ver "Rotação"). Acesos, o macerador rotativo e o compressor de singularidade soltam fumaça por cima (quatro partículas por exibição, perto do topo); o extrator centrífugo não.
- Quebrado sem chave inglesa, cai a carcaça `advanced_machine_block`, não a máquina, e todo o conteúdo (entradas, saídas, espaço de baixo, melhorias, suplemento) se espalha no chão.
- **Chave inglesa** (`docs/modpack/industrialcraft-2-ferramentas.md` § Chave inglesa): gira a frente para qualquer face horizontal diferente da atual; tirada, a máquina cai inteira sempre (chance 1). A energia guardada se perde.
- **Funis e canos:**

| Face | Espaço |
|---|---|
| cima | entrada |
| baixo | espaço de baixo (no macerador rotativo, só retira) |
| lados | saídas |

O suplemento só entra pela mão do jogador. Clique direito sem agachar abre a tela.

## Telas

Todas 176 × 166, com o inventário do jogador a partir de (8, 84) e a barra rápida em (8, 142).

| Espaço | Rotary Macerator | Singularity Compressor | Centrifuge Extractor |
|---|---|---|---|
| Entrada | (56, 17) | (56, 17) | (56, 17) |
| Espaço de baixo | (56, 53) | (56, 53) | (56, 53) |
| Saídas | (115, 25), (115, 46) | (115, 35) | (115, 17), (115, 35), (115, 53) |
| Melhorias | (152, 6 + 18 i), i = 0 a 3 | igual | igual |
| Suplemento | (75, 17) | — | — |
| Seta de progresso | x 75, y 34 | x 79, y 34 | x 79, y 34 |

- Título no alto (x 49 no macerador e no extrator, x 32 no compressor); "Inventory" acima do inventário do jogador.
- A leitura da tabela de "As máquinas": rótulo em (10, 36) ("Pressure:" em (6, 36)) e o número formatado em (10, 44).
- Medidor de carga entre a entrada e o espaço de baixo, 14 px de altura, enche de baixo para cima com carga × 14 ÷ teto; só aparece com carga maior que 0.
- Seta de progresso: progresso × 24 ÷ 4000 + 1 px de largura.
- As saídas só retiram. Shift-clique: de dentro da máquina para o inventário; do inventário, melhoria para os espaços de melhoria e o resto para a entrada.

## Receitas

Grade 3 × 3, resultado de 1 unidade, forma `RRR` / `RMR` / `RAR`; A é `advanced_machine_block`:

| Resultado | R | M |
|---|---|---|
| Rotary Macerator | lingote de ferro refinado (`#c:ingots/refined_iron`) | macerador |
| Singularity Compressor | obsidiana | compressor |
| Centrifuge Extractor | célula de água eletrolisada (`electrolyzed_water_cell`) | extrator |

O pó de ferro refinado (`refined_iron_dust`) vira lingote de ferro refinado (`refined_iron_ingot`) na fornalha e no alto-forno.

## Sons

Os sons são os arquivos do IC2 já registrados para as máquinas comuns (`docs/modpack/industrialcraft-2-maquinas.md` § Sons):

| Máquina | Som de operação | Interrupção |
|---|---|---|
| Rotary Macerator | `macerator_op` | `interrupt_one` |
| Singularity Compressor | `compressor_op` | `interrupt_one` |
| Centrifuge Extractor | `extractor_op` | `interrupt_one` |

Os momentos, pelo tick da rotação:

- **Começo:** a máquina acendeu neste tick, ou girou logo depois de terminar uma operação. O som de operação toca desde o começo.
- **Fim:** uma operação terminou; o som é cortado (e recomeça no mesmo tick se a máquina continua girando).
- **Interrupção:** a velocidade chegou a 0; o som é cortado e `interrupt_one` toca uma vez.

## O que mudou

Em relação ao Advanced Machines 4.1, e por quê:

- **Espaço de baixo como no 4.1.** O macerador rotativo não lê o espaço de baixo, e o espaço dele recusa tudo; os outros dois aceitam pó de redstone e bateria SU sempre e um item recarregável só quando o nível dele é no máximo o número de transformadores (decisão do dono). No 4.1, logo depois de carregar o mundo, a máquina descarregava itens de nível 1 uma vez antes de recalcular as melhorias; essa descarga a mais não existe aqui. As melhorias são contadas no começo de cada tick (no 4.1, só ao receber um pacote e enquanto a máquina girava): o nível de descarga é sempre o dos transformadores que estão nos espaços, mesmo numa máquina que ainda não recebeu energia da rede. No 4.1 o índice do espaço de energia do macerador rotativo apontava para a primeira saída (um pó de redstone ali virava energia, então redstone macerado alimentava a máquina); o dono escolheu não recriar isso e fechar o espaço de baixo (D2, 2026-12-22).
- **Conteúdo inteiro ao quebrar.** O 4.1 deixava cair só uma pilha do conteúdo e apagava o resto (decisão do dono).
- **Quantidade de entrada da receita.** O 4.1 consumia um item por operação, qualquer que fosse a receita; aqui a operação consome a quantidade de entrada da receita, como as máquinas do IC2.
- **Suplemento tirado no meio do lote.** O 4.1 travava o jogo quando o último resultado do lote saía com o espaço do suplemento vazio; aqui o lote simplesmente acaba.
- **Armazenamento vale 5000.** A melhoria de armazenamento soma 5000 ao teto aqui, contra 10000 nas máquinas do IC2: são os números de cada mod original.
- **Contagem do lote não salva**, como no 4.1.
- **Sons nas transições.** O 4.1 mandava o evento de começo a cada tick em que a máquina girava; aqui os eventos de som saem só quando o estado muda (começo, fim, interrupção). O jogador ouve a mesma coisa.
- **Técnica moderna por dentro.** Receitas como dados, o API Lookup de EU do mod (`docs/design/energia.md`) e o formato de contêiner do jogo; o jogador não percebe diferença.
