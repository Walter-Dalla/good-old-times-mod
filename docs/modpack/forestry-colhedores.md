# Forestry: colhedores

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/cultivation/` (`harvesters/Harvester*.java`, `providers/Crop*.java` e `providers/CropProvider*.java`), com a madeira de seringueira do IndustrialCraft 2 1.95b (`BlockRubWood.java`) e os valores do pacote em `original/config/forestry/base.conf`. Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.cultivation`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A varredura da área (`AreaCursor`) e a saída por canos e baús (`FarmOutputRule`) estão em `forestry-cultivo.md`.

## Os nove colhedores

Código: `HarvesterKind`.

A área tem 21 × 21 blocos, com o colhedor no meio, e começa duas camadas abaixo dele.

| Colhedor | Corta | Altura da área | Recolhe do chão |
|---|---|---|---|
| Lenhador (`logger`) | árvores e seringueiras | 13 | muda de carvalho, maçã, maçã dourada, muda de seringueira, resina |
| Colheitadeira (`combine`) | trigo | 13 | nada |
| Colhedor de Abóboras (`pumpkin_harvester`) | abóboras e melancias | 13 | nada |
| Turfeira (`turbary`) | solo de pântano maduro | 6 | nada |
| Colhedor de Cactos (`cacti_harvester`) | cactos | 6 | nada |
| Colhedor de Cogumelos (`mushroom_picker`) | cogumelos gigantes | 13 | nada |
| Colhedor de Cana-de-Açúcar (`sugar_cane_harvester`) | cana-de-açúcar | 6 | nada |
| Colheitadeira Infernal (`infernal_combine`) | fungo do Nether | 13 | nada |
| Colhedor de Borracha (`rubber_harvester`) | seringueiras | 13 | muda de seringueira, resina |

O que cada planta dá, e quando está no ponto:

| Planta | No ponto quando | Dá | Fica no lugar |
|---|---|---|---|
| árvore | o bloco é um tronco natural do mundo normal | o que o próprio tronco solta: cada árvore dá a sua madeira | ar |
| seringueira | o bloco é madeira de seringueira, com ou sem resina | **uma madeira de seringueira e mais nada** | ar |
| trigo | idade 7 | o que o trigo solta | ar |
| abóbora, melancia | sempre | o que o bloco solta | ar |
| solo de pântano | maturidade 3 | uma turfa | terra |
| cacto, cana | os dois blocos de baixo são da mesma planta | o que o bloco solta | ar |
| cogumelo gigante | o bloco é do chapéu ou do talo | o que o bloco solta | ar |
| fungo do Nether | idade 3 | o que a planta solta | ar |

As mudas do jogo e as mudas de fazenda contam como planta, mas nunca estão no ponto. A muda de seringueira do IC2 não conta.

**Próximo bloco:** depois de cortar um bloco de árvore, de seringueira ou de cogumelo gigante, o colhedor marca onde cortar no passo seguinte: o bloco **mais alto** da coluna sem falhas acima do que foi cortado. Se não há nenhum acima, o **mais baixo** da coluna abaixo. Se também não há, nenhum. Todo tronco natural conta como a mesma planta, mas madeira de seringueira e tronco não se misturam. As outras plantas não marcam nada.

Exemplo: um tronco de quatro blocos, encontrado pelo bloco 1, o da base. Depois dele sai o 4 (o mais alto acima do 1). Acima do 4 não há nada, então vem o 2 (o mais baixo da coluna que sobrou), e por fim o 3 (o único acima do 2).
