# Portal Gun: esfera de energia e feixe térmico

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (a esfera, o lançador e receptor, o feixe), com as opções do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Descrição com as nossas palavras; nada do código original foi copiado. Os nomes e o visual são nossos; os sons são os arquivos originais. Visão geral da arma em `portal-gun.md`.

Código, sem classes do jogo, em `com.goodoldtimes.portalgun.rule`: `PelletRule` (a esfera, o lançador e o receptor) e `BeamRule` (o feixe).

## Aparelhos de face

No original, o lançador, o receptor de esferas, o emissor, o receptor e o sensor de feixe são variações de um bloco só, e por isso dividem estas regras (`FaceDeviceBlock`):

- São postos só na face de um bloco opaco inteiro e olham para longe dele. Quando esse bloco some, o aparelho cai. O item não empilha.
- Larga sempre um item, e um só, seja como for tirado: quebrado na sobrevivência ou no criativo, sem o apoio ou trocado por outro bloco.
- Dureza 0,5, som de metal e luz 7 (metade de 15, arredondada para baixo), ligados ou não.
- Areia, areia vermelha ou cascalho logo acima de um aparelho começam a cair quando ele é posto ou quando um vizinho dele muda, como acima de um portal. Sobre o lançador, que é um cubo inteiro, a areia pousa de volta e cai de novo, sem parar.
- O receptor de esferas, o receptor e o sensor de feixe dão, enquanto ligados, sinal fraco para todos os lados e sinal forte para o bloco de apoio.
- O lançador é um cubo inteiro; o receptor de esferas, uma placa de 0,25; o emissor e o receptor de feixe, placas de 0,1 sem colisão; o sensor, uma caixa de 0,4 x 0,4 que sai 0,65 do apoio.

## Esfera de energia

Regra em `PelletRule`. Uma esfera de 0,4 bloco que voa em linha reta, sem gravidade, a 0,2751 bloco por tique, e mata o que toca.

### Lançador

- Uma subida do sinal de redstone começa um lançamento: som de lançamento na hora, a esfera sai 10 tiques depois e o lançamento termina aos 20. Se o sinal cair no meio, o lançamento vai até o fim.
- Uma subida do sinal durante um lançamento se perde. Depois dele, uma nova subida lança outra vez, mesmo com a esfera anterior ainda voando.
- Quando a esfera acaba (por qualquer motivo que não seja um receptor), o lançador espera 20 tiques e, se ainda houver sinal, começa outro lançamento. Sem sinal nesse momento, nada acontece.
- A esfera nasce no meio da face do lançador, 0,001 bloco para fora, indo para onde ele está virado. Esse ponto é a posição da esfera, de onde o seu caminho é traçado; no original a caixa dela tem 0,4 de largura e altura zero, nessa mesma altura.
- Uma esfera que some de outro jeito (o comando `/kill`, por exemplo) não avisa o lançador: ele continua como se ela voasse, sem espera, e só lança outra vez numa nova subida do sinal.
- Uma esfera levada para outra dimensão esquece o seu lançador: lá, aquelas coordenadas são de outro bloco. O lançador fica como no caso acima de uma esfera que some.
- O estado (lançando, o tique do lançamento, a espera, o sinal visto) é salvo.

### Voo

A cada tique, nesta ordem: o que está no caminho do tique (bloco ou entidade, ver abaixo); o fim de vida; o zumbido; água e lava; e só então a esfera anda, já com a velocidade nova.

- **Bloco.** A velocidade no eixo da face atingida se inverte e conta uma batida, com o som de batida. Não param a esfera: blocos sem colisão, o campo de desintegração e as células de portal.
- **Fim de vida.** Com 10 batidas, a 300 blocos ou mais do lançador (medidos até o canto do bloco dele) ou com 1200 tiques de voo, a esfera começa a sumir: um contador sobe um por tique (um fio de fumaça por tique a partir do 8, dois a partir do 12) e aos 15 ela estoura (som a 0,4) e o lançador começa a sua espera. Ela continua voando e matando enquanto some. O tempo de voo não é salvo; as batidas e o pedaço do zumbido são.
- **Água e lava.** A esfera estoura no mesmo tique, sem sumir aos poucos: som do estouro a 0,4, uma bolha na água, e a espera do lançador.
- **Feixe térmico.** Em todo tique em que um feixe cruza a esfera, ela é marcada como no fim da vida e o contador volta a 10. Enquanto está no feixe, portanto, ela não morre de velha; ao sair, acaba 5 tiques depois.
- **Zumbido.** A cada dois tiques toca um dos 17 pedaços, em ordem, e depois do 17 volta ao 1.

### Entidades no caminho

