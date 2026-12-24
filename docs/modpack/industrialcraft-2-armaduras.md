# IndustrialCraft 2: armaduras

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/` (abaixo, `R`). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`. A carga dos itens elétricos (EU guardada no item, nível, limite de transferência) está em `docs/modpack/industrialcraft-2-itens.md`.

Código: pacote `com.goodoldtimes.ic2.item`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `ArmorRule` faz a conta da armadura elétrica e das botas de borracha, `JetpackRule` um tick de voo dos jetpacks e `QuantumRule` os efeitos do traje quântico, com o estado de cada jogador num objeto que quem chama cria e descarta. O lado do mundo (itens, gancho de dano, teclas) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo). Dano em pontos de vida (meio coração = 1).

Decisões do dono que valem para este documento:

- **Teclas.** ALT, Boost e Mode Switch como na 1.2.5: Alt esquerdo, Ctrl esquerdo e M por padrão, configuráveis nas opções de controle. Pular e andar para frente são as teclas do jogo.
- **Velocidade das calças quânticas ao correr.** O modpack liga `enableQuantumSpeedOnSprint=true` (`original/config/IC2.cfg`): o impulso das calças vem ao correr (sprint), não ao segurar Boost.
- **Teto do jetpack.** A altura de construção do nível no lugar dos 256 fixos da 1.2.5; o jetpack elétrico vai até essa altura ÷ 1,28.
- **Ataque.** O tempo de recarga de ataque do jogo atual vale para todo item deste documento.

## Armadura elétrica

Peças que guardam EU e gastam carga no lugar de durabilidade (`R/ic2/common/ItemArmorElectric.java`). Não aceitam encantamento nem conserto.

**Parte de cada peça.** A parte do golpe que uma peça segura é a fração do encaixe vezes a razão da peça:

| Encaixe | Fração |
|---|---|
| capacete | 0,15 |
| peitoral | 0,40 |
| calças | 0,30 |
| botas | 0,15 |

As quatro frações somam 1: um traje completo de razão 1 segura o golpe inteiro.

**Limite pela carga.** O limite da peça é carga ÷ EU por dano (divisão inteira), comparado com o golpe × 25: ela segura no máximo limite ÷ 25 pontos. Peça com 0 EU por dano (as mochilas) não segura nada.

**Gasto.** O que a peça segurou vira dano da peça: a parte inteira dos pontos seguros, no mínimo 1 quando segurou alguma coisa. A peça gasta esse dano × EU por dano, mesmo além do limite de transferência; se a carga não bastar, gasta o que tiver.

**Pontos de armadura mostrados.** round(20 × fração × razão): 3, 8, 6 e 3 num traje nano. São o atributo de armadura da peça e servem só para a barra: o passo abaixo usa a parte da peça, não esses pontos. Um traje nano vazio, com 20 pontos na barra, deixa passar o golpe inteiro.

**Combinação das peças.** Quem veste ao menos uma peça do IC2 com lugar próprio no passo (`Ic2ArmorDamage.Absorbing`) passa pelo passo de armadura do Forge do modpack (`.reference/ftb-retro/decompiled-named/minecraft-1.2.5-forge/forge/ArmorProperties.java`), escrito em `ArmorRule.apply`. Trazem o passo as peças dos trajes nano e quântico, as mochilas e as botas de borracha, e também o jetpack, o jetpack elétrico, o capacete solar e as botas estáticas, que entram com parte 0: não seguram nada e não gastam nada. A armadura de bronze e o colete composto são armadura comum: sozinhos não trazem o passo.

1. O golpe é contado em vinte e cinco avos de ponto (golpe × 25). Cada peça entra com uma prioridade, a parte que segura e um limite.
2. As peças agem por prioridade, a maior primeiro; cada nível de prioridade segura a sua parte do que o nível anterior deixou. As botas de borracha têm prioridade 10 numa queda; todas as outras peças, 0.
3. Dentro de um nível, se as partes somam mais que 1 (o traje quântico soma 1,04), cada uma é dividida pela soma. Uma parte que passa do limite da peça é cortada nele, e as peças seguintes do nível voltam a dividir pela soma nova só se ela ainda passar de 1.
4. A peça que segurou alguma coisa se gasta em max(1, parte inteira dos pontos seguros).

