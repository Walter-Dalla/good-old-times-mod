# BuildCraft: líquidos e energia nos canos

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/` (o módulo de transporte) e `buildcraft-client-A-core-3.1.5/` (o núcleo). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Os tipos de cano, as conexões e os números de cada tipo (vazão, espera, perda) estão em `buildcraft-canos.md`; o MJ e o reservatório, em `buildcraft-energia.md`.

Código: pacote `com.goodoldtimes.buildcraft.transport`, em Java puro (sem classe do jogo), testado sem abrir o jogo. O mundo entra como parâmetro: o tempo do mundo como um número, os vizinhos como interfaces pequenas declaradas junto de cada regra. Os blocos que ligam estas regras ao mundo estão nas seções "no mundo".

## Líquidos

Um cano de líquido tem **sete seções**: uma em cada uma das seis faces e uma no centro. Cada seção guarda **um líquido só**, até 250 unidades mais a vazão do cano (uma unidade é um milésimo de balde). Com a vazão de 20, uma seção do cano de pedra guarda 270; no de ouro, com vazão 80, guarda 330.

Uma seção que tem líquido recusa outro líquido: a resposta é "aceitei 0". Uma seção vazia aceita qualquer líquido, e o novo passa a ser o dela.

O líquido é um valor opaco de quem chama: a regra só compara dois líquidos para ver se são o mesmo.

### Entrada, espera e vazão

- **Entrar.** O líquido entra por uma face e vai para a seção dessa face. A face passa a ser uma **entrada** a cada tentativa de encher, mesmo que nada tenha entrado (seção "Líquidos: saídas").
- **Esperar.** O que entra numa seção espera a espera do cano em tiques (6 no cano comum, 2 no de ouro) antes de poder seguir. Na contagem exata: o que entra no tique *t* fica pronto no tique *t* + espera − 1.
- **Seguir.** A cada tique, cada seção manda adiante no máximo a vazão do cano daquilo que está pronto; o que foi mandado leva de novo espera − 1 tiques para chegar ao destino. De uma face de entrada, o destino é o centro; do centro, as faces de saída; de uma face de saída, o vizinho.
- **Sem lugar.** O que chega a um destino sem espaço volta a ficar pronto na seção de origem e tenta de novo num tique seguinte.

**Exemplo, cano de pedra (espera 6, vazão 20).** Um tanque tenta pôr 1000 unidades na face de baixo a cada tique, a partir do tique 0.

| Tique | Aceito pela face | Na face | No centro |
|---|---|---|---|
| 0 | 270 (a seção inteira) | 270 | 0 |
| 1 a 10 | 0 (cheia) | 270 | 0 |
| 11 | 0 | 250 | 20 |
| 12 a 19 | 20 por tique | 250 | 40 … 180 |

O líquido do tique 0 fica pronto no tique 5 (0 + 6 − 1); no tique 6 as primeiras 20 unidades são mandadas ao centro e chegam no tique 11 (6 + 6 − 1). Daí em diante passam 20 por tique, a vazão. No cano de ouro (espera 2, vazão 80) a face aceita 330 de uma vez e as primeiras 80 unidades chegam ao centro no tique 3.

Sem nenhuma saída, o cano trava depois de 20 tiques (seção "Líquidos: saídas"): no exemplo, o centro para em 180.

### O que o desenho mostra

Para o desenho do cano, cada seção informa o seu líquido e o seu **nível**, de 0 a 1: a média das unidades da seção nos últimos 100 tiques, cortada em 250, dividida por 250. Uma seção com líquido nunca mostra média 0 (vale pelo menos 1 unidade). O original desenha 40 alturas sobre essas 250 unidades.

**Exemplo.** No cano acima, depois do tique 0 a face guarda 270 unidades, mas a média dos últimos 100 tiques é 270 / 100 = 2 (inteiro): o nível é 2 / 250 = 0,008. Depois de 100 tiques a face tem 90 e o centro 180; as médias são 117 e 151, os níveis 0,468 e 0,604.

O líquido entra no tempo do mundo: a espera conta tiques do mundo, não tiques do cano.

Código: `FluidPipeRule` (`fill` para encher uma face, `tick` uma vez por tique do mundo; `units`, `fluid` e `level` de cada seção). No código o líquido se chama *fluid*, o termo do glossário (`FluidStorage`); o texto mantém "líquido", o nome dos canos desde `buildcraft-canos.md`.

## Líquidos: saídas

### Entradas

Uma face vira **entrada** sempre que alguém tenta pôr líquido nela (um cano vizinho, um tanque, o próprio cano de madeira puxando). Enquanto é entrada, o líquido da seção dela vai para o centro, e ela nunca é escolhida como saída.

A face deixa de ser entrada quando fica **mais de 20 tiques seguidos vazia** (21 tiques). No tique seguinte ela já pode ser saída.

**Exemplo.** Um cano de pedra com a face de baixo e a face norte abertas recebe 100 unidades pela face de baixo no tique 0, e nada mais. A face de baixo esvazia no tique 15 (o líquido foi para o centro). Ela é entrada até o tique 34; no tique 35 deixa de ser; no tique 36 vira saída. As 100 unidades saem todas pela face norte: a de baixo, enquanto era entrada, não recebeu nada de volta.

### Saídas e partilha

Uma face é **saída** quando quem chama a declara aberta (há ali um cano de líquido ligado ou um recipiente, e o cano deixa o líquido sair por ela) e ela não é entrada. Quem chama entrega o líquido ao vizinho por uma interface que responde quanto o vizinho aceitou.

O **cano de ferro de líquidos** tem uma saída só: a face para onde aponta, escolhida como no cano de ferro de itens. A regra só recebe as faces abertas; a escolha da face está em "Madeira e ferro no mundo".

A cada tique o centro manda adiante até a vazão e reparte entre as saídas **em partes iguais**, arredondadas para cima, numa **ordem sorteada a cada tique** (vinte trocas de duas faces ao acaso). Se nem tudo coube, o que sobrou é repartido de novo, uma vez, entre as saídas que não ficaram marcadas como cheias. Uma face de saída manda ao vizinho o que lhe chegou, depois da espera.

A marca de "cheia" segue uma conta torta do original: na primeira rodada, a face é marcada cheia quando **o total já mandado no tique, somando as faces anteriores**, é diferente da parte oferecida a ela. A primeira face servida só é marcada se não coube a parte inteira; qualquer face servida depois de uma que levou alguma coisa fica marcada, mesmo que tenha levado a parte inteira. O que nenhuma face levou volta a ficar pronto no centro.

**Exemplo da marca.** Centro com 20 para mandar, saídas norte (aceita tudo) e sul (a seção quase cheia, cabe 1); cada uma recebe a oferta de 10. Se o norte é servido primeiro: leva 10 (total 10, igual à parte: não marcado); o sul leva 1 (total 11: marcado); na segunda rodada os 9 que sobraram vão todos para o norte, que recebe 19. Se o sul é servido primeiro: leva 1 (total 1: marcado); o norte leva 10 (total 11, diferente de 10: marcado também); não há segunda rodada, o norte recebe só 10 e 9 ficam no centro. Com a face de baixo alimentada a cada tique e o sul aceitando 1 por vez, em 200 tiques o norte recebe 2303, o sul 167 e o cano guarda 953.

**Exemplo.** Cano de pedra, face de baixo alimentada a cada tique, faces norte e sul abertas e aceitando tudo. As primeiras unidades saem no tique 33; daí em diante cada face recebe 10 por tique (metade da vazão de 20). Depois de 60 tiques, cada uma recebeu 270, sempre a mesma quantidade que a outra. Com o cano de ferro aberto só para o norte, nos mesmos 60 tiques o norte recebe 540 e o cano guarda 690.

### Recusa e ricochete

Quando o vizinho de uma saída não aceita nada, o líquido **volta para o centro** e a face conta uma recusa; quando ele aceita alguma coisa, a contagem zera. Na **21.ª recusa seguida**, a face **ricocheteia**: vira entrada. Ela deixa de ser saída, e o que está na seção dela volta ao centro.

A contagem de recusas só zera quando o vizinho aceita algo. Por isso, quando a face fica vazia por 21 tiques e volta a ser saída, a primeira recusa já a faz ricochetear de novo.

**Exemplo.** Cano de pedra, face de baixo alimentada a cada tique, face norte aberta para um tanque cheio. O líquido chega à face norte e a primeira recusa é no tique 33; o centro continua recebendo o que volta. No tique 53, na 21.ª recusa, a face norte vira entrada; o centro e a face norte estão cheios, com 270 cada, e no tique seguinte o norte já não é saída.

### Trava

Se um cano passa **mais de 20 tiques seguidos sem nenhuma saída**, no começo de cada tique ele esquece todas as entradas e escolhe as saídas de novo, enquanto continuar sem saída. Assim, uma face que alimentava o cano pode, se estiver aberta, receber o líquido de volta.

**Exemplos.** No cano da seção "Líquidos", sem nenhuma face aberta, a face de baixo deixa de ser entrada a partir do tique 20: nada mais passa para o centro, que fica em 180. No exemplo do ricochete, a face norte é entrada desde o tique 53 e não há saída; no tique 74 a trava a faz saída de novo, o tanque recusa, ela ricocheteia, e isso se repete a cada tique.

### Nada se cria nem se perde

O que entrou no cano é sempre igual ao que saiu mais o que está dentro. Exemplo testado: 200 tiques, face de baixo alimentada a cada tique e face de cima com 50 unidades a cada 3 tiques; saídas norte (aceita tudo), sul (aceita até 7 por vez) e leste (recusa sempre). Entraram 3932 unidades, saíram 2717 e ficaram 1215 no cano.

No original, um cano podia trocar a regra de encher de uma face por uma sua; nenhum cano do 3.1.5 faz isso, e essa troca não foi recriada.

## Líquidos: madeira

O cano de madeira de líquidos puxa o líquido de um recipiente vizinho (um tanque, por exemplo) pela **face de origem**, escolhida como no cano de madeira de itens. Ele só puxa com MJ de um motor.

O reservatório é o do cano (`buildcraft-canos.md`): recebe no máximo 1 MJ, guarda 1 e perde 1 MJ por tique. Como o trabalho vem antes da perda, o MJ que chegou é gasto no mesmo tique ou se perde.

### Crédito

- **Comprar.** Num tique em que o reservatório tem MJ, há um recipiente na face de origem e o crédito está **em 1000 ou menos**, o cano gasta 1 MJ e ganha 1000 unidades de crédito. Com crédito acima de 1000 ele não compra, então o crédito nunca passa de 2000. Sem recipiente na face de origem o MJ não é gasto (e a perda o leva).
- **Puxar.** Depois de mover o líquido de dentro do cano (seção "Líquidos"), num tique com crédito, o cano pede ao recipiente até a sua vazão (20), sem passar do crédito, põe o que veio na seção da face de origem e desconta do crédito **só o que entrou**.
- Cada tentativa de puxar faz da face de origem uma entrada, mesmo quando nada vem: o cano não devolve líquido ao recipiente enquanto puxa.

O original tinha uma lista de blocos que o cano de madeira não pode esvaziar (`woodenPipe.exclusion` na configuração do BuildCraft); no modpack ela está vazia, então a regra não recebe essa lista. Quem chama passa "sem recipiente" quando não há o que esvaziar na face de origem, e isso também impede a compra de crédito: o MJ fica no reservatório e a perda o leva.

Um recipiente vazio não gasta crédito: o crédito fica. Uma seção de origem cheia também não: nada entra, nada se desconta.

**Exemplos** (tanque cheio de água embaixo, saída aberta ao norte):

- **1 MJ.** O motor entrega 1 MJ: o cano compra 1000 de crédito e puxa 20 no mesmo tique (crédito 980). Puxa 20 por tique durante 50 tiques; no 50.º o crédito chega a 0 e o tanque perdeu 1000 unidades.
- **Motor mais rápido que o cano.** Com 1 MJ a cada tique e nenhuma saída: no tique 0 o crédito vai a 1000 e cai para 980 depois de puxar; no tique 1 o cano compra de novo (980 ≤ 1000) e fica com 1960 depois de puxar. Daí em diante o crédito está acima de 1000 e não sobe mais: 1960 é o maior valor visto. O cano sem saída trava (seção "Líquidos: saídas") com 450 unidades dentro, e o crédito para em 1550.
- **Tanque vazio.** 1 MJ compra 1000 de crédito, que continua 1000 tique após tique; a face de origem continua entrada.
- **Seção cheia.** Com a seção da face de origem já com 270 unidades, 1 MJ compra 1000 de crédito e nada é puxado.

Código: `WoodFluidExtraction` (o reservatório em `buffer()`, `credit()`; `tick` roda, nesta ordem, o reservatório, o `FluidPipeRule` do cano e a puxada). O recipiente entra pela interface `WoodFluidExtraction.Source`: o fluido que ele tem (`fluid`) e quanto ele deixa tirar.

## Líquidos no mundo

O bloco de cada cano de líquido carrega um `FluidPipeRule` e o roda uma vez por tique do servidor, com o tempo do mundo.

- **Unidade.** A regra conta milésimos de balde. Na borda com os outros blocos (a transferência de fluidos do Fabric) uma unidade vale um milésimo do balde do Fabric; o que entra é arredondado para baixo em unidades inteiras, e o cano responde só o que de fato pegou. O motor de combustão faz o mesmo (`buildcraft-energia.md`).
- **Entrar.** Em cada face com ligação que funciona (`buildcraft-canos.md`, conexões), a busca de fluidos do Fabric acha no cano um recipiente que só recebe e enche a seção daquela face. Numa face sem ligação, não acha nada.
- **Perguntar não marca.** O que entra por essa busca só chega à regra quando a transação de fora é confirmada. Uma inserção simulada ou desfeita não muda nada no cano, nem a marca de entrada da face. Uma inserção confirmada marca a face como entrada mesmo quando não coube nada, como no original, em que toda tentativa de encher marcava a face.
- **Sair.** Uma face está aberta para a regra quando tem ligação que funciona com um cano de líquido ou com um bloco que recebe líquido na face que olha para o cano. Um cano vizinho recebe direto na seção da face dele (o que, para ele, é uma tentativa de encher: a face dele vira entrada). Outro bloco recebe pela busca de fluidos, numa transação, em unidades inteiras.
- **Vizinho que muda.** Quando um vizinho do cano muda, cada face que ficou sem ligação perde o que a sua seção tinha: o líquido some, e a seção aceita qualquer líquido de novo. A marca de entrada da face não muda. O original faz o mesmo.
- **Sorteio.** A ordem das faces de cada tique sai do gerador aleatório do mundo. No original o sorteio era um só por tique do mundo, para todos os canos; aqui cada cano sorteia a sua ordem, o que não muda o que o jogador vê.
- **Salvo.** Por seção (as seis faces e o centro): a quantidade, o que está pronto para seguir, o que ainda espera (entrando e saindo, um valor por tique da espera), o líquido e quantos tiques seguidos ela ficou vazia; por face, também a marca de entrada. Não são salvos, como no original, a média do desenho, a contagem de recusas e a contagem da trava. Um mundo salvo sem esses dados carrega o cano vazio.
- **No cliente.** O cliente recebe de cada seção o líquido e a quantidade, no máximo uma vez a cada 20 tiques e só quando algo mudou.

Código: `FluidPipeBlockEntity` (`fluidStorage` para a busca de fluidos; `contents()` para ler o que o cano tem, a leitura que o desenho usa). Na regra, `room` responde quanto caberia sem marcar a face, `reset` esvazia uma seção, e `section`, `loadSection` e `setInput` salvam e carregam o estado.

### Madeira e ferro no mundo

A face para onde o cano de madeira e o de ferro apontam fica no estado do bloco (`target`, de nenhuma às seis faces).

**Madeira.**

- Recebe MJ: a busca de MJ acha nele o reservatório da puxada (seção "Líquidos: madeira"), então um motor ao lado se vira para ele.
- A face de origem é válida quando o vizinho **não é cano** e recebe ou entrega líquido pela face que olha para o cano (a busca de fluidos acha um recipiente ali).
- Escolha da origem: no primeiro tique do cano (colocado ou carregado) e a cada mudança de vizinho, ele mantém a face se ela continua válida; senão passa à próxima válida depois dela, na ordem baixo, cima, norte, sul, oeste, leste, e volta ao começo (sem face, a contagem começa em cima); sem nenhuma válida, aponta para nenhuma. Um clique com a chave passa sempre à próxima válida.
- A cada tique roda a puxada: o recipiente da origem é esvaziado em unidades inteiras, numa transação.
- Salvo: o crédito (`credit`) e o reservatório (`mj`). Do reservatório, só a energia guardada, como no original, que salvava só a energia e não o relógio da perda. Por isso, no primeiro tique depois de carregar, a perda vem logo (no original também: o relógio recomeçava do zero).

**Ferro.**

- A única saída é a face para onde aponta. Uma face serve de saída quando tem ligação com algo que recebe líquido e não é um cano de madeira.
- Colocado, aponta para a primeira face válida a partir do norte (norte, sul, oeste, leste, baixo, cima); sem nenhuma, para cima.
- Vira para a próxima face válida (a atual por último; sem nenhuma, fica onde está) a cada clique com a chave e **a cada mudança do sinal de redstone, ao ligar e ao desligar**.
- O último sinal visto não é salvo: o cano carregado lê o sinal do mundo no seu primeiro tique, então carregar o mundo nunca o vira (como no original, que lê o sinal ao iniciar).

## Energia

Um cano de energia guarda, **por face**, um **pedido** (número inteiro de MJ) e uma **potência** (MJ com casas decimais). Cada um tem uma cópia para o tique seguinte: o que chega durante um tique do mundo vai para a cópia, e a cópia passa a valer no tique seguinte (a troca acontece uma vez por tique, na primeira vez que alguém mexe no cano naquele tique). Por isso tudo anda um cano por tique.

### O tique do cano

A cada tique, nesta ordem:

1. **Repartir.** A potência que entrou por uma face é repartida entre as **outras** faces que pedem, **na proporção dos pedidos**, nunca em partes iguais. Cada parte vai para o que está naquela face: um cano de energia vizinho ou um receptor de MJ. Uma face que pede mas cujo vizinho sumiu não recebe nada, e a parte dela fica perdida.
2. **Pedidos dos receptores.** Um receptor de MJ ao lado do cano (que não seja cano) pede o seu `MjReceiver.powerRequest()`; um pedido de 0 não conta. O motor pede 0, então um cano nunca alimenta um motor.
3. **Pedir aos canos vizinhos.** A cada cano vizinho, o cano pede a soma dos pedidos das suas outras faces.

A potência que sobrar numa face (porque ninguém pedia) se perde na troca do tique seguinte.

**Perda.** Ao receber, o cano guarda só `1 − perda` do que chegou: 99 % no cano de pedra e no de madeira, 99,9 % no de ouro (`buildcraft-canos.md`).

**Sobrecarga.** Se a potência de uma face para o tique seguinte chega a **1000 ou mais**, o cano sobrecarrega: no mundo, uma explosão de raio 2 no cano. A comparação inclui o 1000: 999,9 não explode, 1000 explode. A sobrecarga é verificada a cada vez que o cano recebe.

**Exemplos.**

- **Linha de três canos de pedra.** Uma fonte põe 10 MJ por tique na face oeste do primeiro cano; o terceiro tem a leste um receptor que pede 100. O pedido leva alguns tiques para voltar pela linha e a potência outros tantos para ir; a partir do tique 5 o receptor recebe, a cada tique, 10 × 0,99 × 0,99 × 0,99 = 9,70299 MJ. Antes disso nada chega, e o que a fonte pôs se perdeu.
- **Dois receptores.** Um cano de pedra recebe 100 MJ por tique por baixo e tem ao norte um receptor que pede 1 e ao sul um que pede 3. No primeiro tique os pedidos chegam; a partir do segundo, o cano reparte 100 × 0,99 = 99: o norte recebe 99 × 1/4 = 24,75 e o sul 99 × 3/4 = 74,25.
- **Sem pedido.** Com um receptor que pede 0, nada sai do cano.
- **Sobrecarga.** Um cano de pedra que recebe 1010 MJ numa face fica com 999,9 e não explode; com 1000 / 0,99 MJ ele fica com 1000 e explode.

### O que o desenho mostra

Para o desenho, cada face tem uma **potência mostrada**: a cada parte repartida, metade da parte se soma à face de onde a potência veio e metade à face para onde foi, sempre descartando a fração (é um inteiro). O cano de madeira soma também, na face de cada vizinho, o que manda a ele (seção "Energia: madeira").

O desenho tem 80 tamanhos (estágios 0 a 79). Os limites crescem até 1000 e ficam cada vez mais largos: o estágio *s* termina em 1000 − √(12658 × (79 − *s*)). Uma potência mostrada abaixo de 1 não é desenhada; o estágio é o primeiro cujo limite passa da potência, e de 1000 para cima vale o último.

**Exemplos.** Potência mostrada 1 → estágio 1; 10 → 2; 100 → 16; 500 → 60; 999 e 1000 → 79. Na linha de três canos acima, cada parte é de cerca de 9,8 MJ, e o cano do meio mostra 4 na face oeste e 4 na leste.

No original, um cano podia trocar a regra de receber e de pedir de uma face por uma sua; nenhum cano do 3.1.5 faz isso, e essa troca não foi recriada.

Código: `PowerPipeRule` (`receive` e `request` vindos de um vizinho, `tick` uma vez por tique do mundo, `displayPower` e `displayStage` para o desenho, `overloads` para a regra dos 1000). Os vizinhos entram pela interface `PowerPipeRule.Neighbours`: o cano de energia ou o receptor de MJ em cada face.

## Energia no mundo

O bloco de cada cano de energia carrega um `PowerPipeRule` e o roda uma vez por tique do servidor, com o tempo do mundo.

- **Vizinhos.** Só contam as faces com ligação que funciona (`buildcraft-canos.md`, conexões). Um cano de energia vizinho é alcançado pela regra dele. Qualquer outro vizinho, pela busca de MJ na posição dele: o pedido dele é o seu `MjReceiver.powerRequest()`, e o que a regra lhe entrega chega pela face por onde a energia entra nele. O motor pede 0, então um cano nunca alimenta um motor.
- **Sobrecarga.** Quando a regra acusa sobrecarga, o cano explode na hora, com raio 2, no centro do bloco, quebrando blocos (o próprio cano entre eles), como o motor que explode.
- **Salvo.** Por face: o pedido e a potência, cada um com a sua cópia do tique seguinte, como no original. A troca de cópias acontece no primeiro uso do cano depois de carregado, como em qualquer outro tique. A potência mostrada não é salva, como no original: ela é refeita a cada tique. Um mundo salvo sem esses dados carrega o cano vazio.
- **No cliente.** O cliente recebe a potência mostrada de cada face, no máximo uma vez a cada 20 tiques e só quando o estágio do desenho de alguma face mudou.

Código: `PowerPipeBlockEntity` (`rule()` para os canos vizinhos e os testes; `displayPower` e `displayStage` de cada face, a leitura que o desenho usa). Na regra, `nextRequest`, `nextPower` e `load` salvam e carregam o estado.

### Madeira no mundo

- **Só a madeira recebe MJ.** A busca de MJ acha no cano de madeira de energia o reservatório da sua regra (seção "Energia: madeira"); no de pedra e no de ouro, nada. Por isso um motor ao lado de um cano de madeira se vira para ele, e um motor ao lado só de canos de pedra ou de ouro não se vira (`buildcraft-energia.md`).
- **Envio.** A cada tique roda a regra da madeira, e o envio vai a cada cano de energia com ligação que funciona, qualquer que seja a face para onde o cano aponta.
- **Para onde aponta.** O cano de madeira de energia também tem `target`, mas no original ele só escolhe a textura: aponta para um vizinho que não é cano, está ligado ao cano e guarda itens ou líquido (na prática, o motor), escolhido como a origem do cano de madeira de líquidos (seção "Madeira e ferro no mundo") e virado com a chave. Nada no envio depende dele.
- **Salvo.** O reservatório (`mj`), além do que todo cano de energia salva. Como no cano de madeira de líquidos, só a energia guardada é salva, não o relógio da perda: o primeiro tique depois de carregar já tira 1 MJ, como no original.

## Energia: madeira

O cano de madeira de energia é o **único cano de energia que um motor alimenta**: só ele tem reservatório de MJ (`buildcraft-canos.md`: recebe até 1000 por vez, guarda 1000, perde 1 MJ a cada 100 tiques). Ele também é um cano de energia comum (seção "Energia"): reparte o que outros canos lhe mandam e pede aos vizinhos.

A cada tique, nesta ordem: o reservatório (a perda), a regra comum do cano e, por fim, o envio. No envio, para **cada cano de energia ligado**, face por face, o cano tira do reservatório e manda ao vizinho, **peça o vizinho ou não**:

| Reservatório | Manda |
|---|---|
| mais de 40 MJ | reservatório / 40 + 4 |
| mais de 10 MJ, até 40 | reservatório / 10 |
| 10 MJ ou menos | 1 |

- A conta é **refeita para cada vizinho**, com o que sobrou depois do anterior.
- Com menos de 1 MJ no reservatório, o cano não tira nada e manda 0 ao vizinho; a fração fica no reservatório. Fora isso, o reservatório sempre tem o que a tabela pede, porque a parte é menor que o que ele guarda.
- O vizinho guarda o que chegou menos a sua perda e reparte no tique seguinte pelos pedidos; se ninguém pede, aquilo se perde.
- O que foi mandado se soma, inteiro, à potência mostrada do cano de madeira naquela face.

**Exemplos** (um cano de pedra ao norte; o reservatório recebe o MJ num tique em que não há perda):

- **41 MJ:** manda 41 / 40 + 4 = 5,025; o reservatório fica com 35,975; o cano de pedra guarda 5,025 × 0,99 = 4,97475; o cano de madeira mostra 5 na face norte.
- **11 MJ:** manda 1,1 e fica com 9,9; o vizinho guarda 1,089.
- **5 MJ:** manda 1 e fica com 4; o vizinho guarda 0,99.
- **Dois vizinhos, 41 MJ** (norte e depois sul): o norte recebe 5,025; sobram 35,975, e o sul recebe 35,975 / 10 = 3,5975 (guarda 3,5615); o reservatório fica com 32,3775.
- **Reservatório vazio:** manda 0. **Com 0,5 MJ:** manda 0 e os 0,5 ficam.

Código: `WoodPowerPipeRule` (o reservatório em `buffer()`; `tick` roda o reservatório, o `PowerPipeRule` do próprio cano e o envio; `slice` dá a parte de um reservatório). Os vizinhos são os mesmos `PowerPipeRule.Neighbours` da regra comum.
