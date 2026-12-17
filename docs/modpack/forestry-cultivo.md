# Forestry: cultivo (húmus, mudas de fazenda, varredura e saída das máquinas)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`BlockSoil.java`, `utils/BlockUtil.java` e, em `cultivation/`, `BlockFirSapling.java`, `WorldGenFirTrees.java`, `WorldGenRubberTrees.java`, `WorldGenBigMushroom.java`, `harvesters/Harvester.java`, `planters/Planter.java`, `MillGrower.java` e `MillTreetap.java`), com as regras de planta do Minecraft 1.2.5 (`PlantBlock.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.cultivation`, em Java puro (sem classe do jogo), testado sem abrir o jogo. Cada regra lê o mundo por uma interface pequena e recebe o sorteio de fora.

## Húmus

Código: `HumusRule`.

O húmus (`humus`) é o solo das fazendas e se gasta com o uso. Ele guarda um grau, de 0 (novo) a 2. A cada tique aleatório:

1. Olha os 9 blocos (3 × 3) da camada logo acima, de oeste para leste e, em cada coluna, de norte para sul.
2. O **primeiro** tronco, muda do jogo ou muda de fazenda encontrado decide sozinho. Se ele está bem em cima do húmus, nada muda. Se está em outra das 9 casas, há 1 chance em 70 de o grau subir 1.
3. Sem nenhum deles, nada muda.

Passando do grau 2, isto é, no terceiro desgaste, o húmus vira areia.

Exemplo: com um tronco na casa noroeste e uma muda bem em cima, o tronco é encontrado antes, e o húmus pode se gastar. Com a muda em cima e o tronco na casa sudeste, a muda é encontrada antes e protege.

A madeira e a muda de seringueira do IC2 não contam, só a muda de seringueira de fazenda.

## Mudas de fazenda

Código: `GermlingRule`.

São três blocos sem item: o plantador os coloca no lugar da muda ou do cogumelo que gastou.

| Muda | Luz no bloco de cima | Chance por tique aleatório | Ao quebrar dá |
|---|---|---|---|
| Muda de Fazenda (`sapling_germling`) | 9 ou mais | 1 em 15 | uma muda de carvalho |
| Muda de Seringueira de Fazenda (`rubber_germling`) | 9 ou mais | 1 em 8 | uma muda de seringueira |
| Cogumelo de Fazenda (`mushroom_germling`) | 7 ou menos | 1 em 10 | um cogumelo marrom ou um vermelho, 1 chance em 2 |

**Crescimento:** o primeiro sorteio certo deixa a muda madura; o seguinte a faz crescer. Se não há espaço, ela **volta a ser imatura** e precisa de dois sorteios certos de novo.

**Farinha de osso:** tenta crescer na hora, madura ou não, com qualquer luz. Se não há espaço, a muda também fica imatura, e a farinha não é gasta, como no original.

**Cor do cogumelo:** o que cresce sozinho é sempre marrom; o que cresce com farinha de osso é marrom ou vermelho, 1 chance em 2.

**Chão:** as três ficam de pé em húmus, solo de pântano ou micélio.

**Sobrevivência:** como toda planta da 1.2.5, a muda só fica onde há luz 8 ou mais no próprio bloco, ou céu aberto acima. Isso é conferido só quando um bloco vizinho muda, nunca no tique dela. Por isso o cogumelo de fazenda cresce numa caverna escura, mas cai como item se algo ao lado dele mudar. É assim no original e foi mantido por decisão do dono (2026-12-17).

## Árvores e cogumelos de fazenda

Código: `FarmTrees`. Cada gerador responde que não há espaço, ou a lista dos blocos a escrever.

**Árvore de fazenda** (da muda de fazenda):

- **Tronco:** 4 blocos mais um sorteio de 0 a 2, ou seja, de 4 a 6, de carvalho. Ele começa na casa da muda.
- **Folhas:** quatro camadas, contadas do topo do tronco. As duas de baixo são de 5 × 5, a do último bloco do tronco e a de cima dele são de 3 × 3. Cada canto de cada camada nasce com 1 chance em 2, menos os da camada mais alta, que nunca nascem.
- **Espaço:** só pode haver ar ou folhas (as quatro da 1.2.5: carvalho, pinheiro, bétula e selva) em volta do tronco: nada é conferido ao redor da casa da muda; depois, 3 × 3 por camada; e 5 × 5 nas três camadas mais altas, até uma acima das folhas. Tudo tem de caber no mundo.
- **Chão:** húmus ou solo de pântano, que vira areia.

**Seringueira de fazenda** (da muda de seringueira de fazenda): a mesma forma, com madeira e folhas de seringueira, e só as folhas de seringueira contam como espaço livre. Cada bloco do tronco, de baixo para cima, sorteia de 0 a 99 e ganha um furo de resina se o número é no máximo o limite, que começa em 25 e cai 10 a cada furo:

