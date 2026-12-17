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

## Botas de queda

Botas com a proteção das de diamante (3 pontos de armadura) que nunca se gastam. Enquanto calçadas, a distância de queda do jogador é zerada a cada tique, e nenhuma queda machuca. São feitas juntando duas botas avulsas, que sozinhas não servem para nada (pilha de 2); o par também se separa de volta nas duas.

## Indicador de sinal

Uma placa fina presa à face lateral de um bloco opaco. Fica acesa enquanto o bloco atrás dela recebe sinal de redstone, ou quando esse bloco está sobre uma pedra luminosa que recebe sinal forte. Só mostra o estado, não emite sinal. Solta-se como item quando perde o apoio.

## Rádio

Uma caixinha de 0,4 bloco, colocada virada conforme o jogador em passos de 45°. Ligada (o estado inicial), toca em sequência 22 trechos de um segundo, um a cada 20 tiques, e recomeça. Um clique desliga; ao religar, volta ao primeiro trecho. Qualquer dano a solta como item. Desligado no pacote: rádio invencível.

## Discos

Três discos para a vitrola: a canção de encerramento, a melodia do rádio e a segunda canção de encerramento. O Cubo Amigo derretido na fornalha dá o primeiro; o primeiro derretido dá o segundo; dois do primeiro, juntos na bancada, dão o terceiro.
