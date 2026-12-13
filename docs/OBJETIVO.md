# Objetivo do projeto

Recriar, em **um único mod Fabric para Minecraft 26.4**, o modpack **FTB Retro SSP** (Minecraft 1.2.5): o jogador deve reencontrar a experiência daqueles mods (valores, regras, receitas, progressão) em um jogo atual.

O projeto está pronto quando todos os mods da tabela abaixo estiverem recriados e jogáveis juntos em um mundo de sobrevivência.

## Como o trabalho é medido

- **O que vale é o comportamento, não o código.** O código original é lido como especificação em `.reference/ftb-retro/decompiled-named/` e descrito com palavras próprias em `docs/modpack/`. Nada dele é copiado: código, texturas, sons e textos são obras de terceiros. Texturas e sons são feitos novos.
- **A versão de referência é a do modpack**, mesmo quando o mod tem versões posteriores diferentes.
- **Técnica moderna por dentro** (Fabric atual, receitas e geração de mundo por dados, tags comuns `c:`), desde que o jogador não perceba diferença. Se perceber, a decisão é do dono do projeto.

As regras completas estão em `CLAUDE.md`.

## Mods a recriar

| Mod (versão do modpack) | Depende de | Situação |
|---|---|---|
| Base do mod único (identidade, estrutura, `core`) | — | feita; fundação comum, estanho e bronze feitos (PR #6) |
| Iron Chests 3.4.2.28 | base | recriado; falta a conferência visual do dono |
| IndustrialCraft 2 1.95b | base | parte 3 de 6 feita (`ic2-energy`: rede de EU, cabos, armazenamento, transformadores; `ic2-machines`: recursos, materiais, máquinas de processamento, geradores, receitas de bancada e de matéria UU; `ic2-electric-items`: baterias e cristais, ferramentas elétricas, chave inglesa, laser, scanners, armaduras, jetpacks, traje quântico, modo de combustível da enlatadora); aparelhos, andaime, blocos de metal, a receita do capacete quântico, a mochila CF (com o modo de espuma da enlatadora) e as quatro conquistas dos itens elétricos (fazer o peitoral quântico, passar fome com o capacete quântico sem carga, matar o dragão com o laser de mineração, matar um creeper com a motosserra) ficam para a `ic2-devices`, células de urânio, célula de hidratação e plantações para a `ic2-reactor-crops` (`docs/modpack/industrialcraft-2.md` § Adiado) |
| Advanced Machines 4.1 | IndustrialCraft 2 | a planejar |
| Compact Solars 2.3.2.10 | IndustrialCraft 2 | a planejar |
| BuildCraft 3.1.5 (seis módulos) | base | partes 1 e 2 de 5 feitas (`bc-energy`: engrenagens, chave inglesa, MJ, os três motores, óleo e combustível, geração de óleo; `bc-transport`: os 17 canos de itens, líquidos, energia e estrutura e o Pipe Waterproof, sem fios nem portões); a refinaria e a receita do combustível para a `bc-factory`, as plantas (blueprints) e os gatilhos de calor do motor para a `bc-builders-gates` (`docs/modpack/buildcraft-energia.md` § Adiado) |
| Logistics Pipes 0.2.5B | BuildCraft | a planejar |
| Forestry 1.4.4.5-FTB | BuildCraft | a planejar |
| RedPower 2 pr5b2 (sete módulos) | base | a planejar |
| Wireless Redstone CBE 1.2.2 | RedPower 2 | a planejar |
| Equivalent Exchange 2 1.4.6.7 | itens dos outros mods | a planejar |
| EnderStorage 1.1.1 | base | a planejar |
| Portal Gun | base | a planejar |
| MusicBox | base | a planejar |

A ordem e o que já foi feito estão em `docs/PLANO-MESTRE.md`: 36 execuções no roteiro original (quatro pares unidos em 2026-12-12), com as dependências entre elas; o dono escolhe a próxima entre as liberadas. Atualize a coluna "Situação" ao concluir uma execução.

**Não são recriados:** Inventory Tweaks, NotEnoughItems (e o plugin de RedPower), YUNoMakeGoodMap. São utilitários de cliente que o jogo atual ou outros mods já cobrem.

## Decisões já tomadas

- Id `good-old-times`, pacote `com.goodoldtimes`, nome "Good Old Times".
- Um projeto Gradle, um jar, um pacote por mod recriado mais `core`.
- Nenhum mod recriado pode ser desligado por configuração: tudo é sempre registrado.
- Energia do IndustrialCraft 2 segue a regra original (tensão = tamanho do pacote): `docs/design/energia.md`.
- Usa-se o cobre do jogo; cada outro metal existe uma vez para o mod inteiro.
- O baú de cobre do jogo é o nível cobre do Iron Chests; o mod não cria outro.
- O minério de prata vem com o RedPower 2; até lá só existe o lingote.

## Onde está cada coisa

| Preciso de… | Leia |
|---|---|
| Regras de base e comandos | `CLAUDE.md` |
| Ordem das execuções e o que já foi feito | `docs/PLANO-MESTRE.md` |
| Inventário do modpack e regra do material original | `docs/modpack/README.md` |
| Diferenças de API entre o que o modelo conhece e a 26.4 | `docs/fabric-delta/README.md` |
| Decisões de desenho e pontos em aberto | `docs/design/` |
| Vocabulário | `docs/GLOSSARIO.md` |

## Como avançar

O trabalho anda por pendências e planos do harness `wh`: `/wh:pending` anota, `/wh:plan` transforma em plano, `/wh:implementation` executa. As pendências (`pending/`) e os planos (`.impl/`) são locais à máquina do dono e não estão no git; se não existirem no seu checkout, parta de `docs/PLANO-MESTRE.md`, que diz o que cada execução cobre e como recriar a pendência dela.
