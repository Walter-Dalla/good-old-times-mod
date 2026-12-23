# IndustrialCraft 2: explosivos

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.ic2.explosion`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A regra lê o mundo pela interface `ExplosionWorld` e devolve o que destruir, quem ferir e o que derrubar; a ligação com o mundo aplica o resultado.

## Explosão do IC2

O IC2 troca a explosão do jogo pela sua em todo lugar onde explode algo: bomba nuclear (força 35), reator (até 45), laser de mineração, fabricador de matéria e o resto. Tudo acontece num só tique, como no original. Classe `ExplosionRule`.

Entradas: o **centro** (posição com casas decimais), a **força** e a **taxa de queda** (chance de um bloco destruído derrubar os seus itens). Força 0 ou menor: nada acontece.

**Raios.** Seja `passos = teto(π / atan(1 / (força / 0,4)))`. A explosão dispara `2 × passos × passos` raios a partir do centro: para cada `phi_n` de 0 a `2 × passos − 1` e cada `theta_n` de 0 a `passos − 1`, com `phi = 2π / passos × phi_n` e `theta = π / passos × theta_n`, o raio anda na direção `(sen theta × cos phi, cos theta, sen theta × sen phi)`, um bloco de comprimento por passo. Exemplos: força 3 dá 24 passos; 5,5 dá 44; 15 dá 118; 35 dá 275; 45 dá 354.

**Caminhada de um raio.** O raio começa com a força da explosão. A cada passo:

1. Se a posição não está carregada, o raio acaba (decisão nossa: uma explosão nunca carrega um chunk).
2. Lê o bloco na posição **truncada**: x e z pela parte inteira em direção a zero, como o original (em coordenada negativa isso desloca a célula lida em um bloco); y pelo piso, porque a 1.2.5 não tinha y negativo e ali as duas contas davam o mesmo; abaixo de 0, o piso lê a camada certa. O raio para quando o piso de y sai das camadas do mundo.
3. **Absorção**: 0,5 para ar; para os outros, `0,5 + (resistência a explosões + 4) × 0,3`.
4. Absorção acima de 1000 num bloco fora da lista branca: o bloco é pulado (não é destruído) e conta como 0,5. Senão, se a absorção passa da força que o raio ainda tem, o raio acaba ali; e, se não for ar, o bloco é marcado como destruído.
5. Absorção acima de 10: o bloco dispara 5 raios secundários, do mesmo ponto, em direções sorteadas (`phi` em 0..2π, `theta` em 0..π), com força `absorção × 0,4`. Como o primeiro passo de um secundário lê o mesmo bloco, cuja absorção é maior que a força dele, na prática todo secundário acaba no primeiro passo sem destruir nada; o efeito que sobra é consumir sorteios.
6. A força do raio cai pela absorção e a posição avança uma unidade.
7. O raio acaba quando a camada que leria a seguir (a altura truncada) sai da faixa do mundo: abaixo da camada mais baixa ou acima da mais alta. As duas camadas das pontas ainda são lidas e podem ser destruídas.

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

## Explosão pontual

Só a dinamite usa esta explosão, sempre com tamanho 1, taxa de queda 1 (todo bloco destruído derruba os seus itens), fator de dano 0,8 e uma caixa de 1 bloco para cada lado. Classe `PointExplosionRule`.

**Centro.** A posição de bloco da dinamite; um x ou z negativo desce mais um (como o original faz ao criar a explosão; compensa o truncamento das coordenadas negativas).

**Blocos.** Cada bloco da caixa de `alcance` blocos para cada lado do centro, cuja resistência a explosões dividida por 10 não passa do tamanho, é destruído e derruba os seus itens com a taxa de queda. O ar também é percorrido, mas não há nada a remover, e posições não carregadas ficam como estão. Código: `PointExplosionRule.destroyed(mundo, x, y, z, tamanho, alcance)` devolve as posições, na ordem x, y, z da caixa.

**Seres vivos.** O raio de dano é o dobro do tamanho (`PointExplosionRule.entityRadius`). Cada ser a até esse raio do centro, com `d = (1 − distância / raio) × exposição` (exposição = fração da explosão que chega até ele, 0..1, dada pela ligação com o mundo):

- dano = parte inteira de `((d² + d) / 2 × 8 × raio + 1) × fator`;
- empurrão = `d`, na direção do centro até ele.

Com tamanho 1 e fator 0,8: a um quarto do raio, exposto por inteiro, dano 9; na metade do raio com exposição 0,5, dano 2; no centro, 13; na borda, 0. Código: `PointExplosionRule.damage(distância / raio, exposição, tamanho, fator)` (o tamanho é o da explosão, 1; o dobro é aplicado dentro) e `PointExplosionRule.push`.

## Custo

O pior caso é um mundo só de ar: todo raio anda até gastar a força, meio ponto por bloco. Medido pelo `ExplosionCostTest` (regra pura, mundo falso que só conta leituras, uma máquina de desenvolvimento em WSL2, 2026-12-12):

| Força | Passos | Raios primários | Leituras de bloco | Tempo da regra pura |
|---|---|---|---|---|
| 35 (bomba nuclear) | 275 | 151 250 | 10 738 750 (70 blocos atravessados por raio + 1 leitura final que encerra o raio) | 62 ms na primeira, 42 ms na segunda |
| 45 (reator no máximo) | 354 | 250 632 | 22 807 512 (90 + 1 por raio) | 85 ms na primeira, 93 ms na segunda |

O tempo no mundo será maior: cada leitura passa a ser uma consulta de bloco e de resistência no mundo de verdade, e a remoção dos blocos e as quedas vêm depois. Os raios secundários não pesam: acabam no primeiro passo (seção "Explosão do IC2").

## Explosão no mundo

`Ic2Explosives.explode(nível, x, y, z, força, taxa de queda, tipo de dano, quem acendeu)` liga a regra ao mundo; a forma sem os dois últimos usa o dano de explosão do jogo e ninguém como quem acendeu. Tudo num só tique:

- **Leitura.** A resistência é a resistência a explosões do bloco (a maior entre a do bloco e a do fluido dentro dele); o ar é negativo. Só a rocha-mãe está na lista branca. Uma posição de chunk não carregado acaba o raio; a explosão nunca carrega um chunk. As camadas vão da mais baixa à mais alta do nível.
- **Candidatos.** Os seres vivos (menos espectadores) no cubo de lado `2 × força / 0,4` em volta do centro, pela posição dos pés.
- **Ordem**, a do original: fere e empurra os atingidos (o empurrão soma à velocidade); toca o som de explosão do jogo com volume 4 e tom `(1 + (sorteio − sorteio) × 0,2) × 0,7`; mostra a partícula grande de explosão, menos na bomba nuclear; para cada bloco destruído que ainda não é ar, calcula o que ele derruba (se pode cair, se passou no sorteio da taxa e se o bloco aceita cair por explosão), tira o bloco sem derrubar nada e o deixa reagir à explosão (a TNT do jogo e os explosivos do IC2 acendem); por fim solta os itens somados, cada pilha só pode ser apanhada depois de 10 tiques.
- **Dano.** O tipo de dano é o pedido, sem atacante. Um jogador morto por uma bomba nuclear que ele mesmo colocou ganha a conquista `die_from_own_nuke`.
- **Diferenças nossas.** As partículas de fumaça e de explosão que o original soltava em cada bloco que podia cair não são enviadas: numa bomba nuclear seriam milhares de pacotes no mesmo tique.

Quem usa: máquina estourada por sobretensão (força 2,5, taxa 0,75), fabricador de matéria (15, 0,01), modo explosivo do laser de mineração (5, 0,85), TNT industrial (5,5, 0,9) e bomba nuclear (35, 0,05). A explosão atravessa as paredes de barreira dos testes no jogo (absorção acima de 1000 fora da lista branca).

## Explosivos

Blocos quebrados na hora, som de grama, resistência a explosões 0, queimam com lava por perto. Um explosivo aceso vira uma entidade que cai e quica como a TNT do jogo acesa (gravidade 0,04 por tique, arrasto 0,98, no chão a velocidade horizontal × 0,7 e a vertical × −0,5), solta fumaça a cada tique e, quando o pavio chega a 0, some e faz a explosão do IC2 do seu tipo no seu centro. Ao nascer, sobe com 0,2 e anda 0,02 para o lado; como o original convertia o ângulo sorteado duas vezes, esse lado é quase sempre o norte. A entidade guarda o pavio, o bloco que mostra e quem a acendeu.

Acende:

- **Sinal de redstone** ao ser colocado num lugar com sinal, ou quando um vizinho muda e há sinal: pavio inteiro e o som de pavio.
- **Isqueiro** (pederneira e aço) usado no bloco: pavio inteiro, som de pavio, o isqueiro gasta 1 de durabilidade.
- **Explosão** que destrói o bloco: pavio sorteado `sorteio(pavio / 4) + pavio / 8`, sem som. Uma explosão nunca o derruba como item.
- **Quebra à mão** (fora do modo criativo): depende do tipo; os que não acendem caem como item.

### TNT industrial

`industrial_tnt`. Pavio 60 tiques, força 5,5, taxa de queda 0,9, dano de explosão do jogo. Quebrada à mão, acende com o pavio inteiro e o som de pavio, e não cai (como no 1.95b). Aceso por explosão: pavio de 7 a 21 tiques.

### Bomba nuclear

`nuke`. Pavio 300 tiques, força 35 (o valor do pacote), taxa de queda 0,05, tipo de dano próprio `good-old-times:nuke` (sem escala por dificuldade e fora das etiquetas de explosão, como o dano do 1.95b, que não era de explosão; morte: "foi pulverizado por uma bomba nuclear"). Só acende por sinal de redstone, isqueiro ou explosão (pavio de 37 a 111 tiques); quebrada à mão, cai como item. Sem partícula grande ao explodir. O item tem a cor de raro (amarela). Está na aba criativa e tem receita (no pacote a opção que as liga está ligada).

O bloco guarda quem o colocou (entidade de bloco `good-old-times:nuke`, pelo UUID do jogador, salva com o mundo) e passa esse jogador à explosão como quem acendeu; o jogador morto pela própria bomba ganha `die_from_own_nuke`. Diferenças nossas: o original guardava quem colocou só na memória (perdia ao reiniciar) e escrevia no log do servidor quem colocou cada bomba; aqui nada vai ao log. Uma bomba acesa por outra explosão não guarda quem a colocou (o bloco já foi tirado quando ela acende), e uma colocada já sobre sinal de redstone acende antes de saber quem a colocou, como no original.

## Dinamite

### Explosão da dinamite no mundo

`Ic2Explosives.explodePoint(nível, centro, tamanho, taxa de queda, fator de dano)` liga a explosão pontual ao mundo, num só tique. A dinamite a chama sempre com tamanho 1, taxa de queda 1 e fator 0,8.

- **Centro.** A posição da dinamite com cada coordenada truncada em direção a zero (como o original converte a posição da entidade); a regra desce um x ou z negativo (seção "Explosão pontual"). Os seres vivos e o som usam esse centro corrigido, sem o meio bloco.
- **Leitura.** A mesma da explosão do IC2: resistência a explosões do bloco ou do fluido dentro dele; posição não carregada fica como está.
- **Seres.** Toda entidade (menos espectadores) na caixa de `centro ± (2 × tamanho + 1)`, arredondada para baixo, e a até `2 × tamanho` do centro (distância medida dos pés): leva o dano de explosão do jogo (que escala com a dificuldade, como o dano que o 1.95b usava aqui) e o empurrão da regra, somado à velocidade. A exposição é a do jogo (fração dos pontos da caixa da entidade que enxergam o centro). Uma entidade exatamente no centro não é empurrada. Dano 0 não é aplicado.
- **Ordem**, a do original: primeiro fere os seres; depois o som de explosão do jogo (volume 4, tom `(1 + (sorteio − sorteio) × 0,2) × 0,7`); depois, para cada bloco da caixa (do último ao primeiro da lista), uma nuvem e uma fumaça num ponto sorteado do bloco, voando para longe do centro; se o bloco não é ar, ele derruba os seus itens (sorteio da taxa de queda, e só se o bloco aceita cair por explosão), é tirado e reage à explosão. Uma dinamite no chão atingida assim acende com pavio curto; a TNT do jogo e os explosivos do IC2 também acendem.
- **Exemplos.** Terra (0,5), pedra (6) e madeira (3) saem: resistência / 10 ≤ 1. Obsidiana, água e lava ficam.

### Dinamite no chão ou na parede

Blocos `dynamite` e `dynamite_remote` (o segundo é o mesmo com um controle remoto ligado). Nenhum dos dois tem item próprio nem aparece na aba criativa: um bastão vai ao mundo pela dinamite na mão. Sem colisão, quebrados na hora, som de grama, queimam com lava por perto. Desenhados como uma tocha: em pé no chão ou inclinados contra uma das quatro paredes (propriedade `support`: `down`, `north`, `south`, `west`, `east`, o lado do bloco em que se apoia).

- **Apoio.** Só fica onde há um bloco sólido (cheio e opaco, o tipo que conduz redstone) embaixo ou num dos quatro lados. Posto pela dinamite na mão, apoia-se no primeiro sólido na ordem embaixo, oeste, leste, norte, sul. Posto contra uma face (caminho que no 1.95b só o item do bloco, fora do jogo normal, usava), apoia-se no bloco clicado se ele é sólido e não é teto; senão, na mesma ordem.
- **Perde o apoio.** Quando um vizinho muda e não sobra nenhum sólido em volta, acende com pavio 5. Se o bloco em que se apoiava sumiu mas há outro sólido em volta, o bastão some sem deixar nada (como no 1.95b).
- **Acende** (vira a dinamite acesa parada no centro do bloco, seção seguinte):
  - **Sinal de redstone** ao ser posto num lugar com sinal ou quando um vizinho muda e há sinal: pavio 40 e som de pavio. O 1.95b ainda pedia que o vizinho que mudou fosse uma fonte de sinal; o jogo atual não diz qual vizinho mudou, e na prática o sinal só chega por uma mudança dessas.
  - **Quebra à mão**, em qualquer modo de jogo (como no 1.95b): pavio 40 e som de pavio; nada cai.
  - **Explosão** que o destrói: pavio 5, sem som; nunca cai como item.
- **Nunca cai como item**: nem quebrado, nem por explosão (tabela de loot vazia).

### Dinamite na mão e acesa

Itens `dynamite` e `sticky_dynamite` (dinamite adesiva), pilhas de 16, na aba criativa.

- **Dinamite usada num bloco:** põe um bastão (bloco `dynamite`) no espaço ao lado da face clicada, se ele é ar e há onde apoiar; gasta um item (nada no modo criativo). Só onde o jogador pode construir (proteção do ponto de nascimento, modo aventura): diferença nossa, o 1.95b não tinha essas proteções. Sem som, como no 1.95b (o item punha o bloco sem o som de colocar). Usada num bloco, a dinamite comum nunca é lançada, mesmo quando não consegue pôr o bastão.
- **Usada no ar** (a adesiva, também num bloco): lança um bastão aceso com o som de arco (volume 0,5, tom `0,4 / (sorteio × 0,4 + 0,8)`); gasta um item fora do modo criativo. Sai dos olhos de quem lança, 0,1 abaixo e 0,16 para o lado, na direção do olhar com velocidade 1 e um desvio sorteado pequeno (gaussiano × 0,0075 em cada eixo).
- **Dispensador:** lança um bastão aceso do mesmo tipo a 0,6 do centro do dispensador na direção da face, 0,3 abaixo desse ponto, com velocidade `(passo x × v, 0,2, passo z × v)`, `v` sorteado de 0,2 a 0,3, mais um desvio gaussiano × 0,045 em cada eixo; gasta um item. O clique do dispensador (o evento 1000 que o 1.95b tocava) e a fumaça saem do próprio jogo, que os toca depois de todo comportamento que dá certo. Comportamento de dispensador `good-old-times:throw_dynamite`, lista `good-old-times:dynamite` nos dados.

**Bastão aceso** (entidades `good-old-times:dynamite` e `good-old-times:sticky_dynamite`, meio bloco de lado, salvas com o mundo; desenhadas como o item, de frente para a câmera). Pavio 100 quando lançado ou dispensado; 40 ou 5 quando nasce de um bloco (parado no centro do bloco). A cada tique:

1. O pavio cai 1; abaixo de 0, o bastão some e faz a explosão da dinamite (tamanho 1, queda 1, fator 0,8) na sua posição truncada. Enquanto o pavio está abaixo de 100 e é par, solta fumaça.
2. No chão (o último passo bateu num bloco): conta os tiques no chão; com 200, some sem explodir. O adesivo no chão queima mais 3 de pavio, fica parado e, enquanto o bloco em que bateu existir, o tique acaba aqui.
3. Anda em linha reta pela velocidade até o primeiro bloco com colisão (fluidos e blocos sem colisão não param). Se bate, fica 0,05 antes do ponto de batida, guarda o bloco, e a velocidade vira `(x × (0,75 − sorteio), y × −0,3, z × (0,75 − sorteio))`.
4. Na água, o pavio cresce 2000 (a cada tique, de modo que um bastão na água não explode), solta bolhas e o arrasto é 0,75 em vez de 0,98. A velocidade é multiplicada pelo arrasto e perde 0,04 na vertical.

Diferença nossa: o 1.95b salvava só se o bastão estava no chão (o pavio voltava a 100 e o adesivo virava comum ao recarregar o mundo); aqui o pavio, o tempo no chão e o bloco em que bateu são salvos, e o tipo vem da entidade.

### Controle remoto

Item `dynamite_remote_control` (o id evita o do bloco `dynamite_remote`), pilha de 1, na aba criativa. Guarda a sua frequência no componente `good-old-times:remote_frequency` (1 a 9000), ausente até o primeiro uso num bloco.

- **Usado num bloco** (qualquer um): se a frequência não está definida, sorteia de 0 a 9000; um 0 a deixa sem definir, e ela é sorteada de novo no próximo uso (no 1.95b o 0 do dano do item queria dizer "sem frequência"). Nesse uso o bastão entra na lista com a frequência 0, e qualquer controle ainda sem frequência o detona com um uso no ar; o 1.95b fazia o mesmo (sorteio único por uso, sem repetir até sair diferente de 0). Mantido de propósito. Um bastão `dynamite` entra na lista com essa frequência e vira `dynamite_remote` (mesmo apoio; se há sinal de redstone ali, acende, como qualquer bastão posto num lugar com sinal). Um `dynamite_remote` sai da lista e entra de novo com a frequência deste controle. Usado num bloco, o controle nunca detona nada.
- **Usado no ar:** toca o som do controle (`ic2.dynamite_remote`) e cada entrada da lista com a frequência do controle (0 quando ela não está definida) sai da lista; no lugar dela, o que houver é tirado (sem derrubar nada; o 1.95b não confere se ainda é dinamite) e nasce um bastão aceso com pavio 5, como um atingido por explosão.
- **A lista** é por servidor, só na memória: some quando o servidor para, e ao recarregar o mundo os `dynamite_remote` não detonam mais. Num tique aleatório, um `dynamite_remote` cuja posição não está na lista volta a ser `dynamite`. Um `dynamite_remote` aceso por redstone, quebrado à mão, atingido por explosão ou que perde o apoio **continua na lista**, como no 1.95b (o bloco do original nunca tira a sua entrada): um uso posterior do controle nessa frequência tira o que estiver naquela posição e acende ali um bastão de pavio 5. Mantido de propósito.
- **Diferenças nossas.** Cada entrada guarda também a dimensão, e detona na sua dimensão (o 1.95b guardava só x, y, z e tirava o bloco nessas coordenadas da dimensão de quem usava). Uma entrada numa posição não carregada sai da lista sem detonar (o original carregaria o chunk).

## Receitas

| Resultado | Receita |
|---|---|
| 4 `industrial_tnt` | pederneira × 3; TNT × 3; pederneira × 3 (linhas) |
| 4 `industrial_tnt` | a mesma em colunas: pederneira, TNT, pederneira em cada linha |
| `nuke` | pólvora, urânio, pólvora; urânio, pólvora, urânio; pólvora, urânio, pólvora (lingote de urânio do IC2) |
| 8 `dynamite` | barbante em cima, TNT industrial embaixo |
| 8 `sticky_dynamite` | dinamite em volta de uma resina pegajosa |
| `dynamite_remote_control` | cabo de cobre isolado no meio de cima; pó de glowstone, circuito eletrônico, pó de glowstone; TNT × 3 |
| `dynamite_remote_control` | cabo de cobre isolado no meio de cima; lingote de estanho, lápis-lazúli, lingote de estanho; transmissor de frequência no meio de baixo |
