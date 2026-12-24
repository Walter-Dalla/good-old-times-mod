# Forestry: oficina (carpinteira, umidificador, centrífuga)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`factory/MachineCarpenter.java`, `ContainerCarpenter.java`, `MachineMoistener.java`, `ContainerMoistener.java`, `MachineCentrifuge.java`, `PackagesFactory.java`; `SlotWorking.java`, `Machine.java`, `TileMachine.java` e as tabelas de `ForestryCore.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `CarpenterRule`, `MoistenerRule` e `CentrifugeRule`. Cada regra guarda os contadores e o produto à espera, e lê e muda o mundo (compartimentos, receitas, luz, sorteio) pela sua interface `Host`.

As três máquinas têm dois passos:

- **Atualização** (`update()`): todo tique, sem energia.
- **Passo de trabalho** (`work()`): roda quando o reservatório de MJ tem a ativação. Só quando o passo responde que trabalhou é que sai do reservatório exatamente a ativação.

| | Mínimo | Máximo | Ativação | Capacidade | Tanque |
|---|---|---|---|---|---|
| Carpinteira (`carpenter`) | 1 | 10 | 10 | 500 | 10000 |
| Umidificador (`moistener`) | 5 | 25 | 75 | 500 | 10000 |
| Centrífuga (`forestry_centrifuge`) | 1 | 48 | 12 | 100 | nenhum |

Um **produto à espera** é o que já foi feito e ainda não coube no compartimento de saída. Ele só entra inteiro: o compartimento tem de estar vazio, ou guardar o mesmo item com espaço para a quantidade toda.

Um **recipiente cheio** tem 1000 unidades (um balde). Ele só é despejado se as 1000 cabem no tanque; balde e garrafa deixam o recipiente vazio no lugar, lata e cápsula são gastas, uma por tique (ver `forestry-liquidos.md`).

## Carpinteira

Monta itens a partir de um desenho numa grade 3 × 3, quase sempre gastando líquido.

Compartimentos: 0 a 8 a grade, 9 a caixa, 10 o produto. Há ainda um mostrador com o produto da grade atual, que não guarda nada.

**Receita:** desenho da grade, tempo, produto, e opcionais um líquido com a quantidade e um item de caixa. A receita vale quando a grade casa com o desenho e, se ela pede caixa, o item certo está no compartimento 9.

**Atualização:**

1. Um recipiente cheio no compartimento 9 é despejado no tanque, se alguma receita da carpinteira usa aquele líquido.
2. Uma vez a cada 61 tiques (a primeira no 10º tique, depois no 71º, no 132º…), cada pilha da grade com **exatamente 1** item puxa 1 item igual de um inventário vizinho. Só contam os quatro lados (oeste, leste, norte e sul, nesta ordem), nunca o de cima nem o de baixo, e um vizinho que recebe MJ (outra máquina) é pulado.

**Passo de trabalho:**

1. Com uma montagem em andamento, o tempo cai 1. Se a grade não dá mais o mesmo produto (item e quantidade), a montagem é cancelada e o passo não gasta energia; nada foi consumido. Quando o tempo chega a 0, o produto fica à espera, o tanque perde o líquido da receita, cada pilha usada da grade perde 1, a caixa perde 1 se a receita pede caixa, e o produto tenta entrar no compartimento 10. Esse último passo só gasta energia se o produto entrou.
2. Senão, um produto à espera tenta entrar; gasta energia só quando entra.
3. Senão, com uma receita, a montagem começa (e esse passo também gasta energia) se há líquido bastante, a caixa está lá e **toda pilha usada da grade tem mais de 1 item**. Assim a grade fica como molde e a máquina para sozinha com 1 item em cada casa.

**Clique no mostrador:** com uma receita na grade, arma **uma** montagem que pode usar o último item de cada casa. A marca some quando a montagem começa.

Passo a passo: com 3 e 3 troncos e uma receita de tempo 10, o produto sai no 11º passo (um para começar, dez para contar), ou 110 MJ; a segunda montagem gasta outros 11 e deixa 1 e 1. Com o produto bloqueado, são gastos só 10 passos, e o 11º fica para quando ele couber.

