# Equivalent Exchange 2: mesa de transmutação

Fonte: Equivalent Exchange 2 1.4.6.7, do FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/` (`TransTabletData.java`, `SlotTransmuteInput.java`, `SlotConsume.java`, `SlotTransmute.java`, `ContainerTransmutation.java`). Este documento descreve o comportamento em palavras próprias.

A mesa transforma itens em energia (EMC) e energia em qualquer item que o jogador já aprendeu. Regra pura, sem classe do jogo: `TransmutationRule` sobre `TransmutationGrid`, no pacote `com.goodoldtimes.ee2.transmutation`.

## Espaços

| Espaço | Uso |
|---|---|
| 0 a 7 | entradas |
| 8 | alvo: limita e dirige o que a mesa oferece; nunca é consumido, aprendido nem devolvido |
| 9 | queima: consome a pilha na hora e não guarda nada |
| 10 a 25 | resultados |

## Energia

- **Energia mostrada** = a energia das entradas + a energia latente. É ela que decide o que se pode retirar.
- **Entradas**: de cada pilha conta **um** item, seja qual for a quantidade. De uma estrela de Klein contam os pontos guardados, não o valor dela como objeto.
- **Energia latente**: a que não está em item nenhum. Vem da queima e do troco das retiradas, e fica com o jogador entre uma sessão e outra.
- A energia latente é despejada nas estrelas das entradas, na ordem dos espaços, até a capacidade de cada uma.

## Trava

A mesa trabalha com um tipo de item por vez: **combustível** (a tag `good-old-times:ee2/fuels`) ou **matéria** (todo o resto que tem valor). São três estados: sem trava, combustível, matéria.

- A primeira peça comum lida, ou queimada, sem trava define o tipo. Estrela não define trava.
- A trava se solta quando a energia mostrada é 0.

## Leitura das entradas

Do espaço 0 ao 7, em ordem:

1. Peça sem valor que não é estrela: devolvida ao jogador.
2. Estrela de Klein, vazia ou não: aprendida, se vale algo; recebe a energia latente que couber; seus pontos entram na conta. Uma estrela com pontos de menos vale 0 (a Ein com 49 pontos): fica no espaço, mas não é aprendida.
3. Qualquer outra peça: aprendida; define a trava, se não há; se é do outro tipo, é devolvida (já aprendida); senão, conta.

## O que cada espaço aceita

- **Entrada e alvo**: estrela, sempre; tomo, sempre; o resto só com valor e do tipo da trava.
- **Queima**: o mesmo, menos a estrela.
- **O tomo só ensina na queima.** Numa entrada ele é aceito e logo devolvido sem ser lido, porque não tem valor. É assim no original.

## Aprender

- O que se aprende é o item, sem o dano: uma picareta gasta ensina a picareta.
- O que se aprendeu não se esquece.
- O tomo queimado ensina todos os itens de uma vez.

## Queimar

A pilha inteira vira energia latente (valor de um item × quantidade), e o item é aprendido.

## Resultados

A mesa oferece até 16 resultados, um item de cada. Um item entra se: é conhecido, tem valor, é do tipo da trava, cabe na energia mostrada e não vale mais que o alvo (quando há alvo).

- **Ordem**: do mais caro para o mais barato. Entre dois de mesmo valor, primeiro o de menor id antigo (o da 1.2.5), depois o de menor variante. A lista de itens vem da tabela de EMC; os que o original não percorria (`listed` falso) nunca são oferecidos, mas servem de alvo.
- **Os espaços são refeitos um a um, do 10 ao 25**: cada um é esvaziado, se o que mostra deixou de servir ou já aparece em outro, e preenchido antes de a mesa olhar o seguinte. O que um espaço seguinte ainda mostra não entra no atual. Duas consequências visíveis:
  - quando a energia cai e o resultado mais caro sai, o lugar dele pode ficar vazio, com os outros parados onde estavam;
  - quando se aprende algo mais caro, os outros descem uma posição.
- **O alvo aparece no espaço 10**, mesmo desconhecido, se vale algo, cabe na energia e é do tipo da trava. Aparece com o dano que tem e custa o que vale gasto: uma picareta de diamante no último uso custa 15 e sai gasta.
- **Alvo sem valor** (o tomo, uma estrela que vale 0) esconde todos os resultados.
- **Estrela de Klein como alvo**: custa o que vale a estrela carregada, e o jogador recebe uma estrela **vazia**. Uma Ein com 50 pontos custa 24. Não cria EMC na mesa: a queima recusa estrelas, e numa entrada só contam os pontos.

## Retirar um resultado

1. Cada entrada que não é estrela perde **um** item, mesmo que o preço não precisasse dele. A energia desses itens soma à latente, e o preço é descontado.
2. Se falta energia, as estrelas pagam com seus pontos, na ordem dos espaços. Uma estrela nunca é gasta, nem a vazia.
3. As entradas são lidas de novo: o troco vai para as estrelas, e o que não cabe fica latente.

Exemplo: 64 pedregulhos e uma estrela com 1000 pontos, retirando algo de 256: sobram 63 pedregulhos e 745 pontos.

## Diferenças em relação ao original

Decisão do dono em `pending/P-009-equivalent-exchange-2.md` (EA5): defeitos que apagam ou prendem itens: corrigir.

- **O tomo sempre ensina.** No original, queimado com a trava em combustível, ele some sem ensinar (`SlotConsume.java:54-79`).
- **A energia latente não estoura.** No original ela é um inteiro de 32 bits e fica negativa depois de 72 pilhas de matéria vermelha queimadas. Aqui tem 64 bits, sem teto.
- **Retirar sem energia é recusado.** No original o clique simples não confere (`ContainerTransmutation.java:381-391`) e pode deixar a energia latente negativa.