Exemplo: um golpe de 10 num peitoral nano com 1000 EU. O limite é 1000 ÷ 40 = 25, e a parte seria 0,40 × 250 = 100; o peitoral segura 25, isto é, 1 ponto, gasta 40 EU e passam 9. Com a carga cheia (limite 2500) ele segura 4 e passam 6.

- **Fontes de dano.** A armadura elétrica segura toda fonte, gastando carga: golpes, queda, fogo, afogamento, fome, magia e vazio, inclusive as da etiqueta `#minecraft:bypasses_armor`. As botas de borracha só agem na queda (`#minecraft:is_fall`).
- **Armaduras comuns.** Com uma peça do IC2 vestida, cada outra peça de armadura entra no mesmo passo com prioridade 0, parte = os seus pontos de armadura ÷ 25 e limite = durabilidade restante + 1, e perde a durabilidade do item 4, a não ser que o seu material resista à fonte (a netherita e o fogo ou a lava): ela segura a sua parte e não se gasta, como no jogo de hoje (dono, 2026-12-23); a dureza e a conta de armadura do jogo não valem nesse golpe (dono, D5, 2026-12-22). As fontes de `#minecraft:bypasses_armor` passam por elas. Um capacete nano carregado e um peitoral de ferro (6 pontos) seguram 1,5 e 2,4 de um golpe de 10, e passam 6,1. Sem peça do IC2 vestida, o passo é o do jogo, sem mudança.
- **Quem veste.** Qualquer criatura, não só o jogador (dono, D6, 2026-12-22). A armadura natural de uma criatura (os 2 pontos do zumbi, por exemplo) não é peça vestida: enquanto ela veste uma peça do IC2 que traz o passo, esses pontos não contam.
- **Resto da divisão.** A 1.2.5 tinha vida em pontos inteiros: devolvia só a parte inteira do dano e guardava o resto da divisão por 25 para somar ao golpe seguinte. Aqui o resto não é guardado: o que sobra do golpe passa com a fração, porque a vida de hoje aceita frações (dono, 2026-12-22).

**No jogo.** O passo roda no lugar do passo de armadura do jogo (`Ic2ArmorDamage`, chamado pelo mixin `LivingEntityDamageMixin`); encantamentos e efeitos de proteção agem depois, como no jogo. `tools/oracle/run.sh armor <pasta vazia>` compara `ArmorRule.apply` com os métodos do original em cinco milhões de trajes sorteados.

## Traje nano

Capacete, peitoral, calças e botas: 100000 EU, limite de transferência 160, nível 2, razão 1,0, 40 EU por dano. São armadura de metal. Carregado, o traje segura um golpe inteiro: um golpe de 10 pontos gasta 1 × 40 do capacete (1,5 pontos seguros), 4 × 40 do peitoral, 3 × 40 das calças e 1 × 40 das botas. Com a carga cheia, cada peça segura no máximo 2500 ÷ 25 = 100 pontos de um golpe: o traje segura inteiro um golpe de até 250 (o peitoral chega aos 100); de um golpe de 260 passam 4.

## Traje quântico

Capacete, peitoral, calças e botas: 1000000 EU, limite de transferência 1000, nível 3, razão 1,0 (peitoral 1,1), 30 EU por dano, raridade incomum, armadura de metal. Pontos mostrados: 3, 9, 6 e 3.

Os efeitos rodam uma vez por tick para cada jogador, na ordem capacete, peitoral, calças, botas (`ItemArmorQuantumSuit.performQuantum`). "Ter N EU" é a carga da peça ser pelo menos N; o gasto sai só da própria peça, sem puxar de mochila.

