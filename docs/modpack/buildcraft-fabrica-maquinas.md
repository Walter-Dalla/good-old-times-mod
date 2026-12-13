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
