# Iron Chests: comportamento recriado

Fonte: **Iron Chests 3.4.2.28** (cpw), do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/mod_ironchests-client-3.4.2.28/`. Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado. As texturas (peles dos baús, telas e ícones dos upgrades) são as originais de cpw, convertidas por `tools/import-original-textures.py`.

Código: pacote `com.goodoldtimes.ironchests`. As tabelas `ChestVariant` (tamanhos), `ChestUpgrade` (melhorias) e `ChestLayout` (posições na tela) são a fonte única dos números abaixo.

## Os baús

Cinco baús do mod, mais o baú de cobre do próprio jogo como nível cobre.

| Baú | Id | Espaços | Grade (colunas × linhas) | Tela (largura × altura, px) |
|---|---|---|---|---|
| Baú de ferro | `good-old-times:iron_chest` | 54 | 9 × 6 | 184 × 202 |
| Baú de ouro | `good-old-times:gold_chest` | 81 | 9 × 9 | 184 × 256 |
| Baú de diamante | `good-old-times:diamond_chest` | 108 | 12 × 9 | 238 × 256 |
| Baú de prata | `good-old-times:silver_chest` | 72 | 9 × 8 | 184 × 238 |
| Baú de cristal | `good-old-times:crystal_chest` | 108 | 12 × 9 | 238 × 256 |
| Baú de cobre (do jogo) | `#minecraft:copper_chests` | 27 | 9 × 3 | a do jogo |

Na tela, os espaços do baú começam em (12, 8) e ficam a 18 px um do outro; o inventário do jogador (3 linhas) e a barra de atalhos ficam centralizados embaixo, com o topo da barra a 24 px da borda inferior. A tela não mostra título nem a palavra "Inventário", como no original.

## Receitas

Todas em grade 3 × 3, resultado de 1 unidade. Legenda: I lingote de ferro (`#c:ingots/iron`), R lingote de ferro refinado (`#c:ingots/refined_iron`), O lingote de ouro (`#c:ingots/gold`), D diamante (`#c:gems/diamond`), U lingote de cobre (`#c:ingots/copper`), S lingote de prata (`#c:ingots/silver`), G vidro, B obsidiana, W baú comum, K qualquer baú de cobre do jogo (`#minecraft:copper_chests`); minúsculas são os nossos baús: i ferro, o ouro, d diamante, s prata.

| Receita | Linhas | Resultado |
|---|---|---|
| `iron_chest` | III / IWI / III | baú de ferro |
| `iron_chest_from_copper_chest` | IGI / GKG / IGI | baú de ferro |
| `gold_chest` | OOO / OiO / OOO | baú de ouro |
| `gold_chest_from_silver_chest` | OGO / GsG / OGO | baú de ouro |
| `diamond_chest` | GGG / DoD / GGG | baú de diamante |
| `diamond_chest_from_silver_chest` | GGG / GsG / DDD | baú de diamante |
| `silver_chest` | SSS / SiS / SSS | baú de prata |
| `silver_chest_from_copper_chest` | SGS / GKG / SGS | baú de prata |
| `crystal_chest` | GGG / GdG / GGG | baú de cristal |
| `iron_chest_from_refined_iron` | RRR / RWR / RRR | baú de ferro |
| `iron_chest_from_copper_chest_and_refined_iron` | RGR / GKG / RGR | baú de ferro |

Receitas das melhorias:

| Receita | Linhas | Resultado |
|---|---|---|
| `iron_to_gold_chest_upgrade` | OOO / OIO / OOO | melhoria ferro → ouro |
| `gold_to_diamond_chest_upgrade` | GGG / DOD / GGG | melhoria ouro → diamante |
| `copper_to_silver_chest_upgrade` | SSS / SUS / SSS | melhoria cobre → prata |
| `silver_to_gold_chest_upgrade` | OGO / GSG / OGO | melhoria prata → ouro |
| `copper_to_iron_chest_upgrade` | IGI / GUG / IGI | melhoria cobre → ferro |
| `diamond_to_crystal_chest_upgrade` | GGG / GBG / GGG | melhoria diamante → cristal |
| `iron_to_gold_chest_upgrade_from_refined_iron` | OOO / ORO / OOO | melhoria ferro → ouro |
| `copper_to_iron_chest_upgrade_from_refined_iron` | RGR / GUG / RGR | melhoria cobre → ferro |

