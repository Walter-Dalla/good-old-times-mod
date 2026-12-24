# Texturas: o que é original e o que é desenhado

## A regra

- Onde há original, a textura é o sprite original, recortado por `tools/cut-sprites.py` das linhas do seu próprio dicionário, de `tools/tables/*.json` e de `tools/tables/sprites/*.json` (os Iron Chests, por `tools/import-original-textures.py`).
- `tools/gen-textures.py` desenha o que não tem original.
- O óleo e o combustível parados e o óleo corrente são tiras animadas com os quadros que os efeitos do próprio original pintam, gravadas por `tools/liquid-frames.py`. O combustível corrente é nosso, por necessidade: o original não o tem (`texbc.md`).
- As folhas da seringueira não têm textura nossa: são as do próprio jogo, pintadas com a cor da bétula, como na 1.2.5 (`../industrialcraft-2-recursos.md`).
- O Portal Gun é desenhado por decisão do dono do projeto, menos os dois sprites da borda do portal, `entity/portalgun/portal_rim_top.png` e `portal_rim_bottom.png`, cortados do original.

## Contagem

Medida em 2026-12-24, na execução `redpower-microblocks`, com os quatro comandos `--check` de `docs/harness/checks.md`:

| Verificação | Resultado |
|---|---|
| `tools/gen-textures.py --check` | 368 desenhadas |
| `tools/cut-sprites.py --check` | 1674 recortadas |
| `tools/import-original-textures.py --check` | 15 importadas |
| `tools/liquid-frames.py --check` | 4 tiras de óleo e combustível |

Das desenhadas, 32 são as posições do ponteiro do localizador de habitat do Forestry (`tools/textures/forestry.py`), que o original desenhava em código, a cada tique, e 208 são a agulha do triangulador do Wireless Redstone (`tools/textures/wirelessredstone.py`), pelo mesmo motivo. O número inclui uma que não é desenho nosso: o degradê do triangulador, copiado do original pela mesma ferramenta (`wireless.md`).

Para o valor atual, rode os comandos.

## Listas do que continua desenhado

| Lista | O que cobre |
|---|---|
| [texa.md](texa.md) | IndustrialCraft 2: itens e ferramentas. |
| [texb.md](texb.md) | IndustrialCraft 2: blocos de recursos e plantações. |
| [texfaces.md](texfaces.md) | Faces das máquinas do IndustrialCraft 2, do Advanced Machines e do Compact Solars, e o que muda de aparência nelas. |
| [texbc.md](texbc.md) | BuildCraft, fora as telas. |
| [guia.md](guia.md) | Telas (`gui/`) das máquinas, geradores e reator do IndustrialCraft 2, do Advanced Machines e do Compact Solars. |
| [guib.md](guib.md) | Telas de armazenamento, plantações, mineração e comércio do IndustrialCraft 2 e telas do BuildCraft. |
| [texrest.md](texrest.md) | Faces que sobraram: crop-matron, bomba, minerador, cofre, trade-o-mat, teleportador e magnetizador. |

## Fora das listas

| Grupo | Quantas | Motivo |
|---|---|---|
| Portal Gun (`tools/textures/portalgun*.py`) | 80 | Decisão do dono do projeto. |
| Brilho das lâmpadas do RedPower, `block/<cor>_lamp_glow.png` (`tools/textures/redpower.py`) | 16 | O brilho do original é um efeito do renderizador, não uma textura. As faces das lâmpadas são originais. |
| Agulha do triangulador, `item/wireless_triangulator_needle_*.png` (`tools/textures/wirelessredstone.py`) | 208 | O original a pintava em código ([wireless.md](wireless.md)). |
| Camada do mapa sem fio, `misc/white.png` (`tools/textures/wirelessredstone_map.py`) | 1 | O original desenha sem textura ([wireless.md](wireless.md)). |

Fora do Portal Gun restam 288 texturas dessa ferramenta: as 16 do brilho das lâmpadas, as 29 das plantas de hoje no crop do IC2 (`texb.md`), o lingote de prata (`texa.md`), as 32 posições do ponteiro do localizador de habitat, as 208 da agulha do triangulador, o branco da camada do mapa sem fio e o degradê do triangulador, que é cópia do original.
