# Visão através do portal: protótipo e medições

Protótipo de viabilidade da execução `portalgun-view` (raia `proto`, 2026-12-22). Pergunta: dá para desenhar o mundo uma segunda vez por quadro na 26.4, visto do portal ligado, e mostrar a imagem no portal, sem estragar o quadro do jogador? Resposta das medições: sim, com as duas capturas tentadas. Falta o G6, que é o olho do dono no Windows.

## O que foi tentado

O jogo já faz uma segunda renderização do mundo na captura de panorama (`Minecraft.grabPanoramixScreenshot`). O protótipo (`PortalView`) usa a mesma cadeia uma vez por quadro, antes do `GameRenderer.update` do próprio quadro (`PortalViewFrameMixin`): um `Marker` fora do mundo vira a entidade da câmera, 1,5 bloco à frente do centro do portal ligado, e rodam `update`, `extract` e `renderLevel`. Só o portal ligado mais próximo do jogador tem imagem.

- **Captura A:** desenha no alvo principal do jogo, no tamanho da janela, e copia o resultado para uma textura.
- **Captura B:** desenha direto num alvo próprio de 683 x 1355 (a área que o original desenhava). `PortalViewTargetMixin` entrega esse alvo no lugar do principal, e a janela diz ter esse tamanho durante a captura.

## Medições

Teste `PortalViewClientTest` (`runClientGameTest`): mundo plano, dois portais a 12 blocos, lã vermelha na frente do segundo, janela de 854 x 480, alcance de 5 chunks. Backend: OpenGL no llvmpipe (`llvmpipe (LLVM 22.1.2, 256 bits)`, desenho por software), no WSL; o Vulkan não acha dispositivo ali.

| Critério | Captura A | Captura B |
|---|---|---|
| G1 o portal mostra o outro lado, e deixa de mostrar quando o outro fecha | passa (vista 116,27,27; lã olhada direto 125,29,27; fechado 99,98,79) | passa (os mesmos valores) |
| G2 o resto da tela não muda | passa (0 pixels fora da tolerância, barra de itens idêntica) | passa (0 pixels fora da tolerância, barra de itens idêntica) |
| G3 as seções do terreno no quadro do jogador não mudam | passa (8 com e sem a vista) | passa (8 com e sem a vista) |
| G4 2 000 quadros girando; 1 alvo vivo, 0 depois de sair do mundo | passa | passa |
| G5 tempo médio de quadro em 600 quadros, llvmpipe/OpenGL no WSL (só informativo) | 9,6 ms sem a vista, 16,1 ms com ela: 1,68 vez | 10,2 ms sem a vista, 20,1 ms com ela: 1,97 vez |
| G6 como fica no jogo de verdade | a decidir pelo dono no Windows | a decidir pelo dono no Windows |

O que os números não dizem:

- **O G5 não prevê o Windows.** No llvmpipe o custo segue os pixels: a B desenha 925 mil e a A, nesta janela pequena, 410 mil. Numa janela de 1920 x 1080 a A desenharia 2,07 milhões e a B continuaria nos 925 mil. A cena também é quase vazia (8 seções); num mundo cheio a segunda passada custa mais nas duas. A tabela é da rodada do commit `c101dad2`. Em quatro rodadas a razão da B ficou entre 1,95 e 2,14 e a da A entre 1,63 e 1,68 em três; na quarta, com a máquina ocupada, o quadro sem a vista levou 42 ms e a A deu 0,59, um valor sem sentido que mostra o ruído da medida.
- **Portal longe:** no G3 o jogador e a câmera da captura estão na mesma seção de chunk, o caso fácil. O teste repete a medida com o segundo portal a 60 blocos: as mesmas 8 seções, vista correta e razões de 1,67 (A) e 1,89 (B). Um portal além do alcance de renderização não foi medido.

## O que quebrou e como foi consertado

