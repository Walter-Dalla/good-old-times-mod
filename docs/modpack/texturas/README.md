# Texturas: o que é original e o que é desenhado

## A regra

- Onde há original, a textura é o sprite original, recortado por `tools/cut-sprites.py` das linhas do seu próprio dicionário, de `tools/tables/*.json` e de `tools/tables/sprites/*.json` (os Iron Chests, por `tools/import-original-textures.py`).
- `tools/gen-textures.py` desenha o que não tem original.
- Exceções: algumas texturas têm original e continuam desenhadas, porque ele é animado, é uma folha com outro layout ou vem do próprio jogo de 2012. São o sabre nano ligado e a folha do laser de mineração (`texa.md`), as folhas da seringueira (`texb.md`), o óleo e o combustível, o corpo e o ímã da refinaria e o robô do construtor (`texbc.md`). O motivo de cada uma está na lista dela.
- O Portal Gun é desenhado por decisão do dono do projeto, menos os dois sprites da borda do portal, `entity/portalgun/portal_rim_top.png` e `portal_rim_bottom.png`, cortados do original.

## Contagem

Medida em 2026-12-23, no commit `f58104e8`, com os três comandos `--check` de `docs/harness/checks.md`:

| Verificação | Resultado |
|---|---|
| `tools/gen-textures.py --check` | 182 desenhadas |
| `tools/cut-sprites.py --check` | 1347 recortadas |
| `tools/import-original-textures.py --check` | 15 importadas |

Os números mudam com o trabalho das listas `guia.md`, `guib.md`, `texrest.md` e `texbc.md`, em andamento nessa data: para o valor atual, rode os comandos.

## Listas do que continua desenhado

| Lista | O que cobre |
|---|---|
| [texa.md](texa.md) | IndustrialCraft 2: itens, ferramentas e laser. |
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

Em 2026-12-23, `tools/propose-sprites/propose.py todo ic2 buildcraft advancedmachines compactsolars redpower` mostrou 102 texturas desenhadas. Todas estão em `texa.md`, `texb.md` ou `texbc.md`, são brilho de lâmpada ou são telas, assunto de `guia.md` e `guib.md`: nenhuma ficou sem lista.
