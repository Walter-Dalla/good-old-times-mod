# Equivalent Exchange 2: armazenamento

O que o baú alquímico e a bolsa alquímica do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP) fazem com o próprio conteúdo. As regras são as mesmas nos dois e ficam em `com.goodoldtimes.ee2.storage`, sem nenhuma classe do jogo. `StorageAdapter`, no mesmo pacote, é o único que as aplica às pilhas de verdade; o baú e a bolsa só o chamam.

## Efeitos

Um efeito fica ligado enquanto o item que o liga está num dos 104 espaços visíveis (`StorageEffects`).

| Item | Repara | Condensa | Atrai |
|---|---|---|---|
| Talisman of Repair | sim | | |
| Gem of Eternal Density | | sim | |
| Black Hole Band | | | sim |
| Void Ring | | sim | sim |

- O EMC da condensação fica guardado na gema ou no anel. Com mais de um, vale o último na ordem dos espaços.
- Toda gema, todo Void Ring e toda Black Hole Band do armazenamento passam ao estado ativo, não só o que guarda o EMC. O talismã não tem estado ativo.
- Ordem em cada tick: no baú, tampa, reparo, atração e condensação; na bolsa, reparo, condensação e atração.

## Os quatro itens

Aqui está o que fazem dentro de um baú ou de uma bolsa; o que fazem no inventário do jogador, e como se ligam e desligam, está em `equivalent-exchange-2-aneis.md`. Não empilham. A gema, a Black Hole Band e o Void Ring têm uma segunda textura, que aparece enquanto estão ativos. A tabela que gera registro, nomes, receitas e testes é `tools/tables/ee2-passive.json`.

| Resultado | Receita |
|---|---|
| Talisman of Repair | pós de covalência baixa, média e alta numa fileira; linha, papel, linha; os três pós na ordem inversa. A versão espelhada também vale |
| Gem of Eternal Density | diamante nos quatro cantos; no meio, ou Dark Matter no centro e nos lados com obsidiana em cima e embaixo, ou diamante no centro com Dark Matter em cima e embaixo e obsidiana nos lados |
| Black Hole Band | uma fileira de linha; Dark Matter, Iron Band, Dark Matter; outra fileira de linha |
| Void Ring | sem forma: uma Black Hole Band e uma Gem of Eternal Density, as duas desligadas, e duas Red Matter |

Nenhum dos ingredientes fica na bancada. No original, só a pedra filosofal, o Evertide, o Volcanite e três anéis (Harvest, Zero e Arcane) ficam. O Void Ring, portanto, consome o anel e a gema, e o EMC guardado na gema se perde, como no original.

A receita só aceita a gema e o anel (Black Hole Band) desligados, como no original (`EEMaps.java:1296` e `1391`, sem um dano escrito, só aceitam o item de dano 0, que é o desligado). Uma gema desligada que ainda lembra o que faz também serve. Um item que saiu ativo de um baú precisa ser desligado antes: `equivalent-exchange-2-aneis.md`.

## Baú alquímico

O bloco `good-old-times:alchemical_chest` (`AlchemicalChestBlock`, `AlchemicalChestBlockEntity`) tem 104 espaços, em 8 fileiras de 13, e cada um aceita qualquer item.

- **Receita:** pós de covalência baixa, média e alta; pedra, diamante, pedra; lingote de ferro, baú, lingote de ferro.
- **Bloco:** dureza 1,5 e nenhuma resistência a explosões, porque o original nunca a define. Só cai com picareta. Ocupa o bloco inteiro para quem anda ou clica, mas nada se prende a ele, como tochas.
- **Frente:** fica virada para quem o colocou (propriedade `facing`).
- **Abrir:** funciona com qualquer bloco em cima, a até 8 blocos do centro. Um jogador agachado não o abre. Vários podem usá-lo ao mesmo tempo.
- **Shift-clique:** do baú vai para o jogador a partir do fim da barra rápida; do jogador vai para o baú a partir do primeiro espaço.
- **Tampa:** anda 0,1 por tick, até abrir de todo enquanto alguém usa o baú e até fechar depois. Os sons são os do baú do jogo, a meio volume: um quando ela sai do zero, o outro quando passa da metade ao fechar.
- **Quebrar:** todo o conteúdo cai, com tudo o que cada item guarda (os pontos de uma estrela de Klein, o EMC de uma gema, nomes e encantamentos).
- **Salvar:** só os itens e a frente são salvos. Os efeitos são lidos de novo do conteúdo; o contador do reparo e a tampa recomeçam do zero.
- **Canos e funis:** os 104 espaços estão abertos por todos os lados, para pôr e tirar, sem filtro. Isso vale também para o talismã, a gema e os anéis: um cano pode ligar ou desligar um efeito.

