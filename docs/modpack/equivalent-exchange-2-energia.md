# Equivalent Exchange 2: energia

A rede de EMC das máquinas do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP): coletores, relés e quem recebe deles. As regras ficam em `com.goodoldtimes.ee2.energy`, sem nenhuma classe do jogo; só `TimeFactor` importa o jogo. As linhas citadas são dos arquivos de `EE2ClientV1.4.6.7/ee/` da referência.

## A rede

- **Unidade.** As máquinas contam em EMC escalado, um inteiro: 80 unidades valem 1 EMC (`TileCollector.java:426`, `TileRelay.java:355`).
- **Pacote.** Quem envia pergunta a cada vizinho se ele aceita o pacote e depois entrega (`EmcNode.receive`, `IEEPowerNet.java`). O pacote é aceito inteiro ou recusado. A resposta é recalculada na entrega, e pode ser outra.
- **Lados.** Toda varredura segue a mesma ordem: cima, baixo, +z (sul), −z (norte), +x (leste), −x (oeste) (`TileCollector.java:334-340`, `TileRelay.java:406-430`). Quem recebe também é informado do lado, mas nenhuma máquina o usa: coletor (`TileCollector.java:322-332`), relé (`TileRelay.java:362-377`), condensador (`TileCondenser.java:340-350`) e fornalhas (`TileDMFurnace.java:618-628`).
- **Bônus.** Cada relé tem um bônus, que o coletor soma ao que oferece e ao que entrega a ele (`TileCollector.java:339`). As outras máquinas têm bônus 0.

## O fator de tempo

O Watch of Flowing Time acelera as máquinas da dimensão, no pedestal ou com os jogadores. Coletores, relés e as duas fornalhas multiplicam o trabalho pelo inverso do fator; o condensador nunca o lê.

- **Conta.** Começa em 1 e é multiplicado por 0,9 uma vez por pedestal, com o arredondamento de `float` do original, e nunca fica abaixo de 0,1 (`EEBase.java:1000-1011`). Os relógios dos jogadores fazem a mesma conta, sem piso (`EEBase.java:1059-1067`): cada relógio ativo conta a sua carga mais 1 (`mod_EE.java:345-362`). As máquinas usam 1 dividido pelo produto dos dois (`TileEE.java:61-64`). O original ainda multiplica por um fator de configuração sobre 16, que no pacote é 16, ou seja, 1.
- **Lugares numerados.** Um pedestal com o relógio, ao ser ligado, ocupa o primeiro número livre a partir de 0 (`EEBase.java:1013-1023`). Toda varredura vai de 0 até a quantidade de entradas menos 1 (`EEBase.java:1004`, `1028`, `1036`).
- **Peculiaridade mantida.** Desligar um pedestal deixa um buraco, e quem está além da quantidade não conta. Com A e B ligados o fator é 0,81; desligado o A, o B fica sozinho no número 1 e o fator volta a 1; um terceiro pedestal ocupa o número 0 e o fator volta a 0,81.
- **Validação.** Sai da lista a entrada cuja posição não tem um pedestal ligado, e também a repetida (`EEBase.java:1025-1048`). Acontece uma vez por tick (`mod_EE.java:175`), a cada leitura do fator e quando o efeito do relógio é desligado (`TilePedestal.java:534-538`, `1133-1135`). A quantidade diminui durante a própria varredura, que por isso termina antes. A validação não pergunta o que o pedestal segura: um que segue ligado continua contando.
- **Pedestal longe.** Um pedestal em chunk descarregado continua contando. No original a própria consulta carregava o chunk (`World.java:364-366`, `1699-1709`; `ChunkCache.getChunk`), encontrava o pedestal ligado e o mantinha. Aqui a entrada fica sem que o chunk seja carregado, o que dá a mesma conta.
- **Ao carregar.** Um pedestal salvo ligado se acrescenta de novo no primeiro tick depois de carregar (`TilePedestal.java:86-89`, `526-531`). A lista nunca é salva: depois de reiniciar o servidor, ela se refaz à medida que os chunks carregam. Quando só o chunk recarrega, o pedestal pode ocupar um número menor, e a varredura tira a entrada antiga. Um que não contava, por estar além da quantidade, volta então a contar.
- **Dimensões.** O original tem uma lista só e a confere contra o mundo que está rodando; com um jogador há um mundo por vez. Aqui há uma lista por dimensão, e um pedestal só acelera as máquinas da sua.
- **Só no servidor** (`EEBase.java:1027`). O cliente mostra o que as máquinas sincronizam.

No código: `PedestalSlots` (lugares), `TimeFactorRule` (conta) e `TimeFactor` (uma lista por dimensão). O bloco do pedestal implementa `TimeFactor.Pedestal` para a validação saber se está ligado.
