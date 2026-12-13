# IndustrialCraft 2: explosivos

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.ic2.explosion`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A regra lê o mundo pela interface `ExplosionWorld` e devolve o que destruir, quem ferir e o que derrubar; a ligação com o mundo aplica o resultado.

## Explosão do IC2

O IC2 troca a explosão do jogo pela sua em todo lugar onde explode algo: bomba nuclear (força 35), reator (até 45), laser de mineração, fabricador de matéria e o resto. Tudo acontece num só tique, como no original. Classe `ExplosionRule`.

Entradas: o **centro** (posição com casas decimais), a **força** e a **taxa de queda** (chance de um bloco destruído derrubar os seus itens). Força 0 ou menor: nada acontece.

**Raios.** Seja `passos = teto(π / atan(1 / (força / 0,4)))`. A explosão dispara `2 × passos × passos` raios a partir do centro: para cada `phi_n` de 0 a `2 × passos − 1` e cada `theta_n` de 0 a `passos − 1`, com `phi = 2π / passos × phi_n` e `theta = π / passos × theta_n`, o raio anda na direção `(sen theta × cos phi, cos theta, sen theta × sen phi)`, um bloco de comprimento por passo. Exemplos: força 3 dá 24 passos; 5,5 dá 44; 15 dá 118; 35 dá 275; 45 dá 354.

**Caminhada de um raio.** O raio começa com a força da explosão. A cada passo:

1. Se a posição não está carregada, o raio acaba (decisão nossa: uma explosão nunca carrega um chunk).
2. Lê o bloco na posição **truncada** (parte inteira de cada coordenada, em direção a zero, como o original; em coordenada negativa isso desloca a célula lida em um bloco).
3. **Absorção**: 0,5 para ar; para os outros, `0,5 + (resistência a explosões + 4) × 0,3`.
4. Absorção acima de 1000 num bloco fora da lista branca: o bloco é pulado (não é destruído) e conta como 0,5. Senão, se a absorção passa da força que o raio ainda tem, o raio acaba ali; e, se não for ar, o bloco é marcado como destruído.
5. Absorção acima de 10: o bloco dispara 5 raios secundários, do mesmo ponto, em direções sorteadas (`phi` em 0..2π, `theta` em 0..π), com força `absorção × 0,4`. Como o primeiro passo de um secundário lê o mesmo bloco, cuja absorção é maior que a força dele, na prática todo secundário acaba no primeiro passo sem destruir nada; o efeito que sobra é consumir sorteios.
6. A força do raio cai pela absorção e a posição avança uma unidade.
7. O raio acaba quando a altura sai da faixa do mundo (abaixo da camada mais baixa ou acima da mais alta).

Nada é removido enquanto os raios andam: todos leem o mundo intacto, e um bloco atingido por vários raios aparece uma vez só no resultado, na ordem do primeiro raio que o atingiu.

A interface `ExplosionWorld` dá: resistência do bloco numa posição (negativa = ar), se ele está na lista branca, se a posição está carregada, e a camada mais baixa e a mais alta do mundo (ambas inclusivas).
