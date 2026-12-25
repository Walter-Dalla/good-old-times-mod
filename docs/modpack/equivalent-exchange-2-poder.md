# Equivalent Exchange 2: a base dos itens de poder

O que os itens de poder e a armadura do Equivalent Exchange 2 1.4.6.7 têm em comum: as teclas, o combustível, os modos de cada jogador, o turno de cada item na barra rápida e a trouxa de itens caídos. Em palavras próprias; os números trazem o arquivo e a linha do original, em `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/` (`mod_EE.java` na raiz, os demais em `ee/`).

## Teclas

O original olha sete teclas por tick, nesta ordem, só sem tela aberta (`mod_EE.java:195-197,273-342`):

| Tecla | Número | Quando age | Quem responde |
|---|---|---|---|
| Carregar | 1 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Liberar | 3 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Alternar | 2 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Função extra | 0 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Botão de ataque | 4 | uma vez por aperto (`EEBase.java:510-518`) | só o item da mão (`EEBase.java:520-526`) |
| Pulo | 5 | todo tick em que está apertado | só a armadura (`EEBase.java:1160-1168`) |
| Agachar | 6 | todo tick em que está apertado | só a armadura (`EEBase.java:1174-1183`) |

"O item da mão" é qualquer item carregável do mod na mão principal, mesmo um que não faça nada com a tecla: com ele na mão a armadura não recebe nada (`EEBase.java:528-537,551-575,613-634`). A mão vazia ou um item de outra origem deixa a tecla para a armadura (`ArmorKeys`).

Aqui o cliente manda cada aperto (`Ee2Power.KeyPayload`), seja o que for que esteja na mão, e o servidor decide. Pulo e agachar viajam como estado, só quando mudam (`Ee2Power.HeldPayload`), e quem precisa deles a cada tick pergunta a `Ee2Power.isHeld`. O servidor esquece o estado quando o jogador sai. O botão de ataque é a tecla de atacar do jogo; o original lia o botão esquerdo do mouse diretamente, mesmo com o ataque em outra tecla.

Um jogador morto ou espectador não usa as teclas.

## Combustível

Cada item de poder tem um medidor de combustível próprio, gravado na pilha (`fuelRemaining`, `ItemEECharged.java:22-28`; aqui o componente `good-old-times:ee2_fuel`). As fontes, a ordem e o que cada uma dá estão em `equivalent-exchange-2-materiais.md` § Como um custo é pago (`EEBase.java:1093-1133`). Uma compra tira de uma fonte só e soma ao medidor; o que sobra fica para o uso seguinte.

O medidor é um número de 16 bits (`ItemModEE.java:71-76`): uma dívida que passe de -32768 vira 32767. A peculiaridade foi mantida; toda escrita passa por `PowerPayer.setFuel`.

Não há uma regra única de compra. Cada tipo de item tem a sua (`FuelMeter`):

| Item | Compra | Cobra | Original |
|---|---|---|---|
| Ferramentas de área e catalisadores, por bloco | uma vez, quando há menos de 1 | o bloco só é trabalhado se sobrar mais de 0; quanto ele custa é de cada item | `ItemDarkHammer.java:176-195`, `ItemCatalystStone.java:42-51` |
| Vara de adivinhação | até duas vezes, quando há menos que o custo (2, 4 ou 8) | sempre, pago ou não: o medidor pode ficar negativo | `ItemDiviningRod.java:27-35,57` |
| Espadas e katar, por nível de carga ao liberar | quantas vezes for preciso até ter 16 | 16 ou nada; o que já comprou fica no medidor | `ItemDarkSword.java:46-68` |
| Tesouras num animal | até três vezes antes do primeiro nível e de novo depois de cada nível pago, também do último | 10 por nível, até a carga do item; sem carga, nada | `ItemDarkShears.java:177-206` |
| Pedras do corpo, da alma e da vida | uma vez, quando há menos de 4 | 4 ou nada | `ItemBodyStone.java:24-37` |

Com carvão vegetal, que dá 4, a vara alta pega dois por uso e a espada, quatro por nível.

Um jogador no criativo também paga. O aviso de falta de reagentes do original nunca aparece: a função que o daria sai antes de chegar a ele (`EEBase.java:418-420,439-441`).

### Duração

Os itens que ficam ligados compram tempo, não combustível: 16 ticks onde a compra comum daria 1 (`EEBase.java:1069-1091`). O tempo comprado **substitui** o que restava. Ele é do jogador e do item, não da pilha (`EEBase.java:661-677`): dois anéis iguais usam o mesmo relógio.

Alguns não pagam nada por ela: a Black Hole Band, a Gem of Eternal Density e as quatro pedras recebem 200 ticks (`ItemAttractionRing.java:166`, `ItemEternalDensity.java:228`, `ItemBodyStone.java:17`, `ItemSoulStone.java:21`, `ItemLifeStone.java:17`, `ItemMindStone.java:17`) e o Archangel's Smite, 100 (`ItemGrimarchRing.java:58`).

## Modos

Os modos são do jogador, não do item (`PowerState`): trocar de picareta não troca o modo. O original os guarda pela entidade do jogador até o jogo fechar, também depois da morte e de uma viagem de dimensão; aqui acabam quando o jogador sai do mundo ou do servidor. Nada é salvo.

| Modo | Estados, na ordem | Original (`EEBase.java`) | Linhas do chat (`mod_EE.java`) |
|---|---|---|---|
| Ferramentas | normal, alto, largo, longo | 912-945 | 103-106 |
| Martelo | normal, mega | 833-856 | 107-108 |
| Espada | só hostis, todas as criaturas | 858-879 | 109-110 |
| Relógio | parado, para a frente, para trás | 881-910 | 100-102 |
| Olho mercurial | extensão, criação, transmutação, pilar | 755-781 | 96-99 |
| Armadura, ofensivo | desligado, ligado | 783-806 | 111-112 |
| Armadura, movimento | desligado, ligado | 808-831 | 113-114 |

Todos seguem a mesma regra. Um modo começa **sem valor**. A primeira leitura (o item trabalhou, ou a armadura consultou) o põe no primeiro estado. Um aperto da tecla com o modo ainda sem valor também só o põe no primeiro estado, e o chat anuncia esse estado: parece que a tecla não trocou nada. Daí em diante cada aperto avança um, voltando ao primeiro depois do último.

Entre dois apertos que mudam um modo da armadura passam 20 ticks (`EEBase.java:551-564,613-634`), descontados uma vez por tick (`mod_EE.java:216-217`).
