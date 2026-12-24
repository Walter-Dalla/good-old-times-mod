---
aliases: [equivalent exchange, ee2, emc, pedra filosofal, mesa de transmutação, estrela de klein, baú alquímico, bolsa alquímica]
---

# Equivalent Exchange 2

Parte 1 de 3 (ee2-transmutation): o valor em EMC dos itens, matérias e combustíveis, pós de covalência, estrelas de Klein, Pedra Filosofal, mesa de transmutação (bloco e portátil), baú alquímico e 16 bolsas, com os quatro itens que agem dentro deles. Coletores, relés, condensador, fornalhas, pedestal e tocha (P-040) e os itens de poder (P-041) vêm na `ee2-finish`. Spec: `docs/modpack/equivalent-exchange-2.md` e os quatro arquivos que ele lista.

As regras puras ficam nos subpacotes `charge`, `stone`, `storage` e `transmutation`; quase todas são comparadas com o original em `tools/oracle/` (`ee2-charge`, `ee2-stone`, `ee2-mobs`, `ee2-storage`, `ee2-tablet`).

## Símbolos de entrada

Registro por área: `Ee2`, `Ee2Materials`, `Ee2Emc`, `Ee2Klein`, `Ee2Power`, `Ee2Passive`, `Ee2Tablet`, `Ee2Stone`, `Ee2Chest`, `Ee2Bag`, `Ee2Components`, `Ee2Sounds`.

- **EMC:** `EmcTable`, `FuelPayer`; dados em `src/main/resources/data/good-old-times/ee2/`, escritos por `tools/ee2-emc-table.py`.
- **Materiais:** `CovalenceRepairRecipe`, `KleinStarItem`, `KleinStarRule`, `KleinMergeRecipe`.
- **Teclas e carga:** `Ee2Power`, `Ee2KeyItem`, `ChargeRule`.
- **Pedra:** `PhilosophersStoneItem`, `StoneExchangeRule`, `StoneAreaRule`, `PhilosopherEssenceEntity`, `MobTransmuteRule`.
- **Mesa:** `TransmutationTabletBlock`, `PortableTabletItem`, `TransmutationMenu`, `TransmutationState`, `TransmutationRule`, `TransmutationGrid`.
- **Armazenamento:** `AlchemicalChestBlock`, `AlchemicalChestBlockEntity`, `AlchemicalStorageMenu`, `AlchemyBagItem`, `AlchemyBagState`, `StorageEffects`, `StorageAdapter`, `CondenseRule`, `RepairRule`, `AttractRule`, `LootBallEntity`, `LootBallItem`.

Cliente: `src/client/java/com/goodoldtimes/client/ee2/`.

## Interações

- [Base comum](core.md)
- [Portal Gun](portalgun.md): as teclas R e G são as mesmas; cada mod só age com o seu item na mão.
- [BuildCraft](buildcraft.md): a mesa de trabalho automática devolve a pedra e as ferramentas que se gastam na receita.
- [Forestry](forestry.md): a bola de saque enche primeiro as mochilas; três mutações de abelha pedem os blocos de matéria.
- [IndustrialCraft 2](ic2.md), [Iron Chests](ironchests.md): os seus itens têm valor em EMC.
- [RedPower 2](redpower.md): a nikolita é um dos combustíveis do EE2.
