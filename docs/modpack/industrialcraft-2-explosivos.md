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

## O que cai e quem se machuca

**Pode cair.** Cada bloco destruído leva uma marca "pode cair". O primeiro raio que o destrói decide: pode cair se a força desse raio naquele passo era 8 ou menos. Um raio posterior com força acima de 8 apaga a marca de um bloco que podia cair; o contrário nunca acontece (um bloco que não podia cair nunca volta a poder).

**Queda.** Depois dos raios, cada bloco destruído que pode cair sorteia a taxa de queda (um número de 0 a 1 menor ou igual à taxa: cai). Os itens que caem são somados por **par de colunas** (`x / 2`, `z / 2`, divisão inteira do Java, que arredonda para zero) e por item, guardando a maior altura de onde vieram. Cada soma sai em pilhas de no máximo 64, cada pilha num ponto sorteado do par de colunas (`(x2 + sorteio) × 2`, `(z2 + sorteio) × 2`), meio bloco acima da maior altura. Assim 130 itens iguais num par de colunas saem como 64 + 64 + 2. Código: `ExplosionRule.dropsItems` e `ExplosionRule.mergeDrops`.

**Seres vivos.** Candidatos: os seres vivos dentro do cubo de lado `2 × força / 0,4` em volta do centro, escolhidos pela ligação com o mundo e passados à regra (posição de cada um). Só ferem os raios com `phi_n` e `theta_n` ambos múltiplos de 8. A cada passo de um desses raios (depois da leitura do bloco, se o raio não acabou ali), todo candidato ainda não atingido que está a até 5 blocos do ponto do passo (distância ao quadrado até 25) é atingido uma vez só e sai da lista:

- fator = `força do raio no passo / 2 / (distância ao centro ^ 0,8 + 1)`;
- dano = parte inteira de `(fator × 3)²`;
- empurrão = direção do centro até ele × fator. Um candidato exatamente no centro leva o dano e nenhum empurrão (no original a direção ali é uma divisão por zero).

Exemplo: força 35 a 10 blocos do centro dá fator 2,394 e dano 51. O número de "dano a entidades" que o 1.95b passa à explosão nunca é lido por ela e não existe aqui.

Código: `ExplosionRule.explode(mundo, sorteio, x, y, z, força, candidatos)` devolve `hits()`: um `Hit(índice do candidato, dano, empurrão x, y, z)` por candidato atingido, na ordem dos acertos; a forma sem candidatos não fere ninguém. `ExplosionRule.damage` e `ExplosionRule.knockback` dão os dois números.
