# Equivalent Exchange 2: as duas explosões

O Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP) não usa a explosão do jogo. Ele tem duas próprias, com o mesmo percurso e números diferentes:

- a **nova**, do Nova Catalyst e do Nova Cataclysm;
- a **combustão**, da lente hipercinética e da armadura.

A regra das duas é `com.goodoldtimes.ee2.nova.BlastRule`, sem nenhuma classe do jogo. Ela lê o mundo por `BlastWorld` e devolve o que fazer; quem chama é que muda o mundo.

As linhas citadas são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. `N` é `ExplosionNova.java` e `C` é `Combustion.java`.

## Tamanhos

| Explosão | Tamanho | Dono |
|---|---|---|
| Nova Catalyst | 8 (`EntityNovaPrimed.java:70`) | quem colocou, se estiver no mundo |
| Nova Cataclysm | 16 (`EntityCataclysmPrimed.java:70`) | quem colocou, se estiver no mundo |
| lente hipercinética | 1 + 2 × carga / 3 (`EntityHyperkinesis.java:249`) | nenhum (`:250`) |
| Hyper Catalyst | a mesma conta, com (carga + 1) / 2 no lugar da carga (`ItemHyperCatalyst.java:27`) | nenhum |
| armadura | 4 (`EEBase.java:541`) | o jogador |

O centro é a posição de quem explode. Na armadura é a do jogador, que na 1.2.5 era a dos **olhos**: pés + 1,62 (`EEBase.java:541`).

## O percurso

Saem 1352 raios do centro, um para cada ponto da casca de um cubo de 16 × 16 × 16 (N:46-60, C:42-55). Cada raio começa com uma força sorteada e anda em passos, até a força acabar.

| | Nova | Combustão |
|---|---|---|
| Força inicial | tamanho × (0,7 + sorteio × 0,8) (N:60) | tamanho × (0,7 + sorteio × 0,6) (C:56) |
| Passo, em blocos | 0,6 (N:65) | 0,3 (C:61) |
| Perda a cada passo | 0,75 × passo | 0,75 × passo |
| Perda num bloco, a cada passo | (resistência + 0,3) × passo (N:70-80) | resistência × passo, só acima de 12 (C:66-67) |
| O bloco cai se | sobrou força, **ou** a resistência é menor que 30 (N:83) | sobrou força (C:70) |

- A resistência está na escala do jogo de hoje: pedra 6, obsidiana 1200.
- A nova derruba até o bloco em que o raio morre, se ele for fraco. Em rocha fechada ela abre pouco; a combustão atravessa pedra como se fosse ar.
- As posições de ar por onde os raios passam também são devolvidas, para a fumaça.
- Fora do que está carregado, o raio segue como no ar e nada é destruído. O original carregava o pedaço do mundo.

Blocos destruídos numa massa sem fim, com o centro no meio de um bloco e todo sorteio em 0,5 (números do original):

| | Pedra | Obsidiana |
|---|---|---|
| Nova Catalyst | 27 | 0 |
| Nova Cataclysm | 117 | 0 |
| armadura | 823 | 0 |
| lente, carga 0 / 3 / 6 | 27 / 413 / 1551 | |

**Resistência declarada e resistência no lugar.** A nova desconta do raio a resistência do bloco no estado em que está (`ISpecialResistance`, do Forge), mas compara com 30 a que o bloco declarou. A combustão só olha a declarada. O original nunca declarou a dos blocos de matéria escura e vermelha, só a do lugar (`BlockEEStone.java:58-80`, `:207-209`). Por isso:

- uma nova leva o primeiro bloco de matéria que cada raio encontra, e o raio para nele;
- uma combustão leva todos, como se não estivessem lá.

`BlastRule.UNDECLARED` nomeia os dois. Quem implementa `BlastWorld` responde 0 em `resistance` para eles e a resistência do bloco em `resistanceInPlace`.

## Entidades

São alcançadas todas as entidades até tamanho × 1,7 (nova, N:96) ou × 2 (combustão, C:83), menos o dono. Com *f* = (1 − distância / alcance) × exposição, cada uma recebe um empurrão de *f* blocos por tick na direção do centro para ela (N:106-122, C:93-112).

A combustão também fere, antes de empurrar: a parte inteira de (*f*² + *f*) / 2 × 8 × alcance + 1 (C:106), do tipo `good-old-times:combustion`. Mesmo sem exposição, o dano é 1. **A nova não fere ninguém.** A lente não tem dono, e a explosão dela alcança também quem a lançou.

