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
