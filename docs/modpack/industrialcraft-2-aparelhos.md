# IndustrialCraft 2: aparelhos

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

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
2. Sem lembrado: lembra este teletransportador. Mensagem: "Frequency Transmitter linked to Teleporter."
3. O lembrado é este mesmo: "Can't link Teleporter to itself."
4. Este teletransportador já aponta para o lembrado: "Teleportation link unchanged."
5. Senão: este passa a apontar para o lembrado e, se o lembrado não tinha alvo, ele passa a apontar de volta para este. Mensagem: "Teleportation link established." O transmissor continua lembrando o mesmo teletransportador.

Usado no ar com um lembrado: esquece. Mensagem: "Frequency Transmitter unlinked". Sem lembrado, no ar, nada acontece. Um clique num bloco que não é teletransportador e que não faz nada com o clique conta como uso no ar e também esquece, como na 1.2.5, em que o clique seguia para o uso do próprio item.

Receita: cabo de cobre isolado em cima de dois circuitos eletrônicos, numa coluna.
