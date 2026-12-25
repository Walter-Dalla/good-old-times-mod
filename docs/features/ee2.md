---
aliases: [equivalent exchange, ee2, emc, pedra filosofal, mesa de transmutação, estrela de klein, baú alquímico, bolsa alquímica, coletor de energia, relé, condensador, fornalha de matéria, nova, pedestal, tocha de interdição, anel de arcana, mercurial eye, armadura de matéria]
---

# Equivalent Exchange 2

O mod inteiro: o valor em EMC dos itens, matérias e combustíveis, pós de covalência, estrelas de Klein, Pedra Filosofal, mesa de transmutação, baú e bolsas alquímicos (ee2-transmutation); coletores, relés, condensador, fornalhas, novas, pedestal, tocha, ferramentas, armaduras, anéis, amuletos e pedras (ee2-finish). Spec: `docs/modpack/equivalent-exchange-2.md` e os arquivos que ele lista.

As regras puras ficam nos subpacotes `charge`, `stone`, `storage`, `transmutation`, `energy`, `machine`, `nova`, `area`, `power`, `torch` e `pedestal`; muitas são comparadas com o original em `tools/oracle/` (casos `ee2-*` e `armor`).

## Símbolos de entrada

Registro por área: `Ee2`, `Ee2Materials`, `Ee2Emc`, `Ee2Klein`, `Ee2Power`, `Ee2Passive`, `Ee2Tablet`, `Ee2Stone`, `Ee2Chest`, `Ee2Bag`, `Ee2Energy`, `Ee2Machines`, `Ee2Nova`, `Ee2Pedestal`, `Ee2Torch`, `Ee2Tools`, `Ee2Elements`, `Ee2Rings`, `Ee2Devices`, `Ee2Armor`, `Ee2Components`, `Ee2Sounds`.

- **EMC:** `EmcTable`, `FuelPayer`; dados em `src/main/resources/data/good-old-times/ee2/`, escritos por `tools/ee2-emc-table.py`.
- **Materiais:** `CovalenceRepairRecipe`, `KleinStarItem`, `KleinStarRule`, `KleinMergeRecipe`.
- **Teclas e carga:** `Ee2Power`, `Ee2KeyItem`, `ChargeRule`.
- **Pedra:** `PhilosophersStoneItem`, `StoneExchangeRule`, `StoneAreaRule`, `PhilosopherEssenceEntity`, `MobTransmuteRule`.
- **Mesa:** `TransmutationTabletBlock`, `PortableTabletItem`, `TransmutationMenu`, `TransmutationState`, `TransmutationRule`, `TransmutationGrid`.
- **Armazenamento:** `AlchemicalChestBlock`, `AlchemicalChestBlockEntity`, `AlchemicalStorageMenu`, `AlchemyBagItem`, `AlchemyBagState`, `StorageEffects`, `StorageAdapter`, `CondenseRule`, `RepairRule`, `AttractRule`, `LootBallEntity`, `LootBallItem`.
- **Rede de EMC:** `EnergyMachineBlockEntity`, `CollectorBlockEntity`, `RelayBlockEntity`, `EmcNode`, `CollectorRule`, `RelayRule`, `TimeFactor`.
- **Máquinas:** `CondenserBlockEntity`, `CondenserRule`, `MatterFurnaceBlockEntity`, `FurnaceRule`.
- **Explosões:** `NovaBlock`, `NovaPrimedEntity`, `BlastRule`, `BlastBinding`.
- **Pedestal e tocha:** `PedestalBlockEntity`, `PedestalEffect`, `PedestalEffects`, `InterdictionTorch`, `Interdiction`.
- **Poder:** `Ee2HotbarItem`, `PowerState`, `FuelMeter`, `DropList`, `AreaBinding`, `AreaRule`, `Shape`.
- **Ferramentas:** `MatterToolItem`, `ToolSpecs`, `KatarItem`, `MorningStarItem`.
- **Elementos:** `DestructionCatalystItem`, `EssenceEntity`, `HotbarGift`, `Flight`, `IgnitionRingItem`, `ZeroRingItem`, `SwiftwolfItem`.
- **Anéis:** `EternalDensityItem`, `BlackHoleBandItem`, `VoidRingItem`, `HarvestRingItem`, `RepairTalismanItem`, `ArchangelsSmiteItem`, `ArcaneRingItem`.
- **Dispositivos:** `MercurialEyeItem`, `WatchItem`, `DiviningRodItem`, `StoneItem`, `MindStoneItem`.
- **Armaduras:** `MatterArmorItem`, `MatterArmorRule`, `ArmorKeys`.

Cliente: `src/client/java/com/goodoldtimes/client/ee2/`.

## Interações

- [Base comum](core.md)
- [Portal Gun](portalgun.md): as teclas R e G são as mesmas; cada mod só age com o seu item na mão.
- [BuildCraft](buildcraft.md): a mesa de trabalho automática devolve a pedra e as ferramentas que se gastam na receita.
- [Forestry](forestry.md): a bola de saque enche primeiro as mochilas; três mutações de abelha pedem um bloco de matéria sob o apiário e um relé ao lado, que paga em EMC.
- [IndustrialCraft 2](ic2.md), [Iron Chests](ironchests.md): os seus itens têm valor em EMC.
- [RedPower 2](redpower.md): a nikolita é um dos combustíveis do EE2.
- [IndustrialCraft 2](ic2.md): a etapa de absorção das armaduras é a mesma (`ArmorRule`).
