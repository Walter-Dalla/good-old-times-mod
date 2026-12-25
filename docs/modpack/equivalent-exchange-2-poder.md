# Equivalent Exchange 2: a base dos itens de poder

O que os itens de poder e a armadura do Equivalent Exchange 2 1.4.6.7 têm em comum: as teclas, o combustível, os modos de cada jogador, o turno de cada item na barra rápida e a trouxa de itens caídos. Em palavras próprias; os números trazem o arquivo e a linha do original, em `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/` (`mod_EE.java` na raiz, os demais em `ee/`).

## Teclas

O original olha sete teclas por tick, nesta ordem, só sem tela aberta (`mod_EE.java:195-197,273-342`):

| Tecla | Número | Quando age | Quem responde |
|---|---|---|---|
| Carregar | 1 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Liberar | 3 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Alternar | 2 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Função extra | 0 | uma vez por aperto | o item da mão; sem ele, a armadura |
| Botão de ataque | 4 | uma vez por aperto (`EEBase.java:510-518`) | só o item da mão (`EEBase.java:520-526`) |
| Pulo | 5 | todo tick em que está apertado | só a armadura (`EEBase.java:1160-1168`) |
| Agachar | 6 | todo tick em que está apertado | só a armadura (`EEBase.java:1174-1183`) |

"O item da mão" é qualquer item carregável do mod na mão principal, mesmo um que não faça nada com a tecla: com ele na mão a armadura não recebe nada (`EEBase.java:528-537,553-575,612-634`). A mão vazia ou um item de outra origem deixa a tecla para a armadura (`ArmorKeys`).

Aqui o cliente manda cada aperto (`Ee2Power.KeyPayload`), seja o que for que esteja na mão, e o servidor decide. Pulo e agachar viajam como estado, só quando mudam (`Ee2Power.HeldPayload`), e quem precisa deles a cada tick pergunta a `Ee2Power.isHeld`. O servidor esquece o estado quando o jogador sai. O botão de ataque é a tecla de atacar do jogo; o original lia o botão esquerdo do mouse diretamente, mesmo com o ataque em outra tecla.

Um jogador morto ou espectador não usa as teclas.
