# Logistics Pipes: transporte

Como um item anda pela rede logística: o que ele sabe do próprio caminho, quem o recebe quando ele não tem destino, o que cada cano logístico decide quando o item chega ao centro e o que acontece quando ele não pode seguir. O índice do mod e o vocabulário comum estão em `logistics-pipes.md`; a rede e o custo das rotas, em `logistics-pipes-roteamento.md`.

Lido em `.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/buildcraft/`: `logisticspipes/RouteLayer.java`, `logisticspipes/PipeTransportLayer.java`, `logisticspipes/ChassiTransportLayer.java`, `krapht/PipeTransportLogistics.java`, `krapht/routing/RoutedEntityItem.java`, `krapht/logistics/LogisticsManagerV2.java`.

No código: pacote `com.goodoldtimes.logisticspipes.routing` (`RoutedTag`, `SinkChooser`, `RouteDecision`, `TransitRule`).

## Item roteado

Um item vira roteado no primeiro cano logístico cujo centro ele alcança, ou já nasce roteado quando um cano logístico o envia. Ele carrega:

- **origem**: o cano logístico que o enviou, ou o último que procurou um destino para ele;
- **destino**: o cano logístico para onde vai;
- **modo**: por que está viajando (`UNKNOWN`, `DEFAULT`, `PASSIVE`, `ACTIVE`). Começa em `UNKNOWN`; quem envia por causa de um pedido marca `ACTIVE`;
- **não esperar**: quando marcado, o item sem saída cai em vez de esperar no cano.

Os canos comuns do BuildCraft levam esses dados sem mexer neles.

**Diferença do original:** lá esses dados se perdiam ao recarregar o mundo, e o item voltava a ser um item sem dono. Aqui eles são salvos junto com o item, também dentro dos canos comuns (decisão do dono em 2026-12-14).

## Escolha do destino

O cano logístico pergunta a todos os canos que alcança, do mais próximo para o mais distante, começando por si mesmo. Um cano desligado não é considerado, nem um que responde que não quer o item.

Um portão pode desligar um cano. O que muda num cano desligado, como no original:

- ele não é escolhido como destino e não oferece nada aos pedidos, nem o que guarda nem o que fabrica;
- um chassi para os seus módulos e recusa os itens que chegam para ele;
- o cano fornecedor não pede nada.

O resto continua: ele passa adiante o que vai para outros canos, esvazia a própria fila de envio e escolhe o destino dos itens que entram na rede por ele. As ordens que um cano já aceitou ainda são enviadas, e o fornecedor de construtor e o de líquido continuam pedindo.

1. Vence a classe de prioridade mais alta, não importa a distância. Da mais baixa para a mais alta: `DEFAULT_ROUTE`, `TERMINUS`, `ITEM_SINK`, `PASSIVE_SUPPLIER`.
2. Na mesma classe, vence o mais próximo.

O escolhido vira o destino, e o cano que escolheu vira a origem. O modo passa a ser `DEFAULT` quando o destino aceita o item só por ser rota padrão, e `PASSIVE` nos outros casos. Se ninguém quer o item, ele fica sem destino e mantém o modo que tinha.

O original ainda compara, dentro da mesma classe, uma segunda prioridade numérica. Nenhum módulo da 0.2.5B a preenche, então ela vale sempre zero e nunca decide; não foi recriada. Pelo mesmo motivo não foi recriada a marca "passivo" da resposta: todos os módulos que aceitam itens a ligam.

## Decisão no centro do cano

Quando o item chega ao centro de um cano logístico, nesta ordem:

1. **Sem destino, com origem:** não há saída. Nenhum cano é consultado nesta passagem. É o caso do recipiente vazio que o fornecedor de líquidos devolve à rede.
2. **Sem destino e sem origem:** o cano escolhe um destino.
3. **Com um destino que não se alcança mais:** o cano escolhe outro destino.
4. **O destino é este cano:**
   - se o cano ainda quer o item, ele é entregue (ver Chegada) e fica marcado para não esperar mais;
   - se não quer mais, o cano escolhe outro destino, deixando a si mesmo de fora. Isso acontece uma vez só por passagem. Só os chassis recusam um item que já chegou; os outros canos sempre o aceitam.
5. **O destino é outro cano:** o item sai pela face da rota até ele.

Se depois disso o item continua sem destino ou sem rota, não há saída. A regra é uma só, qualquer que seja o passo que terminou assim: o item espera no cano, ou cai se estiver marcado para não esperar.

## Velocidade

Um cano logístico nunca deixa um item mais lento. Ao entrar e ao seguir do centro, a velocidade do item passa a ser a maior entre a que ele trazia e a mínima do seu modo, que é a velocidade normal de um cano (0,01 bloco por tick) multiplicada pelo impulso:

| Modo | Impulso | Velocidade mínima (blocos por tick) |
|---|---|---|
| `UNKNOWN` | 1 | 0,01 |
| `DEFAULT` | 10 | 0,1 |
| `PASSIVE` | 20 | 0,2 |
| `ACTIVE` | 30 | 0,3 |