1. **Terreno desenhado do lugar do jogador.** A primeira imagem mostrava céu e chão, sem a lã: a posição da câmera que o terreno usa está num uniforme global que só `GameRenderer.render()` escreve, e a captura chama só `renderLevel()`. `PortalViewTargetMixin` escreve o uniforme no começo de `renderLevel` durante a captura. Por isso o mixin serve também à captura A.
2. **Mapa de luz.** O `extract` da captura gasta o pedido de atualização do mapa de luz, e o quadro do jogador ficaria com o antigo. O mesmo mixin redesenha o mapa na captura. Achado lendo o bytecode, não visto falhar.
3. **Altura da câmera.** A câmera soma a sua própria altura dos olhos, que só acompanha a entidade no tique: o `Marker` tem de ficar mais baixo pela altura dos olhos do jogador.
4. **Imagem de cabeça para baixo e escura.** As linhas de um alvo de renderização vão de baixo para cima, então o V é invertido. O `entityTranslucentEmissive` ainda sombreia pela normal (0,74 numa parede ao longo de x); a imagem usa a normal para cima, que dá luz cheia.
5. **Mão do jogador na vista.** Some quando o estado extraído diz que a câmera é de terceira pessoa; só vale para a captura.
6. **Captura B lendo o alvo em que desenha.** Um portal com imagem dentro da vista derrubava o jogo ("Texture that is a RenderPass attachment cannot be bound as a sampled texture"). Dentro da captura B os portais mostram o plano.
7. **Tela toda preta, antes de qualquer captura.** O `RadioRenderer` montava um `ItemStack` no construtor, a carga de recursos falhava e o cliente não desenhava nada. Consertado no commit `845314a1`.

## Para a produção

- **Manter a captura B**, que é o padrão do protótipo. A imagem sai na proporção do portal (1 por 2), enquanto a da A sai espremida, e o custo não cresce com a janela. O preço é um portal visto dentro de um portal mostrar o plano; para mostrar a imagem do quadro anterior seriam precisos dois alvos por portal.
- **`PortalViewTargetMixin` é obrigatório**, seja qual for a captura (itens 1 e 2 acima). O PLAN.md o previa só para a B.
- **Uma captura por vez, com intervalo.** O protótipo captura em todo quadro e um portal só; o rodízio de 25 ms do plano reduz o custo médio, mas concentra o gasto no quadro da captura.
- **Campo de visão e zoom:** a captura ainda passa pelo `calculateFov` do jogador (corrida, zoom da arma), que assim é chamado duas vezes por quadro.
- **Altura dos olhos:** com o jogador agachando ou levantando, a altura da câmera está no meio do caminho e a vista sobe ou desce alguns centímetros por instantes. Ler o campo da câmera por um acessor resolve.
- **Contorno de entidades** (efeito de brilho) e **efeitos de tela** não foram testados com a captura B: os alvos deles têm o tamanho da janela.
- **O índice de portais** do plano substitui a varredura de 9 x 9 chunks por quadro do protótipo.
- **Teste:** apagar o arquivo de medições no começo e só escrevê-lo no fim. Uma vez o cliente parou no meio da rodada e o Gradle saiu com 0.

## Depois do portão (jar da onda 1)

O dono, no Windows: só o portal azul mostrava o outro lado, e a imagem tomava o bloco inteiro em vez de só a área do portal, como no mod original (que faz isso com poucos quadros por segundo).

O que mudou em relação ao protótipo (só a captura B ficou):

- **Uma imagem por portal.** Todo portal ligado e na tela tem a sua textura. O mundo é desenhado num alvo de rascunho único, de 683 x 1355, e copiado para a textura do portal da vez; um portal visto dentro de outro mostra a última imagem dele.
- **Só o que está na tela.** Uma captura por quadro, para o portal desenhado no último quadro do jogador cuja imagem é a mais velha. Portal fora da tela guarda a imagem e não custa nada. Um índice alimentado pela carga dos blocos substitui a varredura por quadro.
- **Oval e aro.** A imagem aparece só dentro da oval do original, sobre um disco da cor da neblina, com o aro do original por cima na cor do portal. Nos cantos das células aparece a parede.
- **O quadro do jogador fica protegido.** Durante a captura, o grafo de seções visíveis não é refeito (`isFrustumCaptured`) e a grade de seções continua centrada no jogador (`PortalViewSectionGridMixin`).
- **Limite conhecido.** A imagem só tem o terreno que a visibilidade do jogador alcança: a saída fechada num bunker de pedra mostra só o céu. A saída fora da grade do jogador deixa o portal com o plano animado, como se não estivesse carregada.
- **Falha não derruba o jogo.** Uma exceção na captura vai uma vez para o log e desliga a visão até o jogo ser aberto de novo; os portais voltam ao plano animado. `failedCaptureSwitchesTheViewOff` provoca uma, no fim da extração, e confere a câmera, a opção de câmera e o tamanho da janela logo depois.

G5 de novo, com um par na tela (llvmpipe/OpenGL no WSL, só informativo): 9,2 ms sem a visão e 17,9 ms com ela, 1,95 vez; com a saída a 60 blocos, 9,4 e 17,2 ms, 1,83 vez.

### O terreno do jogador

