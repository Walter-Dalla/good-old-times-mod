# IndustrialCraft 2: aparelhos

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: as regras puras ficam no pacote `com.goodoldtimes.ic2.device` (sem classe do jogo, testadas sem abrir o jogo); o lado do mundo (blocos, entidades de bloco, itens) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo).

## Teletransportador

Bloco da família das máquinas: metal, dureza 2, aparece **ativo** enquanto está carregado para saltar. Não tem tela, não recebe energia pela rede e não gira com a chave inglesa (a chave o retira inteiro com a chance das máquinas, 100 %). Quebrado sem a chave, solta uma **carcaça avançada de máquina**, não o teletransportador.

### Alvo

Cada teletransportador guarda um **alvo**: marcado ou não, e as coordenadas x, y, z de outro teletransportador. O alvo é salvo com o bloco. A 1.95b não guarda dimensão: o alvo é sempre na mesma dimensão do teletransportador. O alvo é dado pelo transmissor de frequência (abaixo).

### Um tick (servidor)

1. Sem sinal de redstone chegando ao bloco, ou sem alvo: o bloco fica **inativo** e o tick acaba.
2. O chunk do alvo é carregado (como o original fazia) e o bloco no alvo tem de ser um teletransportador. Se não for, o alvo é **esquecido**, o bloco fica inativo e o tick acaba.
3. O bloco fica **ativo**.
4. Procura o ser vivo mais próximo na caixa que vai de (x − 1, y, z − 1) a (x + 2, y + 3, z + 2), sendo x, y, z o canto do teletransportador: a caixa cobre o bloco de cima e os vizinhos dele, até três de altura. "Mais próximo" é pela distância até o ponto (x, y + 1, z). Sem ninguém, o tick acaba.
5. Calcula o **custo** do salto (abaixo). Se a energia somada dos blocos de armazenamento encostados for menor que o custo, nada acontece.
6. Senão, tira o custo desses blocos (abaixo) e leva o ser para cima do alvo, no centro do bloco, mantendo para onde ele olha.

Altura de chegada: os pés do jogador ficam rentes ao topo do teletransportador de destino (y + 1); qualquer outro ser chega meio bloco acima (y + 1,5) e cai. No original as duas alturas saíam da mesma conta (y + 1,5 mais a altura de montaria do ser), porque a posição do jogador era a dos olhos e a dos outros seres a dos pés; hoje toda posição é a dos pés, e o resultado é o mesmo.

Jogador que salta **1000 blocos ou mais** ganha a conquista "teleport_far_away".

### Peso

O peso depende da categoria do ser. Decisão do dono: a regra vale para todo ser vivo de hoje.

| Ser | Peso |
|---|---|
| Animal | 100 |
| Jogador | 1000 + inventário + armadura |
| Qualquer outro ser vivo | 500 |

Inventário do jogador (o modpack liga `enableTeleporterInventory=true`): cada pilha soma 100 × quantidade ÷ tamanho máximo da pilha, com divisão inteira por pilha; cada peça de armadura vestida soma 100. Uma pilha cheia soma 100; meia pilha de 64 (32) soma 50; 10 de 64 somam 15. O inventário de hoje tem a mão secundária, que a 1.2.5 não tinha: o que estiver nela conta como uma pilha a mais do inventário.

Exemplos: jogador sem nada pesa 1000; com 36 pilhas cheias e 4 peças de armadura pesa 5000.

### Custo

custo = parte inteira de (peso × (distância + 10)^0,7 × 5), com a distância em linha reta entre os dois teletransportadores (blocos, não o ser).

Exemplos: jogador sem nada a 100 blocos, 134259 EU; o jogador de 5000 a 100 blocos, 671297 EU.

### De onde sai a energia

Só dos blocos de armazenamento de EU (BatBox, MFE, MFSU) encostados numa das seis faces do teletransportador, em qualquer orientação. A energia disponível é a soma do que eles guardam.

O custo sai por rodadas, entre os blocos que têm energia, na ordem oeste, leste, baixo, cima, norte, sul:

1. A cota da rodada é o que falta dividido pelo número de blocos que ainda participam, arredondado para cima.
2. Cada bloco, na ordem, dá a cota (ou o que falta, se for menos). Um bloco que tem a cota ou menos dá tudo o que tem e sai das rodadas seguintes.
3. Repete enquanto faltar energia.

