# Wireless Redstone: o éter e as regras

Especificação do Wireless Redstone Chicken Bones Edition 1.2.2, a versão do FTB Retro SSP, na parte que não é bloco: o éter, a interferência, o raio e as regras dos aparelhos. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/`; o texto abaixo descreve o comportamento com palavras próprias. As regras daqui estão no pacote `com.goodoldtimes.wirelessredstone.ether`, sem classe do Minecraft.

Nas citações, `WC/` é `WR-CBE_Core-Client_1.2.2/codechicken/wirelessredstone/core/`, `WA/` é `WR-CBE_Addons-Client_1.2.2/codechicken/wirelessredstone/addons/`, `RP/` é `WR-CBE_RedPower-Client_1.2.2/` e `MC/` é `minecraft-1.2.5-forge/net/minecraft/`. Os valores do pacote (`original/config/WirelessRedstone.cfg`) são iguais aos padrões do código.

## Quantas vezes por tique

Em um jogador, a 1.2.5 tem um mundo só, e nenhuma regra daqui roda duas vezes no mesmo tique:

- O éter e os raios rodam no gancho do módulo central, registrado com relógio (`WirelessRedstoneCore.java:47`, `setInGameHook(…, true, true)`; `:115-130`). Com relógio, o gancho dispara no primeiro quadro desenhado depois de cada tique (`cpw/mods/fml/common/modloader/BaseModTicker.java:32-59`): **uma vez por tique**, e menos que isso só quando o jogo desenha menos de 20 quadros por segundo.
- As agulhas, o controle remoto e o intervalo entre dois REP rodam no gancho dos aparelhos, registrado do mesmo jeito (`mod_WirelessRedstoneAddons.java`, `load` e `onTickInGame`): uma vez por tique.
- O rastreador e o REP são entidades: um `tick` por tique (`MC/entity/Entity.java:222`).

Por isso toda duração abaixo, em tiques, é a duração que o jogador via.

## Éter

Classe `Ether`, um objeto para todas as dimensões, testada em `EtherTest`.

**Frequências.** Vão de 1 a 5000; 0 quer dizer nenhuma, e nada entra no éter com ela (`WC/RedstoneEther.java:180`, `:191`, `:201`, `:213`). Uma frequência está ligada enquanto a soma dos emissores ligados, em todas as dimensões, mais os aparelhos portáteis que transmitem nela, é maior que zero (`WC/RedstoneEtherFrequency.java:277-306`; aparelhos em `:247-257`). Quem escuta só é avisado quando a frequência muda de estado: ligar um segundo emissor não avisa ninguém (`:299-303`).

**Ordem do aviso.** Primeiro quem acompanha todas as frequências (o farejador), depois os receptores da frequência (`:150-159`). Um receptor que acaba de se registrar é avisado na hora do estado atual (`:81`).

**Mudança durante o aviso.** Enquanto os receptores de uma frequência estão sendo avisados, qualquer mudança nela entra numa fila (`:75`, `:86`, `:101`, `:116`), e a fila é aplicada na ordem de chegada logo depois da volta pelos receptores, dentro da mesma chamada (`:163-174`). Um receptor que liga um transmissor vê o resultado no mesmo tique, e disso depende o período de um relógio sem fio. Mudança em outra frequência é aplicada na hora. O original não põe na fila os aparelhos portáteis (`:247-257`); aqui eles também entram, porque a mudança direta desfazia a proteção no meio da volta.

**Área descarregada.** Um emissor em área descarregada continua ligado, e assim é gravado (`:110-113`; `WC/SaveManager.java:314-337`). Só sair do éter o apaga: quebrar a peça ou trocar a frequência dela. Por isso `Ether` não tem chamada para "a área foi descarregada".

**Conferência ao carregar uma área.** Emissores registrados num chunk onde não há mais peça sem fio daquela frequência são apagados (`:48-72`). O original recebe o x e o z do chunk trocados (`WC/RedstoneEther.java:161-163` chama com x, z; `WC/RedstoneEtherFrequency.java:48` recebe z, x) e confere o chunk espelhado; aqui é conferido o chunk certo. Só registros órfãos dependem disso.

**Receptores** não são gravados: registram-se ao carregar, e descarregar não os tira do registro. O éter avisa a posição e o estado, e quem escuta decide como alcançar um receptor em área descarregada.

**Ordem ao carregar.** A peça espera antes de entrar no éter: bloqueador 2 tiques, transmissor 4, receptor 6 (`RP/codechicken/wirelessredstone/redpower/TileRPJammer.java:30-32`, `TileRPTransmitter.java:127-129`, `TileRPReceiver.java:26-28`). A contagem desce um por tique e a peça entra no tique em que a encontra em 0 (`WC/RedstoneEther.java:266-288`), ou seja, no 3º, no 5º e no 7º.

**Nomes.** Até 20 letras (`WC/GuiRedstoneWireless.java:74`). O éter aceita o mesmo nome em duas frequências; quem recusa é a tela (`:187-190`, `:196`), e aqui também quem recebe o pedido. A busca por nome diferencia maiúsculas e devolve a menor frequência com ele (`WC/RedstoneEther.java:917-926`).

**Cores.** 14, numeradas de 0 a 13; preto e branco não são cores válidas, e uma frequência pode não ter cor (`WC/RedstoneEther.java:64-76`; `WC/RedstoneEtherFrequency.java:23`).

**O que é gravado.** Os emissores, cada um com seu estado, os nomes e as cores (`Ether.Snapshot`). O original gravava só os emissores ligados (`WC/SaveManager.java:322`); o desligado volta com a peça, então gravá-lo não muda nada. Receptores e aparelhos portáteis ficam de fora.

**Frequências privadas** não existem: em um jogador o original responde que toda frequência é livre (`CodeChickenCore-Client_0.5.3/codechicken/core/CoreUtils.java:20-22`; `WC/RedstoneEther.java:548-549`), e é assim aqui (decisão do dono).

## Interferência

Regra `JamRule`, testada em `JamRuleTest`. Um relógio por alvo, um número só: em zero ou abaixo, o alvo espera o primeiro raio; acima de zero, está bloqueado e o número é o que falta. O relógio anda um por tique.

**Alcance.** Distância menor que 10 blocos entre as posições (`WC/RedstoneEther.java:398-406`, `:418-431`); a 10 exatos já não alcança. O bloqueador funciona sem sinal e desliga com sinal (`RP/codechicken/wirelessredstone/redpower/TileRPJammer.java:38-51`).

### Blocos

- Ao entrar no alcance, a contagem começa entre 0 e -199 (`:179-189`, `:200-210`, `:448`; é `atraso = 200` com sorteio).
- A cada tique ela desce um e o raio sai quando chega a 0 ou, abaixo de 0, num múltiplo de 400 (`:290-322`). O primeiro raio sai então **de 201 a 400 tiques** depois de entrar, e não "em até 10 segundos", como diz o comentário da configuração.
- Nos tiques do mundo múltiplos de 600, a contagem de quem está no alcance e ainda não foi bloqueado é sorteada de novo (`:324-336`, `:486-502`). Isso pode adiar o primeiro raio, até no máximo 799 tiques depois de entrar. O sorteio vem depois da contagem do mesmo tique (`:244-250`). O bloqueado fica de fora porque o bloqueio o tira do éter (`:456-460`).
- Toda chamada que muda o estado de um transmissor no alcance recomeça a contagem (`:179-189`): um pulso rápido nunca é bloqueado.
- O bloqueio dura `1200 + sorteio(800) - 400`, **de 800 a 1599 tiques** (`:514-516`).
- Ao zerar com um bloqueador por perto, sai um raio novo, e o alvo segue bloqueado enquanto o raio viaja (`:316-318`). Sem bloqueador por perto, o alvo se libera sozinho (`:305-311`). É assim que acaba o bloqueio feito por um REP.
- Trocar a frequência de uma peça bloqueada a mantém bloqueada, com prazo novo (`TileRPTransmitter.java:114-121`, `TileRPReceiver.java:111-122`).
- Raio cortado no caminho: o alvo bloqueado é liberado e o relógio é esquecido (`:504-512`). O que ainda esperava só tem o relógio esquecido, e volta a contar no próximo sorteio ou na próxima mudança.

### Criaturas

- O sorteio dá um raio de 1 a 100 tiques depois (`:452-454`, com período de 100), mas é **refeito a cada 10 tiques** do mundo enquanto a criatura está por perto e não é um jogador já bloqueado (`:372-386`). O atraso real não tem teto.
- "Por perto", nesse sorteio, é a caixa de 10 blocos para cada lado do centro do bloqueador (`:377-379`). Na hora do raio vale a distância menor que 10 (`:348`, `:433-446`): quem está no canto da caixa é sorteado, mas nunca atingido.
- Numa criatura que não é jogador, o sorteio refeito apaga também o bloqueio, e o ciclo recomeça logo.
- Um jogador bloqueado guarda o prazo e, no alcance, leva outro raio a cada múltiplo de 200 do que falta (`:347`). Fora do alcance, espera o prazo acabar.
- O raio contra uma criatura não tem alvo registrado (`TileRPJammer.java:125-129`): ela só é bloqueada se algum raio a ferir (`WC/WirelessBolt.java:184-199`). Um raio cortado não libera criatura nenhuma.

## Raio

Regra `BoltRule`, testada em `BoltRuleTest`. A mesma semente, com as mesmas pontas e os mesmos blocos, dá o mesmo raio: o servidor manda as pontas e a semente, e o cliente o refaz.

**Desenho.** Uma linha reta quebrada ao meio sete vezes, 128 trechos no tronco (`WC/WirelessBolt.java:94-161`). A cada quebra, o meio é desviado para um lado sorteado, até o comprimento do raio dividido por 1,5, 4, 15, 30, 60, 100 e 400, nessa ordem. Nas quatro primeiras quebras pode nascer um ramo no meio de cada trecho, com chance de 70% na primeira e 50% nas outras. Um ramo tem metade da luz de onde sai.

**Corte.** Cada trecho gasta a resistência do primeiro bloco que encontra, mais 0,3 (`:163-182`). O tronco para depois do trecho em que o gasto chega a 40. Um ramo começa sem gasto e com um limite proporcional à sua luz: 20, 10, 5… (`:215-258`). Um ramo que sai de um ponto já cortado some inteiro.

**O que conta como encontrar um bloco.** O trecho precisa **atravessar uma face** do contorno do bloco (`MC/block/Block.java:632-714`). Um trecho que começa e termina dentro do mesmo bloco não gasta nada. Então o mesmo bloco costuma contar duas vezes, na entrada e na saída, e mais uma a cada passagem de um bloco para o vizinho. O traçado do jogo atual responde diferente: ele acusa o bloco também quando o trecho começa dentro dele, e cortaria o raio num único bloco de pedra. Por isso a regra faz a conta ela mesma e só pede ao jogo o que há em cada posição.

- O contorno é uma caixa só por bloco, a mesma que se vê ao mirar nele. Contam também os blocos sem colisão, como tocha e flor; não contam líquidos nem fogo (`MC/block/LiquidBlock.java:93-95`, `MC/block/FireBlock.java:210-212`).
- A resistência é a de hoje (`getExplosionResistance`), sem conversão: a 1.2.5 guardava o triplo e devolvia dividido por 5 (`MC/block/Block.java:430-433`, `:628-630`), a mesma escala. Pedra é 6, obsidiana é 1200.
- Na prática, uma parede de obsidiana sempre protege, e a de pedra só quando é grossa. Em 20 mil raios de 5 a 9 blocos por medida, passaram 99% com 1 bloco de pedra, cerca de 80% com 2, de 14% a 32% com 3 e de 3% a 5% com 4.

**Tempo.** O raio avança 3 tiques por bloco de comprimento, arredondando para baixo (`WC/WirelessBolt.java:60`, `:203`), e segue vivo por mais 10 a 29 tiques, sorteados pela semente (`:59`, `:301`).

**Dano.** A cada tique, do primeiro ao último, o raio fere quem tem uma ponta de trecho dentro do corpo, nos trechos já alcançados: 5 em criaturas, 3 em jogadores (`:184-213`, `:306-312`). Só a invulnerabilidade do jogo depois de um golpe limita a repetição. Quem é ferido fica bloqueado (`:196`).

**Chegada.** No tique da chegada, a peça que era alvo é bloqueada se o tronco chegou inteiro, e liberada se ele foi cortado (`:255-257`, `:270-292`, `:297-299`). Só uma peça pode ser alvo; ver as criaturas na seção anterior. Contra um alvo a menos de 1/3 de bloco, o original pulava o tique da chegada e nunca bloqueava; aqui a chegada é no primeiro tique.
