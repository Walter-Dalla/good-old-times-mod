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

## Relógio

`WatchItem`; carga máxima 4 (`ItemWatchOfTime.java:15`), chamada `c` abaixo. Dois efeitos são passivos e grátis: valem a cada tick na barra rápida, com o relógio ligado ou não.

- **Frear** (`ItemWatchOfTime.java:22-41,57-61`): tudo o que estiver a até 10 blocos dos olhos do jogador, para cada lado, tem a velocidade horizontal dividida por 2, 6, 12, 257 ou 626, com carga 0 a 4: `(c+1)·(c+2)` até a carga 2 e `(c+1)⁴ + 1` nas outras. A velocidade vertical não muda. Escapam os itens caídos, a experiência, a flecha do Archangel's Smite e os projéteis do mod (essências e lentes). O jogador dono também escapa; aqui escapam todos os jogadores, porque o original só conhecia um.
- **Hora do dia** (`ItemWatchOfTime.java:49-55`): a tecla de função extra roda o ciclo parado, para a frente, para trás (`PowerState.Mode.WATCH`). A cada tick a hora anda `2c` a mais ou a menos, além do tick normal. Com carga 0 nada anda.
- **Apressar as máquinas:** ligado, conta no fator de tempo da dimensão com peso `c + 1` (`mod_EE.java:345-362`; `TimeFactor`). Só isso é pago: `(c + 1)²` ticks de duração por tick (`mod_EE.java:459-467`).

**Dois relógios ligados** (`ItemWatchOfTime.java:63-73`): no seu turno, o relógio se liga ou desliga uma vez para cada par ordenado de relógios ligados na barra. O alvo é sempre ele mesmo, e não o outro, o que dá resultados curiosos, conferidos executando o laço do original: de dois ligados, o primeiro se desliga; de três, só o primeiro fica; um desligado antes de dois ligados se liga, e os outros se desligam.

Diferenças:

- A 1.2.5 tinha uma hora só para todas as dimensões. Aqui o relógio move a do mundo normal, de onde quer que o jogador esteja.
- A hora de hoje não desce abaixo de zero. Ao passar dali para trás, ela salta oito dias para a frente: a hora do dia e a lua ficam as mesmas.
- Um barco ou uma montaria guiados por um jogador são movidos hoje pelo cliente dele, e não são freados.

`WatchItem.slow(level, box, charge)` freia uma vez o que estiver na caixa e devolve o que freou; é também a regra do relógio no pedestal, que além disso freia a queda (`TilePedestal.java:1137-1155`).

## Olho mercurial

`MercurialEyeItem`, `MercurialRule`; carga máxima 4 (`ItemMercurialEye.java:14`), chamada `c`.

**Espaços.** Dois, do jogador e não do item: a estrela que paga e o bloco alvo. Todos os olhos do jogador mostram os mesmos (`ItemMercurialEye.java:83-133`; `MercurialState`). O original salvava com o mundo as duas pilhas e o lugar de cada uma (chave `Items`, `MercurialEyeData.java:100-126`), pelo nome do jogador; aqui, pelo UUID.

**Usar num bloco.** Toca sempre o som de parede (`ItemMercurialEye.java:136`). Nada mais acontece se faltar a estrela ou o alvo, se o alvo não tiver valor ou não for um bloco, ou se o bloco clicado ou o alvo guardar conteúdo (`:142-176`); as novas valem como blocos comuns. Os itens que na 1.2.5 eram separados do seu bloco (portas, camas, cana, bolo, caldeirão, repetidor, verruga do Nether e os de nome diferente, como a redstone) não servem de alvo nem são transmutados.

**Ponto de partida** (`:181-231`):

- clicada uma camada de neve, vale o bloco coberto (face de cima) ou o de trás e um acima (faces laterais);
- no modo de criação, o cubo à frente da face; nos outros, o próprio.

**Modos** (tecla de alternar, `PowerState.Mode.BUILD`):