| Furo | Limite | Chance por bloco |
|---|---|---|
| primeiro | 25 | 26 % |
| segundo | 15 | 16 % |
| terceiro | 5 | 6 % |
| quarto | nenhum | nunca |

O furo nasce cheio, num dos quatro lados sorteado. **Os outros blocos do tronco são madeira sem resina** (`none`), como a que o jogador coloca, e não a madeira natural das seringueiras do mundo.

**Cogumelo de fazenda** (do cogumelo de fazenda plantado): um talo de 2 blocos e um chapéu de 3 × 3 em cima dele. O vermelho tem ainda um anel de 8 blocos em volta do segundo bloco do talo. A pele do chapéu fica em cima e nos lados de fora.

- **Espaço:** só ar ou folhas (as mesmas quatro) no quadrado de 7 × 7 das três camadas acima da base. Na camada da base só conta a própria casa. Por isso dois cogumelos de fazenda precisam de distância, mas blocos ao redor do pé não atrapalham.
- **Chão:** só micélio, que vira terra.

## Varredura da área

Código: `AreaCursor`. Os colhedores, o silvicultor e o moinho de seiva percorrem a área do mesmo jeito.

O cursor começa no canto (0, 0, 0) da área e anda primeiro em z, depois em x, depois em y, isto é, camada por camada, de baixo para cima. A máquina **avança o cursor antes de olhar**. Depois da última casa, a área é dada como terminada: x e z voltam a 0 e y fica no topo. Só então o cursor volta ao começo.

Por isso, em cada passada:

- o canto de início nunca é olhado;
- o canto (0, topo, 0) é olhado duas vezes, a segunda quando a área termina;
- o número de olhadas é igual ao número de casas da área: 5733 numa de 21 × 13 × 21.

São salvos a posição (x, y, z) e o aviso de área terminada.

## Saída

Código: `FarmOutputRule`, uma regra só para plantadores (o que eles desenterram) e colhedores. Vale por pilha:

1. **Com um cano de itens em qualquer das seis faces**, a pilha só pode sair por canos. Cada unidade sai sozinha, por um cano sorteado entre os que servem para ela:

   | O que sai | Canos que servem |
   |---|---|
   | entulho do plantador | os quatro lados |
   | lenhador e colhedor de seringueiras: mudas, frutas e resina recolhidas do chão | em cima e embaixo |
   | lenhador e colhedor de seringueiras: o que foi cortado | os quatro lados |
   | os outros colhedores: tudo | as seis faces |

   Se nenhum cano em volta serve, a pilha fica na máquina. **Nenhum inventário é usado**, mesmo que haja um baú ao lado.
2. **Sem nenhum cano**, a pilha vai inteira para o primeiro inventário que a aceite, na ordem oeste, leste, norte e sul. O que não couber vai para o seguinte. Em cima e embaixo, nunca. Aqui a separação por faces não vale: o lenhador entrega as mudas a um baú ao lado dele.
3. Um vizinho que recebe MJ (outra máquina, um plantador) não conta como inventário.

## Diferenças e manias

- O húmus com a planta bem em cima não se gasta, a não ser que outra planta seja encontrada antes na varredura (casas a oeste, ou a do norte).
- A azaleia está na lista de mudas do jogo atual, mas é um arbusto: não gasta o húmus, como não é plantada nem cortada pelas fazendas.
- Solo de pântano também segura as mudas: no original ele e o húmus são o mesmo bloco, e só o número dele é comparado. O plantador só planta sobre húmus; o caso aparece se o jogador troca o chão de uma muda já plantada.
- Pelo mesmo motivo, as duas árvores crescem sobre solo de pântano, que vira areia. Já o cogumelo de fazenda fica de pé em húmus e em solo de pântano, mas só cresce sobre micélio.
- A conferência de espaço da árvore é menor que a copa: nas duas camadas largas de folhas, só o 3 × 3 do meio é conferido. No que sobra em volta, as folhas tomam o lugar de qualquer bloco que não seja um cubo opaco inteiro (uma tocha, um vidro, um baú).
- Folhas que já estavam na copa da árvore ou no chapéu do cogumelo ficam como estavam. No caso do cogumelo, uma folha no segundo bloco do talo também fica no lugar dele.
- As folhas das madeiras que não existiam na 1.2.5 (acácia, cerejeira e outras) contam como obstáculo.
- O original esquecia a posição da varredura ao recarregar o mundo e recomeçava do canto. Aqui ela é salva, e a máquina continua de onde parou (regra do dono, 2026-12-15).
- Os canos do original nunca recusavam um item. Aqui um cano pode recusar, e então o que falta da pilha espera na máquina.
- A farinha de osso que faz a muda crescer mostra as partículas verdes do jogo atual; a 1.2.5 não mostrava nenhuma. Um ejetor não usa farinha de osso numa muda de fazenda, como na 1.2.5.
