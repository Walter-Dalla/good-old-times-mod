---
aliases: [ic2, industrialcraft, EU, cabo, máquina, macerador, extrator, compressor, fornalha elétrica, reciclador, gerador, reator, item elétrico, chave inglesa, plantações, explosivos]
---

# IndustrialCraft 2

Energia EU (rede, cabos, armazenamento, transformadores), máquinas de processamento, geradores, reator, itens e armaduras elétricas, plantações, explosivos, construção e bebidas. Regra da energia: `docs/design/energia.md`. Os blocos elétricos não conduzem redstone. O gerador geotérmico recebe lava de canos e de qualquer recipiente. Sons: `docs/modpack/industrialcraft-2-sons.md`.

Subpacotes: `energy`, `machine`, `generator`, `reactor`, `crop`, `device`, `explosion`, `construction`, `brew`, `item`.

## Símbolos de entrada

`Ic2`, `Ic2Energy`, `EuNetwork`, `EuNode`, `CableType`, `VoltageTier`, `MachineBlock`, `MachineRecipe`, `MachineBuffer`, `Upgrades`, `GeneratorKind`, `GeneratorBuffer`, `Wind`, `Ic2Electric`, `ElectricItem`, `ElectricRule`, `WrenchItem`, `Wrenchable`, `ReactorBlockEntity`, `Ic2Crops`

## Interações

- [Base comum](core.md)
- [RedPower 2](redpower.md), [Wireless Redstone](wirelessredstone.md): o laser e os explosivos perguntam a resistência por posição (`BoltServer.SpecialResistance`), que o microbloco implementa.