- **Capacete, ar.** Com 1000 EU e ar abaixo de 100 (o máximo é 300), soma 200 ao ar e gasta 1000.
- **Capacete, comida.** Depois do ar, com 10000 EU e fome abaixo de 18, dá 1 ponto de fome com modificador de saturação 0,9 e gasta 10000.
- **Capacete, veneno.** Tira o efeito de veneno, sem gastar nada e mesmo sem carga.
- **Peitoral, fogo.** Apaga o fogo do jogador, sem gastar nada e mesmo sem carga.
- **Calças, velocidade.** Com 1000 EU, no chão andando (|velocidade x| + |velocidade z| acima de 0,1) ou na água, e correndo: um contador do jogador sobe 1 por tick e, ao chegar a 10, volta a 0 e gasta 1000 EU (1000 a cada 10 ticks). Cada um desses ticks empurra o jogador para onde ele olha 0,22 bloco por tick no chão, ou 0,1 na água; na água, com pular apertado, também soma 0,1 à velocidade vertical.
- **Botas, recarga do pulo.** A carga do pulo começa em 1. No chão, com 1000 EU e carga do pulo abaixo de 1, ela volta a 1 e gasta 1000.
- **Botas, pulo.** Subindo ou parado na vertical (velocidade vertical ≥ 0), fora da água e com carga do pulo acima de 0: com pular e Boost apertados, se a carga do pulo é 1 multiplica as velocidades x e z por 3,5; depois soma carga do pulo × 0,3 à velocidade vertical e multiplica a carga do pulo por 0,75. Sem as duas teclas, uma carga do pulo abaixo de 1 vai a 0 (o pulo acaba até tocar o chão de novo).
- **Botas, velocidade máxima.** As velocidades x e z positivas ficam no máximo 6 blocos por tick; as negativas não têm teto (como no original).
- **Botas, queda** (`absorbFalling`). Com 1000 EU: enquanto a distância de queda é pelo menos 1, cada tick tira 1 dela e guarda 1 numa reserva de queda do jogador; na água a reserva volta a 0. Ao tocar o chão, se a reserva for pelo menos 3 e o dano que ela daria, ⌈reserva − 3⌉, passar de 8, gasta 1000 EU; a reserva volta a 0 de qualquer forma. Sem 1000 EU a reserva volta a 0 e a queda não é tocada. O dano de queda do jogo é calculado com a distância que sobrou, e as peças vestidas ainda seguram a parte delas desse dano (§ Combinação das peças).

O estado de cada jogador (contador das calças, carga do pulo, reserva de queda) vive enquanto o jogador está no servidor; o original guardava em mapas estáticos que nunca esvaziavam, aqui quem chama descarta o estado.

**No mundo** (`QuantumArmorItem`, `Ic2Quantum`). Cada peça vestida faz a sua parte no tique do próprio item, que o jogo chama para cada peça vestida com o encaixe dela; como cada peça só paga da própria carga, a ordem em que o jogo tica as peças não muda o resultado. O servidor guarda o estado de cada jogador e o descarta quando o jogador sai ou morre. O ar, a comida, o veneno, o fogo, o gasto e a distância de queda são do servidor. O impulso das calças e as velocidades das botas (pulo, teto de velocidade) são aplicados no cliente do próprio jogador, que decide o movimento dele, com a mesma chamada da regra, as teclas locais e um estado próprio do cliente; o servidor faz a mesma conta com as teclas que o cliente enviou e com o movimento que o cliente informou, para gastar a carga. Com a carga acabando no servidor, o cliente para de receber o impulso um tique depois (a carga é sincronizada).

## Mochilas

Peitorais que guardam EU, não protegem nada (razão 0, 0 pontos mostrados) e **fornecem energia**: as ferramentas elétricas do jogador puxam deles.

| Item | EU | Limite | Nível |
|---|---|---|---|
| batpack | 60000 | 100 | 1 |
| lappack | 300000 | 250 | 2 |

## Jetpacks

Dois peitorais sem proteção (`R/ic2/common/ItemArmorJetpack.java`, `ItemArmorJetpackElectric.java`):

| | Jetpack | Jetpack elétrico |
|---|---|---|
| Energia | 18000 de combustível (um novo vem com 17998) | 30000 EU, limite 60, nível 1, não fornece energia |
| Empuxo | 1,0 | 0,7 |
| Enfraquece com | carga ≤ 20 % de 18000 (3600) | carga ÷ 25 ≤ 0,05 (1 EU ou menos) |
| Teto | altura de construção | altura de construção ÷ 1,28 |
| Gasto por tick voando / pairando | 13 / 10 | 7 / 4 |

**Quando dispara** (`onTick`, todo tick com o jetpack vestido): com pular apertado, ou pairando e caindo mais rápido que 0,35 bloco por tick.

**Modo pairar.** Pular + Mode Switch com o temporizador em 0 troca o modo, mostra "Hover Mode enabled." ou "Hover Mode disabled." e põe o temporizador em 10; ele desce 1 por tick, então a próxima troca vem 10 ticks depois. O disparo do mesmo tick já usa o modo novo.

**Um tick de voo** (`useJetpack`), quando dispara:

