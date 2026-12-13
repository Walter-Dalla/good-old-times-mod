# BuildCraft: fábrica

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-factory-3.1.5/` (o módulo de fábrica) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com o reservatório de MJ e as rotinas de entrega de itens). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código das regras: pacote `com.goodoldtimes.buildcraft.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A energia (MJ) e o reservatório estão em `buildcraft-energia.md`; os canos que recebem os itens, em `buildcraft-canos.md`.

## O que esta execução recria

As máquinas do módulo de fábrica do 3.1.5: o poço de mineração e o cano de mineração que ele deixa para baixo, a pedreira e a armação dela, a bomba, o tanque, a refinaria e a mesa de trabalho automática. A pedreira tem documento próprio, `buildcraft-pedreira.md`.

## Saída dos itens

O poço de mineração e a pedreira entregam do mesmo jeito cada pilha que tiram do chão (código: `MachineOutput`).

1. **Inventários.** Entre as seis faces da máquina, contam os vizinhos que são inventários com espaço para pelo menos um item da pilha. Um deles é sorteado e recebe o que couber. Enquanto sobrar alguma coisa, o sorteio se repete, sempre a partir das seis faces da máquina, até a pilha acabar ou nenhum inventário aceitar mais nada.
2. **Cano de itens.** O que sobrou vai inteiro para um cano de itens vizinho, sorteado entre os que aceitam itens.
3. **Chão.** Sem inventário nem cano, o resto sai da máquina como item solto, jogado para cima a partir de um ponto ao acaso dentro do bloco.

Diferença do 1.2.5: no original, quando o inventário sorteado não levava tudo, a nova tentativa partia dos vizinhos desse inventário, e não da máquina; aqui toda tentativa parte da máquina, que é o que o jogador vê ao lado dela.
