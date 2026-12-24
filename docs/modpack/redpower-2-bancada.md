# RedPower 2: mesa de projeto

Fonte: **RedPower 2 pr5b2**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/RedPowerCore-2.0pr5b2/` (`eloraam/base/`: `TileAdvBench.java`, `TileAppliance.java`, `BlockAppliance.java`, `RenderAdvBench.java`, `ContainerAdvBench.java`, `SlotCraftRefill.java`, `GuiAdvBench.java`; e `RedPowerBase.java`). Este documento descreve o comportamento em palavras próprias. Visão geral: `redpower-2.md`.

A mesa de projeto é uma bancada que guarda a receita montada e a repõe a partir de um estoque de 18 espaços. A regra pura da reposição é `BenchRefillRule`, descrita em `redpower-2-microblocos.md`, seção "Mesa de projeto".

## Bloco

- Receita, uma mesa: três pedras lisas em cima; no meio, tábua, bancada, tábua; embaixo, tábua, baú, tábua. O original aceita a tábua pelo id, com qualquer metadado, ou seja, qualquer madeira; aqui é a tag `minecraft:planks`, que inclui as madeiras criadas depois da 1.2.5. A pedra é só `minecraft:stone`, e o baú só `minecraft:chest`.
- Pedra, dureza 2 (a resistência a explosão sai dela, também 2), qualquer picareta. Não emite luz: o original só acende o aparelho ativo, e nada ativa a mesa.
- **A frente fica voltada para quem coloca o bloco**: colocada por quem olha para o norte, ela fica ao sul. Conferido no desenho do original (`RenderAdvBench.java`): com rotação 0, de quem olha para o sul, a textura da frente está na face norte, e as outras três rotações giram junto.
- Quatro texturas: topo, fundo, frente, e uma só para os dois lados e as costas.
- Clique direito abre a tela; agachado, não abre.
- Ao quebrar, o conteúdo dos 27 espaços cai no chão, com a mesa.

## Inventário

| Espaço | Uso |
|---|---|
| 0 a 8 | a grade da receita, linha por linha |
| 9 a 26 | o estoque |

Pilhas de até 64, qualquer item. Funis e tubos alcançam **só o estoque**, por qualquer das seis faces, para pôr e para tirar. A grade é só do jogador.

## Campos

| Campo | Valor ao ser criado | Quem escreve | Salvo |
|---|---|---|---|
| 27 espaços | vazios | jogador, automação (só o estoque), reposição | sim: no original, a lista `Items` com o número do espaço em `Slot`; aqui, a mesma lista na forma do jogo de hoje |
| rotação | 0 (frente ao norte) | a colocação | sim: no original, `rot`; aqui, a direção (`facing`) do bloco |
| ativo | não | ninguém: é herdado dos outros aparelhos do mesmo bloco | no original, `ps`, sempre 0; aqui não existe |

Não há tique nem trabalho em andamento. Ao recarregar o mundo, a grade e o estoque estão como ficaram.

## Montar

O resultado é o que a grade faz agora pelas receitas da bancada do jogo. Ele é do servidor: refeito em volta de cada clique e, com a tela aberta, sempre que a grade muda, também por outro jogador na mesma mesa. Fechar a tela não devolve a grade ao jogador.

Ao tirar o resultado:

1. sai um item de cada casa da grade;
2. o recipiente que o ingrediente deixa (o balde vazio) vai **para o inventário do jogador**, e só fica na casa quando não há espaço, como na 1.2.5. A bancada do jogo de hoje o deixa sempre na grade. Se a casa ainda tem itens e o inventário está cheio, o recipiente cai no chão;
3. a ferramenta que se gasta na bancada (a fieira de diamante, uma serra) não é recipiente: fica na sua casa com um uso a menos. A lata de tinta no último uso também: a lata vazia fica na casa;
4. a grade é reposta pelo estoque, pela regra de `BenchRefillRule`. No último uso nada é reposto.

**O que conta como igual.** Um item que se gasta é igual a outro do mesmo tipo, gasto ou encantado. Nos demais contam também os dados que fazem a variante (a poção, o material de um microbloco), que na 1.2.5 eram o metadado. É a mesma comparação da reposição da mão (`HandRefill`).

## Shift-clique

| De | Para |
|---|---|
| grade | estoque, da primeira casa em diante |
| estoque | jogador, do fim da barra rápida para trás |
| jogador (inventário e barra) | estoque, nunca a grade |
| resultado | jogador, da primeira casa do inventário em diante; repete o craft |

Em cada caso, primeiro completa pilhas iguais, depois ocupa uma casa vazia. O shift-clique no resultado repete enquanto ele cabe inteiro no jogador e a regra deixa: até uma pilha (16 para o que não empilha), parando antes do último uso, quando a grade não faz mais nada ou quando passa a fazer outra coisa. O primeiro craft acontece mesmo no último uso. Com três de cada ingrediente e o estoque vazio, faz dois, e um de cada fica na grade.

Dois comandos que não existiam na 1.2.5: o duplo clique não recolhe do resultado, e Ctrl + tecla de largar sobre o resultado repete o craft no chão, parando onde o shift-clique para. Na bancada do jogo de hoje ele só pararia ao acabar os ingredientes, o que aqui gastaria o estoque inteiro.

## Tela

Janela de 176 x 222, a textura original. Dois textos em cinza escuro: o nome da mesa em (60, 6) e o rótulo do inventário em (8, 128). Fechar volta ao jogo. Primeiro espaço de cada grupo, em relação ao canto da janela, com 18 de distância entre espaços:

| Grupo | Posição |
|---|---|
| grade, 3 x 3 | (30, 18) |
| resultado | (124, 36) |
| estoque, 2 fileiras de 9 | (8, 90) |
| inventário do jogador, 3 fileiras de 9 | (8, 140) |
| barra rápida | (8, 198) |

## Conquista

`good-old-times:redpower/project_table`, na aba "RedPower 2", com título e descrição nossos. Vem depois da raiz da aba e é concedida ao ter a mesa no inventário. No original ela vinha depois da conquista da bancada do jogo e era concedida ao fabricar a mesa; é a mesma diferença das outras conquistas da aba (`redpower-2-fornalha-de-liga.md`).
