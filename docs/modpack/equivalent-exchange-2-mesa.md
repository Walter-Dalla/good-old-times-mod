# Equivalent Exchange 2: mesa de transmutação

Fonte: Equivalent Exchange 2 1.4.6.7, do FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/` (`TransTabletData.java`, `SlotTransmuteInput.java`, `SlotConsume.java`, `SlotTransmute.java`, `ContainerTransmutation.java`, `GuiTransmutation.java`, `BlockEEDevice.java`, `ItemTransTablet.java`). Este documento descreve o comportamento em palavras próprias.

A mesa transforma itens em energia (EMC) e energia em qualquer item que o jogador já aprendeu. Regra pura, sem classe do jogo: `TransmutationRule` sobre `TransmutationGrid`, no pacote `com.goodoldtimes.ee2.transmutation`. No mundo: `TransmutationMenu` (os espaços e os cliques), `TransmutationState` (o que fica salvo), `TransmutationGeometry` (as posições na tela) e `Ee2Tablet` (os registros), no pacote `com.goodoldtimes.ee2`.

## Bloco

`transmutation_tablet`: uma placa de pedra de 0,2 bloco de altura sobre a base inteira (`BlockEEDevice.java:21`), que não tapa a luz nem a face do vizinho.

- Dureza 1,5 (`:60-63`); resistência a explosão **0**: a dureza vem por variante e a classe não define resistência, e na 1.2.5 só `setStrength` a derivaria (`Block.java:452-459`).
- Só uma picareta, qualquer uma, o derruba como item; dropa a si mesmo.
- Um pistão não o move: na 1.2.5 ele tem entidade de bloco (`PistonBaseBlock.java:307`). Aqui não tem, porque não guarda nada: o que está na mesa é de quem a usa.
- Usar o bloco abre a tela. Dois jogadores no mesmo bloco veem cada um a sua energia.

## Mesa portátil e tomo

- `portable_transmutation_tablet` (pilha de 1): abre a mesma tela, sobre o mesmo estado, com o botão de uso, no ar ou num bloco, e com a tecla de função extra (`ItemTransTablet.java:13-42`). Não custa nada.
- `alchemical_tome` (pilha de 1): item simples, que a mesa reconhece.
- Receitas (`EEMaps.java:1080-1083, 1174-1181`): a mesa portátil leva quatro blocos de matéria escura nos cantos, quatro pedras nas bordas e a mesa no centro. O tomo tem duas formas espelhadas: pó de covalência baixo, médio e alto numa linha; estrela Omega, livro, estrela Omega; alto, médio e baixo. As duas estrelas têm de estar **cheias** e são gastas. São receitas comuns da bancada: um ingrediente do Fabric confere os pontos da estrela.

## Estado de cada jogador

Fica salvo com o mundo, por jogador (UUID): a energia latente, a trava, os itens aprendidos e se o tomo foi lido. Um item aprendido que uma versão futura do mod retire é esquecido, e o resto continua. O que está nos espaços **não** é salvo.

## Tela aberta

- A mesa se refaz ao abrir e depois de cada mudança num espaço.
- **Clique num resultado**: paga e entrega um item na mão.
- **Shift-clique num resultado**: um item por vez, até uma pilha, enquanto a energia paga e há lugar no inventário.
- **Shift-clique numa entrada ou no alvo**: vai para o inventário; o que não cabe fica no espaço.
- **Shift-clique no inventário**: vai para as entradas, nunca para o alvo nem para a queima, e só o que a trava aceita. O tomo não vai.
- **Peça recusada numa leitura**: cai no jogador, 0,5 bloco abaixo dos olhos, e pode ser pega depois de 1 tick (`TransTabletData.java:448-458`).
- **Algo novo aprendido**: a tela avisa durante 20 ticks.
- **A tela se fecha** se o jogador se afasta do bloco ou o bloco some; com a portátil, se ela sai das duas mãos.
- **Ao fechar**, o que está nas entradas e no alvo é jogado no mundo, à frente do jogador. A energia desses itens vai com eles: só a latente fica. Vale também para a desconexão e para a morte. Um jogador morto não clica mais na mesa, e o que ele tinha no cursor também cai no mundo.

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
- **O estado é por UUID**, não pelo nome do jogador (`EEBase.java:683-728`).
- **O que está nos espaços não é salvo.** O original salvava os espaços dentro da lista de conhecimento e perdia o primeiro ao recarregar (`TransTabletData.java:286-291, 307-336`). Aqui, parar o servidor ou desconectar joga os itens no mundo; se o servidor **cai** com a mesa aberta, os espaços 0 a 8 se perdem, como na bancada do jogo.
- **Os resultados são refeitos do zero ao abrir.** O original guardava os 16 resultados com a mesa fechada, com os lugares vazios que tivessem.
- **A mesa se refaz a cada mudança.** O original só relia as entradas a cada 10 ticks e ao fim de uma retirada (`mod_EE.java:174-178`, `SlotTransmute.java:54`): com o número velho, dava para tirar o lingote de ouro e ainda levar o ferro que ele pagava.
- **Shift-clique num resultado sem lugar no inventário não cobra.** O original cobra antes e apaga o que não cabe (`ContainerTransmutation.java:250-256`).
- **Shift-clique numa entrada com o inventário cheio não apaga a pilha.** O original esvazia o espaço (`ContainerTransmutation.java:194-197`).
- **Shift-clique no inventário com um item do outro tipo não faz nada.** O original o põe na entrada e logo o joga no chão.
- **Teclas que a 1.2.5 não tinha sobre um resultado são recusadas**: jogar fora (Q), trocar com a barra de atalho e juntar com clique duplo. O resultado se refaz a cada retirada, e o jogo repetiria o clique sem fim.
- **O aviso de aprendizado dura 20 ticks.** O original conta 60 quadros desenhados (`GuiTransmutation.java:36-45`), o que depende do computador: cerca de um segundo, estimado.
- **A tela confere a distância e a mão.** No original ela nunca se fecha sozinha (`ContainerTransmutation.java:166-168`).