`mainSectionsSteadyBehindWalls` (jogador parado fora de um bunker de pedra, saída dentro dele) conta as seções desenhadas em 200 quadros; `terrainSteadyWhileMoving` compara 24 direções e 25 passos com a visão desligada e ligada, na contagem de cada quadro e nos pixels.

| Código | Parado, olhando a 180° | Parado, a 155° | Girando e andando |
|---|---|---|---|
| Sem a visão | 8 | 7 | referência |
| Completo | 8 | 7 | nenhuma posição difere, pixels iguais |
| Sem `isFrustumCaptured` | 7 | 5 a 6 | não medido |
| Sem o mixin da grade | 7 | 6 | 32 de 49 posições diferem, até 1,1% dos pixels |

O dono viu o terreno piscar durante os testes. As duas últimas rodadas antes do aviso eram as sem proteção, em que faltava terreno de fato: é a causa provável do que ele viu, não provada. A revisão achou depois outro defeito, este no código que parecia completo: a ordem da água e do vidro, abaixo. Os testes rodam com desenho por software, num mundo plano: falta confirmar no Windows.

### Água e vidro

O jogo desenha água, vidro e gelo do mais longe para o mais perto e guarda um só lugar de câmera para essa ordem. A captura trocava esse lugar a cada quadro, e o jogador via a ordem feita para a outra câmera. `PortalViewSortMixin` faz a captura não mexer nela.

`translucentSteadyWithTheView` põe vidro preto, vidro branco e água perto do jogador, com a saída em outra seção, do lado oposto:

| Código | Parado: quadros com a ordem da outra câmera | Andando | Pixels que mudam |
|---|---|---|---|
| Completo | 0 de 201 | 0 de 510 | até 0,01% |
| Sem `PortalViewSortMixin` | 100 de 200 | 236 de 488 | 22% parado, 27% andando |

O preço, aceito: dentro da imagem do portal, água e vidro ficam na ordem do jogador, que pode estar errada para quem olha da saída.

### Como ler a linha do log

A cada 10 segundos em que houve captura, `logs/latest.log` do perfil recebe uma linha:

`Portal view: 2 portals, 2 on screen, 40.3 captures/s, 0.0 skipped/s, capture 7.7 ms (max 10.8), frame 17.9 ms with the view and 9.2 ms without, image 683x1355, 5 sections`

| Campo | O que diz |
|---|---|
| `portals` | portais abertos e carregados no cliente |
| `on screen` | quantos deles o último quadro desenhou |
| `captures/s` | imagens desenhadas por segundo, somando todos os portais |
| `skipped/s` | vezes por segundo em que havia portal na vez e nada foi desenhado, para poupar tempo; nesta onda é sempre 0 |
| `capture … (max …)` | tempo médio e maior tempo de uma captura, medidos na CPU |
| `frame … with the view and … without` | tempo médio dos quadros com captura e dos sem; `n/a` quando não houve nenhum do tipo |
| `image` | tamanho da imagem, em pixels |
| `sections` | seções de terreno desenhadas na última captura |

### O fim da linha, e o que não é mais redesenhado (raia `cost`)

A linha ganhou um fim, que diz se o quadro estava preso a um limite:

`… image 683x1355, 5 sections, limit 120 fps, vsync off`

| Campo | O que diz |
|---|---|
| `limit <n> fps` ou `no limit` | o limite de quadros por segundo que valia no último quadro dos 10 segundos. O jogo também o baixa sozinho: 10 com a janela minimizada, 30 depois de um minuto sem mexer em nada |
| `vsync on` ou `off` | se o quadro espera o monitor |

- **Para comparar os tempos de quadro com e sem a visão, a linha tem de terminar em `no limit, vsync off`.** Com um limite ou com o vsync, os dois tempos são o do limite e não dizem o custo.
- O tempo de `capture` é só o do processador. O da placa de vídeo não está nele: aparece na diferença entre os dois tempos de `frame`, sem limite.
- `skipped/s` agora conta de verdade: as capturas podem tomar no máximo metade do tempo, e a que passaria disso espera. É uma guarda para mundo pesado. No desenho por software dos testes, em que a captura custa quase um quadro, ela adia de 1 a 11 por segundo; na máquina do dono, em que a captura levou cerca de 1,4 ms, espera-se 0 (a verificar na próxima linha).
- `on screen` passou a contar só o portal que o jogador pode ver.

Um portal **atrás do jogador** ou **visto por trás** (do outro lado da parede) não é mais redesenhado. O jogo prepara os blocos por seção de 16 blocos, e por isso um portal às costas, na seção do jogador, contava como visto e custava uma captura por quadro.