Exemplo: 1000 EU de dois blocos com 100 e 5000. Primeira rodada, cota 500: o primeiro dá os seus 100 e sai; o segundo dá 500. Segunda rodada, cota 400: o segundo dá 400. Saem 100 e 900.

### Som e partículas

Enquanto está ativo, o bloco toca o som de carga em laço e solta pó azul acima dele. A cada salto, o som de uso toca no teletransportador e no destino, e uma nuvem de pó azul aparece nos dois.

### Receita

Na bancada: pó de glowstone, transmissor de frequência, pó de glowstone na primeira linha; cabo de cobre isolado, carcaça avançada de máquina, cabo de cobre isolado na segunda; pó de glowstone, diamante, pó de glowstone na terceira. A 1.95b aceita também o diamante industrial no lugar do diamante; esse item não existe no mod, então essa variante não é escrita.

## Transmissor de frequência

Item que não empilha (pilha de 1). Guarda o **teletransportador lembrado** (uma posição de bloco, ou nenhuma), salvo com a pilha.

Usado num teletransportador (antes do uso do próprio bloco):

1. Se o lembrado não existe mais como teletransportador (o chunk dele é carregado para conferir), é esquecido.
2. Sem lembrado: lembra este teletransportador. Mensagem: "The transmitter now points at this teleporter."
3. O lembrado é este mesmo: "A teleporter cannot be its own target."
4. Este teletransportador já aponta para o lembrado: "Teleportation link unchanged."
5. Senão: este passa a apontar para o lembrado e, se o lembrado não tinha alvo, ele passa a apontar de volta para este. Mensagem: "Teleportation link established." O transmissor continua lembrando o mesmo teletransportador.

Usado no ar com um lembrado: esquece. Mensagem: "Frequency Transmitter unlinked". Sem lembrado, no ar, nada acontece. Um clique num bloco que não é teletransportador e que não faz nada com o clique conta como uso no ar e também esquece, como na 1.2.5, em que o clique seguia para o uso do próprio item.

Receita: cabo de cobre isolado em cima de dois circuitos eletrônicos, numa coluna.

## Bobina de Tesla

Bloco da família das máquinas: metal, dureza 2, sem tela, não gira (a chave inglesa o retira inteiro, 100 %). Quebrado sem a chave, solta uma **carcaça de máquina**, não a bobina. Recebe energia da rede por qualquer face: guarda até **10000 EU** e aceita pacotes de até **128 EU**; um pacote maior a faz explodir como as máquinas. A energia é salva com o bloco.

### Um tick (servidor)

Com sinal de redstone chegando ao bloco e energia de **400 EU** ou mais:

1. O dano do tick é a energia dividida por 400 (divisão inteira): 25 com a bobina cheia, 1 com 799 EU.
2. A energia perde 1 EU.
3. Num desses ticks a cada **32** (o primeiro deles e então de 32 em 32, contando só os ticks em que as duas condições valem), a bobina **dá o choque**: todo ser vivo cuja caixa toca a caixa que vai de 4 blocos antes a 5 depois do canto do bloco, nos três eixos (a bobina e 4 blocos em volta), leva esse dano, do tipo eletricidade. Suportes de armadura não contam como seres vivos aqui: não existiam na 1.2.5, em que o choque pegava monstros, animais e jogadores. Sobre cada atingido sobe pó vermelho, uma partícula por ponto de dano.
4. Se pelo menos um ser foi atingido, a energia vai a **0**.

Sem sinal ou com menos de 400 EU, nada acontece e a contagem dos 32 fica parada. A contagem não é salva com o bloco.

Exemplo: bobina cheia e um porco ao lado, com sinal: o porco leva 25 de dano no primeiro tick e a bobina fica vazia. Sem ninguém por perto, ela perde 1 EU por tick e o próximo choque, no 33.º tick, daria 24.

### Receita

Na bancada: três redstone na primeira linha; redstone, transformador MV, redstone na segunda; lingote de ferro refinado, circuito eletrônico, lingote de ferro refinado na terceira.

## Magnetizador

Bloco da família das máquinas: metal, dureza 2, sem tela, não gira (a chave o retira inteiro, 100 %). Quebrado, solta ele mesmo. Recebe energia por qualquer face: guarda até **100 EU** e aceita pacotes de até **32 EU**; um pacote maior o faz explodir. A energia é salva com o bloco.

Carrega as **colunas de grade de ferro** logo abaixo e logo acima dele, que dão impulso a quem sobe nelas (ver `industrialcraft-2-construcao.md`). A carga de uma grade vai de 0 a 15.

### Uma passada

