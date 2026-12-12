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

## Peças, melhorias e carcaças de máquina

Itens simples, empilham até 64, inclusive as três melhorias (o efeito delas nas máquinas fica com a especificação das máquinas). Na aba criativa, depois dos pós e lingotes, na ordem da tabela.

| Id | Nome | Observação |
|---|---|---|
| `good-old-times:electronic_circuit` | Electronic Circuit (Circuito Eletrônico) | peça de quase toda máquina |
| `good-old-times:advanced_circuit` | Advanced Circuit (Circuito Avançado) | |
| `good-old-times:advanced_alloy` | Advanced Alloy (Liga Avançada) | o compressor faz a partir do lingote de metal misto |
| `good-old-times:carbon_fibre` | Raw Carbon Fibre (Fibra de Carbono Bruta) | |
| `good-old-times:carbon_mesh` | Raw Carbon Mesh (Malha de Carbono Bruta) | |
| `good-old-times:carbon_plate` | Carbon Plate (Placa de Carbono) | |
| `good-old-times:coal_ball` | Coal Ball (Bola de Carvão) | |
| `good-old-times:compressed_coal_ball` | Compressed Coal Ball (Bola de Carvão Comprimida) | |
| `good-old-times:coal_chunk` | Coal Chunk (Pedaço de Carvão) | |
| `good-old-times:plantball` | Plantball (Bola de Plantas) | |
| `good-old-times:compressed_plants` | Compressed Plants (Plantas Comprimidas) | |
| `good-old-times:hydrated_coal` | H. Coal (Carvão H.) | |
| `good-old-times:scrap` | Scrap (Sucata) | |
| `good-old-times:uu_matter` | UU-Matter (Matéria UU) | raridade incomum (nome em amarelo) |
| `good-old-times:iridium_ore` | Iridium Ore (Minério de Irídio) | um item, não um bloco; raridade incomum |
| `good-old-times:overclocker_upgrade` | Overclocker Upgrade (Melhoria de Overclock) | |
| `good-old-times:transformer_upgrade` | Transformer Upgrade (Melhoria de Transformador) | |
| `good-old-times:energy_storage_upgrade` | Energy Storage Upgrade (Melhoria de Armazenamento de Energia) | |

As duas carcaças são blocos simples, sem bloco de entidade:

| Id | Tipo | Propriedades |
|---|---|---|
| `good-old-times:machine_block` | bloco + item | Machine Block (Bloco de Máquina): cor de mapa de metal, dureza 2, som de metal, qualquer picareta, solta a si mesmo |
| `good-old-times:advanced_machine_block` | bloco + item | Advanced Machine Block (Bloco de Máquina Avançado): os mesmos valores |

Resistência a explosão: em 1.2.5 as máquinas só definiam a dureza, e a resistência seguia dela; `strength(2)` sem segundo valor dá a mesma resistência na escala atual. Mineração: os dois estão em `minecraft:mineable/pickaxe`, sem exigência de nível.

## Células e latas

Itens que empilham até 64. Na aba criativa, depois das carcaças, na ordem da tabela.

| Id | Nome | Observação |
|---|---|---|
| `good-old-times:empty_cell` | Empty Cell (Célula Vazia) | recolhe água ou lava (abaixo) |
| `good-old-times:water_cell` | Water Cell (Célula de Água) | |
| `good-old-times:lava_cell` | Lava Cell (Célula de Lava) | |
| `good-old-times:hydrated_coal_cell` | H. Coal Cell (Célula de Carvão H.) | |
| `good-old-times:bio_cell` | Bio Cell (Célula Bio) | |
| `good-old-times:coalfuel_cell` | Coalfuel Cell (Célula de Combustível de Carvão) | |
| `good-old-times:biofuel_cell` | Biofuel Cell (Célula de Biocombustível) | |
| `good-old-times:electrolyzed_water_cell` | Electrolyzed Water Cell (Célula de Água Eletrolisada) | |
| `good-old-times:coolant_cell` | Coolant Cell (Célula de Refrigerante) | item simples aqui; o comportamento no reator fica com a especificação do reator |
| `good-old-times:tin_can` | Tin Can (Lata de Estanho) | |
| `good-old-times:filled_tin_can` | Filled Tin Can (Lata de Estanho Cheia) | comida (abaixo) |

### Célula vazia

Usada com o jogador olhando para um bloco de água ou de lava ao alcance da mão, a célula vazia recolhe o líquido quando três condições valem: o bloco é uma **fonte** (água ou lava corrente não serve), o jogador pode mudar aquele bloco, e a célula cheia cabe no inventário (numa pilha com espaço ou num espaço vazio, conferido antes de gastar a célula vazia). Então a fonte some, uma célula vazia é gasta e uma célula de água ou de lava vai para o inventário. A linha de visão só para em fontes: ela atravessa a água ou lava corrente e alcança a fonte que estiver atrás, e um líquido corrente sozinho nunca é recolhido. Não toca som, como em 1.2.5. No modo criativo a célula vazia não é gasta.

### Lata de estanho cheia

Comida de 2 pontos de fome com modificador de saturação 0,95, comida em 20 ticks. Ao terminar de comer, o jogador também recupera 2 pontos de vida e recebe uma lata vazia de volta; se o inventário não tiver espaço, a lata cai aos pés dele.