Com uma **tocha de interdição** em qualquer espaço, o baú brilha com luz 15 (propriedade `lit`; `TileAlchChest.java:249-251`, `273-276` e `822`). É só luz: dentro do baú ela não empurra ninguém. O relógio (Watch of Flowing Time) o original só anota, sem fazer nada com ele (`211-213`, `255-257`); aqui também não faz nada.

## Reparo

A cada 20 ticks, cada item danificado do armazenamento perde 1 ponto de dano, sem gastar nada (`RepairRule`).

- O primeiro reparo vem no 21º tick com o efeito ligado; os seguintes, no 41º, no 61º e assim por diante.
- Com o efeito desligado o contador para onde está. Ele não é salvo: recomeça do zero quando o armazenamento é carregado.
- Os itens carregáveis do próprio mod ficam de fora: no original, o "dano" deles era a barra de carga.

## Condensação

Itens baratos viram EMC, e o EMC vira o produto mais caro que ele paga (`CondenseRule`).

A cadeia de produtos, do mais caro ao mais barato:

| Produto | EMC |
|---|---|
| Red Matter | 466944 |
| Dark Matter | 139264 |
| Diamante | 8192 |
| Lingote de ouro | 2048 |
| Lingote de ferro | 256 |

Em cada tick:

1. Os produtos são tentados do mais caro ao mais barato, só enquanto o material mais barato do armazenamento vale menos do que o produto. Um armazenamento só com lingotes de ferro, portanto, não os transforma em ferro.
2. Para cada produto somam-se os materiais que valem menos do que ele e o EMC já guardado. O primeiro produto que essa soma paga fica com o tick, mesmo que não termine nele.
3. Até 10 itens são consumidos, um a um, na ordem dos espaços (não do mais barato ao mais caro), e o valor deles vai para o EMC guardado.
4. Se o EMC guardado já paga o produto e há lugar, uma unidade é feita e o valor é descontado. É no máximo um produto por tick.

Enquanto a soma não paga nem um lingote de ferro, nada é consumido: 10 pedregulhos ficam como estão. Com 300 pedregulhos, o lingote de ferro sai no 26º tick, sobram 4 de EMC guardados e 40 pedregulhos intactos.

Nunca são consumidos: item sem valor, estrela de Klein, Red Matter e os blocos que no original tinham uma block entity (baús, fornalha, ejetor, jukebox, mesa de encantamentos e outros). Quem decide é o bloco da 1.2.5, não o de hoje (`TileAlchChest.java:438-455`):

- o bloco musical, o bloco de Dark Matter e o de Red Matter são poupados, embora hoje não tenham block entity;
- a placa de carvalho é consumida, embora hoje tenha: na 1.2.5 ela era um item comum.

Com o armazenamento cheio, o consumo continua: até 10 materiais por tick viram EMC guardado, embora nenhum produto saia. Nada se perde; o EMC paga os produtos assim que houver um espaço.

## Atração

Itens caídos no chão e as bolas de saque voam até o armazenamento e entram nele (`AttractRule`). Orbes de experiência não são atraídos: a bolsa do original os procura, mas o puxão os ignora.

As medidas partem do canto do bloco: o do baú ou, na bolsa, o do bloco em que estão os olhos do jogador que a leva. Os olhos ficam 1,62 bloco acima dos pés, porque no jogo original a altura do jogador era medida ali.

