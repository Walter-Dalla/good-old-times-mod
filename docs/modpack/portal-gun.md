# Portal Gun: comportamento recriado

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/`, com a configuração do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado. Os sons são os arquivos originais (decisão do dono, 2026-12-13), e os dois sprites da borda do portal são cortados do original; o nome, as outras texturas e o visual são próprios do projeto, desenhados por código.

Código: pacote `com.goodoldtimes.portalgun`. As regras sem classes do jogo ficam em `com.goodoldtimes.portalgun.rule`: o vocabulário (`PortalChannel`, `PortalColour`, `PortalPlane`), as cores (`ColourRule`), a arma (`GunRule`), o projétil (`ProjectileRule`) e as faíscas (`SparkRule`).

Esta é a parte 1 de 3 (execução 31 do plano mestre): a arma, o projétil, os dois portais ligados, a travessia e a superfície do portal como plano animado. O resto está em § Adiado.

## Arma

Regra em `GunRule`: que cor a arma pode disparar, se ela reinicia, o que a fornalha faz dela e qual par de espaços se funde; as opções do modpack que tocam a arma são constantes com o nome da opção (`SHOOT_THROUGH_GLASS`, `AUTO_MERGE`, `EQUIP_SOUND`).

Um único item, **Portal Gun** / **Arma de Portais** (`good-old-times:portal_gun`), pilha de 1, sem durabilidade. O estado fica em três componentes do item:

| Estado | Valores | No original |
|---|---|---|
| Canal | `def`, `coop_a`, `coop_b`, `self` | o dano 0, 1, 2, 3 do item |
| Cor única | nenhuma, azul, laranja | o dano 4 (azul ou laranja conforme o item) |
| Última cor disparada | azul, laranja | qual dos dois itens (azul ou laranja) o jogador segura |

- **Canal.** Cada canal tem um par de portais, um azul e um laranja. A arma comum usa `def`; com corante azul-claro vira `coop_a`, com corante amarelo `coop_b`, com costeleta de porco crua `self`. Uma arma de cor única sempre usa `def`.
- **Arma de cor única.** Dispara só a sua cor e não fecha portais com a tecla de reinício. Nasce na fornalha: uma arma comum (canal `def`, não única) derretida vira a arma única da última cor que disparou. Arma tingida ou já única não vai à fornalha.
- **Fusão.** Uma arma única azul e uma laranja se juntam de volta numa arma comum (canal `def`, última cor azul), de dois modos: pela receita sem forma (§ Receitas) e sozinhas no inventário (opção do modpack ligada). No inventário, a cada tique, a primeira arma única azul e a primeira laranja achadas, contando os espaços em ordem, se juntam: o espaço de número menor recebe a arma comum e o outro fica vazio. Com só uma das duas, nada acontece.
- **Ao disparar** a outra cor, a arma passa a lembrar dela (no original o item era trocado pelo outro dos dois itens).
- Segurar a arma não quebra blocos: o golpe de mineração e o balanço do braço são suprimidos enquanto ela está na mão. Bater numa criatura continua normal.
- Ao selecionar a arma (vinda de um espaço sem arma) toca o som de equipar (opção do modpack ligada).
- No modo criativo aparecem as quatro armas comuns (uma por canal), nenhuma única.

## Receitas

Em grade 3 × 3, resultado de 1 unidade:

| Resultado | Forma | Ingredientes |
|---|---|---|
| Arma comum (`def`) | `OFF / DPF / FOF` | O obsidiana, F lingote de ferro, D diamante, P pérola do Ender |

Sem forma:

| Resultado | Ingredientes |
|---|---|
| Arma comum (`def`, última cor azul) | arma única azul + arma única laranja |
| Arma `coop_a` | arma comum + corante azul-claro |
| Arma `coop_b` | arma comum + corante amarelo |
| Arma `self` | arma comum + costeleta de porco crua |

O corante e a costeleta só aceitam a arma comum do canal `def`, não única; a última cor disparada passa para o resultado.

Fornalha: arma comum do canal `def` → arma única da última cor disparada (§ Arma).

## Controles

| Ação | Tecla | Efeito |
|---|---|---|
| Disparar azul | ataque (botão esquerdo) | lança o projétil azul |
| Disparar laranja | usar (botão direito) | lança o projétil laranja |
| Zoom | tecla própria, padrão Z | liga ou desliga o zoom (§ Zoom) |
| Reiniciar | tecla própria, padrão R | fecha os dois portais do canal da arma; não vale para a arma única |

- Tudo só com a arma na mão e nenhuma tela aberta, e só na borda do botão: segurar não repete o disparo.
- Disparar dá um tranco no braço para cima; reiniciar dá meio tranco.
- Reiniciar toca o som de reinício.
- Olhando para um pedestal da arma a até 4 blocos, nenhum dos dois disparos sai (nem tranco nem som), como no original.

## Projétil

Regra em `ProjectileRule`.

- Caixa de 0,5 × 0,5, sem gravidade, nunca gravado com o mundo, sem item.
- **Saída.** Parte dos olhos do jogador, 0,11 mais abaixo e 0,16 para o lado (para a direita do olhar, pela rotação horizontal); a direção é a do olhar, normalizada. O original faz essas contas com a tabela de senos do jogo de 2012, em `float`, e a regra repete isso.
- **Velocidade.** 5 blocos por tique, andados como 5 passos de 1 bloco.
- **Cada passo**, nesta ordem: primeiro o raio contra os blocos que têm forma de colisão (líquidos não contam), do ponto atual até o fim do passo; se acertou um bloco, o passo termina ali; senão o projétil anda o passo inteiro e então: na água solta quatro bolhas, faz o som de respingo e acaba; na lava acaba sem nada.
- **Grade de ferro** é sempre atravessada: o projétil vai para o ponto do acerto mais um quarto do passo e o tique termina ali (os passos que faltavam do tique não são andados). **Vidro e painel de vidro** param o projétil como qualquer bloco (opção do modpack desligada).
- **Bloco atingido:** o portal tenta abrir na face atingida; se abre, toca o som de abrir da cor; se não abre, saem 35 faíscas no ponto do acerto e toca o som de superfície inválida.
- **Rotação do projétil** (para desenhar e para escolher o eixo do portal no chão e no teto): a horizontal é o ângulo de (velocidade x, velocidade z) e a vertical o ângulo da velocidade y sobre o módulo horizontal, nas convenções da 1.2.5 (um disparo com o olhar a 90° sai com rotação horizontal −90°; olhando 45° para cima, sai com rotação vertical +45°).
- **Faíscas** (regra em `SparkRule`). Cada uma sai com velocidade horizontal aleatória de −0,1 a 0,1 em x e em z e vertical de −0,65 a 0,85 (diferenças de dois sorteios), um de quatro desenhos, tamanho 1,2 vez o comum e vida de 12 a 60 tiques (12 dividido por um sorteio entre 0,2 e 1,0). A cada tique: a gravidade tira 0,06 da velocidade vertical, a faísca anda, as três velocidades são multiplicadas por 0,98; morre quando a vida acaba (a vida conta para baixo e a faísca morre no tique depois de chegar a zero); no chão morre com chance de uma em duas e as velocidades horizontais caem a 0,7; dentro de um bloco sólido ou de um líquido, morre. O brilho mistura o brilho do lugar com o pleno pela quarta potência de idade / vida; no original a idade nunca avança (o tique próprio da faísca não a conta), e o brilho fica o do lugar.

## Cores

Regra em `ColourRule`. Cada canal tem uma cor para o portal azul e outra para o laranja; o projétil, as faíscas e o portal usam a cor do seu canal e da sua cor:

| Canal | Azul | Laranja |
|---|---|---|
| `def` | `#0582FF` | `#FFB006` |
| `coop_a` | `#53A6D0` | `#3E03D1` |
| `coop_b` | `#F9D660` | `#801614` |
| `self` | derivada do nome | derivada do nome |

