# Profile of /wh:cleanup

## Homes
To-do item, technical debt, open owner decision, manual check in the game: `pending/`, one `P-NNN-<slug>.md` per item [implementation profile]
Design decision or measurement: `docs/design/` [implementation profile § Closing docs]
Behaviour of an original mod: `docs/modpack/` [docs/modpack/README.md]
API difference: `docs/fabric-delta/`, in the commit of the fix [CLAUDE.md]
New or renamed term: `docs/GLOSSARIO.md`; feature flow or entry symbol: `docs/features/` (`/wh:feature-docs`) [docs]
Status of a mod: the "Situação" column of `docs/OBJETIVO.md`; order of the runs: `docs/PLANO-MESTRE.md` [docs]
Rule for the agents learned in a run: the profile section, or the file of `docs/harness/` it points at [docs/harness]
Error and retro of the run: its report, already written [docs/reports]

## Consumed
`.impl/<slug>/` (local) and `docs/plans/<slug>/` (the committed copy of a plan, deleted by the run's closing-docs commit) [implementation profile § Enricher reading]

## Permanent
`CLAUDE.md`, `README.md`, `.claude/`, `docs/OBJETIVO.md`, `docs/PLANO-MESTRE.md`, `docs/GLOSSARIO.md`, `docs/features/`, `docs/fabric-delta/`, `docs/modpack/`, `docs/design/`, `docs/harness/`, `docs/reports/`, and each `docs/plans/<slug>/` whose run has not happened [docs]

## Pruning
— (no changelog and no age rule for the reports) [docs/reports]

## Report
`docs/reports/<date>-<slug>.md` [implementation profile § Report]

## Commit
`docs: <slug>` [git log]; identity and push: `_common § Git`
