# EnderStorage: comportamento recriado

Fonte: **EnderStorage 1.1.1** (ChickenBones), do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/EnderStorage-Client_1.1.1/codechicken/enderstorage/`. Este documento descreve as regras com as nossas palavras; as texturas são as originais, reaproveitadas; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.enderstorage`. As regras puras `EnderFrequency` (frequência e cores), `EnderButtons` (geometria dos botões de corante) e `EnderLid` (tampa) são a fonte única dos números abaixo.

O baú se chama "Baú do Ender" (en: "Ender Chest"), decisão do dono.

## Frequência

Cada baú (e cada bolsa) tem três cores, uma por botão. As três formam a frequência:

`frequência = (c0 << 8) | (c1 << 4) | c2`, de 0 a 4095 (4096 combinações).

A cor do botão 0 ocupa os bits 8 a 11, a do botão 1 os bits 4 a 7 e a do botão 2 os bits 0 a 3. Pedir a cor de um botão que não existe dá 0 (branco), como no original.

Tabela de cores (o número é o da lã na 1.2.5, hoje `DyeColor.getId()`):

| Índice | Cor | Índice | Cor |
|---|---|---|---|
| 0 | branco (`white`) | 8 | cinza-claro (`light_gray`) |
| 1 | laranja (`orange`) | 9 | ciano (`cyan`) |
| 2 | magenta (`magenta`) | 10 | roxo (`purple`) |
| 3 | azul-claro (`light_blue`) | 11 | azul (`blue`) |
| 4 | amarelo (`yellow`) | 12 | marrom (`brown`) |
| 5 | lima (`lime`) | 13 | verde (`green`) |
| 6 | rosa (`pink`) | 14 | vermelho (`red`) |
| 7 | cinza (`gray`) | 15 | preto (`black`) |

O corante do jogo antigo tinha a numeração invertida em relação à lã: a cor de um corante é `15 − metadado do corante`. Hoje cada corante já tem a sua `DyeColor`, com o mesmo índice da lã.

## Inventário

- Cada frequência tem um único inventário de 27 espaços (3 linhas de 9) para o mundo inteiro: todas as dimensões e todos os jogadores veem o mesmo conteúdo em qualquer baú ou bolsa dessa frequência.
- Pilhas de até 64.
- Usável de qualquer distância: o inventário nunca fecha por o jogador se afastar do baú.
- O conteúdo é salvo com o mundo.
- Quebrar um baú nunca derruba o conteúdo: os itens ficam na frequência e reaparecem em qualquer outro baú da mesma cor.
- O número de jogadores com a tela de uma frequência aberta é contado por frequência, não por baú: ao abrir um baú (ou uma bolsa), as tampas de todos os baús com a mesma frequência se abrem.

## Baú

- Dureza 20 e resistência a explosão 100 em unidades da 1.2.5 (60 hoje); som de pedra.
- Precisa de picareta (qualquer uma) para cair como item.
- Cai o próprio baú, com a sua frequência; o conteúdo fica na frequência.
- Colocado de frente para o jogador. Orientações (o metadado da 1.2.5): 0 sul, 1 oeste, 2 norte, 3 leste.
- Não quebra enquanto a tampa não estiver totalmente fechada: com a tampa aberta, mesmo que pouco, ele resiste como rocha-mãe.
- Clique sem corante na mão (ou fora dos botões) abre a tela da frequência.
- A tela é a do baú comum de três linhas, sem título do baú; só o rótulo do inventário do jogador aparece.

## Botões de corante

Três caixinhas sobre a tampa. Com a tampa fechada e o baú virado para o sul, em coordenadas do bloco:

| Botão | x | y | z |
|---|---|---|---|
| 0 | 0,25–0,375 | 0,875–0,9375 | 0,375–0,625 |
| 1 | 0,4375–0,5625 | 0,875–0,9375 | 0,375–0,625 |
| 2 | 0,625–0,75 | 0,875–0,9375 | 0,375–0,625 |

