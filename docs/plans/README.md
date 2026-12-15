# Planos prontos

Cópia commitada dos planos feitos por `/wh:plan` ou pelo enricher do harness `wh` (formato 0.15.0) para execuções do `docs/PLANO-MESTRE.md` que ainda não rodaram. O original fica em `.impl/<slug>/`, fora do git; esta cópia serve para outra máquina ou para um `.impl/` apagado.

- **Rodar:** `/wh:implementation` (sem argumento, ou com as pendências da execução) acha o plano pelo marcador `consolidated` e começa na fase 3. Se `.impl/<slug>/` não existir, restaure antes: `mkdir -p .impl && cp -r docs/plans/<slug> .impl/<slug>`.
- **Plano velho:** `plan_state.sh check` compara com o `BASE` do marcador; se o `master` mudou arquivos que o plano cita, o enricher faz um REFRESH antes do código. As decisões do dono já estão no plano: nenhuma pergunta é refeita.
- **Fechar:** o commit de docs da execução apaga `docs/plans/<slug>/`.

| Execução | Itens / raias / ondas | Antes dela |
|---|---|---|
| `storage-music` | 26 / 7 / 4 | — |
| `redpower-world` | 55 / 16 / 3 | `bc-builders-gates` integrada (`tools/cut-sprites.py`) |
| `logistics` | 86 / 21 / 6 | — |
| `forestry-factory` | 70 / 18 / 4 | — (paralela à `forestry-cultivation`; a segunda a integrar faz merge do `master`) |
| `forestry-cultivation` | 56 / 13 / 4 | — (idem) |
| `portalgun-devices` | 87 / 22 / 3 | — (paralela à `portalgun-view`) |
| `portalgun-view` | 13 / 3 / 3 | — ; para após a onda 0 para a aprovação do dono no Windows |

`storage-music` mexe no `Ic2SoundsDataTest`, que a `portalgun-core` já alterou (só checa eventos `ic2.`): o plano passa por REFRESH.
