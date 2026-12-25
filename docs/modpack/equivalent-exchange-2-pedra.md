# Equivalent Exchange 2: pedra filosofal

A Philosopher's Stone do Equivalent Exchange 2 1.4.6.7 (`.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/ItemPhilosopherStone.java`), em palavras próprias. Usada num bloco, troca os blocos de uma área por parentes; usada no ar, congela água e endurece lava. Esses dois usos não gastam EMC nem combustível. Com as teclas do mod, ela também dispara um projétil que transmuta criaturas, este pago em EMC, e abre uma bancada em qualquer lugar.

## Item e receita

`philosophers_stone`, pilha de 1, na aba "Equivalent Exchange 2". Duas receitas de bancada: diamante no centro, com pó de pedra luminosa nos cantos e redstone nas bordas, ou o contrário.

Como ingrediente, ela não se gasta: volta uma pedra **nova**, sem a carga e o modo que tinha, como no original. Ela não tem durabilidade, então conserto, rebolo e bigorna não a consomem.

## Teclas

| Tecla | Efeito |
|---|---|
| Carregar | Sobe um nível, até 4 (onze ticks por nível). Agachado, desce um nível. |
| Alternar | Cubo → linha → painel → cubo; o chat diz o modo novo. |
| Liberar | Dispara o projétil (§ Projétil). |
| Função extra | Abre a bancada portátil (§ Bancada portátil). |

A barra do item mostra a carga e fica vazia sem carga nenhuma.

A mesma tecla de função extra, com uma estrela de Klein na mão, diz no chat quanto EMC ela guarda.

## Uso num bloco

Entre um uso e outro passam 10 ticks, contados na própria pedra; o uso no ar divide a mesma espera. O braço balança e o som de transmutação toca (volume 0,6, tom 1,0) mesmo quando nada muda.

Um clique no topo de uma camada de neve vale para o bloco de baixo.

### Área

`p` é a carga, de 0 a 4. A área parte do bloco clicado e entra pela face.

| Modo | Forma | p = 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|---|
| Cubo | (2p+1)³: `p` para cada lado e `2p` para dentro | 1 | 27 | 125 | 343 | 729 |
| Linha | 9 × (p²+1): coluna de 3 por 3, `p²` para dentro | 9 | 18 | 45 | 90 | 153 |
| Painel | (2p+1)², no plano da face clicada | 1 | 9 | 25 | 49 | 81 |

A linha já cobre 9 blocos sem carga. Os blocos são visitados por x, depois y, depois z, sempre crescendo. A ordem importa: a troca olha o bloco de cima como ele está naquele momento.

A pedra só muda blocos iguais ao clicado. Contam como iguais os que dividiam um id na 1.2.5:

- terra e bloco de grama (estes por regra do próprio original);
- os três arenitos: `sandstone`, `chiseled_sandstone` e `cut_sandstone`;
- as quatro mudas: carvalho, abeto, bétula e selva;
- `short_grass` e `fern`. A samambaia nunca muda, mas um uso começado nela muda a grama em volta.

Cada bloco visitado que está na tabela solta fumaça uma vez em oito, também o vidro que não mudou.

### Trocas

| Bloco | Em pé | Agachado |
|---|---|---|
| terra, bloco de grama | areia; a grama em cima vira arbusto morto | pedregulho |
| areia | bloco de grama com ar em cima, senão terra; com arbusto morto em cima, bloco de grama, e o arbusto vira grama | pedregulho |
| pedra | pedregulho | bloco de grama com ar em cima, senão terra |
| pedregulho | pedra | bloco de grama com ar em cima, senão terra |
| pedregulho, onde a água evapora | netherrack | netherrack |
| vidro | nada | areia |
| netherrack | pedregulho | igual |
| arenito (`sandstone`, `cut_sandstone`, `chiseled_sandstone`) | cascalho | igual |
| cascalho | `sandstone` | igual |
| arbusto morto | grama, e o bloco de baixo vira bloco de grama, seja qual for | igual |
| grama (`short_grass`) | arbusto morto, e o bloco de baixo vira areia, seja qual for | igual |
| muda de carvalho, de abeto ou de selva | muda de abeto, no primeiro estágio | igual |
| muda de bétula | muda de carvalho | igual |
| abóbora (`pumpkin`) ↔ melancia | uma na outra | igual |
| papoula ↔ dente-de-leão | uma na outra | igual |
| cogumelo vermelho ↔ marrom | um no outro | igual |

"Onde a água evapora" é a pergunta do original, e hoje é o atributo de ambiente `WATER_EVAPORATES`: verdadeiro no Nether, falso no mundo normal e no End.

Ficam de fora os blocos posteriores à 1.2.5: terra grossa, podzol, areia e arenito vermelhos, `smooth_sandstone`, granito e semelhantes, vidro tingido, as outras flores e as outras madeiras. `carved_pumpkin` também: a tabela de EMC do projeto liga a abóbora antiga a `pumpkin`.

