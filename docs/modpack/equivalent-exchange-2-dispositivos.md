# Equivalent Exchange 2: pedras, relógio, olho e varas

Os aparelhos de mão do Equivalent Exchange 2 1.4.6.7: as quatro pedras, o Watch of Flowing Time, o Mercurial Eye e as três varas de adivinhação. Em palavras próprias; os números trazem o arquivo e a linha do original, em `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. Teclas, combustível, duração, modos e o turno na barra rápida são os de `equivalent-exchange-2-poder.md`.

Nenhum deles tem valor de EMC, como no pacote, nem se empilha, se gasta ou se encanta.

## Receitas

| Item | Receita | Original (`EEMaps.java`) |
|---|---|---|
| Pedra do corpo, da alma, da mente | açúcar, pó de pedra luminosa ou livro em cima e embaixo; matéria vermelha dos lados de um lápis-lazúli | 1252-1263 |
| Pedra da vida | as do corpo e da alma juntas | 1260 |
| Relógio | matéria escura nos cantos, relógio no meio, obsidiana e pedra luminosa nos lados, nas duas posições | 1360-1367 |
| Olho | matéria vermelha no meio, diamante embaixo, obsidiana nos cantos de cima, blocos de tijolos no resto | 1368-1371 |
| Varas | oito pós de covalência do nível dela em volta de um graveto (baixa) ou da vara anterior | 1313-1323 |

## Pedras do corpo, da alma e da vida

Uma regra só (`StoneItem`), com dois interruptores: alimentar e curar.

- **Servir** (`ItemBodyStone.java:39-43`, `ItemSoulStone.java:43-47`, `ItemLifeStone.java:39-48`): com menos de 19 de comida, paga e dá 1 de comida, com saturação de modificador 1; com menos que a vida cheia, paga e cura. A da vida faz as duas coisas, nesta ordem, e paga cada uma.
- **Preço:** 4 unidades de combustível, ou nada feito (`ItemBodyStone.java:24-37`).
- **Usar ou liberar:** toca o som de cura, mesmo sem nada a fazer, e serve uma vez, curando 2 (`ItemBodyStone.java:45-53,78-83`; `ItemSoulStone.java:49-56,72-77`; `ItemLifeStone.java:50-57,83-88`).
- **Ligada, na barra rápida:** serve uma vez a cada 10 ticks, curando 1 (`ItemBodyStone.java:60-67`, `ItemSoulStone.java:63-70`). As do corpo e da alma só contam os ticks em que fazem falta. A da vida conta todos e testa comida e vida em separado, servindo tudo em cada teste: com as duas em falta, serve duas vezes (`ItemLifeStone.java:63-77`). Só ela toca o som ao curar ligada (`ItemLifeStone.java:46`).
- **Ficar ligada** não custa: a duração de 200 ticks se renova de graça (`ItemBodyStone.java:15-18`).
- **Golpe:** as da alma e da vida têm dano -2 (`ItemSoulStone.java:12`, `ItemLifeStone.java:12`): bater com elas não tira vida. As do corpo e da mente batem como a mão vazia.

O contador de 10 ticks era do item, um só para o jogo inteiro; aqui é de cada jogador, porque com dois jogadores um tiraria a vez do outro. O limite de 20 de vida virou a vida máxima do jogador, que na 1.2.5 era sempre 20.

## Pedra da mente

`MindStoneRule`; `ItemMindStone.java:43-71`.

- **Ligada:** a cada tick tira 1 ponto da barra de experiência e o guarda. Quando a barra tem menos de um ponto e o jogador tem nível, vai o **nível inteiro** abaixo, de uma vez: com a barra vazia, sai um nível por tick.
- **No nível 0** ela continua a guardar 1 ponto por tick, e a barra fica abaixo de zero: é uma dívida do jogador.
- **Usar:** devolve os pontos um a um até completar um nível ou a pedra esvaziar. A dívida é paga primeiro. Sem som.
- **Ficar ligada** não custa, como nas outras.

Um nível vale o que o jogo de hoje pede por ele (7 + 2n, depois 5 e 9 a mais por nível), e não o que a 1.2.5 pedia. É o mais perto do original: a pedra sempre guardou "um nível" pela conta do próprio jogo, e assim tirar e devolver continuam a se equilibrar.

Na 1.2.5 a experiência ganha abatia a dívida (`PlayerEntity.java:1246-1258`); hoje o primeiro ponto a perdoaria, e o que a pedra guardou sairia de graça. `ExperienceDebtMixin` mantém a dívida. A barra abaixo de zero aparece vazia, é salva com o jogador e acaba quando ele morre, como no original.
