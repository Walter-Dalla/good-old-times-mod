# Logistics Pipes: transporte

Como um item anda pela rede logística: o que ele sabe do próprio caminho, quem o recebe quando ele não tem destino, o que cada tubo logístico decide quando o item chega ao centro e o que acontece quando ele não pode seguir. O índice do mod e o vocabulário comum estão em `logistics-pipes.md`; a rede e o custo das rotas, em `logistics-pipes-roteamento.md`.

Lido em `.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/buildcraft/`: `logisticspipes/RouteLayer.java`, `logisticspipes/PipeTransportLayer.java`, `logisticspipes/ChassiTransportLayer.java`, `krapht/PipeTransportLogistics.java`, `krapht/routing/RoutedEntityItem.java`, `krapht/logistics/LogisticsManagerV2.java`.

No código: pacote `com.goodoldtimes.logisticspipes.routing` (`RoutedTag`, `SinkChooser`, `RouteDecision`, `TransitRule`).

## Item roteado

Um item vira roteado no primeiro tubo logístico cujo centro ele alcança, ou já nasce roteado quando um tubo logístico o envia. Ele carrega:

- **origem**: o tubo logístico que o enviou, ou o último que procurou um destino para ele;
- **destino**: o tubo logístico para onde vai;
- **modo**: por que está viajando (`UNKNOWN`, `DEFAULT`, `PASSIVE`, `ACTIVE`). Começa em `UNKNOWN`; quem envia por causa de um pedido marca `ACTIVE`;
- **não esperar**: quando marcado, o item sem saída cai em vez de esperar no tubo.

Os tubos comuns do BuildCraft levam esses dados sem mexer neles.

**Diferença do original:** lá esses dados se perdiam ao recarregar o mundo, e o item voltava a ser um item sem dono. Aqui eles são salvos junto com o item, também dentro dos tubos comuns (decisão do dono em 2026-12-14).

## Escolha do destino

O tubo logístico pergunta a todos os tubos que alcança, do mais próximo para o mais distante, começando por si mesmo. Um tubo desligado não é considerado, nem um que responde que não quer o item.

1. Vence a classe de prioridade mais alta, não importa a distância. Da mais baixa para a mais alta: `DEFAULT_ROUTE`, `TERMINUS`, `ITEM_SINK`, `PASSIVE_SUPPLIER`.
2. Na mesma classe, vence o mais próximo.

O escolhido vira o destino, e o tubo que escolheu vira a origem. O modo passa a ser `DEFAULT` quando o destino aceita o item só por ser rota padrão, e `PASSIVE` nos outros casos. Se ninguém quer o item, ele fica sem destino e mantém o modo que tinha.

O original ainda compara, dentro da mesma classe, uma segunda prioridade numérica. Nenhum módulo da 0.2.5B a preenche, então ela vale sempre zero e nunca decide; não foi recriada. Pelo mesmo motivo não foi recriada a marca "passivo" da resposta: todos os módulos que aceitam itens a ligam.

## Decisão no centro do cano

Quando o item chega ao centro de um tubo logístico, nesta ordem:

1. **Sem destino, com origem:** não há saída. Nenhum tubo é consultado nesta passagem. É o caso do recipiente vazio que o fornecedor de líquidos devolve à rede.
2. **Sem destino e sem origem:** o tubo escolhe um destino.
3. **Com um destino que não se alcança mais:** o tubo escolhe outro destino.
4. **O destino é este tubo:**
   - se o tubo ainda quer o item, ele é entregue (ver Chegada) e fica marcado para não esperar mais;
   - se não quer mais, o tubo escolhe outro destino, deixando a si mesmo de fora. Isso acontece uma vez só por passagem. Só os chassis recusam um item que já chegou; os outros tubos sempre o aceitam.
5. **O destino é outro tubo:** o item sai pela face da rota até ele.

Se depois disso o item continua sem destino ou sem rota, não há saída. A regra é uma só, qualquer que seja o passo que terminou assim: o item espera no tubo, ou cai se estiver marcado para não esperar.

## Velocidade

Um tubo logístico nunca deixa um item mais lento. Ao entrar e ao seguir do centro, a velocidade do item passa a ser a maior entre a que ele trazia e a mínima do seu modo, que é a velocidade normal de um tubo (0,01 bloco por tick) multiplicada pelo impulso:

| Modo | Impulso | Velocidade mínima (blocos por tick) |
|---|---|---|
| `UNKNOWN` | 1 | 0,01 |
| `DEFAULT` | 10 | 0,1 |
| `PASSIVE` | 20 | 0,2 |
| `ACTIVE` | 30 | 0,3 |

Nos tubos comuns entre dois tubos logísticos vale a regra do BuildCraft, que vai freando o item.

## Espera no cano

Todo item que não acha saída espera uma vez dentro do tubo, também o que tem origem mas não tem destino.

- A espera dura 40 ticks. O item some do tubo enquanto espera, mas a pilha continua guardada nele.
- No fim, a pilha entra de novo no mesmo tubo, por cima, como um item novo: sem origem, sem destino, no modo `UNKNOWN` e marcada para não esperar. Por não ter origem, ela é oferecida aos tubos da rede quando chega ao centro.
- Se ainda assim ninguém a quer, ela cai. A velocidade da queda é no máximo cinco vezes a normal (0,05), para o item não voar longe.

As pilhas em espera são salvas com o tubo. O tempo já esperado não é: ao recarregar, cada uma espera os 40 ticks inteiros, como no original. Quebrar o tubo solta as pilhas.

## Chegada

O item entregue sai do tubo de destino por uma face sorteada:

1. entre as faces ligadas a algo que não é um tubo (o inventário ao lado);
2. se não há nenhuma, entre as faces ligadas que não levam a outro tubo logístico;
3. se também não há, o item cai. Ele não espera, porque a entrega já o marcou.

Os chassis não sorteiam: entregam sempre na face para onde apontam.
