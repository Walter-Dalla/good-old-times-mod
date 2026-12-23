# IndustrialCraft 2: terraformador

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: as regras puras ficam no pacote `com.goodoldtimes.ic2.device` (`TerraformRule`, `TerraformProgram`; sem classe do jogo, testadas sem abrir o jogo); o lado do mundo (`TerraformerBlockEntity`, `TerraformerBlueprintItem`, registro em `Ic2Terraformer`) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo).

## Terraformador

Bloco da família das máquinas: metal, dureza 2, gira para o jogador ao ser posto, aparece **ativo** enquanto trabalha. Não tem tela. Recebe EU por qualquer face: guarda até **100 000 EU** e aceita pacotes de até **512 EU**; um pacote maior o faz explodir como as outras máquinas. Pede energia à rede enquanto tem no máximo 100 000 − 512 EU. Quebrado sem a chave inglesa, solta uma **carcaça avançada de máquina**; a chave o retira inteiro com a chance das máquinas (100 %). Ao ser quebrado, a planta que estiver dentro cai no chão.

Salvo com o bloco: a energia e a planta. A tentativa em curso (último acerto, tentativas falhas) não é salva, como no original.

### Planta (o programa)

O terraformador tem um único espaço, para uma **planta de terraformação** (blueprint). Clicar no terraformador com uma planta programada coloca essa planta dentro; a que estava lá antes é jogada para fora, como item, sobre o bloco. A planta em branco não entra. Pôr a planta de cultivo num terraformador no Fim dá uma conquista (§ Cultivo).

A chave inglesa (comum ou elétrica) usada num terraformador que tem planta **tira a planta** em vez de agir sobre o bloco: a planta cai como item, a chave paga um uso (1 ponto de durabilidade da comum, 50 EU da elétrica; a elétrica sem esses 50 EU não faz nada) e toca o som da chave. Sem planta dentro, a chave age como em qualquer máquina.

### Um tick (servidor)

Estado: energia, **tentativas falhas** (0 a 4), e o **último acerto** (marcado ou não, e as colunas x, z dele).

1. Sem planta, ou com menos energia que o **preço** do programa: o tick não trabalha (passo 6).
2. **Alvo.** Com último acerto marcado, o raio é r = alcance / 10 e o alvo parte do último acerto. Sem ele, as tentativas falhas são limitadas a 4, o raio é r = alcance × (falhas + 1) / 5 (divisão inteira) e o alvo parte da coluna do próprio terraformador. Em cada eixo, x e depois z, o alvo anda −a + b, onde a e b são sorteados, nessa ordem, de 0 a r (inclusive).
3. O programa trabalha na coluna do alvo, recebendo também a altura do terraformador.
4. **Acerto** (o programa mudou algo): paga o preço inteiro, zera as falhas e marca o alvo como último acerto.
5. **Falha**: paga um décimo do preço (divisão inteira), soma uma falha e esquece o último acerto.
6. Um tick que trabalhou deixa o bloco **ativo** e zera a contagem de ociosidade. Um tick que não trabalhou, com o bloco ativo, conta um tick ocioso; o bloco apaga quando a contagem, antes de somar, já passava de 30, ou seja no 32.º tick ocioso seguido.

O terraformador tenta uma vez por tick enquanto tiver energia: sem entrada, cada tentativa gasta o preço ou um décimo dele.

### Programas

| Programa | Alcance | Preço por acerto (EU) | Falha (EU) |
|---|---|---|---|
| Cultivo | 40 | 4000 | 400 |
| Irrigação | 60 | 3000 | 300 |
| Resfriamento | 50 | 2000 | 200 |
| Desertificação | 40 | 2500 | 250 |
| Nivelamento | 40 | 4000 | 400 |
| Cogumelos | 25 | 8000 | 800 |

### Procuras de coluna

- **Primeiro bloco de cima**, a partir da altura h: desce de h até o fundo do mundo (sem incluir a camada mais baixa) e para no primeiro bloco que não é ar (água conta como bloco). Sem nenhum, a coluna "não tem bloco".
- **Primeiro bloco sólido de cima**: o mesmo, parando no primeiro bloco opaco e cheio (pedra, terra, areia; não água, folhas, plantas, neve fina).
- **Trocar o chão** (de A para B), para baixo, a partir da altura y: desce enquanto o bloco é B; se o primeiro que não é B for A, vira B e a troca acertou; senão falhou.
- **Trocar o chão** (de A para B), para cima, a partir da altura y: desce enquanto o bloco de baixo é A, a partir de y + 1. Se o bloco em y já não era A, a troca falhou. Senão, o mais baixo dos blocos A da pilha vira B e a troca acertou.