Na borda da grade de seções, o portal guarda a última imagem por 20 quadros depois que a saída fica de fora, e só então volta ao plano. Quem anda sobre essa linha não vê a imagem piscar.

### Lugar fechado para o jogador (raia `cost`)

O "limite conhecido" acima acabou: a imagem mostra o terreno e as entidades de um lugar fechado por paredes, como a sala dentro do bunker de pedra.

- **O caminho tomado foi o do segundo grafo**, não a alternativa sem oclusão. O jogo acha as seções visíveis com um grafo que cresce do lugar do jogador; cada saída tem agora o seu, que cresce dela, sobre a mesma grade e as mesmas malhas (`PortalViewSections`). A câmera da saída não anda: o grafo é feito uma vez, fora da thread de desenho, e depois só acompanha as mudanças.
- **As primeiras imagens de um portal novo** podem sair sem parte do terreno por alguns quadros, até as seções da saída ficarem prontas.
- **Entidades** apareciam só em seções já construídas, e por isso faltavam junto com o terreno.
- **O que continua de fora:** o que passa da grade do jogador. A saída fora dela deixa o portal com o plano.
- No máximo 8 grafos vivem ao mesmo tempo. Com mais de 8 portais ligados na tela, o grafo é refeito a cada vez, e a imagem volta a ter só o terreno que o jogador alcança.
- **O quadro do jogador não muda.** De passagem saiu um risco da onda 1, achado lendo o bytecode e não visto acontecer: o jogo faz o grafo noutra thread, que lê o lugar da câmera só quando começa; com a captura no quadro seguinte, o grafo do jogador podia crescer do lugar da saída. Cada grafo recebe agora uma cópia desse lugar.
- **Água e vidro na sala fechada:** ficam na ordem do jogador, como no resto da imagem. Se a saída olha para o mesmo lado que o jogador, sai certo. Se olha para o lado oposto, sai errado, e foi visto: numa sala com vidro preto perto da saída e água e vidro branco atrás dele, a imagem mostrou só o preto, e a água e o branco sumiram (cor no centro 33,29,22; o mesmo lugar visto de dentro da sala, 68,60,46). O terreno opaco e as entidades não são afetados.

Medido no bunker (llvmpipe/OpenGL no WSL, só informativo): a captura desenha 7 seções e leva 7,9 ms em média; o quadro, 8,5 ms sem a visão e 17,9 ms com ela, 53,3 capturas e 5,3 adiadas por segundo.

Os testes estão em `PortalViewCostClientTest`. Cada proteção foi tirada de propósito uma vez:

| Código | O que o teste viu |
|---|---|
| Sem o grafo da saída | a sala fechada mostra céu (175,205,255 no lugar da lã, 67,96,13) e a captura desenha 0 entidades, com o item na sala |
| Sem o teste do que está na tela | 96 capturas em 101 quadros, com o jogador de costas para o portal |

## Entregue

Estado no fim da execução `portalgun-view` (raia `cases`, 2026-12-23). O segundo grafo de seções, o oval, a proteção do quadro do jogador e os limites aceitos estão em § Depois do portão.

| | Original (1.2.5) | Protótipo | Entregue |
|---|---|---|---|
| Quem tem imagem | os portais ligados | só o ligado mais próximo | todo portal ligado |
| Quando é refeita | uma a cada 25 ms, em rodízio, de observador a menos de 65 blocos e com o portal a menos de 90° do centro da vista | em todo quadro | no máximo uma por quadro, a mais antiga entre as dos portais na tela |
| O que conta como na tela | o ângulo e a distância | não olhava | dentro do campo de visão e visto do lado aberto |
| Lugar fechado para o jogador | não medido | só céu | aparece |
| Câmera | segue o observador | parada | parada (P-094) |

O tempo é uma guarda, não um ritmo: as capturas podem tomar no máximo metade do tempo (`PortalViewSchedule.SHARE`, 0,5), e a que passaria disso espera.

### Na máquina do dono

Leitura de 2026-12-22, no Windows (NVIDIA, Vulkan), com 2 portais, mundo leve e o jar anterior à raia `cost`:

- captura de 0,7 a 2,1 ms em média, com picos de até 12,8 ms;
- cerca de 118 capturas por segundo, nenhuma adiada;
- quadros de 8,4 a 8,6 ms, com o jogo preso a um limite de quadros.

A captura é barata para o processador dele. Os tempos de quadro dessa leitura **não dizem o custo**, porque eram os do limite. O trabalho da placa de vídeo não foi medido.

