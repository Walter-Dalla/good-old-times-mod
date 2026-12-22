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
