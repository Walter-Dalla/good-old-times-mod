# Texturas: faces dos blocos restantes do IndustrialCraft 2

As faces de cima e de baixo dos blocos abaixo são os quadros originais, cortados por `tools/cut-sprites.py` da tabela `tools/tables/sprites/texrest.json`. A frente, os lados e alguns topos já vinham de `texb.json`. A regra das faces é a mesma de `texfaces.md`, e em cima e embaixo o quadro não gira com o bloco.

## Continua desenhado

Nenhuma face destes blocos. As telas (`gui/`) são de outra lista.

## Quadros iguais, sem arquivo novo

- Bomba, cofre pessoal e máquina de troca: as costas são o quadro dos lados.
- Crop-Matron e minerador: a frente é igual aos lados e às costas; o bloco não tem frente visível.
- Bomba, minerador e teletransportador: em cima e embaixo o quadro é o mesmo parado e trabalhando.
- Minerador e teletransportador: trabalhando, todas as faces são iguais às do bloco parado (os arquivos `_active` são o mesmo quadro).
- Bobina de Tesla: as seis faces são o mesmo quadro; nada mudou nela.

## O que muda de aparência no jogo

| Bloco | O que muda |
|---|---|
| Crop-Matron | em cima, o quadro com o símbolo verde; embaixo, metal escuro liso (antes, os dois mostravam o quadro lateral) |
| Bomba | em cima, metal claro liso; embaixo, metal escuro liso (antes, o quadro lateral, que também mudava com a bomba trabalhando) |
| Minerador | em cima, metal claro liso; embaixo, a boca escura do cano (antes, o quadro lateral) |
| Cofre pessoal | embaixo, metal escuro liso (antes, o painel de cima); o painel de cima não gira mais com o bloco |
| Máquina de troca | embaixo, metal escuro liso (antes, o quadro de cima) |
| Teletransportador | embaixo, metal claro liso (antes, o quadro de cima) |
| Magnetizador | embaixo, metal escuro liso (antes, o quadro de cima) |

O cofre pessoal e a máquina de troca, na mão, não viram mais a frente para o jogador, como as outras máquinas do IndustrialCraft 2; no inventário a frente continua visível. As partículas ao quebrar esses dois blocos vêm do quadro das costas, igual ao dos lados (antes, da frente).
