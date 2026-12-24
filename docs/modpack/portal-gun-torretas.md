# Portal Gun: torretas

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (a torreta, o item dela e a bala), com as opções do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Descrição com as nossas palavras; nada do código original foi copiado. Os nomes e o visual são nossos; os sons são os arquivos originais. Visão geral da arma em `portal-gun.md`.

Código, sem classes do jogo, em `com.goodoldtimes.portalgun.rule`: `TurretRule` (alvo, visão, giro, colocação), `TurretCycle` (estados, tempos, vozes, canção) e `BulletRule` (a bala).

Três torretas: a **de guarda**, que atira; a **cantora**, que nunca atira e canta em grupo; e a **com defeito**, que imita a de guarda sem nunca atirar.

## Alvo

Regra em `TurretRule`. Caixa de 0,5 x 1,4, olho a 0,98 dos pés.

### Quem é alvo

- Opção do modpack no modo 2: **nunca** um jogador nem um animal domado; toda outra criatura viva é alvo, inclusive animais e aldeões. Os outros modos (atacar todos, ou poupar também animais, aldeões ou monstros) ficam desligados no modpack e não foram escritos.
- Outra torreta, o pedestal e o rádio não são alvos.
- A torreta procura a cada 10 tiques do relógio do mundo e fica com a criatura mais próxima que esteja a menos de 20 blocos (dos pés dela aos da criatura), dentro do cone e com a linha de visão livre.

### Visão

- **Cone.** 54 graus para cada lado, medidos como um ângulo no espaço entre a direção para onde ela olha e a linha do olho dela ao olho do alvo. A direção usa o ângulo do **corpo**, não o da cabeça, mas a inclinação é a da cabeça. Um alvo bem em frente no mapa e 60 graus acima fica fora; com a cabeça já inclinada 20 graus para cima, entra.
- **Linha de visão.** Do olho ao olho. Para a visão qualquer bloco com contorno no caminho, inclusive os que não têm colisão (mato, flores) e as fontes de água e de lava; a água corrente não. Barras de ferro não param; vidro e painéis de vidro param (opção do modpack desligada).
- **Companhia.** Também a cada 10 tiques, ela nota se há um alvo possível a menos de 5 blocos, em qualquer direção (sem cone), com a linha de visão comum do jogo. Como a regra de alvo vale aqui, um jogador não conta como companhia.

### Visão por portais

Ligada no modpack. Regra em `TurretRule.seenThrough`. Vale só para um par de portais **de parede** ligados:

- o centro da célula do portal está a no máximo 20 blocos dela, a menos de 48,6 graus (0,27 pi) da sua direção, e com a linha de visão livre;
- os candidatos são as criaturas que ela atacaria, na caixa da célula do outro portal crescida, para todos os lados, do alcance que sobra (20 menos a distância até o portal). Outra torreta não conta; aqui o original não exclui o pedestal nem o rádio;
- a criatura precisa estar no que se vê pela abertura: na horizontal, entre as duas retas que saem da torreta e passam a 0,4 de cada lado do centro do portal, continuadas do outro lado a partir dos mesmos pontos do portal de saída; na vertical, entre as duas retas que passam pela base da célula e pelo ponto dois blocos acima dela, continuadas do mesmo modo. Basta a caixa da criatura tocar a faixa vertical; na horizontal vale a posição dela;
- e a linha do centro do portal de saída ao olho da criatura precisa estar livre;
- a distância é a soma das duas partes. Em cada portal vale a criatura vista mais próxima; com mais de um portal servindo, fica a do último que mostra alguma, mesmo que a de um portal anterior esteja mais perto. A escolha só vence a criatura vista diretamente se a distância da última criatura vista por um portal (que pode não ser a escolhida) for menor que a da vista diretamente. É a regra do original (dono, 2026-12-23), com uma diferença que não dá para evitar: a ordem dos portais é a dos chunks em volta da torreta, e no original era a ordem em que entraram na sua lista;
- só contam portais e criaturas em chunks carregados; a procura é a mesma de cada 10 tiques;
- escolhida uma criatura pelo portal, a cabeça aponta para o portal (o centro dele, um bloco acima da base da célula), e as balas atravessam.

`tools/oracle/run.sh portalgun-turret <pasta vazia> --reference <.reference/ftb-retro>` executa a procura do original ao lado de `TurretRule` em três milhões de cenas sorteadas de portais e criaturas. Com `--faults`, planta cinco regras erradas e exige que todas sejam pegas.

### Giro

