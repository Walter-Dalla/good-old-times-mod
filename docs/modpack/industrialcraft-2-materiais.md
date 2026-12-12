# IndustrialCraft 2: materiais

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: registro em `com.goodoldtimes.ic2.Ic2Materials`; dados (etiquetas, receitas de fornalha, modelos) em `Ic2MaterialsData`, no datagen do cliente; texturas em `tools/textures/ic2_materials.py`. Os ids são os nomes da 1.2.5 e ficam na tabela `### IC2: materiais` de `ids.md`. As receitas de bancada destes itens chegam com a onda das receitas (`Ic2CraftingData`), quando todo ingrediente existir.

## Pós e lingotes

Itens simples, empilham até 64. Na aba criativa, nesta ordem, depois dos cabos.

| Id | Nome | De onde vem em 1.2.5 |
|---|---|---|
| `good-old-times:coal_dust` | Coal Dust (Pó de Carvão) | macerador (carvão); secando o pó de carvão hidratado na fornalha |
| `good-old-times:iron_dust` | Iron Dust (Pó de Ferro) | macerador (minério de ferro dá dois; lingote de ferro ou de ferro refinado dá um); bancada, duas pitadas de pó de ferro |
| `good-old-times:gold_dust` | Gold Dust (Pó de Ouro) | macerador (minério de ouro dá dois; lingote dá um) |
| `good-old-times:copper_dust` | Copper Dust (Pó de Cobre) | macerador (minério de cobre dá dois; lingote dá um) |
| `good-old-times:tin_dust` | Tin Dust (Pó de Estanho) | macerador (minério de estanho dá dois; lingote dá um) |
| `good-old-times:bronze_dust` | Bronze Dust (Pó de Bronze) | bancada, três pós de cobre e um de estanho dão dois |
| `good-old-times:silver_dust` | Silver Dust (Pó de Prata) | macerador (minério de prata dá dois; lingote dá um; os dois vinham de outro mod) |
| `good-old-times:clay_dust` | Clay Dust (Pó de Argila) | macerador (um bloco de argila dá dois) |
| `good-old-times:small_iron_dust` | Small Pile of Iron Dust (Pitada de Pó de Ferro) | bancada, pós de cobre e de estanho alternados |
| `good-old-times:hydrated_coal_dust` | Hydrated Coal Dust (Pó de Carvão Hidratado) | bancada, pó de carvão com água (balde ou célula) |
| `good-old-times:refined_iron_ingot` | Refined Iron (Ferro Refinado) | fornalha, a partir do lingote de ferro; bancada, um bloco de máquina desfeito dá oito |
| `good-old-times:mixed_metal_ingot` | Mixed Metal Ingot (Lingote de Metal Misto) | bancada, uma fileira de três lingotes de ferro refinado, uma de bronze e uma de estanho dão dois |
| `good-old-times:uranium_ingot` | Refined Uranium (Urânio Refinado) | compressor (minério de urânio ou o urânio que ele solta) |

### Receitas de fornalha

Cada uma na fornalha (200 ticks) e no alto-forno (100 ticks), sem experiência, salvo o pó de carvão hidratado, que só seca na fornalha. Os ids seguem a forma das receitas de estanho: `<resultado>_from_smelting_<entrada>` e `<resultado>_from_blasting_<entrada>`.

| Entrada | Resultado |
|---|---|
| lingote de ferro do jogo | `refined_iron_ingot` |
| `iron_dust` | lingote de ferro do jogo |
| `gold_dust` | lingote de ouro do jogo |
| `copper_dust` | lingote de cobre do jogo |
| `tin_dust` | `tin_ingot` |
| `bronze_dust` | `bronze_ingot` |
| `silver_dust` | `silver_ingot` |
| `hydrated_coal_dust` (só fornalha) | `coal_dust` |

Em 1.2.5 o pó de prata só virava lingote quando outro mod do modpack registrava um lingote de prata; aqui o lingote é o do núcleo (`good-old-times:silver_ingot`). O alto-forno e a experiência não existiam em 1.2.5; o alto-forno leva a metade do tempo, como no jogo, e a experiência fica em zero.

### Etiquetas comuns

| Etiqueta | Itens |
|---|---|
| `c:dusts/coal`, `c:dusts/iron`, `c:dusts/gold`, `c:dusts/copper`, `c:dusts/tin`, `c:dusts/bronze`, `c:dusts/silver`, `c:dusts/clay` | o pó de mesmo nome |
| `c:dusts` | os oito pós acima |
| `c:ingots/refined_iron` | ferro refinado |
| `c:ingots/uranium` | urânio refinado |
| `c:ingots` | ferro refinado e urânio refinado, além dos lingotes do núcleo |
