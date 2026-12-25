# Equivalent Exchange 2: ferramentas

As dezesseis ferramentas de matéria do Equivalent Exchange 2 1.4.6.7, em palavras próprias: sete de matéria escura, sete de matéria vermelha, o Katar Vermelho e a Estrela da Manhã Vermelha. O código fica em `com.goodoldtimes.ee2.tool` e o registro em `Ee2Tools`; a tabela que gera nomes, receitas e testes é `tools/tables/ee2-tools.json`.

Os números `arquivo:linha` apontam para `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. `c` é o nível de carga. As formas das áreas e a ordem das células estão em `equivalent-exchange-2-areas.md`; o combustível, os modos e a trouxa, em `equivalent-exchange-2-poder.md`.

## O que é igual em todas

- Não empilham, não se desgastam e não aceitam encantamento. A barra mostra a carga.
- A tecla de carga sobe o nível, até 2 nas escuras, 3 nas vermelhas e 4 no katar e na estrela (as linhas `super(i, …)` de cada classe). Só funcionam na barra rápida.
- **Velocidade.** Cada uma cava depressa os blocos do seu tipo; nos outros a escura vale 1 e a vermelha 2 (`ItemDarkTool.java:27`, `ItemRedTool.java:28`), e as espadas 1,5 (`ItemDarkSword.java:113`). O "tipo" era o material do bloco; aqui são as tags de ferramenta do jogo atual.
- **O que cai de uma área** sai junto, numa trouxa. No clique ela fica no bloco clicado; no ar e na soltura, na célula da cabeça; nos modos de mineração, meio bloco acima do bloco quebrado (`ItemDarkPickaxe.java:113,138,165`).
- **Clique e ar.** Na 1.2.5, um clique num bloco que o item não dava por encerrado era seguido do uso no ar, na mesma hora (`minecraft-1.2.5-forge/net/minecraft/client/Minecraft.java:988-1007`). Por isso o machado, a enxada e a tesoura agem duas vezes num clique. O jogo atual não faz isso sozinho; o nosso item chama as duas ações.

## Números

O dano é o total do golpe. Na 1.2.5 ele não dependia do ritmo dos golpes. A velocidade de ataque do jogo atual não existia: cada ferramenta tem a da melhor do jogo do mesmo tipo (martelos e estrela como picareta, katar como espada, tesouras como a mão).

| Ferramenta | Dano escura / vermelha | Velocidade no seu tipo, escura / vermelha | Linhas |
|---|---|---|---|
| Picareta | 9 / 11 | 12+12c / 16+16c | `ItemDarkPickaxe.java:36-52`, `ItemRedPickaxe.java:35-49` |
| Pá | 7 / 10 | 14 / 18, com ou sem carga | `ItemDarkSpade.java:16`, `ItemRedSpade.java:16` |
| Martelo | 15 / 19 | 14, ou 30 com qualquer carga, nos dois | `ItemDarkHammer.java:35-43`, `ItemRedHammer.java:35,58-63` |
| Machado | 1 / 17 | 14+2c / 18+2c | `ItemDarkAxe.java:9-18`, `ItemRedAxe.java:14-19` |
| Enxada | 9 / 13 | 14+4c / 18+4c, só em terra e grama | `ItemDarkHoe.java:17-26`, `ItemRedHoe.java:17-26` |
| Espada | 12 / 14 | 15, só em teia | `ItemDarkSword.java:21,113`, `ItemRedSword.java:19` |
| Tesoura | 12 / 17 | 15 em folhas, trepadeira e teia; 5 em lã | `ItemDarkShears.java:21,57-61`, `ItemRedShears.java:21,56-60` |
| Katar | 23 | plantas e lã como a tesoura; terra 18+4c; madeira 18+2c | `ItemRedKatar.java:30,88-100` |
| Estrela da manhã | 21 | pedra 16+16c; terra 18+4c; todo o resto 2+4c | `ItemRedMace.java:48-64` |

- O machado escuro bate como a mão vazia: é o único que não herda a classe das ferramentas (`ItemDarkAxe.java:9`, `ItemEECharged.java:60`). Pelo mesmo motivo ele aparece na mão deitado, como um item comum, e não como ferramenta.
- As picaretas e a estrela quebram em instantes o bloco de matéria escura e o pedestal; o bloco de matéria vermelha, só a picareta vermelha e a estrela (`ItemDarkPickaxe.java:39-52`, `ItemRedMace.java:53,62`).

## Receitas

`M` é a matéria da ferramenta. Nas escuras, `D` é diamante; nas vermelhas, `D` é matéria escura e `T` é a mesma ferramenta de matéria escura, com qualquer carga (`EEMaps.java:1088-1147`).

| Ferramenta | Escura | Vermelha |
|---|---|---|
| Picareta | `MMM`, ` D `, ` D ` | `MMM`, ` T `, ` D ` |
| Pá | ` M `, ` D `, ` D ` | ` M `, ` T `, ` D ` |
| Enxada | `MM `, ` D `, ` D ` | `MM `, ` T `, ` D ` |
| Espada | ` M `, ` M `, ` D ` | ` M `, ` M `, ` T ` |
| Machado | `MM `, `MD `, ` D ` | `MM `, `MT `, ` D ` |
| Tesoura | ` M`, `D ` | ` M`, `T ` |
| Martelo | `MDM`, ` D `, ` D ` | `MDM`, ` T `, ` D ` |

O katar não tem forma: tesoura, machado, espada e enxada vermelhas e cinco matérias vermelhas. A estrela: martelo, picareta e pá vermelhos e seis matérias vermelhas.

## Picareta

- **Minerar:** a tecla extra troca o modo (1, três na vertical, três na horizontal, três em profundidade). Tudo de graça, com ou sem carga (`ItemDarkPickaxe.java:55-165`).
- **Clicar num minério**, com carga 1 ou mais: cai o veio inteiro, de graça. Um clique em outro bloco só balança o braço.
- **No ar, ou ao soltar a tecla:** cai o veio de cada minério a até 2 células da cabeça, cada um com o seu som (`ItemDarkPickaxe.java:169-186,263-274`).
- Um veio com ramificações cai em mais de uma trouxa: o original solta o que juntou no fim de cada ramo (`ItemDarkPickaxe.java:293`).

## Pá

- **Minerar:** os mesmos modos da picareta, em terra, areia, cascalho e afins.
- **Clicar**, com carga 1 ou mais: um quadrado de lado 2c+1. Pede uma unidade de combustível em cada bloco e não gasta nenhuma (`ItemDarkSpade.java:210-223`).
- **Clicar em cascalho:** o veio de cascalho, a 1 unidade por bloco; para quando o combustível acaba (`ItemDarkSpade.java:293-301`).
- No ar e ao soltar a tecla ela não faz nada.

## Martelo

- **Minerar:** com o modo ligado pela tecla extra, 3 × 3 em volta do bloco quebrado, de graça.
- **Clicar**, com carga 1 ou mais: um cubo de lado 2c+1 da face para dentro, a 1 unidade por bloco (`ItemDarkHammer.java:158-169`).
- No ar e ao soltar a tecla ele não faz nada.
