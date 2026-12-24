# IndustrialCraft 2: ferramentas

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`. A carga dos itens elétricos (carregar, descarregar, gastar, nível) está em `docs/modpack/industrialcraft-2-itens.md`; as armaduras, em `docs/modpack/industrialcraft-2-armaduras.md`.

Código: pacote `com.goodoldtimes.ic2.item`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `WrenchRule` decide o que um clique da chave inglesa faz, `ScannerRule` faz a conta dos scanners, `LaserRule` guarda os sete modos do laser e o passo do raio, `SaberRule` os gastos do sabre nano. O lado do mundo (itens, entidade do raio, blocos que respondem à chave) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo). "Carga / limite / nível" é a carga máxima em EU, o limite de transferência por operação e o nível do item elétrico.

Decisões do dono que valem para todas as ferramentas:

- **Combate.** O jogo atual tem tempo de recarga do ataque; o 1.2.5 não tinha. Fica a recarga do jogo, com a velocidade de ataque do tipo vanilla de cada ferramenta (furadeira = picareta, motosserra = machado, enxada elétrica = enxada, sabre = espada), e os valores de dano do original.
- **Mensagens.** Toda linha que o original escrevia no chat vira texto traduzível (`en_us` e `pt_br`); o texto em inglês desta página é o do original.
- **Sons.** Os sons são os arquivos do IC2 (ver "Sons" abaixo); nenhum som do jogo é emprestado.

## Ferramentas elétricas

Regras comuns (todas as ferramentas desta seção):

- **Sem carga, como a mão.** Enquanto a carga não paga uma operação, a ferramenta cava na velocidade 1 em qualquer bloco.
- **Com carga.** Velocidade da ferramenta nos blocos da sua lista e nos blocos do seu tipo (picareta ou machado, com o nível da tabela); nos outros, velocidade 1.
- **Gasto.** Cada bloco quebrado gasta uma operação. O gasto passa pela carga do item (e pelas mochilas de energia vestidas, ver `industrialcraft-2-itens.md`).
- **Sem encantamento e sem conserto.** Valor de encantamento 0; não se conserta na bigorna. A barra do item mostra a carga, não durabilidade.
- **Aba criativa:** cada ferramenta aparece cheia e vazia.
- **Dano de ataque:** o do tipo de ferramenta do 1.2.5 sem bônus, só o do material (ferro 2, diamante 3), salvo onde a tabela diz outro.

| Id | Carga / limite / nível | EU por operação | Velocidade | Tipo e nível | Dano |
|---|---|---|---|---|---|

### Furadeira e furadeira de diamante

- **Blocos rápidos:** todo bloco de material pedra ou metal, mais: pedregulho, laje de pedra (simples e dupla), pedra, arenito, pedregulho com musgo, minério e bloco de ferro, minério de carvão, minério e bloco de ouro, minério e bloco de diamante, gelo, netherrack, minério e bloco de lápis-lazúli, minério de redstone (aceso ou não), tijolos, pedra luminosa, bloco de grama, terra, micélio, areia, cascalho, neve (camada e bloco), argila e terra arada.
- A de diamante tem a mesma lista e também a obsidiana.
- Onde a lista coincide com as etiquetas `minecraft:mineable/pickaxe` e `minecraft:mineable/shovel` do jogo, a parte que implementa usa as etiquetas e anota aqui o que muda.
- **Como ficou.** "Material pedra ou metal" é a etiqueta `minecraft:mineable/pickaxe`, que já tem quase toda a lista (pedras, minérios, blocos de metal, tijolos, gelo, netherrack, obsidiana) e também os blocos de pedra e metal que o 1.2.5 não tinha. A parte de terra da lista não usa `minecraft:mineable/shovel`, que traz muito mais (areia de almas, pó de concreto, lama): são só terra, bloco de grama, micélio, areia, cascalho, neve (camada e bloco), argila e terra arada, mais a pedra luminosa, que não tem etiqueta de ferramenta. A obsidiana já está em `mineable/pickaxe`, então as duas furadeiras a cavam rápido, como no 1.2.5 (o material dela era pedra); o que muda na de diamante é o nível, que a deixa cair.
- **O que cai não depende da carga.** A furadeira é picareta de ferro (a de diamante, de diamante) para decidir se o bloco cai, com ou sem carga: vazia, ela cava devagar mas a pedra e os minérios do seu nível ainda caem. Os blocos da lista que não são de picareta (terra, areia, neve) caem como cairiam com a mão.

### Motosserra

- **Blocos rápidos:** todo bloco de material madeira, mais: tábuas, estante, tronco, baú, folhas, teia, a plantação do IC2 e as folhas de seringueira.
- **Golpe.** Se a carga paga duas operações seguidas (100 EU), o alvo leva 10 de dano; senão, 1. O original dava o dano de 1 do item e somava o golpe próprio; o resultado percebido é 10 ou 1.
- **Tosa.** Clique direito num animal tosquiável (ovelha, vaca-cogumelo): gasta duas operações e, se o animal puder ser tosado, cai o que a tosa dá. O original gastava os 100 EU antes de perguntar se o animal podia ser tosado: uma ovelha já tosada também custa 100 EU. Num bloco que a tesoura corta, quebrado (folhas e os outros que a tesoura do jogo corta), se o bloco pode ser tosado e a carga paga duas operações, ele cai como se fosse cortado por tesoura.
- **Como ficou.** "Material madeira" é a etiqueta `minecraft:mineable/axe` (tábuas, estante, tronco, baú e os outros blocos de madeira); as folhas são `minecraft:leaves`, que inclui as de seringueira; a plantação do IC2 ainda não existe. A motosserra é machado de ferro para decidir o que cai, com ou sem carga. O golpe é 1 multiplicado pela força do ataque (a recarga do jogo) e, pago, 10 na mesma proporção: com a barra cheia, 10. O efeito Força soma no golpe de 1, não no de 10: no 1.2.5 eram dois golpes seguidos, o do jogo (1 mais a Força) e o da motosserra (10), e valia o maior dos dois. Por isso o golpe pago dá 10 com ou sem Força I, e só passa de 10 quando o do jogo, sozinho, passa; o golpe não pago é o do jogo. Os blocos que caem inteiros são as folhas, a teia, a trepadeira, a grama baixa, a samambaia e o arbusto seco; o bloco cortado custa as duas operações da tosa e mais a operação do bloco, e ainda deixa o que deixaria (a muda das folhas, por exemplo), como no 1.2.5. A ovelha tosada faz o som próprio dela no jogo; a motosserra não acrescenta outro (os sons da motosserra estão em "Sons").

### Enxada elétrica

- **Blocos rápidos:** terra, bloco de grama e micélio.
- **Arar.** Clique direito num bloco que o jogador pode mudar: gasta 50 EU **antes** de olhar o bloco (o original gastava mesmo quando o bloco não virava terra arada); sem os 50 EU, nada acontece. Terra vira terra arada; bloco de grama também, se o clique não foi na face de baixo e não há nada em cima.
- A enxada elétrica não tem tipo de ferramenta: nada de que se precise ferramenta cai por ela. Arar não faz som.

### Torneira elétrica

- Clique direito em tronco de seringueira: gasta 50 EU e faz exatamente o que a torneira comum faz no mesmo lugar (`industrialcraft-2-recursos.md` § Torneira). Em outro bloco, ou sem os 50 EU, nada acontece.
- Quebrar um bloco com ela não gasta nada: no 1.95b só a furadeira, a motosserra e a enxada pagavam o bloco quebrado. Ela não tem tipo de ferramenta, então cava como a mão.

## Sabre nano

Um só id, `nano_saber`, onde o 1.2.5 tinha dois (ligado e desligado): o estado fica num componente do item. Carga / limite / nível: 40000 / 128 / 2.

- **Ligar e desligar.** Clique direito: desliga se estiver ligado; liga se estiver desligado e tiver alguma carga (carga maior que 0).
- **Dano:** 20 ligado, 4 desligado. Velocidade de ataque da espada. O efeito Força soma o seu valor aos 20 (23 com Força I), como no 1.2.5; não é multiplicado. Ligado, o efeito Fraqueza tira do dano inteiro 2 no nível I e o dobro a cada nível, como no 1.2.5: 18 com Fraqueza I, 16 com II, 4 com IV; da V em diante o sabre sozinho não acerta. A Força entra antes (21 com Força I e Fraqueza I), e a carga não conta: sem os 40 EU ele acerta e depois desliga (dono, 2026-12-23). Desligado, vale a Fraqueza do jogo de hoje, que no nível I já zera os 4 e ele não acerta; no 1.2.5 sobravam 2. Essa diferença do sabre desligado não foi decidida pelo dono.
- **Diferença, a aparência.** Ligado, o sabre troca entre os seus dois sprites a cada tick; o original sorteava um dos dois a cada desenho.
- **Cavar.** Ligado, velocidade 4 na teia e em todo bloco que a mão colhe (terra, madeira, areia, folhas...); nos blocos que pedem ferramenta (pedra, minérios) fica a velocidade da mão, como no 1.2.5, que só contava a velocidade da ferramenta num bloco que o jogador podia colher. Desligado, velocidade 1. Só a teia é colhida pelo sabre.
- **Gastos, só ligado:**

| Quando | EU |
|---|---|
| golpe em qualquer alvo | 40 |
| bloco quebrado | 80 |
| a cada 16 ticks, na barra rápida (espaços 0 a 8) | 128 |
| a cada 64 ticks, no resto do inventário | 512 |
| golpe num jogador, por peça nano que ele veste | 16 a mais |

- **Desliga sozinho.** Um gasto que a carga não paga inteiro não tira nada e desliga o sabre. No golpe num jogador, os gastos são cobrados um a um: primeiro os 16 de cada peça nano, depois os 40; todos são tentados, mesmo depois de um falhar.
- **Peças nano.** O golpe do sabre ligado num jogador dá 30 pontos de dano a cada peça de armadura nano que ele veste. A peça tem só 27 pontos (a escala da carga), então o golpe **destrói cada peça nano vestida**, qualquer que seja a carga dela, e o sabre paga 16 EU por peça. Mantido como no 1.95b por fidelidade; o dono pode trocar (alternativa: tirar da peça a carga de 30 pontos, 30 × 40 = 1200 EU, em vez de destruí-la).
- Desligado, nada é gasto e o golpe tira 4.
- **Aba criativa:** cheio e vazio, desligados.

## Laser de mineração

`mining_laser`: carga / limite / nível 200000 / 120 / 2. Cava como a mão; o golpe não tem dano próprio. Decisão do dono: os modos, os custos e o alcance são os do original.

- **Trocar de modo.** Clique direito com a tecla de troca de modo apertada: passa ao modo seguinte (depois do último volta ao primeiro) e escreve "Laser Mode: <nome>". Não gasta nada.
- **Disparar.** Clique direito sem a tecla: gasta o custo do modo; sem a carga inteira, nada acontece. O raio sai da posição do jogador, na altura dos olhos menos 0,1, na direção para onde ele olha.

| # | Modo | Custo (EU) | Alcance | Força | Blocos que quebra | Especial |
|---|---|---|---|---|---|---|
| 0 | Mining | 1250 | sem limite | 5 | sem limite | — |
| 1 | Low-Focus | 100 | 4 | 5 | 1 | — |
| 2 | Long-Range | 5000 | sem limite | 20 | sem limite | — |
| 3 | Horizontal | 3000 | sem limite | 5 | sem limite | raio nivelado, só clicando num bloco |
| 4 | Super-Heat | 2500 | sem limite | 8 | sem limite | funde o que quebra |
| 5 | Scatter | 10000 | sem limite | 12 | sem limite | 25 raios |
| 6 | Explosive | 5000 | sem limite | 12 | sem limite | explode no primeiro toque |

- **Horizontal.** Só dispara pelo clique direito num bloco: se a altura dos olhos menos 0,1 está a menos de 1,5 do centro do bloco clicado, gasta 3000 e solta um raio reto (sem inclinação), na direção horizontal do olhar, na altura do centro do bloco; senão escreve "The mining laser cannot fire at such a steep angle" e não gasta nada. No ar, nesse modo, o clique não faz nada e não custa nada.
- **Scatter.** 25 raios: para cada desvio de direção horizontal −40, −20, 0, 20, 40 graus, cada desvio de inclinação −40, −20, 0, 20, 40 graus (nessa ordem, a direção por fora).

### O raio

**Aparência.** Planos cruzados de 0,9 bloco com a folha original, virados para a direção do voo, mais um quadrado na cauda. O raio recebe a luz do mundo: é escuro no escuro. Um raio nivelado e exatamente para o sul não é desenhado, como no original.

O raio é uma entidade que anda 1 bloco por tick na sua direção, com alcance, força e um número de blocos que ainda pode quebrar. A cada tick:

1. **Fim.** Se o alcance é menor que 1, a força é 0 ou menos, ou não restam quebras, o raio acaba (o explosivo explode onde está).
2. **Toque.** Procura, no trecho que vai andar, o primeiro bloco e a primeira entidade que toca (a caixa da entidade crescida 0,3 em cada lado). Líquidos não contam como toque: o raio atravessa lava e água sem tocá-las. A entidade só conta se estiver antes do bloco; o dono do raio é ignorado nos primeiros 5 ticks.
3. **Explosivo.** Qualquer toque: explosão de força 5 onde o raio está, e o raio acaba.
4. **Entidade.** Leva de dano a parte inteira da força (se for mais que 0), pega fogo pelo mesmo número de segundos, e o raio acaba.
5. **Bloco.** Um bloco que o raio nunca quebra acaba com ele. Os outros custam força: **perda = (resistência a explosão do bloco + 0,3) ÷ 10**. Se a força fica em 0 ou mais, o bloco quebra e as quebras restantes caem em 1:
   - TNT é acesa;
   - no Super-Heat, um bloco de madeira some sem deixar nada; nos outros, para cada item que o bloco deixaria e que tem resultado de fornalha: se o resultado é um bloco diferente do original e nenhum bloco foi posto ainda, o resultado toma o lugar do bloco; senão o resultado cai como item. Achado um resultado, a força vira 0 (o raio acaba no tick seguinte). Sem resultado nenhum, o bloco quebra normalmente;
   - quebra normal: os itens do bloco caem, cada um com chance 0,9, e o bloco some; uma vez em dez, se o material do bloco pega fogo, fica fogo no lugar.
   Se a força fica abaixo de 0, o bloco fica, e o raio acaba no tick seguinte.
6. **Nada tocado:** a força cai 0,5.
7. **Anda.** O raio avança 1 bloco e o alcance cai a distância andada (1). Se agora está dentro da água, ele acaba, sem explodir, mesmo o explosivo. Na lava ele segue, pagando só os 0,5 de um passo vazio.

Exemplo: o modo Mining (força 5) disparado encostado numa parede de pedra (resistência 6) paga 0,63 por bloco e quebra 7 pedras (força 0,59 depois da sétima; a oitava levaria a −0,04 e fica). Cada bloco de ar antes da parede custa 0,5.

- **Nunca quebra:** tijolos (o bloco), obsidiana, rocha-mãe e vidro (o bloco comum); um toque num deles acaba com o raio. A lista do original também tem lava e água, mas o raio nunca toca um líquido (passo 2), então essas duas entradas não têm efeito: a lava é atravessada e a água acaba com o raio só pelo passo 7.
- **Explosão.** A explosão do IC2 (`industrialcraft-2-explosivos.md`) com força 5 e taxa de queda 0,85, no ponto onde o raio está.
- O raio não é salvo com o mundo (o original não guardava nada).

## Chave inglesa

Duas chaves: a comum (`ic2_wrench`, 161 usos, como durava na 1.2.5, empilha 1) e a elétrica (`electric_wrench`, 12000 / 250 / 1, 50 EU por uso). A chave do BuildCraft é outro item e não faz nada aqui.

**Clique direito num bloco que responde à chave**, antes do uso do próprio bloco:

1. Se a chave não paga 1 uso, nada acontece.
2. **Face pedida.** A face clicada. Agachado, a oposta. Com a tecla Alt do IC2 apertada: a face seguinte à atual (atual + 1, módulo 6); com Alt e agachado, a anterior (atual + 5, módulo 6). Faces numeradas na ordem baixo, cima, norte, sul, oeste, leste (0 a 5, a ordem de `EuSide`).
3. **Girar.** Se o bloco pode virar para a face pedida, vira e gasta 1 uso.
4. **Tirar.** Senão, se o bloco pode ser tirado e a chave paga 10 usos, o bloco sai:
   - chave elétrica no modo sem perda e bloco com chance menor que 1: precisa de 200 usos (10000 EU); sem eles, escreve "The wrench lacks the energy to remove without loss" e nada acontece; com eles, gasta os 200 e o bloco cai inteiro;
   - nos outros casos gasta 10 usos e o bloco cai inteiro com a chance dele (sorteio de 0 a 1 menor ou igual à chance); senão, cai o que o bloco deixa quando quebrado.
   O que o bloco guardava (itens) se espalha como ao quebrar; a energia guardada se perde.
5. Senão, nada.

**Custo dos atos:**

| Ato | Chave comum | Chave elétrica |
|---|---|---|
| girar | 1 uso | 50 EU |
| tirar | 10 usos | 500 EU |
| tirar sem perda | — | 10000 EU |

A chave comum **sempre** paga: com menos de 10 usos ela ainda tira o bloco e se quebra. A elétrica só age com a carga inteira do ato na própria carga.

**Modo sem perda.** Clique direito da chave elétrica com a tecla de troca de modo apertada (no ar ou num bloco): liga ou desliga o modo e escreve "The wrench now removes machines without loss" ou "The wrench no longer removes machines without loss". Com a tecla apertada, o clique num bloco não gira nem tira.

**Blocos deste mod:**

| Blocos | Gira | Tira | Chance de cair inteiro |
|---|---|---|---|
| `batbox`, `mfe`, `mfsu` | para qualquer face menos a atual | sim | 1,0 |
| `lv_transformer`, `mv_transformer`, `hv_transformer` | para qualquer face menos a atual | sim | 1,0 |
| `ic2_generator`, `geothermal_generator`, `water_mill`, `ic2_solar_panel`, `wind_mill` | não | sim | 0,9 |
| `macerator`, `extractor`, `compressor`, `recycler`, `canning_machine` | não | sim | 0,85 |
| `induction_furnace` | não | sim | 0,8 |
| `mass_fabricator` | não | sim | 0,7 |
| `iron_furnace`, `electric_furnace`, `electrolyzer` | não | sim | 1,0 |
| `pump`, `miner`, `teleporter`, `tesla_coil`, `magnetizer`, `terraformer`, `cropmatron` | não | sim | 1,0 |
| `personal_safe`, `trade_o_mat` | não | sim (o lado do mundo só deixa quem tem acesso; o cofre, só vazio) | 1,0 |
| `nuclear_reactor`, `reactor_chamber` | não | sim | 0,8 |
| `rotary_macerator`, `singularity_compressor`, `centrifuge_extractor` (Advanced Machines) | só para as faces horizontais, menos a atual | sim | 1,0 |
| `lv_solar_array`, `mv_solar_array`, `hv_solar_array` (Compact Solars) | não | sim | 1,0 |
| todos os cabos | não | não | — |

Como nenhuma máquina nem gerador do IC2 gira, a chave num deles sempre tenta tirar. As três máquinas do Advanced Machines giram só entre as faces horizontais: clicar em cima, embaixo ou na face atual tira a máquina. Num armazenamento ou transformador, clicar na face atual (a de saída) tira o bloco.

No cofre e na máquina de troca, o braço só balança quando a chave age: o jogo do jogador não sabe de quem é o bloco e espera a resposta do mundo. No cofre de outro jogador a chave não faz nada, e o clique segue para o cofre, que recusa o estranho.

Um terraformador com planta dentro é exceção: a chave tira a planta, não o bloco, pelo preço de um giro (`industrialcraft-2-terraformador.md` § Planta).

## Alicate

`cutter`: 513 pontos de durabilidade, empilha 1. O original declara 512, mas na 1.2.5 ele só quebrava quando o dano passava disso; a durabilidade do jogo atual quebra quando o dano chega a ela, por isso o ponto a mais (decisão do dono, 2026-12-22). A chave comum (160 declarados, 161 aqui) e as ferramentas de bronze seguem a mesma regra (decisão do dono, 2026-12-23).

- **Pôr isolamento.** Clique direito num cabo que aceita mais uma camada: consome 1 borracha (`rubber`) do inventário do jogador e gasta 1 ponto. Sem borracha, o cabo fica como estava.
- **Tirar isolamento.** Ao começar a cavar (clique esquerdo) um cabo que tem camada: tira uma camada, cai 1 borracha e gasta 3 pontos.

| Sem isolamento | 1 camada | 2 camadas | 4 camadas |
|---|---|---|---|
| `uninsulated_copper_cable` | `copper_cable` | — | — |
| `gold_cable` | `insulated_gold_cable` | `double_insulated_gold_cable` | — |
| `hv_cable` | `insulated_hv_cable` | `double_insulated_hv_cable` | `quad_insulated_hv_cable` |

Cada clique anda uma coluna. Fibra de vidro, cabo de corrente ultrabaixa, cabo detector e cabo divisor não mudam.

## Medidor de EU

`eu_meter`: não é elétrico, empilha 1, sem durabilidade.

- Clique direito num bloco que é nó de EU (fonte, destino ou condutor). Em outro bloco, nada.
- Primeiro clique num bloco (ou num bloco diferente do último): escreve "Starting new measurement" e guarda a posição.
- Clique seguinte no mesmo bloco: escreve "Measured power: <x> EU/t (avg. over <n> ticks)", com n = ticks desde a última leitura (no mínimo 1) e x = (total conduzido agora − total da última leitura) ÷ n, com até duas casas decimais.
- Todo clique válido guarda o total conduzido pelo bloco e o tempo do mundo, para a medida seguinte.

## Scanners

| Id | Carga / limite / nível | EU por varredura | Raio | Resultado |
|---|---|---|---|---|
| `od_scanner` | 10000 / 50 / 1 | 50 | 2 (5 × 5) | densidade: conta os blocos valiosos |
| `ov_scanner` | 10000 / 50 / 2 | 250 | 4 (9 × 9) | valor: soma o valor dos blocos |

- Clique direito: sem a carga inteira, nada. Com ela, gasta e varre uma coluna de (2 × raio + 1)² blocos por camada, centrada no bloco do jogador, da camada do jogador até a camada mais baixa do mundo (decisão do dono; o original parava em y = 1).
- **No minerador**: cada escolha de alvo com cano abaixo dele cobra do scanner do compartimento uma varredura de camada (a mesma carga por varredura da tabela, inteira ou nada) e devolve o raio; sem carga, o raio é 0 e nada é varrido (`ScannerItem.startLayerScan`; a regra está em `industrialcraft-2-mineracao.md` § Com scanner). O minerador trabalhando recarrega o scanner com a própria energia.
- **Resultado** = 1000 × pontos ÷ blocos varridos, cortado para inteiro. Linhas: "SCAN RESULT: Ore density in this area is <n>" e "SCAN RESULT: Ore value in this area is <n>".
- **Valores** (configuração do modpack, `IC2.cfg`, decisão do dono), lidos pelas etiquetas, nesta ordem; os minérios de ardósia estão nas mesmas etiquetas:

| Etiqueta | Valor |
|---|---|
| `c:ores/gold` | 3 |
| `c:ores/iron` | 4 |
| `c:ores/coal` | 1 |
| `c:ores/lapis` | 3 |
| `c:ores/diamond` | 5 |
| `c:ores/redstone` | 3 |
| `c:ores/copper` | 2 |
| `c:ores/tin` | 2 |
| `c:ores/uranium` | 4 |
| `c:ores/emerald` | 4 |
| `c:ores` (qualquer outro minério) | 1 |

As cinco últimas linhas são a regra do dicionário de minérios da 1.95b: o IC2 dava valor a todo minério registrado no dicionário (cobre e estanho 2, urânio e esmeralda 4, qualquer outro 1), além dos seis valores do `IC2.cfg` (decisão do dono, 2026-12-12). A etiqueta genérica `c:ores` vem por último, então um minério de ferro continua valendo 4.

Um bloco vale o valor da primeira etiqueta que tiver; sem nenhuma, 0. Valioso = valor maior que 0. Exemplo: com o jogador em y = 10, um mundo que desce até 0 e um único minério de ferro na coluna, o scanner de valor varre 11 × 81 = 891 blocos e dá 1000 × 4 ÷ 891 = 4.

## Ferramentas de bronze

`bronze_pickaxe`, `bronze_axe`, `bronze_shovel`, `bronze_sword`, `bronze_hoe`: ferramentas comuns do tipo, com o material **ferro**.

- Nível, velocidade de cavar (6) e dano: os das ferramentas de ferro. A espada de bronze bate como a de ferro.
- Durabilidade 351: o original declara 350 e a ferramenta só quebrava quando o dano passava disso (decisão do dono, 2026-12-23). A de ferro do jogo é 250.
- Valor de encantamento 13 na picareta, no machado, na pá e na espada (o ferro dá 14). A enxada não muda nada: fica a da enxada de ferro.
- A picareta, o machado e a pá são das ferramentas do tipo para o nível do bloco.
- O registro do original passava 5,0 para a picareta, o machado e a pá e 7 para a espada; esses números iam para campos próprios das classes do IC2 que o jogo nunca lia (o jogo usava os do material). O comportamento percebido é o de ferro, e é o que vale aqui.
- Conserto com lingote de bronze (`c:ingots/bronze`).

## Sons

Os arquivos são os do IC2 (exceção registrada em `docs/modpack/README.md`), um evento `good-old-times:ic2.<nome>` cada (`Ic2Sounds`). Os sons pontuais saem do servidor, na posição do jogador ou do bloco, e todo jogador perto ouve; os contínuos tocam só no cliente de quem segura a ferramenta.

Momentos que o 1.95b tocava:

- **Chave inglesa** (as duas): depois de virar um bloco e depois de tirar um. Clique sem efeito e "energia insuficiente" não tocam.
- **Laser de mineração**: um som por disparo pago, depois dos raios, um só para os 25 raios do modo dispersão. Mineração, horizontal e superaquecimento usam o mesmo som; foco curto, longo alcance, dispersão e explosivo têm o seu. Trocar de modo, ângulo recusado e o fim do raio (na água ou em qualquer outro lugar) não tocam.
- **Scanners** (os dois): ao pagar a varredura.
- **Alicate**: ao tirar uma camada de isolamento, no centro do cabo. Pôr a camada não toca, como no original.
- **Torneira** (comum e elétrica): cada vez que sai resina, do furo molhado ou do seco, no bloco. Uso sem resina não toca.
- **Motosserra, corte**: um dos dois sons de uso, sorteado. No original ele trocava o som de golpe do bloco enquanto se cavava com ela; aqui toca quando o bloco quebra (com ou sem carga), no bloco. O som de golpe do bloco durante a escavação continua o do jogo.
- **Motosserra, contínuo**: o som parado em laço enquanto ela é o item na mão, e o som de parada uma vez quando deixa de ser.

Momentos escolhidos por este projeto (o 1.95b trazia os arquivos mas nenhum código os tocava; o dono quis ouvi-los, e o momento de cada um é a leitura do nome do arquivo, sem original para conferir):

- **Furadeiras** (as duas): ao quebrar um bloco com a operação paga, o som "duro" num bloco de `minecraft:mineable/pickaxe` e o "macio" nos outros; enquanto o jogador quebra um bloco com uma furadeira que pode pagar, o som de uso em laço.
- **Sabre nano**: o som de ligar quando o clique direito o liga (desligar e descarregar não tocam); um de três golpes, sorteado, a cada acerto e a cada bloco quebrado com ele ligado; o zumbido em laço enquanto é o item na mão e está ligado. Desligado, nada.

## Receitas

Grade 3 × 3; linhas de cima para baixo. A bateria RE é um id só, então cada par de receitas do original (bateria vazia e carregada) vira uma receita.

As receitas já escritas ficam em `good-old-times:<arquivo>`, na tabela abaixo, que o teste `Ic2ToolsDataTest` confere. Em linhas separadas por `/`, as fileiras da grade; a grade é cortada ao retângulo ocupado, como o jogo a lê (a pá, ` B / S / S ` no original, é `B/S/S`). Ingredientes como em `industrialcraft-2-materiais.md` § Receitas de bancada. As receitas de resultado elétrico são do tipo `good-old-times:electric_shaped` (`industrialcraft-2-itens.md`, "Carga levada pela receita"): o item nasce com a soma das cargas dos ingredientes elétricos. As outras são receitas moldadas comuns.

| Arquivo | Grade | Legenda | Resultado |
|---|---|---|---|
| `mining_drill` | ` I /ICI/IBI` | I `#c:ingots/refined_iron`, C `electronic_circuit`, B `re_battery` | 1 `mining_drill` |
| `diamond_drill` | ` D /DdD` | D `#c:gems/diamond`, d `mining_drill` | 1 `diamond_drill` |
| `chainsaw` | ` II/ICI/BI ` | I `#c:ingots/refined_iron`, C `electronic_circuit`, B `re_battery` | 1 `chainsaw` |
| `electric_hoe` | `II / C / B ` | idem | 1 `electric_hoe` |
| `electric_treetap` | `  W/ C /B  ` | W `treetap`, C `electronic_circuit`, B `re_battery` | 1 `electric_treetap` |
| `bronze_pickaxe` | `BBB/ S / S ` | B `#c:ingots/bronze`, S `minecraft:stick` | 1 `bronze_pickaxe` |
| `bronze_axe` | `BB/SB/S ` | idem | 1 `bronze_axe` |
| `bronze_shovel` | `B/S/S` | idem | 1 `bronze_shovel` |
| `bronze_sword` | `B/B/S` | idem | 1 `bronze_sword` |
| `bronze_hoe` | `BB/S /S ` | idem | 1 `bronze_hoe` |
| `nano_saber` | `GA /GA /CcC` | G `#c:dusts/glowstone`, A `advanced_alloy`, C `carbon_plate`, c `energy_crystal` | 1 `nano_saber` |
| `od_scanner` | ` G /CBC/ccc` | G `#c:dusts/glowstone`, C `electronic_circuit`, B `re_battery`, c `copper_cable` | 1 `od_scanner` |
| `ov_scanner` | ` G /GCG/cSc` | G `#c:dusts/glowstone`, C `advanced_circuit`, c `copper_cable`, S `od_scanner` | 1 `ov_scanner` |
| `ov_scanner_alt` | ` G /GCG/cSc` | G `#c:dusts/glowstone`, C `advanced_circuit`, c `copper_cable`, S `re_battery` | 1 `ov_scanner` |
| `eu_meter` | ` G /cCc/c c` | G `#c:dusts/glowstone`, c `copper_cable`, C `electronic_circuit` | 1 `eu_meter` |
| `ic2_wrench` | `B B/BBB/ B ` | B `#c:ingots/bronze` | 1 `ic2_wrench` |
| `electric_wrench` | `  W/ C /B  ` | W `ic2_wrench`, C `electronic_circuit`, B `re_battery` | 1 `electric_wrench` |
| `cutter` | `A A/ A /I I` | A `#c:ingots/refined_iron`, I `#c:ingots/iron` | 1 `cutter` |

Uma bateria RE como ingrediente vale com qualquer carga. A furadeira de diamante nasce com a carga da furadeira usada, como no 1.95b, que a somava como a de qualquer ingrediente elétrico. O sabre, os scanners e a chave elétrica também são `electric_shaped`: o scanner de valor nasce com a carga do scanner de densidade usado. `ov_scanner_alt` é a segunda forma do 1.95b, que pedia uma bateria RE carregada no lugar do scanner de densidade; com um só id de bateria, a nossa aceita a bateria com qualquer carga. O medidor, a chave comum e o alicate são receitas moldadas comuns. `copper_cable` é o cabo de cobre isolado (o nome do id é o do 1.2.5).

As formas das receitas que ainda não têm arquivo:

| Resultado | Forma |
|---|---|
| `mining_laser` | redstone, cristal de energia, cristal de energia; liga avançada, liga avançada, circuito avançado; vazio, liga avançada, liga avançada |

## Adiado

| O quê | Execução |
|---|---|
| Registro no log do servidor de quem tirou um bloco com a chave inglesa | nenhuma |
