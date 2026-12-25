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
- **Quem veste.** Diferença do original: qualquer criatura que hoje veste armadura pode vestir uma peça, e a absorção vale para ela também, como nas armaduras do IndustrialCraft 2 (`industrialcraft-2-armaduras.md`). Na 1.2.5 só o jogador vestia. Os poderes são só do jogador.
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

## Poderes contínuos

Só as quatro peças melhoradas têm poderes. A cada tick, depois do movimento do jogador, cada peça vestida faz a sua parte (`mod_EE.java:216-271`), para quem está vivo e não é espectador. Código: `RedPlusPassives`.

- **Capacete.** Com menos de 20 de fôlego, volta a 20 (`:266-268`). As bolhas descem até a última, e o jogador nunca se afoga.
- **Peitoral.** Nada do que queima fere, menos o acerto direto da bola do ghast, com a mesma regra dos itens da barra rápida (`mod_EE.java:602-617`, `EEMaps.java:981`; `equivalent-exchange-2-elementos.md` § Proteções).
- **Peitoral e veneno.** O original parece curar o veneno, mas não cura: chama só o aviso de fim do efeito (`:222-224`), que não o tira da lista (`MobEntity.java:1509-1523`). O veneno continua, e aqui também.
- **Calças.** Toda criatura que não é jogador, a até 5 blocos dos olhos, fica com um décimo da velocidade horizontal, mas só se vai para leste ou para o sul: o original testa se a velocidade em x ou em z é maior que zero (`:226-240`). O defeito é mantido.
- **Botas, sempre.** A distância da queda volta a zero, e nenhuma queda fere. A pérola do Fim fere. Com uma maça na mão a distância fica, para o golpe dela, mas a queda não fere do mesmo jeito.
- **Botas, com os poderes de movimento ligados:**
  - o jogador corre sempre que anda para a frente;
  - no ar, o empurrão ganha 0,04 por tick;
  - a subida é limitada a 1 bloco por tick;
  - a descida é multiplicada por 0,88 a cada tick, menos agachado: o jogador cai a 0,5 bloco por tick;
  - segurar o pulo soma 0,1 por tick à subida (`EEBase.java:1160-1168`), depois do limite.

**O limite de 0,3 do empurrão nunca é alcançado.** O original soma 0,04 ao campo `speedInAir` e corta em 0,3 (`:247-250`), mas o tick do jogador devolve o campo a 0,02, ou 0,026 correndo, logo depois de andar (`PlayerEntity.java:377-380`). O empurrão fica sempre em 0,06 ou 0,066.

**Como é feito na 26.4.** O jogo de hoje não tem o campo: o empurrão do jogo no ar é de 0,02, ou 0,026 correndo, e as botas somam os seus 0,04 depois do tick, para o movimento do tick seguinte. O movimento é decidido no cliente do próprio jogador; o servidor diz a ele, com o payload `ee2_armor_moves`, que os poderes estão ligados. Num líquido ou voando, a corrida não é forçada nem há empurrão: na 1.2.5 nenhum dos dois tinha efeito ali.

**Servidor dedicado.** Precisa de `allow-flight=true` no `server.properties`: sem isso, o jogo expulsa por voo quem sobe com as botas sem parar. Vale também para as mochilas a jato do IndustrialCraft 2. A 1.2.5 tinha a mesma opção.

**Medida.** Segurando o pulo desde o chão, o original sobe 10,631 blocos em 20 ticks (contas do original refeitas passo a passo no jshell); o gametest exige a mesma altura.

## Teclas

A armadura responde às teclas quando a mão principal está vazia ou com um item que não as usa (`EEBase.java:528-645`; `equivalent-exchange-2-poder.md`). Tudo aqui é de graça. Código: `RedPlusKeys`.

| Tecla | Peça | O que faz |
|---|---|---|
| carregar | capacete, peitoral ou calças | liga e desliga os ataques |
| alternar | botas | liga e desliga os poderes de movimento |
| função extra | peitoral, com os ataques ligados | uma combustão de tamanho 4 em volta dos olhos (`:536-544`) |
| liberar | capacete, com os ataques ligados | um raio no bloco para onde o jogador olha (`:577-607`) |
| pulo, segurado | botas, com o movimento ligado | sobe (§ Poderes contínuos) |
| agachar, segurado | calças, com os ataques ligados | mergulho e onda de choque (`:1170-1221`) |

- **Ligar e desligar.** Cada troca diz o estado no chat e faz as duas teclas esperarem 20 ticks. O primeiro aperto de um modo que o jogo ainda não consultou só avisa que ele está desligado. As botas consultam o seu a cada tick, por isso ligam no primeiro aperto; os ataques só ligam no segundo, a não ser que uma das outras teclas da armadura já os tenha consultado.
- **Combustão.** O dono não é atingido, e o que os blocos dão vai para uma bola de itens no lugar dele. Um catalisador ou cataclismo nova no alcance acende sem pavio, não some e não vira item.
- **Raio.** Vale em qualquer tempo e debaixo de teto. O olhar alcança 150 blocos e para também numa fonte de água ou de lava. Inclinado, alcança menos: o original desiste depois de 202 blocos percorridos (`World.java:751-790`), e aqui também. O raio cai no canto do bloco e põe fogo em volta como os do jogo. Diferença: o olhar para onde o mundo não está carregado, em vez de carregá-lo.
- **Mergulho.** A cada tick o jogador perde 0,97 de velocidade vertical. As calças não protegem da queda: isso é das botas.
- **Onda de choque.** A cada tick do mergulho, com as distâncias medidas dos olhos do jogador: criaturas a até 7 blocos em cada eixo, flechas e bolas de fogo a até 5. Cada uma ganha 0,06 para cima e, em x e em z, 0,2 dividido pela distância naquele eixo: quanto mais perto, mais forte. Jogadores não são empurrados.
- **Limite do empurrão.** No original, uma distância zero num eixo dá uma velocidade infinita, que trava o jogo. Aqui esse eixo não recebe empurrão, e os outros ganham no máximo 10.
