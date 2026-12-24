# Portal Gun: dispositivos

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/`, com a configuração do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Este documento descreve as regras com as nossas palavras; nada do código original foi copiado. Os nomes e o visual são do projeto; os sons são os arquivos originais. A arma está em `portal-gun.md`, a abertura dos portais em `portal-gun-portais.md` e a travessia em `portal-gun-travessia.md`.

Código: as regras sem classes do jogo ficam em `com.goodoldtimes.portalgun.rule`, uma classe por dispositivo, citada na sua seção. As constantes dessas classes são a única fonte dos números.

"Desligado no pacote" marca o que o original sabe fazer mas a configuração do modpack desativa: não foi recriado.

## Pedestal

Regra em `PedestalRule`; a contagem de golpes em `HitCounter`.

O pedestal segura uma arma de portais e, com redstone, gira e dispara sozinho. É uma entidade de 0,4 × 1,4 presa ao lugar: não é empurrada, não pega fogo e não some com a distância.

- **Colocar.** Só na face de cima de um bloco opaco inteiro, pedra luminosa incluída (sobre uma camada de neve vale o bloco debaixo dela), sem outro pedestal a menos de 0,2 do ponto e com as duas células acima livres de blocos opacos inteiros. Gasta um item. O original faz uma pergunta ao colocar e outra a cada tique; entre os cubos opacos a resposta só difere na TNT: não se coloca um pedestal sobre ela, mas o pedestal cujo apoio vira TNT fica. Os blocos opacos inteiros que a 1.2.5 não tinha (lanterna do mar, cogumeluz) servem nos dois casos.
- **Direção ao colocar.** A rotação do jogador é arredondada ao quarto de volta mais próximo e o pedestal fica um quarto de volta antes dela: jogador a 0° dá −90°, 90° dá 0°, 180° dá 90°, 270° dá 180°. Nas diagonais, 45° já conta como 90° e −45° ainda conta como 0°.
- **Sem redstone** no bloco de apoio, gira 1,5° por tique até o próximo múltiplo de 90° e para ali. **Com redstone e sem arma**, faz o mesmo.
- **Com redstone e com arma**, gira 1,5° por tique. Ao chegar num múltiplo de 90° dá mais um passo de 1,5° e começa um ciclo de disparo, parado: no tique 0 toca o som de disparo, no tique 20 sai um tiro da arma guardada, no tique 80 toca o som de giro e ele volta a girar. O tiro sai, portanto, 1,5° depois do quarto de volta, 1,25 acima do pé do pedestal, na horizontal e a 5 blocos por tique, no eixo mais próximo de rotação + 180°: o cano da arma aponta para o lado oposto à rotação do pedestal (rotação perto de 0° dispara para o norte, 90° para o leste, 180° para o sul, −90° para o oeste). Partindo de 0°, os disparos se repetem a cada 140 tiques. O ciclo já começado termina mesmo se a redstone for cortada.
- **Guardar e devolver a arma.** Clicar com uma arma num pedestal vazio a guarda. Com arma guardada, um clique, um golpe de mão do jogador ou chegar perto a devolve ao inventário e interrompe o ciclo. Perto é ter os olhos a menos de 1,75 bloco do pé do pedestal (na 1.2.5 a posição do jogador fica na altura dos olhos): no mesmo piso, uns 0,66 bloco para o lado, ou seja, encostado nele. Sem espaço no inventário, a arma fica no pedestal.
- **Golpes.** Qualquer outro dano só conta golpes: cada um solta fumaça e renova uma janela de 20 tiques, e o quinto dentro da janela derruba o pedestal como item, junto com a arma. Passados 20 tiques sem golpe, a contagem volta a zero.
- **Sem apoio** (o bloco de baixo deixa de ser um bloco opaco inteiro), cai como item, junto com a arma.
- **Soterrado.** Um bloco opaco inteiro na célula do pedestal ou na de cima o remove naquele mesmo tique, com a arma que ele segura e sem deixar nada cair.
- Desligado no pacote: pedestal invencível, pedestal que some depois de entregar a arma.

## Campo de desintegração

Regra em `FieldRule`.

Dois emissores presos em paredes opostas formam entre si um véu que fecha os portais de quem o atravessa com uma arma.

- **Emissor.** Só se coloca na face lateral de um bloco sólido (nunca em folhas nem em líquido). O eixo do campo é o que sai dessa parede. Dureza 0,5; solta-se como item.
- **Formar o campo.** Ao ser colocado, o emissor procura em linha reta, para longe da parede, outro emissor do mesmo eixo. Só passa por células com ar, fogo ou camada de neve. O vão entre os dois pode ter de 0 a 13 células; a primeira coisa diferente no caminho encerra a busca. Achado o par, todas as células do vão viram véu (inclusive as que tinham fogo ou neve) e o som de ligar toca nas duas pontas. Com vão 0 não há o que preencher, mas o som toca.
- **Véu.** Sem colisão, emite luz 10, não pode ser quebrado e não solta nada.
- **Continuar de pé.** O emissor precisa de um bloco sólido em pelo menos um dos dois lados ao longo do seu eixo. Cada célula de véu precisa de um emissor ou de véu nos dois lados ao longo do eixo (neste caso, de qualquer eixo). Como cada célula confere quando um vizinho muda, tirar uma delas desfaz a fileira inteira, célula por célula. O som de desligar toca em cada ponta cujo emissor ainda está lá ou estava ligado: uma vez quando se quebra um emissor, duas (uma por ponta) quando some a parede de um deles.
- **Areia.** Areia, areia vermelha ou cascalho logo acima de um emissor ou de uma célula de véu cai quando um vizinho deles muda.
- **Emissor ligado.** Um emissor age sobre quem o toca como uma célula de véu quando há véu ou emissor do seu eixo encostado nele ao longo do eixo, ou quando há blocos sólidos nos dois lados ao longo do eixo.
- **Efeito num jogador.** Para cada arma de portais no inventário, fecham-se todos os portais abertos do par dela; a arma de cor única fecha só os da sua cor. Se algo fechou, toca o som de reinício e o braço dá meio tranco. Uma arma caída no chão faz o mesmo ao tocar o véu, sem o tranco, e continua existindo.
- **Projétil.** Um tiro de portal que entra no véu se desfaz em faíscas.
- **Desligado no pacote:** o campo depender de redstone, destruir itens, blocos carregados, cubos e o rádio, e matar criaturas. Nada disso é tocado pelo véu: só os portais.

## Plataforma de salto

Regra em `PlateRule`. O conjunto (0 teto, 1 chão, 2 parede) e o tipo (1 a 4) são os de um portal (`PortalPlane`).

A plataforma ocupa duas células, como um portal, e arremessa o que encosta nela.

- **As duas células.** A primeira é a que fica diante da face clicada. No chão e no teto, a segunda fica um passo adiante para onde o jogador olha (0° é +z, 90° é −x); nas diagonais, 45° já conta como 90° e −45° ainda como 0°. Na parede, a segunda fica acima quando o jogador olha para cima e abaixo quando olha reto ou para baixo. Não há segunda tentativa: se uma das células não serve, nada é colocado.
- **Tipo.** No chão e no teto, pela direção do olhar: −x dá o tipo 2, −z o 1, +x o 4, +z o 3. Na parede, pela face clicada, como num portal.
- **Continuar de pé.** Cada célula precisa de um bloco opaco inteiro do lado do apoio e não pode ter água nem lava; no chão, também não pode haver um pedestal a menos de 0,4. Se uma célula sai, a outra sai junto.
- **Item.** Quebrar qualquer das duas células solta um único item da plataforma, seja quem for que a quebrou, inclusive no modo criativo.
- **Bloco.** Sem colisão, dureza 0,5, som de metal e luz 7; a água não a leva. Areia, areia vermelha ou cascalho logo acima de uma das células cai quando a plataforma é colocada ou quando um vizinho dela muda.
- **Quem é arremessado.** Qualquer entidade que entre na célula, menos o pedestal, flechas, o projétil da arma, pinturas e o que um jogador estiver segurando. A entidade precisa estar centrada, a menos de 0,45 do centro. Além disso:
  - no chão, com os pés no máximo 0,15 acima do piso da célula, ou caindo rápido o bastante para alcançá-lo neste tique;
  - no teto e na parede, a mesma condição de quem atravessa um portal (`portal-gun-travessia.md`, § Quando passa).
- **Primeiro sobe, depois voa.** Uma entidade apoiada no chão, numa plataforma de chão ou de parede, é primeiro erguida (0,12 no chão, 0,3501 na parede); o arremesso vem no contato seguinte. No teto o arremesso é imediato.
- **Velocidade.** Cada plataforma tem uma força horizontal e uma vertical, de 0 a 5, ambas 3 ao ser colocada. Em blocos por tique:

| | Horizontal | Vertical |
|---|---|---|
| Criatura viva (jogador incluído; o rádio conta como criatura, como no original) | força × 1,0 × 0,98 | força × 0,5 |
| Outra entidade | força × 0,33 × 0,98 | força × 0,36 |

- **Direção.** A horizontal segue o tipo: 1 para −z, 2 para −x, 3 para +z, 4 para +x. Na parede, os tipos 1 e 3 se invertem, de modo que a plataforma sempre empurra para longe da parede. A vertical é para cima, e para baixo só no teto. O arremesso substitui a velocidade que a entidade tinha.
- **Seres vivos no ar.** No original, a gravidade e o atrito do tique agiam depois do contato; agora agem antes. Por isso o arremesso de um ser vivo, jogador incluído, já sai com um tique deles: horizontal × 0,91 e vertical (v − 0,08) × 0,98. Dentro de água ou lava, e para o que não é vivo, vale a velocidade sem esse desconto.
- **Depois.** Toca o som de arremesso e as duas células mostram a animação por 40 tiques. A distância de queda da entidade é zerada quando ela para de subir.
- **Redstone.** Com a opção "precisa de redstone" ligada (desligada ao ser colocada), só arremessa se uma das duas células recebe sinal.
- **Tela.** Clicar sem agachar abre as opções: as duas forças e a de redstone, que valem para as duas células. A força 0 não é oferecida na horizontal de uma plataforma de parede nem na vertical de uma de chão ou teto, onde o botão mostra "-" desativado. As forças de 1 a 5 continuam disponíveis nesses eixos e têm efeito. Qualquer jogador vivo a até 8 blocos, menos o espectador, pode mudar as opções, também no modo aventura: o bloco não confere a permissão de construir, como no original (decisão do dono, 2026-12-23).
- Desligado no pacote: travar as teclas de movimento do jogador durante o voo.

## Ponto de controle

Regra em `CheckpointRule`.

Um bloco que guarda o jogador que pisa nele: ao morrer, o jogador volta para ali. Também serve de gatilho de redstone. É um cubo inteiro colocado sobre um bloco opaco inteiro, e cai como item quando perde esse apoio.

**Opções**, com o valor de um bloco novo:

| Opção | Valores, na ordem do botão | Padrão |
|---|---|---|
| Ligado | sim, não | sim |
| Restaurar jogador | não, só o inventário, tudo | não |
| Restaurar portais | sim, não | não |
| Restaurar dispositivos | sim, não | não |
| Mostrar mensagem | sim, não | sim |
| Gatilho de redstone | desligado, jogadores, criaturas, qualquer entidade | desligado |

A tela abre ao colocar o bloco. Cada clique passa ao valor seguinte e, do último, volta ao primeiro. Com "Ligado" em não, os quatro botões seguintes ficam desativados; o gatilho continua disponível. Um bloco novo copia as opções do primeiro ponto de controle encostado nele, procurando em x + 1, x − 1, z + 1 e z − 1. Qualquer jogador vivo a até 8 blocos, menos o espectador, pode mudar as opções, também no modo aventura: o bloco não confere a permissão de construir, como no original (decisão do dono, 2026-12-23).

**Coluna.** A cada tique o bloco olha as entidades na célula acima dele e, se esta também não tem colisão, na seguinte. Se a célula logo acima tem colisão, ele não olha nada.

**Gatilho.**

- Jogadores: só jogadores. Criaturas: qualquer criatura viva, jogador incluído, menos o pedestal e o rádio. Qualquer entidade: tudo, menos o pedestal e o projétil da arma.
- Com várias entidades na coluna, só a **última** da lista decide: uma que não serve, vinda depois de uma que serve, impede o sinal. É assim no original.
- Quando a resposta é sim, o bloco dá sinal forte ao bloco abaixo dele. A contagem de 10 tiques recomeça a cada resposta positiva e já desce um no próprio tique, de modo que o sinal se apaga no nono tique depois da última.

**Marcar.** Um ponto ligado marca o jogador que está na coluna, guardando:

- o lugar de volta (o centro do bloco, 1,01 acima dele), a rotação e os dados do jogador;
- com "restaurar portais", todos os portais abertos;
- com "restaurar dispositivos", os cubos, torretas, rádios, pedestais e esferas.

Com "mostrar mensagem", o jogador recebe um aviso no chat.

**O mesmo ponto.** Pisar num ponto que conta como o atual não guarda nada de novo. Na mesma altura, conta como o atual:

- o próprio bloco;
- um bloco alinhado com ele em x ou em z, quando há pontos de controle em todas as células do atual até ele;
- um bloco que não está alinhado com ele em nenhum dos dois eixos. Parece um descuido do original, mas muda como os mapas são montados e foi mantido (decisão do dono, 2026-12-17).

Em outra altura é sempre um ponto novo. Exemplo, com o atual em (0, 64, 0): (3, 64, 0) é o mesmo se houver pontos em x = 1 e 2, e novo se houver pedra em x = 2; (3, 64, 2) é o mesmo; (3, 65, 2) é novo.

**Morrer e voltar.**

- Se o bloco do ponto ainda está lá e a opção "restaurar jogador" não é "não", os itens que a morte acabou de soltar perto do corpo saem do mundo e ficam guardados: os que estão até 3 blocos para cada lado do corpo e 2 para cima e para baixo, com menos de 10 tiques de vida e que ainda não podem ser recolhidos por mais de 20 tiques.
- Regra nossa, para servidores: só saem os itens que essa morte soltou. Os itens de outro jogador que morre ao lado, ou que outro jogador jogou ali, ficam, embora pareçam itens de morte.
- Quando o inventário volta com o jogador, os itens guardados deixam de existir. Quando ele não volta, cada pilha reaparece no chão, no lugar e na dimensão em que estava, e qualquer um pode pegá-la. São estes os casos: o jogador renasce em outra dimensão ou sem o bloco do ponto; o bloco é removido antes de ele renascer; o jogador desconecta na tela de morte ou muda de dimensão; o servidor (ou o mundo de um jogador) fecha.
- Diferença: no original esses itens eram apagados na hora da morte e, nos casos acima, perdiam-se para sempre (decisão do dono, 2026-12-23). Os orbes de experiência e o modo hardcore ficam como estavam.
- Ao renascer, se o bloco ainda está lá, o jogador volta ao lugar e à rotação guardados. Com "só o inventário", recebe também o inventário guardado; com "tudo", também a vida, a fome, a experiência e os efeitos.
- Se os portais foram guardados, os abertos se fecham e os guardados reabrem. Se os dispositivos foram guardados, os que existem somem, sem soltar item nem tocar som, e os guardados reaparecem no mesmo tique, cada um com a sua identidade: um duto reconhece os seus cubos. Lançadores, receptores e dutos não fazem parte do que se guarda.

**Esquecer.** O ponto guardado vive só na memória: perde-se ao desconectar, ao mudar de dimensão e quando o bloco é quebrado. Os itens de morte guardados voltam então ao chão, como dito acima.

O original guardava os dados brutos do jogador num bloco só; aqui se guardam as partes citadas acima, porque a 26.4 restaura um jogador por partes.

## Cubos

Regra em `CubeRule`; a contagem de golpes em `HitCounter`.

Três cubos: o de peso, o amigo e o prisma. São entidades de 0,925 de lado, sólidas para as outras, que empurram e são empurradas e não pegam fogo.

- **Colocar.** No centro da célula diante da face clicada (sobre uma camada de neve ou grama baixa, na própria célula dela), virado para o quarto de volta mais próximo da rotação do jogador, mais 0,1°. Exatamente a 45° arredonda para o lado do zero.
- **Queda.** A cada tique o cubo se move com a velocidade que tem; depois a vertical perde 0,04 e as três componentes são multiplicadas por 0,98. Em 20 tiques de queda livre desce cerca de 6,63 blocos.
- **Contato.** Ao encostar em algo ganha um giro sorteado de 0 a 22° por tique, para um lado ou para o outro, somado à rotação e à inclinação. No chão, um cubo comum para de girar, a inclinação cai a 0,8 do valor a cada tique e cada componente da velocidade é multiplicada por um sorteio próprio entre 0 e 0,8.
- **Empurrar.** A cada tique o cubo e cada entidade empurrável ao alcance (a sua caixa mais 0,05 e mais a velocidade) se afastam, menos quem está em cima dele e o cubo em que ele se apoia. Uma criatura a até 0,2 dele também o empurra, como na 1.2.5: hoje uma criatura só empurra o que se sobrepõe a ela, o que nunca acontece com um cubo sólido. Ele mesmo é parado por qualquer entidade.
- **Golpes.** Dano nenhum o destrói: cada golpe lhe dá um pulinho (0,1 para cima) e conta; o quinto, sem pausa de 20 tiques entre eles, o solta como item, com três nuvens de fumaça.
- **Cubo amigo.** Um cubo de peso clicado com uma papoula vira amigo (gasta a papoula). Clicado, o cubo amigo solta 11 corações. Um item de cubo amigo no inventário do jogador cura 1 ponto de vida a cada 100 tiques; ter vários não cura mais.
- **Corante ciano.** Faz o cubo quicar (gasta o corante). A cada contato ele recebe uma velocidade nova: a vertical sorteada entre −1 e 1; as horizontais, cada uma um sorteio de 0 a 1 vezes o seno (x) ou o cosseno (z) da inclinação, cujo número em graus o original usa como se fosse radianos. Ao sair do contato toca o som de quique. Água acaba com o efeito. Num cubo amigo, o clique responde com os corações e o corante não é usado.
- **Cubo prisma.** Aceso por um feixe térmico, continua aceso por 3 tiques depois do último toque do feixe.
- **Marca de duto.** Um cubo que nasceu num duto fica marcado para sempre, mesmo depois de solto. Com a marca, golpes não contam nem dão o pulinho, e ele nunca vira item; a papoula não faz nada e não há corações. O corante ciano funciona em qualquer cubo marcado, inclusive no amigo.
- **Desenho.** O modelo de item do tipo, do tamanho da caixa (0,05 guardado no duto), virado pela rotação e rolado pela inclinação em torno da diagonal horizontal, como no original; o prisma aceso fica com brilho máximo. O cubo quicando é tingido de ciano, como no original: 0x2992D3 a 1,5, cada canal parado no máximo (0x3DDBFF). O original o desenhava também a 0,98 de opacidade; o modelo de item é desenhado opaco, e isso fica de fora.
- Desligado no pacote: cubo invencível, cubo destruído por lava ou pelo campo de desintegração.

## Dutos

Regra em `CubeRule.Vent`.

Um bloco inteiro pendurado sob um bloco opaco, um por tipo de cubo, que guarda um cubo pronto e o solta com redstone. Não se coloca clicando numa face de cima. Sem o bloco de cima, ou quebrado, cai como item e some com os seus dois cubos, o guardado e o solto. O item cai de qualquer remoção do bloco, também da quebra por um jogador no criativo, e uma vez só; no lugar do cubo solto, ou onde ele acabou, saem cinco nuvens de fumaça.

Dureza 0,7, som de metal, luz 7. Não conta como bloco opaco: o redstone não o atravessa. Areia, areia vermelha ou cascalho logo acima cai quando um vizinho muda, e o duto vai junto. O cubo guardado fica dentro da célula do duto, a 0,1 do fundo, com 0,05 de lado; solto, volta ao tamanho inteiro e cai pelo fundo.

- **Ciclo**, contado do tique em que começa:

| Tique | O que acontece |
|---|---|
| 0 | som de abrir, o duto aparece aberto (e cria o cubo guardado, se faltar) |
| 10 | o cubo guardado cai e passa a ser o cubo solto |
| 25 | som de fechar |
| 40 | o duto aparece fechado |
| 50 | um cubo novo é guardado e o duto fica parado |

- **Começa** quando o sinal de redstone aparece com o duto parado: o cubo solto antes, se ainda existe, é destruído com cinco nuvens de fumaça; se já tinha deixado de existir, a fumaça sai onde ele esteve por último. Também começa quando o sinal continua presente, o duto está parado e o cubo solto deixou de existir: um duto sempre ligado repõe o cubo perdido.
- **Durante o ciclo** o sinal não é olhado: um pulso que acaba e volta antes do fim não começa outro.
- Parado e sem cubo guardado, o duto cria um.
- O instante do ciclo não é gravado: ao recarregar o mundo, o duto volta parado. Cada cubo grava a posição do seu duto e volta a ele: o que está dentro é o guardado, o de fora é o solto; um cubo a mais, ou sem duto, some. Enquanto o pedaço do mundo em que está o duto não carrega, o cubo fica como está.

## Botas de queda

Botas com a proteção das de diamante (3 pontos de armadura) que nunca se gastam. Enquanto calçadas, a distância de queda do jogador é zerada a cada tique, e nenhuma queda machuca, nem sobre espeleotema. A pérola do End continua machucando, como na 1.2.5. Zerar essa distância também tira o acerto crítico de quem cai com elas, como na 1.2.5. Diferença (dono, 2026-12-23): com uma maça na mão principal, arma que a 1.2.5 não tinha, a distância não é zerada e a pancada da maça funciona; o acerto crítico continua fora. São feitas juntando duas botas avulsas, que sozinhas não servem para nada (pilha de 2); o par também se separa de volta nas duas.

## Indicador de sinal

Uma placa fina presa à face lateral de um bloco opaco. Fica acesa enquanto o bloco atrás dela recebe sinal de redstone, ou quando esse bloco está sobre uma pedra luminosa que recebe sinal forte. O sinal é lido a cada tique, sem esperar o aviso de um vizinho. Só mostra o estado, não emite sinal. Sai quando perde o apoio. Solta um único item seja como for que saia, inclusive quebrada no modo criativo. Dureza 0,3, som de metal e luz 7, acesa ou apagada; nem pistão nem água a tiram do lugar. Areia, areia vermelha ou cascalho logo acima cai quando ela é colocada ou quando um vizinho dela muda.

## Rádio

Uma caixinha de 0,4 bloco, colocada virada para o jogador: a rotação dele ao passo de 45° mais próximo, menos 180°. Cai com a gravidade de uma criatura e ninguém a empurra. Ligada (o estado inicial), toca em sequência 22 trechos de um segundo, um a cada 20 tiques, e recomeça. Um clique desliga; ao religar, volta ao primeiro trecho. Qualquer dano a solta como item, menos o do fogo, que não lhe faz nada; a lava conta como dano. Desligado no pacote: rádio invencível.

## Discos

Três discos para a vitrola, com os títulos do original (exceção decidida pelo dono em 2026-12-23): Still Alive (`still_alive`), Radio Loop (`radio_loop`) e Want You Gone (`want_you_gone`). O primeiro e o terceiro tocam as músicas de mesmo id que a caixa de música já trouxe; só o Radio Loop tem música própria. O comparador lê 1, 2 e 1, nessa ordem: a 1.2.5 não tinha comparador, então os valores são nossos. O Cubo Amigo derretido na fornalha dá o primeiro; o primeiro derretido dá o segundo; dois do primeiro, juntos na bancada, dão o terceiro. Nenhum dos dois derretimentos dá experiência: a 1.2.5 não a dava. O rádio leva três barras de ferro sobre ferro, disco Radio Loop e ferro.
