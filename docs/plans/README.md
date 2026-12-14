# Planos prontos

Cópia commitada dos planos feitos por `/wh:plan` (formato do harness `wh` 0.15.0) para execuções do `docs/PLANO-MESTRE.md` que ainda não rodaram. O original fica em `.impl/<slug>/`, fora do git; esta cópia serve para outra máquina ou para um `.impl/` apagado.

- **Rodar:** `/wh:implementation` (sem argumento, ou com as pendências da execução) acha o plano pelo marcador `consolidated` e começa na fase 3. Se `.impl/<slug>/` não existir, restaure antes: `mkdir -p .impl && cp -r docs/plans/<slug> .impl/<slug>`.
- **Plano velho:** `plan_state.sh check` compara com o `BASE` do marcador; se o `master` mudou arquivos que o plano cita, o enricher faz um REFRESH antes do código. As decisões do dono já estão no plano: nenhuma pergunta é refeita.
- **Fechar:** o commit de docs da execução apaga `docs/plans/<slug>/`.

| Execução | Itens / raias / ondas | Antes dela |
|---|---|---|
| `storage-music` | 26 / 7 / 4 | — |
| `portalgun-core` | 32 / 9 / 4 | — |
| `forestry-core` | 27 / 7 / 4 | `bc-builders-gates` integrada (`tools/cut-sprites.py`) |
| `redpower-world` | 55 / 16 / 3 | `bc-builders-gates` integrada (`tools/cut-sprites.py`) |

`storage-music` e `portalgun-core` mexem no `Ic2SoundsDataTest`: a segunda a rodar passa por REFRESH.