- A cabeça gira até 10 graus por tique na horizontal e na vertical, pelo lado mais curto.
- Ela mira o meio da caixa do alvo, 1 grau acima e 0,1 grau à esquerda.
- No começo de cada tique ela é trazida de volta a 40 graus do corpo, no máximo, **e só depois gira**. Por isso um alvo mais de lado que isso (o cone vai a 54) ainda é acompanhado: a cabeça termina o tique, e atira, até 50 graus fora do corpo.
- O corpo nunca gira sozinho.

### Colocação

- A torreta fica virada para onde o jogador olha, arredondado para o múltiplo de 45 graus mais próximo. Uma cantora fica virada ao contrário, de frente para o jogador.
- O item da torreta de guarda coloca uma cantora 1 vez em 11. O item da cantora coloca sempre uma cantora, e o da torreta com defeito, sempre uma com defeito.

## Ciclo

Regra em `TurretCycle.step`, um tique de cada vez. A abertura vai de 0 (fechada) a 10 (aberta), um passo por tique. Nada do estado é salvo, nem no original: depois de recarregar, a torreta começa fechada.

A cada tique só uma destas coisas acontece, nesta ordem de preferência: afogar-se, quicar, queimar, ou o ciclo normal.

### Guarda

1. **Alvo à vista.** Abre, um passo por tique, com o som de abrir e a voz de abertura no primeiro. Aberta de todo, vira a cabeça para o alvo e atira um par de balas a cada 2 tiques, alternando os canos de cima e os de baixo. O primeiro par sai 10 tiques depois de ver o alvo.
2. **Alvo perdido.** Diz a voz de busca e procura por 120 tiques: 19 parada e depois cinco olhares de 20 tiques, a partir do corpo:

| Olhar | Lado (graus) | Inclinação |
|---|---|---|
| 1 | -15 | 10 para baixo |
| 2 | +20 | 15 para cima |
| 3 | +15 | 10 para baixo |
| 4 | -20 | 20 para cima |
| 5 | 0 | 0 |

   Se ainda não tinha terminado de abrir, continua abrindo enquanto procura. Se o alvo volta com ela aberta, diz a voz de reencontro e atira no mesmo tique. Se ela acabou de atirar sem alvo (quicando) e o alvo volta antes de mais um tique de busca, não diz nada.
3. **Fim da busca.** Fecha, com o som de fechar e a voz de recolher no primeiro passo, e a cabeça volta à linha do corpo. Fechada, fica ociosa; ociosa e com companhia por perto, fala 1 vez em 600 tiques.

- **Segurada** por um jogador: esquece o alvo, abre (som de abrir e voz de quem foi pega) e procura sem parar: no lugar do quinto olhar, recomeça do primeiro. Não atira. Solta, fecha.
- **Atingida pela bala de outra torreta:** fala uma vez e conta 60 tiques; outras balas nesse tempo não fazem nada.
- **Lançada por uma plataforma de salto:** fala uma vez.
- **Quicando e solta, ou sem vida:** abre um passo por tique (som de abrir, sem voz) e, passada a abertura 4, atira para onde a cabeça estiver, no ritmo de sempre, sem alvo. Só a de guarda faz isso, e não enquanto se afoga.

### Com defeito

Os mesmos movimentos e tempos, com as suas próprias vozes, e nunca uma bala: aberta e com um alvo, faz a voz de disparo em seco 1 vez em 61 tiques. Não fala quando é atingida por outra torreta nem quando é lançada.

### Cantora

Nunca abre por causa de um alvo. Enquanto não canta, fala 1 vez em 600 tiques se houver um alvo possível a menos de 20 blocos (nela a companhia é medida a 20, não a 5).

## Canção

- A cada 10 tiques do relógio do mundo, uma cantora conta as outras torretas vivas, de qualquer tipo, que vê a menos de 5 blocos, sem cone. Com **exatamente 3**, ela está pronta. Só cantoras fazem essa conta, então só elas ficam prontas.
- Na mesma hora, ela canta se houver um jogador a menos de 75 blocos (não precisa ser visto, pela opção do modpack) e se, das torretas que vê a menos de 5 blocos, exatamente 3 estiverem prontas. A própria prontidão não é perguntada.
- Depois de 40 tiques assim, a canção começa. A conta recomeça depois do tique 2400, e os 40 tiques de espera contam de novo: entre dois começos passam 2401 tiques.
- O original toca a canção como um disco, com ganho de 0,5 e alcance de 64 blocos. Aqui ela toca como a jukebox do jogo de hoje (volume 4, os mesmos 64 blocos); o ganho de 0,5 não tem equivalente, como nos discos. Quem está a menos de 75 blocos lê a linha de música tocando.
- Enquanto canta, os braços mudam de abertura (0 a 10) ao acaso, 1 vez em 15 tiques, em silêncio; perto do tique 1990 fecham e esperam o recomeço.
- Se a condição deixa de valer, a canção para, os braços fecham e a conta volta a zero.

