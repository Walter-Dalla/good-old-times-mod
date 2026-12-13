# IndustrialCraft 2: bebidas

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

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