### Os blocos da 1.2.5 hoje

Os programas só mexem em blocos que existiam na 1.2.5, na forma de hoje. Blocos novos ficam como estão.

| Na regra | Blocos de hoje |
|---|---|
| água | `minecraft:water` (fonte ou corrente) |
| gelo | `minecraft:ice` (não o compacto nem o azul) |
| neve fina | `minecraft:snow` (camada de neve) |
| bloco de neve | `minecraft:snow_block` |
| grama | `minecraft:grass_block` |
| terra | `minecraft:dirt` (não a terra grossa nem o podzol) |
| terra arada | `minecraft:farmland` |
| areia | `minecraft:sand`, `minecraft:red_sand` (posta: `minecraft:sand`) |
| cascalho | `minecraft:gravel` |
| pedra | `minecraft:stone` (não granito, diorito, andesito, ardósia) |
| tronco | toras de carvalho, pinheiro, bétula e selva |
| tábuas | `minecraft:oak_planks` (a 1.2.5 só tinha estas) |
| folhas | folhas de carvalho, pinheiro, bétula e selva |
| muda | mudas de carvalho, pinheiro, bétula e selva (posta: carvalho) |
| capim | `minecraft:short_grass`, `minecraft:fern` (posto: `short_grass`) |
| rosa | `minecraft:poppy` |
| dente-de-leão | `minecraft:dandelion` |
| trigo | `minecraft:wheat` |
| cogumelo marrom, vermelho | `minecraft:brown_mushroom`, `minecraft:red_mushroom` |
| abóbora | `minecraft:pumpkin` |
| micélio | `minecraft:mycelium` |
| bloco de cogumelo gigante | `minecraft:brown_mushroom_block`, `minecraft:red_mushroom_block`, `minecraft:mushroom_stem` |
| fogo | `minecraft:fire` |
| tronco, folhas e muda de seringueira | `good-old-times:rubber_wood`, `rubber_leaves`, `rubber_sapling` |

**Plantas** (lista do cultivo, também usada pela desertificação): capim, rosa, dente-de-leão, muda, trigo, cogumelo vermelho, cogumelo marrom, abóbora, muda de seringueira, nessa ordem.

### Resfriamento

Coluna: primeiro bloco de cima a partir da altura do terraformador + 10. Sem bloco: falha.

1. Água: vira gelo. Acerto.
2. Gelo com água logo abaixo: a água vira gelo. Acerto.
3. Neve fina **cercada de neve**: vira bloco de neve. Acerto.
4. Senão, se cabe neve fina logo acima (o bloco de cima pode ser substituído e a neve fina se sustenta ali), ou se o bloco é gelo, põe neve fina em cima. Falha (mesmo tendo posto a neve).

**Cercada de neve**: as quatro colunas vizinhas (x + 1, x − 1, z + 1, z − 1, nessa ordem, parando na primeira que não tem neve) têm neve. Uma vizinha tem neve quando o primeiro bloco de cima dela, procurado a partir de y + 16, está na altura y ou acima e é neve fina ou bloco de neve. Uma vizinha mais baixa não tem neve. Uma vizinha na altura certa sem neve recebe neve fina em cima, se couber ou se for gelo, e não tem neve.

### Desertificação

Coluna: primeiro bloco de cima a partir da altura do terraformador + 10. Sem bloco: falha.

1. Trocar o chão para baixo de terra para areia; senão de grama para areia; senão de terra arada para areia. A primeira que acertar encerra a lista; em seguida troca o chão para baixo de terra para areia mais uma vez (a terra que ficou sob a grama também vira areia). Acerto.
2. Água, neve fina, folhas, folhas de seringueira ou uma das plantas: some (vira ar). Acerto.
3. Gelo ou bloco de neve: vira água. Acerto.
4. Tábuas, tronco ou tronco de seringueira: com chance 1 em 15, vira fogo e acerta; senão falha.
5. Qualquer outro bloco: falha.

### Irrigação

1. Com chance 1 em 48 000, antes de olhar a coluna: começa a chover no mundo. Acerto.
2. Coluna: primeiro bloco de cima a partir da altura do terraformador + 10. Sem bloco: falha.
3. Trocar o chão para cima de areia para terra; se acertou, troca mais uma vez (a areia de cima da que virou terra passa a ser a mais baixa). Acerto.
4. Capim: tenta espalhar grama em cada vizinha, x + 1, x − 1, z + 1, z − 1, parando no primeiro acerto. Cada vizinha: com chance 1 em 2 é pulada (falha); senão, o primeiro bloco de cima dela a partir da altura do capim: terra vira grama (acerto); grama recebe capim em cima (acerto); outro bloco falha. Nenhuma vizinha acertou: falha.
5. Muda ou muda de seringueira: cresce a árvore na hora, como o pó de osso no último estágio. Acerto, mesmo se não houver espaço para a árvore.
6. Tronco: põe um tronco igual (mesma madeira) logo acima e folhas dessa madeira em cada lugar vazio entre: dois acima do tronco original, e os quatro lados do tronco novo. Acerto.
7. Trigo: fica maduro. Acerto.
8. Fogo: apaga. Acerto.
9. Qualquer outro bloco: falha.