### Medições finais

`PortalViewCasesClientTest`, llvmpipe/OpenGL no WSL, um par, uma janela de 10 segundos com a visão desligada e uma com ela ligada. Só informativo: nenhum teste depende destes números, e eles não preveem o Windows.

| Cena, distância do portal | Quadro sem a visão | Quadro com ela | Captura (máx.) | Capturas/s | Adiadas/s | Seções | Entidades |
|---|---|---|---|---|---|---|---|
| Aberta, 3 blocos | 10,6 ms | 20,8 ms | 8,6 ms (10,5) | 48,0 | 0,3 | 7 | 0 |
| Aberta, 30 blocos | 10,2 ms | 20,3 ms | 8,7 ms (30,7) | 48,1 | 2,3 | 7 | 0 |
| Bunker, 3 blocos | 11,0 ms | 20,9 ms | 8,9 ms (11,2) | 46,6 | 2,3 | 7 | 0 |
| Bunker, 30 blocos | 11,5 ms | 21,7 ms | 9,0 ms (12,4) | 46,0 | 0,3 | 7 | 0 |

A distância do portal não muda o custo, porque a imagem tem sempre o mesmo tamanho.

### O item visto de longe

O dono viu itens no chão sumirem da imagem quando estava longe. A medida: alcance de 8 chunks, um item 2 blocos à frente da saída, o jogador cada vez mais longe dela e sempre a 3 blocos do portal de entrada.

| Distância do item ao jogador | O cliente tem o item | Entidades na captura, com e sem o item | Portal |
|---|---|---|---|
| 10 | sim | 1 e 0 | `LIVE` |
| 30 | sim | 1 e 0 | `LIVE` |
| 60 | sim | 1 e 0 | `LIVE` |
| 100 | **não** | 0 e 0 | `LIVE` |

Mais 200 quadros de espera deram os mesmos valores.

- **Até 60 blocos não há falha**: o item está na imagem.
- **A 100 blocos o servidor não manda o item ao cliente** (hipótese 1 da P-094). O jogo só envia um item até 6 chunks, 96 blocos (`clientTrackingRange(6)`, no jar). Nada no desenho do cliente resolve isso.
- **Não explicado por esta medida:** um sumiço a menos de 96 blocos. O dono o viu num jar anterior ao grafo próprio da saída, que pode tê-lo resolvido (a verificar no Windows). Com alcance de renderização menor, a saída também pode ficar fora da grade, e aí o portal inteiro mostra o plano. Outras entidades têm outros alcances de envio e não foram medidas.

### Como ler a linha do log

Os campos estão nas duas tabelas de § Depois do portão. Para decidir algo com eles:

- Comparar os tempos de `frame` só vale com a linha terminando em `no limit, vsync off`. Com `limit` ou `vsync on`, leia só `capture` e `skipped/s`.
- `skipped/s` acima de zero num mundo pesado diz que a guarda está agindo e as imagens atrasam. É o número que reabre uma escolha, e cada saída é uma pergunta ao dono: mudar a parte do tempo (`SHARE`), diminuir a imagem de portais distantes (P-095) ou encurtar o alcance de renderização da captura.
- `capture` baixo com `frame … with the view` bem acima de `without`, sem limite, aponta para a placa de vídeo: também leva ao tamanho da imagem.

### Casos conferidos

`PortalViewCasesClientTest`: quatro pares na tela ao mesmo tempo, um portal dentro da imagem de outro, saída além do alcance, ligação desfeita e refeita, ligação com a lua, sair do mundo e voltar, terceira pessoa, menu de pausa, entidade com brilho diante da saída e janela redimensionada. Nenhum pediu mudança na visão.

### Fica para a P-094

O que esta execução **não** entrega:

- **A imagem não acompanha quem olha.** A câmera fica parada 1,5 bloco à frente da saída e olha reto para fora.
- **O campo de visão é o do jogador**, com o zoom dele, e não o do original.
- **Saídas no chão e no teto desenham tudo**; o original pula entidades, entidades de bloco e partículas.
- **O corpo do próprio jogador não aparece** na imagem.
- **Itens além de 96 blocos não aparecem**, porque o cliente não os tem. Mudar isso é decisão do dono: exige o servidor enviar entidades de perto da saída.

A imagem tem um tamanho só, a qualquer distância: é a P-095. As regras da câmera do original e dos tamanhos estão escritas e testadas em `PortalViewCamera`, mas ainda não são chamadas; dela só `inFront` está em uso.