| Modo | Forma | O que faz |
|---|---|---|
| extensão, criação | parede, `c` para cada lado (`equivalent-exchange-2-areas.md`) | põe o alvo nos espaços livres |
| transmutação | a mesma parede | troca pelo alvo os blocos que têm valor; os espaços livres ficam |
| pilar | 3 × 3, `3 + 3c` para dentro da face | põe o alvo nos espaços livres; cada coluna atravessa um bloco sólido até a quinta camada, e para num que esteja mais fundo (`:412-418`) |

Espaço livre é ar, água, lava, grama, samambaia ou camada de neve (`:416,461`). A grama solta sementes como com Fortuna I, um bloco acima, mesmo que a estrela não pague o bloco (`:420-422,478-480`).

**Preço.** Cada bloco custa o EMC exato do alvo, tirado da estrela do olho, ou não é posto (`:17-31`). Transmutar cobra a diferença, ou a devolve; se a devolução não couber inteira na estrela, o bloco não muda (`:33-63`). A primeira troca de cada uso toca o som outra vez (`:466-469`). Um bloco em oito solta fumaça.

**Tela** (tecla de função extra; `GuiMercurial.java`, `ContainerMercurial.java`): 171 × 134, sem botões.

| Elemento | Posição |
|---|---|
| título | 52, 6 |
| "Klein" e o EMC da estrela | 5, 24 e 5, 34 |
| "Target" e o valor do alvo | 124, 24 e 124, 34 |
| "Inventory" | 5, 44 |
| espaço da estrela, que aceita qualquer item | 51, 26 |
| espaço do alvo, só o que tem valor ou o tomo (`SlotMercurialTarget.java:20-22`) | 105, 26 |
| inventário e barra rápida | a partir de 6, 55 e 6, 113 |

O clique com Shift não faz nada (`ContainerMercurial.java:45-47`). O original tinha uma regra que jogava fora um olho posto no espaço, mas ela nunca agia: o dono dos dados nunca era preenchido (`MercurialEyeData.java:27-32,63-68`).

Diferenças:

- Um bloco que não pode ficar onde foi posto cai como item, como a tocha fazia.
- Cercas e semelhantes já nascem ligadas aos vizinhos.
- Onde o jogador não pode editar, e fora da altura do mundo, nada é posto nem cobrado.

## Varas de adivinhação

`DiviningRodItem`, `DiviningRule`. Três varas: baixa, média e alta (os danos 0, 1 e 2 do original, chamados `t`).

- **Usar num bloco** lê uma coluna de 3 × 3, de um bloco à frente da face até 3, 16 ou 64 blocos para dentro dela: 5, 18 ou 66 de fundo (`ItemDiviningRod.java:34,69-71`).
- **Preço:** 2, 4 ou 8 unidades de combustível, conforme o alcance e não a vara. Compra no máximo duas vezes, e lê mesmo sem pagar: o combustível fica negativo (`:27-32,57`).
- **Espera:** 60, 30 ou 20 ticks (`60 / (t + 1)`), guardada no item. Durante ela a vara não responde (`:26,36`).
- **Valor de cada bloco** (`:74-133`): o EMC dele; se não tiver, o do que ele solta agora; se não tiver, o do resultado dele na fornalha. Bloco sem nenhum dos três não entra na conta.
- **O que o bloco solta** é perguntado de um jeito torto, reproduzido em `DivinedDropRule`: o item, com o número do bloco no lugar do metadado; o valor desse item, com o metadado do bloco (`:92,95`; `EEMaps.java:328-334`, sem recuar para o metadado 0). Só importa para os blocos sem valor próprio da tabela abaixo. O que ele solta é sorteado duas vezes, uma para ver se vale algo e outra para o valor (`:91-96`); por isso um bloco de cogumelo pode entrar na conta valendo zero.
- **Resposta** (`:138-147`): a média, arredondada para baixo e com o ".0" do original. É a única linha da vara baixa; a vara média acrescenta o maior valor, e a alta, o maior, o segundo e o terceiro.
- **Sem nada de valor** na coluna, a conta divide zero por zero e a resposta é "NaN", como no original (`:138`).
- **Segundo e terceiro** são os maiores que foram superados durante a leitura, na ordem x, y, z (`:75-87`). Um valor alto lido depois do maior de todos não aparece: diamante, ferro e carvão, nesta ordem, dão segundo e terceiro zero.
- **Alcance** (tecla de alternar, `:151-175`): a vara média roda curto e médio; a alta, curto, médio e longo; a baixa só tem o curto. As três anunciam o alcance no chat.

