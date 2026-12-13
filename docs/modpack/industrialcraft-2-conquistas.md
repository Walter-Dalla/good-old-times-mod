# IndustrialCraft 2: conquistas

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/` (a lista das conquistas e os pontos do código que concedem as especiais). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado: títulos e descrições são novos, nos dois idiomas.

Código: os arquivos das conquistas são escritos pelo datagen (`Ic2AdvancementsData`, provedor "IndustrialCraft 2 advancements"); `Ic2Advancements.award(jogador, nome)` concede o critério `done` de `good-old-times:ic2/<nome>` e não faz nada quando a conquista não existe.

## Aba

O 1.95b tinha uma página própria de conquistas, "IndustrialCraft 2", com 30 conquistas. A página de conquistas da 1.2.5 não existe mais: aqui elas viram **avanços** numa aba própria, "IndustrialCraft 2". A aba nasce de uma conquista raiz, `good-old-times:ic2/root` (ícone: bloco de máquina; fundo: a textura do bloco de máquina), concedida a todo jogador no primeiro tique, sem aviso nem mensagem no chat: a aba aparece desde o começo, como a página do original.

Ficam **29**: a do diamante industrial ("buildCoalDiamond", fazer o pedaço de carvão) não existe neste mod, que não recria o diamante industrial.

Três conquistas do original pendiam de conquistas do jogo (pegar madeira, fazer uma picareta melhor, fundir ferro); aqui elas pendem da raiz da aba.

## Como se ganha

- **Por item** (23): o 1.95b dava a conquista ao tirar o item da bancada, ao tirar o item da fornalha ou ao apanhar o item do chão (e a da resina ao tirar resina com a torneira). Aqui a conquista vem quando o item entra no inventário, por qualquer caminho: isso cobre a bancada, a fornalha (e as máquinas) e a coleta. Moldura comum (tarefa), com aviso e mensagem no chat.
- **Especiais** (6): o 1.95b as marcava como desafio. Aqui têm moldura de desafio, ficam **ocultas** até serem ganhas e têm um único critério, `done`, que nenhum gatilho do jogo cumpre: só o código do mod as concede, por `Ic2Advancements.award`, no ponto descrito na tabela.

## Tabela

Na ordem do original. Id = `good-old-times:ic2/<id>`.

| Original | Id | Pai | Ícone | Título (en / pt) | Descrição (en / pt) | Como se ganha |
|---|---|---|---|---|---|---|
| acquireResin | `acquire_resin` | `root` | `sticky_resin` | Rubber Harvest / Colheita de borracha | Get sticky resin from a rubber tree / Consiga resina pegajosa de uma seringueira | ter `sticky_resin` |
| mineOre | `mine_ore` | `root` | `minecraft:copper_ore` | Fresh Ores / Minérios novos | Dig up copper, tin or uranium ore / Extraia minério de cobre, estanho ou urânio | ter um de `minecraft:copper_ore`, `minecraft:deepslate_copper_ore`, `minecraft:raw_copper`, `tin_ore`, `uranium_drop` |
| acquireRefinedIron | `acquire_refined_iron` | `root` | `refined_iron_ingot` | Purer Metal / Metal mais puro | Get a refined iron ingot / Consiga um lingote de ferro refinado | ter `refined_iron_ingot` |
| buildCable | `build_cable` | `acquire_refined_iron` | `copper_cable` | Wired Up / Fiação pronta | Craft insulated copper cable / Fabrique cabo de cobre isolado | ter `copper_cable` |
| buildGenerator | `build_generator` | `build_cable` | `ic2_generator` | First Spark / Primeira faísca | Craft a generator / Fabrique um gerador | ter `ic2_generator` |
| buildMacerator | `build_macerator` | `build_generator` | `macerator` | Grind It Down / Tudo em pó | Craft a macerator / Fabrique um macerador | ter `macerator` |
| buildElecFurnace | `build_elec_furnace` | `build_generator` | `electric_furnace` | Fireless Smelting / Fundição sem fogo | Craft an electric furnace / Fabrique um forno elétrico | ter `electric_furnace` |
| buildIndFurnace | `build_ind_furnace` | `build_elec_furnace` | `induction_furnace` | Full Throttle / A todo vapor | Craft an induction furnace / Fabrique um forno de indução | ter `induction_furnace` |
| buildCompressor | `build_compressor` | `build_generator` | `compressor` | Under Pressure / Sob pressão | Craft a compressor / Fabrique um compressor | ter `compressor` |
| compressUranium | `compress_uranium` | `build_compressor` | `uranium_ingot` | Glowing Ingot / Lingote brilhante | Get a uranium ingot / Consiga um lingote de urânio | ter `uranium_ingot` |
| dieFromOwnNuke | `die_from_own_nuke` | `compress_uranium` | `nuke` | Own Goal / Gol contra | Get blown up by a nuke of your own / Morra na explosão de uma bomba nuclear que você colocou | especial: o jogador que colocou a bomba nuclear morre na explosão dela (`Ic2Explosives`) |
| buildExtractor | `build_extractor` | `build_generator` | `extractor` | Sap Squeezer / Espremedor de seiva | Craft an extractor / Fabrique um extrator | ter `extractor` |
| buildBatBox | `build_bat_box` | `build_generator` | `batbox` | Battery Bank / Banco de baterias | Craft a BatBox / Fabrique uma BatBox | ter `batbox` |
| buildDrill | `build_drill` | `build_bat_box` | `mining_drill` | Bore Hole / Furo fundo | Craft a mining drill / Fabrique uma furadeira | ter `mining_drill` |
| buildDDrill | `build_d_drill` | `build_drill` | `diamond_drill` | Diamond Tipped / Ponta de diamante | Craft a diamond drill / Fabrique uma furadeira de diamante | ter `diamond_drill` |
| buildChainsaw | `build_chainsaw` | `build_bat_box` | `chainsaw` | Timber! / Madeira! | Craft a chainsaw / Fabrique uma motosserra | ter `chainsaw` |
| killCreeperChainsaw | `kill_creeper_chainsaw` | `build_chainsaw` | `chainsaw` | Defused / Desarmado | Cut down a creeper with a chainsaw / Abata um creeper com uma motosserra | especial: um golpe de motosserra de um jogador deixa um creeper morto, com ou sem carga para o golpe forte (`ChainsawItem`) |
| buildMFE | `build_mfe` | `build_bat_box` | `mfe` | More Storage / Mais estoque | Craft an MFE / Fabrique um MFE | ter `mfe` |
| buildMassFab | `build_mass_fab` | `build_bat_box` | `mass_fabricator` | Matter Maker / Fábrica de matéria | Craft a mass fabricator / Fabrique um fabricador de massa | ter `mass_fabricator` |
| acquireMatter | `acquire_matter` | `build_mass_fab` | `uu_matter` | Raw Matter / Matéria-prima | Get some UU-Matter / Consiga matéria UU | ter `uu_matter` |
| buildQArmor | `build_q_armor` | `acquire_matter` | `quantum_chestplate` | Quantum Leap / Salto quântico | Get a piece of the quantum suit / Consiga uma peça do traje quântico | ter uma de `quantum_helmet`, `quantum_chestplate`, `quantum_leggings`, `quantum_boots` |
| starveWithQHelmet | `starve_with_q_helmet` | `build_q_armor` | `quantum_helmet` | Empty Battery, Empty Belly / Bateria vazia, barriga vazia | Go hungry in a quantum helmet with no charge left to feed you / Passe fome com um capacete quântico sem carga para alimentar você | especial: a cada tique do capacete quântico vestido, depois de dar ar e comida, ele tem menos de 10 000 EU (o custo de alimentar) e a fome do jogador está em 0 (`QuantumArmorItem`); não precisa morrer |
| buildMiningLaser | `build_mining_laser` | `build_mfe` | `mining_laser` | Pew Pew / Raio de mineração | Craft a mining laser / Fabrique um laser de mineração | ter `mining_laser` |
| killDragonMiningLaser | `kill_dragon_mining_laser` | `build_mining_laser` | `mining_laser` | Dragon Slicer / Fatiador de dragão | Finish off the ender dragon with a mining laser / Abata o dragão do Fim com um laser de mineração | especial: o dano de um feixe de laser disparado por um jogador acerta o dragão (ou uma parte dele) e o deixa morto (`MiningLaserEntity`) |
| buildMFS | `build_mfs` | `build_mfe` | `mfsu` | Overkill Storage / Estoque de sobra | Craft an MFSU / Fabrique um MFSU | ter `mfsu` |
| buildTeleporter | `build_teleporter` | `build_mfs` | `teleporter` | Beam Me Up / Me tira daqui | Craft a teleporter / Fabrique um teletransportador | ter `teleporter` |
| teleportFarAway | `teleport_far_away` | `build_teleporter` | `teleporter` | Long Distance / Longa distância | Teleport 1000 blocks or more / Teletransporte-se por 1000 blocos ou mais | especial: um jogador é levado por um teletransportador a 1000 blocos ou mais (`TeleporterBlockEntity`) |
| buildTerraformer | `build_terraformer` | `build_mfs` | `terraformer` | World Shaper / Moldador de mundos | Craft a terraformer / Fabrique um terraformador | ter `terraformer` |
| terraformEndCultivation | `terraform_end_cultivation` | `build_terraformer` | `cultivation_blueprint` | Garden at the End / Jardim no Fim | Put a cultivation blueprint into a terraformer in the End / Ponha uma planta de cultivo num terraformador no Fim | especial: o jogador põe a planta de cultivo num terraformador no Fim (`TerraformerBlueprintItem`); não depende dos acertos do terraformador nem de quem está por perto |

A conquista da raiz: título "IndustrialCraft 2" nos dois idiomas, descrição "Machines, cables and EU" / "Máquinas, cabos e EU".

Ids sem prefixo de espaço de nomes na tabela são `good-old-times:`. As chaves de texto são `advancements.good-old-times.ic2.<id>.title` e `.description`, em `en_us.json` e `pt_br.json`.
