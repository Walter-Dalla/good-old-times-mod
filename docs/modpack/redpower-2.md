# RedPower 2: visão geral

Fonte: **RedPower 2 pr5b2**, do modpack FTB Retro SSP (Minecraft 1.2.5), com sete módulos, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Os sprites do original são reaproveitados; o código e os textos são nossos. Este documento descreve o comportamento em palavras próprias.

## O que esta execução cobre

A primeira parte do RedPower 2: o módulo de mundo (minérios, pedras, plantas), o módulo de iluminação (lâmpadas), os itens de base (materiais, ferramentas de gema, tintas e pincéis) e a fornalha de liga. A fiação, os microblocos, os tubos e a eletricidade azul ficam para as execuções listadas em "Adiado".

Um documento por área:

- `redpower-2-minerios.md`
- `redpower-2-pedras.md`
- `redpower-2-plantas.md`
- `redpower-2-ferramentas.md`
- `redpower-2-pintura.md`
- `redpower-2-fornalha-de-liga.md`
- `redpower-2-lampadas.md`
- `redpower-2-ajustes.md`

## Decisões

Do dono do projeto (2026-12-13):

- Não há geração extra de esmeralda: a esmeralda do jogo é a do RedPower.
- Os blocos próprios são `basalt`, `basalt_cobblestone` e `basalt_brick`; o primeiro aparece como "Basalto".
- O vulcão procura lava entre Y -64 e -33 e é cortado no chunk e nos oito vizinhos.
- Os ajustes de musgo e de rachadura e a receita do tijolo entalhado 2 x 2 são recriados.
- A Disjunção vai em qualquer espada, com peso 10.

Do planejador (o dono pode revisar):

- Usam-se o cobre, a esmeralda, a pepita de ferro e a pepita de cobre do jogo.
- Não há seringueira do RedPower, nem passada de árvores na selva, nem as receitas de madeira de borracha: a madeira de borracha do IC2 já vira tábuas e, na fornalha, tronco de selva.
- As origens dos minérios sobem 4, como na passada do estanho, e só em pedra.
- As ferramentas de gema batem com o dano da 1.2.5 e a velocidade de ataque do jogo.
- Há um bloco de lâmpada por cor, com um estado aceso.
- Quando duas receitas da fornalha de liga servem, vale a de menor id.
- A semente de linho é um drop a mais da grama; a chance do trigo do jogo continua.

## Materiais

Preenchido pela execução dos materiais.

## Adiado

- Receita da fieira de diamante (precisa de microblocos; o fio fino e o cardador de lã só são obtidos então), serras de mão (as três de gema incluídas), receita da pastilha de silício, chave de fenda, mesa de projeto e os seus dois avanços: `redpower-microblocks`.
- Fios que voltam a derreter na fornalha de liga: `redpower-wiring`.
- Pincel que pinta um bloco (só o tubo é pintável): `redpower-tubes`.
- Bobina de cobre e motor blulétrico: `redpower-blutricity-frames`.
- Os 12 de resistência do basalto contra explosões do IC2 (as explosões do jogo veem 6).
