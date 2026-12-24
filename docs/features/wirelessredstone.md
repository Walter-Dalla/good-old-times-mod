---
aliases: [wireless redstone, redstone sem fio, transmissor, receptor, éter, frequência, farejador, rastreador, REP, triangulador, controle remoto, mapa sem fio, raio, bloqueio]
---

# Wireless Redstone

Parte A (redpower-microblocks): o éter com bloqueio e raios, a tela de frequência, o controle remoto, o triangulador, os farejadores, o mapa sem fio, o rastreador e o REP. Spec: `docs/modpack/wireless-redstone.md`.

Os blocos transmissor, receptor e bloqueador ainda não existem (execução `redpower-signals`). O que eles vão usar já está em `WirelessNode`, `JamServer` e `RemoteItem.FrequencyHolder`.

Subpacotes: `ether` guarda as regras puras, sem classe do Minecraft.

## Símbolos de entrada

Registro por área: `WirelessRedstone`, `WirelessItems`, `WirelessFrequency`, `WirelessWorld`, `WirelessDevices`, `WirelessSniffers`, `WirelessMaps`, `WirelessEntities`.

- **Éter e mundo:** `Ether`, `EtherState`, `WirelessNode`, `JamServer`, `BoltServer`, `FrequencyPayloads`; regras `FrequencyRule`, `JamRule`, `BoltRule`.
- **Aparelhos:** `RemoteItem`, `TriangulatorItem`, `SnifferItem`, `WirelessMapItem`, `MapNodes`, `TrackerItem`, `TrackerEntity`, `RepItem`, `RepEntity`; regras `NeedleRule`, `TrackerRule`, `RepRule`.
- **Cliente:** `FrequencyScreen`, `SnifferScreen`, `MapOverlay`, `NeedleProperty`, `RemoteGesture`, `BoltRenderer`, `TrackerRenderer`, `RepRenderer`.

## Interações

- [Base comum](core.md)
- [RedPower 2](redpower.md): a cor da frequência se paga com lumar; o microbloco responde a resistência ao raio.
- [IndustrialCraft 2](ic2.md): o laser e os explosivos usam `BoltServer.SpecialResistance`.
