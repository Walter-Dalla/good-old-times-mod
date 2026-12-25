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

### Diferenças do original

- **O corte de uma haste só tira haste.** O original olha só a haste e a de 4 blocos abaixo, e apaga o que houver 3 blocos abaixo da cana (`ItemHarvestRing.java:376-383`): entre duas canas separadas, uma em cima da outra, sumia o chão ou um baú com tudo dentro. Aqui esse bloco fica, e a cana plantada em cima dele cai uma vez, como caía quando o original lhe tirava o chão. O cacto corta o próprio bloco que foi conferido e nunca teve esse defeito.
- **Mantido do original:** se a cana de cima não está plantada logo acima do corte (há ar ou outro bloco entre os dois), nada a derruba, e o anel solta cana a cada tick enquanto as duas estiverem lá.
- O anel respeita a proteção de blocos: nada é sorteado nem cobrado por um bloco que o jogador não pode mudar.
- O pedestal e o anel Arcane usam as mesmas chances e sempre soltam fumaça. `Harvest` recebe essa chance por parâmetro.

## Black Hole Band

`BlackHoleBandItem`. Ligada na barra rápida, puxa a cada tick o que está caído em volta. É de graça: o tempo se renova sozinho, 200 ticks por vez (`ItemAttractionRing.java:166`).

- **O que puxa:** itens caídos e a bola de saque (`LootBallEntity`), com a mesma força (:27-93). Orbes de experiência são procurados e não são puxados (:155-160). Só conta o item caído do jogo, não uma classe que derive dele (:27).
- **Alcance:** procura em 10 blocos para cada lado (:144) e puxa até 6 blocos do ponto de atração (:34). O ponto fica meio bloco além dos olhos do jogador em cada eixo (:29-31).
- **Força:** em cada eixo, a distância × 0,02 × 6³ dividida pela distância total à quarta potência, limitada a 0,1 e multiplicada por 1,2 (:35-58): no máximo 0,12 por tick. É a mesma conta do baú (`AttractRule`). No ponto exato o original dividia por zero e perdia o item; aqui a força é zero.
- **Quando chega:** o anel não recolhe nada. O item entra pelo toque, como qualquer outro, com a espera normal. A bola de saque também se esvazia pelo toque: cada pilha que cabe inteira entra, as outras ficam nela (`EntityLootBall.java:135-158`). O anel não a marca como puxada; quem marca é o baú e a bolsa. Uma bola que está caída como item é puxada como item e se abre no toque (`equivalent-exchange-2-ferramentas.md`).
- **Botão de usar:** tira um bloco de líquido até 5 blocos à frente (:115). Só a fonte para o olhar. A ordem é água no bloco olhado, água em cima dele, lava nele, lava em cima dele (:126-134).

## Gem of Eternal Density

`EternalDensityItem`; as escolhas ficam em `DensityRule`. O tempo também é de graça, 200 ticks por vez (`ItemEternalDensity.java:228`).

**Ligada**, a cada tick (:136-165):

1. Se o EMC guardado paga o produto, e há espaço, faz um produto.
2. Escolhe o que consumir: o material mais barato do inventário; entre iguais, o do último espaço.
3. Consome um item do que foi escolhido e guarda o EMC dele.

O produto depende do que está sendo consumido (:109-134): é o primeiro que vale mais, na ordem ferro (256), ouro (2048), diamante (8192), Dark Matter (139264) e Red Matter (466944).

**Materiais** (`EEMaps.java:1472-1487`): pedregulho, terra, areia, rocha do Nether, areia das almas, cascalho, arenito (os três da 1.2.5), obsidiana, folhas, bloco de neve, ferro, ouro, diamante e Dark Matter. As folhas são hoje as de `#minecraft:leaves` que têm EMC.

**Os últimos 64 pedregulhos** não são escolhidos (:167-186). A escolha anterior, porém, vale enquanto não houver outra: se o pedregulho já era o escolhido e não sobra outro material, os últimos 64 também viram EMC. É o comportamento do original, mantido. O escolhido fica no item (`good-old-times:ee2_density_target`), mesmo desligado.

**Desligada**, devolve o EMC guardado, enquanto houver espaço: Red Matter, Dark Matter, diamante, ouro, ferro e, com o resto, pedregulho (:67-97).

Dentro do baú e da bolsa a condensação segue outra regra e não mudou (`equivalent-exchange-2-armazenamento.md`).

## Void Ring

