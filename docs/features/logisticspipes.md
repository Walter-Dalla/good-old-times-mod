---
aliases: [logistics pipes, cano logístico, roteamento, pedido, provedor, fornecedor, satélite, chassi, módulo, pedidor remoto, monitor de rede]
---

# Logistics Pipes

Rede logística sobre os canos de itens do BuildCraft: cada cano logístico é um roteador que acha os outros, escolhe o destino dos itens e atende pedidos. Spec: `docs/modpack/logistics-pipes.md` (índice das cinco partes).

Subpacotes em Java puro: `routing` (rede, rotas, destino), `request` (pedidos, provedor, fabricação) e `logic` (telas, módulos, fornecedor). O cano do jogo é um só block entity, `LogisticsPipeBlockEntity`; o que muda de um cano para outro é o seu `PipeLogic`, e de um módulo para outro, o `PipeModule`.

## Símbolos de entrada

`LogisticsPipes`, `LogisticsBlocks`, `LogisticsPipeKind`, `LogisticsPipeBlockEntity`, `PipeHost`, `PipeLogic`, `PipeLogics`, `LogisticsLevel`, `RouterNet`, `RouteDecision`, `SinkChooser`, `RequestService`, `RequestRule`, `ProviderLogic`, `CraftingLogic`, `LogisticsSupplying`, `ChassisLogic`, `PipeModule`, `Modules`, `OrderPayloads`, `RateBucket`, `OrderQueue`, `LogisticsDisplay`, `LogisticsGates`, `StockMenu`, `OrderScreen`, `LogisticsPipeRenderer`

## Interações

- [Base comum](core.md)
- [BuildCraft](buildcraft.md)
- [Forestry](forestry.md)
