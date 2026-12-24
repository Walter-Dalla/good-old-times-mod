# Texturas do BuildCraft que continuam desenhadas por código (lane texbc)

Cada linha: textura (caminho sob `textures/`) e o motivo. As telas (`gui/`) são da lane guib e não estão aqui.

## buildcraft (`tools/textures/buildcraft.py`)

Nenhuma: os quadros do óleo e do combustível são os que os efeitos do próprio original pintam, gravados em tiras animadas por `tools/liquid-frames.py`; só o combustível corrente (`block/fuel_flow.png`) é nosso, por necessidade: o original não o tem, e ele repete os quadros do combustível parado.

## buildcraft_transport (`tools/textures/buildcraft_transport.py`)

Nenhuma: canos, brilho de energia e vedante são sprites originais.

## buildcraft_factory (`tools/textures/buildcraft_factory.py`)

- `block/refinery.png`: o original não tem tile; a refinaria é desenhada por `RenderRefinery` com a folha de entidade `factory/gui/refinery.png` (64 × 32)
- `entity/factory/refinery_magnet.png`: a folha original (`refinery.png`, 64 × 32, caixas em disposição de modelo) não bate com os UVs do `RefineryRenderer`
- `entity/factory/builder_robot.png`: a folha original (`robot.png`, 64 × 32, cubo 8 × 8 × 8) não bate com os UVs do cubo dos renderizadores
