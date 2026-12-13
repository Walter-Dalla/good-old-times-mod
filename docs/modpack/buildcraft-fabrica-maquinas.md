# BuildCraft: máquinas da fábrica

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-factory-3.1.5/` (o módulo da fábrica) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com o reservatório de MJ e a busca de receitas da refinaria). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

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
- **Receitas.** Há uma só: 1 unidade de óleo vira 1 de combustível, por 10 MJ, a cada tique. A lista é uma lista Java, não um tipo de receita do jogo: nenhum outro mod do pacote registra receita de refinaria.

Energia: o reservatório recebe no mínimo e no máximo 25 MJ por vez, ativa com 25 e guarda até 1000. A refinaria nunca perde MJ com o tempo (no 1.2.5 o tique dela não passava pela atualização do reservatório, onde a perda acontece). Pede 25 MJ aos canos de energia enquanto está ativa e nada quando não está.

Um tique:

1. Procura a receita. Sem receita, ou com o resultado guardando outro líquido, ou se o resultado passaria de 4000, a refinaria fica inativa e a animação desacelera.
2. Senão fica ativa. Com o reservatório tendo pelo menos o MJ da receita, a animação acelera; quando o intervalo da receita passou desde a última vez, se as duas entradas estão presentes, gasta o MJ e, se gastou algo, tira as entradas e soma o resultado; se falta uma entrada, a animação desacelera. Com menos MJ que a receita, a animação desacelera.

Com 10 MJ por tique, 1000 tiques transformam 1000 unidades de óleo em 1000 de combustível.

Animação: uma velocidade (começa em 1,0) e um estágio (começa em 0), os dois gravados. Acelerar leva a velocidade a 2,0 se está abaixo disso, ou soma 0,1 enquanto não passa de 5,0; desacelerar tira 0,1 enquanto a velocidade é pelo menos 1,0, ou senão faz o estágio descer 1 até 0. Ao mudar a velocidade, o estágio avança a parte inteira de estágio mais velocidade e, passando de 300, volta a 100. No cliente, cada tique avança o estágio do mesmo jeito quando a velocidade passa de 1,0, ou o faz descer 1 até 0.

Bloco: de metal, dureza 0,5, não é um cubo inteiro, fica de frente para o jogador ao ser posto e a chave inglesa o gira. Um balde cheio usado nela enche as entradas. A tela "Refinery Setup" define os filtros: clicar no filtro com um balde cheio no cursor escolhe aquele líquido.

Diferenças do 1.2.5: as marcas de quem entregou MJ envelhecem a cada tique, como nas outras máquinas (no 1.2.5 a refinaria nunca as envelhecia).