Nos canos comuns entre dois canos logísticos vale a regra do BuildCraft, que vai freando o item.

## Espera no cano

Todo item que não acha saída espera uma vez dentro do cano, também o que tem origem mas não tem destino.

- A espera dura 40 ticks. O item some do cano enquanto espera, mas a pilha continua guardada nele.
- No fim, a pilha entra de novo no mesmo cano, 0,1 bloco abaixo do centro e subindo, o que leva cerca de 10 ticks na velocidade normal; se cair depois, é jogada para cima. Ela volta como um item novo: sem origem, sem destino, no modo `UNKNOWN` e marcada para não esperar. Por não ter origem, ela é oferecida aos canos da rede quando chega ao centro.
- Se ainda assim ninguém a quer, ela cai. A velocidade da queda é no máximo cinco vezes a normal (0,05), para o item não voar longe.

As pilhas em espera são salvas com o cano. O tempo já esperado não é: ao recarregar, cada uma espera os 40 ticks inteiros, como no original. Quebrar o cano solta as pilhas.

## Chegada

O item entregue sai do cano de destino por uma face sorteada:

1. entre as faces ligadas a algo que não é um cano (o inventário ao lado);
2. se não há nenhuma, entre as faces ligadas que não levam a outro cano logístico;
3. se também não há, o item cai. Ele não espera, porque a entrega já o marcou.

Os chassis não sorteiam: entregam sempre na face para onde apontam.

## Item perdido

O cano que esperava um item é avisado quando ele não vem mais: quando um cano logístico dá outro destino ao item, ou quando o item fica em espera ou cai no centro de um cano logístico. Um item que chegou ao destino nunca conta como perdido, mesmo que depois não tenha por onde sair.

O aviso se perde em dois casos: o cano que esperava não está carregado, ou o item caiu dentro de um cano comum do BuildCraft, que não sabe do destino dele.

## Dados salvos

Cada cano logístico salva, além do que todo cano de itens do BuildCraft salva, as chaves abaixo. Todas são opcionais ao carregar, e nenhuma vai para o cliente.

| Chave | Conteúdo | Sem a chave |
|---|---|---|
| `routerId` | a identidade do cano na rede (UUID) | o cano ganha uma nova |
| `buffer` | lista das pilhas em espera; a espera recomeça do zero, com 40 ticks | nenhuma |
| `queue` | a fila de envio, na ordem (ver abaixo) | fila vazia |
| `sent`, `received`, `relayed` | os contadores de toda a vida do cano: pilhas enviadas pela fila, itens recebidos como destino (um chassi nunca os conta, como no original), pilhas de outros canos que passaram adiante | 0 |
| `logic` | os dados próprios do tipo de cano, cada um com as suas chaves | o estado inicial do tipo |

Cada entrada de `queue` tem:

- `stack`: a pilha. Uma entrada cuja pilha não se lê é pulada;
- `from`: a face do cano por onde ela entra (`down`, `up`, `north`, `south`, `west`, `east`). Ausente ou ilegível, `up`;
- `destination`: o cano de destino (UUID). Só existe quando a pilha tem destino. Se esse cano não existe mais, nada muda ao carregar: a pilha entra com ele, e o centro escolhe outro;
- `mode`: o modo de transporte. Um nome desconhecido vira `UNKNOWN`;
- `unassigned`: `true` só para a pilha enviada sem origem, que procura um destino assim que chega ao centro.

Um item em viagem, em qualquer cano de itens, guarda os dados de rota na subchave `routing` da sua entrada em `items`: `source`, `destination`, `mode` e `doNotBuffer`. Com um modo desconhecido, ou sem modo, o item carrega como um item que a rede nunca viu.

Não são salvos: os contadores da sessão e o estado desligado, que o portão diz de novo.

**Diferenças do original:** ele não salva a fila de envio, e as pilhas nela sumiam ao recarregar; aqui o trabalho continua de onde parou (decisão do dono em 2026-12-15). Por isso um cano carregado espera 20 ticks, o período de uma busca, antes de soltar a fila e de voltar a trabalhar: nesse tempo todos os canos carregados com ele publicam as suas ligações, e nada sai antes de haver rota. Um cano recém-colocado não espera.

Os itens que já estavam em viagem têm um prazo maior. Nos primeiros 100 ticks depois de carregado, um cano logístico não decide sobre um item cujo destino salvo ainda não tem rota: o item fica parado no centro, com todos os seus dados, e o cano tenta de novo a cada tick. Assim que a rota aparece ele segue. Se os 100 ticks acabam sem rota, vale a regra normal: o destino é dado como perdido e o cano escolhe outro. O prazo é maior porque os chunks de uma base grande levam alguns segundos para carregar. Um item sem destino, ou que já está no seu, é decidido na hora.