| | Baú | Bolsa |
|---|---|---|
| Procura, em cada eixo | -10 a +10 | -10 a +10 |
| Ponto para onde puxa | +0,5 em cada eixo | +0,5 em cada eixo |
| Alcance do puxão | 6 blocos | 6 blocos |
| Caixa de recolher, em cada eixo | -0,5 a +1,25 | -0,55 a +0,55 |
| Puxões por tick numa bola de saque | 2 | 1 |

- O item é recolhido quando a caixa dele, de 0,25 bloco de lado, entra na caixa de recolher: basta o centro estar a menos de 0,125 bloco dela.
- O puxão soma velocidade ao item, mais forte quanto mais perto, com o limite de 0,12 bloco por tick em cada eixo. A 5 blocos soma cerca de 0,041.
- No jogo original a posição de um item caído é o centro dele; no atual é a base. A conta usa o centro.
- A pilha entra inteira no primeiro espaço vazio ou com o mesmo item e lugar para ela toda, o que vier antes. Ela nunca é dividida.

## Correções

Pela decisão do dono de corrigir os defeitos que apagam ou prendem itens, seis pontos diferem do original:

- **Produto fora da vista.** O original tem 113 espaços e mostra 104; o que caísse num dos 9 escondidos se perdia ao recarregar o baú. Aqui só existem os 104: o produto só vai para um espaço visível; sem lugar, ele não é feito e o EMC continua guardado.
- **Pilha que não cabe.** O original apagava o item caído mesmo quando nenhum espaço o recebia. Aqui ele fica no mundo, inteiro.
- **Item no centro exato.** O puxão do original dividia por zero quando o item estava no ponto exato para onde é puxado. Aqui ele não recebe velocidade nesse caso.
- **Pilhas que não são iguais.** O original só comparava o item e o dano ao juntar pilhas. Aqui só se juntam pilhas iguais em tudo: um item com nome ou encantamento não se mistura a um simples, nem um produto novo entra numa pilha com nome.
- **Pilha maior que um espaço.** O original cortava a pilha no tamanho máximo e apagava o resto. Aqui entra o que cabe, e o resto continua no mundo.
- **Atração depois de recarregar.** O original não salvava que a atração estava ligada: depois de recarregar o mundo, o baú só voltava a atrair quando o conteúdo mudasse. Aqui ela volta sozinha.

## Bolsa alquímica

São 16 bolsas, uma por cor de corante (`AlchemyBagItem`, tabela `tools/tables/ee2-bags.json`). Cada uma abre 104 espaços iguais aos do baú, na mesma tela.

- **De quem é o conteúdo:** do jogador e da cor, não do item. Todas as bolsas vermelhas de um jogador mostram o mesmo conteúdo; a bolsa vermelha de outro jogador mostra o dele. Perder, dar ou destruir a bolsa não mexe no conteúdo: basta fazer outra da mesma cor (`AlchemyBagState`, salvo com o mundo).
- **Abrir:** clique direito, no ar ou num bloco que não faça nada por si, ou a tecla de função extra com a bolsa na mão. O título é o nome da bolsa.
- **Fechar sozinha:** a tela fecha quando o jogador deixa de levar uma bolsa daquela cor; a que está no cursor conta. No original ela nunca fechava. Quem morre com a tela aberta só a fecha ao renascer, e a pilha que estava no cursor cai no mundo.
- **Receita:** três pós de covalência alta; lã da cor, baú alquímico, lã da cor; três lãs da cor.
- **Trocar de cor:** qualquer bolsa e um corante dão a bolsa da cor do corante. O conteúdo não vai junto: o da cor antiga continua guardado com ela, e a bolsa nova mostra o que o jogador já tinha na cor nova. O nome dado à bolsa se perde, como no original.
- Não empilha.
- **Correção: a bolsa recusa bolsas da própria cor.** O original aceitava, e como a tela nunca fechava o jogador a tirava de volta. Aqui a tela fecha sem uma bolsa da cor, e a última guardada em si mesma só se recuperaria com outra. Por isso nem clique, nem shift-clique, nem troca com a barra rápida ou com a outra mão, nem a atração a põem lá dentro: ela fica onde estava. Bolsas de outras cores entram normalmente. Uma que já esteja lá dentro pode ser tirada.

### Efeitos da bolsa

