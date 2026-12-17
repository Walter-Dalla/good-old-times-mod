# Forestry: moinhos (silvicultor, fazedor de chuva e moinho de seiva)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`TileMill.java`, `ForestryCore.java` e, em `cultivation/`, `Mill.java`, `MillGrower.java`, `MillForester.java`, `MillRainmaker.java`, `MillTreetap.java` e `OvergrowthTyped.java`), com a madeira de seringueira do IndustrialCraft 2 1.95b (`BlockRubWood.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.cultivation`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A varredura da área (`AreaCursor`) está em `forestry-cultivo.md`.

## O giro

Código: `MillRule`.

Os três moinhos são armados, giram algumas voltas e disparam o seu efeito. O moinho guarda a carga (0 parado, de 1 a 7 armado), quanto da volta já foi feito, a metade da volta em que está e a velocidade.

1. **Armar** põe a carga em 1 e define a velocidade.
2. A cada atualização a volta avança pela velocidade. Ao passar da **metade** da volta, a carga sobe 1, até 7.
3. Ao passar do **fim** da volta, ela recomeça. Se a carga já é 7, o moinho **dispara** e a carga volta a 0.
4. Com carga 0, uma volta que ficou pela metade vai até o fim, sem disparar, e o moinho para.

São **duas atualizações por tique do jogo**, como no original. Do armar ao disparar:

| Moinho | Velocidade | Atualizações | Tiques | Tempo |
|---|---|---|---|---|
| silvicultor | 0,01 | 606 | 303 | 15,2 s |
| fazedor de chuva, carga de iodo | 0,01 | 606 | 303 | 15,2 s |
| fazedor de chuva, carga de dissipação | 0,02 | 306 | 153 | 7,7 s |
| moinho de seiva | 0,025 | 246 | 123 | 6,2 s |

Os números saem da soma passo a passo em ponto flutuante, não de uma divisão.