| Bloco | O que a vara lê | Original |
|---|---|---|
| minério de lápis-lazúli | 4 a 8 bolsas de tinta (8 cada), e não lápis (864) | `OreBlock.java`; `EEMaps.java:537-547` |
| minérios de rubi, safira e nikolita | nada: com o número 141 o minério responde que solta a si mesmo | `BlockCustomOre.java:25-27` do RedPower |
| trigo, caules, verruga do Nether, linho, cama, bolo | nada | `WheatBlock`, `StemBlock`, `NetherWartBlock`, `BedBlock`, `CakeBlock`; `BlockCustomCrops.java:52-54` |
| fio de redstone, terra arada, cana, repetidor, placa, portas | o item, só no estado que era o metadado 0 (sem sinal, seca, idade 0, virado para o sul com atraso 1, rotação 0, metade de baixo para o leste e fechada); placa de parede, nada | `EEMaps.java:328-334` |
| bloco de cogumelo | 0 a 2 cogumelos, só com os poros em todas as faces | `MushroomBlock.java` |
| laje dupla | as duas lajes que solta | `StoneSlabBlock.java` |
| suporte de poções | 1539: o valor era do bloco, e o item não tem | `EEMaps.java:640` |

| Mensagem do original | Linha | Chave (`message.good-old-times.ee2.divining.`) |
|---|---|---|
| "Divining suggests a value around... " | 138 | `average` |
| " Best found: " | 141 | `best` |
| " Best found: ", " Second: ", " Third: " | 141 | `best_three` |
| "Divining rod short range", "mid range", "long range" | 157-159 | `range.short`, `range.mid`, `range.long` |

Diferenças:

- Blocos em partes do mundo não carregadas não são lidos.

## Diferenças do original

As de cada aparelho estão na seção dele. Esta vale para o olho e para as varas:

- **Todo estado de um bloco tem o valor do bloco.** O original pergunta o valor pelo número e pelo metadado do bloco no mundo, sem recuar para o metadado 0 (`EEMaps.java:328-334`; `ItemMercurialEye.java:463-465`; `ItemDiviningRod.java:74`). O metadado também guardava a posição, e por isso muitos blocos colocados não valiam nada: tochas, escadas de mão, alavancas, baús e fornalhas sempre; escadas, trilhos, alçapões e portões, menos numa posição. O olho não os transmutava e a vara não os contava. Aqui eles valem o mesmo em qualquer posição.
- **As espécies de um bloco têm o valor delas.** Pela mesma conta, as tábuas de abeto, bétula e selva, o arenito cinzelado e o liso, a grama e a samambaia tinham valor como item e nenhum como bloco: o olho os punha de graça, devolvia o valor inteiro do bloco que trocava por eles (`ItemMercurialEye.java:22-26,51-58`) e não os transmutava. Aqui eles custam e valem o que o item vale.
- **Exceção: um bloco que guarda mais de um do seu item não é transmutado.** É o caso da laje dupla e, entre os de hoje, dos grupos de velas, pepinos-do-mar, ovos de tartaruga, pétalas e folhas secas, das camadas de neve, do cogumelo-prateleira crescido e do que se prende a mais de uma face, como o líquen luminoso. O olho credita um item só, e os outros se perderiam. A laje dupla também não era transmutada no original: o bloco 43 não tem valor (`EEMaps.java:519-590` só registra o 44).