O magnetizador faz uma passada por tick enquanto a passada anterior mudou alguma grade. Depois de uma passada que não mudou nada, ele espera **10 ticks** antes da próxima.

Na passada, enquanto tiver energia:

1. Desce pela coluna: as grades de ferro seguidas logo abaixo dele, até 20 blocos, parando na primeira posição que não é grade ou no fundo do mundo.
2. Depois sobe do mesmo jeito: as grades seguidas logo acima, até 20 blocos, parando na primeira que não é grade ou no topo do mundo.
3. Cada grade com carga abaixo de 15 sobe para **15**, e a energia paga a diferença.

A 1.95b tem uma linha estranha que é reproduzida assim: se a diferença é maior que a energia que sobrou, a energia primeiro é **elevada** até a diferença e então paga. A grade sempre fica cheia e a energia termina em 0; a passada para aí, porque acabou a energia.

Exemplo: com 100 EU, grades de carga 0, 10 e 15 abaixo e uma de carga 3 acima: as quatro ficam em 15 e sobram 68 EU. Com 5 EU e duas grades vazias abaixo: a primeira fica em 15, a segunda continua em 0 e a energia vai a 0.

### Receita

Na bancada: redstone, grade de ferro, redstone em cada linha de fora; redstone, carcaça de máquina, redstone na do meio.

## Luminador

Lâmpada chata presa a uma face de outro bloco, em qualquer das seis direções. Vidro: dureza 0,3, som de vidro. Quebrado, **não solta nada** (nem com toque de seda). A 1.2.5 tinha dois blocos, o apagado e o aceso; aqui é um bloco só, que tem o estado **aceso**. Aceso, dá luz **15**.

### Onde fica

É colocado na face clicada de um bloco de apoio, olhando para fora dela. O apoio serve se for um bloco sólido e opaco ou um dos **apoios especiais**: cerca, grade de ferro, cabo, vidro reforçado ou vidro comum. Se o apoio deixar de servir (quebrado, trocado), o luminador some sem soltar nada.

### Forma

A forma (a mesma para o contorno, a colisão e o modelo) depende da face e do apoio, em dezesseis avos de bloco:

| Preso em | Apoio especial | Outro apoio |
|---|---|---|
| Chão | placa inteira de 1 de altura | a mesma placa |
| Teto | placa inteira de 1 de altura, encostada no teto | lâmpada de 8 × 3 × 8 no centro do teto |
| Parede | placa inteira de 1 de espessura, encostada na parede | lâmpada de 4 de largura, 10 de altura e 2 de espessura, centrada na parede |

No inventário, a 1.2.5 desenhava o item como uma coluna fina de 4 × 16 × 4 no centro.

### Energia

- Só recebe energia de um **cabo**, e só do cabo que está **atrás** dele (na posição do apoio). Um cabo encostado em outra face não lhe entrega nada. Na 1.2.5 esse cabo também só desenhava a ligação na face de trás; aqui o cabo ainda desenha a ligação com o luminador em qualquer face encostada, porque o desenho do cabo não pergunta a face (pendente na regra do cabo).
- Guarda até **10000 EU** e pede energia enquanto tem menos que isso; um pacote pode passar do limite em até **32 EU** (fica com até 10032).
- Um pacote acima de **32 EU** o faz **estourar**: o bloco some sem soltar nada e há uma explosão pequena (força 0,5) no centro dele, em que cada bloco destruído solta o seu item com chance de 85 %.
- Com energia ele fica **aceso**. A cada 4 ticks perde 1 EU, começando no primeiro tick depois de acender; quando chega a 0 apaga. Com 2 EU ele apaga no 5.º tick; cheio, dura 39997 ticks (pouco mais de 33 minutos).
- Clicado com um item elétrico na mão, tira do item o que falta para chegar a 10000 EU (nível 2, sem o limite de transferência) e acende. A energia é salva com o bloco; a contagem dos 4 ticks não.

### Monstros

Um monstro que encosta num luminador aceso pega fogo: 20 segundos se for esqueleto ou zumbi, 10 segundos qualquer outro. Hoje "esqueleto" inclui as variantes de esqueleto e "zumbi" as de zumbi (zumbi-aldeão, husk, afogado, piglin zumbificado, este último também zumbi na 1.2.5).

### Receita

Na bancada, rende 8: lingote de ferro refinado, cabo de cobre isolado, lingote de ferro refinado na primeira linha; vidro, cabo de estanho, vidro na segunda; três vidros na terceira.