`VoidRingItem`. Faz o que a Black Hole Band e a Gem of Eternal Density fazem, ligado e desligado (`ItemVoidRing.java:221-230`), e o botão de usar tira líquido do mesmo jeito (:184-218). Não conta tempo.

**Tecla de soltar:** teleporta para onde o jogador olha, até 150 blocos (:120), também com o anel desligado. Uma fonte de líquido para o olhar.

- O destino é o bloco encostado na face olhada; na face de baixo, dois blocos abaixo (:129-151). Só vai se os dois blocos do corpo são ar (:166).
- O jogador chega ao canto do bloco, não ao meio (:167), como no original.
- A altura de queda volta a zero e saem 32 partículas de portal, mesmo quando não há espaço (:153-164, :170).

## Talisman of Repair

`RepairTalismanItem`. Age em qualquer espaço do inventário, sem ligar. A cada tick, para cada item dos 36 espaços e depois de cada peça da armadura vestida, gasta um pó de covalência e conserta uma parte fixa (`ItemRepairCharm.java:24-58`). Só conserta quando o desgaste é de pelo menos essa parte. Dois talismãs trabalham em dobro.

A parte e o pó de cada um dos 49 itens do original vêm de `ItemRepairCharm.java:60-172`, lidos por `tools/extract/ee2-repair-charm.py` para `data/good-old-times/ee2/repair_charm.json`.

**Escolha nossa:** os 37 itens dos mods recriados que o pó de covalência conserta na bancada também entram. O original não tem número para eles. O tipo e a quantidade de pós são os da receita (`repair.json`), e cada pó conserta a durabilidade total dividida por essa quantidade, arredondada para cima.

## Archangel's Smite

`good-old-times:archangels_smite` (`ArchangelsSmiteItem`). Atira flechas que perseguem o alvo. Não empilha e tem uma textura só.

**Receita** (`EEMaps.java:1271-1273`): arcos nos quatro cantos, penas em cima e embaixo, Dark Matter dos lados e Iron Band no centro.

| Comando | O que faz | Linha (`ItemGrimarchRing.java`) |
|---|---|---|
| Botão de usar | uma flecha | :46-54 |
| Botão de atacar | até dez flechas, enquanto houver com que pagar | :100-105 |
| Tecla de alternar | liga e desliga; ligado na barra rápida, uma flecha por tick | :66-68 |
| Tecla de soltar | também liga e desliga, com os sons mais graves (tom 0,8 no lugar de 1) | :75-85 |

- **Preço de cada flecha** (:14-26), o primeiro que o jogador tiver: 14 pontos de uma estrela de Klein, 1 flecha, 14 terras, 14 areias ou 14 pedregulhos.
- **Tempo:** é de graça, 100 ticks por vez (:58). Só as flechas custam.
- **Som:** o do arco, com volume 0,8 e tom 0,8 dividido por um sorteio entre 0,8 e 1,2. Toca uma vez por comando, mesmo sem flecha, e mais uma por flecha (:38, :47, :101).

### A flecha

`good-old-times:grim_arrow` (`GrimArrowEntity`), desenhada como a flecha do jogo: `RenderGrimArrow.java` usa a mesma forma, escala e tremor. É vista a 300 blocos (`mod_EE.java:91`).

- **Saída:** dos olhos do jogador, 0,16 para o lado e 0,02 acima, com até 1 grau de desvio em cada ângulo (`EntityEEProjectile.java:50-64`). Velocidade 1,5 (`EntityGrimArrow.java:68`).
- **Voo:** não perde velocidade, nem na água (:146). Sem alvo, cai 0,03 por tick (:65, :171-173).
- **Alvo:** a partir do quarto tick de voo, a criatura viva mais próxima que ela enxerga em 16 blocos para cada lado, menos quem atirou (:177-228). Vale qualquer criatura, inclusive animais mansos. A cada tick ela aponta para o meio do alvo, com um desvio pequeno sorteado para cada flecha (:67, :193). Se o alvo morre ou some de vista, escolhe outro.
- **Acerto:** 4 de dano, sempre (`EntityEEProjectile.java:81`), numa margem de 0,3 em volta do corpo (:77). Contra tudo que não é jogador, cada flecha fere, mesmo logo depois de outra (:196-198). Quem atirou só pode ser atingido a partir do quinto tick (:318). Uma flecha destas não acerta outra (`EntityGrimArrow.java:203-205`).
- **Presa num bloco:** some depois de 1200 ticks (`EntityEEProjectile.java:83`). A do jogador pode ser recolhida como uma flecha comum, qualquer que tenha sido o preço; a do pedestal, nunca (:303-315).
- **Golpe de 8 ou mais de dano:** a flecha sai para onde o atacante olha e passa a perseguir quem a atirou (`EntityGrimArrow.java:113-136`).