- **Canal `self`.** A primeira cor sai do código de dispersão (o `hashCode` do Java) do nome do jogador: os seis primeiros dígitos hexadecimais dele (completados com zeros à direita quando são menos de seis) são subtraídos do branco. A segunda cor inverte cada byte da primeira, escreve os três em hexadecimal um depois do outro sem zero à esquerda e lê o texto de volta como um número; um byte abaixo de `0x10` vira um só dígito, e a cor encolhe (o nome `P0` dá `#61FFFF` e `#009E00`). Exemplos: `Steve` → `#B381C4` / `#4C7E3B`; `Bob` (código de cinco dígitos) → `#EFA6AF` / `#105950`. No original o nome era o da sessão de quem joga; aqui é o do dono da arma.
- **Tom de desenho.** O original desenha cada cor com cada componente pela metade, vezes um ganho, truncado a inteiro e limitado a 255: ganho 1,7 para o portal e as faíscas, 1,8 para o projétil e os indicadores da mira. Com esses ganhos o limite nunca é alcançado.

## Sons

Os arquivos originais, em `assets/good-old-times/sounds/portalgun/`, com legendas nas duas línguas:

| Evento | Quando toca | Volume |
|---|---|---|
| `portalgun.fire_blue` | a cada disparo azul | 0,3 |
| `portalgun.fire_orange` | a cada disparo laranja | 0,3 |
| `portalgun.open_blue` | um portal azul abre | 0,3 |
| `portalgun.open_orange` | um portal laranja abre | 0,3 |
| `portalgun.invalid_surface` | o portal não pode abrir onde o projétil bateu | 0,4 |
| `portalgun.close` | um portal fecha | 0,15 |
| `portalgun.enter` | uma criatura entra num portal | 0,1 |
| `portalgun.exit` | ela sai pelo outro | 0,1 |
| `portalgun.equip` | a arma é selecionada | 0,3 |
| `portalgun.reset` | a tecla de reinício | 0,3 |

