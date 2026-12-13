# IndustrialCraft 2: espuma de construção

Especificação da espuma de construção do IndustrialCraft 2 1.95b, lida no código decompilado do modpack (`.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`, arquivos `BlockFoam`, `BlockWall`, `ItemSprayer`, `ItemArmorCFPack`, `ItemArmorUtility` e `mod_IC2`) e escrita aqui com palavras próprias. O código do mod é escrito a partir deste texto.

Registro: `Ic2Foam`; dados: `Ic2FoamData`; texturas: `tools/textures/ic2_foam.py`; testes: `FoamRuleTest` (regra pura), `Ic2FoamDataTest` (arquivos gerados) e `Ic2FoamGameTests` (no mundo).

## Regra do jato

Regra pura: `FoamRule`.

### Direções

As seis direções têm o número das faces do jogo: 0 para baixo, 1 para cima, 2 norte (z − 1), 3 sul (z + 1), 4 oeste (x − 1), 5 leste (x + 1). Antes de cada jato o pulverizador calcula, pelo olhar do jogador, para quais delas a espuma pode se espalhar. Começam todas abertas.

- **Lados.** Se a inclinação (pitch) está entre −65 e 65, inclusive, o giro (yaw) fecha o lado em que o jogador está, para a espuma não vir na direção dele. O giro usado é o resto da divisão por 360 (`yaw % 360`). As faixas, todas inclusivas:
  - de 300 a 360 ou de 0 a 60 (olhando para o sul): fecha o norte (2);
  - de 30 a 150 (olhando para o oeste): fecha o leste (5);
  - de 120 a 240 (olhando para o norte): fecha o sul (3);
  - de 210 a 330 (olhando para o leste): fecha o oeste (4).

  As faixas se sobrepõem nas diagonais: em 45, por exemplo, fecham norte e leste.
- **Para cima e para baixo.** Inclinação 40 ou mais (olhando para baixo) fecha para cima (1); −40 ou menos (olhando para cima) fecha para baixo (0). Isso vale em qualquer inclinação, também fora da faixa dos lados.
- **Giro negativo.** O resto da divisão guarda o sinal: um giro de −90 dá −90, que não cai em nenhuma faixa. Com giro negativo nenhum lado é fechado; só a regra de cima e de baixo vale. O giro do jogador não é limitado a 0..360 (ele cresce ou diminui conforme o jogador vira), então isso acontece no jogo, como acontecia na 1.2.5.

### Espalhamento

Um jato ocupa no máximo 13 posições. A partir da posição inicial, em largura:

1. Uma fila começa com a posição inicial; cada posição entra na fila uma vez só.
2. Para cada posição da fila, em ordem, enquanto o jato não tiver ocupado 13: se a espuma cabe ali, a posição é ocupada e os seis vizinhos dela entram no fim da fila numa ordem embaralhada; se não cabe, ela é pulada e não espalha nada.
3. O embaralhamento parte da ordem 0 a 5 e faz 16 trocas: em cada uma sorteia duas casas de 0 a 5 (podem ser a mesma) e troca o que está nelas. O sorteio é feito a cada posição ocupada, mesmo que vizinhos sejam descartados depois.
4. Só entram na fila os vizinhos das direções abertas, a não ser no jato sobre andaimes, que ignora as direções.
5. O jato acaba ao ocupar 13 posições ou quando a fila acaba.

Se a posição inicial não serve, o jato não ocupa nada e falha. O que "cabe" é decidido por quem chama: no jato comum, um lugar onde a espuma pode ser posta (ver o bloco de espuma); no jato sobre andaimes, um andaime de madeira. O mundo é lido antes de qualquer troca: as posições só viram espuma depois de escolhidas todas.

### Exemplo

Um vão de 3 × 3 × 3 cercado de pedra, células de (0, 0, 0) a (2, 2, 2). O jogador está ao sul dele, olhando para o norte na horizontal (giro 180, inclinação 0): o sul (3) fica fechado e as outras cinco direções abertas. O jato começa na célula (1, 1, 2), o centro da face voltada para o jogador.

Com a semente 42 do gerador `java.util.Random`, o jato ocupa, nesta ordem: (1, 1, 2), (0, 1, 2), (1, 2, 2), (1, 1, 1), (1, 0, 2), (2, 1, 2), (0, 1, 1), (0, 0, 2), (0, 2, 2), (1, 2, 1), (2, 2, 2), (2, 1, 1) e (1, 0, 1). São 13 das 27 células: toda a face voltada para o jogador (9) e quatro da camada do meio. Nenhuma célula da camada do fundo (z = 0) é alcançada, porque a fila em largura gasta as 13 antes de chegar lá. A primeira troca de ordem com essa semente dá 4, 1, 2, 0, 5, 3: a primeira célula põe na fila oeste, cima, norte, baixo e leste (o sul está fechado).

Numa fileira de 20 andaimes ao longo de x, o jato sobre andaimes que começa na ponta ocupa os 13 primeiros, mesmo que o jogador esteja olhando de modo a fechar essa direção.
