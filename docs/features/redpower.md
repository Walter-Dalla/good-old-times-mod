---
aliases: [redpower, fornalha de liga, lâmpada, mármore, vulcão, linho, foice, athame, blutricity, fio, microbloco, cobertura, serra, chave de fenda, mesa de projeto, cabo, fio encapado, porta lógica, temporizador, trava, contador, transceptor de barramento]
---

# RedPower 2

Parte 1 de 7 (redpower-world): minérios, pedras e vulcões, plantas, lâmpadas, ferramentas de gema, tintas e fornalha de liga. Spec: `docs/modpack/redpower-2.md` e os arquivos que ele lista.

Parte 2 de 7 (redpower-microblocks): o bloco dos microblocos, a colocação, as serras, a chave de fenda e a mesa de projeto. Spec: `docs/modpack/redpower-2-microblocos.md`, `redpower-2-hospedeiro.md`, `redpower-2-serras.md`, `redpower-2-chave-de-fenda.md`, `redpower-2-bancada.md`.

Partes 3 e 4 de 7 (redpower-signals): fios de liga vermelha, isolados, cabos agrupados, fio de liga azul (só a ligação), fios encapados e as 25 portas lógicas. Spec: `docs/modpack/redpower-2-fios.md`, `redpower-2-portas.md`.

Tubos e eletricidade azul (blutricity) ainda não existem. O núcleo que divide o bloco com as coberturas é o contrato `HostCore` (`redpower-2-hospedeiro.md`, § Contrato do núcleo): fio (`WireCore`), porta (`GateCore`) e peça sem fio (`WirelessPartCore`).

Subpacotes: `base`, `world`, `micro`, `wiring` e `logic` guardam as regras puras.

## Símbolos de entrada

Registro por área: `RedPower`, `RedPowerMaterials`, `RedPowerOres`, `RedPowerStone`, `RedPowerPlants`, `RedPowerTools`, `RedPowerPaint`, `RedPowerAlloy`, `RedPowerLighting`, `RedPowerMicro`, `RedPowerSaws`, `RedPowerCutting`, `RedPowerHandTools`, `RedPowerBench`, `RedPowerWiring`, `RedPowerWires`, `RedPowerLogic`, `RedPowerLogicParts`, `RedPowerGates`.

- **Mundo e itens:** `MarbleFeature`, `VolcanoFeature`, `FlaxBlock`, `MossTweaks`, `LampBlock`, `AlloyFurnaceBlockEntity`, `AlloyRecipe`, `PaintCanItem`, `AthameItem`, `SickleItem`; regras `AlloyFurnaceRule`, `MarbleVein`, `Volcano`, `FlaxRule`, `MossRule`, `PaintRule`, `SickleRule`.
- **Microblocos:** `MicroHostBlock`, `MicroHostBlockEntity`, `MicroPart`, `MicroItem`, `MicroPlacement`, `MicroBreaking`, `HostCore`, `MicroHostSwap`; regras `Micro`, `MicroMaterials`, `MicroGeometry`, `MicroAim`.
- **Bancada e ferramentas:** `SawItem`, `MicroCraftingRecipe`, `ScrewdriverItem`, `Rotatable`, `ScrewdriverRule`, `ProjectTableBlockEntity`, `ProjectTableMenu`, `BenchRefillRule`.
- **Fios:** `WireCore`, `WireWorld`, `WireSupport`, `WireItem`, `JacketItem`, `JacketRecipe`, `DustNoticeMixin`; regras `SignalEngine`, `WireMask`, `WireClass`, `WireKind`, `WireGeometry`.
- **Portas:** `FacePartCore`, `FacePlace`, `GateCore`, `GateBlock`, `RedPowerClock`, `GatePayloads`; regras `GateMachine`, `GateKind`, `GateTable`, `EdgeRules`, `LatchRule`, `ClockRules`, `CounterRule`, `ArrayRule`, `BusRule`, `GateIndex`, `GateParts`.
- **Cliente:** `WireDraw`, `WireItemModel`, `GateDraw`, `GatePointerRenderer`, `GateItemModel`, `GateScreen`, `MicroModels`, `MicroHighlight`, `ProjectTableScreen`, `AlloyFurnaceScreen`.

## Interações

- [Base comum](core.md): a reposição da mão do RedPower mora lá.
- [Wireless Redstone](wirelessredstone.md): o lumar paga a cor da frequência; o transmissor, o receptor e o bloqueador são peças de face (`FacePartCore`); `MicroHostBlock` responde a resistência ao raio por `BoltServer.SpecialResistance`.
- [IndustrialCraft 2](ic2.md): o laser e os explosivos perguntam a resistência da peça pela mesma interface.
- [Equivalent Exchange 2](ee2.md): a nikolita é um dos combustíveis do EE2.
- [Forestry](forestry.md): a flor índigo vale como flor para as abelhas.
