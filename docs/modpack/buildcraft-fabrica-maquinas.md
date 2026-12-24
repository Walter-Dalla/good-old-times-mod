# BuildCraft: máquinas da fábrica

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-factory-3.1.5/` (o módulo da fábrica) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com o reservatório de MJ e a busca de receitas da refinaria). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código das regras: pacote `com.goodoldtimes.buildcraft.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A energia (MJ) e o reservatório estão em `buildcraft-energia.md`; os canos que ligam a estas máquinas, em `buildcraft-canos.md` e `buildcraft-canos-fluidos-energia.md`.

## O que este documento cobre

As máquinas de líquidos e de montagem do módulo da fábrica: o tanque, a bomba, a refinaria e a mesa de trabalho automática. Quantidades de líquido são dadas em unidades, 1000 por balde.

## Tanque

Regra: `TankColumn`.

Um bloco de tanque guarda até 16000 unidades (16 baldes) de um único líquido. Tanques empilhados formam uma coluna que se comporta como um tanque só:

- **Encher**, por qualquer bloco da coluna, começa pelo bloco de baixo. Um bloco aceita o que cabe quando está vazio ou guarda o mesmo líquido e passa o resto para o bloco de cima. Um bloco com outro líquido não aceita nada e não passa nada para cima; o que sobra no topo é recusado.
- **Esvaziar**, por qualquer bloco da coluna, começa pelo bloco de cima e desce enquanto ainda falta líquido para o pedido.
- **Simular** (perguntar quanto entraria ou sairia) não muda a coluna.
- Um tanque gravado sem líquido lê quantidade 0.
- Lida de fora (por exemplo, por quem mostra o conteúdo), a coluna soma as quantidades e a capacidade de todos os blocos e informa o líquido do bloco mais alto que tem algum.

Bloco: de vidro, dureza 0,5, não é um cubo inteiro (de 2/16 a 14/16 nos lados, altura inteira). A textura dos lados muda quando há outro tanque embaixo, para a coluna parecer uma peça só. O conteúdo se perde quando o bloco é quebrado.

Baldes: um balde cheio usado no tanque despeja um balde inteiro na coluna; um balde vazio usado no tanque tira um balde inteiro, só quando o esvaziamento daria pelo menos 1000 unidades.

Diferenças do 1.2.5:

- No 1.2.5 o balde cheio era esvaziado mesmo quando só parte do líquido cabia; aqui o balde só é esvaziado quando o balde inteiro cabe.
- No 1.2.5 o líquido informado ao esvaziar era o do bloco pedido, não o do bloco de onde o líquido saiu. Aqui é o do bloco mais alto que tem algum, e o esvaziamento para num bloco de outro líquido (no original ele continuava e somava o outro líquido como se fosse o primeiro). Uma coluna com dois líquidos só se forma quando um tanque vazio é posto embaixo de um tanque cheio.
- A leitura da coluna inteira no 1.2.5 podia informar o líquido de um bloco de baixo numa coluna com dois líquidos; aqui é sempre o do bloco mais alto com algum.

## Refinaria

Regras: `RefineryRule` e `RefineryRecipe`.

A refinaria tem três compartimentos de 4000 unidades: duas entradas e o resultado. Cada entrada tem um filtro de líquido.

- **Encher.** Sem nenhum filtro, a primeira entrada recebe primeiro e a segunda recebe o resto; um compartimento aceita o próprio líquido, ou qualquer um quando está vazio. Com algum filtro, só recebem os compartimentos cujo filtro é aquele líquido.
- **Tirar.** Só do compartimento do resultado.
- **Receita.** Um compartimento com 0 unidades conta como vazio. Qualquer das entradas pode ter o primeiro líquido da receita. Uma receita de duas entradas precisa do segundo líquido na outra entrada; uma receita de uma entrada precisa da outra entrada vazia ou com o mesmo líquido, então óleo ao lado de água não acha receita.
- **Receitas.** Há duas, na tabela abaixo, cada uma com um lote por tique no máximo. A lista é uma lista Java, não um tipo de receita do jogo: no pacote, só o BuildCraft e o Forestry registram receita de refinaria.

| Entrada | Resultado | MJ por lote | Intervalo | De |
|---|---|---|---|---|
| 1 de óleo | 1 de combustível | 10 | 1 tique | BuildCraft |
| 4 de biomassa | 1 de biocombustível | 10 | 1 tique | Forestry |

Biomassa que não completa um lote (menos de 4 unidades) fica na entrada: a receita continua achada e a refinaria ativa, mas nada é feito e nenhum MJ é gasto.