**Canos e funis:** pelos lados, um item só completa uma pilha que já existe na grade, nunca ocupa uma casa vazia. Entre as casas com o mesmo item e espaço, a escolhida é a primeira, ou a última que tenha menos itens que essa primeira. Por cima e por baixo, qualquer item entra no compartimento da caixa. Sai só o produto.

## Umidificador

Apodrece trigo no escuro para umedecer outra coisa. O trigo vira palhada no caminho.

Compartimentos: 0 a 5 o estoque, 6 a 8 a reserva, 9 o de trabalho, 10 o produto (que também recebe os recipientes de água), 11 o recurso.

**Estágios do trigo** (a tabela `STAGES`):

| Item | Estágio | Tempo | Vira |
|---|---|---|---|
| `minecraft:wheat` | 0 | 300 | `good-old-times:mouldy_wheat` |
| `good-old-times:mouldy_wheat` | 1 | 600 | `good-old-times:decaying_wheat` |
| `good-old-times:decaying_wheat` | 2 | 900 | `good-old-times:mulch` |

A palhada não está na tabela: é o fim da linha.

**Receita:** um item de recurso, um produto e um tempo.

**Luz:** conta a luz do bloco de cima. Acima de 11 a máquina para e mostra o aviso de claridade (`NOT_GLOOMY`). Senão, a velocidade depende da luz:

| Luz | Velocidade |
|---|---|
| 9 a 11 | 1 |
| 7 e 8 | 2 |
| 5 e 6 | 3 |
| 0 a 4 | 4 |

**Atualização**, na ordem:

1. Um recipiente de água no compartimento 10 é despejado no tanque (mesmo com claridade demais).
2. A luz, como acima.
3. Um só destes caminhos:
   - **Umedecendo** (há tempo de trabalho restante e nenhum produto à espera): com o tanque vazio ou sem receita, para ali. Senão gasta 1 do tanque e desconta a velocidade do tempo de trabalho e do tempo de produção. Com o tempo de produção em 0 ou menos, o produto fica à espera, o recurso perde 1, o tempo de produção recomeça e o produto tenta entrar no compartimento 10.
   - **Produto à espera:** tenta entrar.
   - **Troca no compartimento de trabalho:** o item que terminou vai para a reserva já no estágio seguinte (um item fora da tabela vai como está), se ela tem lugar. Vazio o compartimento, entra nele 1 item da reserva, o de estágio mais baixo. Se deu certo, o tempo de trabalho passa a ser o do novo item.
   - **Troca na reserva**, quando a anterior não deu certo: o que na reserva está fora da tabela (a palhada pronta) vai para o estoque, e até 2 pilhas do estoque, as de estágio mais baixo, vão para a reserva.
4. O aviso final: nenhum (`OK`) com uma receita, ou falta de receita (`NO_RECIPE`). Os caminhos que param no meio não mexem no aviso.

Para achar lugar (na reserva ou no estoque), vale a última pilha igual com espaço; sem nenhuma, o primeiro compartimento vazio.

Passo a passo, um trigo no estoque até a palhada voltar ao estoque, com água e recurso à vontade:

| Luz | Tiques | Água |
|---|---|---|
| 9 | 1805 | 1800 |
| 7 | 905 | 900 |
| 5 | 605 | 600 |
| 4 ou menos | 455 | 450 |

Uma receita de tempo 5000 na velocidade 4, com uma pilha de trigo no estoque, dá o primeiro produto no tique 1268 e o segundo no tique 2535, com 1250 de água cada.

**Canos e funis:** um recipiente de água vai para o compartimento 10, por qualquer face. Por cima e por baixo, o resto entra no recurso (11). Pelos lados entra no estoque: completa pilhas iguais, e só abre uma pilha nova enquanto há **mais de 2** compartimentos de estoque vazios. Sai primeiro o que está no compartimento 10; com ele vazio, saem do estoque os itens fora da tabela.

**À mão:** todos os compartimentos aceitam qualquer item, menos o de trabalho, que não aceita nem devolve nada. Trocar o recurso à mão procura a receita na hora.

## Centrífuga

