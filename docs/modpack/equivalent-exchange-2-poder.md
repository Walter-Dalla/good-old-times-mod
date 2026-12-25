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

## Barra rápida

A cada tick do servidor, cada um dos nove itens da barra rápida tem um turno, na ordem dos espaços (`mod_EE.java:450-499`; `HotbarTicker`). O resto do inventário e a mão secundária não têm. Em cada turno:

1. o efeito de estar na mão, se for a pilha da mão principal;
2. o efeito passivo, ligado ou não;
3. se o item está ligado e tem duração: gasta o tempo que resta (1 por tick; o Watch of Flowing Time, (carga + 1)²); se acabou, renova; se ainda assim não há tempo, o item se desliga como se a tecla fosse apertada; se há, age;
4. se o segundo modo está ligado (só o Swiftwolf's Rending Gale): o passo 3 outra vez, gastando 2.

O turno é da pilha e o tempo é do item: dois anéis iguais ligados gastam o mesmo tempo duas vezes por tick e agem duas vezes. O tempo já pago não se perde ao desligar o item.

No original, um segundo modo sem combustível apertava a tecla do **primeiro** modo a cada tick, ligando e desligando o outro com o som repetido (`mod_EE.java:489-494`). Aqui ele só se desliga (`Ee2HotbarItem.switchOffSecondMode`), por decisão do dono.

Só estes têm duração (`EEMaps.java:954-968`): os anéis da colheita, da ignição, do lobo, de zero e arcano, o relógio, o Archangel's Smite, a Black Hole Band, a Gem of Eternal Density e as quatro pedras. Um jogador morto ou espectador não tem turnos.

## Trouxa

O que uma ferramenta de área produz não cai bloco a bloco: junta-se numa lista (`DropList`), que no fim da ação cai como uma bola de saque só, mesmo que seja uma pilha só; sem nada na lista, nada cai (`ItemEECharged.java:81-128`).

Há duas formas de bola de saque, descritas em `equivalent-exchange-2-armazenamento.md` § Loot ball:

| Forma | Quem a cria |
|---|---|
| o **item** `loot_ball`, caído no chão como outro item | todos os itens que usam a lista: picaretas, pás, machados, martelos, tesouras, katar, estrela da manhã, catalisador e lente (`ejectDropList`) |
| a **entidade** `loot_ball` | só as explosões: a da combustão (`Combustion.java:213,221`) e a das novas (`ExplosionNova.java:226,234`) |

O item nasce meio bloco acima do ponto dado, espera 10 ticks para ser pego e dá um pequeno salto: 0,2 para cima (até 0,1 a mais ou a menos) e até 0,12 para cada lado (`ItemEECharged.java:108-128`). O ponto é de cada ferramenta: o bloco usado, ou o jogador quando ela age à distância.

A ordem das pilhas dentro da bola segue um jeito próprio de juntar (`ItemEECharged.java:150-228`; `DropListRule`). A cada item novo, as pilhas iguais que já estão na lista se juntam; depois o item novo olha **só a primeira** pilha: completa-a, se for igual, ou vai para o fim da lista, mesmo que haja uma pilha igual no meio, com a qual só se junta na próxima vez. Por isso a bola pode trazer duas pilhas incompletas do mesmo item. Ao cair, as pilhas passam mais uma vez pela mesma regra.

Duas correções, porque o original apagava itens:

- **Resto de uma pilha cheia.** Com uma pilha só na lista, o que passava do máximo dela sumia. Aqui vira outra pilha.
- **Dados da pilha.** Juntar pilhas apagava o nome e os encantamentos. Aqui só se juntam pilhas iguais em tudo.