O pedestal solta a flecha parada, com `GrimArrowEntity.shootAt`: ela cai por três ticks e então busca o próprio alvo (`TilePedestal.java:1023-1037`). Sem dono, ela pode perseguir também jogadores.

**Escolha nossa:** suportes de armadura e espectadores, que não existiam na 1.2.5, não são alvos.

## Ring of Arcana

`good-old-times:ring_of_arcana` (`ArcaneRingItem`). Reúne os anéis da ignição, zero, Vendaval e da colheita, um elemento por vez. Não empilha nem carrega (`ItemArcaneRing.java:26-28`). Onde o efeito é igual ao de um dos quatro, roda o código daquele anel.

**Receita** (`EEMaps.java:1281-1294`), sem forma: os quatro anéis, em qualquer estado, e 5 Red Matter. O anel zero e o da colheita ficam na bancada, novos; o da ignição e o Vendaval são gastos (`EEItem.java:172-177`). O original tem um gancho que limparia a bancada toda (`EEBase.java:986-990`), mas nada põe o anel na lista que ele consulta (`EEMaps.java:1458`, sem quem o chame). O anel faz gelo com um balde de água e grama com terra (`EEMaps.java:1071,1073`), e fica na bancada, novo.

**Elemento.** A tecla da função extra troca, na ordem gelo, fogo, vento, terra (`:940-956`), sem som nem mensagem. Um anel novo mostra gelo e vira fogo no primeiro tick em um inventário (`:660-663`). Cada elemento tem duas figuras, desligado e ligado (`:958-985`). Fica salvo no item (`good-old-times:ee2_arcane_mode`) e continua valendo depois de reabrir o mundo: decisão do dono, EC3. O original compara o elemento pela identidade do texto, e nada funcionava até apertar a tecla.

| | Gelo | Fogo | Vento | Terra |
|---|---|---|---|---|
| Uso no ar (`:838-868`) | bola de neve | o clarão da ignição (EC1) | projétil de vento | nada |
| Tecla liberar (`:785-801`) | congela a 1 bloco de cada lado (`:803-836`) | parede de fogo de carga 10: 61 de largura (`:602-650`) | um raio (`:69-95`) | aduba, por 4 farinhas de osso (`:138-140,393-600`) |
| Ligado, por tick | o anel zero ligado (`:732-778`) | o anel da ignição ligado (`:669-730`) | empurra (`:41-67`) | colhe (`:324-379`) |
| Só por estar na barra | – | – | – | cresce (`:170-220`) e apaga o fogo nos 3 por 3 na altura dos pés (`:162-168`) |

- **Clique em terra, areia ou terra arada:** planta como o anel da colheita, em **qualquer** elemento (`:223-318`). Num bloco que não serve, vale o uso no ar.
- **Raio da tecla liberar:** cai em um monstro a até 5 blocos dos olhos que esteja a céu aberto, com qualquer tempo, de graça e sem som próprio. O seguinte só depois de 20 ticks (`:78-95`).
- **Vento ligado:** a mesma força do Vendaval sobre monstros, flechas e bolas de fogo a até 5 blocos. Cada alvo a céu aberto tem 1 chance em 1200 por tick de levar um raio (`:97-136`). Se não há trovoada, começa uma de 300 ticks (`:63-66`).
- **Fumaça:** as plantas soltam sempre, e não 1 vez em 8 (`:200,341`).
- **Quebra blocos normalmente**, ao contrário do anel da colheita: a classe não muda a velocidade.
- **Sempre, em qualquer elemento, ligado ou não:** não queima (`EEMaps.java:980`), nenhuma queda fere (`:880-882`) e o jogador pode voar de graça (`mod_EE.java:377-379`). Com uma maça na mão a distância da queda não é zerada, como no Vendaval.

**Preço.** Ligado, custa 1 tick de tempo pago por tick (`mod_EE.java:458-480`). O vento paga mais 1, do seu próprio efeito (`:886-897`): 2 por tick. Gelo e fogo agem **antes** da cobrança (`:899-905`), então sem combustível cada vez que se liga ainda rende um tick; a terra só colhe depois de paga (`:914-918`). Crescer é de graça.