### Troncos e folhas

Clicar num tronco ou numa folha muda só aquele bloco, com qualquer modo e carga: carvalho → abeto → bétula → carvalho, e selva → carvalho. O tronco mantém o eixo, que não existia na 1.2.5. A folha perde a marca de "posta por um jogador", como no original. Só a folha posta que não tem tronco por perto (distância 7) mantém a marca: na 1.2.5 a folha trocada não caía até um vizinho ser removido, e na 26.4 ela sumiria sozinha. Não há fumaça. Troncos descascados e blocos de madeira (`oak_wood`) não mudam.

## Uso no ar

A pedra olha até 5 blocos à frente. Só uma **fonte** de água ou de lava para o olhar; líquido que escorre não para. A partir do bloco achado, num cubo de raio igual à carga:

- água de qualquer nível, com ar em cima, vira gelo;
- fonte de lava, com ar em cima, vira obsidiana.

Só muda o líquido que foi achado. Não há som; a fumaça sai uma vez em oito.

## Projétil

A tecla liberar balança o braço, toca o som de transmutação (volume 0,6, tom 1,0) e dispara `philosopher_essence` pela mira, dos olhos do jogador, 0,1 abaixo e 0,16 para o lado. Não espera nem começa a pausa de 10 ticks, não gasta a carga e não olha o nível dela. O disparo em si é de graça: só se paga pela criatura que muda.

- Voa reto, sem gravidade, a 1,991 bloco por tick, e some depois de 60 ticks (perto de 120 blocos).
- O que está na frente só é olhado a partir do segundo tick. Os primeiros 4 blocos, mais ou menos, passam em branco: uma criatura colada no jogador não é atingida.
- Em cada tick ele olha os próximos 1,991 blocos. A criatura mais próxima desse trecho ganha do bloco, mesmo que o bloco esteja antes dela: uma criatura logo atrás de uma parede fina é atingida. A nova aparece onde a antiga estava. A caixa de cada criatura conta 0,3 bloco maior para cada lado.
- Um bloco qualquer, também grama ou tocha, ou uma **fonte** de água ou de lava à frente encerra o voo em silêncio.
- Um pedestal à frente é ligado ou desligado como por um clique de quem disparou, com o som e a espera do pedestal (`equivalent-exchange-2-pedestal.md`, Ligar e desligar), e o voo acaba ali (`EntityPhilosopherEssence.java:215-222`). Uma criatura no mesmo trecho ganha dele, como de qualquer bloco.
- Se ele já está na água, de qualquer nível, apaga: quatro fumaças e um chiado.
- Some quando quem disparou sai do mundo ou muda de dimensão. Um jogador morto ainda conta até o corpo sumir. Não é salvo com o mundo.

Desenho: um quadrado de meio bloco virado para a câmera, com a figura inteira, na luz do lugar.

### Transmutar criaturas

Um número de 0 a 99 escolhe a linha: a primeira cujo limite é maior que ele. Uma linha da própria espécie é pulada para a **seguinte**; na última linha, não sobra nenhuma e nada acontece, sem custo.

| Pacífica vira | abaixo de |
|---|---|
| lobo | 10 |
| galinha | 30 |
| vaca | 50 |
| porco | 70 |
| ovelha, de cor sorteada entre as 16 | 90 |
| aldeão | 94 |
| coguvaca | 97 |
| jaguatirica | 100 |

| Hostil, fora do Nether, vira | abaixo de |
|---|---|
| creeper | 15 |
| esqueleto | 30 |
| aranha | 45 |
| zumbi | 60 |
| slime, de tamanho 1, 2 ou 4 | 75 |
| enderman | 90 |
| aranha de caverna | 100 |

| Hostil, onde a água evapora, vira | abaixo de |
|---|---|
| piglin zumbi (o homem-porco zumbi da 1.2.5) | 50 |
| ghast | 80 |
| cubo de magma, de tamanho 1, 2 ou 4 | 95 |
| blaze | 100 |

- **Pacíficas**: ovelha, vaca, porco, galinha, coguvaca, aldeão, jaguatirica, gato e lobo. **Hostis**: creeper, zumbi, esqueleto, aranha, aranha de caverna, enderman, silverfish, slime, ghast, cubo de magma, piglin zumbi e blaze.
- O golem de neve vira sempre golem de ferro. O golem de ferro nunca muda.
- "Própria espécie" segue as classes da 1.2.5: a coguvaca é também uma vaca, a aranha de caverna uma aranha, o cubo de magma um slime, o piglin zumbi um zumbi. O contrário não vale: uma vaca pode virar coguvaca. O gato, que na 1.2.5 era a jaguatirica domada, conta como jaguatirica.
- Um bicho de estimação também é transmutado, e se perde, como na 1.2.5. Vale também para o de outro jogador, para uma criatura com nome e para um aldeão, que perde as trocas.
- Nenhuma criatura posterior à 1.2.5 muda, nem variantes como o husk e o zumbi aldeão.

