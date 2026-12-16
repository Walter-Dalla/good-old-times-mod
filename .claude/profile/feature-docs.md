# Profile of /wh:feature-docs

## Folder
Index `docs/features/README.md`, one file per recreated mod that has code, `docs/features/<mod>.md`; in Portuguese; today's files have 15 to 22 lines [docs/features]

## Format
File name: the mod's package name, lower case, no hyphen (`logisticspipes.md`) [docs/features]
YAML property at the top: `aliases` only, the same words as the file's row in the index [docs/features]
Relative `[Title](file.md)` links only between notes of the folder; code names and other docs in backticks [docs/features]

## Template
`# <Mod>`; a summary paragraph with the `docs/modpack/` spec when there is one; optional `Subpacotes:` line; `## Símbolos de entrada` (identifiers in backticks, comma-separated); `## Interações` (list of links, only dependencies the code shows) [docs/features]

## Rule sources
Original behaviour: `docs/modpack/`; energy: `docs/design/energia.md`; status: `docs/OBJETIVO.md`; vocabulary: `docs/GLOSSARIO.md`; changelog: — [docs]

## Layers
One Java mod, a package per recreated mod under `src/main/java/com/goodoldtimes/`, its screens and renderers under `src/client/`: `_common § Navigation` [src]
Names to cite: the mod's main class, blocks, block entities and the pure `*Rule` and `*Kind` classes [docs/features]

## Index
One table, `Arquivo | Feature | Procure aqui quando a tarefa falar de…`; a mod without its own file keeps a row with `—`; the row changes with the file's `aliases` [docs/features/README.md]

## Verification
`python3 -I /home/walter/walter-harness/plugins/wh/scripts/prompt_graph.py --query "<sentence with the mod's words>" --root . --explain` — the mod's file appears under `Ler:` [wh plugin]
Symbols: each entry symbol is found by CodeGraph, `_common § Navigation` [docs/features]