## Fim

- **Derrubada.** No chão, com as velocidades em x e z somando mais de 0,15, ela cai, a não ser que esteja sendo segurada ou quicando. E quem encosta numa torreta é derrubado por ela: a caixa cresce 0,05 para os lados mais a velocidade dela, e toda outra torreta dentro disso cai, menos a que alguém segura.
- **Dano.** Vida 1, então qualquer dano a mata. No primeiro, diz a voz de desligada e deixa o item do seu tipo (opção do modpack ligada), de 0,15 a 0,85 dos pés em cada eixo, que só pode ser pego depois de 10 tiques. Uma queda de mais de 1,05 bloco conta, menos para a que quica. O empurrão de um golpe não a move.
- **Fogo.** Um dano de fogo a faz queimar, e queimando ela não recebe dano nenhum. Fala no tique 5 e, passados 30 tiques, explode com força 1 e some sem deixar item. Apagado o fogo antes, o pavio volta ao começo.
- **Água.** Com menos de 40 de ar, ela começa a se afogar, e isso não tem volta, mesmo fora da água: fala na hora e some 40 tiques depois, sem item.
- **Campo de desintegração.** No original ele também põe a torreta nesse mesmo fim, mas só nos modos 3, 4 e 5 do campo. O modpack usa o modo 1, então o campo não faz nada com ela, e a regra não tem entrada para isso.

### Quicando

Corante ciano num clique faz a torreta quicar, de 4 a 9 vezes; depois ela cai. Não é salvo: recarregada, ela volta a ser comum. Enquanto quica:

- o fogo se apaga a cada tique;
- se ninguém a segura, o corpo gira a uma velocidade que muda a cada batida: de 0 a 22 graus por tique, para qualquer lado; a cabeça gira junto a um quinto disso, e a inclinação a um vigésimo;
- encostada em algo, ganha uma velocidade ao acaso: até 1,5 na vertical, para cima ou para baixo, e até 1 na horizontal, numa direção ao acaso (o original usa o ângulo em graus como se fosse em radianos);
- ao desencostar conta uma batida, com o som do cubo que quica a 0,2, e fala 1 vez em 4;
- a água acaba com isso e sorteia uma nova contagem para a próxima vez.

## Desenho

O visual é nosso: corpo branco em forma de ovo sobre três pernas finas, um olho redondo e um painel de cada lado com dois canos curtos; a de guarda tem o olho vermelho, a cantora azul-claro, a com defeito é só uma armação escura com o olho amarelo. O que segue é o comportamento do desenho do original.

- O modelo é desenhado 1,15 vez o seu tamanho. Sem nome flutuante, sombra pequena; morrendo, tomba como qualquer criatura.
- Corpo, olho e pernas ficam no giro do corpo, suavizado entre tiques. Os painéis, com os canos, giram com a cabeça, de lado e para cima ou para baixo, e deslizam para fora com a abertura, de 0 (fechados, dentro do corpo) a 10, suavizados entre tiques. Abertos, os canos ficam onde a bala nasce (ver Disparo). O giro da cabeça não é limitado no desenho: um tique pode terminar uns 50 graus fora do corpo.
- Quicando, corpo, pernas e painéis ficam tingidos de ciano (0x2992D3 a 0,96); o olho não.
- **Mira laser.** Uma torreta de guarda ou com defeito, viva, que não quica e que ninguém segura, mostra uma linha vermelha fina e semitransparente (150 de 255). Ela sai 0,37 bloco à frente do olho, no giro do corpo, e segue o olhar da cabeça até 20 blocos ou até o primeiro bloco ou entidade (caixa crescida 0,3). A da torreta com defeito pisca: apagada 1 tique em 11. A cantora não tem mira.
- **Bala.** Como no original: dois planos cruzados ao longo do movimento, cada um visível dos dois lados, de 0,9 por 0,225 bloco, 0,225 à frente da bala e o resto atrás, girados 45 graus em torno da linha, e um quadradinho fechando a cauda; sem sombra de luz. O desenho (um risco amarelo-claro) é nosso.

## Vozes

Todas a 0,4, no nome do evento de som depois de `portalgun.`; cada evento sorteia um dos seus arquivos. Tabela em `TurretCycle.voice`:

