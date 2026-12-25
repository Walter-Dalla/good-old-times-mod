# Equivalent Exchange 2: armaduras

As armaduras do EE2 1.4.6.7: matéria escura, matéria vermelha e as quatro peças de matéria vermelha melhoradas, que têm poderes. Código: `Ee2Armor` e o pacote `ee2.armor`; a conta da absorção está em `MatterArmorRule`, sem nenhuma classe do jogo. Os arquivos citados sem caminho são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/` (`mod_EE.java`, uma pasta acima); os do jogo e do Forge, de `minecraft-1.2.5-forge`.

## Absorção

As peças entram no passo de armadura do Forge da 1.2.5, o mesmo das peças do IndustrialCraft 2 (`industrialcraft-2-armaduras.md` § Combinação das peças; `forge/ArmorProperties.java:24-186`). Cada uma segura uma parte do golpe até um limite, contado em vinte e cinco avos de ponto:

| | Parte | Escura | Vermelha | Vermelha melhorada |
|---|---|---|---|---|
| Capacete e botas | 0,2 | 100 | 150 | 250 |
| Peitoral e calças | 0,3 | 150 | 225 | 375 |
| Botas, numa queda | 1, com prioridade 1 | 5 | 10 | 15 |
| O conjunto zera golpes de até | | 20 | 30 | 50 |
| Original | | `ItemDarkArmor.java:27-33` | `ItemRedArmor.java:15-21` | `ItemRedArmorPlus.java:15-21` |

- **Toda fonte de dano.** As peças seguram também o que atravessa a armadura comum: fome, afogamento e vazio (`ArmorProperties.java:35` só faz a pergunta à armadura comum). Um conjunto completo zera qualquer golpe dentro do limite (decisão do dono).
- **Queda.** As botas agem antes das outras peças e seguram só 0,2, 0,4 ou 0,6 de ponto; do resto, as outras três seguram 0,8. O conjunto completo, portanto, **não** zera uma queda.
- **Sem desgaste.** Nenhuma peça se gasta (`ItemDarkArmor.java:17,24-25`).
- **Barra de armadura.** Capacete e botas mostram 4 pontos, peitoral e calças 6: 20 no conjunto (`ItemDarkArmor.java:35-37`; as duas classes vermelhas herdam). Os pontos só aparecem: não seguram nada.

`tools/oracle/run.sh ee2-armor <pasta vazia>` compara a regra com os métodos do original em todos os modos de vestir peças dos três conjuntos, também misturadas, com golpes de 1 a 60 de cada tipo de fonte.

## Peças

| Conjunto | Capacete | Peitoral | Calças | Botas |
|---|---|---|---|---|
| Escura | `dark_matter_helmet` | `dark_matter_chestplate` | `dark_matter_leggings` | `dark_matter_boots` |
| Vermelha | `red_matter_helmet` | `red_matter_chestplate` | `red_matter_leggings` | `red_matter_boots` |
| Vermelha melhorada | `abyss_helmet` | `infernal_armor` | `gravity_greaves` | `hurricane_boots` |

- **Encantamento.** Nenhuma peça é encantável, nem na bigorna: por isso elas ficam fora das etiquetas de armadura do jogo (`#minecraft:head_armor` e as outras três), que só servem para isso.
- **Aparência.** Cada conjunto tem a sua imagem. As calças vermelhas e as melhoradas usam a imagem das outras peças, não a de calças: o original compara o item com os ids da matéria escura (`ItemRedArmor.java:24-30`, `ItemRedArmorPlus.java:24-30`). O defeito é reproduzido: o arquivo dessas duas em `humanoid_leggings/` é a mesma imagem de `humanoid/`.
- **Som.** Vestir uma peça não faz som, como na 1.2.5.

**Receitas** (`EEMaps.java:1150-1173`):

- A escura tem as formas da armadura do jogo, com matéria escura.
- A vermelha tem a mesma forma, com matéria vermelha, e a peça escura num dos espaços vazios: no meio de cima no peitoral e nas botas, no meio de baixo no capacete e no centro nas calças.
- A melhorada não tem forma: a peça vermelha, uma Estrela de Klein Ômega **cheia** e dois itens.

| Peça | Os dois itens |
|---|---|
| `abyss_helmet` | `evertide_amulet` e `soul_stone` |
| `infernal_armor` | `volcanite_amulet` e `body_stone` |
| `gravity_greaves` | `gem_of_eternal_density` e `watch_of_flowing_time` |
| `hurricane_boots` | dois `swiftwolfs_rending_gale` |

Os amuletos e o relógio servem em qualquer estado; os outros, só desligados, porque o original os pede com o dado 0. Os amuletos ficam na grade (`EEItem.java:173-174`); a estrela é gasta.
