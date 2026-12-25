# Equivalent Exchange 2: anéis

O que os anéis do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP) fazem na mão e no inventário do jogador. O código fica em `com.goodoldtimes.ee2.ring`; o registro, em `Ee2Rings` e `Ee2Passive`; as tabelas, em `tools/tables/ee2-rings.json` e `ee2-passive.json`. As teclas e a barra rápida são as de `ee2.power`.

As citações `Arquivo.java:linha` apontam para `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`.

## Ligar e desligar

A tecla de alternar liga e desliga o anel que está na mão (`SwitchedItem`). Ligar toca o som de cura, desligar toca o de quebra, os dois com volume 0,8 e tom 1 dividido por um sorteio entre 0,8 e 1,2 (`ItemEECharged.java:337-347`). Ligado, o anel mostra a segunda textura. Desligado, volta a ser igual a um novo.

## Harvest Goddess Band

`good-old-times:harvest_goddess_band` (`HarvestRingItem`; as regras das plantas ficam em `Harvest`). Não empilha.

| Resultado | Receita |
|---|---|
| Harvest Goddess Band | mudas nos quatro cantos, Dark Matter dos lados, Iron Band no centro, dente-de-leão em cima e papoula embaixo; ou papoula em cima e dente-de-leão embaixo (`EEMaps.java:1301-1312`) |
| Bloco de grama | sem forma: o anel, ligado ou não, e um bloco de terra (`EEMaps.java:1072`). O anel fica na bancada, novo e desligado |

O centro de tudo é o bloco dos olhos do jogador. Com o anel na mão não se quebra nenhum bloco: a velocidade é zero (`ItemHarvestRing.java:282-284`).

### As plantas de cada classe

| Classe | No original | Hoje |
|---|---|---|
| Plantação | trigo | os blocos de `#minecraft:crops` que crescem por idade (`CropBlock`): trigo, cenoura, batata, beterraba e os que outros mods puserem lá. Ficam de fora os caules de abóbora e melancia e a verruga do Nether, que o original também ignora |
| Flor | dente-de-leão, flor vermelha, os dois cogumelos | `#minecraft:small_flowers` e os dois cogumelos |
| Mato | mato alto (um bloco só, com grama e samambaia) | grama baixa e samambaia |
| Haste | cana e cacto | os mesmos |
| Muda | muda de carvalho, pinheiro, bétula e selva | `#minecraft:saplings`, menos o propágulo ainda pendurado |
| Solo | terra e bloco de grama | os mesmos dois |
| Areia | areia | `#minecraft:sand` |

### Sempre, na barra rápida

A cada tick, em 5 blocos para cada lado (`ItemHarvestRing.java:292-294`), cada bloco sorteia por conta própria:

| Bloco | Condição | Chance | Vira | Linha |
|---|---|---|---|---|
| Plantação | ainda não madura | 1 em 600 | uma idade a mais | :298 |
| Bloco de grama | ar em cima | 1 em 4000 | grama baixa em cima | :305 |
| Terra | ar em cima | 1 em 800 | bloco de grama | :310 |
| Haste | ar em cima e nenhuma haste 4 blocos abaixo | 1 em 600 | um bloco a mais | :312-316 |
| Flor | metade das vezes (:322), ar a oeste sobre bloco de grama | 1 em 800 | a mesma flor a oeste | :334 |
| Flor | o oeste não serve, ar ao norte sobre bloco de grama | 1 em 1800 | a mesma flor ao norte | :327-328 |

A varredura lê o mundo já mudado e sobe, então uma haste pode crescer mais de um bloco no mesmo tick.

### Ligado

Gasta tempo: enquanto está ligado na barra rápida, consome a duração paga com combustível (`ItemHarvestRing.java:515-516`), e desliga sozinho quando não há como pagar. O crescimento de cima continua. A cada tick, em 5 blocos para cada lado (:353-355):

- **Plantação madura:** cai duas vezes, a primeira com 5% de chance para cada item, a segunda inteira, e some.
- **Plantação verde:** 1 em 400 de crescer uma idade (:368).
- **Flor e mato:** as mesmas duas quedas, e somem.
- **Haste com outra igual 4 blocos abaixo** (:376-377): a cana é cortada 3 blocos abaixo e o cacto 4 blocos abaixo; assim uma cana de cinco deixa o bloco da base e um cacto de cinco não deixa nenhum. O bloco cortado cai duas vezes, a primeira com 25%. O que estava em cima cai na hora, uma vez, como na 1.2.5; hoje a queda esperaria alguns ticks e o anel colheria a mesma haste de novo.

### Botão de atacar

Aduba. O som de clarão toca sempre (volume 0,7, `ItemHarvestRing.java:31`). O preço são 4 farinhas de osso (:252), pagas uma única vez, na primeira planta que aproveitaria o adubo. Sem elas nada acontece. Se essa primeira planta não é uma plantação, o som toca outra vez.

- **Mudas**, em 15 blocos para cada lado (:40-42): 25% de virar árvore (:188, :220), qualquer que seja a luz. Sem espaço, a muda fica como estava. No original a muda da selva dava um carvalho; aqui cada muda dá a sua árvore.
- **Em 3 blocos para cada lado:** a plantação cresce uma idade; a haste cresce até ficar com cinco blocos; a flor se copia para o oeste ou, sem ar ali, para o norte, sem olhar o chão (:130-165).

### Botão de usar

O clique num bloco planta, tirando cada muda ou semente do inventário:

| Clique em | Área | Planta | Linha |
|---|---|---|---|
| Terra arada | 11 × 11 | trigo, com sementes | :416-430 |
| Areia | 11 × 11, um a cada 5 blocos; a área anda 5 blocos para onde o jogador olha, a não ser que ele olhe para cima ou para baixo | cacto | :443-447 |
| Terra ou grama com água ao lado | 17 × 17, só onde também há água ao lado | cana | :476-490 |
| Terra ou grama sem água ao lado | 17 × 17, um a cada 4 blocos; mato em cima cai antes | muda de carvalho, senão pinheiro, senão bétula (:255-266) | :492-504 |

Um clique no mato vale pelo bloco embaixo dele, e o mato cai (:463-464).

Fora a cana plantada e as hastes adubadas, cada mudança do adubo, da colheita e do plantio solta fumaça 1 vez em 8. No crescimento lento, só hastes e flores soltam.

### Diferenças

- O anel respeita a proteção de blocos: nada é sorteado nem cobrado por um bloco que o jogador não pode mudar.
- O pedestal e o anel Arcane usam as mesmas chances e sempre soltam fumaça. `Harvest` recebe essa chance por parâmetro.
