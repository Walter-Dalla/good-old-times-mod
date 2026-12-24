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