## Zoom

Regra em `ZoomRule` (estado do cliente); o cliente a liga em `PortalGunZoom`.

- A tecla do zoom (padrão Z) liga e desliga, só com a arma na mão principal e nenhuma tela aberta; um aperto sem a arma ou com tela aberta é descartado. Ligado, a ampliação sobe de 1,0 a 5,0 em passos de 0,4 por tique (dez tiques do começo ao fim); desligado, desce de volta a 1,0 no mesmo ritmo. Cada aperto liga um relógio de 11 tiques.
- Entre um tique e outro, enquanto o relógio corre ou o zoom está ligado, cada quadro põe a ampliação de volta no último passo inteiro e a move 0,4 vezes a fração do tique para o seu lado: na subida ela anda do passo anterior ao atual, na descida também. Na descida, um quadro abaixo de 1,4 já mostra 1,0. O quadro grava o valor que mostrou, como no original.
- A ampliação vira campo de visão: o original escalava a projeção pela ampliação, o que dá o ângulo `2 atan(tan(fov / 2) / ampliação)`; com 70° e ampliação 5, cerca de 15,9°. Com 1,0 o campo de visão do jogo fica intacto.
- Se a arma sai da mão com o zoom ligado, ele se desliga e começa a descida forçada (o relógio volta a 11); a descida forçada termina quando o relógio zera ou quando o quadro chega a 1,0. Com uma tela aberta nada disso é lido.
- Volta a 1,0, desligado, ao trocar de mundo ou de dimensão.

## Mira

- Com a arma na mão, dois indicadores ao lado da mira: o da esquerda para o portal azul, o da direita para o laranja. Cada um aparece vazio ou cheio; cheio quando o portal daquela cor do canal da arma está aberto.
- Arma única: os dois indicadores mostram o estado do portal da sua cor (os dois cheios ou os dois vazios).
- Cores: arma comum do canal `def`, `#65B7FF` à esquerda e `#F9BB54` à direita; arma única azul, `#65B7FF` nos dois; única laranja, `#F9BB54` nos dois; nos outros canais, as cores do canal (§ Cores). Desenhados com o ganho 1,8, opacos onde há desenho (o original pedia opacidade 0,8, mas a cor por vértice que vinha depois a substituía), num quadro de 102 pixels da tela escalada centrado na mira.