A esfera procura a entidade mais próxima cuja caixa, crescida 0,3 para todos os lados, cruza o caminho do tique; achada uma, o bloco atingido no mesmo tique não conta.

- **Ignora:** itens soltos, flechas e o pedestal da arma de portais. Também só contam as entidades que no original recebem um clique ou um golpe: criaturas, barcos, carrinhos, dinamite acesa, blocos caindo, pinturas, cristais do End, bolas de fogo grandes e os aparelhos do mod. Orbes de experiência, objetos arremessados e bolas de fogo pequenas não contam.
- **Criatura viva** (opção do modpack: modo 1): toca o som de morte dela a 0,8, a vida vai a 1 e ela recebe 20 de dano; a esfera estoura (som a 0,4 num jogador, a 1,0 nas outras) e o lançador começa a espera. Uma criatura que não é jogador some logo depois do dano, com uma nuvem de fumaça, sem a animação de morte e mesmo que o dano não a tenha matado. O jogador não some, e é empurrado: cinco vezes a velocidade horizontal da esfera e 0,42 para cima.
- **Rádio:** conta como criatura: some e deixa o item dele; a esfera estoura (som a 1,0) e o lançador começa a espera.
- **Torreta:** é derrubada e a esfera segue voando. Se alguém a estiver segurando, a esfera volta pelo mesmo caminho (as três velocidades se invertem) e conta uma batida.
- **Bloco agarrado:** a esfera volta pelo mesmo caminho e conta uma batida.
- **Outra entidade sólida** (barco, carrinho): nada acontece e a esfera segue voando.
- **Cubo:** conta uma batida, com o som. Quase na vertical (velocidades em x e z somando menos de 0,1 e a vertical acima de 0,2), só a velocidade vertical se inverte. Fora isso, a esfera é espelhada pelo lado do cubo que a sua linha de voo encontra mais perto, com os lados girados pelo ângulo do cubo; a velocidade vertical não muda.
- **Cubo alinhado com os eixos.** A conta do original não acha os lados paralelos aos eixos e usa sempre o mesmo lado. Resultado, mantido: um cubo com ângulo exato de 0 ou 180 deixa passar a esfera que voa em x (que ainda conta uma batida por tique dentro dele) e devolve a que voa em z; com 90 ou 270 é o contrário. Qualquer outro ângulo espelha como se espera, menos quando a linha de voo passa exatamente por um canto: com dois lados à mesma distância, vale o mesmo lado fixo. A única diferença nossa: a conta é feita em relação ao cubo, e não em coordenadas do mundo, para não perder precisão longe da origem.

### Receptor

O caminho da esfera encontra o receptor:

- indo para dentro da face dele a mais de 0,1, e ele vazio: o receptor fica com a esfera, liga, dá sinal de redstone e lembra de que lançador ela veio. O lançador não começa a espera;
- indo para dentro da face, ele cheio e a esfera já dentro da célula dele: a esfera bate como num bloco qualquer;
- em todos os outros casos (pelo lado, por trás, ou cheio e vindo de fora): a esfera atravessa o receptor.

Agachado e clicando num receptor cheio (opção do modpack ligada), o jogador solta a esfera: ela sai pela face como de um lançador, ainda ligada ao lançador de origem, e o receptor desliga.

### Portais

- A esfera atravessa portais sem som de entrada nem de saída, e **a contagem de batidas volta a zero**.
- Ela sai numa altura fixa: 0,5 acima da base da célula de saída. A exceção é entrar pela célula de cima de um portal de chão ou de teto e sair por uma parede: a saída é medida na célula de baixo da parede e fica 1,5 acima da base dela, ou seja, no meio da célula de cima.
- A velocidade só muda de direção. Os empurrões, os ajustes e os mínimos que as outras entidades recebem ao sair não valem para ela, com uma exceção: entrando por um portal de chão e saindo por uma parede, uma queda mais lenta que 0,17 sai a 0,17 (só acontece com uma esfera que voa inclinada).

### Desenho

Como no original: um quadrado de um bloco inteiro, sempre virado para a câmera, centrado na posição da esfera e sem sombra de luz. Cada batida tira 0,03 da opacidade (0,7 na décima). Ela não muda de tamanho enquanto some. A textura é nossa (uma bola macia, branca no meio e laranja na borda). A contagem que o cliente recebe é a da última batida: uma esfera recarregada aparece opaca até bater de novo.

### Fora do escopo

- Os outros modos da esfera (não matar, só empurrar, poupar o jogador) ficam desligados pelas opções do modpack e não foram escritos.
- O original guarda as últimas 20 faces atingidas para desenhar marcas de queimado nelas; não fazemos isso.

## Feixe térmico

