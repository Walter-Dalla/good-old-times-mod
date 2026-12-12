# BuildCraft: líquidos e energia nos canos

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/` (o módulo de transporte) e `buildcraft-client-A-core-3.1.5/` (o núcleo). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Os tipos de cano, as conexões e os números de cada tipo (vazão, espera, perda) estão em `buildcraft-canos.md`; o MJ e o reservatório, em `buildcraft-energia.md`.

Código: pacote `com.goodoldtimes.buildcraft.transport`, em Java puro (sem classe do jogo), testado sem abrir o jogo. O mundo entra como parâmetro: o tempo do mundo como um número, os vizinhos como interfaces pequenas declaradas junto de cada regra. Os blocos que ligam estas regras ao mundo vêm de outra execução.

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

Código: `FluidPipeRule` (`fill` para encher uma face, `tick` uma vez por tique do mundo; `units`, `liquid` e `level` de cada seção).

## Líquidos: saídas

### Entradas

Uma face vira **entrada** sempre que alguém tenta pôr líquido nela (um cano vizinho, um tanque, o próprio cano de madeira puxando). Enquanto é entrada, o líquido da seção dela vai para o centro, e ela nunca é escolhida como saída.

A face deixa de ser entrada quando fica **mais de 20 tiques seguidos vazia** (21 tiques). No tique seguinte ela já pode ser saída.

**Exemplo.** Um cano de pedra com a face de baixo e a face norte abertas recebe 100 unidades pela face de baixo no tique 0, e nada mais. A face de baixo esvazia no tique 15 (o líquido foi para o centro). Ela é entrada até o tique 34; no tique 35 deixa de ser; no tique 36 vira saída. As 100 unidades saem todas pela face norte: a de baixo, enquanto era entrada, não recebeu nada de volta.

### Saídas e partilha

Uma face é **saída** quando quem chama a declara aberta (há ali um cano de líquido ligado ou um recipiente, e o cano deixa o líquido sair por ela) e ela não é entrada. Quem chama entrega o líquido ao vizinho por uma interface que responde quanto o vizinho aceitou.

O **cano de ferro de líquidos** tem uma saída só: a face para onde aponta, escolhida como no cano de ferro de itens. A regra só recebe as faces abertas; a escolha da face é da execução dos canos de itens.

A cada tique o centro manda adiante até a vazão e reparte entre as saídas **em partes iguais**, arredondadas para cima, numa **ordem sorteada a cada tique** (vinte trocas de duas faces ao acaso). A face que não coube a sua parte fica de fora; o que sobrou é repartido de novo, uma vez, entre as outras saídas. Uma face de saída manda ao vizinho o que lhe chegou, depois da espera.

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

Um recipiente vazio não gasta crédito: o crédito fica. Uma seção de origem cheia também não: nada entra, nada se desconta.

**Exemplos** (tanque cheio de água embaixo, saída aberta ao norte):

- **1 MJ.** O motor entrega 1 MJ: o cano compra 1000 de crédito e puxa 20 no mesmo tique (crédito 980). Puxa 20 por tique durante 50 tiques; no 50.º o crédito chega a 0 e o tanque perdeu 1000 unidades.
- **Motor mais rápido que o cano.** Com 1 MJ a cada tique e nenhuma saída: no tique 0 o crédito vai a 1000 e cai para 980 depois de puxar; no tique 1 o cano compra de novo (980 ≤ 1000) e fica com 1960 depois de puxar. Daí em diante o crédito está acima de 1000 e não sobe mais: 1960 é o maior valor visto. O cano sem saída trava (seção "Líquidos: saídas") com 450 unidades dentro, e o crédito para em 1550.
- **Tanque vazio.** 1 MJ compra 1000 de crédito, que continua 1000 tique após tique; a face de origem continua entrada.
- **Seção cheia.** Com a seção da face de origem já com 270 unidades, 1 MJ compra 1000 de crédito e nada é puxado.

Código: `WoodFluidExtraction` (o reservatório em `buffer()`, `credit()`; `tick` roda, nesta ordem, o reservatório, o `FluidPipeRule` do cano e a puxada). O recipiente entra pela interface `WoodFluidExtraction.Source`: o líquido que ele tem e quanto ele deixa tirar.
