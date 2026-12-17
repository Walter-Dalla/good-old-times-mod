# Portal Gun: esfera de energia e feixe térmico

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (a esfera, o lançador e receptor, o feixe), com as opções do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Descrição com as nossas palavras; nada do código original foi copiado. Os nomes e o visual são nossos; os sons são os arquivos originais. Visão geral da arma em `portal-gun.md`.

Código, sem classes do jogo, em `com.goodoldtimes.portalgun.rule`: `PelletRule` (a esfera, o lançador e o receptor) e `BeamRule` (o feixe).

## Esfera de energia

Regra em `PelletRule`. Uma caixa de 0,4 bloco que voa em linha reta, sem gravidade, a 0,2751 bloco por tique, e mata o que toca.

### Lançador

- Uma subida do sinal de redstone começa um lançamento: som de lançamento na hora, a esfera sai 10 tiques depois e o lançamento termina aos 20. Se o sinal cair no meio, o lançamento vai até o fim.
- Uma subida do sinal durante um lançamento se perde. Depois dele, uma nova subida lança outra vez, mesmo com a esfera anterior ainda voando.
- Quando a esfera acaba (por qualquer motivo que não seja um receptor), o lançador espera 20 tiques e, se ainda houver sinal, começa outro lançamento. Sem sinal nesse momento, nada acontece.
- A esfera nasce no meio da face do lançador, 0,001 bloco para fora, indo para onde ele está virado. A altura do ponto é a da base da caixa da esfera, não a do meio dela.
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

- **Ignora:** itens soltos, flechas e o pedestal da arma de portais. Uma entidade sem colisão também não conta.
- **Criatura viva** (opção do modpack: modo 1): toca o som de morte dela a 0,8, a vida vai a 1 e ela recebe 20 de dano; a esfera estoura (som a 0,4 num jogador, a 1,0 nas outras) e o lançador começa a espera. Um jogador ainda é empurrado: cinco vezes a velocidade horizontal da esfera e 0,42 para cima.
- **Torreta:** é derrubada e a esfera segue voando. Se alguém a estiver segurando, a esfera volta pelo mesmo caminho (as três velocidades se invertem) e conta uma batida.
- **Bloco agarrado:** a esfera volta pelo mesmo caminho e conta uma batida.
- **Cubo:** conta uma batida, com o som. Quase na vertical (velocidades em x e z somando menos de 0,1 e a vertical acima de 0,2), só a velocidade vertical se inverte. Fora isso, a esfera é espelhada pelo lado do cubo que a sua linha de voo encontra mais perto, com os lados girados pelo ângulo do cubo; a velocidade vertical não muda.
- **Cubo alinhado com os eixos.** A conta do original não acha os lados paralelos aos eixos e usa sempre o mesmo lado. Resultado, mantido: um cubo com ângulo exato de 0 ou 180 deixa passar a esfera que voa em x (que ainda conta uma batida por tique dentro dele) e devolve a que voa em z; com 90 ou 270 é o contrário. Qualquer outro ângulo espelha como se espera. A única diferença nossa: a conta é feita em relação ao cubo, e não em coordenadas do mundo, para não perder precisão longe da origem.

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

### Fora do escopo

- Os outros modos da esfera (não matar, só empurrar, poupar o jogador) ficam desligados pelas opções do modpack e não foram escritos.
- O original guarda as últimas 20 faces atingidas para desenhar marcas de queimado nelas; não fazemos isso.