A antiga some, e só deixa cair a guia e o equipamento que um jogador lhe deu ou que ela apanhou do chão, a sela e a armadura de lobo entre isso. A comida que um aldeão recolheu e o bloco que um enderman carrega somem com ela. O equipamento com que nasceu some com ela. A nova nasce na mesma posição, simples: sem equipamento sorteado e sem nada da antiga. Toca o som de transmutação (volume 1,0, tom 1,2 dividido por um número entre 0,9 e 1,1) e saem quatro fumaças grandes.

Um esqueleto criado assim na 26.4 vem de mãos vazias, e um piglin zumbi também; na 1.2.5 os dois sempre tinham a arma. Por isso recebem um arco e uma espada de ouro.

### Preço

| Muda | Unidades |
|---|---|
| golem de neve em golem de ferro | 24 |
| qualquer outra | 1 |

Uma unidade vale 384 de EMC numa estrela de Klein, 1 pó de pedra luminosa, 2 pólvoras, 6 carvões, 12 redstones ou 24 carvões vegetais. As fontes são tentadas nessa ordem no inventário de quem disparou, e uma só paga tudo (`FuelPayer`; `equivalent-exchange-2-materiais.md` § Como um custo é pago). Sem com que pagar, nada muda e não há mensagem: a do original nunca chega a ser mostrada.

Os 24 saem da conta do original: o valor de 4 blocos de ferro e 1 abóbora, menos 2 camadas de neve e 1 abóbora, dividido pelo do pó de pedra luminosa. A camada de neve não tem valor.

## Bancada portátil

A função extra abre a grade de 3 por 3 do jogo, com o título "Bancada Portátil". Ela não depende de bloco nenhum e continua aberta aonde o jogador for. Ao fechar, o que ficou na grade volta para o inventário; ao sair do jogo, cai no mundo.

## Receitas com a pedra

A pedra é mais um ingrediente, em qualquer posição, e fica na grade. Cada receita existe nos dois sentidos, e nenhuma ganha nem perde EMC.

| De | Para |
|---|---|
| 4 carvões vegetais | 1 carvão |
| 4 carvões | 1 carvão alquímico |
| 4 carvões alquímicos | 1 combustível Mobius |
| 4 combustíveis Mobius | 1 combustível Aeternalis |
| 8 barras de ferro | 1 barra de ouro |
| 4 barras de ouro | 1 diamante |

São 12 receitas, em `recipe/philosophers_stone/`. A lista `Ee2StoneRecipes` é escrita por `tools/ee2-stone-recipes.py` a partir do original. O original tem um ajudante que faria famílias inteiras de receitas com a pedra (`AddPSRecipes`), mas nada o chama nesta versão.

A mesa de transmutação também a usa: obsidiana nos quatro cantos, pedra nas quatro bordas e a pedra filosofal no centro, que volta. A outra receita com ela, a da tocha do Equivalent Exchange 2, espera esse bloco existir.

## Diferenças

- A troca de blocos respeita o que o jogador não pode editar: proteção do ponto inicial, borda do mundo e modo aventura. O original não perguntava. O projétil não pergunta, como no original: também ali ele transmuta.
- A espera entre usos é guardada como o tempo do jogo em que a pedra volta a funcionar, e não como um contador que muda a cada tick. O jogador vê os mesmos 10 ticks.
- O projétil apaga sempre que está na água. No original a caixa dele tinha altura zero, e ele só notava a água em cerca de um quinto das alturas.
- O pagamento só é cobrado, e a criatura antiga só some, depois que a nova entrou no mundo.
- Ao fechar a bancada portátil, os itens voltam ao inventário, como na bancada do jogo; no original caíam no chão.
- **Itens da criatura transmutada (correção).** Na 1.2.5 nenhuma criatura guardava item de jogador, fora a sela do porco, que era apagada. Na 26.4 elas apanham equipamento, usam armadura e andam na guia: tudo isso cai no mundo, uma vez, e só quando a troca acontece.
- O aldeão novo não tem profissão, como todo aldeão simples da 26.4; na 1.2.5 ele nascia fazendeiro.
- O aldeão transmutado libera a cama, o posto de trabalho e o sino que ocupava, como quando morre. Na 1.2.5 ele não os reservava.

## Conferência com o original

`tools/oracle/run.sh ee2-stone <pasta vazia> --reference <.reference/ftb-retro>` executa o uso num bloco do original ao lado de `StoneAreaRule` e `StoneExchangeRule`: todas as faces, modos e cargas, cada bloco antigo sob cada outro e mundos sorteados. Com `--faults`, planta sete regras erradas e exige que todas sejam pegas.

`tools/oracle/run.sh ee2-mobs` faz o mesmo com a transmutação de criaturas (`MobTransmuteRule`): toda classe de criatura da 1.2.5, cada número sorteado, nas duas dimensões, com e sem pagamento. Com `--faults`, planta cinco regras erradas.