## Desvios

- **Um item com três componentes** (canal, cor única, última cor) no lugar de dois ids (arma azul e arma laranja) com cinco valores de dano cada. No original, os dois ids só guardavam a última cor disparada.
- **Teclas.** Disparar azul e disparar laranja leem as teclas de ataque e usar do jogo (os padrões do original eram esses botões do mouse) e não podem ser trocados separados das ações do jogo; reiniciar é uma tecla própria, padrão R.
- **Zoom numa tecla própria**, padrão Z, no lugar do botão do meio do mouse (decisão do dono, 2026-12-14): o botão do meio continua escolhendo bloco como no jogo, o que hoje também troca o espaço da barra no modo sobrevivência e tiraria a arma da mão.
- **Multijogador**, que o original não tinha: `def`, `coop_a` e `coop_b` são um par por dimensão, comum a todos os jogadores; `self` é um par por jogador, com as cores derivadas do nome dele. Em um jogador é igual ao original.
- **Configuração do modpack como comportamento fixo**, sem tela de opções: tiro através de vidro desligado (`canShootPortalsThroughGlass = 0`), lista de blocos de portal desligada (`portalWhitelist = 0`), fusão automática de armas ligada (`autoMergeGuns = 1`), som de equipar ligado (`equipPortalGunSound = 1`), arma em baús de masmorra desligada (`dungeonLoot = 0`) e cores próprias da arma `self` desligadas (`customBaconGunColour = 0`).
- As regras rodam no servidor; no original tudo rodava no cliente do único jogador.
- O movimento do objeto agarrado roda no tique do servidor com fator 0,5; o original usava a fração do quadro, que depende da taxa de quadros.
- `self` num criador de portais é o par do jogador que o colocou.
- O ponto de controle guarda o retrato em memória (perde-se ao sair do jogo e ao trocar de dimensão, como no original) e "restaurar dispositivos" fica sempre disponível.
- O tempo do receptor de feixe é salvo; o original não salvava, e um receptor salvo ativo nunca desligava.
- Cubos e rádio são desenhados pelos modelos dos seus itens, e a animação da plataforma de salto é um estado do bloco.
- Os sons são os arquivos originais (decisão do dono, 2026-12-14); os nomes dos eventos e o visual são nossos, e as duas canções de encerramento tocam dos arquivos que a caixa de música já trouxe.
- Ids `test_radio`, `test_checkpoint` e `test_turret`: um substantivo solto poderia colidir com outro mod recriado; os nomes mostrados continuam simples.
- As marcas de queimado da esfera de energia não são desenhadas.

## Dispositivos (execução portalgun-devices)

Onde cada parte está especificada:

- `portal-gun-portais.md`: agarrar, bloco agarrado, portal lunar e criador de portais.
- `portal-gun-dispositivos.md`: pedestal, botas de queda, campo de desintegração, plataforma de salto, indicador de sinal, ponto de controle, cubos, dutos, rádio e discos.
- `portal-gun-energia.md`: esfera de energia e feixe térmico.
- `portal-gun-torretas.md`: as torretas e a bala.

Vocabulário (parte do original, o nosso nome e os ids; blocos `B`, itens `I`, entidades `E`, entidades de bloco `BE`):