A posição de um jogador, no original, era a dos olhos: pés + 1,62. A exposição é a parte da caixa da entidade que enxerga o centro, a mesma conta da explosão do jogo.

## O que os blocos soltam

- Os blocos são desfeitos um a um, do último para o primeiro na ordem da tabela de posições do original (N:163, C:151). `BlastRule.destroyed` já devolve nessa ordem.
- Cada um solta tudo o que soltaria ao ser quebrado (N:198). As pilhas iguais se juntam até encher, em no máximo 64 pilhas (N:195-216, C:182-205): `BlastRule.loot`.
- Tudo vai numa bola de saque só, no canto do bloco onde estão os olhos do dono, ou no centro da explosão quando não há dono (N:224-237, C:211-224; `EEBase.java:458-468`): `BlastRule.ballAt`. Vale para as duas explosões.
- Na nova, o bloco é avisado de que explodiu e só depois é retirado (N:219-220). Na combustão, é retirado antes (C:206-207).

## No mundo

`BlastBinding.explode` é o único código que aplica a regra. A ordem é a do original:

1. os raios (N:46-94);
2. as entidades (N:96-124), com os blocos ainda no lugar: eles ainda protegem quem está atrás, e o que os blocos soltam não é ferido nem empurrado;
3. o som e a partícula do centro (N:149-158);
4. os blocos, um a um, cada um com a sua fumaça antes (N:163-222);
5. a bola de saque (N:224-237).

- O bloco sai pela remoção normal do jogo. O conteúdo de um baú cai uma vez, no lugar dele, fora da bola. A caixa de shulker leva o seu dentro do item.
- A TNT e os explosivos do IndustrialCraft 2 não soltam nada: acendem, como na explosão do jogo (`TntBlock.java:43-53`, na 1.2.5).
- Um bloco `BlastBinding.Ignitable`, como as novas, não solta nada e é avisado **antes** de sair, com a entidade de bloco ainda lá. É dela que sai o nome do dono (`TileNovaCatalyst.java:239-250`).
- Ninguém leva a culpa pelo dano, nem o dono (C:106).
- O dano é uma explosão para as proteções (`#minecraft:is_explosion`) e não muda com a dificuldade: na 1.2.5 só mudava o de monstros e flechas (`PlayerEntity.java:624-640`). O dano de explosão do jogo de hoje muda, por isso o tipo é próprio.
- A posição de itens, bolas de saque, orbes, TNT acesa, novas acesas, blocos caindo, cristais, barcos e carrinhos é o meio da caixa; a de um jogador, os olhos; a do resto, os pés.

## Os blocos

`T` é `TileNovaCatalyst.java`; `TileNovaCataclysm.java` tem as mesmas regras. `B` é `BlockEEStone.java`.

- Dureza e resistência 0 (B:80-83, B:207-209), luz 4 (T:196-199). Topo e fundo iguais nos dois; o lado é outro (T:182-189).
- Quebrado sem acender, cai um, com qualquer ferramenta e **também no criativo** (B:195-205).
- Guarda o nome de quem colocou (T:159-162, chave `player`). As outras chaves do original não têm uso aqui: `direction` não muda as faces, e `fuseLit` só vale no instante em que o bloco some.
- Receitas: TNT + combustível de mobius → 2 catalisadores; catalisador + combustível aeternalis → 2 cataclismos (`EEMaps.java:1224-1225`).

Ele acende, e o bloco some, com:

| Causa | Original | Aqui |
|---|---|---|
| fogo em qualquer dos seis lados | olha a cada tick (T:30-44) | o mesmo; vale também o fogo das almas, que na 1.2.5 era fogo comum |
| sinal de redstone ao ser colocado | T:202-207 | `onPlace`. Ainda não há dono, porque ele é anotado depois |
| mudança num vizinho que **é fonte** de redstone, com sinal | T:210-214 | `neighborChanged`. Ao lado de pedra energizada, a mudança de um bloco comum não acende, se nenhum outro lado tem uma fonte de redstone (os dois casos em que difere estão em "Diferenças do original") |
| clique **esquerdo** com pederneira | T:217-223 | `attack`. Não gasta a pederneira. No criativo o bloco quebra sem acender (`CreativeInteractionManager.java:73-76`) |

O clique direito com a pederneira só põe fogo ao lado, e é o fogo que acende (T:226-228). Não há som ao acender.

