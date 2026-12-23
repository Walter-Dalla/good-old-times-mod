# Texturas do BuildCraft que continuam desenhadas por código (lane texbc)

Cada linha: textura (caminho sob `textures/`) e o motivo. As telas (`gui/`) são da lane guib e não estão aqui.

## buildcraft (`tools/textures/buildcraft.py`)

- `block/redstone_engine_top.png`: o original não tem tile; o motor é desenhado por `RenderEngine` com a folha de entidade `base_wood.png` (64 × 32)
- `block/redstone_engine_side.png`: idem
- `block/redstone_engine_trunk.png`: idem (folha `trunk_blue.png`, 64 × 32)
- `block/steam_engine_top.png`: idem (folha `base_stone.png`)
- `block/steam_engine_side.png`: idem
- `block/steam_engine_trunk.png`: idem (folha `trunk_blue.png`)
- `block/combustion_engine_top.png`: idem (folha `base_iron.png`)
- `block/combustion_engine_side.png`: idem
- `block/combustion_engine_trunk.png`: idem (folha `trunk_blue.png`)
- `entity/engine/trunk_blue.png`: a folha original é 64 × 32 e o `EngineRenderer` mapeia 32 × 32; copiar inteira deformaria o tronco
- `entity/engine/trunk_green.png`: idem
- `entity/engine/trunk_yellow.png`: idem
- `entity/engine/trunk_red.png`: idem
- `block/oil_still.png`: animado no jogo (também no original)
- `block/oil_flow.png`: animado no jogo
- `block/fuel_still.png`: animado no jogo
- `block/fuel_flow.png`: animado no jogo

## buildcraft_transport (`tools/textures/buildcraft_transport.py`)

Nenhuma: canos, brilho de energia e vedante são sprites originais.

## buildcraft_factory (`tools/textures/buildcraft_factory.py`)

- `block/refinery.png`: o original não tem tile; a refinaria é desenhada por `RenderRefinery` com a folha de entidade `factory/gui/refinery.png` (64 × 32)
- `entity/factory/refinery_magnet.png`: a folha original (`refinery.png`, 64 × 32, caixas em disposição de modelo) não bate com os UVs do `RefineryRenderer`
- `entity/factory/builder_robot.png`: a folha original (`robot.png`, 64 × 32, cubo 8 × 8 × 8) não bate com os UVs do cubo dos renderizadores
