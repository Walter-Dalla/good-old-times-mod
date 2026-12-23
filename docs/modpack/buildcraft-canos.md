# BuildCraft: canos

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/` (o módulo de transporte) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com o reservatório de MJ). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código das regras: pacote `com.goodoldtimes.buildcraft.transport`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A energia (MJ) e o reservatório estão em `buildcraft-energia.md`.

## O que esta execução recria

Os 17 canos do módulo de transporte do 3.1.5: oito de itens, cinco de líquidos, três de energia (MJ) e um de estrutura. Um cano é um bloco que liga a outros canos e a blocos vizinhos e leva por dentro o que o tipo dele carrega: itens, líquidos ou MJ. O cano de estrutura não leva nada.

Os fios coloridos, os portões e os gatilhos e ações deles vieram na execução `bc-builders-gates`: estão em `buildcraft-portoes.md`.

## Os 17 canos

A ordem da tabela é a da aba criativa. O id é final depois do merge (`ids.md`, regra 3).

| Id | Leva | O que tem de especial |
|---|---|---|
| `wooden_transport_pipe` | itens | Puxa itens do inventário vizinho quando recebe MJ de um motor; a energia decide quantos itens saem de uma vez |
| `cobblestone_transport_pipe` | itens | O mais simples e barato; não liga ao cano de pedra |
| `stone_transport_pipe` | itens | Simples; não liga ao cano de pedregulho |
| `iron_transport_pipe` | itens | Manda os itens por uma única face de saída; a chave inglesa ou uma mudança de sinal de redstone troca a face |
| `golden_transport_pipe` | itens | Com sinal de redstone, acelera muito o item que entra |
| `diamond_transport_pipe` | itens | Separa os itens: cada face tem uma lista de itens que saem por ela, montada na tela do cano |
| `obsidian_transport_pipe` | itens | Com MJ, puxa para dentro os itens soltos no chão à frente da sua face aberta, até 4 blocos de distância |
| `stripes_transport_pipe` | itens | Na ponta, usa no mundo o item que sai (coloca o bloco, por exemplo); com MJ, quebra o bloco à frente e põe o que caiu no cano |
| `wooden_waterproof_pipe` | líquidos | Puxa líquido do tanque vizinho quando recebe MJ de um motor |
| `cobblestone_waterproof_pipe` | líquidos | Simples; não liga ao cano de pedra |
| `stone_waterproof_pipe` | líquidos | Simples; não liga ao cano de pedregulho |
| `iron_waterproof_pipe` | líquidos | Manda o líquido por uma única face de saída, trocada como no cano de ferro de itens |
| `golden_waterproof_pipe` | líquidos | Mais vazão e menos espera que os outros canos de líquido |
| `wooden_conductive_pipe` | energia | Recebe o MJ dos motores e o passa à rede de canos de energia |
| `stone_conductive_pipe` | energia | Leva MJ e perde 1 % em cada cano |
| `golden_conductive_pipe` | energia | Leva MJ e perde 0,1 % em cada cano |
| `cobblestone_structure_pipe` | nada | Só estrutura: liga a canos e a blocos com entidade de bloco, sem levar nada |

Código: `PipeKind` (um valor por linha, nesta ordem), `PipeTransport` (o que leva: itens, líquidos, energia, estrutura) e `PipeMaterial` (madeira, pedregulho, pedra, ferro, ouro, diamante, obsidiana, listras).

### Reservatório de MJ dos canos de madeira, obsidiana e listras

Cinco canos têm o reservatório de MJ do receptor (`buildcraft-energia.md`, seção MJ). Cada um troca a perda padrão pela sua:

| Cano | Recebimento mínimo | Recebimento máximo | Mínimo de ativação | Capacidade | Perda |
|---|---|---|---|---|---|
| madeira de itens | 1 | 64 | 1 | 64 | 64 MJ por tique |
| obsidiana | 1 | 64 | 1 | 256 | 1 MJ por tique |
| listras | 1 | 1 | 1 | 1 | 1 MJ por tique |
| madeira de líquidos | 1 | 1 | 1 | 1 | 1 MJ por tique |
| madeira de energia | 1 | 1000 | 1 | 1000 | 1 MJ a cada 100 tiques |

"Por tique" quer dizer em todo tique em que o tempo do mundo avançou (intervalo de perda 1). Como o trabalho vem antes da perda, o cano de madeira de itens gasta no mesmo tique o MJ que recebeu, e o que sobra se perde. Os outros canos não têm reservatório.

No original cada reservatório tinha também uma espera entre trabalhos; o modpack usa o receptor "pneumático", que zera essa espera, então ela não existe aqui.

### Líquidos

Cada cano de líquido tem uma vazão (unidades que passam por tique) e uma espera (tiques que o líquido leva para atravessar): 20 e 6 em todos, menos o de ouro, com 80 e 2.

### Energia

Cada cano de energia perde uma fração do MJ que passa por ele: 1 % no de pedra e no de madeira, 0,1 % no de ouro.

## Conexões

### Cano com cano

Dois canos vizinhos se ligam só se levam a mesma coisa: itens com itens, líquidos com líquidos, energia com energia, estrutura com estrutura. Um cano de itens nunca se liga a um de líquidos, por exemplo.

Mesmo levando a mesma coisa, alguns materiais se recusam. Nunca se ligam:

- madeira com madeira (de itens, de líquidos ou de energia: dois canos de madeira lado a lado não se ligam);
- pedra com pedregulho;
- obsidiana com obsidiana;
- obsidiana com listras;
- listras com listras;
- ouro de itens com ouro de itens.

A última recusa é só dos canos de itens: dois canos de ouro de líquidos se ligam, e dois de ouro de energia também. Pedra com pedra e pedregulho com pedregulho se ligam; ferro e diamante se ligam a qualquer cano que leve a mesma coisa.

A regra é simétrica: se A se liga a B, B se liga a A.

Código: `PipeConnections.joins(a, b)`.

### Cano com bloco que não é cano

Para as execuções que fazem os blocos dos canos:

- Um cano se liga, numa face, a um bloco que oferece por essa face o que o cano leva: armazenamento de itens para os canos de itens, armazenamento de fluido para os de líquidos, um receptor de MJ para os de energia. O que o bloco oferece em cada face é o que ele diz hoje pela API de transferência do Fabric (itens e fluidos) ou pela consulta MJ (`buildcraft-energia.md`).
- O cano de estrutura se liga a qualquer bloco com entidade de bloco que não seja cano.

### Ligação que funciona e ligação desenhada

Como no original, há duas noções:

1. **A ligação que funciona** é a das duas seções acima: por ela passam os itens, os líquidos e o MJ.
2. **A ligação desenhada** (o braço do cano que aparece no mundo) precisa, além disso, que o vizinho não recuse a ligação naquela face. Um motor recusa: o motor de redstone em todas as faces; os motores a vapor e a combustão só na face da frente (a que empurra).

## Canos de itens

Regras dos oito canos de itens. O código está no pacote `com.goodoldtimes.buildcraft.transport`, em Java puro: o mundo entra como parâmetro (quais faces estão abertas, o que há em cada uma, a fonte de sorteio), e a execução que faz os blocos liga essas perguntas ao jogo.

### Itens no cano

Um item entra por uma face, anda até o centro, escolhe ali uma saída e anda até a borda da face escolhida, onde sai do cano. Os itens andam numa linha 0,25 acima do fundo do bloco (a "linha do piso" do cano); o centro do caminho é o ponto (0,5; 0,25; 0,5), não o centro do bloco. Por isso, na vertical, o trecho de baixo até o centro mede 0,25 bloco e o de cima até o centro mede 0,75.

- **Velocidade.** A velocidade normal é 0,01 bloco por tique. Cada vez que um item entra num cano comum, perde 0,01, sem nunca ficar abaixo do normal. Um item a 0,2 sai do 1º cano a 0,19, do 5º a cerca de 0,15 e chega ao normal no 19º.
- **Chegada ao centro.** A cada tique o item anda a sua velocidade. Ele chega ao centro quando fica do centro a menos de 1,01 vez a sua velocidade; nesse tique é posto exatamente no centro e escolhe a saída. Volta a andar no tique seguinte.
- **Saídas.** São as faces diferentes daquela por onde o item entrou que estão abertas e cujo vizinho aceita o item (as duas respostas vêm de quem chama a regra). Entre várias, a escolha é sorteada com chance igual: o sorteio dá uma posição na lista das saídas, na ordem baixo, cima, norte, sul, oeste, leste.
- **Sem saída.** O item cai no chão no centro do cano.
- **Na borda.** Quando o item passa da borda da face de saída, o cano o entrega com a face e a velocidade; quem chama decide o que há ali (outro cano, um inventário, nada). O pedaço que ele andou além da borda segue com ele para o próximo cano.

Exemplo: um item entra na velocidade normal pela face oeste de um cano reto, exatamente na borda. Ele anda 0,01 por tique; no 49º tique está a 0,49, a menos de 0,0101 do centro, e é posto no centro (0,5). Do 50º tique em diante anda até passar de 1,0, o que acontece no 100º tique. Atravessar um cano reto leva 100 tiques, ou 5 segundos.

Para quem desenha o cano: o lugar do item dentro do bloco (x, y e z de 0 a 1) sai dos campos que o cano guarda de cada item (a face de entrada, a saída depois de escolhida e a distância andada). O lugar é o ponto na linha do piso; no original o item desenhado sobe acima desse ponto (0,25 para um bloco, 0,1 para um item plano).

Código: `ItemPipeRule` (os itens de um cano e o tique deles), `TravelingItem` (o que o cano guarda de cada item e o lugar dele no bloco).

### Limites

Os dois valores do modpack (seção "Valores do modpack") agem no momento em que um item entra no cano, não no tique de movimento: logo depois de entrar, se o cano passa de 32 itens, ele junta os iguais; se depois disso ainda passa de 100, ele estoura.

- **Juntar.** Na ordem em que os itens entraram, cada item absorve os itens seguintes iguais a ele enquanto a soma ficar **abaixo** da pilha cheia. Duas pilhas que somam exatamente uma pilha cheia (40 + 24 = 64) não se juntam; 40 + 23 = 63 se junta. "Igual" é a resposta de quem chama a regra (o mesmo item). Um item com dados de outro mod só se junta a outro que vai pelo mesmo caminho (seção "Canos de outros mods").
- **Estourar.** Mais de 100 itens depois de juntar: no mundo, uma explosão de raio 1 no cano, que destrói o que ele leva.
- **Cano quebrado.** Antes de soltar os itens no chão, o cano também junta os iguais.

Exemplos: 33 itens soltos de pedregulho, um de cada vez, viram uma única pilha de 33 quando entra o 33º. 33 pilhas de 16 pedregulhos viram 11 pilhas de 48: cada pilha absorve as duas seguintes e para, porque a quarta faria 64. 33 itens todos diferentes continuam 33. Com 100 itens diferentes o cano aguenta; o 101º diferente faz estourar.

### Pedra

Um item acima da velocidade normal perde só 0,005 ao entrar num cano de pedra (metade do cano comum), sem ficar abaixo do normal. Exemplo: um item a 0,2 sai do 1º cano de pedra a 0,195, do 5º a 0,175; leva 39 canos de pedra para voltar ao normal, contra 19 canos comuns.

### Ouro

Com sinal de redstone no momento em que o item entra, o cano de ouro põe o item a 20 vezes a velocidade normal (0,2 bloco por tique), qualquer que fosse a velocidade dele. Sem sinal, é um cano comum: tira 0,01 do item rápido e deixa no normal o item normal; não acelera nada.

Exemplo: um item normal entra num cano de ouro com sinal e passa a 0,2. Ele chega ao centro no 2º tique e passa da borda no 5º: atravessa o cano em 5 tiques, contra 100 de um cano comum. No cano comum seguinte cai para 0,19 e segue perdendo 0,01 por cano.

### Ferro

O cano de ferro tem uma única saída aberta, a face para onde aponta (seção seguinte). Se essa saída não pode levar o item, e só nesse caso, o item volta pela face por onde entrou, se o vizinho desse lado o aceitar; se nem isso, cai no centro. Nos outros canos o caminho de volta nunca é saída.

### Madeira e ferro: a face de origem

Os canos de madeira e de ferro apontam para uma face; o bloco guarda essa face no seu estado. Quem chama a regra diz quais faces valem; a regra escolhe a próxima.

- **Ferro.** Vale a face cujo vizinho recebe itens (ou líquidos) e não é um cano de madeira. Ao ser colocado, o cano aponta para a primeira face válida contando de norte: norte, sul, oeste, leste, baixo, cima. Sem nenhuma válida, aponta para cima. Num clique de chave inglesa e **a cada mudança do sinal de redstone, ao ligar e ao desligar**, passa para a próxima face válida depois da atual, na ordem baixo, cima, norte, sul, oeste, leste e de volta ao começo; a própria face atual é a última tentada. Sem nenhuma válida, fica onde está.
- **Madeira.** Vale a face cujo vizinho é um bloco de onde o cano pode puxar (inventário ou tanque) e não é um cano. Num clique de chave inglesa, passa para a próxima face válida depois da atual, na mesma ordem (a própria face por último). Quando a face atual deixa de valer (ao carregar o bloco ou quando um vizinho muda), escolhe de novo do mesmo jeito. Sem nenhuma válida, não aponta para nada; de "nada", a contagem começa por cima.

Exemplo: um cano de ferro apontado para leste, com vizinhos que valem ao sul e a oeste. Um clique leva a sul (depois de leste vem baixo, cima, norte, que não valem); outro, a oeste; outro, de volta a sul.

Código: `ItemPipeRule.enteringSpeed` (pedra, ouro e os outros), `PipeTarget` (a face de origem: `ironPlaced`, `ironNext`, `woodNext`, `woodKeep`).

### Madeira: extração

O cano de madeira de itens puxa só do bloco da face para onde aponta (seção anterior), e só com MJ de um motor. Ele trabalha em todo tique em que o reservatório tem pelo menos 1 MJ (o mínimo de ativação; números na tabela "Reservatório de MJ").

- **Um trabalho.** Do primeiro espaço do bloco que não está vazio, o cano tira tantos itens quanto o menor entre a pilha desse espaço e o MJ guardado, e gasta esse MJ. Conta só item inteiro: com 8,5 MJ saem 8 itens, e os 8,5 MJ são gastos.
- **Bloco vazio.** O cano só pergunta e não gasta nada.
- **Depois do trabalho.** A perda de 64 MJ do mesmo tique esvazia o reservatório; nada sobra para o tique seguinte. Por isso o número de itens por vez é o MJ de uma batida do motor: o motor de redstone (1 MJ) tira um item; uma batida de 8 MJ tira até 8.
- **Onde entra o item.** O item tirado entra no cano pela face de onde veio, na borda, na velocidade normal.
- **Mesa de trabalho automática.** Puxando dela, o trabalho é uma receita inteira (o resultado todo, por exemplo 4 tábuas de um tronco), feita como a mesa faz para um cano, e não gasta MJ: o reservatório só precisa ter o mínimo de ativação, e a perda o esvazia como sempre. Sem receita para dar, nada sai. Era assim no 1.2.5, onde o cano de madeira pedia o item a esse tipo de inventário sem cobrar energia.
- **Blocos excluídos.** O original deixava a configuração excluir blocos da extração; a lista do modpack é vazia, então aqui não há exclusão.

Exemplos (o reservatório recebe o MJ e o tique corre): 1 MJ e uma pilha de 64 tiram 1 item e o reservatório fica vazio. 8 MJ tiram 8. 8 MJ e uma pilha de 3 tiram 3; sobram 5 MJ depois do trabalho, e a perda os leva. Com o bloco vazio, nada sai, nada é gasto, e a perda esvazia o reservatório do mesmo jeito. Abaixo de 1 MJ o cano não trabalha.

Código: `WoodExtraction` (o trabalho e o tique; o bloco entra como `WoodExtraction.Source`); a mesa de trabalho automática responde por `WoodSpecialSource`, perguntada antes, em `ItemPipeBlockEntity.woodTick`.

### Diamante

A tela do cano de diamante tem seis fileiras de nove espaços de filtro, uma fileira por face, de cima para baixo: baixo, cima, norte, sul, oeste, leste.

- **Escolha.** Entre as saídas abertas (seção "Itens no cano"), ganham as faces cuja fileira tem o item. Se nenhuma fileira das saídas abertas tem o item, a escolha fica entre as saídas cuja fileira está vazia. Uma fileira que só tem outros itens fica fechada para ele. Se não sobra nenhuma saída, o item cai no centro.
- **Peso.** Uma face entra na lista uma vez para cada espaço da sua fileira que tem o item, e o sorteio do cano é feito sobre essa lista. Uma fileira com o item em dois espaços tem o dobro da chance. Exemplo: o pedregulho está em dois espaços da fileira de cima e em um da de leste; a lista é cima, cima, leste, e o item vai para cima 2 vezes em 3.
- **Mesmo item.** A comparação é só pelo item, sem olhar o dano de um item que se gasta. Na 1.2.5 o filtro comparava também o "valor de dano" dos itens que não se gastam, porque ali ficavam as variantes (as cores da lã, por exemplo); hoje cada variante é um item separado, então comparar o item basta e dá o mesmo resultado.
- **Espaços fantasmas.** Mostrar um item num espaço guarda uma cópia de um item só; nada sai do inventário do jogador. Clicar com a mão vazia limpa o espaço. Quando o cano quebra, os filtros não caem no chão.
- **Velocidade.** O cano de diamante muda a velocidade do item como um cano comum (perde 0,01).
- **Com portão.** A tela do filtro abre com a mão vazia ou com a chave inglesa. Num cano de diamante que tem portão, o clique com a mão vazia ou com qualquer outro item vai para o portão; o filtro passa a abrir só com a chave inglesa, como no original.

Código: `DiamondFilter` (os 54 espaços e `narrow`, que estreita as saídas; quem chama diz o que é "mesmo item").

### Obsidiana

O cano de obsidiana só funciona com exatamente uma ligação; a face oposta a ela é a face aberta, e é por ela que ele suga. Sem ligação ou com mais de uma, não suga nada. A ligação que conta é a desenhada (seção "Ligação que funciona e ligação desenhada"): o motor que alimenta o cano recusa o braço e não conta, como no 1.2.5. Ele trabalha em todo tique em que o reservatório tem pelo menos 1 MJ (números na tabela "Reservatório de MJ"; perde 1 MJ por tique).

- **Um trabalho.** O cano procura, à frente da face aberta, na caixa de distância 1, depois 2, 3 e 4, e para na primeira captura. Pega itens soltos no chão e flechas. Sem captura em nenhuma distância, gasta 1 MJ.
- **Custo.** Cada item custa em MJ a sua distância. Para capturar a uma distância, o reservatório precisa ter pelo menos essa distância em MJ. Se ele não paga a pilha inteira, gasta todo o MJ que tem e leva os itens inteiros que esse MJ paga; o resto da pilha fica no chão. Uma flecha custa a distância e vira um item de flecha.
- **Encostado.** Um item que toca o cano entra de graça, inteiro.
- **Memória.** O cano lembra os últimos 32 itens que ele mesmo deixou cair (sem saída, ou na ponta) e não os pega de volta; o 33º empurra o mais antigo para fora da memória.
- **Como entra.** O item sugado entra pelo centro do cano, vindo da face aberta, com metade da velocidade com que voava menos 0,05, nunca abaixo do normal; a flecha entra na velocidade normal.
- **Carrinho com baú.** Na distância 1, um carrinho de mina com baú dá um item por trabalho: o cano tira 1 item do primeiro espaço ocupado e gasta 1 MJ; o item então é sugado como um item no chão à distância 1, por mais 1 MJ. Com menos de 2 MJ guardados, o item sai do carrinho mas fica no chão ao lado dele.

Exemplos de custo: com 64 MJ, uma pilha de 10 a distância 1 custa 10 MJ e sobram 54; a distância 4 custa 40 e sobram 24. Com 5 MJ, a distância 2, uma pilha de 64 dá 2 itens e os 5 MJ se gastam. Com 1,5 MJ nada é capturado a distância 2.

**A caixa.** Para a distância d, a caixa tem um bloco de espessura na direção da face aberta, começando d blocos à frente do cano, e se estende d blocos para cada lado nas outras duas direções (largura 2d + 1). Com o cano no bloco (0, 0, 0) e os cantos em coordenadas de bloco:

| Face aberta | x | y | z |
|---|---|---|---|
| leste (x+) | d a d + 1 | −d a d + 1 | −d a d + 1 |
| oeste (x−) | −d a 1 − d | −d a d + 1 | −d a d + 1 |
| cima (y+) | −d a d + 1 | d a d + 1 | −d a d + 1 |
| baixo (y−) | −d a d + 1 | −d a 1 − d | −d a d + 1 |
| sul (z+) | −d a d + 1 | −d a d + 1 | d a d + 1 |
| norte (z−) | −d a d + 1 | −d a d + 1 | −d a 1 − d |

Exemplos, um por eixo: aberto a leste, d = 2: x de 2 a 3, y e z de −2 a 3 (o bloco a 2 de distância e dois para cada lado). Aberto para cima, d = 1: y de 1 a 2, x e z de −1 a 2. Aberto ao norte, d = 3: z de −3 a −2, x e y de −3 a 4.

Código: `ObsidianSuction` (`openFace`, `box`, `canSuck`, `suck`, `suckArrow`, `idle`, `entrySpeed` e `Memory`).

### Listrado

O cano listrado trabalha pela face aberta: a oposta à sua única ligação. Como no obsidiana, a ligação que conta é a desenhada (o motor que o alimenta não conta); sem ligação ou com mais de uma, não há face aberta. O reservatório guarda só 1 MJ e perde 1 MJ por tique (tabela "Reservatório de MJ").

- **Quebra.** Em todo tique em que o reservatório tem 1 MJ, o cano gasta esse 1 MJ e, se tem face aberta, quebra o bloco logo à frente dela: o que o bloco solta quebrado sem ferramenta entra no cano pelo centro, vindo da face aberta, na velocidade normal, e o lugar vira ar. Sem face aberta, o MJ se gasta do mesmo jeito. O cano deixa em paz o ar, os blocos de líquido e os blocos inquebráveis (a rocha-mãe, por exemplo).
- **Ponta.** Um item que cai do cano (chegou ao centro sem saída, ou passou da borda sem nada do outro lado) é usado no mundo como um jogador usaria, no bloco à frente na direção em que andava: se esse espaço está vazio, o uso mira a face de cima do bloco logo abaixo dele (um bloco é colocado no espaço vazio, uma semente é plantada na terra arada); se não, mira a face de cima do próprio bloco. Um bloco colocado fica sempre no espaço à frente, mesmo com ar embaixo dele. O que sobra da pilha, ou um item que não tem uso, cai no chão.
- **Troca de cano.** Um item de cano de transporte de itens (os sete outros; nunca o próprio listrado) que passa pelo centro troca o cano listrado por um cano daquele tipo, que fica com todos os itens que ele levava; um item da pilha de canos é gasto e o resto segue. Se o item de cano caiu (a ponta aberta), além da troca um novo cano listrado é posto à frente, usado como na ponta: a linha cresce um bloco a cada item de cano que chega. Um item de cano de líquido, de energia ou de estrutura não troca nada: é usado no mundo como um item qualquer.

Código: o cano listrado não tem regra pura; tudo está na entidade de bloco dos canos de itens (`ItemPipeBlockEntity`).

## Canos de outros mods

Os canos do Logistics Pipes eram, no original, canos de itens do BuildCraft como os outros, e se ligavam a qualquer cano de itens. Para isso há um 18º tipo em `PipeKind`, `LOGISTICS_PIPE` (leva itens, material `LOGISTICS`, sem reservatório de MJ). Todos os canos do Logistics Pipes respondem esse mesmo tipo; o que diferencia um do outro é do próprio mod.

- **Ligação.** Ele se liga a todos os canos de itens, a outro do mesmo tipo inclusive, e a nenhum cano de líquidos, de energia ou de estrutura. O material dele não recusa nenhum outro, então um cano do Logistics Pipes entre um de pedra e um de pedregulho se liga aos dois.
- **Fora das listas do BuildCraft.** O BuildCraft não registra bloco nem item para esse tipo: `logistics_pipe` não é o id de nenhum bloco ou item. `PipeKind.buildcraft()` é a lista dos 17 canos da tabela, na mesma ordem, e é ela que o registro, a aba criativa e os dados gerados (modelos, saques) do BuildCraft percorrem, nunca `PipeKind.values()`. Pedir o bloco ou o item do 18º tipo a `BuildCraftTransport` é erro de programação e lança exceção.
- **Itens com dados próprios.** Um item em viagem pode levar dados do outro mod (`TravelingItem.tag`). Quando o cano junta os iguais, são os próprios dados que dizem se dois itens podem virar um (`TravelingItem.JoinableTag`); o primeiro fica com os dados dele. Dados que não respondem a isso, ou um item com dados e outro sem, nunca se juntam. Os do Logistics Pipes deixam juntar itens com o mesmo destino, o mesmo modo de transporte e a mesma marca de não esperar, venham de que cano vierem. É uma diferença para o original, que juntava também itens de destinos diferentes e mandava todos para o destino do primeiro. Os dados são salvos com o item no filho opcional `routing`, também dentro de um cano comum do BuildCraft; sem esse filho, o item carrega como antes.
- **Rota, espera e entrega.** O cano de outro mod pode decidir a saída, a velocidade de entrada, segurar o item ou ficar com ele antes da entrega num inventário (`ItemPipeRule.Routing` e os métodos `held` e `arrived` de `ItemPipeBlockEntity`). Os 17 canos não usam nada disso.
- **Cano listrado.** Ele coloca o bloco do próprio item de cano que recebe, então um cano do Logistics Pipes vira o cano certo.

O desenho segue a mesma ideia: um cano de itens de outro mod usa o desenho dos canos de itens do BuildCraft (os itens andando por dentro, os fios e o portão) e pode acrescentar caixas com textura próprias, desenhadas depois das do portão. Os 17 canos do BuildCraft não acrescentam nenhuma. Código: `ItemPipeRenderer.extraParts`, que devolve uma lista de `PipeOverlayRenderer.Part` (a textura e os limites da caixa, em blocos).

## Valores do modpack

Da configuração do BuildCraft no modpack:

- **No máximo 100 itens num cano.** Um cano com mais que isso explode e os itens se perdem.
- **Agrupar acima de 32.** Quando um cano passa de 32 itens, os itens iguais dentro dele são juntados em pilhas.
- **Os canos nem sempre ligam.** As regras de ligação (seção "Conexões") valem; o modpack não as desliga.

## Receitas

Todas na bancada.

- **Canos de itens:** na fileira do meio, material, vidro, material; dá 8 canos. Madeira: tábuas (de qualquer madeira). Pedregulho: pedregulho. Pedra: pedra. Ferro: barra de ferro. Ouro: barra de ouro. Diamante: diamante. Obsidiana: obsidiana. Listras: bolsa de tinta, vidro, corante amarelo.
- **Impermeabilizante** (um item): um corante verde dá 1.
- **Canos de líquidos:** impermeabilizante em cima de um cano de itens do mesmo material dá 1 cano de líquido (madeira, pedregulho, pedra, ferro, ouro).
- **Canos de energia:** redstone em cima de um cano de itens do mesmo material dá 1 cano de energia (madeira, pedra, ouro).
- **Cano de estrutura:** cascalho em cima do cano de itens de pedregulho dá 1.

## Diferenças do 1.2.5

Decisões do dono do projeto para esta execução:

1. ~~**Sem fios nem portões.**~~ Feitos na execução `bc-builders-gates`: os fios coloridos (vermelho, azul, verde, amarelo), os portões e as ações e gatilhos que eles usam estão em `buildcraft-portoes.md`.
2. **O cano enche um bloco pelas faces que o bloco tem hoje.** Um cano entrega itens a um inventário pela API de transferência do Fabric, como um funil: cada bloco decide o que aceita em cada face. Na 1.2.5 o BuildCraft decidia por conta própria; na fornalha, por exemplo, a face de cima era a entrada, a de baixo o combustível e as laterais nada. Hoje a fornalha recebe combustível pelas laterais e não por baixo, então **um cano embaixo da fornalha não a alimenta mais**.
3. **O cano listrado não quebra rocha-mãe nem apaga líquido.** Na 1.2.5 ele quebrava qualquer bloco à frente: a rocha-mãe e os outros blocos inquebráveis sumiam, e um bloco de água ou de lava era apagado sem soltar nada. Aqui ele deixa em paz o ar, os líquidos e os blocos inquebráveis.
4. **Só os canos de itens trocam o cano listrado.** Na 1.2.5 um item de cano de líquido, de energia ou de estrutura que chegava ao centro do cano listrado derrubava o jogo (a troca supunha um cano de itens). Aqui só os sete outros canos de itens trocam; os outros itens de cano são usados no mundo como um item qualquer.
