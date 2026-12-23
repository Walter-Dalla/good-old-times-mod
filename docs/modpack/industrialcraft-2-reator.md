# IndustrialCraft 2: reator nuclear

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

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

## Pulsos e calor

Cada lugar é visitado uma vez por tique de reator, na ordem de varredura (antes da regra do urânio, a visita aplica as regras de "Refrigeração e isótopos"). Uma célula de urânio só pulsa quando o reator produz, isto é, quando não recebe sinal de redstone. Ao pulsar:

1. **Pulsos** = 1 + o número de células de urânio entre os quatro vizinhos. O reator soma pulsos x 10 EU à saída deste tique de reator (a saída é zerada antes da varredura).
2. **Rodadas de calor** = pulsos + uma por vizinho isótopo esgotado (ver "Refrigeração e isótopos"). Em cada rodada:
   - **Recebedores** são os vizinhos que são célula de refrigerante, placa de reator ou dissipador de calor.
   - Calor da rodada: 10 com 0 ou 1 recebedor, 4 com 2, 2 com 3, 1 com 4.
   - Sem recebedor, o calor vai para o casco. Com recebedores, cada um recebe o calor da rodada (na ordem direita, esquerda, baixo, cima): refrigerante e dissipador o somam ao próprio dano; a placa o **repassa**.
3. Depois das rodadas, a célula se gasta em 1 uso. Uma célula no último uso (dano 9999) tem 1 chance em 3 de virar uma célula de urânio quase esgotado (nova, dano 0); senão se gasta normalmente (dano 10000, e só se perde no uso seguinte).

**Repasse da placa.** A placa que recebe calor conta como recebedores os vizinhos refrigerantes e, se recebeu direto do urânio, também as placas vizinhas (dissipadores não contam). Sem recebedor, ela fica com o calor todo. Com recebedores: enquanto o calor não se divide igualmente entre eles e a placa ainda tem dano, o calor cresce 1 e o dano da placa cai 1 (a placa devolve calor guardado para fechar a conta); cada recebedor fica com a parte inteira, e o que ainda não se divide fica na placa. A parte vai para os vizinhos na ordem esquerda, direita, cima, baixo: o refrigerante a soma ao dano; uma placa vizinha (só no repasse direto do urânio) repassa de novo, agora só para os seus refrigerantes.

Exemplos (um tique de reator): uma célula sozinha dá 10 EU e 10 de calor no casco; duas células lado a lado dão 40 EU (2 pulsos cada) e 40 de calor; uma célula com um refrigerante ao lado dá 10 EU e o refrigerante recebe 10 de calor.

## Refrigeração e isótopos

Na visita de cada lugar, antes da regra do urânio:

- **Célula de refrigerante** com dano: o dano cai 1.
- **Placa de reator** com dano: o dano cai 1 com chance de 1 em 10.
- **Célula de urânio quase esgotado, célula de isótopo esgotado e célula de urânio reenriquecido**: cada uma soma 1 ao calor do casco.
- **Balde de água**, com o casco acima de 4000: tira 250 do casco e vira balde vazio. Com 4000 ou menos não faz nada.
- **Balde de lava**: soma 2000 ao casco e vira balde vazio, qualquer que seja o calor.
- **Gelo**, com o casco acima de 300: tira 300 do casco e a pilha perde um gelo (sem gelo, o lugar fica vazio).
- **Dissipador de calor**:
  1. Troca com cada vizinho refrigerante ou placa, na ordem esquerda, direita, cima, baixo: metade da diferença dos danos (arredondada para zero), no máximo 6 por lado e por visita, passa do mais quente para o mais frio. O dissipador que cede tem o dano reduzido direto; o refrigerante que recebe soma pela regra de desgaste; a placa que recebe repassa o calor aos seus refrigerantes (repasse indireto, ver "Pulsos e calor"). Quando o dissipador recebe, o desgaste vale para ele e o dano do vizinho é reduzido direto.
  2. Depois, com o casco: metade de (dano do dissipador - calor do casco + 1), arredondada para zero, no máximo 25 para um lado ou para o outro. Positiva, o casco ganha esse calor e o dissipador perde o mesmo dano; negativa ou zero, o casco perde e o dissipador ganha.

**Isótopos esgotados.** Quando uma célula de urânio pulsa, cada vizinho isótopo esgotado (na ordem direita, esquerda, baixo, cima, antes das rodadas de calor) sorteia uma chance de dar um passo: 1 em 8; 1 em 4 com o casco a partir de 3000; 1 em 2 a partir de 6000; sempre a partir de 9000. O passo transforma o isótopo sem dano (0 ou menos) numa célula de urânio reenriquecido nova; com dano, tira 2 do dano (pode ficar abaixo de 0, e então o próximo passo o reenriquece). Com passo ou sem passo, cada vizinho isótopo esgotado acrescenta uma rodada de calor ao pulso. Um isótopo recém-feito (dano 9999, receita do quase esgotado com pó de carvão) precisa, portanto, de 5001 passos (5000 para chegar a -1 e mais um para reenriquecer).