Regra em `BeamRule`: `walk` percorre o feixe de um tique e devolve os trechos e os efeitos, perguntando ao jogo só o que só ele sabe (blocos no caminho, entidades, portais).

Três aparelhos presos a um bloco de apoio: o **emissor**, que solta o feixe enquanto tem sinal de redstone (som ao ligar, a 0,1); o **receptor** e o **sensor**, que dão sinal de redstone enquanto o feixe os acende.

### O caminho

O feixe é refeito a cada tique. Ele nasce dentro da célula do emissor, a 0,1 do apoio, no meio da face, e segue para onde o emissor está virado. É uma sequência de no máximo 21 trechos retos de até 39,99 blocos; em cada trecho, nesta ordem:

1. **Blocos.** O traçado percorre o trecho inteiro até a primeira face que o para. Não param: barras de ferro, vidro, painéis de vidro e blocos sem colisão (o próprio emissor e o receptor, por exemplo). O vidro e os painéis coloridos, que a 1.2.5 não tinha, contam como vidro.
2. **Sensores no caminho.** O sensor tem uma caixa própria de 0,4 x 0,4 que sai 0,65 do apoio. Se o feixe encontra essa caixa por qualquer face que não seja a da frente (a que olha para longe do apoio), o sensor acende e o feixe continua. Pela frente, o feixe termina ali e o sensor não acende.
3. **Entidades.** Só depois dos blocos. A entidade mais próxima que para o feixe corta o trecho: cubos, a torreta, o rádio, o bloco agarrado e qualquer outra entidade sólida que não seja criatura (barco, carrinho). Itens, flechas, o pedestal, a esfera de energia e as criaturas não param. As caixas crescem 0,3 para todos os lados. Um sensor que os blocos já tinham deixado passar continua aceso mesmo que uma entidade corte o feixe antes dele.
4. **Efeitos** em tudo o que foi cruzado até o corte (ver abaixo).
5. **O fim do trecho:**
   - um **cubo prisma** cortou o feixe: ele acende, e o próximo trecho sai do centro dele, na direção em que ele está virado (ângulo e inclinação). Cada cubo prisma só serve uma vez por tique; encontrado de novo, o feixe acaba ali sem faísca. O original segue até os 21 trechos, mas dali em diante só repetiria o mesmo caminho, com os mesmos efeitos, e o desenho dele também para ali;
   - **outra entidade** cortou o feixe: ele acaba ali, com uma faísca branca;
   - uma **face de bloco**: decide a célula do lado de fora dessa face. Uma célula de portal ligado: o feixe continua pelo outro portal. Um receptor: acende, sem faísca. Um sensor: acende, com faísca. Um portal ligado à lua: o feixe acaba ali, sem faísca e sem acender nada. Qualquer outra coisa, um portal sem ligação inclusive: faísca;
   - **nada** em 39,99 blocos: o feixe acaba no ar, sem faísca.

Um feixe que só cruza a célula de um receptor e acaba em outro lugar não faz nada com ele. Dois portais de frente um para o outro prendem o feixe até os 21 trechos.

### Pelos portais

O feixe sai da célula correspondente do outro portal (a de cima pela de cima), a 0,05 do bloco em que ela está:

- saindo por um teto, desce na vertical; por um chão, sobe na vertical; nos dois casos pelo meio da célula, qualquer que tenha sido a entrada;
- entrando por chão ou teto e saindo por uma parede, sai reto para fora dela, pelo meio da célula;
- de parede para parede, conserva a altura e a distância até o meio da célula em que entrou (o lado acompanha o giro entre as duas paredes), o ângulo gira com o par de portais e a inclinação vira zero.

### Efeitos

- **Torreta:** pega fogo (8 segundos); o resto é o pavio dela.
- **Criatura viva no chão:** som de queimadura a 0,2, um empurrão para o lado (em x e em z, 0,25 vezes a distância entre a posição dela e o ponto em que o feixe entra na caixa; a velocidade anterior nesses eixos se perde) e o clarão de dano por 10 tiques. Nenhum dano, pela opção do modpack. No ar, nada acontece com ela.
- **Esfera de energia:** o contador de sumiço volta a 10 (ver a seção Esfera de energia).

### Receptor e sensor

Aceso, o aparelho conta 5 tiques desde o último em que o feixe o acendeu e então apaga. O receptor toca um som ao acender e outro ao apagar, os dois a 0,3, no próprio receptor; o sensor é silencioso. Aceso, a peça do meio gira.

**Diferença nossa:** o original não salva essa contagem, e um receptor salvo aceso e sem feixe nunca mais apagava. Aqui a contagem é salva, e ele apaga.

### Desligado no modpack

O dano do feixe e a escolha de quem ele poupa não foram escritos: a opção do modpack deixa o dano em zero.
