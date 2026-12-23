# IndustrialCraft 2: sons

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/`. Este documento diz, arquivo por arquivo, quais sons do original o mod tem e por que os outros ficaram de fora. Quando cada som toca está no documento da área: `industrialcraft-2-ferramentas.md`, `industrialcraft-2-armaduras.md`, `industrialcraft-2-itens.md`, `industrialcraft-2-maquinas.md`, `industrialcraft-2-geradores.md`, `industrialcraft-2-aparelhos.md` e `industrialcraft-2-reator.md`.

O jar do IC2 traz **62** arquivos de som, em `ic2/sounds/`. O mod tem **49**, em `src/main/resources/assets/good-old-times/sounds/ic2/`, todos iguais byte a byte aos do original. Os **13** que faltam não são tocados por nenhum código do modpack: nada falta copiar.

As listas saem de `python3 -I tools/extract/ic2-sounds.py [--reference <pasta>]`, que casa os arquivos pelo conteúdo e procura cada nome em todo o código descompilado do modpack. Nenhum par ficou "a conferir".

## Só no original (13)

Nenhuma classe do modpack cita estes arquivos. As classes da coluna são as do IC2 que poderiam tocá-los.

| Arquivo do original | Por que não entra |
|---|---|
| `Machines/Electro Furnace/ElectroFurnaceStart.ogg` | O forno elétrico (`TileEntityElecFurnace`) toca só o laço, `ElectroFurnaceLoop`, e nenhum som de corte. |
| `Machines/Electro Furnace/ElectroFurnaceStop.ogg` | O forno elétrico (`TileEntityElecFurnace`) toca só o laço, `ElectroFurnaceLoop`, e nenhum som de corte. |
| `Machines/ElectrolyzerLoop.ogg` | O eletrolisador (`TileEntityElectrolyzer`) não toca som. |
| `Machines/ForcefieldLoop.ogg` | Não existe campo de força na 1.95b: nenhum bloco, item ou classe. |
| `Machines/Induction Furnace/InductionLoop.ogg` | O forno de indução (`TileEntityInduction`) não toca som: só tem um contador de som que nada lê. |
| `Machines/Induction Furnace/InductionStart.ogg` | O forno de indução (`TileEntityInduction`) não toca som: só tem um contador de som que nada lê. |
| `Machines/Induction Furnace/InductionStop.ogg` | O forno de indução (`TileEntityInduction`) não toca som: só tem um contador de som que nada lê. |
| `Machines/IronFurnaceOp.ogg` | O forno de ferro (`TileEntityIronFurnace`) não toca som. |
| `Machines/MachineOverload.ogg` | Nenhuma máquina toca som de sobrecarga; a explosão por tensão alta usa o som de explosão do jogo. |
| `Machines/MagnetizerLoop.ogg` | O magnetizador (`TileEntityMagnetizer`) não toca som. |
| `Tools/Jetpack/JetpackFire.ogg` | O jetpack (`ItemArmorJetpack`) toca só o laço, `JetpackLoop`. |
| `Tools/NukeExplosion.ogg` | A bomba nuclear explode com o som de explosão do jogo (`ExplosionIC2`). |
| `Tools/RubberTrampoline.ogg` | A folha de borracha (`BlockRubberSheet`) só tem o som de lã de um bloco comum; o pulo é calado. |

## Nos dois (49)

"Quem toca" são as classes do original que citam o arquivo; `mod_IC2AdvancedMachines` é o Advanced Machines, que usa os sons do IC2. Os 11 arquivos sem classe também eram calados na 1.95b, e o mod os toca por decisão do dono do projeto (`README.md` § Regra de uso do material original). O código da furadeira, do sabre nano e da bateria descartável pede sons por nomes curtos do jogo (`drillOne`, `nanosabreSwing`, `battery`), para os quais o modpack não traz arquivo nenhum.

| Arquivo do original | Nosso arquivo | Quem toca no original |
|---|---|---|
| `Generators/GeneratorLoop.ogg` | `generator_loop.ogg` | `TileEntityGenerator` |
| `Generators/GeothermalLoop.ogg` | `geothermal_loop.ogg` | `TileEntityGeoGenerator` |
| `Generators/MassFabricator/MassFabLoop.ogg` | `mass_fab_loop.ogg` | `TileEntityMatter` |
| `Generators/MassFabricator/MassFabScrapSolo.ogg` | `mass_fab_scrap_solo.ogg` | `TileEntityMatter` |
| `Generators/NuclearReactor/GeigerHighEU.ogg` | `geiger_high_eu.ogg` | `TileEntityNuclearReactor` |
| `Generators/NuclearReactor/GeigerLowEU.ogg` | `geiger_low_eu.ogg` | `TileEntityNuclearReactor` |
| `Generators/NuclearReactor/GeigerMedEU.ogg` | `geiger_med_eu.ogg` | `TileEntityNuclearReactor` |
| `Generators/NuclearReactor/NuclearReactorLoop.ogg` | `nuclear_reactor_loop.ogg` | `TileEntityNuclearReactor` |
| `Generators/WatermillLoop.ogg` | `watermill_loop.ogg` | `TileEntityWaterGenerator` |
| `Generators/WindGenLoop.ogg` | `wind_gen_loop.ogg` | `TileEntityWindGenerator` |
| `Machines/CompressorOp.ogg` | `compressor_op.ogg` | `TileEntityCompressor`, `mod_IC2AdvancedMachines` |
| `Machines/Electro Furnace/ElectroFurnaceLoop.ogg` | `electro_furnace_loop.ogg` | `TileEntityElecFurnace` |
| `Machines/ExtractorOp.ogg` | `extractor_op.ogg` | `TileEntityExtractor`, `mod_IC2AdvancedMachines` |
| `Machines/InterruptOne.ogg` | `interrupt_one.ogg` | `TileEntityCompressor`, `TileEntityExtractor`, `TileEntityMacerator`, `TileEntityRecycler`, `mod_IC2AdvancedMachines` |
| `Machines/MaceratorOp.ogg` | `macerator_op.ogg` | `TileEntityMacerator`, `mod_IC2AdvancedMachines` |
| `Machines/MinerOp.ogg` | `miner_op.ogg` | `TileEntityMiner` |
| `Machines/PumpOp.ogg` | `pump_op.ogg` | `TileEntityPump` |
| `Machines/RecyclerOp.ogg` | `recycler_op.ogg` | `TileEntityRecycler` |
| `Machines/Teleporter/TeleChargedLoop.ogg` | `tele_charged_loop.ogg` | `TileEntityTeleporter` |
| `Machines/Teleporter/TeleUse.ogg` | `tele_use.ogg` | `TileEntityTeleporter` |
| `Machines/o-mat.ogg` | `o_mat.ogg` | `TileEntityTradeOMat` |
| `Terraformers/TerraformerGenericloop.ogg` | `terraformer_loop.ogg` | `TileEntityTerra` |
| `Tools/BatteryUse.ogg` | `battery_use.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Chainsaw/ChainsawIdle.ogg` | `chainsaw_idle.ogg` | `ItemElectricToolChainsaw` |
| `Tools/Chainsaw/ChainsawStop.ogg` | `chainsaw_stop.ogg` | `ItemElectricToolChainsaw` |
| `Tools/Chainsaw/ChainsawUseOne.ogg` | `chainsaw_use_one.ogg` | `ItemElectricToolChainsaw` |
| `Tools/Chainsaw/ChainsawUseTwo.ogg` | `chainsaw_use_two.ogg` | `ItemElectricToolChainsaw` |
| `Tools/Drill/DrillHard.ogg` | `drill_hard.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Drill/DrillSoft.ogg` | `drill_soft.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Drill/DrillUseLoop.ogg` | `drill_use_loop.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/InsulationCutters.ogg` | `insulation_cutters.ogg` | `ItemToolCutter` |
| `Tools/Jetpack/JetpackLoop.ogg` | `jetpack_loop.ogg` | `ItemArmorJetpack` |
| `Tools/MiningLaser/MiningLaser.ogg` | `mining_laser.ogg` | `ItemToolMiningLaser` |
| `Tools/MiningLaser/MiningLaserExplosive.ogg` | `mining_laser_explosive.ogg` | `ItemToolMiningLaser` |
| `Tools/MiningLaser/MiningLaserLongRange.ogg` | `mining_laser_long_range.ogg` | `ItemToolMiningLaser` |
| `Tools/MiningLaser/MiningLaserLowFocus.ogg` | `mining_laser_low_focus.ogg` | `ItemToolMiningLaser` |
| `Tools/MiningLaser/MiningLaserScatter.ogg` | `mining_laser_scatter.ogg` | `ItemToolMiningLaser` |
| `Tools/Nanosabre/NanosabreIdle.ogg` | `nanosabre_idle.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Nanosabre/NanosabrePowerup.ogg` | `nanosabre_powerup.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Nanosabre/NanosabreSwing1.ogg` | `nanosabre_swing1.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Nanosabre/NanosabreSwing2.ogg` | `nanosabre_swing2.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Nanosabre/NanosabreSwing3.ogg` | `nanosabre_swing3.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/ODScanner.ogg` | `od_scanner.ogg` | `ItemScanner` |
| `Tools/Painter.ogg` | `painter.ogg` | `ItemToolPainter` |
| `Tools/QuantumSuit/HelmetLoop.ogg` | `quantum_helmet_loop.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/QuantumSuit/QuantumsuitBoots.ogg` | `quantum_boots.ogg` | nenhum: o momento é escolha deste projeto |
| `Tools/Treetap.ogg` | `treetap.ogg` | `ItemTreetap` |
| `Tools/dynamiteomote.ogg` | `dynamite_remote.ogg` | `ItemRemote` |
| `Tools/wrench.ogg` | `wrench.ogg` | `ItemToolWrench` |

## Só no mod (0)

Nenhum.

## Outros mods

Dos outros mods a recriar, só três trazem arquivos de som: o MusicBox (3, já no mod), o Portal Gun (já no mod, ver `portal-gun.md`) e o Equivalent Exchange 2 (15, dentro do jar; ainda não estão no mod).
