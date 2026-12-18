---
aliases: [portal gun, portal, arma de portais, portalgun]
---

# Portal Gun

Parte 1 de 3 (portalgun-core): a arma, o projétil, o bloco de portal, canais por cor e a travessia entre dois portais ligados.

Parte 2 de 3 (portalgun-devices): os dispositivos e o portal lunar. Cubos e dutos, rádio e discos; lançador e coletor da esfera de energia; emissor, receptor e sensor do raio de calor, com o cubo prisma; torretas e suas balas; pedestal da arma; placas de lançamento e indicador; campo dissolvente; criador de portais; ponto de controle; botas de queda; blocos agarrados pela arma; o disparo na lua, cujo par suga blocos e criaturas. Cada aparelho fala com os outros pelos portais (travessia, visão das torretas, raio, esfera). Especificação em `docs/modpack/portal-gun-*.md`.

As regras puras ficam no subpacote `rule`.

## Símbolos de entrada

`PortalGun`, `PortalGunItem`, `PortalGunActions`, `PortalProjectileEntity`, `PortalBlock`, `PortalBlockEntity`, `PortalNetwork`, `PortalChannel`, `ChannelKey`, `PortalTravel`, `PortalColour`, `GunRule`, `PlacementRule`, `LinkRule`, `TravelRule`, `ProjectileRule`

Dispositivos (registro de cada família): `PortalGunCubes`, `PortalGunEnergy`, `PortalGunTurrets`, `PortalGunFixtures`, `PortalGunGear`, `PortalGunGrab`; entidades `CubeEntity`, `RadioEntity`, `PelletEntity`, `TurretEntity`, `TurretBulletEntity`, `GunPedestalEntity`, `GrabbedBlockEntity`; blocos `CubeVentBlock`, `PelletDeviceBlock`, `HeatBeamEmitterBlock`, `HeatBeamReceiverBlock`, `LaunchPlateBlock`, `SignalIndicatorBlock`, `DissolvingFieldEmitterBlock`, `CheckpointBlock`; portal lunar `MoonPull`; ponto de controle `Checkpoints`; mão que agarra `GrabHolding`; ajudantes `FallingAbove`, `RemovalDrop`, `PlacedDeviceItem`. Regras puras: `CubeRule`, `PelletRule`, `BeamRule`, `TurretRule`, `TurretCycle`, `BulletRule`, `PedestalRule`, `PlateRule`, `FieldRule`, `SpawnerRule`, `CheckpointRule`, `GrabRule`, `MoonRule`, `ZoomRule`, `SparkRule`. Cliente: `src/client/java/com/goodoldtimes/client/portalgun/` (`TurretRenderer`, `CubeRenderer`, `PelletRenderer`, `HeatBeamRenderer`, `GunPedestalRenderer`, `GrabbedBlockRenderer`, `DeviceScreen`, `PortalGunZoom`).

## Interações

- [Base comum](core.md)
