# IndustrialCraft 2: blocos pessoais

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.ic2`; registro em `Ic2Personal`, dados em `Ic2PersonalData`, testes no mundo em `Ic2PersonalGameTests`.

Os blocos pessoais são uma família só (`PersonalBlock`): o cofre pessoal e, na mesma classe, a máquina de troca. Todos têm um dono.

## Cofre pessoal

### O bloco

- Metal, com o som de metal. **Não quebra na mão** (nem com picareta) e **resiste a explosões**: resistência 6 000 000, a mesma dos blocos indestrutíveis. Só sai do mundo pela chave inglesa.
- Colocado, vira a frente para o jogador, como as máquinas. Não tem aspecto de "ligado".
- Quebrado de outro jeito (modo criativo), solta a si mesmo, e o conteúdo se espalha como o de qualquer baú.

### O dono

- O cofre guarda o dono: o identificador da conta (UUID) e o nome. Em 1.2.5 o dono era só o nome, comparado sem diferenciar maiúsculas; aqui a comparação é pelo UUID e o nome só aparece na mensagem. Decisão desta execução: trocar de nome não faz perder o cofre.
- Um cofre novo não tem dono. **O primeiro jogador que o abre** (ou que usa a chave inglesa nele) vira o dono. Quem coloca o cofre não vira dono por colocar.
- O dono abre o cofre. Um **operador** do servidor também abre qualquer cofre e é tratado como dono em tudo (inclusive pela chave). A regra fica num ajudante só, `PersonalBlock.isOwner(jogador, dono)`, que a máquina de troca usa também.
- Qualquer outro jogador que tenta abrir recebe no chat a mensagem "This safe is owned by <nome do dono>" e o cofre não abre.
- **Agachado, o clique nunca abre** o cofre (nem para o dono).

### A tela

- 54 espaços, 9 colunas por 6 linhas, e o inventário do jogador embaixo: o mesmo arranjo do baú grande. Usamos a tela e o menu de baú grande do próprio jogo, com o título "Personal Safe" (o nome do bloco).

### Chave inglesa

- O cofre não gira com a chave (a chave não muda a frente dele).
- A chave retira o cofre **inteiro** (chance 100 %) só para o dono (ou um operador) e só **com o cofre vazio**. Com algo dentro, o dono recebe a mensagem "Empty the safe before removing it with a wrench" e nada acontece com o bloco; a chave não gasta durabilidade nem energia.
- Para outro jogador, a chave não faz nada além da mensagem de dono.
- Num cofre que ainda não tem dono, a chave conta como abrir: qualquer jogador que a usa nele vira o dono (e, com o cofre vazio, o retira na hora), mesmo sem ter sido quem o colocou. É o comportamento de 1.95b, mantido de propósito.
- Quando a chave não retira o cofre, o clique segue como um clique normal no bloco: sem estar agachado, o dono ainda abre a tela (o mesmo que em 1.2.5, onde a chave devolvia o clique para o bloco).

### Funis e canos

- Nenhum funil, cano ou outro bloco que move itens alcança o conteúdo do cofre, por nenhum lado: o cofre não mostra espaço nenhum para fora.
- Em 1.95b o cofre fechava os lados só num servidor; no jogo de um jogador só, os canos conseguiam tirar itens. Esta recriação fecha sempre, que é o que o cofre pretende.

### Receita

Bancada, em coluna: circuito eletrônico em cima, carcaça de máquina no meio, baú embaixo. Dá um cofre.

## Moeda

- Item `coin`, nome "Industrial Credit" ("Crédito industrial"). Empilha até 64. Não faz nada sozinho: é a moeda pensada para a máquina de troca.
- Em 1.95b as receitas da moeda dependiam da opção `enableCraftingCoin`; o `IC2.cfg` do modpack a deixa ligada, então as duas receitas existem e a moeda aparece no modo criativo.
- **Cunhar:** quatro lingotes de ferro refinado num quadrado 2 × 2 dão 16 moedas (qualquer lingote da etiqueta de ferro refinado).
- **Fundir de volta:** nove moedas enchendo a bancada 3 × 3 dão um lingote de ferro refinado.
- Os números fecham com perda: 4 lingotes viram 16 moedas, que voltam a ser 1 lingote (e sobram 7 moedas).

## Máquina de troca (Trade-O-Mat)

Uma loja sem lojista: o dono mostra o que quer receber e o que dá em troca, deixa a mercadoria num baú encostado, e qualquer jogador paga e leva, sem o dono estar por perto.

### Os quatro espaços

| Espaço | Nome | Para quê |
|---|---|---|
| 0 | pedido | amostra do que o cliente paga, com a quantidade de uma troca |
| 1 | oferta | amostra do que o cliente recebe, com a quantidade de uma troca |
| 2 | pagamento | onde o cliente põe o pagamento |
| 3 | mercadoria | onde sai o que o cliente comprou |

As amostras são itens de verdade que o dono deixa nos espaços 0 e 1; a quantidade de cada amostra é a quantidade de uma troca (2 moedas no pedido e 1 diamante na oferta: cada 2 moedas compram 1 diamante). Dois itens são "o mesmo" quando são o mesmo item com os mesmos dados (em 1.2.5, o mesmo id e o mesmo dano).

### A regra da troca (`TradeRule`)

A cada tick a máquina tenta trocar. Ela só tenta quando:

- pedido, oferta e pagamento estão preenchidos;
- o pagamento é o item do pedido, em quantidade pelo menos igual à do pedido;
- o espaço de mercadoria está vazio, ou tem o item da oferta com lugar para mais uma oferta inteira (o que já tem mais a quantidade da oferta não passa do tamanho da pilha).

O estoque fica num inventário encostado em qualquer uma das seis faces, com **pelo menos 18 espaços** (um baú simples tem 27). Um cofre pessoal só vale como estoque quando tem **o mesmo dono** da máquina; um cofre de outro dono é ignorado. As faces são tentadas na ordem oeste, leste, baixo, cima, norte, sul; a primeira que dá alguma troca faz a troca, e as outras ficam para o tick seguinte.

Para cada estoque, a máquina conta:

- **lugar para o pagamento**: cada espaço vazio vale uma pilha cheia do item do pedido; cada espaço com o item do pedido vale o que falta para encher a pilha;
- **mercadoria disponível**: a soma das pilhas do item da oferta;
- **lugar no espaço de mercadoria**: uma pilha cheia do item da oferta se estiver vazio, senão o que falta para encher a pilha que está lá.

O número de trocas de uma vez é o menor entre: pagamento ÷ pedido, lugar para o pagamento ÷ pedido, lugar no espaço de mercadoria ÷ oferta e mercadoria disponível ÷ oferta (divisões inteiras). Com o pagamento de várias trocas no espaço, elas acontecem todas no mesmo tick.

Quando o número passa de zero:

- o pagamento perde pedido × trocas;
- sai do estoque oferta × trocas do item da oferta (das primeiras pilhas para as últimas) e vai para o espaço de mercadoria;
- entra no estoque pedido × trocas do item do pedido, primeiro completando pilhas iguais, depois nos espaços vazios;
- o contador de trocas da máquina cresce o número de trocas;
- toca o som da máquina de troca para quem está perto.

Exemplo: pedido 2 moedas, oferta 1 diamante, 10 moedas no pagamento e um baú com só 3 diamantes: 3 trocas (o estoque limita); sobram 4 moedas no pagamento, 3 diamantes saem para o cliente e 6 moedas entram no baú. Com o baú cheio (nenhum espaço vazio e nenhuma pilha de moedas incompleta), nenhuma troca.

### O bloco

- Bloco `trade_o_mat`, da mesma família do cofre (`PersonalBlock`): metal, não quebra na mão, resiste a explosões (6 000 000), vira a frente para o jogador ao ser colocado e não gira com a chave. Quebrado de outro jeito (modo criativo), solta a si mesmo e o conteúdo se espalha.
- **Dono** como o do cofre (UUID e nome; o primeiro jogador que o usa, ou que usa a chave nele, vira o dono; operador conta como dono). Diferente do cofre, **todo mundo abre**: o dono vê a tela do dono, os outros a tela do cliente, e ninguém recebe mensagem de dono.
- **Agachado**, o clique não abre.
- **Chave inglesa**: retira a máquina inteira só para o dono (ou um operador), cheia ou vazia (em 1.95b não havia a exigência de estar vazia); para outro jogador, nada acontece e a chave não gasta nada.
- **Funis e canos**: por baixo tiram só da mercadoria (espaço 3); pelas outras cinco faces põem só no pagamento (espaço 2). Ninguém alcança as amostras.
- Guarda no mundo salvo: os quatro espaços, o dono (`owner`, `owner_name`) e o contador de trocas (`total_trades`).
- **Som**: a cada tick com troca toca uma vez o som da máquina de troca (`ic2.o_mat`), do servidor, para quem está perto.

### Receita

Bancada, duas linhas: três redstones em cima; embaixo baú, carcaça de máquina e baú. Dá uma máquina de troca, "Trade-O-Mat" ("Máquina de troca").

### As telas

Uma tela só (`TradeOMatMenu`, menu `trade_o_mat`) em dois formatos; o servidor decide o formato quando a tela abre e o manda junto com a abertura. Em 1.95b eram duas telas separadas; o que o jogador vê é o mesmo.

- **Tela do dono** (quem é o dono, ou um operador, ou o primeiro a usar a máquina): os quatro espaços livres. Pedido e oferta empilhados à esquerda; pagamento em cima e mercadoria embaixo no meio. A folha é a original: cada espaço tem um contorno com uma seta (para cima no pedido e no pagamento, para baixo na oferta e na mercadoria), e um cadeado pequeno marca os dois da esquerda. À direita, em duas linhas, "Performed" / "Trades:" ("Trocas" / "feitas:") e o número de trocas que a máquina já fez.
- **Tela do cliente** (qualquer outro jogador): as duas amostras aparecem sem moldura, direto no painel, como na folha original, ao lado de "Want:" e "Offer:" ("Quero:" e "Dou:"), e **não saem nem recebem nada**: nenhum clique (pegar, mover com shift, jogar fora, trocar com a barra, juntar com clique duplo) tira a amostra, e nada se põe por cima dela. O cliente põe o pagamento no espaço de cima à direita e tira a mercadoria do de baixo. Embaixo das amostras, "Stock:" ("Estoque:") e o estoque, em vermelho quando é zero.
- Nas duas, o inventário do jogador embaixo, como num baú. Shift-clique num item do inventário manda para o pagamento; shift-clique num espaço da máquina devolve para o inventário (menos as amostras, para o cliente).
### Estoque mostrado ao cliente

O **estoque** é a soma do item da oferta em todos os inventários encostados que valem como estoque (os mesmos critérios acima). Ele é recontado quando um cliente abre a tela e depois de cada troca; não é guardado no mundo salvo. (Em 1.95b também era contado quando a máquina era colocada, mas só a tela do cliente o mostra, e ela reconta ao abrir.)
