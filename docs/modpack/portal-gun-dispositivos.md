# Portal Gun: dispositivos

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/`, com a configuração do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Este documento descreve as regras com as nossas palavras; nada do código original foi copiado. Os nomes e o visual são do projeto; os sons são os arquivos originais. A arma está em `portal-gun.md`, a abertura dos portais em `portal-gun-portais.md` e a travessia em `portal-gun-travessia.md`.

Código: as regras sem classes do jogo ficam em `com.goodoldtimes.portalgun.rule`, uma classe por dispositivo, citada na sua seção. As constantes dessas classes são a única fonte dos números.

"Desligado no pacote" marca o que o original sabe fazer mas a configuração do modpack desativa: não foi recriado.

## Pedestal

Regra em `PedestalRule`; a contagem de golpes em `HitCounter`.

O pedestal segura uma arma de portais e, com redstone, gira e dispara sozinho. É uma entidade de 0,4 × 1,4 presa ao lugar: não é empurrada, não pega fogo e não some com a distância.

- **Colocar.** Só na face de cima de um bloco sólido ou de pedra luminosa (sobre uma camada de neve vale o bloco debaixo dela), sem outro pedestal a menos de 0,2 do ponto e com as duas células acima livres de blocos opacos inteiros. Gasta um item.
- **Direção ao colocar.** A rotação do jogador é arredondada ao quarto de volta mais próximo e o pedestal fica um quarto de volta antes dela: jogador a 0° dá −90°, 90° dá 0°, 180° dá 90°, 270° dá 180°. Nas diagonais, 45° já conta como 90° e −45° ainda conta como 0°.
- **Sem redstone** no bloco de apoio, gira 1,5° por tique até o próximo múltiplo de 90° e para ali. **Com redstone e sem arma**, faz o mesmo.
- **Com redstone e com arma**, gira 1,5° por tique. Ao chegar num múltiplo de 90° dá mais um passo de 1,5° e começa um ciclo de disparo, parado: no tique 0 toca o som de disparo, no tique 20 sai um tiro da arma guardada, no tique 80 toca o som de giro e ele volta a girar. O tiro sai, portanto, 1,5° depois do quarto de volta. Partindo de 0°, os disparos se repetem a cada 140 tiques. O ciclo já começado termina mesmo se a redstone for cortada.
- **Guardar e devolver a arma.** Clicar com uma arma num pedestal vazio a guarda. Com arma guardada, um clique, um golpe de mão do jogador ou chegar a menos de 1,75 bloco a devolve ao inventário e interrompe o ciclo.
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
- **Continuar de pé.** O emissor precisa de um bloco sólido em pelo menos um dos dois lados ao longo do seu eixo. Cada célula de véu precisa de um emissor ou de véu nos dois lados ao longo do eixo (neste caso, de qualquer eixo). Como cada célula confere quando um vizinho muda, tirar uma delas desfaz a fileira inteira, célula por célula, com o som de desligar junto aos emissores.
- **Emissor ligado.** Um emissor age sobre quem o toca como uma célula de véu quando há véu ou emissor do seu eixo encostado nele ao longo do eixo, ou quando há blocos sólidos nos dois lados ao longo do eixo.
- **Efeito num jogador.** Para cada arma de portais no inventário, fecham-se todos os portais abertos do par dela; a arma de cor única fecha só os da sua cor. Se algo fechou, toca o som de reinício e o braço dá meio tranco. Uma arma caída no chão faz o mesmo ao tocar o véu, sem o tranco, e continua existindo.
- **Projétil.** Um tiro de portal que entra no véu se desfaz em faíscas.
- **Desligado no pacote:** o campo depender de redstone, destruir itens, blocos carregados, cubos e o rádio, e matar criaturas. Nada disso é tocado pelo véu: só os portais.

## Botas de queda

Botas com a proteção das de diamante (3 pontos de armadura) que nunca se gastam. Enquanto calçadas, a distância de queda do jogador é zerada a cada tique, e nenhuma queda machuca. São feitas juntando duas botas avulsas, que sozinhas não servem para nada (pilha de 2); o par também se separa de volta nas duas.

## Indicador de sinal

Uma placa fina presa à face lateral de um bloco opaco. Fica acesa enquanto o bloco atrás dela recebe sinal de redstone, ou quando esse bloco está sobre uma pedra luminosa que recebe sinal forte. Só mostra o estado, não emite sinal. Solta-se como item quando perde o apoio.

## Rádio

Uma caixinha de 0,4 bloco, colocada virada conforme o jogador em passos de 45°. Ligada (o estado inicial), toca em sequência 22 trechos de um segundo, um a cada 20 tiques, e recomeça. Um clique desliga; ao religar, volta ao primeiro trecho. Qualquer dano a solta como item. Desligado no pacote: rádio invencível.

## Discos

Três discos para a vitrola: a canção de encerramento, a melodia do rádio e a segunda canção de encerramento. O Cubo Amigo derretido na fornalha dá o primeiro; o primeiro derretido dá o segundo; dois do primeiro, juntos na bancada, dão o terceiro.