- Visto de frente, o botão 0 é o da esquerda.
- Os botões acompanham a tampa: giram com ela em volta da dobradiça (o ponto `0, 0,5625, 0,0625` no eixo x, pelo ângulo desenhado da tampa) e depois em volta do eixo vertical do centro do bloco, um quarto de volta por orientação.
- A caixa de acerto de um botão vai do seu vértice de menor `x+y+z` ao de maior `x+y+z`, como no original.
- O clique só conta como clique num botão quando o bloco foi atingido pela face de cima; entre vários botões cruzados pela mira vale o mais próximo do olho.
- Corante de outra cor num botão: o botão passa a essa cor, a frequência do baú muda e um corante é gasto.
- Corante da mesma cor: nada acontece, nem a tela abre.

## Tampa

A cada tique, com `u` = jogadores com a frequência aberta e `a` = ângulo da tampa (0 fechada, 1 aberta):

1. Se `u > 0` e `a` é exatamente 0, toca o som de abrir baú.
2. Se (`u = 0` e `a > 0`) ou (`u > 0` e `a < 1`), o ângulo anda 0,1 (sobe com jogadores, desce sem), fica no máximo em 1; se caiu de 0,5 ou mais para menos de 0,5, toca o som de fechar baú; e fica no mínimo em 0.

- Abrir leva 10 tiques de 0 a 1, com um só som de abrir, no primeiro. Fechar leva 10 tiques, com um só som de fechar, no quinto.
- Os sons têm volume 0,5 e tom sorteado entre 0,9 e 1,0.
- O servidor manda a contagem de jogadores aos clientes quando ela muda ou a cada 20 tiques.
- Ângulo desenhado: `(1 − (1 − a)³) × −π/2` radianos (o original usa 3,141593 como π), interpolado entre o tique anterior e o atual.
- Um baú recém-criado começa com a tampa fechada (ângulo 0) e nenhum jogador.

## Bolsa

- Item que não empilha (pilha de 1), com uma frequência como o baú.
- Usada num Baú do Ender, copia a frequência dele.
- Usada em qualquer outro lugar, abre a tela da sua frequência, a mesma do baú, de qualquer lugar.
- Desenho: bolsa fechada, ou aberta quando alguém está com a frequência aberta, mais três pontos com as três cores.

## Receitas

Legenda: b vara de blaze, W lã (de uma cor), O obsidiana, C baú comum, p pérola do ender, P pó de blaze, l couro.

| Resultado | Linhas | Quantas |
|---|---|---|
| Baú do Ender | bWb / OCO / bpb | 16, uma por cor de lã |
| Bolsa | PlP / lpl / PWP | 16, uma por cor de lã |

O baú ou a bolsa sai com as três cores iguais à da lã usada.

Recolorir: um Baú do Ender na coluna do meio (linha de cima ou do meio) e três corantes na linha logo abaixo dele dão um baú com as três cores dos corantes, da esquerda para a direita. As outras casas da grade não são conferidas e também são gastas.

## Automação

O baú é, para funis e canos, o inventário da sua frequência: o que entra por um baú sai por qualquer outro da mesma cor.

## Desenho

- Modelo de baú com tampa que abre pelo ângulo da tampa, virado pela orientação.
- Os três botões coloridos sobre a tampa, cada um com a sua cor, acompanhando a tampa.
- Uma pérola girando e subindo e descendo dentro do baú, mais alta quanto mais aberta a tampa.
- Uma superfície de portal do End dentro do baú, à altura 0,626 do bloco, entre 0,188 e 0,812 em x e z.

## Diferenças

- **Sem título do baú**, como no original (a tela original recebia um nome que nunca chegava a ser desenhado).
- **Um único arquivo salvo para todas as frequências.** O original gravava um arquivo por frequência usada numa pasta do mundo; aqui as 4096 ficam juntas nos dados salvos do mundo. O jogador não percebe diferença.
- **O contorno de seleção é o bloco inteiro.** O original encolhia o contorno para o botão sob a mira; aqui o contorno não muda.
