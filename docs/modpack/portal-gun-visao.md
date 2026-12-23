# Portal Gun: visão através do portal

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/`, e o código do jogo 1.2.5 que ele chama, em `.reference/ftb-retro/decompiled-named/minecraft-1.2.5-forge/`. Descrição com as nossas palavras; nada do código original foi copiado. Visão geral da arma em `portal-gun.md`; protótipo e medições em `docs/design/portal-gun-visao.md`.

Este documento descreve o **original**; o que o nosso mod ainda não faz está em § Diferenças.

Código, em `com.goodoldtimes.client.portalgun`, sem classes do jogo:

- **Em uso:** `PortalViewSchedule` (de quem é a vez de ser refeito), `PortalViewGeometry` (disco, oval e a parte da imagem mostrada) e, de `PortalViewCamera`, só `inFront` (de que lado do portal está o olho).
- **Escritas e testadas, à espera da P-094 e da P-095:** o resto de `PortalViewCamera`, isto é, de onde e com que abertura a imagem é tirada e o seu tamanho conforme a distância. Nada as chama ainda.

Siglas das fontes: **R** = `Portal_TileEntityPortalRenderer.java`, **P** = `Portal_TileEntityPortal.java`, **M** = `mod_PortalGun.java`, **G** = `GameRenderer.java`, **W** = `WorldRenderer.java`, **E** = `Entity.java`; o número é a linha. O pacote liga a visão com `seeThroughPortals = 1` e `seeThroughPortalsDelay = 25` (`mod_PortalGun.properties:146` e `:174`).

## O que o jogador vê

- Cada portal mostra uma imagem do outro lado, tirada de uma câmera posta no portal ligado. Não é uma janela de verdade: a imagem é colada no plano do portal, e a posição de quem olha só muda a direção da câmera, nunca o lugar dela.
- A imagem aparece só dentro do oval do portal. Nos cantos das duas células vê-se a parede. A borda colorida é desenhada por cima (R 75-83, 124-150).
- Numa saída de parede o corpo do próprio jogador aparece na imagem, se estiver no campo dela: a câmera é um jogador fictício, e o jogo só deixa de desenhar a entidade que é a câmera (R 441; W 346).
- A mão e os indicadores da tela não aparecem (R 513, 524; G 904).

## Quando um portal tem imagem

- O portal está ligado, montado, e a ligação não é com um portal lunar (R 75, 403-408). O portal lunar está em `portal-gun-portais.md` § Portal lunar; aqui é `PortalBlockEntity.moonLink()`.
- Um portal tem uma só imagem para as suas duas células; ela é da célula de baixo, a que guarda a ligação (P 138-146, 1666-1667).
- O portal ligado precisa estar carregado no cliente. Sem isso, o portal mostra o plano animado (decisão do dono, 2026-12-15, para um portal longe).

## A câmera

**Ponto focal.** Cada portal tem um ponto de onde se mede: o meio da célula de cima, no plano do bloco de apoio. Num portal de parede ele fica 1,5 acima do piso da célula de baixo; no chão e no teto, a um bloco do centro da célula de baixo, no eixo longo (R 344-363).

**Direção.** A direção do olho do jogador até o ponto focal do portal de entrada é levada para o referencial desse portal e sai pelo do portal ligado (R 365-381, 445-446). Conta só onde o jogador está, não para onde ele olha. Quem está bem em frente da entrada vê reto para fora da saída; quem anda para um lado vê a câmera girar para o lado oposto, como por um buraco. A posição lida é a do jogador, que na 1.2.5 já fica na altura dos olhos, 1,62 acima dos pés (`PlayerEntity.java:98`; E 194-202). Os quartos de volta do original usam 1,57075, um pouco menos que o exato (R 350-379).

**Onde fica o olho.** O mod dá um ponto ao jogador fictício e o jogo soma a ele a altura dos olhos, 1,62 (E 776-783). O resultado, por tipo de saída:

| Saída | O mod abaixa o ponto focal | O olho fica |
|---|---|---|
| Parede | 1,62 (R 493) | no próprio ponto focal: 1,5 acima do piso da célula de baixo, no plano da parede |
| Chão | 2 (R 455) | 0,38 abaixo do piso, olhando para cima |
| Teto | 1 (R 464) | 0,62 acima do teto, olhando para baixo |

Além disso, o jogo recua toda câmera de primeira pessoa 0,1 bloco para trás do olho (G 341).

**Limites.** O giro horizontal fica a no máximo 35° da direção reta da saída, e o vertical a no máximo 17° (R 484-490). Na parede a direção reta é a da própria parede: 0°, 90°, 180° ou 270° para os tipos 1 a 4 (R 449). No chão e no teto os dois ângulos são medidos a partir da vertical (R 456-458, 465-472).

**Saída no teto.** A inclinação é fixa em −15°, seja onde for que o jogador esteja (R 471); só o giro horizontal o acompanha.

**Rolagem.** No chão e no teto a câmera rola um quarto de volta (−90°) por unidade de tipo acima de 1, para a imagem acompanhar o eixo longo do portal; na parede não rola (R 451-463, 517-518).

## O que a imagem abrange

**Saída de parede.**

- O ângulo vertical da projeção é 138°: 70 + 1,7 × 40 (R 502; G 216-218). A proporção dela é 683:2048 (R 507-508; G 370).
- O mod prepara uma área de 683 × 1355 (R 418), mas o jogo põe a sua própria, de 683 × 2048 (G 759). O portal mostra só a parte de baixo: 0,66 da altura da textura de 2048 e 0,66 da largura de 1024, isto é, 1351,68 × 675,84 pixels (R 28-31, 78-81, 587).
- Por isso a imagem não é centrada. O eixo da câmera, o horizonte de quem olha reto, fica a cerca de três quartos da altura do portal (1024 de 1355, ou 0,756), que é a altura do olho, 1,5 bloco. Abaixo dele a imagem abrange 69°; acima, cerca de 40°; de lado a lado, cerca de 82°.
- Aparecem terreno, água, céu, clima, nuvens, entidades, entidades de bloco e partículas.
- Com o olho da câmera dentro da água, o ângulo é multiplicado por 60/70, como em qualquer vista do jogo (G 227-230).

**Saída no chão ou no teto.**

- O mod usa um modo de depuração do jogo que vira a vista um quarto de volta em torno do eixo x do mundo: +90° no chão, −90° no teto (R 453, 462; G 402-422).
- Esse modo troca o ângulo vertical por 90°, dentro da água também (G 211-213). A proporção e a parte mostrada são as mesmas da parede: 45° abaixo do eixo, cerca de 18° acima e cerca de 37° de lado a lado.
- Ele também pula entidades, entidades de bloco e partículas (G 802-827). Sobram terreno, água, céu, clima e nuvens. Nessa imagem não há jogador nem portal algum.

## O desenho

De trás para a frente, no plano do portal:

1. **Disco da cor da neblina**, opaco, com semieixos de 0,47 × 0,9 bloco, no centro do portal (R 49-72). É o que se vê onde a imagem não chega.
2. **A imagem**, sem tingimento e sem luz do lugar (R 27, 74-83). Ela é recortada numa elipse de 0,9 da área de 683 × 1355 (R 418-438). Vista pela parte de 0,66 da textura, a elipse tem semieixos de 0,455 × 0,902 bloco, com o centro a 0,505 da largura e a 1,002 da altura.
3. **A borda**: os quadros 3 (célula de cima) e 4 (de baixo) da textura dos blocos, na cor do portal multiplicada por 0,85 (0,5 × 1,7) e com opacidade 0,98 (R 85-94, 124-150).

**Portal dentro da imagem.** Numa saída de parede, um portal que aparece na imagem mostra a última imagem que ele próprio tem, sem que outra seja tirada (R 21, 75-83, 410). Dois portais um de frente para o outro formam assim um corredor que se completa a cada volta do rodízio.

## Quando a imagem é refeita

No original:

- No máximo um portal a cada 25 ms: passado mais que isso desde a última vez, o próximo da lista é refeito, em rodízio (M 1010-1031). Um portal que não pode ser refeito passa a vez na hora.
- O portal só é refeito, e só é desenhado, para um observador a menos de 65 blocos que olhe para ele a menos de 90° do centro da vista. Em terceira pessoa vale qualquer ângulo; a até 0,3 bloco também (P 1375-1389; R 26, 406).
- Com o jogo pausado nada é refeito (M 1012).

## Diferenças

- **Rodízio.** No lugar dos 25 ms fixos, no máximo uma imagem por quadro: a mais antiga entre as dos portais que estão na tela, dentro de um orçamento de tempo (as capturas ocupam no máximo metade do tempo). Um portal fora da tela não é refeito. Decisão do dono, 2026-12-22: a visão do original sem a queda de quadros dele.
- **A câmera ainda não é a descrita aqui** (decisão do dono, 2026-12-22: fica para a P-094). A nossa fica parada 1,5 bloco à frente do centro da saída e olha reto para fora, então a imagem não acompanha quem olha. Faltam, por isso:
  - a direção que segue o observador, com os seus limites, e o olho no ponto focal;
  - os campos de visão de 138° e 90° e a parte da imagem fora do centro: usamos o campo de visão do jogador, com o zoom dele, e o eixo fica no meio da imagem;
  - as saídas de chão e de teto: a nossa imagem desenha tudo, também entidades, entidades de bloco e partículas, sem a rolagem nem a inclinação fixa do teto;
  - o corpo do próprio jogador, que não aparece na imagem.
- **Tamanho da imagem.** Fixo, 683 × 1355, a qualquer distância. A imagem menor para um portal distante foi adiada pelo dono em 2026-12-22 (P-095).
- **Sem imagem ainda.** Mostra o plano animado um portal cujo par não está carregado no cliente (decisão do dono, 2026-12-15) ou está fora do alcance de renderização do jogador, e também um que ainda não teve a sua primeira imagem.
- **Opções.** Os valores 0, 2 e 3 de `seeThroughPortals` (desligada, com o nome sobre o jogador, imagem parada) não são oferecidos: a configuração do pacote é comportamento fixo (`portal-gun.md` § Desvios).
- **Recorte.** O oval é geometria com a mesma forma, no lugar de uma máscara gravada na imagem (regra 3 do `CLAUDE.md`: técnica moderna quando não muda o que se vê).