1. Sem carga, nada acontece (nem o empuxo nem o gasto).
2. Empuxo 1,0 (elétrico 0,7). Se carga ÷ carga de referência ≤ 0,2 (elétrico 0,05), o empuxo é multiplicado por carga ÷ (carga de referência × essa fração). A carga de referência é 18000 no jetpack a combustível, que some aos poucos abaixo de 3600; no elétrico é 25 (ver abaixo), então com 1 EU o empuxo cai para 0,7 × 0,8.
3. Com andar para frente apertado: força = empuxo × r × 2, com r = 0,15 (pairando 0,5), mais 0,15 no elétrico. O jogador é empurrado para onde olha 0,4 × força × 0,02 bloco por tick (nada quando 0,4 × força fica abaixo de 0,01).
4. Teto: acima de teto − 25 o empuxo é multiplicado por (teto − altura) ÷ 25, com a altura limitada ao teto; no teto o empuxo é 0.
5. Velocidade vertical = min(velocidade + empuxo × 0,2, 0,6).
6. Pairando: a velocidade vertical fica no máximo −0,1 (elétrico com pular apertado: +0,1, então ele sobe devagar), mas nunca abaixo da velocidade de antes deste tick.
7. Gasta 13 (pairando 10) no jetpack a combustível e 7 (pairando 4) no elétrico, ou o que restar. Zera a distância de queda.

**No mundo** (`JetpackItem`). Vestido, a cada tique do servidor o jetpack lê as teclas que o cliente do jogador enviou, troca o modo pairar (guardado no item, com o temporizador, no componente `good-old-times:jetpack_hover`), avisa o jogador da troca no chat, gasta o combustível ou a EU e zera a distância de queda. A velocidade (subida, pairar, empurrão para a frente) é aplicada no cliente do próprio jogador, que decide o movimento dele, com a mesma chamada da regra e as teclas locais; o modo pairar que o cliente usa é o do item, vindo do servidor. Um jetpack que esvazia no servidor para de empurrar no cliente um tique depois (a carga é sincronizada). O teto é a altura de construção do nível: o y logo acima do bloco mais alto. O combustível do jetpack fica no componente `good-old-times:jetpack_fuel`; a EU do elétrico na carga comum dos itens elétricos, gasta além do limite de transferência. O jetpack feito na bancada sai vazio, como na 1.2.5; o modo criativo dá o jetpack com 17998 e o elétrico cheio e vazio.

**Dois desvios da 1.2.5 que mantemos** (é o que o jogador encontrava; cada um é uma constante de `JetpackRule`, revisável pelo dono):

- O código pedia 9 de combustível por tick voando e 6 pairando, mas guardava o combustível no dano do item com uma conta deslocada: depois de cada gasto a leitura ficava 4 abaixo do que foi escrito. Por isso o jetpack a combustível perde 13 e 10 por tick, e um novo, com 17998, voa cerca de 1385 ticks.
- O jetpack elétrico compara a carga com 25 (a durabilidade do item menos 2), não com 30000: na prática ele não enfraquece, só com 1 EU ou menos.

## Latas de combustível

A lata vazia (`fuel_can`) empilha até 64 e só serve de recipiente. A lata cheia (`filled_fuel_can`, `R/ic2/common/ItemFuelCanFilled.java`) é uma por pilha e guarda um valor de combustível (componente `good-old-times:fuel_value`). Numa fornalha ou no gerador a combustível, queima por valor × 2 ticks, no máximo 32767, e devolve a lata vazia (a mesma devolução vale numa receita de bancada). Uma lata cheia sem valor não é combustível. O modo criativo dá a lata cheia com valor 15288, o da 1.2.5. Quem enche as latas (a máquina de enlatar) não faz parte deste documento.

## Capacete solar e botas