O pavio é sorteado na hora: sorteio de 0 a metade do inteiro, sem incluir a metade, mais um quarto (T:264). O inteiro é 120 no catalisador (`EntityNovaPrimed.java:11`) e 160 no cataclismo (`EntityCataclysmPrimed.java:11`): de 30 a 89 e de 40 a 119 ticks. Pego por uma explosão, o pavio é 0 (T:247).

## A nova acesa

`E` é `EntityNovaPrimed.java`; a do cataclismo é igual. Aqui há um tipo só, `nova_primed`.

- Caixa de 0,98, com o meio no meio do bloco (E:13-18, T:259). A posição do original era a do meio da caixa, e é de lá que ela explode (E:69-72) e é medida por outra explosão.
- Com dono no mundo ao acender, ela salta 0,2 para cima e deriva 0,02 (E:20-32). O ângulo é convertido de graus quando já está em radianos, e por isso a deriva é quase sempre para o norte. **Sem dono, não salta** (E:34-37).
- A cada tick: cai 0,04, anda, perde 2% da velocidade; no chão, perde mais 30% de lado e quica com metade da queda (E:46-59). Solta fumaça meio bloco acima do meio (E:65).
- Explode no tick em que encontra o pavio em 0: com pavio *n*, no tick *n* + 1 (E:61-63).
- Nada a fere. O jogador a mira, como na TNT (E:42-44).

## Desenho da nova acesa

`RenderNovaPrimed.java` e `RenderCataclysmPrimed.java` só diferem no bloco que desenham (registrados em `mod_EE.java:622-623`).

| O que o original desenha | Aqui |
|---|---|
| o bloco da nova, em volta do meio da entidade, sombra de 0,5 | igual |
| com menos de 10 ticks de pavio, cresce até 30%, pela quarta potência do que passou | igual (`TntRenderer.getSwellAmount`, mais 1) |
| pisca de 5 em 5 ticks, com um cubo branco por cima; o branco vai de 0, com 100 ticks de pavio, a 80%, no fim | igual, com a camada branca do jogo, que para em 75% e tem 16 graus |

Não desenhado: o brilho próprio do cubo branco. O original o desenha sem luz; aqui ele escurece com o lugar, como na TNT de hoje.

## Som e partículas

- Som `nova` ou `kinesis`, volume 4, altura (1 + (sorteio − sorteio) × 0,2) × 0,7, e uma partícula `hugeexplosion` no centro (N:149-158, C:137-146).
- Para cada posição, ar incluído, um ponto sorteado dentro dela. Uma vez em 8, sai uma partícula `explode` a meio caminho entre o ponto e o centro; uma vez em 8, uma `smoke` no ponto (N:168-193). As duas se afastam do centro com velocidade 0,5 / (distância / tamanho + 0,1) × (sorteio × sorteio + 0,3).
- As duas só aparecem a até 16 blocos do jogador, como no original (`WorldRenderer.java:1477-1478`). A do centro aparece de longe.
- Nenhuma das duas põe fogo: ninguém liga essa opção (`isFlaming`).

## Diferenças do original

| Original | Aqui |
|---|---|
| o que passava das 64 pilhas se perdia | cai no chão, no centro da explosão (decisão do dono) |
| uma entidade exatamente no centro ficava com velocidade inválida (divisão por zero) | não é empurrada; o dano é o mesmo |
| um bloco de nova pego por uma combustão sumia, sem acender e sem cair, porque era retirado antes do aviso (C:206-207, `BlockEEStone.java:93-106`) | acende, como numa nova |
| uma explosão que não solta nada deixava uma bola de saque vazia | não deixa bola |
| uma nova pega pela explosão do jogo sumia, sem acender e sem cair, porque era retirada antes do aviso (`Explosion.java:153-157`) | acende com pavio 0, como numa nova |
| a nova acesa guardava só o pavio (E:82-88) e esquecia o dono; a do cataclismo não era registrada (`mod_EE.java:93`) e não era guardada | as duas guardam nível, pavio e dono |
| uma nova com sinal e ainda apagada só acendia quando o bloco **novo** ao lado era fonte de redstone (T:210-214) | o jogo de hoje avisa com o bloco antigo e não diz qual lado mudou. Por isso ela acende também em dois casos raros: muda um bloco comum e há uma fonte em outro lado, mesmo desligada; ou uma fonte ao lado é retirada e o sinal continua por outro caminho |