As quatro receitas com ferro refinado têm as mesmas formas das de ferro; uma receita nunca mistura os dois ferros, como no original (que as acrescentava quando o IndustrialCraft 2 estava presente).

A receita do baú de cobre do jogo não muda: o mod não grava receita no espaço `minecraft`.

## Melhorias de baú

Seis itens, empilháveis só até 1. Cada um troca um baú já colocado pelo nível seguinte, sem tirar nada de dentro.

| Melhoria | Usa em | Vira |
|---|---|---|
| Ferro para ouro | baú de ferro | baú de ouro |
| Ouro para diamante | baú de ouro | baú de diamante |
| Cobre para prata | baú de cobre do jogo | baú de prata |
| Prata para ouro | baú de prata | baú de ouro |
| Cobre para ferro | baú de cobre do jogo | baú de ferro |
| Diamante para cristal | baú de diamante | baú de cristal |

Regras:

- O clique com a melhoria na mão é tratado antes do uso normal do bloco, como no original: um clique comum aplica a melhoria em vez de abrir o baú.
- Só vale no baú de origem da melhoria. As duas de cobre valem em qualquer um dos oito baús de cobre do jogo (qualquer estágio de oxidação, encerado ou não).
- Recusada, sem mudar nada e sem gastar o item, quando o baú não é a origem certa ou quando alguém está com ele aberto. O clique recusado segue para o uso normal do bloco.
- Aplicada: o bloco vira o baú de destino no mesmo lugar, com a mesma direção e o mesmo estado de água; cada pilha fica no mesmo espaço; o nome personalizado é mantido; uma melhoria é gasta (no modo criativo, não).
- Se o conteúdo antigo não coubesse no baú novo, o que sobra cairia em cima do baú. Com as seis melhorias isso não acontece, porque o destino nunca é menor.
- Baú de cobre duplo: só a metade clicada muda e leva só os seus 27 espaços; a outra metade continua baú de cobre, com o seu conteúdo, e passa a ser baú simples.

## O bloco

- Sempre simples: nunca forma baú duplo com o vizinho.
- Colocado de frente para o jogador. Pode ficar dentro da água.
- Dureza 3, som de metal. Precisa de picareta (qualquer uma) para cair como item; sem picareta, quebra e não dá nada.
- Não abre quando o bloco de cima tem a face sólida virada para o baú.
- Fica utilizável até 8 blocos de distância do centro.
- Ao quebrar, cai o próprio baú (com o nome personalizado, se tiver; também numa explosão que ele sobreviva) e o conteúdo se espalha no chão.
- Comparador e funil funcionam como no baú comum.
- A tampa abre e fecha no ritmo do baú comum, com os sons do baú comum.

## O baú de cristal

O baú de cristal é transparente e mostra por dentro os itens que mais guarda: soma as quantidades do mesmo item em todos os espaços, ordena da maior para a menor (empate fica na ordem do primeiro espaço onde o item aparece) e mostra no máximo 8 tipos. A lista é refeita a cada mudança de conteúdo, enviada ao jogador e não é salva no mundo.

## O que mudou em relação à 1.2.5, e por quê

- **Sem baú de cobre próprio.** No original o baú de cobre do mod tinha 45 espaços. Aqui o nível cobre é o baú de cobre do jogo (`#minecraft:copper_chests`), com 27 espaços. Decisão do dono, 2026-12-11. As receitas que partiam do baú de cobre do mod partem dos baús de cobre do jogo.
- **Prata.** O lingote sai do minério de prata do RedPower 2 (`docs/modpack/redpower-2-minerios.md`), o que torna o baú de prata e a melhoria cobre → prata obteníveis no modo sobrevivência.
- **Ferro refinado nas receitas; valores EMC ficam para depois.** As quatro receitas com ferro refinado (`#c:ingots/refined_iron`, do plano do IndustrialCraft 2) existem. Os valores EMC são do plano do Equivalent Exchange 2. Valores EMC do original, para quando o EE2 vier: ferro 2112, ouro 18496, diamante 34886, prata 4840, cristal 34894.
- **Técnica moderna por dentro.** Um único tipo de bloco com entidade para os cinco baús, salvamento no formato de contêiner do jogo (`Items`, `CustomName`, `lock`) e o evento de uso de bloco do Fabric no lugar do gancho antigo do Forge. O jogador não percebe diferença.