Separa um item em vários produtos, cada um com a sua chance.

Compartimentos: 0 a entrada, 1 a 9 as saídas.

**Receita:** um item de entrada, um tempo e até nove produtos, cada um com uma chance de 1 a 100.

**Atualização:** procura a receita do item da entrada. Se ela mudou, o tempo recomeça.

**Passo de trabalho:**

1. Com produtos à espera, um deles tenta entrar nas saídas, e o passo não gasta energia.
2. Sem receita ou sem tempo restante, nada.
3. O tempo cai 1. Enquanto não chega a 0, o passo só gasta energia.
4. Em 0, cada produto é sorteado: chance 100 sai sempre; abaixo disso, um sorteio de 0 a 99 tem de ser menor que a chance. A entrada perde 1, a receita é procurada de novo, o tempo recomeça e todos os produtos que cabem entram nas saídas.

Os produtos à espera entram do último sorteado para o primeiro, e o que não cabe segura os outros. Cada um vai para a primeira saída que serve, na ordem de 1 a 9: vazia, ou com o mesmo item e espaço para a quantidade toda. Uma saída vazia antes de uma pilha igual é usada primeiro.

Uma receita de tempo 20 gasta 20 passos, ou 240 MJ.

**Canos e funis:** qualquer item entra na entrada, por qualquer face, mesmo sem receita; saem os itens das saídas.

**Progresso na tela:** tempo restante × 16 ÷ tempo total, arredondado para baixo; 16 quando o total é 0. A tela desenha o que já passou (16 menos esse valor): parada, nada aparece.

## Receitas

**Das máquinas** (bancada): a carpinteira leva vidro em cima e embaixo, lingotes de bronze nas outras seis casas da borda e a máquina robusta no meio; a centrífuga é igual com lingotes de cobre; o umidificador leva engrenagens de cobre nos cantos, vidro nos quatro lados e o fermentador no meio.

**Da carpinteira** (5 nesta parte, nenhuma com caixa, todas com água):

| Produto | Desenho | Água | Tempo |
|---|---|---|---|
| 2 gravetos impregnados (`impregnated_stick`) | dois troncos, um sobre o outro | 250 | 10 |
| 4 polpas de madeira (`wood_pulp`) | um tronco | 250 | 5 |
| 1 papel | duas polpas de madeira, uma sobre a outra | 250 | 5 |
| 8 solos de pântano (`bog_earth`) | terra nos cantos, areia nos lados, palhada no meio | 1000 | 5 |
| 1 máquina endurecida (`hardened_machine`) | diamantes nos cantos, máquina robusta no meio | 5000 | 75 |

Tronco é qualquer item de `#minecraft:logs`.

**Do umidificador** (3):

| Recurso | Produto | Tempo |
|---|---|---|
| sementes de trigo | micélio | 5000 |
| pedregulho | pedregulho musgoso | 20000 |
| tijolos de pedra | tijolos de pedra musgosos | 20000 |

**Da centrífuga:** nenhuma nesta parte; todas pedem favos ou própolis.

## Campos

O que cada regra guarda, e a chave que o original usava. Os compartimentos e o reservatório de MJ são salvos pela entidade de bloco.

| Regra | Campo | Chave original |
|---|---|---|
| `CarpenterRule` | tempo restante (`craftTime`) | `PackageTime` |
| | tempo total (`totalTime`) | `PackageTotalTime` |
| | produto em montagem (`currentProduct`) | `CurrentProduct` |
| | produto à espera (`pendingProduct`) | `PendingProduct` |
| | tanque | `ResourceTank` |
| | ritmo da busca nos vizinhos, montagem armada | não salvos |
| `MoistenerRule` | tempo de trabalho restante (`burnTime`) | `BurnTime` |
| | tempo de trabalho total (`totalTime`) | `TotalTime` |
| | tempo de produção restante (`productionTime`) | `ProductionTime` |
| | tempo de produção total (`timePerItem`) | não salvo |
| | produto em andamento (`currentProduct`) | `CurrentProduct` |
| | produto à espera (`pendingProduct`) | `PendingProduct` |
| | aviso (`status`) | não salvo |
| | tanque | `ResourceTank` |
| `CentrifugeRule` | tempo restante (`productionTime`) | `ProductionTime` |
| | tempo total (`timePerItem`) | `TimePerItem` |
| | produtos à espera, na ordem (`pendingProducts`) | `PendingProducts` |