- **Capacete solar** (`ItemArmorSolarHelmet.java`): capacete sem proteção e sem durabilidade. A cada tick, se o peitoral é um item elétrico e o sol está visível no bloco acima da cabeça (a mesma regra do painel solar: dia, sem chuva, céu aberto), soma 1 EU ao peitoral, ignorando o limite de transferência. O bloco testado é o de cima do bloco dos olhos do jogador (a 1.2.5 guardava a altura do jogador nos olhos), coordenadas truncadas para zero, com o mesmo teste do painel (`GeneratorBlockEntity.sunVisible`).
- **Botas estáticas** (`ItemArmorStaticBoots.java`): botas sem proteção, armadura de metal. Com um item elétrico no peitoral, lembram o bloco x e z do jogador (montado ou na água, o lugar lembrado acompanha o jogador). A cada tick, se a distância em linha reta do lugar lembrado (coordenadas de bloco) é 5 ou mais, somam min(3, distância inteira ÷ 5) EU ao peitoral, ignorando o limite, e lembram o lugar novo. O lugar fica no componente `good-old-times:static_boots_origin` das botas; x e z são as coordenadas do jogador truncadas para zero, como na 1.2.5.
- **Botas de borracha** (`ItemArmorRubBoots.java`): 64 de durabilidade, nenhuma proteção fora a queda, sem encantamento nem conserto. Num dano de queda menor que 8 seguram tudo; de 8 ou mais, 0,875 dele, sem limite. Cada dano de queda gasta (dano segurado + 1) ÷ 2 de durabilidade (divisão inteira; o dano segurado conta como na armadura elétrica, parte inteira e no mínimo 1).

## Bronze e colete composto

`ItemArmorIC2.java` e `R/mod_IC2.java:476-500`. A classe declara uma tabela própria de proteção (3, 8, 6, 3) que **não é usada**: a proteção vem do material ferro que o registro passa, e a durabilidade da tabela base do jogo (11, 16, 15, 13) × o multiplicador do registro.

| Peça | Proteção | Durabilidade | Encantabilidade |
|---|---|---|---|
| capacete de bronze | 2 | 165 | 9 |
| peitoral de bronze | 6 | 240 | 9 |
| calças de bronze | 5 | 225 | 9 |
| botas de bronze | 2 | 195 | 9 |
| colete composto | 6 | 800 | 12 |

São armaduras comuns (o passo de armadura do jogo, salvo quando outra peça do IC2 vestida traz o passo dela: § Combinação das peças) e armadura de metal. O bronze é, em números, a armadura de ferro.

A 1.2.5 não tinha bigorna; aqui o bronze se conserta com `#c:ingots/bronze` e o colete composto com liga avançada. Nenhuma peça deste documento faz som ao ser vestida (ver "Sons"). A aparência vestida é um arquivo `assets/good-old-times/equipment/<aparência>.json` escrito pelo datagen (`Ic2ArmorData`), com as camadas em `textures/entity/equipment/humanoid/` e, para quem tem calças, `humanoid_leggings/`.

## Sons

Os arquivos são os do IC2 (exceção registrada em `docs/modpack/README.md`), um evento `good-old-times:ic2.<nome>` cada (`Ic2Sounds`).

- **Jetpacks** (combustível e elétrico): o som de jato em laço enquanto o jetpack dispara, só no cliente de quem o veste, como no 1.95b. O arquivo de disparo avulso que o jar traz não é usado.
- **Traje quântico**, momentos escolhidos por este projeto (o 1.95b trazia os arquivos mas nenhum código os tocava; o dono quis ouvi-los, e o momento é a leitura do nome do arquivo): as botas tocam o seu som, do servidor, no primeiro tick de um salto reforçado (pulo + Impulso com o salto carregado); o capacete toca o seu em laço, só no cliente, enquanto quem o veste está debaixo d'água e o capacete tem carga.
- As demais armaduras não fazem som.

## Receitas

As receitas vêm de `R/mod_IC2.java` (bronze 1688-1691, colete composto 1375-1378, placa de irídio 1357, traje nano 1380-1383, traje quântico 1384-1431, botas de borracha 1433, lappack 1434, capacete solar 1436-1439, botas estáticas 1441-1442, jetpack 1766, jetpack elétrico 1781, batpack 1855-1856, lata de combustível 1864). Cada uma é escrita abaixo quando o item for feito.

Ingredientes como em `industrialcraft-2-materiais.md` § Receitas de bancada: etiqueta `c:` quando existe uma com exatamente o item da 1.2.5, o próprio item nos demais casos; um bloco da 1.2.5 valia com qualquer metadado (a lã de qualquer cor). As receitas de resultado elétrico (traje nano, batpack, lappack, jetpack elétrico, traje quântico) são do tipo `good-old-times:electric_shaped`: o resultado nasce com a soma das cargas dos ingredientes elétricos (o cristal de energia, as baterias RE, o batpack), como na 1.95b; as duas formas do batpack da 1.95b (bateria carregada ou vazia) são uma receita só, porque a bateria RE é um id só, com qualquer carga. A forma da placa de irídio com o diamante industrial não é escrita: o item não existe. Cada receita fica em `good-old-times:<arquivo>`; o teste `Ic2ArmorDataTest` confere esta tabela. Em linhas separadas por `/`, as fileiras da grade.

