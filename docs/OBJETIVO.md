# Objetivo do projeto

Recriar, em **um único mod Fabric para Minecraft 26.4**, o modpack **FTB Retro SSP** (Minecraft 1.2.5): o jogador deve reencontrar a experiência daqueles mods (valores, regras, receitas, progressão) em um jogo atual.

O projeto está pronto quando todos os mods da tabela abaixo estiverem recriados e jogáveis juntos em um mundo de sobrevivência.

## Como o trabalho é medido

- **O que vale é o comportamento, não o código.** O código original é lido como especificação em `.reference/ftb-retro/decompiled-named/` e descrito com palavras próprias em `docs/modpack/`. O código e os textos (idioma, descrições) não são copiados: são escritos do zero. Texturas (sprites) e sons originais são reutilizados, por decisão do dono do projeto (2026-12-13); ver `docs/modpack/README.md`.
- **A versão de referência é a do modpack**, mesmo quando o mod tem versões posteriores diferentes.
- **Técnica moderna por dentro** (Fabric atual, receitas e geração de mundo por dados, tags comuns `c:`), desde que o jogador não perceba diferença. Se perceber, a decisão é do dono do projeto.

As regras completas estão em `CLAUDE.md`.

## Mods a recriar

| Mod (versão do modpack) | Depende de | Situação |
|---|---|---|
| Base do mod único (identidade, estrutura, `core`) | — | feita; fundação comum, estanho e bronze feitos (PR #6) |
| Iron Chests 3.4.2.28 | base | recriado; falta a conferência visual do dono |
| IndustrialCraft 2 1.95b | base | recriado (6 de 6: `ic2-rest` fechou aparelhos, explosivos, construção, reator, plantações e bebidas); texturas e telas originais (generator-and-fixes); falta a conferência visual do dono, P-101 |
| Advanced Machines 4.1 | IndustrialCraft 2 | recriado; falta a conferência visual do dono |
| Compact Solars 2.3.2.10 | IndustrialCraft 2 | recriado; falta a conferência visual do dono |
| BuildCraft 3.1.5 (seis módulos) | base | feito: as cinco partes (`bc-energy`: engrenagens, chave inglesa, MJ, os três motores, óleo e combustível, geração de óleo; `bc-transport`: os 17 canos; `bc-factory`: poço de mineração, pedreira, bomba, tanque, refinaria, mesa de trabalho automática; `bc-builders-gates`: marcos, preenchedor, mesa do arquiteto, biblioteca e construtor com plantas e templates, laser, mesa de montagem e chips, fios e portões com gatilhos e ações, gatilhos do IC2 e regras de planta dos blocos de BuildCraft e IC2); conferência visual do dono em P-060, P-101 e P-112; texturas e telas originais (generator-and-fixes, pending-061-103); laser com brilho total em P-114 |
| Logistics Pipes 0.2.5B | BuildCraft | recriado (logistics); conferência visual do dono e decisões de fidelidade em P-078 e P-079 |
| Forestry 1.4.4.5-FTB | BuildCraft | feito (forestry-core, forestry-factory, forestry-cultivation, forestry-finish); conferência visual do dono em P-068, P-076, P-086, P-105 e P-112, fidelidade em P-104 |
| RedPower 2 pr5b2 (sete módulos) | base | partes 1 a 4 de 7 feitas (redpower-world: World, Lighting e fornalha de liga; redpower-microblocks: microblocos, serras, chave de fenda, mesa de projeto e o contrato do núcleo; redpower-signals: fios, cabos e portas lógicas); conferência visual do dono em P-073, P-116 e P-124, decisões de fidelidade em P-074 e P-123 |
| Wireless Redstone CBE 1.2.2 | RedPower 2 | feito (redpower-microblocks: éter, tela da frequência, itens, controle remoto, triangulador, farejadores, mapa, rastreador, REP e raio; redpower-signals: transmissor, receptor e bloqueador); falta só a ligação ao barramento do computador (redpower-machines); conferência visual do dono em P-116 e P-124 |
| Equivalent Exchange 2 1.4.6.7 | itens dos outros mods | feito (ee2-transmutation: EMC, materiais, pós de covalência, estrelas de Klein, Pedra Filosofal, mesa de transmutação, baú e bolsas alquímicos; ee2-finish: máquinas, novas, pedestal, tocha, ferramentas, armaduras, anéis, amuletos, pedras e as três abelhas do Forestry); decisões do dono em P-108 e P-119, conferência visual em P-109 e P-120 |
| EnderStorage 1.1.1 | base | recriado (storage-music); conferência visual do dono e escolhas de fidelidade em P-069 e P-070 |
| Portal Gun | base | três partes feitas (portalgun-core, portalgun-devices, portalgun-view); a câmera da imagem que segue o jogador fica para P-094; conferência visual do dono em P-090, P-097 e P-112, decisões de fidelidade em P-113 |
| MusicBox | base | recriado (storage-music); conferência visual do dono e escolhas de fidelidade em P-069 e P-070 |

A ordem e o que já foi feito estão em `docs/PLANO-MESTRE.md`: 36 execuções no roteiro original (quatro pares unidos em 2026-12-12), com as dependências entre elas; o dono escolhe a próxima entre as liberadas. Atualize a coluna "Situação" ao concluir uma execução.

**Não são recriados:** Inventory Tweaks, NotEnoughItems (e o plugin de RedPower), YUNoMakeGoodMap. São utilitários de cliente que o jogo atual ou outros mods já cobrem.

## Decisões já tomadas

- Id `good-old-times`, pacote `com.goodoldtimes`, nome "Good Old Times".
- Um projeto Gradle, um jar, um pacote por mod recriado mais `core`.
- Nenhum mod recriado pode ser desligado por configuração: tudo é sempre registrado.
- Energia do IndustrialCraft 2 segue a regra original (tensão = tamanho do pacote): `docs/design/energia.md`.
- Usa-se o cobre do jogo; cada outro metal existe uma vez para o mod inteiro.
- O baú de cobre do jogo é o nível cobre do Iron Chests; o mod não cria outro.
- O minério de prata é o do RedPower 2 (execução redpower-world); o lingote é um só para o mod inteiro.

## Onde está cada coisa

| Preciso de… | Leia |
|---|---|
| Regras de base e comandos | `CLAUDE.md` |
| Ordem das execuções e o que já foi feito | `docs/PLANO-MESTRE.md` |
| Inventário do modpack e regra do material original | `docs/modpack/README.md` |
| Diferenças de API entre o que o modelo conhece e a 26.4 | `docs/fabric-delta/README.md` |
| Decisões de desenho e pontos em aberto | `docs/design/` |
| Vocabulário | `docs/GLOSSARIO.md` |
| Conversão do mapa Insanity para a 26.4 (rascunho; revisar com todos os mods prontos) | `docs/design/mapa-insanity.md` |

## Como avançar

O trabalho anda por pendências e planos do harness `wh`: `/wh:pending` anota, `/wh:plan` transforma em plano, `/wh:implementation` executa. As pendências (`pending/`) e os planos (`.impl/`) são locais à máquina do dono e não estão no git; se não existirem no seu checkout, parta de `docs/PLANO-MESTRE.md`, que diz o que cada execução cobre e como recriar a pendência dela.