Condições que as portas lógicas do BuildCraft liam no original (os gatilhos estão em `buildcraft-portoes.md` § Gatilhos do Forestry):

- **Carpinteira:** tem trabalho quando há receita, o produto cabe na saída e a montagem poderia começar.
- **Umidificador:** pouco combustível e pouco recurso, com limites de 25 % e 10 %. O combustível é a soma do trigo nos seis compartimentos do estoque sobre 64 por compartimento vazio ou com item da tabela.
- **Centrífuga:** tem trabalho quando há receita; pouco recurso, 25 % e 10 %.

## Diferenças e manias

Manias do original mantidas, porque o jogador as via:

- **O umidificador recebe MJ e não usa.** O passo de trabalho nunca trabalha: o reservatório enche e fica lá.
- **O compartimento de trabalho do umidificador é só para ver.** À mão, nada entra e nada sai.
- **A carpinteira e o umidificador só olham a quantidade do líquido.** Um cano enche o tanque com qualquer líquido, e a máquina o gasta como se fosse o certo: 250 de lava fazem papel, e o umidificador trabalha com lava. Só o compartimento do recipiente confere o líquido (na carpinteira, um que alguma receita dela usa; no umidificador, água).
- **O último passo da carpinteira é de graça com a saída cheia,** e é cobrado quando o produto enfim entra.
- **A centrífuga aceita qualquer item,** mesmo sem receita: ele fica na entrada até alguém tirar.
- **Aviso parado do umidificador.** Sem água ou sem recurso no meio do trabalho, o último aviso continua, mesmo o de claridade depois que escureceu.
- **O recipiente de água do umidificador usa o compartimento do produto,** e o balde vazio fica lá até ser tirado.

Diferença: ao carregar o mundo, o original recomeçava do zero o item que o umidificador e a centrífuga estavam fazendo. Aqui o progresso salvo continua se a receita ainda é a mesma.

Diferença: no original a carpinteira só relia a grade com a tela aberta, e com ela fechada podia repetir uma receita com a grade já incompleta. Aqui a grade é conferida a cada passo.

Diferença: um cano do original entregava uma pilha inteira ou nada à grade e à caixa da carpinteira. Aqui vale a busca de itens do Fabric, item a item, e parte da pilha pode entrar.

Diferença: ao puxar de um vizinho, o original somava 1 à pilha da grade sem olhar o limite, e um item que não empilha podia virar uma pilha de 2. Aqui a pilha nunca passa do limite do item.

Diferença: o compartimento do produto da carpinteira e os nove de saída da centrífuga não aceitam nada à mão; os do original aceitavam qualquer item.

Diferença: a carpinteira e o umidificador esvaziam qualquer item que guarda um líquido que o compartimento aceita e dá exatamente um balde, não só os recipientes da tabela do Forestry; canos e funis põem no compartimento do produto do umidificador qualquer recipiente de água (decisão D4 do dono do projeto, 2026-12-22; regras em `forestry-liquidos.md`, § Diferenças e manias).

O clique com shift na carpinteira segue a ordem do original: completa a pilha da caixa e as da grade, depois o compartimento da caixa vazio, depois a grade.

## Feito na forestry-finish

- **Receitas da centrífuga e seda tecida:** `forestry-produtos.md`. A malha pulsante é uma receita de bancada, no mesmo documento.
- **Analisador de abelhas:** `forestry-apiario.md` § Analisador.
- **Húmus, as duas cargas e a pérola do Ender na carpinteira:** `forestry-integracoes.md`, que lista todas as receitas dela.
- **Caixa de papelão e kits de ferramentas:** `forestry-equipamento.md`. **Mochilas de nível 2:** `forestry-mochilas.md`. **Caixas:** `forestry-caixas.md`.
- **Gatilhos das portas lógicas:** `buildcraft-portoes.md`.