| Arquivo | Grade | Legenda | Resultado |
|---|---|---|---|
| `iridium_plate` | `IAI/ADA/IAI` | I `iridium_ore`, A `advanced_alloy`, D `#c:gems/diamond` | 1 `iridium_plate` |
| `bronze_helmet` | `BBB/B B` | B `#c:ingots/bronze` | 1 `bronze_helmet` |
| `bronze_chestplate` | `B B/BBB/BBB` | idem | 1 `bronze_chestplate` |
| `bronze_leggings` | `BBB/B B/B B` | idem | 1 `bronze_leggings` |
| `bronze_boots` | `B B/B B` | idem | 1 `bronze_boots` |
| `composite_vest` | `A A/ALA/AIA` | A `advanced_alloy`, I `minecraft:iron_chestplate`, L `minecraft:leather_chestplate` | 1 `composite_vest` |
| `composite_vest_alt` | `A A/AIA/ALA` | idem | 1 `composite_vest` |
| `rubber_boots` | `R R/R R/RWR` | R `rubber`, W `#minecraft:wool` | 1 `rubber_boots` |
| `nano_helmet` | `CcC/CGC` | C `carbon_plate`, c `energy_crystal`, G `#c:glass_blocks/colorless` | 1 `nano_helmet` |
| `nano_chestplate` | `C C/CcC/CCC` | C `carbon_plate`, c `energy_crystal` | 1 `nano_chestplate` |
| `nano_leggings` | `CcC/C C/C C` | idem | 1 `nano_leggings` |
| `nano_boots` | `C C/CcC` | idem | 1 `nano_boots` |
| `batpack` | `BCB/BTB/B B` | B `re_battery`, C `electronic_circuit`, T `#c:ingots/tin` | 1 `batpack` |
| `lappack` | `LAL/LBL/L L` | L `#c:storage_blocks/lapis`, A `advanced_circuit`, B `batpack` | 1 `lappack` |
| `solar_helmet` | `III/ISI/CCC` | I `#c:ingots/iron`, S `ic2_solar_panel`, C `copper_cable` | 1 `solar_helmet` |
| `solar_helmet_alt` | ` H / S /CCC` | H `minecraft:iron_helmet`, S `ic2_solar_panel`, C `copper_cable` | 1 `solar_helmet` |
| `static_boots` | `I I/ISI/CCC` | I `#c:ingots/iron`, S `#minecraft:wool`, C `copper_cable` | 1 `static_boots` |
| `static_boots_alt` | ` H / S /CCC` | H `minecraft:iron_boots`, S `#minecraft:wool`, C `copper_cable` | 1 `static_boots` |
| `fuel_can` | ` TT/T T/TTT` | T `#c:ingots/tin` | 1 `fuel_can` |
| `jetpack` | `ICI/IFI/R R` | I `#c:ingots/refined_iron`, C `electronic_circuit`, F `fuel_can`, R `#c:dusts/redstone` | 1 `jetpack` |
| `electric_jetpack` | `ICI/IBI/G G` | I `#c:ingots/refined_iron`, C `advanced_circuit`, B `batbox`, G `#c:dusts/glowstone` | 1 `electric_jetpack` |
| `quantum_helmet` | ` n /ILI/CGC` | n `nano_helmet`, I `iridium_plate`, L `lapotron_crystal`, C `advanced_circuit`, G `reinforced_glass` | 1 `quantum_helmet` |
| `quantum_chestplate` | `AnA/ILI/IAI` | A `advanced_alloy`, n `nano_chestplate`, I `iridium_plate`, L `lapotron_crystal` | 1 `quantum_chestplate` |
| `quantum_leggings` | `MLM/InI/G G` | M `machine_block`, L `lapotron_crystal`, I `iridium_plate`, n `nano_leggings`, G `#c:dusts/glowstone` | 1 `quantum_leggings` |
| `quantum_boots` | `InI/RLR` | I `iridium_plate`, n `nano_boots`, R `rubber_boots`, L `lapotron_crystal` | 1 `quantum_boots` |
