# Texturas: faces das máquinas

As faces dos blocos abaixo são os quadros originais, cortados por `tools/cut-sprites.py` da tabela `tools/tables/sprites/texfaces.json`. O original dá um quadro a cada face, escolhido pelo lado e pela frente do bloco (`sideAndFacingToSpriteOffset`), e outro conjunto para o bloco trabalhando. Faces com o mesmo quadro usam o mesmo arquivo; `_on` é o quadro de trabalho, só onde ele difere.

O quadro de cima e o de baixo não giram com o bloco, como no 1.2.5 (`uvlock` no estado do bloco).

## Continua desenhado

Nenhuma face destes módulos. As telas (`gui/`) são de outra lista.

- `ic2_machines`: nenhuma.
- `ic2_generators`: nenhuma.
- `advancedmachines`: nenhuma; o pó de ferro refinado também é o original.
- `compactsolars`: nenhuma.

## O que muda de aparência no jogo

Antes, todas as faces de toda máquina acendiam, também em cima e embaixo (só o topo do painel solar não). O original acende menos, e isto se nota no jogo. Embaixo nada mais muda; em cima, só no macerador, no macerador rotativo e no terraformador:

| Bloco | O que muda ao trabalhar | O que deixou de mudar |
|---|---|---|
| Macerador | só em cima | frente, costas e lados |
| Extrator | frente, costas e lados | em cima e embaixo |
| Compressor, reciclador, forno de ferro, forno de indução, enlatadora | só a frente | costas e lados |
| Forno elétrico | a frente; parado, o lado esquerdo mostra o quadro de cima e o direito o de baixo (para quem olha a frente), e trabalhando os dois mostram o quadro lateral | costas |
| Eletrolisador | os quatro lados | em cima e embaixo; a frente é igual aos lados: o bloco não tem mais frente visível |
| Fabricador de massa | costas e lados | a frente; e a terceira aparência, com amplificador, agora é igual à de trabalho sem amplificador |
| Gerador, gerador geotérmico | só a frente | costas e lados |
| Moinho de água | nada: aceso e apagado são iguais | tudo; a roda agora aparece nos quatro lados |
| Painel solar | nada: aceso e apagado são iguais | tudo; os quatro lados são a carcaça lisa, sem frente visível |
| Moinho de vento | nada: aceso e apagado são iguais | tudo; o rotor agora aparece nos lados esquerdo e direito, e a frente e as costas são lisas |
| Macerador rotativo | só em cima | frente, costas e lados |
| Compressor de singularidade | só a frente | costas e lados |
| Extrator centrífugo | frente, costas e lados | em cima e embaixo |
| Terraformador | só em cima | os quatro lados e embaixo |
| Reator nuclear | os quatro lados | em cima e embaixo |

O MFE ganhou quadros próprios em cima e embaixo, iguais nas duas aparências. Virado para cima ou para baixo, o quadro de cima fica no norte e o de baixo no sul.

O reator nuclear e o terraformador ganharam um quadro próprio embaixo, igual nas duas aparências (antes, embaixo era o quadro de cima). A câmara do reator ganhou os seus em cima e embaixo (antes, a carcaça de máquina).

Os três painéis do Compact Solars têm o mesmo quadro em cima; o que os distingue são os lados e o fundo.
