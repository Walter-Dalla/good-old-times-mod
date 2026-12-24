# Texturas originais: Wireless Redstone (WR-CBE)

Recortadas por `tools/cut-sprites.py` das linhas de `tools/tables/sprites/wireless.json` e `wireless-screens.json`, do `WR-CBE Core-Client 1.2.2.zip` e do `WR-CBE Addons-Client 1.2.2.zip`. O número é o índice na folha. As exceções estão nas seções "Triangulador" e "Desenhada por nós".

## Itens do núcleo (`codechicken/wirelessredstone/core/wireless1.png`)
- `item/obsidian_stick.png`: 0.
- `item/stone_bowl.png`: 1.
- `item/rether_pearl.png`: 2.
- `item/wireless_transceiver.png`: 3.
- `item/blaze_transceiver.png`: 4.
- `item/receiver_dish.png`: 5.
- `item/blaze_receiver_dish.png`: 6.

## Itens dos addons (`codechicken/wirelessredstone/addons/addons1.png`)
- `item/wireless_sniffer.png`: 0.
- `item/wireless_remote_tint.png`: 1, a região que o original pinta com a cor da frequência (`RemoteTexManager`): vai por cima do sprite do controle, tingida.
- `item/wireless_remote.png`: 2 (controle desligado).
- `item/wireless_remote_on.png`: 3 (controle ligado).
- `item/wireless_map.png`: 6.
- `item/rep.png`: 7.
- `item/private_sniffer.png`: 8.
- `item/wireless_triangulator.png`: 5 (o anel) com o 4 (o degradê) por cima, como o `TriangTexManager` compõe (linha `layers`).

O localizador (tracker) não tem ícone no original: o item é o modelo 3D do próprio rastreador, e não há `item/wireless_tracker.png`.

## Fonte da agulha do triangulador
- `gui/wirelessredstone/triangulator_source.png`: tira de 16x32 do `addons1.png`, o 4 (o degradê que a frequência tinge) em cima e o 5 (o anel) embaixo. O `addons/triang.png` não é cortado: é uma folha que o original sobrescreve em execução.

## Triangulador: escritas por `tools/textures/wirelessredstone.py`
Quem as grava e confere é `tools/gen-textures.py`.
- `item/wireless_triangulator_tint.png`: o degradê que a frequência tinge, a metade de cima de `triangulator_source.png`. É o sprite 4 do original, copiado.
- `item/wireless_triangulator_needle_tip_<n>.png`: a ponta da agulha, 104 arquivos, de 0 a 103.
- `item/wireless_triangulator_needle_side_<n>.png`: as costas e as laterais da agulha, outros 104, com os mesmos números.

Os 208 da agulha são desenhados por nós, em branco, com a conta de `NeedleRule`: o original pintava a agulha em código, a cada tique, e ela só tem 104 desenhos diferentes. O número cresce com o ângulo, a partir de 0. É o mesmo caso das 32 posições do ponteiro do localizador de habitat do Forestry.

## Telas e folhas de entidade, arquivos inteiros
- `gui/wirelessredstone/frequency_large.png`: `core/guiWirelessLarge.png`.
- `gui/wirelessredstone/frequency_small.png`: `core/guiWirelessSmall.png`.
- `gui/wirelessredstone/arrow.png`: `core/arrow.png`.
- `gui/wirelessredstone/sniffer.png`: `addons/guiSniffer.png`.
- `entity/wirelessredstone/bolt_redstone.png`: `core/lightning_redstone.png`.
- `entity/wirelessredstone/bolt_glowstone.png`: `core/lightning_glowstone.png`.
- `entity/wirelessredstone/hedron.png`: `core/hedronmap.png` (16x32), o icosaedro do rastreador.

## Desenhada por nós
- `misc/white.png`: toda branca, 2x2 (`tools/textures/wirelessredstone_map.py`). A camada do mapa sem fio a tinge; o original desenha sem textura.
