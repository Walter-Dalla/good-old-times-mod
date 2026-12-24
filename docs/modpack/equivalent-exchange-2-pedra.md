# Equivalent Exchange 2: pedra filosofal

A Philosopher's Stone do Equivalent Exchange 2 1.4.6.7 (`.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/ItemPhilosopherStone.java`), em palavras próprias. Usada num bloco, troca os blocos de uma área por parentes; usada no ar, congela água e endurece lava. Não gasta EMC nem combustível.

## Item e receita

`philosophers_stone`, pilha de 1, na aba "Equivalent Exchange 2". Duas receitas de bancada: diamante no centro, com pó de pedra luminosa nos cantos e redstone nas bordas, ou o contrário.

Como ingrediente, ela não se gasta: volta uma pedra **nova**, sem a carga e o modo que tinha, como no original. Ela não tem durabilidade, então conserto, rebolo e bigorna não a consomem.

## Teclas

| Tecla | Efeito |
|---|---|
| Carregar | Sobe um nível, até 4 (onze ticks por nível). Agachado, desce um nível. |
| Alternar | Cubo → linha → painel → cubo; o chat diz o modo novo. |
| Liberar e função extra | O projétil e a bancada portátil: ainda não existem. |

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

## Diferenças

- A pedra respeita o que o jogador não pode editar: proteção do ponto inicial, borda do mundo e modo aventura. O original não perguntava.
- A espera entre usos é guardada como o tempo do jogo em que a pedra volta a funcionar, e não como um contador que muda a cada tick. O jogador vê os mesmos 10 ticks.

## Conferência com o original

`tools/oracle/run.sh ee2-stone <pasta vazia> --reference <.reference/ftb-retro>` executa o uso num bloco do original ao lado de `StoneAreaRule` e `StoneExchangeRule`: todas as faces, modos e cargas, cada bloco antigo sob cada outro e mundos sorteados. Com `--faults`, planta sete regras erradas e exige que todas sejam pegas.