| Nosso nome | Id(s) |
|---|---|
| Bloco agarrado | E `grabbed_block` |
| Criador de Portais | I `portal_spawner` |
| Pedestal da Arma de Portais | I e E `portal_gun_pedestal` |
| Bota de Queda, Botas de Queda | I `fall_boot`, I `fall_boots` |
| Emissor de Campo de Desintegração, Campo de Desintegração | B e I `dissolving_field_emitter`, B `dissolving_field` |
| Plataforma de Salto | B, I e BE `launch_plate` |
| Indicador de Sinal | B e I `signal_indicator` |
| Cubo de Peso, Cubo Amigo, Cubo Prisma | I `weight_cube`, `friendly_cube`, `prism_cube`; E `test_cube` (o tipo fica nos dados) |
| Dutos de cubos | I `weight_cube_vent`, `friendly_cube_vent`, `prism_cube_vent`; B e BE `cube_vent` |
| Lançador e Receptor de Esferas, Esfera de Energia | B e I `pellet_launcher`, `pellet_catcher`; BE `pellet_device`; E `energy_pellet` |
| Emissor, Receptor e Sensor de Feixe Térmico | B e I `heat_beam_emitter`, `heat_beam_receiver`, `heat_beam_sensor`; BE `heat_beam_device` |
| Rádio | I e E `test_radio` |
| Ponto de Controle | B, I e BE `test_checkpoint` |
| Torretas de Guarda, Cantora e com Defeito; bala | I `guard_turret`, `singing_turret`, `faulty_turret`; E `test_turret` (o tipo fica nos dados), E `turret_bullet` |
| Discos de música e suas canções | I `music_disc_closing_song`, `music_disc_radio_tune`, `music_disc_second_closing_song`; canções de jukebox `closing_song`, `radio_tune`, `second_closing_song` |

## Opções do pacote (dispositivos)

As opções do modpack são constantes com o nome da opção; o valor do pacote vem primeiro e, entre parênteses, o padrão do código quando difere.

- `GRAB_ENTITY_MODE = 0` (padrão do código 1): nenhuma criatura nem cubo pode ser agarrado; a única entidade agarrável é o bloco agarrado.
- `GRAB_BLOCK_WHITELIST = on` com a lista vazia (padrão desligada): nenhum bloco do mundo pode ser agarrado.
- `GRAB_BLOCK_MODE = 1`: um bloco agarrado volta a ser bloco ao colidir.
- `TURRET_MODE = 2` (padrão 1): a torreta de guarda nunca mira jogadores nem animais de estimação.
- `TURRET_RANGE = 20`: alcance, em blocos, em que a torreta de guarda procura alvo.
- `TURRET_EXPLOSION = 15`: força da explosão de uma torreta em chamas, em inteiros.
- `DIFFERENT_CHANCE = 10`: uma torreta colocada em 11 sai cantora.
- `SERENADE_RANGE = 75`: distância do jogador para as torretas cantarem.
- `TURRET_SEES_THROUGH_PORTALS = on`: a torreta enxerga e atira através de um par de portais.
- `TURRET_SEES_THROUGH_GLASS = 0`: o vidro bloqueia a visão da torreta.
- `TURRET_DROPS = on`: a torreta derrubada solta o seu item.
- `FIZZLER_MODE = 1`: o campo fecha os portais de quem atravessa com uma arma (e os de uma arma jogada no chão), mas não tira itens do inventário.
- `FIZZLER_CUBE_MODE = 0`: o campo não apaga os cubos do inventário.
- `FIZZLER_POWERED = off`: o campo funciona sem redstone.
- `HEP_MODE = 1`: a esfera de energia que acerta um jogador o derruba (vida 1 e dano 20) e o empurra.
- `HEP_CAN_BE_RELEASED = on`: o lançador pode soltar a esfera.
- `TDB_DOES_DAMAGE = 0`: o feixe térmico não fere.
- `APG_GIVE_MODE = 1`: o pedestal entrega a arma ao jogador que o usa, que o golpeia com a mão ou que chega a menos de 1,75 bloco dele.
- `AUTO_KILL_APG = 0`: o pedestal não se desfaz depois de entregar a arma.
- `AFP_CAN_BE_EDITED = on`: a plataforma de salto pode ser ajustada na tela.
- `AFP_LOCKS_KEYS = off`: a plataforma não trava as teclas do jogador.
- `SUCKED_TO_THE_MOON = on`: o portal ligado ao lunar suga também jogadores.
- `PORTALS_USE_GRAB_LIST = off`: a lista de blocos agarráveis não vale para portais.
- A invencibilidade do cubo, da torreta, do rádio, do pedestal e do campo: todas desligadas.

Os ramos que os valores do pacote desligam (o campo destruir itens ou criaturas, o dano do feixe e a trava de teclas da plataforma) não são implementados.

## Adiado

- **Execução 33** (`portalgun-view`): ver o outro lado através do portal. O comportamento está em `portal-gun-visao.md`.