Energia: o reservatório recebe no mínimo e no máximo 25 MJ por vez, ativa com 25 e guarda até 1000. A refinaria nunca perde MJ com o tempo (no 1.2.5 o tique dela não passava pela atualização do reservatório, onde a perda acontece). Pede 25 MJ aos canos de energia enquanto está ativa e nada quando não está.

Um tique:

1. Procura a receita. Sem receita, ou com o resultado guardando outro líquido, ou se o resultado passaria de 4000, a refinaria fica inativa e a animação desacelera.
2. Senão fica ativa. Com o reservatório tendo pelo menos o MJ da receita, a animação acelera; quando o intervalo da receita passou desde a última vez, se as duas entradas estão presentes, gasta o MJ e, se gastou algo, tira as entradas e soma o resultado; se falta uma entrada, a animação desacelera. Com menos MJ que a receita, a animação desacelera.

Com 10 MJ por tique, 1000 tiques transformam 1000 unidades de óleo em 1000 de combustível, e 250 tiques (2500 MJ) transformam 1000 de biomassa em 250 de biocombustível.

Animação: uma velocidade (começa em 1,0) e um estágio (começa em 0), os dois gravados. Acelerar leva a velocidade a 2,0 se está abaixo disso, ou soma 0,1 enquanto não passa de 5,0; desacelerar tira 0,1 enquanto a velocidade é pelo menos 1,0, ou senão faz o estágio descer 1 até 0. Ao mudar a velocidade, o estágio avança a parte inteira de estágio mais velocidade e, passando de 300, volta a 100. No cliente, cada tique avança o estágio do mesmo jeito quando a velocidade passa de 1,0, ou o faz descer 1 até 0.

Bloco: de metal, dureza 0,5, não é um cubo inteiro, fica de frente para o jogador ao ser posto e a chave inglesa o gira. Um balde cheio usado nela enche as entradas. As partículas dela (ao quebrar ou andar em cima) são pedaços do topo da grama, em cinza, como no original, que não dava textura própria ao bloco. A tela "Refinery Setup" define os filtros: clicar no filtro com um balde cheio no cursor escolhe aquele líquido.

No mundo: `RefineryBlock`, `RefineryBlockEntity` e `RefineryMenu`. A chave inglesa gira a frente de oeste para sul, de sul para leste, de leste para norte e de norte para oeste. Qualquer item que guarde líquido (não só o balde) enche as entradas pelos filtros; só o servidor derrama, porque o cliente não conhece os filtros e mostraria o líquido na entrada errada; outro clique abre a tela. Na tela, clicar num filtro com qualquer outra coisa no cursor (ou com ele vazio) limpa o filtro, e o item do cursor nunca é gasto. O espaço do meio mostra o balde do líquido que a receita dos dois filtros faria, ou nada sem receita. O cliente recebe as três quantidades e a velocidade da animação quando mudam, no máximo a cada 20 tiques; o estágio da animação o cliente calcula sozinho.

Diferenças do 1.2.5:

- As marcas de quem entregou MJ envelhecem a cada tique, como nas outras máquinas (no 1.2.5 a refinaria nunca as envelhecia).
- No 1.2.5 o balde cheio era gasto mesmo quando só parte do líquido cabia nas entradas; aqui o balde só se esvazia quando as entradas recebem o balde inteiro. O clique conta como usado mesmo quando nada coube, como no original.
- Canos de itens se ligam à refinaria, como no 1.2.5, mas ela não recebe nem entrega itens.

## Bomba

Regra: `LiquidPumpRule`.

A bomba desce um tubo até o líquido que está embaixo dela, encontra as fontes desse líquido ligadas ao ponto onde o tubo chegou e tira uma de cada vez, guardando 1000 unidades por fonte, que entrega aos vizinhos.

Energia: o reservatório recebe no mínimo e no máximo 10 MJ por vez, ativa com 10 e guarda até 100, com a perda comum (`buildcraft-energia.md`). A bomba pede 10 MJ aos canos de energia sempre.

Estado: a altura do tubo (fracionária; começa na altura da bomba), a altura do alvo (começa na altura da bomba), o líquido guardado e a quantidade, e a fila de fontes por camada. A fila não é gravada: volta a ser procurada no próximo múltiplo de 100 tiques.

Um tique, nesta ordem (depois do tique do reservatório):

