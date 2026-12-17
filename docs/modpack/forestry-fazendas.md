# Forestry: fazendas (os sete plantadores)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`StructureBlueprint.java`, `StructureConstruction.java` e, em `cultivation/`, `planters/Planter*.java`, `providers/CropProvider*.java`, `Container*.java` e `RenderPlanter.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.cultivation`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `PlanterKind` (o que cada fazenda usa e onde), `Blueprint` (a planta do terreno e o passeio por ela) e `PlanterRule` (o passo de trabalho).

## As sete fazendas

Um plantador limpa o terreno em volta dele, põe o solo e a água e planta. Os sete funcionam do mesmo jeito; mudam os materiais e o desenho do terreno.

| Fazenda | Item de solo → bloco posto | Entulho → item guardado | Muda → o que é plantado |
|---|---|---|---|
| Arboreto (`arboretum`) | húmus → húmus | areia → areia | muda de seringueira → muda de seringueira de fazenda; qualquer outra muda do jogo (as azaleias não são mudas) → muda de fazenda |
| Plantação de Seringueiras (`rubber_plantation`) | húmus → húmus | areia → areia | só a muda de seringueira → muda de seringueira de fazenda |
| Fazenda (`forestry_farm`) | terra → terra arada | terra → **areia** | sementes de trigo → trigo |
| Fazenda de Abóboras (`pumpkin_farm`) | terra → terra arada | terra → **areia** | sementes de abóbora ou de melancia → o caule de cada uma |
| Fazenda de Turfa (`peat_bog`) | solo de pântano → solo de pântano | terra → terra | não planta |
| Fazenda de Cogumelos (`mushroom_farm`) | micélio → micélio | terra → terra | cogumelo vermelho ou marrom → cogumelo de fazenda |
| Fazenda de Fungo do Nether (`netherwart_farm`) | areia das almas → areia das almas | terra → **areia** | fungo do Nether → fungo do Nether |

O arboreto confere a muda de seringueira antes das outras, porque ela também é uma muda.

**Terreno.** As posições contam a partir do plantador, em (0, 0, 0). O miolo, onde ele fica, nunca é limpo.

| Fazenda | Limpeza: caixa | Casas por camada: limpas / deixadas em paz | Solo | Água | Plantas |
|---|---|---|---|---|---|
| Arboreto e Plantação de Seringueiras | 15 × 10 × 15, de (-7, 0, -7) | 120 / 105 | 88, em y 0 | — | 44, em y 1 |
| Fazenda | 15 × 6 × 15, de (-7, 0, -7) | 176 / 49 | 128, em y 0 | 16 | 128, em y 1 |
| Fazenda de Abóboras | 13 × 7 × 13, de (-6, **-1**, -6) | 130 / 39 | 126, em y -1 | 4 | 62, em y 0 |
| Fazenda de Turfa | 15 × 6 × 15, de (-7, 0, -7) | 176 / 49 | 128, em y 0 | 16 | — |
| Fazenda de Cogumelos | 17 × 10 × 17, de (-8, 0, -8) | 240 / 49 | 88, em y 0 | — | 44, em y 1 |
| Fazenda de Fungo do Nether | 15 × 6 × 15, de (-7, 0, -7) | 176 / 49 | 128, em y 0 | — | 128, em y 1 |

- **Arboreto, seringueiras e cogumelos:** o solo é um anel de duas casas de largura, de (-6, -6) a (6, 6), em volta de um miolo de 9 × 9. As plantas ficam nele em xadrez. Nas duas fazendas de árvores a limpeza não mexe na borda de uma casa da caixa.
- **Fazenda, turfa e fungo do Nether:** um anel de três casas de largura, de (-7, -7) a (7, 7), em volta de um miolo de 9 × 9. A cada três casas, no meio da largura, há uma casa de água cercada de solo. A fazenda de fungo do Nether deixa essas casas vazias.
- **Abóboras:** dois campos de 5 × 13, a oeste e a leste de um corredor de três fileiras onde fica o plantador. O solo fica uma camada abaixo dele, e as plantas na altura dele, com fileiras vazias para os frutos.

Exemplo: um arboreto em (0, 64, 0) põe húmus de (-6, 64, -6) a (6, 64, 6), menos no quadrado de 9 × 9 do meio, e planta em y 65.

## Telas

Todo plantador tem 12 compartimentos: 0 a 3 para o solo, 4 a 7 para as mudas, 8 a 11 para o entulho. À mão, qualquer item entra em qualquer um. A tela mostra só os grupos que a fazenda usa; os outros continuam existindo.

| Tela | Fazendas |
|---|---|
| os três grupos | arboreto, seringueiras, abóboras e cogumelos |
| solo e mudas | fazenda e fungo do Nether |
| solo e entulho | turfa |

A fazenda e a de fungo do Nether também guardam entulho, só que ele não aparece na tela.

## Um passo de trabalho

Código: `PlanterRule`. O plantador trabalha com MJ: mínimo 10, máximo 20, ativação 20, capacidade 500. **Todo passo gasta os 20 MJ**, mesmo sem nada a fazer.