O conteúdo só trabalha enquanto uma bolsa daquela cor está no inventário do jogador, com a tela aberta ou fechada (`ItemAlchemyBag.java:73-89` do original). Uma bolsa guardada num baú, caída no chão ou presa no cursor não faz nada.

- **Ordem em cada tick** (`AlchemyBagData.java:42-92`): reparo, condensação, atração. As regras são as das seções acima; muda só a ordem em relação ao baú.
- **Duas bolsas da mesma cor** no inventário fazem tudo duas vezes por tick, sobre o mesmo conteúdo: repara no dobro do ritmo, condensa até 20 materiais e puxa com o dobro da força. O original é assim, porque cada bolsa roda a sequência inteira.
- **Uma cor atrai por vez.** Entre as cores que o jogador leva e que têm uma Black Hole Band ou um Void Ring dentro, só a primeira na ordem dos corantes (branca, laranja, magenta…) atrai. As outras continuam a reparar e a condensar.
- **O que não cabe** inteiro em nenhum espaço fica no mundo. O original apagava o item (`AlchemyBagData.java:594-595`).
- **Orbes de experiência** não são puxados: o original os procura (`:518-532`), mas o puxão os ignora (`:535-536`).
- O contador do reparo é do conteúdo, não do item, e não é salvo.
- Um espectador não atrai nada.

## Bola de saque

Uma bola de saque é uma trouxa de itens caídos: em vez de muitos itens no chão, uma entidade só (`LootBallEntity`), ou um item só (`LootBallItem`), com a lista das pilhas dentro. As ferramentas de matéria soltam o item (`equivalent-exchange-2-ferramentas.md`), e as explosões do mod, a entidade. O item não aparece em nenhuma aba criativa, como no original.

**A entidade** (`EntityLootBall.java` do original):

- Mede 0,25 bloco de lado e é desenhada como um quadrado de 0,5 bloco virado para a câmera, com a figura inteira, sem girar nem balançar.
- Nasce com um pequeno salto (0,2 para cima e até 0,1 para cada lado). Cai 0,04 por tick; o atrito é 0,98 no ar e, no chão, o do bloco vezes 0,98.
- Não sofre dano. Some, com o que ainda tiver, ao completar 12000 ticks.
- O jogador que a toca recebe cada pilha que cabe inteira num espaço só (vazio, ou com o mesmo item e lugar para todas), com o som de pegar item a volume 0,2. O resto fica na bola, que só some vazia.
- Um baú ou uma bolsa que atrai a puxa e, quando ela toca a caixa de recolher, guarda pilha por pilha, com a mesma regra dos itens caídos. Se os dois estão ao alcance, o baú esvazia as bolas antes de recolher os itens, e a bolsa faz o contrário, como no original.
- Ela não se junta a outras nem passa pelas mochilas do Forestry.

**O item** guarda a lista no componente `good-old-times:ee2_loot`. Quando um jogador o toca ele se desfaz, haja ou não lugar no inventário (`core/PickupHandler.java:11-42`): cada pilha é oferecida às mochilas do Forestry, depois vai para o inventário, e o que não cabe cai ao lado do jogador. A própria bola não é oferecida às mochilas. Uma bola que chegue a um inventário por outro caminho, como um comando ou um baú, se desfaz do mesmo modo no primeiro tick ali. Se a bola cai perto de um baú ou de uma bolsa que atrai, a lista entra no armazenamento pilha por pilha.

Três defeitos do original que apagavam ou prendiam itens foram corrigidos:

- **Bola meio vazia ao recarregar.** O original criava tantos lugares quantas pilhas havia e perdia as que estavam depois disso. Aqui a lista inteira é salva.
- **Bola puxada por um armazenamento cheio.** No original, o primeiro puxão a marcava para sempre, e nenhum jogador podia mais pegá-la. Aqui a marca vale só no tick do puxão, e nem isso depois que o armazenamento tocou a bola e não conseguiu esvaziá-la.
- **Item de bola de saque recolhido por um armazenamento cheio.** O original apagava o que não cabia. Aqui o resto continua no item.

Quem esvazia a bola tira as pilhas da lista antes de entregá-las: dois que a toquem no mesmo tick não recebem a mesma pilha.