## Calor do casco

**Tique de reator**, a cada 20 tiques do jogo, nesta ordem (`ReactorRule.tick`):

1. Joga para fora o que não cabe (ver "Grade").
2. Se o casco tem calor, perde o **resfriamento de fora**; não fica abaixo de 0.
3. Se ainda sobra calor, aplica os **efeitos do calor**; se o reator explode, o tique para aqui.
4. Zera a saída e visita os lugares (ver "Pulsos e calor" e "Refrigeração e isótopos").

O reator aparece ligado com o casco a partir de 1000 de calor ou com saída acima de 0. A saída máxima que o reator declara à rede é 240 x 10 = 2400 EU por tique. Com a área em volta não carregada, o tique só zera a saída.

**Resfriamento de fora.** Contando os 27 blocos do cubo 3 x 3 x 3 centrado no reator (o próprio reator incluído): 1, mais 2 por câmara de reator, mais 1 por bloco de água, menos 3 por bloco de lava, mais um quarto (arredondado para zero) de (blocos de ar - 2 x blocos de fogo); nunca abaixo de 0.

**Calor máximo.** 10000, mais 1000 por coluna além de 3, mais 100 por placa de reator dentro do tamanho.

**Efeitos do calor**, só com o casco a partir de 4000, pela razão calor / calor máximo:

| Razão | Efeito |
|---|---|
| a partir de 1,0 | **explosão**: o reator some e explode com potência 10 + 3 por célula de urânio - 1 por placa (dentro do tamanho), no máximo 45 (o valor do modpack); nenhum outro efeito |
| a partir de 0,85 | com chance 4 x (razão - 0,7): um bloco sorteado a até 2 blocos vira fogo (se for ar ou um bloco qualquer) ou lava corrente (se for pedra, ferro, lava, terra ou argila); rocha-mãe fica |
| a partir de 0,7 | todo ser vivo a até 3 blocos sofre 1 de dano de radiação (tipo `good-old-times:radiation`, que a armadura não reduz) |
| a partir de 0,5 | um bloco sorteado a até 2 blocos, se for água, some |
| a partir de 0,4 | com chance 1,5 x (razão - 0,4): um bloco sorteado a até 2 blocos, se for madeira, folhas ou lã, vira fogo |

Cada efeito sorteia o seu próprio bloco, no cubo de raio 2 em volta do reator; o sorteio que cai no próprio reator não faz nada. A chance do fogo é sorteada antes da chance da queima. `ReactorHeat.effects` decide quais efeitos ocorrem; o bloco do reator escolhe os blocos e aplica.

**No mundo** (`ReactorBlockEntity`). Os efeitos se aplicam na ordem fogo, radiação, evaporação, queima. "A até 3 blocos" é a caixa do bloco do reator alargada 3 para cada lado. A 1.2.5 lia o material do bloco, que o jogo atual não tem mais; a escolha registrada aqui, na linha do raio laser:

| Material da 1.2.5 | Como se lê hoje |
|---|---|
| madeira | o instrumento de bloco de notas é o baixo (`BASS`), que o jogo dá aos blocos de madeira |
| folhas, lã | as tags `minecraft:leaves` e `minecraft:wool` |
| pedra | o instrumento é o bumbo (`BASEDRUM`), que o jogo dá aos blocos de pedra (minérios, tijolos, obsidiana, netherrack) |
| ferro | a cor de mapa de metal (bloco de ferro, porta de ferro, câmara de reator e as máquinas de metal do mod), mais os blocos de ouro e de diamante |
| lava | o bloco tem fluido de lava |
| terra | a tag `minecraft:dirt`, menos bloco de grama e micélio (grama na 1.2.5), mais terra arada |
| argila | o bloco de argila |
| água | o bloco de água (fonte ou corrente) |

**Fusão** (`ReactorBlockEntity.meltdownPower`). O bloco do reator sai do mundo (o que estava na grade cai como itens, como saía o conteúdo do bloco na 1.2.5) e a explosão do IndustrialCraft 2 acontece no mesmo tique, no canto do bloco (as coordenadas inteiras dele, como no original), com o dano de bomba nuclear (`good-old-times:nuke`) e chance 0,01 de cada bloco destruído soltar os seus itens. O tique de reator para aí.

A lava corrente com metadado 15 da 1.2.5 era lava caindo, sem fonte. Hoje é o bloco de lava com `level=15`, que o jogo lê como lava corrente caindo: sem fonte que a alimente, ela escorre e some. O fogo é o bloco de fogo comum, que se apaga sozinho onde não pode ficar.

## Peças como itens

As cinco peças que se gastam (célula de urânio, célula de refrigerante, placa, dissipador, célula de isótopo esgotado) empilham 1 e levam o desgaste como dano do item, até 10000. As células de urânio reenriquecido e quase esgotado empilham 64. Gelo e os três baldes são os itens do jogo. O item guarda dano a partir de 0: o -1 que um isótopo esgotado alcança no reenriquecimento fica 0, e as duas formas se comportam igual (o passo seguinte reenriquece). Código: `Ic2Reactor.partOf` diz que peça é uma pilha.

