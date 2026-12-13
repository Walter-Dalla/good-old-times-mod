# BuildCraft: preenchedor

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-builders-3.1.5/` (o preenchedor e os seus padrões) e `buildcraft-client-A-core-3.1.5/` (as duas rotinas comuns aos padrões, os blocos macios e inquebráveis, o registro das receitas de padrão e os modos de máquina). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.buildcraft.builders`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `FillerCells` (o mundo em volta do preenchedor, como os padrões o enxergam; a entidade de bloco o implementa) e `FillerPattern` (os seis padrões).

## Células

Os padrões perguntam três coisas de cada célula:

- **Macia**: conta como vazia. Ar e os blocos que a entidade de bloco declara macios; na 3.1.5, grama alta, camada de neve e água (parada ou correndo).
- **Inquebrável**: nunca quebrada por um padrão. Rocha-mãe e lava (parada ou correndo).
- O resto é um bloco comum.

**Colocar** o material põe um bloco na célula do jeito que um jogador poria: o original usa o item na face de cima da célula de baixo. **Quebrar** solta os itens que o bloco solta e deixa ar.

## Uma chamada, um bloco

Cada chamada de um padrão faz **no máximo um bloco**: coloca um ou quebra um, e responde se o padrão terminou. Nenhum padrão guarda nada entre chamadas: cada chamada lê as células de novo, então um bloco tirado por alguém dentro de uma área já preenchida volta a ser preenchido.

Sem material, um padrão que ainda tem o que preencher acha a célula, não coloca nada e **não termina**.

## As duas rotinas

**Preencher** uma caixa: procura a primeira célula macia andando as alturas de baixo para cima, dentro de cada altura o x e dentro de cada x o z; coloca o material nela. Termina quando nenhuma célula da caixa é macia.

**Esvaziar** uma caixa: procura a camada mais baixa que tem um bloco nem macio nem inquebrável e quebra o **último** desses blocos dessa camada na ordem x e depois z. Termina quando não há nenhum. Rocha-mãe, lava e água ficam onde estão.

## Os padrões

| Número | Padrão | O que faz |
|---|---|---|
| 1 | Preencher (`FILL`) | Preenche a caixa toda. |
| 2 | Aplainar (`FLATTEN`) | Tapa os buracos sob o piso da caixa, depois esvazia acima dele. |
| 3 | Remover (`REMOVE`) | Esvazia a caixa. |

O número é o que a entidade sincroniza para a tela; 0 é nenhum padrão. Segue a ordem em que o original registrou as receitas.

### Aplainar

1. **Buracos.** Começa na altura logo abaixo do piso da caixa e desce. Em cada altura olha as colunas da caixa (x e depois z) que ainda estão abertas: um bloco não macio fecha a coluna para as alturas de baixo; uma célula macia é um buraco. A descida para na primeira altura sem buraco nenhum (ou na altura mínima). Se achou buraco, coloca o material no **último buraco da altura mais funda** e não termina. Assim o fundo é tapado antes do que está acima dele.
2. **Esvaziar.** Sem buraco, esvazia da altura do piso da caixa até a altura **128**, sem olhar o topo da caixa: tudo o que estiver acima do piso, dentro das colunas da caixa, até 128, é quebrado. Termina quando não há mais nada.

## Diferenças

- **Altura mínima do aplainar.** Os buracos são procurados até a altura mínima do mundo atual, não até a altura 0 da 1.2.5 (a mesma adaptação da profundidade da pedreira). A entidade de bloco a passa como `FillerCells.bottomY()`.
- **Teto do aplainar.** O esvaziar do aplainar vai até a altura 128, o número do original, e não até o topo do mundo atual: um morro acima de 128 sobrevive ao aplainar, como na 1.2.5. A entidade de bloco a passa como `FillerCells.topY()`.