| Momento | Guarda | Cantora | Com defeito |
|---|---|---|---|
| Alvo de volta durante a busca | `turret_voice_active` | — | `faulty_voice_found` |
| Alvo perdido | `turret_voice_search` | — | `faulty_voice_lost` |
| Começa a fechar | `turret_voice_retire` | — | `faulty_voice_retire` |
| Começa a abrir para um alvo | `turret_voice_deploy` | — | `faulty_voice_deploy` |
| Pega por um jogador | `turret_voice_pickup` | — | `faulty_voice_pickup` |
| Ociosa com companhia | `turret_voice_autosearch` | — | `faulty_voice_around` |
| Atingida por outra torreta | `turret_voice_shotat` | — | — |
| Lançada por uma plataforma | `turret_voice_launched` | — | — |
| Quicou (1 vez em 4) | `turret_voice_launched` | `turret_voice_launched` | `turret_voice_launched` |
| Queimando | `turret_voice_onfire` | `turret_voice_onfire` | — |
| Afogando-se | `turret_voice_drowning` | `turret_voice_drowning` | — |
| Primeiro dano, ou queda | `turret_voice_disabled` | `singing_voice_death` | — |
| Recém-colocada ou carregada | — | `singing_voice_intro` | `faulty_voice_intro` |
| Conversa sozinha | — | `singing_voice_chatter` | — |
| Disparo em seco | — | — | `faulty_voice_dryfire` |

## Bala

Regra em `BulletRule`. Caixa de 1/16 x 1/32. Nunca é salva.

### Disparo

- A torreta tem quatro canos, a 0,23 de cada lado do meio do **corpo** e 0,06 acima ou abaixo da altura do olho. Vistos por ela: 1 em cima à esquerda, 2 embaixo à esquerda, 3 em cima à direita, 4 embaixo à direita. Cada disparo usa dois: 1 e 3, depois 2 e 4, e assim por diante. Som do disparo a 0,4, com o tom um pouco variado.
- A bala nasce 0,75 à frente do cano, na direção da **cabeça**, e voa a 3,999 blocos por tique nessa direção, com um desvio ao acaso em cada eixo (uma distribuição normal vezes 0,0075 vezes 2,8). Sem gravidade.
- No primeiro tique ela avança 1/16 da velocidade antes de tudo. Se isso a põe dentro de um bloco de vidro, some sem som.
- Dura até os 7 tiques de idade (o alcance de 20 mais 5, a 4 por tique). No tique em que some por idade, o original ainda confere o caminho dele e pode acertar algo uma última vez.

### O que ela encontra

A cada tique, o caminho é traçado primeiro contra os blocos e depois contra as entidades até ali (caixas crescidas 0,3). A entidade mais próxima ganha do bloco. Itens, flechas e a torreta que atirou não contam, e só contam as entidades que no original recebem um clique ou um golpe: criaturas, barcos, carrinhos, dinamite acesa, blocos caindo, pinturas, cristais do End, bolas de fogo grandes e os aparelhos do mod (a esfera de energia inclusive); orbes de experiência e objetos arremessados não.

| Entidade | O que acontece |
|---|---|
| Criatura viva | 1 vez em 5: 2 de dano, com a torreta como atacante, e o som de acerto a 0,05. Nas outras, nada. A bala acaba |
| Jogador | O mesmo; quando não fere, ele ouve a bala passar 1 vez em 4 (0,1). A bala acaba |
| Outra torreta | Nunca se fere: começa a contagem de fogo amigo dela (60 tiques), se não estiver correndo. A bala acaba |
| Cubo, rádio | Ricochete a 0,05, com tom 1,3. A bala acaba |
| Pedestal, barco, carrinho, bloco agarrado | Segue voando, e um bloco encontrado no mesmo tique não conta |

| Bloco | O que acontece |
|---|---|
| Barras de ferro | A bala é posta um décimo da velocidade depois do ponto atingido e ainda anda o tique inteiro |
| Vidro, painéis de vidro, pedra luminosa | Som de vidro do jogo a 0,1. A bala acaba |
| Campo de desintegração | Sem som. A bala acaba |
| Qualquer outro com contorno, inclusive mato e flores | Ricochete a 0,05. A bala acaba |

Todo bloco que acaba com a bala solta a partícula de quebra dele no ponto atingido. A água (com uma bolha) e a lava também acabam com ela, sem som, quando ela está abaixo da superfície; barras de ferro com água ela atravessa como as secas. Ela atravessa portais em silêncio.
