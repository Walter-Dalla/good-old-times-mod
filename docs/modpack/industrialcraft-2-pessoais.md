# IndustrialCraft 2: blocos pessoais

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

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
- A chave retira o cofre **inteiro** (chance 100 %) só para o dono (ou um operador) e só **com o cofre vazio**. Com algo dentro, o dono recebe a mensagem "Can't wrench non-empty safe" e nada acontece com o bloco; a chave não gasta durabilidade nem energia.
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
