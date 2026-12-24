---
aliases: [forestry, motor a turfa, motor a biogás, motor elétrico, biogerador, turfa, terra de pântano, fermentador, alambique, engarrafadora, tanque de chuva, carpinteira, umidificador, centrífuga, espremedor, lata, cápsula, óleo de sementes, suco de maçã, hidromel, plantador, colhedor, arboreto, lenhador, colheitadeira, turfeira, silvicultor, fazedor de chuva, moinho de seiva, húmus, muda de fazenda, abelha, rainha, princesa, zangão, apiário, colmeia, favo, coletor, genoma, mutação, mochila, caixa, hidromel curativo, infusor, kit, gatilho, bolsa do apicultor, antídoto, analisador de abelhas, localizador de habitat, armadura do apicultor, catalisador, kit de ferramenta, gatilho do Forestry]
---

# Forestry

Parte 1 de 5 (forestry-core): motores a turfa, a biogás e elétrico, biogerador, terra de pântano, fluidos e recursos. Spec: `docs/modpack/forestry.md`, `docs/modpack/forestry-energia.md`.

Parte 2 de 5 (forestry-factory): oito máquinas de processamento a MJ, cinco líquidos, latas e cápsulas, receitas de máquina como dados. Spec: `docs/modpack/forestry-liquidos.md`, `docs/modpack/forestry-fermentacao.md`, `docs/modpack/forestry-oficina.md`.

Parte 3 de 5 (forestry-cultivation): fazendas automáticas a MJ, com húmus e mudas, sete plantadores, nove colhedores e três moinhos. Spec: `docs/modpack/forestry-cultivo.md`, `docs/modpack/forestry-fazendas.md`, `docs/modpack/forestry-colhedores.md`, `docs/modpack/forestry-moinhos.md`.

Parte 4 de 5 (forestry-finish): abelhas. As colmeias nascem no mundo, o coletor tira delas a princesa e o zangão, os dois viram rainha no apiário, e ela faz favos, que a centrífuga separa. Ao morrer, a rainha deixa uma princesa e zangões, às vezes de outra espécie. Spec: `docs/modpack/forestry-abelhas.md` (genes, cruzamento e trabalho), `docs/modpack/forestry-abelhas-itens.md` (itens, coletor e registro de descobertas), `docs/modpack/forestry-apiario.md`, `docs/modpack/forestry-colmeias.md` (clima dos biomas e colmeias no mundo), `docs/modpack/forestry-produtos.md`.

Parte 5 de 5 (forestry-finish): mochilas que coletam, trocam com baús e reabastecem o jogador, caixas de nove itens, ferramentas de bronze com kits, comida e hidromel (o infusor faz o curativo), baú, armadura e conquistas do apicultor, gatilhos nas portas lógicas do BuildCraft e as receitas com o IndustrialCraft 2. Spec: `docs/modpack/forestry-mochilas.md`, `docs/modpack/forestry-caixas.md`, `docs/modpack/forestry-equipamento.md`, `docs/modpack/forestry-apicultor.md`, `docs/modpack/forestry-integracoes.md`.

Todo motor ou máquina com espaço para recipiente cheio aceita qualquer item que dê exatamente um balde de um líquido que ele usa, de qualquer mod.

Os motores entregam MJ (BuildCraft); o motor elétrico e o biogerador trocam EU (IC2).

## Símbolos de entrada

`Forestry`, `ForestryEnergy`, `ForestryEngineKind`, `ForestryEngineBlock`, `ForestryEngineBlockEntity`, `ForestryEngineRule`, `PeatEngineRule`, `BiogasEngineRule`, `ElectricalEngineRule`, `BioGeneratorRule`, `EngineFuels`, `HeatStage`, `BogEarthRule`, `ForestryFluids`, `ForestryItems`, `ForestryResources`, `ForestryContainers`, `LiquidContainers`, `ForestryRecipes`, `ForestryBottling`, `ForestryBrewing`, `ForestryWorkshop`, `FactoryMachineBlockEntity`, `FactoryMenu`, `BottlerRule`, `RainTankRule`, `FermenterRule`, `StillRule`, `SqueezerRule`, `CarpenterRule`, `MoistenerRule`, `CentrifugeRule`, `FactoryScreen`, `FactoryMachineRenderer`, `ForestrySoil`, `ForestryPlanters`, `ForestryHarvesters`, `ForestryMills`, `HumusBlock`, `GermlingBlock`, `PlanterBlockEntity`, `HarvesterBlockEntity`, `MillBlockEntity`, `PlanterKind`, `PlanterRule`, `HarvesterKind`, `HarvesterRule`, `ForesterRule`, `TreetapMillRule`, `FarmOutputRule`, `FarmTrees`, `ForestryBees`, `ForestryBeeProducts`, `ForestryApiary`, `BeeTables`, `Genome`, `BreedingRule`, `BeeRule`, `ClimateRule`, `FlowerRule`, `EffectRule`, `ApiaryRule`, `HiveDropRule`, `BeeTracker`, `BeeData`, `ForestryApiarist`, `ForestryBackpacks`, `BackpackRule`, `ResupplyRule`, `ForestryCrates`, `ForestryGear`, `InfuserRule`, `ForestryGateStatements`, `ForestryStatements`

## Interações

- [Base comum](core.md)
- [BuildCraft](buildcraft.md)
- [IndustrialCraft 2](ic2.md)
- [Logistics Pipes](logisticspipes.md)
- [RedPower 2](redpower.md): a flor índigo vale como flor para as abelhas.