### Cultivo

Coluna: primeiro bloco **sólido** de cima a partir da altura do terraformador + 10. Sem bloco: falha.

1. Trocar o chão para cima de areia para terra. Acerto.
2. Terra: vira grama. Acerto.
3. Grama: tenta plantar no bloco de cima (abaixo). Senão, falha.

**Plantar**: o bloco de cima da grama tem de ser ar, ou capim com chance 1 em 4; senão falha. A planta é sorteada percorrendo a lista de plantas na ordem: cada uma é escolhida com chance 2 em 5; se nenhuma for, é capim. Trigo deixa a grama debaixo arada. A planta é posta como está, sem conferir se sobrevive ali (um cogumelo ao sol cai no próximo aviso de vizinho). Acerto.

**No Fim**: o jogador que põe a planta de cultivo num terraformador que está no Fim ganha a conquista `terraform_end_cultivation`, na hora em que a planta entra, como no original (o terraformador não precisa acertar nada).

### Nivelamento

Coluna: primeiro bloco de cima a partir da altura do terraformador + 20. Sem bloco: falha. Se o bloco achado é neve fina, conta o de baixo dela.

1. Na altura do terraformador: falha.
2. Abaixo dela: põe terra logo acima do bloco achado (sobre a neve fina, que é substituída). Acerto.
3. Acima dela, se o bloco é removível: some. Acerto.
4. Senão: falha.

**Removíveis**: neve fina, gelo, grama, pedra, cascalho, areia, terra, folhas, tronco, capim, rosa, dente-de-leão, muda, trigo, cogumelo vermelho, cogumelo marrom, abóbora, folhas de seringueira, muda de seringueira, tronco de seringueira.

### Cogumelos

Coluna: primeiro bloco **sólido** de cima a partir da altura do terraformador + 20. Sem bloco: falha. A partir desse bloco (x, y, z), o programa tenta primeiro o passo de base que ainda cabe em volta e só depois o passo seguinte: antes de um cogumelo gigante, cogumelos pequenos nas colunas vizinhas; antes de um cogumelo pequeno, micélio nas colunas vizinhas (terra ou grama viram micélio).

**Gigante** em (x, y, z): para cada uma das quatro colunas (x − 1, z − 1), (x − 1, z), (x, z − 1), (x, z), nessa ordem, desce de y + 5 até y − 1:

- ar: continua descendo;
- cogumelo pequeno (marrom ou vermelho): a coluna para aí, passa à próxima;
- outro bloco: tenta **cogumelo pequeno** nesse bloco; se acertou, encerra com acerto; senão continua descendo.

Uma coluna que chega a y − 1 sem parar também passa à próxima. Percorridas as quatro sem acerto: se o bloco acima de (x, y, z) é um cogumelo pequeno, ele cresce em cogumelo gigante (da mesma cor, como o pó de osso). Se cresceu, os cogumelos pequenos que sobraram na altura y + 1 das quatro colunas somem, e é acerto. Senão, falha.

**Cogumelo pequeno** no bloco b: para cada uma das quatro colunas em volta de b (mesma ordem), desce de cinco acima de b até um abaixo de b:

- micélio ou bloco de cogumelo gigante: a coluna para aí, passa à próxima;
- terra ou grama: vira micélio, e o **bioma** da coluna de b vira campos de cogumelos. Acerto (encerra tudo);
- ar ou outro bloco: continua descendo.

Percorridas as quatro sem acerto: b tem de ser micélio, ou bloco de cogumelo gigante (que vira micélio); senão falha. O bloco acima de b tem de ser ar ou capim; senão falha. Põe ali um cogumelo pequeno, marrom ou vermelho com chance 1 em 2. Acerto.

**Bioma**: a 1.2.5 guardava um bioma por coluna; hoje o bioma é guardado em células de 4 × 4 × 4 blocos. A troca preenche, com campos de cogumelos, todas as células da coluna de 4 × 4 que contém o bloco, da camada mais baixa à mais alta do mundo, pelo mesmo preenchimento do comando `/fillbiome` (decisão do dono: a granularidade é a da 26.4).

### Som

Enquanto está ativo, toca em laço o som do terraformador (`ic2.terraformer_loop`).