1. **Tubo.** Se o tubo está mais de 0,01 bloco acima do alvo, desce 0,01 e o tique acaba ali, sem entregar nada. Descer um bloco leva 100 tiques.
2. **Bombear**, só com a quantidade guardada em 0. Se a próxima célula da fila ainda é uma fonte, o líquido dela passa a ser o guardado e a bomba gasta 10 MJ (só se o reservatório entrega exatamente 10); então a célula sai da fila e do mundo (água também) e a bomba guarda 1000 unidades. Senão, quando o tempo do mundo é múltiplo de 100, a fila é esvaziada e procurada de novo a partir da célula na coluna da bomba, na altura do alvo; se continua vazia, a bomba olha para baixo a partir da célula sob ela: a primeira célula com líquido vira o alvo (e o tique acaba ali); qualquer outra célula que não seja ar encerra a busca.
3. **Entregar.** O que está guardado é oferecido aos seis vizinhos na ordem baixo, cima, norte, sul, oeste, leste; cada um fica com o que pode.

Procura: a partir da célula de partida, por todas as células do mesmo líquido (fontes ou não), para os quatro lados e para cima, nunca para baixo. Só as fontes entram na fila. Uma célula a mais de 64 blocos na horizontal da bomba (distância ao quadrado acima de 4096) é marcada, mas não entra na fila nem continua a procura. A camada mais alta é bombeada primeiro; dentro de uma camada, a célula encontrada por último sai primeiro. Cada rodada da procura visita as células encontradas na rodada anterior em ordem de x, depois z, depois y.

Bloco: de metal, dureza 5. O tubo é desenhado pelo bloco, não é uma entidade. Canos de líquido se ligam à bomba, mas um cano de madeira não puxa nada dela (no 1.2.5 a bomba não era um recipiente de líquido).

Diferenças do 1.2.5:

- O 1.2.5 conferia uma ponta da fila e retirava a outra; aqui a célula conferida é a retirada.
- O 1.2.5 acrescentava a procura nova à fila antiga, sem esvaziá-la, e uma célula que deixou de ser fonte na ponta da fila travava a bomba para sempre; aqui a fila é esvaziada antes de cada procura.
- No 1.2.5 as células achadas para os lados podiam entrar na lista da camada de cima por engano; aqui cada célula entra na camada da própria altura.

## Mesa de trabalho automática

Regra: `AutoWorkbenchRule`. As receitas e os inventários vizinhos são dados à regra por interfaces.

Os nove compartimentos guardam o padrão como itens de verdade; o compartimento do resultado mostra o que eles fabricam.

- **Inserir por cano.** Um item só entra num compartimento que já tem aquele item: um de cada vez, sempre no que tem menos (o primeiro, no empate), até os itens acabarem ou nenhum desses compartimentos ter espaço. Um item que não está no padrão é recusado.
- **Fabricar para um cano** (o padrão fica). Cada compartimento não vazio dá um item; um compartimento com exatamente 1 guarda o seu e tira um item igual de um inventário vizinho, perguntando na ordem oeste, leste, baixo, cima, norte, sul, no primeiro compartimento que tenha. Se algum compartimento não pode ser servido, ou se nenhuma receita casa, tudo o que foi tirado volta e nada é fabricado.
- **Fabricar à mão** (tirar o resultado). O mesmo, mas um compartimento com exatamente 1 dá esse item e fica vazio; nenhum vizinho é consultado.
- **Sobras.** Depois de uma fabricação, um ingrediente que deixa sobra (o balde de um balde de leite) deixa uma unidade dela no compartimento de onde foi tirado, na mesa ou no vizinho.

Bloco: de madeira, dureza 1. Não usa MJ. Um cano de madeira tira o resultado inteiro de uma fabricação a cada puxada e não gasta MJ com isso.

Diferenças do 1.2.5:

- No 1.2.5 a sobra substituía o que estava no compartimento, mesmo que ainda houvesse itens nele (que se perdiam). Aqui a sobra só ocupa o compartimento quando ele ficou vazio; senão é devolvida a quem pediu a fabricação, que a joga no mundo.
- **Ferramenta que se gasta por cano (correção).** Por cano, o 1.2.5 destruía a ferramenta de fabricação do RedPower (a trefila de diamante, a carda de lã) tirada do vizinho, tivesse os usos que tivesse: o desgaste só existia na fabricação à mão. Aqui a sobra é perguntada à pilha, à mão e por cano, e a ferramenta volta ao lugar com um uso a menos. A que volta ao vizinho já não é igual à da mesa, que não se gastou, e por isso não serve à fabricação seguinte. A pedra filosofal volta nova, e uma pedra nova na grade serve sempre. Uma pedra com modo, carga ou uso recente não é igual a uma nova: com ela na grade, por cano, a mesa fabrica uma vez, se o vizinho tiver uma igual, ou nenhuma. Guarde ali pedras novas.
- As conquistas do 1.2.5 ligadas a tirar certos itens do compartimento do resultado não são reproduzidas.
