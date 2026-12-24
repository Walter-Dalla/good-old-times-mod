# RedPower 2: fornalha de liga

Fonte: **RedPower 2 pr5b2**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/RedPowerCore-2.0pr5b2/` (`eloraam/base/TileAlloyFurnace.java`, `TileAppliance.java`, `ContainerAlloyFurnace.java`, `BlockAppliance.java`, `RenderAlloyFurnace.java`, `eloraam/core/CraftLib.java`, `CoreLib.java` e `RedPowerBase.java`). Este documento descreve o comportamento em palavras próprias. Visão geral: `redpower-2.md`.

Regras puras: `AlloyMatch` (como uma receita casa e consome) e `AlloyFurnaceRule` (o tique), no pacote `com.goodoldtimes.redpower.base`.

## Bloco

- Receita: oito blocos de tijolos em anel, com o centro da grade vazio.
- Pedra, dureza 2, qualquer picareta.
- A frente fica voltada para quem coloca o bloco.
- Enquanto queima: a frente acesa, luz 13, chama e fumaça saindo da metade de baixo da frente. Apagada, não emite luz.
- Clique direito abre a tela; agachado, não abre.
- Ao quebrar, o conteúdo dos 11 espaços cai no chão.

## Inventário

| Espaço | Uso |
|---|---|
| 0 a 8 | entradas, em grade 3 x 3 (a posição do item não importa) |
| 9 | combustível |
| 10 | saída; o jogador só retira |

Pilhas de até 64. Funis e tubos alcançam os espaços pela face, vista a partir da frente do bloco:

| Face | Espaços |
|---|---|
| topo | as nove entradas |
| lado no sentido horário a partir da frente, visto de cima (frente ao norte: leste) | combustível |
| lado oposto a esse (frente ao norte: oeste) | saída |
| frente, trás e fundo | nenhum |

Para quem olha a frente do bloco, o combustível entra pela esquerda e o resultado sai pela direita.

Shift-clique: de qualquer espaço da fornalha vai para o inventário do jogador; do inventário do jogador vai só para as entradas, nunca para o combustível, mesmo que o item queime.

## Operação

Uma operação leva **200 tiques**. Cada tique segue esta ordem:

1. Com fogo aceso, o tempo de queima desce 1; se chegou a 0, o bloco se apaga.
2. A fornalha verifica se pode fundir: uma receita casa com as entradas e o resultado cabe na saída (saída vazia, ou o mesmo item com a soma dentro de 64 e do limite da pilha). A resposta vale para o resto do tique.
3. Sem fogo e podendo fundir, ela toma um combustível: o tempo de queima e a queima total passam a ser o valor dele, e o bloco se acende. Um item que não queima não é tomado.
4. Com fogo e podendo fundir, o progresso sobe 1; ao chegar a 200 volta a 0, as entradas são consumidas e o resultado vai para a saída. Faltando uma das duas condições, o progresso volta a 0.

Duas particularidades que o jogador percebe:

- **O combustível só é tomado quando há o que fundir** e o resultado cabe. O fogo já aceso, porém, continua queimando sem receita.
- **O progresso não espera.** Um único tique sem fogo ou sem receita zera a operação, em vez de diminuir aos poucos como na fornalha do jogo.

Se o fogo acaba e há outro combustível, a troca acontece no mesmo tique: o bloco não pisca e a operação continua. Como o combustível tomado já conta no tique em que entra, um de 1600 tiques faz exatamente 8 operações, e a nona precisa de outro.

Os valores de combustível são os da fornalha do jogo. Um combustível com recipiente deixa o recipiente no espaço (o balde de lava deixa o balde).

## Campos

| Campo | Valor ao ser criado | Quem escreve | Salvo |
|---|---|---|---|
| 11 espaços | vazios | jogador, automação, operação | sim, os itens |
| queima total | 0 | o passo 3, com o valor do combustível tomado, ou 0 quando não há combustível (o original mantém o valor antigo, sem efeito visível: o tempo de queima já é 0) | sim |
| tempo de queima | 0 | os passos 1 e 3 | sim |
| progresso | 0 | o passo 4 | sim |
| rotação | 0 (frente ao norte) | a colocação, pela direção em que o jogador olha | sim, como a direção do bloco |
| aceso | não | os passos 1 e 3 | sim, como o estado aceso do bloco |

Os três contadores vão para a tela: a chama mostra o tempo de queima sobre a queima total (vazia quando a queima total é 0), e a seta o progresso sobre 200.

## Tela

Janela de 176 x 166, a textura original. O nome do bloco fica em (60, 6) e o rótulo do inventário em (8, 72), em cinza escuro. Posições em relação ao canto da janela:

- **Chama**, só com fogo aceso: com `l` = tempo de queima x 12 / queima total (inteiro, para baixo), um recorte de 14 x (`l` + 2) em (17, 37 - `l`), tirado da textura em (176, 12 - `l`). Ela some de cima para baixo e, enquanto houver fogo, restam ao menos duas linhas.
- **Seta**, sempre: com `c` = progresso x 24 / 200, um recorte de (`c` + 1) x 16 em (107, 34), tirado da textura em (176, 14). Parada, ela já mostra uma coluna.

A conta fica em `AlloyFurnaceGeometry`, no pacote `com.goodoldtimes.client.redpower`.

## Receitas

Uma receita é uma lista de ingredientes, cada um com uma quantidade, e um resultado.

- **Casar:** para cada ingrediente, somam-se os itens iguais dos nove espaços; a soma precisa chegar à quantidade. Itens de sobra ou alheios à receita não atrapalham.
- **Consumir:** cada ingrediente sai dos primeiros espaços que o têm, até completar a quantidade; o que sobra fica no último espaço tocado. Um espaço esgotado fica vazio, ou com um recipiente, se o item tiver um. Um espaço em que ainda sobram itens não deixa recipiente.
- **Escolher:** quando mais de uma receita casa, vale a primeira na ordem; aqui, a de menor id.
- Ferramentas e armaduras só derretem **sem nenhum dano**.

As 39 receitas:

| Nº | Ingredientes | Resultado |
|---|---|---|
| 1 | 4 redstone + 1 lingote de ferro | 1 lingote de liga vermelha |
| 2 | 4 redstone + 1 lingote de cobre | 1 lingote de liga vermelha |
| 3 | 1 lingote de estanho + 3 lingotes de cobre | 4 lingotes de latão |
| 4 | 1 lingote de estanho + 2 lingotes de ferro | 4 folhas de flandres (`tinplate`) |
| 5 | 1 lingote de prata + 4 nikolita | 1 lingote de liga azul |
| 6 | 8 trilhos | 3 lingotes de ferro |
| 7 | 1 balde | 3 lingotes de ferro |
| 8 | 1 carrinho de mina | 5 lingotes de ferro |
| 9 | 1 porta de ferro | 2 lingotes de ferro (6 no pacote: lá, seis lingotes faziam uma porta; na 26.4 fazem três) |
| 10 | 8 barras de ferro | 3 lingotes de ferro |
| 11 | 1 espada de ferro | 2 lingotes de ferro |
| 12 | 1 picareta de ferro | 3 lingotes de ferro |
| 13 | 1 machado de ferro | 3 lingotes de ferro |
| 14 | 1 pá de ferro | 1 lingote de ferro |
| 15 | 1 enxada de ferro | 2 lingotes de ferro |
| 16 | 1 capacete de ferro | 5 lingotes de ferro |
| 17 | 1 peitoral de ferro | 8 lingotes de ferro |
| 18 | 1 calça de ferro | 7 lingotes de ferro |
| 19 | 1 par de botas de ferro | 4 lingotes de ferro |
| 20 | 1 espada de ouro | 2 lingotes de ouro |
| 21 | 1 picareta de ouro | 3 lingotes de ouro |
| 22 | 1 machado de ouro | 3 lingotes de ouro |
| 23 | 1 pá de ouro | 1 lingote de ouro |
| 24 | 1 enxada de ouro | 2 lingotes de ouro |
| 25 | 1 capacete de ouro | 5 lingotes de ouro |
| 26 | 1 peitoral de ouro | 8 lingotes de ouro |
| 27 | 1 calça de ouro | 7 lingotes de ouro |
| 28 | 1 par de botas de ouro | 4 lingotes de ouro |
| 29 | 9 pepitas de ouro | 1 lingote de ouro |
| 30 | 9 pepitas de ferro | 1 lingote de ferro |
| 31 | 9 pepitas de prata | 1 lingote de prata |
| 32 | 9 pepitas de cobre | 1 lingote de cobre |
| 33 | 9 pepitas de estanho | 1 lingote de estanho |
| 34 | 1 fio fino de cobre | 1 lingote de cobre |
| 35 | 1 fio fino de ferro | 1 lingote de ferro |
| 36 | 8 carvão mineral + 8 areia | 1 tarugo de silício (`silicon_boule`) |
| 37 | 8 carvão vegetal + 8 areia | 1 tarugo de silício (`silicon_boule`) |
| 38 | 1 pastilha de silício + 4 nikolita | 1 pastilha dopada azul (`blue_doped_wafer`) |
| 39 | 1 pastilha de silício + 4 redstone | 1 pastilha dopada vermelha (`red_doped_wafer`) |

São dados em `recipe/alloy_smelting/`, escritos pelo datagen (`RedPowerAlloyData`): `<resultado>_from_<ingrediente principal>`, ou só `<resultado>` quando há uma única receita para ele. Cobre, estanho, prata e as pepitas entram pelas tags `c:ingots/<metal>` e `c:nuggets/<metal>`; o resto, pelo item. Com ferro e cobre juntos, a liga vermelha gasta o ferro, como no original: por isso a receita de cobre se chama `red_alloy_ingot_with_copper_ingot`, que fica depois de `red_alloy_ingot_from_iron_ingot`.

## Conquistas

O original tem uma página "RedPower" com a fornalha de liga e, depois dela, os lingotes de liga vermelha, liga azul e latão (a serra de diamante e a bancada avançada, da mesma página, estão em `redpower-2-serras.md` e `redpower-2-bancada.md`). Ele concede a da fornalha ao fabricá-la e as dos lingotes ao retirá-los do espaço de saída.

Aqui é a aba "RedPower 2", em `good-old-times:redpower/`, com títulos e descrições nossos:

| Id | Vem depois de | Concedida ao ter |
|---|---|---|
| `root` | — | um bloco de tijolos, o único ingrediente da fornalha |
| `alloy_furnace` | `root` | a fornalha de liga |
| `red_alloy` | `alloy_furnace` | o lingote de liga vermelha |
| `blue_alloy` | `alloy_furnace` | o lingote de liga azul |
| `brass` | `alloy_furnace` | o lingote de latão |

## Diferenças

- **Conquista por ter o item.** O original olhava a fabricação e a retirada da saída; aqui basta ter o item no inventário, venha de onde vier. No original a da fornalha vinha depois da conquista da fornalha comum do jogo; aqui, depois da raiz da aba.
- **Ordem das receitas pelo id.** O original usava a primeira receita registrada; aqui as receitas são dados, sem ordem de registro, e vale o menor id em ordem natural de texto. Só importa quando as entradas servem a mais de uma receita.
- **Um bloco com direção e estado aceso.** O original guardava a rotação e o fogo na entidade de um bloco dividido com outros aparelhos; aqui são estados do próprio bloco. O jogador não percebe diferença.