## Bloco do reator

- Bloco `nuclear_reactor`, sem face: dureza 3, como os geradores, cujo bloco ele dividia na 1.2.5; minerado, solta um gerador. Raro (nome amarelo). A chave inglesa o tira inteiro com chance 0,8 e não o gira.
- Guarda 54 lugares (coluna + 9 x linha). O acesso ao inventário por uma coluna além do tamanho atual vai para a última coluna em uso da mesma linha.
- A cada tique do jogo manda a saída do último tique de reator para a rede de EU (fonte em todas as faces, no máximo 2400 EU por tique). O que nenhum consumidor levou passa às câmaras, nesta ordem: em cima, embaixo, leste, oeste, sul, norte; cada câmara manda do seu próprio lugar.
- Faz um tique de reator a cada 20 tiques do jogo, numa fase sorteada por bloco (não salva). Só funciona com os blocos a até 2 de distância carregados; senão, só zera a saída. No tique: o que não é peça é jogado para fora; o reator produz enquanto não recebe sinal de redstone; o que sai da grade cai num ponto sorteado dentro do bloco e só pode ser apanhado depois de 10 tiques. O reator fica com o visual ligado conforme "Calor do casco".
- Salva o calor e a saída.
- Fumaça e chamas por cima do bloco, pelo calor do casco: um número sorteado de baforadas de fumaça abaixo de calor / 1000 (nada abaixo de 1000), e tantas chamas quanto esse número menos 3 a 6.
- Clique direito abre a tela; com uma câmara de reator na mão, a câmara é colocada.

## Câmara de reator

- Bloco `reactor_chamber`: dureza 2; minerada, solta um bloco de máquina. Rara. A chave inglesa a tira inteira com chance 0,8 e não a gira.
- Só pode ficar encostada em exatamente um reator (numa das seis faces). Quando deixa de ser assim (o reator saiu, ou um segundo reator foi posto ao lado), ela cai como o próprio item.
- O inventário dela é o do reator: funis chegam ao reator através dela. Usá-la abre a tela do reator. Mostra a fumaça e as chamas do reator, pelo calor dele.
- Procura o seu reator na ordem leste, oeste, cima, baixo, sul, norte.

## Tela

176 x 222. Em cima, o nome do reator centralizado; a grade de 6 linhas com as colunas do tamanho que o reator tinha quando a tela abriu, a partir de y = 18 e centrada (borda esquerda em 89 - 9 x tamanho); o rótulo do inventário e o inventário do jogador a partir de y = 140, barra rápida em y = 198. A tela não mostra calor nem saída. Um lugar da grade aceita só peças do reator, e só enquanto a sua coluna está dentro do tamanho atual.

## Receitas

Mesa de trabalho, como a 1.2.5 as registrava (o modpack liga o reator nuclear). Um ingrediente de metal é a tag `c:` do lingote (cobre, urânio); o pó de carvão, a tag `c:dusts/coal`. A célula de refrigerante vem da extratora (célula de água), não da mesa.

| Resultado | Forma | Ingredientes |
|---|---|---|
| reator nuclear | `AcA` / `CGC` / `AcA` | A liga avançada, c circuito avançado, C câmara de reator, G gerador |
| câmara de reator | `ACA` / `PMP` / `APA` | A liga avançada, C dissipador de calor, P placa de reator, M bloco de máquina |
| placa de reator | ` C ` / `CAC` / ` C ` | C lingote de cobre, A liga avançada |
| dissipador de calor | `ici` / `CPC` | i lingote de cobre, c circuito avançado, C célula de refrigerante, P placa de reator |
| célula de urânio | sem forma | célula vazia, lingote de urânio |
| 8 células de urânio quase esgotado | `CCC` / `CUC` / `CCC` | C célula vazia, U lingote de urânio |
| célula de urânio | sem forma | célula de urânio reenriquecido, pó de carvão |
| célula de isótopo esgotado com dano 9999 | sem forma | célula de urânio quase esgotado, pó de carvão |

A célula quase esgotada serve só para isso: no reator, aquece o casco sem dar energia; com pó de carvão, vira um isótopo esgotado quase todo gasto, que se reenriquece ao lado de células de urânio (ver "Refrigeração e isótopos") e volta, com pó de carvão, a ser célula de urânio.

## Sons

O reator toca pela saída do último tique de reator. Com saída acima de 0, o laço do reator e, por cima dele, um laço de contador Geiger pela faixa: abaixo de 40 EU por tique o fraco, de 40 a 79 o médio, a partir de 80 o forte. Com saída 0, silêncio. A troca de faixa troca o contador; não há som de ligar nem de desligar.

No código, o estado do bloco guarda a faixa em `output_level` (0 silêncio, 1 fraco, 2 médio, 3 forte), escrito pelo bloco do reator a cada tique de reator quando a faixa muda (também quando a área em volta não está carregada e a saída zera); o cliente toca os laços que `Ic2Sounds.blockLoop` responde para o estado. Os modelos não dependem da faixa.
