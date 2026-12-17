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

## Um passo de trabalho

Código: `HarvesterRule.work`.

Todos têm reservatório de MJ com mínimo 20, máximo 40, ativação 40 e capacidade 500. Quando há os 40 MJ da ativação, o colhedor dá um passo:

1. **Há um bloco marcado** pelo corte anterior: o colhedor desfaz a marca e olha só esse bloco.
   - Sem planta ali, o passo não valeu e **não gasta MJ**.
   - Com planta, corta se estiver no ponto, marca o próximo bloco e gasta os MJ.
   - Neste caso ele não recolhe nada do chão nem entrega nada.
2. **Não há bloco marcado:** continua a varredura, olhando no máximo **200** blocos, e para no primeiro que esteja no ponto, que é cortado. Depois recolhe o que está caído, entrega o que tem e, se a área acabou, volta ao começo. Este passo sempre gasta os MJ, mesmo sem achar nada.

A coluna de uma árvore não tem limite de altura: o colhedor segue um tronco que sai da área.

## Produtos e itens caídos

São 8 compartimentos, sem tela: os de 0 a 3 guardam o que foi cortado, e os de 4 a 7 o que foi recolhido do chão. Tudo cai no chão quando o bloco é quebrado.

**O que foi cortado:** cada pilha procura o primeiro compartimento vazio, ou com o mesmo item abaixo do limite. Se ela não cabe **inteira** nesse compartimento, é perdida, e o seguinte não é tentado. Se nenhum compartimento serve, ela e as outras pilhas do mesmo corte são perdidas. Exemplo: com 62 fatias de melancia no primeiro compartimento, um corte que dá 5 fatias se perde todo, mesmo com outros compartimentos vazios.

**O que está caído:** só os itens da lista do colhedor, dentro da área. A pilha vai inteira para o primeiro compartimento de 4 a 7 em que caiba. Se não cabe em nenhum, fica no chão.

## Automação

- **Entrada:** nenhuma, por nenhuma face.
- **Retirada por cano ou funil:** no lenhador e no colhedor de borracha, o que se recolhe do chão (mudas, frutas, resina) sai por cima e por baixo, e o resto pelos quatro lados. Quem decide é o item, não o compartimento. Nos outros, tudo sai por todas as faces.
- **Entrega pelo próprio colhedor:** `forestry-cultivo.md`, seção Saída.

## Dados salvos

Os 8 compartimentos, os MJ, o aviso de área terminada, a posição da varredura e o bloco marcado. Ao recarregar o mundo, o colhedor continua de onde parou, até no meio de um tronco.

## Diferenças e manias

- **Madeira:** o original dava carvalho para toda árvore. Aqui cada árvore dá o seu próprio tronco (decisão do dono).
- **Troncos novos:** contam todos os troncos naturais do mundo normal, também os de madeiras que não existiam na 1.2.5.
- **Varredura salva:** o original esquecia a posição e o bloco marcado ao recarregar. Aqui os dois são salvos (regra do dono, 2026-12-15). Um bloco marcado que já não tem planta só custa um passo sem gasto.
- **Pilhas caídas:** o original tirava a entidade inteira do chão e guardava um item só. Aqui vai a pilha inteira, enquanto couber, para nada se perder.
- **Perda no corte:** a perda do que não cabe inteiro é do original e foi mantida.
- **O que cada planta solta** é o do jogo atual. No cogumelo gigante isso muda o talo: na 1.2.5 ele podia dar cogumelos como o chapéu, e hoje não solta nada sem toque suave.
- **Seringueira:** o corte nunca dá resina. A resina que o lenhador guarda é a que já estava caída no chão.
- **Cantos da varredura:** o canto de início nunca é olhado, como em toda varredura do Forestry (`forestry-cultivo.md`, seção Varredura da área).
