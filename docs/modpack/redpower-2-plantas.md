# RedPower 2: plantas

Especificação da flor de índigo e do linho do RedPower 2 pr5b2, lida no código decompilado do modpack (`.reference/ftb-retro/decompiled-named/`, arquivos `BlockCustomFlower`, `BlockCustomCrops`, `ItemCustomSeeds`, `ItemDyeIndigo`, `RedPowerWorld` e `RedPowerBase`) e escrita aqui com palavras próprias. O código do mod é escrito a partir deste texto.

Regra pura do linho: `FlaxRule` (teste `FlaxRuleTest`).

## Flor de índigo

Uma flor comum, do tipo das flores do jogo: quebra na hora, sem colisão, som de grama, solta a si mesma. Não cresce nem se espalha.

Aqui ela é da classe de flores do jogo, que exige um efeito de ensopado suspeito: o da centáurea, a flor azul do jogo (salto por 5 segundos). Fica nas etiquetas de flores pequenas do jogo e é desenhada no centro do bloco, sem o deslocamento que o jogo atual dá às suas, porque na 1.2.5 nenhuma flor se deslocava. Não há receita de ensopado com ela.

**No mundo.** O bioma decide o número de tentativas por chunk:

| Bioma | Tentativas |
|---|---|
| Floresta, selva | 1 |
| Planície | 4 |
| Os demais | 0 |

Cada tentativa sorteia um ponto do chunk com Y de 0 a 127 e faz 64 colocações em volta dele, até 7 blocos para cada lado na horizontal e até 3 na vertical, mais frequentes perto do centro. Uma colocação só vale no ar e onde uma flor se sustenta. Como o Y é sorteado em toda a faixa, muitas tentativas caem longe da superfície e não plantam nada.

A conta é a mesma aqui, com os passos de colocação do jogo atual; a faixa de Y continua de 0 a 127. Os biomas são só os três de mesmo nome (`plains`, `forest`, `jungle`), sem as variantes que o jogo ganhou depois.

**Farinha de osso.** A farinha de osso na grama pode fazer nascer a flor (decisão do dono, 2026-12-22). No jogo atual, cada ponto de grama tem 1 chance em 8 de receber uma flor, sorteada entre as features do bioma que estão na etiqueta de feature `minecraft:can_spawn_from_bone_meal`; a feature `indigo_flower` entra nessa etiqueta. Por isso a flor nasce só na planície, na floresta e na selva, os biomas que têm a feature, e com a mesma chance de cada outra feature sorteada ali. O peso do original, 10 contra 30 das flores do jogo somadas, e o sorteio dele em qualquer bioma não são reproduzidos.

## Corante índigo

Uma flor dá 2 corantes índigo. Ele é um corante azul: tinge de azul uma ovelha não tosquiada que ainda não seja azul, gastando um, e serve onde uma receita pede corante azul.

Receitas, todas sem forma, com um corante índigo mais:

| Ingredientes | Resultado |
|---|---|
| 1 lã | 1 lã azul |
| 1 corante branco | 2 corantes azul-claros |
| 1 corante verde | 2 corantes cianos |
| 1 corante vermelho | 2 corantes roxos |
| 1 vermelho e 1 rosa | 3 corantes magenta |
| 2 vermelhos e 1 branco | 4 corantes magenta |

Na 1.2.5 o branco era a farinha de osso e o verde, o corante de cacto; aqui são os corantes do jogo.

Nenhuma dessas receitas colide com as do jogo: as do jogo pedem o corante azul dele, não a etiqueta, então as duas convivem. O corante índigo tem a cor azul no componente de corante e entra nas etiquetas `c:dyes/blue` e `c:dyes`. A ovelha do jogo atual só aceita o que está em `minecraft:sheep_wool_dyes`, e por isso ele entra também nessa; nas de gato, lobo e tear, não, porque o original só tingia ovelhas.

## Linho

Planta de seis estágios, guardados de 0 a 5: de 0 a 3 está crescendo num bloco só; crescida, ocupa dois blocos, a metade de baixo no estágio 4 e a de cima no 5. Quebra na hora, sem colisão, som de grama. A altura da forma é 0,1 + 0,25 × estágio, até 1: 0,1; 0,35; 0,6; 0,85; 1; 1.

Terra arada **úmida** é a que tem umidade maior que zero.

- **Plantar.** A semente de linho vai na face de cima de uma terra arada úmida que tenha dois blocos de ar em cima. Gasta uma semente e nasce no estágio 0. Em qualquer outro caso nada acontece.
- **Crescer.** Num tick aleatório, um estágio de 0 a 3 sobe um com chance de 1 em 30, se a luz logo acima da planta for 9 ou mais, já descontada a noite, a terra arada de baixo estiver úmida e houver ar em cima. Ao passar de 3 para 4, a metade de cima aparece no bloco de ar. As duas metades da planta crescida não crescem mais. À noite, a céu aberto, o linho só cresce com luz de tocha ou de outro bloco, como no original; as plantações do jogo atual não descontam a noite (decisão do dono, 2026-12-22). No End só conta a luz de tocha ou de outro bloco, como na 1.2.5, em que o End não tinha luz do céu; a de hoje é sempre cheia e não vale para o linho (decisão do dono, 2026-12-23).
- **Farinha de osso.** Com as mesmas condições, a luz com a noite descontada e a regra do End incluídas, e sem o sorteio, leva qualquer estágio de 0 a 3 direto à planta crescida, de dois blocos. Na planta crescida não faz nada. Quando não faz efeito, a farinha não é gasta.
- **Continuar em pé.** A metade de cima precisa da metade de baixo sob ela. As outras precisam de terra arada embaixo, úmida ou seca; e, de 0 a 3, também de ar em cima: cobrir uma planta nova a quebra. A metade de baixo não exige nada do que está em cima: sem a de cima ela continua em pé, e a de cima não volta a crescer. A luz não quebra o linho. Ele não segura a terra arada: seca, sem água por perto, ela volta a ser terra, e o linho quebra.

**O que cai.** O bloco calcula o que solta, sem tabela de loot: mão, ferramenta, explosão e pistão dão o mesmo, salvo a Fortuna. Cada metade é quebrada e sorteada por si, então a planta inteira dá em dobro. Com Fortuna de nível F (0 sem o encantamento):

- **Linha:** só nos estágios 4 e 5, 1 + (0 a 2) + (0 a F). Sem Fortuna, de 1 a 3; com Fortuna 3, de 1 a 6.
- **Sementes:** 3 + F sorteios, cada um com a chance do estágio. Sem Fortuna, de 0 a 3.

| Estágio | 0 | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|---|
| Chance de cada semente | 1/8 | 2/8 | 3/8 | 4/8 | 5/8 | 5/8 |

**De onde vem a primeira semente.** Da grama baixa e da samambaia, com chance de 1 em 24. É a conta do original: a grama dava alguma semente 1 vez em 8, e o linho pesava 5 contra 10 do trigo. Aqui o linho é um sorteio à parte, e a chance da semente de trigo do jogo fica como é. Como a do trigo, ela não cai de planta cortada com tesoura; a Fortuna não a altera. Uma tabela de loot trocada por um datapack não recebe o sorteio.

## Fora desta área

Não há seringueira do RedPower (nem a muda, as folhas, a madeira ou a passada de árvores na selva): a do IndustrialCraft 2 já cumpre o papel. Ver `redpower-2.md` § Decisões.
