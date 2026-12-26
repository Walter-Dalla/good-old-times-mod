---
aliases: [wireless redstone, redstone sem fio, transmissor, receptor, bloqueador, éter, frequência, farejador, rastreador, REP, triangulador, controle remoto, mapa sem fio, raio, bloqueio]
---

# Wireless Redstone

Parte A (redpower-microblocks): o éter com bloqueio e raios, a tela de frequência, o controle remoto, o triangulador, os farejadores, o mapa sem fio, o rastreador e o REP. Spec: `docs/modpack/wireless-redstone.md`.

Parte B (redpower-signals): os blocos transmissor, receptor e bloqueador, sobre a peça de face do RedPower (`FacePartCore`). Usam `WirelessNode`, `JamServer`, `FrequencyPayloads.Tunable` e `RemoteItem.FrequencyHolder`.

O transmissor e o receptor também são partes do barramento do computador (`BusDevice`), pelos três lados livres: um programa lê e troca a frequência deles.

Subpacotes: `ether` guarda as regras puras, sem classe do Minecraft.

## Símbolos de entrada

Registro por área: `WirelessRedstone`, `WirelessItems`, `WirelessFrequency`, `WirelessWorld`, `WirelessDevices`, `WirelessSniffers`, `WirelessMaps`, `WirelessEntities`, `WirelessParts`, `WirelessPartItems`.

- **Éter e mundo:** `Ether`, `EtherState`, `WirelessNode`, `JamServer`, `BoltServer`, `FrequencyPayloads`; regras `FrequencyRule`, `JamRule`, `BoltRule`.
- **Peças:** `WirelessPartCore`, `WirelessPartItem`, `TransmitterBlockEntity`, `ReceiverBlockEntity`, `JammerBlockEntity`; regra `PartRule`.
- **Aparelhos:** `RemoteItem`, `TriangulatorItem`, `SnifferItem`, `WirelessMapItem`, `MapNodes`, `TrackerItem`, `TrackerEntity`, `RepItem`, `RepEntity`; regras `NeedleRule`, `TrackerRule`, `RepRule`.
- **Cliente:** `FrequencyScreen`, `SnifferScreen`, `MapOverlay`, `NeedleProperty`, `RemoteGesture`, `BoltRenderer`, `TrackerRenderer`, `RepRenderer`, `WirelessPartDraw`, `WirelessPartRenderer`, `WirelessPartItemModel`.

## Interações

- [Base comum](core.md)
- [RedPower 2](redpower.md): a cor da frequência se paga com lumar; o microbloco responde a resistência ao raio; as três peças são peças de face, giram com a chave de fenda e trocam sinal com fios e portas.
- [IndustrialCraft 2](ic2.md): o laser e os explosivos usam `BoltServer.SpecialResistance`.
