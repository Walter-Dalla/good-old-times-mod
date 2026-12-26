# Wireless Redstone: o éter e as regras

Especificação do Wireless Redstone Chicken Bones Edition 1.2.2, a versão do FTB Retro SSP: o éter, a interferência, o raio, as regras dos aparelhos e as três peças: transmissor, receptor e bloqueador. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/`; o texto abaixo descreve o comportamento com palavras próprias. As regras puras estão no pacote `com.goodoldtimes.wirelessredstone.ether`, sem classe do Minecraft.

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

**Ordem do aviso.** Primeiro quem acompanha todas as frequências (o farejador), depois os receptores da frequência (`:150-159`). Um receptor que acaba de se registrar é avisado na hora do estado atual (`:81`). Dentro de uma dimensão os receptores são avisados do maior x para o menor, depois do maior y e do maior z: a comparação de posições do original é decrescente (`CodeChickenCore-Client_0.5.3/codechicken/core/BlockCoord.java:15-25`). A ordem entre dimensões era a de um hash; aqui é a do nome.

**Mudança durante o aviso.** Enquanto os receptores de uma frequência estão sendo avisados, qualquer mudança nela entra numa fila (`:75`, `:86`, `:101`, `:116`), e a fila é aplicada na ordem de chegada logo depois da volta pelos receptores, dentro da mesma chamada (`:163-174`). Um receptor que liga um transmissor vê o resultado no mesmo tique, e disso depende o período de um relógio sem fio. Mudança em outra frequência é aplicada na hora. O original não põe na fila os aparelhos portáteis (`:247-257`); aqui eles também entram, porque a mudança direta desfazia a proteção no meio da volta. O original também tem uma fila por dimensão, esvaziada logo depois dos receptores daquela dimensão, e uma mudança para uma dimensão já percorrida fica parada até o próximo aviso da frequência; aqui a fila é uma só por frequência, esvaziada depois de todos. As duas diferenças só aparecem quando um receptor muda a própria frequência com receptores ou emissores em mais de uma dimensão, ou mexe num aparelho; o resto foi comparado com o original em `tools/oracle/cases/wireless-ether/`.

**Área descarregada.** Um emissor em área descarregada continua ligado, e assim é gravado (`:110-113`; `WC/SaveManager.java:314-337`). Só sair do éter o apaga: quebrar a peça ou trocar a frequência dela. Por isso `Ether` não tem chamada para "a área foi descarregada".

**Conferência ao carregar uma área.** Emissores registrados num chunk onde não há mais peça sem fio daquela frequência são apagados (`:48-72`). O original recebe o x e o z do chunk trocados (`WC/RedstoneEther.java:161-163` chama com x, z; `WC/RedstoneEtherFrequency.java:48` recebe z, x) e confere o chunk espelhado; aqui é conferido o chunk certo. Só registros órfãos dependem disso. Cada registro é olhado na sua vez, com o que os avisos anteriores já mudaram; no original, uma mudança feita por um receptor no meio da conferência a interrompia com erro.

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

## Frequência

Regra `FrequencyRule`, testada em `FrequencyRuleTest`.

- Os botões somam ou tiram 1, 10, 100 e 1000 (`WC/GuiRedstoneWireless.java:220-245`). Passar de 5000 leva a 0, e passar de 0 para baixo leva a 5000, seja qual for o passo: o que sobra dele se perde (`:247-253`).
- As 14 cores, na ordem do número: vermelho, verde, marrom, azul, roxo, ciano, cinza claro, cinza, rosa, verde limão, amarelo, azul claro, magenta e laranja (`WC/RedstoneEther.java:68-76`). Os valores em `FrequencyRule.Colour` foram tirados do original por script.
- Com o RedPower instalado, e no pacote ele está, cada cor se paga com 1 lumar dela, e o lumar branco tira a cor (`RP/WirelessRedstoneRedPower.java:53-70`). O lumar preto não paga nada.
- Sem cor, o original usa **branco** para tingir e escrever (`WC/RedstoneEther.java:844-847`): o rótulo do espectro sai branco, e o degradê do controle e do triangulador sai com a cor da própria textura. Só a ponta da agulha e o losango do mapa são vermelhos sem cor.
- O farejador tem 5 páginas de 1000 frequências (`WA/GuiWirelessSniffer.java:67-71`).

## Triangulador

Regra `NeedleRule`, testada em `NeedleRuleTest`. A agulha anda uma vez por tique.

**Para onde aponta.** Cada emissor ligado na frequência e na dimensão do jogador, bloco ou aparelho, puxa na direção dele, dividida pelo quadrado da distância; a altura não conta (`WA/TriangFreqManager.java:77-100`). Do bloco vale o centro. O alvo da agulha é essa direção descontada a do olhar (`:40`): olhando para o emissor, ela aponta para cima.

**Sem direção.** Sem emissor na dimensão, com as forças anuladas, com o controle remoto do próprio jogador ligado na mesma frequência ou com um rastreador dela grudado nele, o alvo é um ângulo sorteado a cada tique (`:31-45`, `:89-91`). Com a frequência desligada, a agulha só perde velocidade e não é desenhada (`:47`; `WA/TriangTexManager.java:111`), o que também vale para o jogador bloqueado. Um emissor exatamente na posição do jogador punha a agulha do original num valor inválido para sempre; aqui ele é ignorado.

**Inércia.** A diferença até o alvo, pelo lado mais curto e limitada a 1 radiano, entra na velocidade com peso 0,1; a velocidade é multiplicada por 0,8 e somada ao ângulo (`:50-70`).

**Desenho.** A agulha é pintada no ícone de 16 × 16 ponto a ponto (`WA/TriangTexManager.java:124-154`): primeiro as laterais, uma linha curta atravessada; por cima, a agulha, das costas até a ponta. Existem **104 desenhos distintos**, em 105 faixas do círculo (o primeiro também fecha a volta). `NeedleRule.frame` diz qual é o de um ângulo e `NeedleRule.pixels` diz os pontos dele. A numeração percorre o círculo a partir do ângulo 0, crescendo, na ordem em que cada desenho aparece; a faixa mais estreita tem 0,0026 radiano.

**Cores da agulha.** A ponta **não** usa a cor da frequência: é vermelha, ou azul nas frequências vermelha, rosa, magenta e laranja. As costas e as laterais são cinza, mais escuro nas frequências cinza claro, rosa, verde limão, amarela e azul clara (`:28-33`, `:112-121`). A cor da frequência só tinge o degradê do fundo.

## Rastreador

Regra `TrackerRule`, testada em `TrackerRuleTest`. As linhas são de `WA/EntityTracker.java`. O rastreador tem um relógio que desce um por tique.

- **Lançado** a 1,3 bloco por tique, na direção do olhar (`:49-58`), com o relógio em 2. Com frequência 0 não é lançado (`WA/ItemWirelessTracker.java`, `a(ItemStack, World, PlayerEntity)`).
- **Gruda** quando está solto, não é item, o relógio chegou a 0 e encosta em algo com pelo menos 0,3 de largura; a caixa do alvo ganha 0,4 na largura e 0,2 na altura (`:214-246`). O original varria o caminho do tique ao contrário, da posição anterior para trás (`:229-235`), e por isso grudava um tique depois de encostar; a regra não trata disso.
- **Solto**, cai 0,05 a mais por tique e no chão perde 20% da velocidade horizontal (`:204-212`). Numa parede, a velocidade daquele eixo inverte sem perda, e ele se afasta 0,1 bloco (`:289-309`). Some quando o relógio passa de -6000 (`:68`): 6000 tiques depois de já poder grudar.
- **Transmite sempre**, desde o primeiro tique: solto, grudado ou virado item (`:69-75`). Só se cala enquanto espera um jogador (`:142-145`, `:399-401`).
- **Solta-se** quando o alvo pega fogo ou morre (`:147-149`), ou quando um pistão grudento recolhe a 2 blocos, em linha reta e virado para ele (`:151-161`, `:165-178`). Sai com velocidade sorteada de até meio bloco por tique em cada eixo e o relógio em 5 (`:180-193`).
- **Jogador que morre** é exceção: o rastreador fica onde está, calado e com o relógio parado, e gruda de novo quando o jogador volta (`:142-145`, `:311-323`). A espera vale para a morte sem fogo: um jogador em chamas perde o rastreador ainda vivo, pela regra acima, e então ele cai solto.
- **Fogo no próprio rastreador** apaga e o transforma em item, que pode ser recolhido, por 1200 tiques (`:97-107`, `:134-140`). Depois ele volta a grudar.
- **Só** a lava, o vazio e o tempo solto o destroem (`:117-124`).

**Diferença, por decisão do dono:** ele acompanha o alvo na troca de dimensão e se religa depois de recarregar o mundo. No original, ele se removia quando o jogador estava em outra dimensão (`:68`, `:113`, `:358-360`), e depois de recarregar nunca achava o jogador, porque o nome salvo era comparado por referência (`CodeChickenCore-Client_0.5.3/codechicken/core/CoreUtils.java:41-43`). Aqui o alvo é guardado pelo UUID, e não existe estado "grudado" sem alvo.

## REP

Regra `RepRule`, testada em `RepRuleTest`. As linhas sem arquivo são de `WA/EntityREP.java`.

- Pilha de 16 (`WA/ItemREP.java`), 40 tiques entre dois lançamentos (`WA/RedstoneEtherAddonManager.java:269-271`, `:293-304`).
- Detona ao bater em bloco ou entidade (`:188-191`). Usar o item com um no ar o detona ali mesmo, a qualquer momento e sem gastar outro (`WA/ItemREP.java`, `startUsing`; `WA/RedstoneEtherAddonManager.java:280-291`).
- A detonação solta os raios nesta ordem (`:245-290`): 2 por criatura viva a até 10 blocos, quem lançou incluído; 1 por peça sem fio a menos de 10 blocos, bloqueadas também; 16 em lugares sorteados, até 10 blocos para cada lado.
- Nenhum raio é acrescentado quando já há mais de 50. Como a conta é "menor ou igual", o último alvo pode passar do limite: até 52 com criaturas, até 51 com peças.
- Mira nos pés das criaturas e, em jogadores, na altura dos olhos, porque a posição do jogador na 1.2.5 era a dos olhos (`:254`; `CodeChickenCore-Client_0.5.3/codechicken/core/Vector3.java`, `fromEntity`).
- Bloqueia peças sem bloqueador por perto; no fim do prazo elas se liberam sozinhas (ver "Interferência").

## Tela da frequência

O que a tela pede e o que o servidor aceita: `FrequencyPayloads`, testado em `WirelessFrequencyGameTests`. O cliente só pede; quem decide é o servidor, que ignora por inteiro um pedido fora dos limites ou feito por jogador morto ou espectador.

- **Frequência do aparelho.** Guardada na pilha, no componente `good-old-times:wireless_frequency`, de 0 (nenhuma) a 5000. Só muda num item que nasce com o componente; nos outros o pedido é recusado. No original a frequência era o dano do item (`WC/ItemWirelessFreq.java`, `setFreq`).
- **Nome.** De 1 a 20 letras, numa frequência de 1 a 5000. Um nome que outra frequência já tem é recusado; no original o botão ficava apagado (`WC/GuiRedstoneWireless.java:187-196`).
- **Cor.** O pedido diz em que lugar do inventário está o lumar, dos 36 do jogador, e gasta um. O branco tira a cor e também é gasto. Lumar preto, outro item ou a cor que a frequência já tem: nada é gasto. **No criativo o lumar também é gasto**: o original diminui a pilha sem olhar o modo de jogo (`WC/GuiInvItemSlot.java`, `decrementCurrentStack`).
- **Tabela de nomes e cores.** Vai inteira para o jogador ao entrar e para todos a cada mudança, só com as frequências que têm nome ou cor.

A tela é `FrequencyScreen`, sem menu, e as contas dela estão em `FrequencyScreenGeometry`, testada em `FrequencyScreenGeometryTest`. Posições a partir do centro da janela (`WC/GuiRedstoneWireless.java:43-95`); os números são os dos botões no original.

| Nº | Botão | Simples | Avançado | Tamanho | O que faz |
|---|---|---|---|---|---|
| 0 | x | +69, -77 | +100, -101 | 14 × 15 | volta ao jogo |
| 1, 2 | + e - | +13, -50 e -33, -50 | +17, -85 e -37, -85 | 20 × 20 | soma ou tira 1 |
| 3, 4 | +10 e -10 | +35, -50 e -55, -50 | +40, -85 e -60, -85 | 20 × 20 | 10 |
| 5, 6 | +100 e -100 | +57, -50 e -83, -50 | +62, -85 e -89, -85 | 26 × 20 | 100 |
| 7, 8 | +1000 e -1000 | +39, -28 e -70, -28 | +56, -63 e -89, -63 | 32 × 20 | 1000 |
| 9 | Avançado ou Simples | -27, -15 | +63, +62 | 54 × 16 ou 50 × 16 | troca de modo |
| 10 | Usar | | +25, -60 | 26 × 20 | põe a frequência digitada, de 0 a 5000 |
| 11, 12 | Dar Nome ou Remover | | +53, -22 | 50 × 20 | Remover aparece quando o campo tem o nome da própria frequência |
| 14 | Mudar Fase | | +53, +35 | 61 × 20 | paga a cor com o lumar mostrado |
| 15, 16 | setas do lumar | | +64, +17 e +90, +17 | 12 × 12 | lumar anterior e próximo, entre os que o jogador tem |

O botão 13 do original não aparecia: era o aviso interno da escolha de um nome na lista.

| Parte sem botão | Simples | Avançado | Tamanho |
|---|---|---|---|
| fundo | -88, -83 | -118, -106 | 176 × 166 e 237 × 190 |
| nome do aparelho, centrado | y -78 | y -100 | |
| "Frequência", centrado | y -67 | | |
| número, centrado, branco | y -44 | y -79 | |
| campo da frequência, 4 algarismos | | -20, -59 | 40 × 18 |
| campo do nome, 20 letras | | -100, -20 | 150 × 16 |
| lista de nomes | | -100, -1 | 150 × 71 |
| lumar | | +75, +15 | 16 × 16 |
| "Valor" | | -49, -54 | |
| "Nome da Frequência" | | -65, -31 | |
| "Espectro", na cor da frequência | | +60, +2 | |

- **Modo.** Começa simples e fica guardado entre as aberturas, no cliente, em `config/good-old-times-wireless.properties`, com o nome que tinha na configuração do original (`AdvancedGui`).
- **Lista de nomes** (`WC/GuiNameSlot.java`; `CodeChickenCore-Client_0.5.3/codechicken/core/GuiScrollSlot.java`). Linhas de 10, com barra de 5 à direita. Primeiro os nomes que começam com o que foi digitado, sem olhar maiúsculas, depois os outros, mais escuros; cada grupo em ordem alfabética. Um clique seleciona; o segundo clique na mesma linha, ou Enter, põe o aparelho na frequência daquele nome. Setas para cima e para baixo andam na lista. O nome da própria frequência não aparece enquanto está no campo.
- **Lumar.** Mostra um tipo por vez, na ordem das cores com o branco por último, começando pelo branco. Quando um tipo acaba, passa para o próximo.
- **Enter** num campo aperta o botão ao lado dele.
- **Botão direito** em qualquer ponto da tela roda a ação que o controle remoto registra em `FrequencyScreen.onRightClick` (`WA/RedstoneEtherAddonManager.java:102-119`).
- **Diferenças.** A tela fecha se o aparelho sai da mão. A seleção da lista acompanha o nome, e não o número da linha: no original, outro nome podia ficar selecionado quando a lista mudava de ordem.

## O éter, a interferência e o raio no mundo

O que liga as regras acima ao jogo, no pacote `com.goodoldtimes.wirelessredstone`. As peças estão em "Transmissor, receptor e bloqueador". Os gametests do éter ainda usam substitutos (`WirelessTestKit`), sobre a mesma API das peças, para testar uma regra sem o bloco inteiro.

**Gravação.** `EtherState` guarda um éter só para o servidor, com os dados do mundo normal, no id `good-old-times:wireless_ether`: emissores com seu estado, nomes e cores. Uma entrada ilegível, fora da faixa ou de uma dimensão que não existe é pulada, com uma linha no log. Um nome já usado por outra frequência é recusado. Os arquivos por setor do original (`WC/SaveManager.java`) não foram recriados: só o formato muda.

**Peça que carrega.** Nada é feito dentro da carga do chunk: a peça entra numa fila, e no fim do tique o transmissor confirma sua entrada com o sinal que tem, depois o receptor se registra e ouve o estado atual. O original esperava 3, 5 e 7 tiques; aqui basta a ordem, transmissores antes de receptores. Os emissores sem peça de um chunk que carregou são apagados no mesmo momento.

**Peça que descarrega** não sai do éter. Só sai quando o bloco sai (`BlockEntity.preRemoveSideEffects`).

**Receptor longe (decisão do dono, WA3).** Quando a frequência muda e o receptor está onde nada anda, o jogo pede o chunk por 40 tiques com o ticket `good-old-times:wireless_wake`, de raio 1: o menor em que os tiques agendados do chunk rodam. O receptor é avisado e um repetidor ao lado dele anda. Entidades ali não andam. No original a consulta à peça carregava o chunk do mesmo jeito. Uma frequência que muda sem parar mantém o chunk do receptor carregado enquanto isso.

**Bloqueio.** `JamServer` guarda os relógios de `JamRule`: por posição para as peças, por criatura para os seres vivos. Nada é salvo. A peça bloqueada sai do éter; a mudança de sinal dela não a traz de volta, e no fim do prazo ela entra com o sinal que tiver. Se a peça está longe quando o prazo acaba, o chunk dela é pedido pelo mesmo ticket do receptor longe, e ela volta ao éter: a consulta à peça do original também carregava o chunk (`WC/RedstoneEther.java:297-309`; `MC/world/World.java:1699-1709`). Uma peça bloqueada que volta a esperar um raio (`WC/RedstoneEther.java:448`) continua fora do éter até o próximo raio ou o fim da espera, que a libera (`:305-311`). Aqui um raio cortado também a libera; no original ele só apagava a espera (`:504-512`), e ela ficava muda até recarregar. Recarregar o chunk a libera, como no original (`RP/codechicken/wirelessredstone/redpower/TileRPWireless.java:45`), e quebrá-la apaga o relógio. Quem morre ou sai do jogo também é esquecido (`WC/RedstoneEther.java:345-368`). Sem um bloqueador por perto, o prazo termina sozinho.

**O bloqueador.** `JamServer` guarda também os bloqueadores que funcionam, por posição, cada um com o ponto de onde sai o raio. `JamServer.setJammer` registra um que começou a funcionar, girou ou carregou; `removeJammer` o tira quando ele recebe sinal ou é quebrado. O registro não é salvo: cada bloqueador se apresenta de novo ao carregar.

- Ao começar a funcionar ou ao carregar, ele inicia a espera das peças ao alcance, no fim do tique. Girá-lo só muda o ponto do raio.
- O raio sai do bloqueador mais próximo e vai até a pérola ou a antena da peça. A peça é bloqueada na chegada.
- Quando o prazo acaba com um bloqueador funcionando ao alcance, sai outro raio e o bloqueio se renova. Sem ele, a peça se libera.
- As criaturas por perto são sorteadas e atingidas como em "Criaturas". Espectadores e suportes de armadura ficam de fora.
- **Bloqueador descarregado:** continua no registro e segue bloqueando, como no original, até receber sinal ou sair do mundo. Depois de reabrir o mundo ele só volta a agir quando o seu chunk carrega.
- **Alvo descarregado (diferença):** nenhum raio carrega um chunk. No original a consulta à peça o carregava, e o raio voava sem ninguém por perto (`WC/RedstoneEther.java:297-316`). Aqui a peça já bloqueada continua bloqueada por mais 1200 tiques, e a que esperava só é atingida depois que o chunk dela carrega.

**Dano.** O tipo é `good-old-times:bolt`, sem variar com a dificuldade: na 1.2.5 só varia o golpe de monstro ou de flecha (`MC/entity/mob/player/PlayerEntity.java:626-637`), e o raio não tem autor (`WR-CBE_Core-Client_1.2.2/WirelessRedstoneCore.java:74`). A armadura protege.

**Voo do raio.** `BoltServer.fire` monta o raio com uma semente nova e o faz andar um tique por tique do servidor. O jogo só responde o que há em cada posição (contorno e resistência); quem percorre o caminho é `BoltRule`. Um bloco que responde pela posição implementa `BoltServer.SpecialResistance`, o papel do `ISpecialResistance` do original (`WC/WirelessBolt.java:173-175`); ele recebe o ponto de onde o raio partiu, e não o começo do trecho. Um chunk descarregado conta como vazio. O corpo atingido é o de quem tem a ponta de um trecho **dentro** da caixa, sem contar as faces (`MC/util/math/Box.java:201-207`). Quem é tocado fica bloqueado mesmo sem perder vida, como um jogador no criativo ou ainda invulnerável do golpe anterior (`WC/WirelessBolt.java:184-199` não olha a resposta do dano).

### Desenho do raio

Em `BoltRenderer`, com a conta em `BoltGeometry`; as linhas são de `WC/RenderWirelessBolt.java`. O servidor manda as pontas e a semente a quem tem a área carregada, e o cliente refaz o raio com os blocos que conhece.

Desenhado:

- Duas camadas, nesta ordem: o halo claro (`bolt_glowstone.png`) e o raio vermelho por cima (`bolt_redstone.png`), as duas com transparência, sem escrever profundidade e com luz cheia (`:33-55`).
- Transparência: inteira durante a viagem; depois, ao longo da vida, o halo vai de 40% a 0 e o raio de 100% a 50% (`:64-70`), vezes a luz do trecho (`:85`).
- Crescimento e sumiço: o raio cresce até o alvo e, no fim da vida, apaga-se do começo para a ponta, em metade do tempo da viagem (`:72-74`).
- Largura: cada trecho é uma fita virada para a câmera, com meia largura de `0,0125 × (distância / 5 + 1) × (1 + luz)`, alargada nas emendas pelo seno do meio ângulo (`:79-84`).
- Pontas arredondadas onde nenhum trecho segue; a ponta feita por um corte fica reta (`:90-104`).

Diferente do original: a névoa e o corte pela distância são os do jogo atual.

Não desenhado: nada; a classe não tem outro efeito. O original não toca som.

## Transmissor, receptor e bloqueador

Três peças de face com o mesmo núcleo, `WirelessPartCore`; o bloco diz qual das três é. Colocar, ficar, girar, quebrar, a cobertura fina e a luz são os da peça de face das portas (`redpower-2-portas.md`, § Peça de face). A chave de fenda as gira; agachado, abre o endereço do transmissor e do receptor no barramento do computador. Nesta seção, os arquivos sem caminho são de `RP/codechicken/wirelessredstone/redpower/`.

**Lados.** Só o lado de trás é de redstone: é a entrada do transmissor e do bloqueador e a saída do receptor. Um receptor aceso dá 15, fraco e forte, ao bloco de trás. Os outros três lados do transmissor e do receptor têm a classe de ligação 66, a do cabo de fita do computador. Os três do bloqueador não ligam com nada.

**Computador.** O transmissor e o receptor atendem no barramento, no endereço 10 (`TileRPWireless.java:22, 167-205`); o bloqueador não. Um programa lê a frequência e a troca, de 0 a 5000; fora disso a peça fica com a que tem. A troca acontece ao escrever o byte alto, que se junta ao que já foi escrito: dois bytes altos seguidos, sem um baixo entre eles, se misturam, como no original. Registros e endereço: `redpower-2-computador.md`, § Barramento, V6 e V7.

**Avisos.** Um transmissor só fala com o éter quando a entrada muda. O receptor muda quando o éter avisa. O bloqueador funciona sem sinal e para com ele. Se a fonte está num chunk não carregado, vale a última leitura; ao chegar o chunk, o transmissor lê de novo.

**Frequência.** O clique em pé na placa abre a tela, que pede a mudança pela posição do bloco (`FrequencyPayloads.openAt`, `OpenAt`, `SetAt`; o bloco é um `FrequencyPayloads.Tunable`). O servidor recusa um pedido fora do alcance ou num chunk não carregado. Agachado, a tela não abre; o bloqueador não tem tela. O clique com o controle remoto dá à peça a frequência dele (`RemoteItem.FrequencyHolder`).

**Bloqueada.** A peça bloqueada apaga. Um transmissor bloqueado pode desligar, mas não ligar. Trocar a frequência a mantém bloqueada, com prazo novo. **Mania mantida:** um receptor bloqueado que troca de frequência pega o estado da nova e fica com ele, porque a ouve ao sair do éter (`TileRPReceiver.java:110-124`).

**Ao carregar.** Salvam-se a face, a rotação, a frequência e o sinal. O bloqueio é esquecido, como no original. O transmissor lê a entrada de novo; **diferença**, por decisão do dono: no original ele voltava com o estado salvo, apagado se o bloqueio foi cortado pela recarga (`TileRPTransmitter.java:53-57`). O bloqueador não lê nada até algo mudar ao lado dele, como no original (`TileRPJammer.java:34-36`): um desligado volta desligado.

### Desenho das peças

As contas são de `PartRule` e `WirelessPartGeometry`, sem classe do jogo.

- `WirelessPartDraw` põe no chunk a placa, cujo topo muda com o sinal, e a antena do receptor.
- `WirelessPartRenderer` desenha a cada quadro a haste (obsidiana no transmissor, vara de blaze no bloqueador), a pérola e o número da frequência, escrito duas vezes na placa. A pérola e o número aparecem até 64 blocos; a haste, até onde o chunk aparece.
- A pérola gira mais rápido quanto maior a frequência. A do transmissor gira ligada e para desligada; a do receptor gira sempre, menos bloqueada; a do bloqueador gira enquanto ele funciona, numa velocidade sorteada.
- Quando um bloqueio começa e quando acaba, a pérola pisca, um passo a cada 3 tiques, por até 24.
- `WirelessPartItemModel` desenha o item, com a peça desligada e a pérola parada, sem número.
- Não há partículas: o original não solta nenhuma.

### Receitas das peças

| Peça | Fileiras |
|---|---|
| Transmissor Sem Fio | transceptor sem fio; bastão de obsidiana; pastilha de pedra e 2 fios de pedra |
| Receptor Sem Fio | antena receptora; bastão de obsidiana; pastilha de pedra e 2 fios de pedra |
| Bloqueador Sem Fio | transceptor de blaze; vara de blaze; pastilha de pedra e 2 fios de pedra |

As duas primeiras fileiras têm um item só, na coluna da esquerda. Vale qualquer bastão da etiqueta `c:rods/obsidian`.

O caso `wireless-parts-draw` de `tools/oracle/run.sh` compara o desenho com o original. No jogo: `WirelessPartGameTests` e `WirelessJamGameTests`.

## Farejadores

O Farejador Sem Fio e o Farejador Privado são itens de mão, de pilha 1 (`WA/ItemWirelessSniffer.java`, `WA/ItemPrivateSniffer.java`), que abrem uma tela com um quadrado para cada frequência. Receitas em `WR-CBE_Addons-Client_1.2.2/WirelessRedstoneAddons.java:66-84` e `:113-128`. O braço não balança ao usar.

**O que o servidor manda** (`SnifferPayloads`, testado em `WirelessSnifferGameTests`). Ao abrir, o estado das 5000 frequências em 625 bytes, um bit para cada, da frequência 1 em diante (`WA/RedstoneEtherAddonManager.java:158-180`); depois, só cada mudança, na hora. Para quando a tela fecha e quando o jogador morre ou sai. Um jogador bloqueado recebe só o aviso do bloqueio, e quando ele acaba recebe o estado inteiro de novo; o bloqueio que começa com a tela aberta também é avisado.

A tela é `SnifferScreen`, com as contas em `SnifferGeometry`, testada em `SnifferGeometryTest`. Linhas de `WA/GuiWirelessSniffer.java`.

| Parte | Lugar | Tamanho | Linhas |
|---|---|---|---|
| fundo, `sniffer.png` | -128, -100 do centro da janela | 256 × 200 | `:16-17`, `:65-66`, `:75` |
| botão "Próxima" | +40, +75 do centro | 50 × 20 | `:35` |
| botão "Anterior" | -90, +75 do centro | 50 × 20 | `:36` |
| título, o nome do item, centrado | y 10 do fundo | | `:82` |
| quadrados, 40 colunas por 25 linhas | a partir de 8, 24 do fundo, um a cada 6 | 5 × 5, com o centro de 3 × 3 | `:83`, `:125-143` |
| "primeira - última", centrado | y 181 do fundo | | `:84-85` |
| dica, sobre o ponteiro | canto de baixo à esquerda no ponteiro | largura do texto + 3 × 12 | `:87-93` |

- **Páginas.** 5, de 1000 frequências; depois da última vem a primeira, e antes da primeira a última (`:40-54`). A tela abre sempre na primeira.
- **Brilho.** 64 enquanto a frequência está ligada, e na hora em que liga; desligada, o brilho é multiplicado por 0,9 a cada tique, sem a fração, e chega a 0 em 24 tiques (`:147-178`).
- **Centro.** Da cor "desligada" para a "ligada", na proporção do brilho (`:105-109`).
- **Borda.** A cor da frequência, quando ela tem uma, sem brilho; sem cor, da borda "desligada" para a "ligada" (`:111-119`).
- **Jogador bloqueado.** Todos os quadrados ficam na cor de bloqueio, no centro e na borda.
- **Dica.** O número e, quando há, o nome da frequência (`:100-103`). O vão entre dois quadrados conta como o quadrado anterior, e os 5 pixels antes da primeira coluna e da primeira linha contam como elas (`:56-60`).
- **Fechar.** Escape volta ao jogo; a tecla do inventário não fecha. O jogo não para com a tela aberta (`:121-123`).

Cores, da configuração do pacote (`original/config/WirelessRedstone.cfg`, `addon.sniffer.gui`), iguais aos padrões do código (`:180-194`):

| Linha da configuração | Cor | Uso |
|---|---|---|
| `colour.on` | `ff0000` | centro, ligada |
| `colour.off` | `700000` | centro, desligada |
| `colour.jammed` | `707070` | centro, jogador bloqueado |
| `border.on` | `ee0000` | borda, ligada |
| `border.off` | `500000` | borda, desligada |
| `border.jammed` | `505050` | borda, jogador bloqueado |
| `colour.private.on`, `colour.private.off` | `40f000`, `40a000` | nunca vistas em um jogador; fora do código |
| `border.private.on`, `border.private.off` | `20e000`, `209000` | nunca vistas em um jogador; fora do código |

**Farejador Privado (decisão do dono, WA1: como no pacote).** As cores privadas do original são só das frequências que o jogador marcou como suas (`WA/GuiPrivateSniffer.java:47-83`), e o clique que marca exige uma frequência até o limite das compartilhadas (`:19-20`), que em um jogador é 0 (`WC/RedstoneEther.java:115-119`). Por isso a tela é a mesma do Farejador Sem Fio, nas mesmas cores, e clicar num quadrado não faz nada. Mudam o título e a dica, que mostra só o número, nunca o nome, e avisa quando o jogador está bloqueado (`:32-44`).

Diferente do original:

- Durante o bloqueio a tela não sabe o que muda. Uma frequência que desligou nesse tempo já aparece apagada quando ele acaba; no original ela podia ainda estar sumindo.
- Usar o farejador de novo com a tela já aberta para o servidor não faz nada: com a conexão lenta, o botão segurado abriria uma segunda tela.

## Mapa sem fio

O mapa do jogo (decisão do dono, WA7), com uma camada por cima que mostra os emissores ligados. Classe `WirelessMapItem`; item `good-old-times:wireless_map`, uma unidade por pilha.

**Receita** (`WR-CBE_Addons-Client_1.2.2/WirelessRedstoneAddons.java:85-87`). Oito papéis em volta de um triangulador de qualquer frequência.

**Nascimento.** Ao ser fabricado, o mapa fica na escala 3 (8 blocos por ponto), centrado no **bloco de quem o fez** e na dimensão dele (`MC/item/MapItem.java`, `onResult`). O mapa do jogo atual cai numa grade; por isso o centro é trocado na forma gravada de um mapa novo (`MapItemSavedData.CODEC`). Como na 1.2.5, o terreno é desenhado em blocos de 8 a partir de um múltiplo de 8, então o desenho pode ficar até 7 blocos deslocado do centro; os emissores e o jogador, não.

**Mapa que ninguém fabricou** (aba criativa, comando, fabricador automático): nasce no primeiro tique em que alguém o carrega, centrado no x e no z do ponto de nascimento do mundo e na dimensão em que está, como no original (`MC/item/MapItem.java`, `getSavedMapData`).

**O que o jogo faz com ele.** Nada olha para o item `minecraft:filled_map`; tudo olha para o componente `minecraft:map_id` **(jar)**, e a exploração é de `MapItem`. Então valem para o nosso item: segurar com as duas mãos, com a outra livre, ou com uma; a exploração enquanto está na mão; a marca do jogador; o envio do desenho ao cliente; a moldura. Só as receitas de copiar e de ampliar na bancada escolhem por tag (`clonable_maps`, `extendable_maps`), e o mapa sem fio não está nelas: na 1.2.5 não existiam. A mesa de cartografia não o amplia, pela mesma tag, mas o trava com vidro e o copia com um mapa vazio, como a qualquer item com `map_id`.

**Pontos** (`WA/RedstoneEtherAddonManager.java:193-232`; `WC/RedstoneEther.java:948-966`). A cada tique o servidor procura os emissores de quem segura o mapa (`MapNodes`) e manda a lista quando ela muda (`MapNodesPayload`, `good-old-times:wireless_map_nodes`). Entra na lista todo emissor **ligado** na dimensão do mapa e dentro da área dele, as quatro bordas incluídas: os blocos, também os de áreas descarregadas, e os aparelhos portáteis, no lugar exato de quem os leva. Os receptores não entram. A posição vai em pontos do mapa: `(x - centro x) / blocos por ponto + 64`, com a fração; o mesmo para z (`WA/WirelessMapRenderer.java:30-31`, `:50-51`). A lista é vazia para o jogador bloqueado e para quem está em outra dimensão que a do mapa. O cliente desenha a última lista que recebeu, no máximo um tique atrasada.

Diferente do original: vale o mapa em qualquer uma das mãos (a 1.2.5 só tem uma); a chave de um aparelho no éter (`EtherState.addMobile`) tem de ser o UUID de quem o leva, pois o éter não guarda a posição dele.

**Camada** (`WA/WirelessMapRenderer.java`, desenhada por `MapOverlay`, com a conta em `MapOverlayGeometry`). Entra logo depois do desenho do mapa na mão, por `WirelessMapHandMixin`.

Desenhado:

- Cada emissor é um losango que gira: dois quadrados, o de fora com meia diagonal de 0,75 ponto do mapa e metade do brilho, o de dentro com 0,6 e brilho inteiro (`:102-103`).
- Cor da frequência; **vermelho** `ff0000` quando ela não tem (`:32-35`, `:52-55`), e não o branco dos outros aparelhos.
- Giro: `(tempo do mundo mod 100000) / 20 × (0,000596 × frequência + 0,02)` voltas, de 0,02 a 3 voltas por segundo (`WC/RedstoneEther.java:1044-1052`). Anda por tique, sem suavizar entre dois, como no original.
- Por cima de tudo que o mapa mostra, também da marca do jogador, com mistura (`:78-81`). A luz é a do mapa na mão, como no original (`MC/client/render/ItemInHandRenderer.java:199-202`).
- Só em primeira pessoa (`:111-113`), com uma ou com as duas mãos.

Diferente do original: ele não olhava a profundidade, e a camada cobria também os dedos. O desenho do jogo que recebe a luz (`RenderTypes.text`) olha; por isso a camada fica um pouco à frente do mapa, e o dedo que segura a borda a esconde ali.

Não desenhado:

- A camada no mapa posto numa moldura: a 1.2.5 não tem moldura.
- A troca de centro e escala que o cliente recebia num servidor (`:83-100`): o ponto já vem em pontos do mapa.
- O desenho do mapa em si (`:75`) é o do jogo atual.

## Controle remoto e triangulador

Os dois aparelhos de mão que não são entidades: `RemoteItem` e `TriangulatorItem`, testados em `WirelessRemoteGameTests` e `WirelessTriangulatorGameTests`. Pilha de 1, com a frequência no componente `good-old-times:wireless_frequency`. Agachar e usar abre a tela da frequência, também sobre um bloco (`WC/ItemWirelessFreq.java`; `WA/RedstoneEtherAddonManager.java`, `openItemGui`).

**Nome.** Com frequência, o nome mostra o número, e antes a cor quando ela tem uma: "Red Wireless Remote 12", "Controle Remoto Sem Fio Vermelho 12" (`WA/ItemWirelessRemote.java` e `WA/ItemWirelessTriangulator.java`, `a(ItemStack)`). As cores só chegam ao cliente, que as entrega em `WirelessDevices.nameColoursWith`; a palavra da cor é a do jogo.

**Controle remoto.**

- Transmite enquanto o botão de usar está apertado (`WA/RedstoneEtherAddonManager.java`, `processRemote`). No éter é um aparelho portátil com o UUID do jogador como chave.
- Não é o "item em uso" do jogo: com ele ligado o jogador bate, minera, anda sem lentidão, e o botão apertado sobre uma alavanca a vira de novo a cada 4 tiques.
- O servidor liga no clique e guarda quem está com o controle ligado. O cliente avisa uma vez, com `good-old-times:wireless_remote_release`, quando o botão sobe ou abre uma tela que não é a da frequência (`RemoteGesture`), e repete o aviso se o controle continuar aceso sem botão. As outras causas de desligar são do servidor. Com a opção do jogo de alternar o uso, um clique liga e o seguinte desliga.
- Não liga com frequência 0 (`WA/ItemWirelessRemote.java`) nem com o jogador bloqueado. Desliga ao soltar, trocar de espaço, abrir qualquer tela que não a da frequência, ser bloqueado, morrer ou sair.
- Ligado, a tecla de largar não faz nada (`onDroppedByPlayer`).
- Num bloco cuja peça implementa `RemoteItem.FrequencyHolder`, o clique põe nela a frequência do controle e não liga nada. Em qualquer outro bloco, o controle liga e o bloco também é usado (`onItemUseFirst`).
- Na tela da frequência, o botão direito liga o controle e soltá-lo o desliga; o clique que abriu a tela não conta (`ticksInGui`). Fechar a tela com o botão apertado o mantém ligado.
- A frequência transmitida é a do momento em que ligou: mudá-la na tela com o botão apertado só vale no próximo clique, como no original (`WA/Remote.java`).
- Ligado, a pilha leva o componente `good-old-times:wireless_remote_on`, que o desenho e a tecla de largar leem e que não liga nada. Uma pilha salva acesa, sem ninguém com ela ligada, apaga no próximo tique no inventário (`WA/ItemWirelessRemote.java`, o `a` do tique).
- Desenho: aceso enquanto ligado, com a parte de baixo tingida pela cor da frequência, branca quando não há cor. O original pintava os 30 ícones ao iniciar (`WA/RemoteTexManager.java`).

**Triangulador.** As regras da agulha estão em "Triangulador", acima; aqui, quem faz o quê.

- A cada tique o servidor lê, para cada frequência que o jogador leva num triangulador (inventário e cursor), a direção no mundo para onde os emissores puxam, e manda só o que mudou: `good-old-times:wireless_needle`, com a frequência, se há agulha e a direção, se houver. Um aparelho portátil entra pela posição da entidade cujo UUID é a chave dele no éter.
- O cliente desconta o próprio olhar e move a agulha, uma por frequência, com a inércia de `NeedleRule`. O original em rede mandava o ângulo já com o olhar do jogador (`WA/AddonPacketHandler.java`, tipo 55).
- "Grudado no jogador" é a resposta de `TriangulatorItem.Attached`, que a entidade do rastreador implementa.
- Diferença: só tem agulha o triangulador cuja frequência o jogador leva. No original, também o que ele via num baú aberto ou na mão de outro.

**Desenho do triangulador.** O modelo do item junta o anel, o degradê tingido pela frequência e um dos 104 desenhos da agulha, escolhido pela propriedade `good-old-times:wireless_needle` (`NeedleProperty`). Cada desenho são duas texturas brancas, a ponta e as costas com as laterais, porque cada parte tem a sua cor. `tools/textures/wirelessredstone.py` as escreve com a mesma conta de `NeedleRule`, e `WirelessDevicesDataTest` compara as duas ponto a ponto. Não existe o limite de 256 trianguladores diferentes que derrubava o original (`WA/TriangTexManager.java`, `processAllTextures`).

## Rastreador e REP no mundo

O que liga `TrackerRule` e `RepRule` ao jogo: os itens e as entidades lançadas, no pacote `com.goodoldtimes.wirelessredstone`, conferidos em `WirelessTrackerGameTests` e `WirelessRepGameTests`.

### Rastreador na mão

Pilha de 1 (`WA/ItemWirelessTracker.java:12`). Usar agachado abre a tela da frequência; de pé, lança e gasta um fora do criativo, com o som do arco, baixo e grave. Sem frequência nada acontece. Com frequência, o nome termina no número, sem a cor dela (`:42-54`).

Sai 0,12 bloco acima dos olhos. No original em um jogador a posição do jogador já era a dos olhos, e a altura deles, 0,12, ainda era somada (`MC/entity/mob/player/PlayerEntity.java:601-603`).

### Rastreador no mundo

- **Contato.** Gruda **um tique depois de encostar**, como o original: a cada tique ele procura ao longo do trecho andado no tique anterior, do fim para o começo, a passos de 0,05. O original esticava para trás o passo do tique atual (`WA/EntityTracker.java:229-235`); aqui vale o trecho de fato andado, que só difere dele logo depois de uma batida.
- **Lugar no alvo.** Fica do lado em que encostou, na face da caixa do alvo (`:248-287`), e gira com o corpo dele, não com a cabeça. Num alvo que não é ser vivo, como um barco, o original girava o rastreador para o lado contrário (`:395-397`); aqui ele gira junto.
- **Partes do dragão** não seguram o rastreador, porque não existem fora dele.
- **Pistão.** Conta o pistão grudento em movimento de volta, a 2 células da célula do meio do rastreador.
- **Lava** também destrói o rastreador levado por um alvo. Portal não o leva: só o alvo o faz mudar de dimensão.
- **Alvo que não está no mundo.** Um jogador é esperado sempre, com o rastreador calado e o relógio parado. Um bicho é esperado do mesmo jeito enquanto as entidades dos chunks em volta não carregam; com tudo carregado, se ele falta por 5 tiques seguidos, o rastreador se solta, cai, volta a transmitir e pode grudar em outro.
- **Defeito do original corrigido.** Ele também contava 5 tiques para soltar o rastreador de um bicho que não achava (`WA/EntityTracker.java:311-332`), mas descontava 2 por tique (`:332`, `:109-111`) e só olhava se a conta era 0 (`:312`): de 5 passava a 3, 1 e -1, e nunca soltava. Aqui vale a intenção: depois dos 5 tiques ele fica solto como qualquer outro.
- **Enquanto o bicho falta (diferença do original).** O original transmitia nessa espera (`WA/EntityTracker.java:72-73`, `:399-401`: só o jogador fora do jogo o calava) e grudava em qualquer coisa que encostasse no lugar dele, de qualquer largura (`:325-329`). Aqui ele fica calado e não gruda em nada até se soltar.

Efeitos de `WA/RenderTracker.java`, todos desenhados por `TrackerRenderer` com as medidas de `TrackerGeometry`:

- base de obsidiana em cruz, com 6 pixels de lado e 1 de espessura, e um pedestal de 2 × 2 × 2 no meio, com a textura da obsidiana do jogo (`:22-69`, `:75-94`);
- pérola de vinte faces sobre o pedestal, com luz a 75% sem frequência e inteira com ela (`:101`);
- a pérola gira mais depressa quanto maior a frequência, fica parada sem ela, e sobe e desce 0,02 bloco (`:96-99`);
- sem sombreado por face, com a luz do lugar (`:74`, `:103`);
- grudado, fica de pé para fora do alvo e acompanha o movimento dele entre um tique e outro (`:110-128`);
- como item, gira e balança (`:129-134`);
- o item na mão, no chão e no inventário é o mesmo desenho, nas três posições do original, e a pérola se move também no inventário (`:145-163`).

Não desenhado: nada. Diferente do original: o giro com o corpo do alvo é suavizado entre um tique e outro; na mão e no inventário a luz é a do jogo atual.

### Troca de dimensão e gravação do rastreador

- **Dimensão (decisão do dono, WA4).** O rastreador vai com o alvo no mesmo momento, e a frequência não pisca. Vale para bicho, jogador e para o jogador que renasce ou sai do End. Um rastreador que não estava carregado nessa hora vai quando voltar a andar.
- **Longe, na mesma dimensão.** Renascer longe e ser teleportado (comando, pérola do ender) também levam o rastreador, antes que o chunk de onde o alvo saiu pare. Enquanto o jogador está na tela da morte, o rastreador segura o próprio chunk, sem que as entidades dele andem: hoje um jogador morto não segura chunk nenhum, e na 1.2.5 o mundo em volta dele continuava carregado.
- **Recarregar (WA4).** Ele volta grudado no mesmo alvo, no mesmo lugar do corpo, e transmite assim que o alvo está no mundo.

| Chave nossa | No original (`WA/EntityTracker.java:337-349`, `:362-378`) | Conteúdo |
|---|---|---|
| `frequency` | `freq` | 0 a 5000; fora disso vira 0 |
| `target` | `player`, o nome, só com jogador; `attached`, sim ou não | UUID do alvo, jogador ou bicho; sem ela, está solto |
| `target_is_player` | não há; `player` só existia com jogador | se o alvo é um jogador, que é esperado sempre; sem ela, espera |
| `item` | `item` | se pode ser recolhido |
| `clock` | `attachCount` | o relógio de `TrackerRule`, em tiques |
| `offset` | `attachedX`, `attachedY`, `attachedZ`, só com jogador | do meio do alvo ao rastreador, em blocos |
| `offset_yaw` | `attachedYaw`, só com jogador | o giro do corpo do alvo quando `offset` foi medido |

No original, com o rastreador grudado, `attachCount` era gravado e não servia para nada: a leitura punha 5 no lugar (`:375-377`). Com um bicho, só ficava `attached`, sem dizer em quem. Por isso não há aqui um "grudado" gravado à parte.

### REP no mundo

- **Na mão.** Usar lança um e gasta um fora do criativo, com o mesmo som do rastreador. Com um do jogador no ar, usar de novo o detona ali, sem gastar. O intervalo de 40 tiques é um tempo de recarga próprio, `good-old-times:rep_throw`: com o tempo de recarga do item, o jogo recusaria também o uso que detona.
- **Voo.** 1,5 bloco por tique, com o pequeno desvio sorteado das coisas lançadas. Perde 1% da velocidade por tique, 20% na água, e cai 0,03 a mais (`WA/EntityREP.java:74`, `:218-235`). Sai 0,02 bloco acima dos olhos e 0,16 para o lado da mão (`:64-67`; os 0,12 a mais têm a causa explicada no rastreador).
- **Bate** em bloco ou entidade. Planta, tocha e portal também o detonam, porque o traçado do original parava em tudo menos fogo e líquido; a bola de neve de hoje passa por eles.
- **De onde saem os raios.** Do lugar em que ele estava no começo do tique da batida, um passo antes do obstáculo, como no original, que detonava antes de mover (`:188-197`). Detonado na mão, de onde está.
- **Alvo do raio numa peça:** o meio do bloco.
- **Quem lança** também leva raio.

Efeitos de `WA/RenderREP.java`, desenhados por `RepRenderer`: a figura do item, com meio bloco de lado, sempre de frente para a câmera, com um quarto dela abaixo da posição e com a luz do lugar (`:11-32`). Não desenhado: nada. Não há som na detonação, como no original.

Receita: a do original cita também pó de redstone e pedra luminosa, que o desenho dela não usa (`WR-CBE_Addons-Client_1.2.2/WirelessRedstoneAddons.java:87-106`); aqui não são ingredientes.
