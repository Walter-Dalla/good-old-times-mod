# Texturas: faces das máquinas

As faces dos blocos abaixo são os quadros originais, cortados por `tools/cut-sprites.py` da tabela `tools/tables/sprites/texfaces.json`. O original dá um quadro a cada face, escolhido pelo lado e pela frente do bloco (`sideAndFacingToSpriteOffset`), e outro conjunto para o bloco trabalhando. Faces com o mesmo quadro usam o mesmo arquivo; `_on` é o quadro de trabalho, só onde ele difere.

O quadro de cima e o de baixo não giram com o bloco, como no 1.2.5 (`uvlock` no estado do bloco).

## Continua desenhado

Nenhuma face destes módulos. As telas (`gui/`) são de outra lista.

- `ic2_machines`: nenhuma.
- `ic2_generators`: nenhuma.

## O que muda de aparência no jogo

Antes, a frente e os lados de toda máquina acendiam. O original acende menos, e isto se nota no jogo:

| Bloco | O que muda ao trabalhar | O que deixou de mudar |
|---|---|---|
| Macerador | só em cima | frente e lados |
| Extrator | frente, costas e lados | nada (em cima e embaixo nunca mudam) |
| Compressor, reciclador, forno de ferro, forno de indução, enlatadora | só a frente | costas e lados |
| Forno elétrico | a frente; parado, o lado esquerdo mostra o quadro de cima e o direito o de baixo (para quem olha a frente), e trabalhando os dois mostram o quadro lateral | costas |
| Eletrolisador | os quatro lados | nada; a frente é igual aos lados: o bloco não tem mais frente visível |
| Fabricador de massa | costas e lados | a frente; e a terceira aparência, com amplificador, agora é igual à de trabalho sem amplificador |
| Gerador, gerador geotérmico | só a frente | costas, lados, em cima e embaixo |
| Moinho de água | nada: aceso e apagado são iguais | tudo; a roda agora aparece nos quatro lados |
| Painel solar | nada: aceso e apagado são iguais | tudo; os quatro lados são a carcaça lisa, sem frente visível |
| Moinho de vento | nada: aceso e apagado são iguais | tudo; o rotor agora aparece nos lados esquerdo e direito, e a frente e as costas são lisas |

O MFE ganhou quadros próprios em cima e embaixo, iguais nas duas aparências. Virado para cima ou para baixo, o quadro de cima fica no norte e o de baixo no sul.
