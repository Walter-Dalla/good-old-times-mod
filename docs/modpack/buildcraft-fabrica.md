# BuildCraft: fábrica

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-factory-3.1.5/` (o módulo de fábrica) e `buildcraft-client-A-core-3.1.5/` (o núcleo, com o reservatório de MJ e as rotinas de entrega de itens). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código das regras: pacote `com.goodoldtimes.buildcraft.factory`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A energia (MJ) e o reservatório estão em `buildcraft-energia.md`; os canos que recebem os itens, em `buildcraft-canos.md`.

## O que esta execução recria

As máquinas do módulo de fábrica do 3.1.5: o poço de mineração e o cano de mineração que ele deixa para baixo, a pedreira e a armação dela, a bomba, o tanque, a refinaria e a mesa de trabalho automática. A pedreira tem documento próprio, `buildcraft-pedreira.md`.

## Poço de mineração

Uma máquina que cava para baixo, um bloco por vez, deixando uma coluna de cano de mineração no lugar do que tirou (código: `MiningWellRule`).

**Reservatório de MJ:** recebe no mínimo 25 e no máximo 25 MJ por entrega, trabalha a partir de 25 MJ guardados e guarda até 1000.

**Trabalho de um tique**, em todo tique em que o reservatório tem pelo menos 25 MJ:

1. Gasta exatamente 25 MJ; se não conseguir tirar os 25 inteiros, não faz nada.
2. Desce a partir do bloco logo abaixo do poço, passando por todo cano de mineração que já estiver ali.
3. O primeiro bloco que não é cano de mineração:
   - se está dentro do mundo e não trava o poço, vira cano de mineração, e tudo o que o bloco deixaria cair (lido antes da troca; ar não deixa nada) sai do poço pela regra de "Saída dos itens", pilha por pilha;
   - se está abaixo do fundo do mundo, ou trava o poço, o poço para.

Travam o poço: rocha-mãe (bedrock), lava e todo bloco indestrutível. Todo o resto, ar e blocos moles incluídos, vira cano de mineração e custa os mesmos 25 MJ.

**Parado:** o poço deixa de pedir MJ aos canos de energia (pede 25 enquanto cava, 0 depois). O trabalho em si não olha para isso: se um motor encostado continuar mandando energia, o poço segue gastando 25 MJ por tique e olhando para baixo, e volta a cavar se o bloco que o travava sumir (a lava escorreu, por exemplo), ainda pedindo 0. A marca de parado não é salva: ao recarregar o mundo, o poço volta a pedir MJ e tenta de novo.

**Bloco:** dureza 1,5 e resistência a explosão 10 (na escala do 1.2.5), som de pedra, virado para o jogador ao ser colocado. Quebrar o poço deixa a coluna de cano de mineração onde está.

## Cano de mineração

O bloco que o poço deixa no lugar do que cavou: uma coluna fina no meio do bloco (de 0,25 a 0,75 na horizontal, altura inteira), de vidro, que quebra na hora e não deixa nada cair.

## Saída dos itens

O poço de mineração e a pedreira entregam do mesmo jeito cada pilha que tiram do chão (código: `MachineOutput`).

1. **Inventários.** Entre as seis faces da máquina, contam os vizinhos que são inventários com espaço para pelo menos um item da pilha. Um deles é sorteado e recebe o que couber. Enquanto sobrar alguma coisa, o sorteio se repete, sempre a partir das seis faces da máquina, até a pilha acabar ou nenhum inventário aceitar mais nada.
2. **Cano de itens.** O que sobrou vai inteiro para um cano de itens vizinho, sorteado entre os que aceitam itens.
3. **Chão.** Sem inventário nem cano, o resto sai da máquina como item solto, jogado para cima a partir de um ponto ao acaso dentro do bloco.

Diferença do 1.2.5: no original, quando o inventário sorteado não levava tudo, a nova tentativa partia dos vizinhos desse inventário, e não da máquina; aqui toda tentativa parte da máquina, que é o que o jogador vê ao lado dela.

## Ids e nomes

| Id (`good-old-times:`) | Nome em inglês | Nome em português |
|---|---|---|
| `mining_well` | Mining Well | Poço de Mineração |
| `buildcraft_mining_pipe` | Mining Pipe | Cano de Mineração |
| `quarry` | Quarry | Pedreira |
| `buildcraft_frame` | Frame | Moldura |
| `auto_workbench` | Automatic Crafting Table | Mesa de Trabalho Automática |
| `buildcraft_tank` | Tank | Tanque |
| `buildcraft_pump` | Pump | Bomba |
| `refinery` | Refinery | Refinaria |

## Diferenças do 1.2.5

- **Toda pilha sai.** O poço do original entregava só a primeira pilha que conseguia mandar a um inventário ou cano e perdia as demais; no 1.2.5 quase todo bloco deixava uma pilha só, hoje muitos deixam várias. Aqui toda pilha que o bloco deixa cair sai pela regra de "Saída dos itens".
- **Inventários a partir da máquina.** Ver o fim de "Saída dos itens".
- **Sem luz em volta.** O original clareava os blocos em volta de uma máquina ativa; isso não é reproduzido.

## Adiado

As plantas (blueprints) foram feitas na `bc-builders-gates`: estão em `buildcraft-plantas.md`; a armação não custa nada numa planta (§ Regras dos blocos do BuildCraft). A mesa de montagem está em `buildcraft-silicio.md`.
