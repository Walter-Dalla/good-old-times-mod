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

**Farinha de osso:** tenta crescer na hora, madura ou não, com qualquer luz. Se não há espaço, a muda também fica imatura, e no original a farinha não é gasta.

**Cor do cogumelo:** o que cresce sozinho é sempre marrom; o que cresce com farinha de osso é marrom ou vermelho, 1 chance em 2.

**Chão:** as três ficam de pé em húmus, solo de pântano ou micélio.

**Sobrevivência:** como toda planta da 1.2.5, a muda só fica onde há luz 8 ou mais no próprio bloco, ou céu aberto acima. Isso é conferido só quando um bloco vizinho muda, nunca no tique dela. Por isso o cogumelo de fazenda cresce numa caverna escura, mas cai como item se algo ao lado dele mudar. É assim no original e foi mantido por decisão do dono (2026-12-17).

## Diferenças e manias

- O húmus com a planta bem em cima não se gasta, a não ser que outra planta seja encontrada antes na varredura (casas a oeste, ou a do norte).
- Solo de pântano também segura as mudas: no original ele e o húmus são o mesmo bloco, e só o número dele é comparado. O plantador só planta sobre húmus; o caso aparece se o jogador troca o chão de uma muda já plantada.
