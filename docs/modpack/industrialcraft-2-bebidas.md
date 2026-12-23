# IndustrialCraft 2: bebidas

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.ic2.brew`, em Java puro (sem classe do jogo), testado sem abrir o jogo. `BarrelRule` é o estado de um barril (encher, envelhecer, tirar), `Booze` é o valor de uma caneca ou de um barril em item, `BoozeRule` diz o que beber cada bebida faz e `CoffeeRule` o mesmo para o café. Os efeitos saem como `Effect` (nome do efeito do jogo, duração em ticks, amplificador). O lado do mundo (bloco do barril, canecas, itens) usa essas classes e não repete nenhum número.

Um tick é um tick do jogo (20 por segundo); um dia do jogo tem 24000 ticks.

## Barril

O barril de bebida é um item (um só por pilha) que se coloca sobre um andaime de madeira (não reforçado): o andaime vira o bloco do barril. Quebrar o bloco devolve o andaime e o barril em item com o que havia dentro.

Estado de um barril:

| Campo | Valores | Para que serve |
|---|---|---|
| Tipo | vazio, cerveja, rum | o que está sendo feito |
| Quantidade | 0 a 32 | litros de bebida (água ou cana) |
| Idade | ticks | tempo de envelhecimento |
| Detalhado | sim ou não | enquanto "sim", ainda aceita ingredientes e guarda as contagens; ao tirar a primeira caneca vira "não" e as contagens viram proporções |
| Trigo, lúpulo | 0 a 64 cada | ingredientes da cerveja, contados enquanto detalhado |
| Proporção de sólidos, de lúpulo, de tempo | 0 a 7 cada | o que define a cerveja (ver "Tirar a bebida") |
| Lado da torneira | 0 a 5 | face onde há uma torneira de seiva; 0 e 1 (baixo e cima) contam como "sem torneira" |

Um barril novo é vazio, detalhado, com tudo em zero.

**Encher (clique com o item na mão).** Cada item só é aceito nas condições abaixo; fora delas o clique não faz nada. "Pela pilha" quer dizer que vai a pilha inteira que cabe; agachado, vai um só.

| Item | Condição | Efeito |
|---|---|---|
| Balde de água | detalhado, tipo vazio ou cerveja, quantidade abaixo de 32 | tipo vira cerveja, quantidade +1, o balde fica vazio |
| Célula de água | detalhado, tipo vazio ou cerveja | tipo vira cerveja; pela pilha até a quantidade 32; as células somem (não voltam vazias) |
| Trigo | detalhado, tipo vazio ou cerveja | tipo vira cerveja; pela pilha até 64 de trigo; depois mexe na receita |
| Lúpulo | detalhado, tipo vazio ou cerveja | tipo vira cerveja; pela pilha até 64 de lúpulo; depois mexe na receita |
| Cana-de-açúcar | idade até 600, tipo vazio ou rum | tipo vira rum; pela pilha até a quantidade 32 |

Se nada cabe (o limite já foi atingido), o clique não aceita o item.

**Mexer na receita.** Pôr trigo ou lúpulo num barril de cerveja estraga parte do envelhecimento, conforme a proporção de tempo que ele já tinha, nesta ordem:

- tempo 0: a idade volta a 0;
- tempo 1: metade das vezes volta a 0; da outra metade, metade vira 5 (o "Black Stuff") e a outra fica em 1;
- tempo 2: metade das vezes vira 5;
- tempo acima de 2: vira 5.

O sorteio usa duas moedas na ordem acima (no tempo 1, a segunda só é lançada se a primeira não zerou).

**Envelhecer.** A cada tick, um barril que não está vazio (tipo diferente de vazio e quantidade acima de 0) e não tem torneira (lado abaixo de 2) ganha 1 de idade. Uma torneira para o envelhecimento.

**Torneira.** Clicar no barril com uma torneira de seiva intacta (sem desgaste) a encaixa na face clicada e gasta a torneira (fora do modo criativo). Começar a quebrar um barril com torneira solta a torneira como item, tira a torneira e derrama 1 litro (tirado como uma caneca que se perde); sem torneira, começar a quebrar solta o barril em item com o conteúdo e deixa um andaime no lugar.

## Cerveja

A cerveja nasce com proporção de tempo 0 ("Brew"). Enquanto envelhece, a proporção de tempo sobe um passo quando a idade chega a 24000 × 3^x ticks, com x igual à proporção de tempo atual (e 6 no lugar de 4); a idade volta a 0 a cada passo. Não passa de 5.

| Tempo | Nome | Idade para subir | Em dias de jogo |
|---|---|---|---|
| 0 | Brew | 24000 | 1 |
| 1 | Youngster | 72000 | 3 |
| 2 | Beer | 216000 | 9 |
| 3 | Ale | 648000 | 27 |
| 4 | Dragonblood | 17496000 | 729 |
| 5 | (Black Stuff) | não sobe | |

O rum não tem passos: a idade só cresce, e o que importa é quanto dela já se juntou (ver "Tirar a bebida").

## Tirar a bebida

**Caneca.** Clicar com uma caneca vazia na face do barril onde está a torneira tira 1 litro. A caneca cheia guarda o valor do barril **antes** de tirar, com a quantidade que o barril tinha (a quantidade só serve para o nome do barril em item; a caneca é uma bebida só). Se a pilha tinha mais de uma caneca vazia, uma sai da pilha e a cheia vai para o inventário (ou cai no chão).

**A primeira tirada fixa a receita.** Ao tirar pela primeira vez (ou ao quebrar o barril), o barril deixa de ser detalhado: não aceita mais água nem ingredientes, e as contagens de cerveja viram proporções. Duas razões decidem:

- lúpulo por trigo = lúpulo ÷ trigo (sem trigo e com lúpulo: 10; sem nenhum dos dois: 0);
- sólidos por litro = (lúpulo + trigo) ÷ quantidade.

As contas são em ponto flutuante simples, como no original.

| Lúpulo por trigo | Proporção de lúpulo |
|---|---|
| até 0,25 | 0 |
| acima de 0,25 até 1/3 | 1 |
| acima de 1/3 até 0,5 | 2 |
| acima de 0,5 e abaixo de 2 | 3 |
| de 2 a abaixo de 3 | 4 |
| de 3 a abaixo de 4 | 5 |
| de 4 a abaixo de 5 | 6 |
| 5 ou mais | não muda; a proporção de tempo vira 5 (Black Stuff) |

| Sólidos por litro | Proporção de sólidos |
|---|---|
| até 0,5 | 0 (ver a nota) |
| acima de 0,5 e abaixo de 1 | 2 |
| exatamente 1 | 3 |
| acima de 1 e abaixo de 2 | 4 |
| de 2 a abaixo de 2,4 | 5 |
| de 2,4 a abaixo de 4 | 6 |
| 4 ou mais | não muda; a proporção de tempo vira 5 (Black Stuff) |

Nota: o original tinha uma faixa 1 para sólidos entre 0,4167 e 0,5, mas a condição dela pede ao mesmo tempo "até 0,41666666" e "acima de 0,41666666", e nunca vale. Abaixo de 0,5 a proporção fica sempre 0. A faixa impossível foi mantida como está.

**Rum.** Um rum de q litros fica pronto quando a idade chega a (inteiro de) 1200 × q × 0,95^(q − 1) ticks: 1200 para 1 litro, 2280 para 2, 7562 para 10, 9056 para 20, 7830 para 32. O progresso é idade × 100 ÷ esse tempo, em inteiros, e a bebida guarda no máximo 100.

**Peculiaridade do 1.95b, mantida.** Ao tirar rum, o barril refaz a idade para a nova quantidade com contas inteiras: progresso = idade × 100 ÷ tempo(q), depois idade = (progresso ÷ 100) × tempo(q − 1). A divisão por 100 é inteira, então:

- tirar de um rum ainda não pronto (progresso abaixo de 100) põe a idade em 0: o envelhecimento recomeça;
- tirar de um rum pronto põe a idade em tempo(q − 1) vezes o número de "prontos inteiros" que ele tinha (1 se estava entre 100 e 199, 2 entre 200 e 299…).

**Outra peculiaridade do 1.95b, mantida: rum velho demais.** A conta idade × 100 é feita num inteiro de 32 bits. Acima de 21474836 ticks de idade (cerca de 895 dias de jogo sem torneira) ela estoura e o progresso fica negativo. A partir daí:

- o rum conta como não pronto e é bebido como o Black Stuff;
- a caneca guarda só os 7 bits baixos desse número negativo, ou seja, um progresso qualquer de 0 a 127 (num barril de 10 litros com idade 21474837, o progresso é −283983 e a caneca guarda 49);
- tirar uma caneca deixa a idade negativa (−20338596 no mesmo exemplo), e com idade negativa o barril volta a aceitar cana-de-açúcar.

**Fim do barril.** Quando a quantidade chega a 0, o barril volta a novo: vazio, detalhado, contagens e proporções da cerveja em zero. Não se tira mais do que há.

**Valor da bebida.** A caneca e o barril em item guardam a bebida num número, bit a bit a partir do mais baixo:

| Bits | Campo |
|---|---|
| 0 e 1 | tipo (0 vazio, 1 cerveja, 2 rum) |
| 2 a 6 | quantidade − 1 |
| 7 a 9 | cerveja: proporção de sólidos |
| 10 a 12 | cerveja: proporção de lúpulo |
| 13 a 15 | cerveja: proporção de tempo |
| 7 a 13 | rum: progresso em porcentagem |

Um barril vazio vale 0. Colocar um barril em item num andaime refaz o barril pelo valor: a cerveja volta já não detalhada, com as três proporções; o rum volta detalhado, com idade = tempo(q) × progresso ÷ 100 (a multiplicação vem antes, então o progresso parcial é preservado aqui).

**Nome.** O barril em item se chama "Empty Booze Barrel" ou "<q>L Booze Barrel". A caneca:

- cerveja com tempo 5: "Black Stuff";
- outra cerveja: palavra de sólidos + palavra de lúpulo + palavra de tempo;
- rum: "Rum"; vazio: "Zero".

| Proporção | Sólidos | Lúpulo | Tempo |
|---|---|---|---|
| 0 | Watery | Soup | Brew |
| 1 | Clear | Alcfree | Youngster |
| 2 | Lite | White | Beer |
| 3 | (nada) | (nada) | Ale |
| 4 | Strong | Dark | Dragonblood |
| 5 | Thick | Full | — |
| 6 | Stodge | Black | — |

Exemplos: sólidos 4, lúpulo 1, tempo 0 dá "Strong Alcfree Brew"; sólidos 3, lúpulo 3, tempo 2 dá só "Beer".

## Efeitos

Beber uma caneca leva 32 ticks (animação de beber), devolve a caneca vazia e aplica o que segue. Os efeitos entram pela regra comum do jogo para um efeito que já existe (fica o amplificador maior; com o mesmo amplificador, a duração maior); como os valores abaixo nunca são menores que os que o jogador já tem, na prática eles substituem os atuais.

**Reforçar um efeito.** Várias bebidas "reforçam" um efeito com um teto de amplificador, uma intensidade e uma duração base:

- se o jogador não tem o efeito, ganha a duração base com amplificador 0;
- se já tem, a duração atual cresce no máximo (base × (1 + 2 × intensidade) − atual) ÷ 2 ticks (nunca menos de 0 e nunca mais que a base), e o amplificador sobe 1 se ainda está abaixo do teto. A conta é em ponto flutuante simples, cortada para inteiro antes de dividir por 2.

**Cerveja** (tempo diferente de 5):

- **Fome:** 6 − proporção de lúpulo pontos, com modificador de saturação proporção de sólidos × 0,15.
- **Duração base** pela proporção de sólidos: 300, 600, 900, 1200, 1600, 2000, 2400 ticks (sólidos 0 a 6).
- **Intensidade** pela proporção de tempo: 0,4, 0,75, 1,0, 1,5, 2,0 (tempo 0 a 4).
- **Teto** = inteiro de intensidade × lúpulo × 0,5.
- **Efeitos**, pelo nível de fadiga de mineração que o jogador tinha **antes** de beber:
  - sempre: reforça fadiga de mineração (teto);
  - se já tinha fadiga (qualquer nível): reforça força (teto);
  - se o amplificador da fadiga era 1 ou mais: reforça lentidão (teto ÷ 2);
  - 2 ou mais: reforça resistência (teto − 1);
  - 3 ou mais: reforça náusea (teto 0);
  - 4 ou mais: dano instantâneo por 1 tick, amplificador sorteado de 0 a 2.

**Rum** pronto (progresso 100): não alimenta. Intensidade 2,0 e duração base 600:

- reforça resistência ao fogo (teto 0);
- reforça resistência (teto 2);
- se o jogador já tinha resistência: reforça cegueira (teto 0);
- se a resistência que ele tinha era de amplificador 1 ou mais: reforça náusea (teto 0).

Rum não pronto (progresso abaixo de 100) é bebido como o Black Stuff.

**Black Stuff** (cerveja com tempo 5, ou rum não pronto): não alimenta; sorteia um de seis resultados com a mesma chance:

| Sorteio | Efeito |
|---|---|
| 0 | nada |
| 1 | náusea, 1200 ticks |
| 2 | cegueira, 2400 ticks |
| 3 | veneno, 2400 ticks |
| 4 | veneno III (amplificador 2), 200 ticks |
| 5 | dano instantâneo por 1 tick, amplificador sorteado de 0 a 3 |

**Caneca vazia ou valor 0:** só devolve a caneca vazia.

## Café

Três cafés, todos numa caneca (um por pilha), bebidos em 32 ticks e devolvendo a caneca vazia:

| Tipo | Nome | Como se faz | Teto de amplificador | Duração somada |
|---|---|---|---|---|
| 0 | Cold Coffee | caneca vazia + pó de café + água (célula de água ou balde de água), sem forma | 1 | 600 |
| 1 | Dark Coffee | qualquer caneca de café na fornalha | 5 | 1200 |
| 2 | Coffee | Dark Coffee + açúcar + balde de leite, sem forma | 6 | 1200 |

**Beber.** Para velocidade e depois para pressa:

- se o jogador não tem o efeito, ganha 300 ticks com amplificador 0, e esse efeito conta 1;
- se já tem, o amplificador sobe 1 se está abaixo do teto do tipo, a duração cresce a "duração somada" da tabela, e conta o novo amplificador.

O maior dos dois valores é o "pico"; no Coffee (tipo 2), o pico perde 2. Pico 3 ou mais dá náusea por (pico − 2) × 200 ticks; pico 4 ou mais dá também dano instantâneo por 1 tick com amplificador pico − 3. Ou seja, o Cold Coffee nunca faz mal, o Dark Coffee faz a partir do terceiro reforço seguido e o Coffee aguenta dois níveis a mais.

## Receitas

Conferidas em `mod_IC2.java` (bancada e fornalha) e no macerador do 1.95b.

| Resultado | Receita | Id da receita |
|---|---|---|
| Barril de bebida (vazio) | em coluna: tábuas (qualquer madeira), madeira de seringueira, tábuas | `booze_barrel` |
| Barril de bebida (vazio) | qualquer barril sozinho na grade (esvazia) | `booze_barrel_emptied` |
| Caneca vazia | pedra em forma de C: duas na linha de cima, três na do meio, duas na de baixo, a coluna da direita aberta em cima e embaixo | `empty_mug` |
| Caneca vazia | qualquer caneca de bebida sozinha na grade (esvazia) | `empty_mug_from_booze_mug` |
| Pó de café | 1 grão de café, sem forma (1 pó) | `coffee_powder` |
| Pó de café ×3 | macerador, 1 grão de café | `macerating/coffee_beans` |
| Cold Coffee | caneca vazia + pó de café + célula de água, sem forma | `cold_coffee_mug` |
| Cold Coffee | caneca vazia + pó de café + balde de água, sem forma (o balde volta vazio) | `cold_coffee_mug_from_water_bucket` |
| Dark Coffee | fornalha (200 ticks, sem experiência), a partir de qualquer um dos três cafés | `dark_coffee_mug_from_<café>` |
| Coffee | Dark Coffee + açúcar + balde de leite, sem forma (o balde volta vazio) | `coffee_mug` |

Os grãos de café vêm da planta de café das plantações do IC2. O lúpulo (item próprio do IC2) vem da planta de lúpulo; o trigo e a cana-de-açúcar são os do jogo.

## No mundo

Ids: o bloco, o item e a entidade de bloco `good-old-times:booze_barrel` (o jogo já tem o seu `barrel`), os itens `empty_mug`, `booze_mug`, `coffee_powder`, `cold_coffee_mug`, `dark_coffee_mug` e `coffee_mug`.

- **Barril.** Madeira, dureza 1, o machado quebra rápido. Só nasce de um barril em item posto num andaime de madeira não reforçado. A entidade de bloco guarda o estado do barril campo a campo; a face com a torneira é uma propriedade do bloco (`treetap`: `none`, `north`, `south`, `west`, `east`), que muda a textura dessa face. Encher com o item na mão vale também agachado (um item só): o clique chega ao barril antes de o jogo pular o bloco de um jogador agachado. Encher não olha o modo criativo, como no original; a torneira, sim.
- **Torneira.** Só entra numa face lateral. No 1.95b ela também "entrava" em cima ou embaixo, sumia e não fazia nada; aqui essas faces não a aceitam.
- **Bater no barril** (o começo da quebra) faz o que o 1.95b faz: com torneira, solta a torneira e derrama 1 litro; sem torneira, solta o barril em item com a bebida e deixa o andaime. Quebrado de outro jeito (criativo, explosão), solta um andaime e um barril vazio.
- **Bebida como componente.** O barril em item e a caneca de bebida guardam a bebida no componente `good-old-times:booze` (tipo, litros, as três proporções da cerveja, o progresso do rum), no lugar do número de 16 bits do original; os valores são os mesmos.
- **Nomes.** Os nomes das bebidas ("Strong Alcfree Brew", "Rum", "Black Stuff", "Zero") ficam em inglês nas duas línguas: são os nomes do 1.95b, montados pelo código, sem arquivo de tradução. Os nomes que o original tirava do arquivo de línguas (caneca de pedra, pó de café, os três cafés) e o do barril em item são traduzidos.
- **Aparência da caneca de bebida.** Como no original, muda com a bebida: uma por idade da cerveja (Brew a Dragonblood), o Black Stuff e o rum; o valor vazio parece um Brew. Fica no primeiro texto do componente `minecraft:custom_model_data`, gravado quando a caneca é tirada do barril.
- **Beber.** Canecas de bebida e de café são bebidas do jogo (32 ticks, animação de beber, a qualquer hora) que devolvem a caneca de pedra.
- **Aba criativa.** Barril em item, caneca vazia, pó de café e Cold Coffee, como no original (a caneca de bebida fica fora).