**1. Limpeza, uma vez só.** Enquanto o terreno não está limpo, o passo só faz isto: percorre a caixa camada por camada, de baixo para cima, pula o ar sem limite e para no primeiro bloco. Se a casa é de limpar e o bloco não está entre os protegidos (`good-old-times:planter_holy`), ele é quebrado e larga o que solta sem encantamento, mesmo que peça uma ferramenta (a pedra larga pedregulho); senão fica como está. Nos dois casos o passo acaba ali. Quando a caixa termina, o passo seguinte só marca o terreno como limpo. A limpeza nunca se repete: o que for posto ali depois fica.

**2. Água.** O plantador procura a primeira casa de água ainda sem água cujos quatro vizinhos dos lados sejam, cada um, o solo da fazenda ou o seu entulho. Nela põe uma fonte de água, de graça, no lugar do que houver. É no máximo uma por passo.

**3. Solo.** Ele olha até 10 casas do desenho por passo. Para na primeira casa de solo que não tem o solo e que tem ar ou uma camada de neve em cima:

- Se ali está o bloco de entulho, ele é retirado e um item de entulho entra nos compartimentos 8 a 11. Quando o entulho é terra, a grama também conta. Com os compartimentos cheios, o item se perde. Isso acontece **mesmo sem solo para pôr**, e então a casa fica vazia.
- Com o item de solo num dos compartimentos 0 a 3, o solo é posto e um item é gasto.
- O passeio continua nessa casa até o solo estar lá. Sem item de solo, ele espera ali.

**O solo entra no lugar de qualquer bloco, protegido ou não.** Um baú, ou outro bloco que guarda itens, posto onde vai o solo e com ar em cima é trocado pelo solo: o que estava dentro cai no chão e o próprio bloco se perde, como no original. Um bloco em cima dele evita a troca.

**Húmus e solo de pântano** passam um pelo outro nos passos 2 e 3, porque no original são o mesmo bloco: o arboreto não troca o solo de pântano que encontra no seu anel, e a fazenda de turfa não troca o húmus. O que o plantador põe é sempre o seu próprio solo.

**4. Plantio.** Só quando o passo 3 não pôs solo. O plantador olha até 10 casas do desenho das plantas e planta na primeira que tem ar e, logo abaixo, o solo **exato** da fazenda: o arboreto e a plantação de seringueiras nunca plantam sobre solo de pântano. Planta no máximo uma muda por passo, e o passeio segue para a casa seguinte.

A muda usada é a primeira que aparece nos compartimentos 0 a 7, incluindo os de solo. Se ela está no compartimento 0, nada é plantado.

**5. Entulho.** No fim de cada passo, o que está nos compartimentos 8 a 11 é empurrado para os canos ou inventários vizinhos, pela regra de saída de `forestry-cultivo.md`. Durante a limpeza isso não acontece.

## Automação

Por qualquer face:

- o item de solo entra só nos compartimentos 0 a 3;
- um item que a fazenda planta entra só nos compartimentos 4 a 7;
- nada mais entra;
- só o item de entulho da fazenda sai, e só dos compartimentos 8 a 11.

Por isso um cano nunca põe uma muda no compartimento 0. Só a mão faz isso.

## Dados salvos

| Chave | O que guarda |
|---|---|
| `IsCleared` | se o terreno já foi limpo |
| `SiteCursor` | onde está a limpeza |
| `SoilCursor` | onde está o passeio do solo |
| `WaterCursor` | onde está o passeio da água |
| `PlantationCursor` | onde está o passeio das plantas (a fazenda de turfa não tem) |

Cada cursor guarda `x`, `y`, `z`, contados do canto da caixa, e `finished`. Os compartimentos e o MJ são salvos como nas outras máquinas. Ao recarregar o mundo, o plantador continua de onde parou.

## Diferenças e manias

- **Compartimento 0.** O original trata o número 0 como "nenhuma muda". Uma muda posta à mão no primeiro compartimento nunca é plantada e ainda segura todas as outras; nos compartimentos 1 a 3 ela é plantada. Mantido.
- **Passo à toa.** Um plantador sem nada a fazer gasta os mesmos 20 MJ por passo. Mantido.
- **Sem solo, o plantio continua.** O passeio do solo espera na casa que falta, mas o plantador segue plantando onde o solo já está.
- **Entulho sem destino.** Com os compartimentos de entulho cheios, o que é desenterrado se perde. Mantido.
- **Cursor da água.** O original salvava o cursor do solo e, ao carregar, usava-o também para a água. Aqui o da água é salvo à parte.
- **Aviso de "pronto".** O original salvava também um aviso de obra completa que nunca lia. Aqui ele não existe.
- **Todas as mudas.** O original só conhecia as quatro mudas da 1.2.5, um bloco só; aqui vale todo item cujo bloco é uma muda do jogo (veja Azaleias, abaixo), e todas viram a mesma muda de fazenda, que cresce como carvalho.
- **Item deitado.** No mundo o plantador fica de pé, com a base embaixo. Na mão e no inventário o original o desenha deitado de lado, com a base a leste e o teto a oeste. Mantido.
- **Azaleias.** Para o plantador, muda é o item cujo bloco é uma muda do jogo: o propágulo de mangue vale, e as duas azaleias, que estão em `#minecraft:saplings` mas são arbustos, não são plantadas nem seguram as outras mudas.
