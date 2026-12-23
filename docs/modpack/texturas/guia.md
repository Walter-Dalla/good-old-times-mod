# Telas originais das máquinas do IndustrialCraft 2 e dos Advanced Machines (lane guia)

As telas abaixo são as folhas originais inteiras (256 × 256), copiadas por `tools/cut-sprites.py` da tabela `tools/tables/sprites/guia.json`. Antes da troca, os espaços de cada menu e os retângulos de medidor, seta e barra de cada tela foram comparados com os números do `Container` e do `Gui` originais.

## Continua desenhado

Nenhuma tela destes módulos.

- `ic2_machines`: nenhuma.
- `ic2_generators`: nenhuma.
- `ic2_reactor`: nenhuma.
- `advancedmachines`: nenhuma.

## Máquinas

Todos os espaços são iguais aos do original.

- **Macerador, extrator, compressor, forno elétrico e reciclador:** cada um tem a sua folha, com uma seta de desenho próprio (antes, `electric_machine.png` servia às cinco). O menu envia ao cliente qual é a máquina, mais um número entre os que já sincronizava; até ele chegar, aparece a folha do forno elétrico, de seta simples.
- **Forno de ferro:** o original usa a tela da fornalha do próprio jogo (`GuiIronFurnace.java:26`). A de hoje é igual ponto a ponto, no painel, na chama e na seta: a tela usa `minecraft:textures/gui/container/furnace.png` e os sprites `container/furnace/lit_progress` e `burn_progress`, e o mod não tem arquivo próprio. A chama tem 12 passos e mostra sempre ao menos 2 linhas enquanto há combustível.
- **Enlatadora:** a barra cheia é lida em (176, 15) da folha, não em (176, 30).
- **Eletrolisador, forno de indução e fabricador de massa:** só a imagem mudou.
- **Setas:** têm uma coluna a mais que o progresso, como no original (antes, a última coluna nunca enchia).

## Geradores e reator

Todos os espaços são iguais aos do original. Diferenças na folha, corrigidas em `GeneratorScreen`:

| Tela | O que mudou |
|---|---|
| Moinho de vento | o aquecimento é lido em (176, 14) da folha, não em (190, 0) |
| Gerador geotérmico | a barra cheia é lida em (177, 19), não em (176, 14) |
| Gerador | a chama tem 12 passos e mostra sempre ao menos 2 linhas enquanto há combustível (antes, 14 passos a partir de 0) |

O reator tem uma folha por largura da grade, de 3 a 9 colunas: `nuclear_reactor_<n>.png` é `GUI6by<n>.png` (`GuiNuclearReactor.java:29`).

## Advanced Machines

`rotary_macerator.png`, `singularity_compressor.png` e `centrifuge_extractor.png` são `GUIRotary.png`, `GUISingularity.png` e `GUICenterfuge.png`. Todos os espaços e retângulos são iguais aos do original, menos a altura da seta: 16 linhas, não 17. A seta de cada máquina agora tem o desenho próprio do original, e as saídas ficam numa moldura só.

## Compact Solars

A folha do painel solar é também a dos três painéis do Compact Solars, que no original usam a do IC2 (`GUISolar.java:27`); o arquivo do mod não traz tela própria.
