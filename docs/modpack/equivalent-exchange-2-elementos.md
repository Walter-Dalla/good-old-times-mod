# Equivalent Exchange 2: elementos

Os itens de destruição e dos quatro elementos do Equivalent Exchange 2 1.4.6.7, em palavras próprias. Os `Arquivo.java:linha` são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`; os das regras do jogo de 2012, de `minecraft-1.2.5-forge/`. O que é comum aos itens de poder está em `equivalent-exchange-2-poder.md` (barra rápida, tempo pago, combustível) e `equivalent-exchange-2-areas.md` (formas e ações).

## O que vale para todos

- Pilha de 1, na aba "Equivalent Exchange 2". Nenhum se gasta nem é encantável. A barra do item mostra a carga e fica vazia sem ela.
- Carga máxima: catalisador e lente hipercinética 3, lente catalítica 7, amuletos 4, anéis da ignição e zero 4; o vendaval não carrega.
- Na 1.2.5 o `y` de um jogador era o dos olhos: "a cabeça" é o bloco dos pés + 1,62, e as distâncias partem dali, também agachado.
- Um clique num bloco que o item recusava virava o uso no ar, no mesmo clique (`client/Minecraft.java:988-1007`). Onde isso muda o resultado, está dito.
- Toda mudança num bloco respeita quem segura o item: proteção da área inicial, borda do mundo e modo aventura.

## Catalisadores

Destruction Catalyst (`ItemCatalystStone.java`) e Catalytic Lens (`ItemHyperCatalyst.java`): cavam um túnel de 3 por 3 com (carga + 1)² de fundo: 1, 4, 9 e 16; na lente catalítica até 64.

- Num bloco, o túnel começa nele e entra pela face. No ar, ou com a tecla liberar, começa a um bloco da cabeça, a dois quando a mira é vertical, e segue a mira.
- Leva o que demora de 0 a 10 para quebrar e a lava que corre; um baú solta o conteúdo no lugar.
- Cada bloco quebrado custa 1 unidade de combustível. Sem saldo, tenta-se **uma** compra em cada posição visitada, antes de olhar o que há nela: uma posição vazia não custa unidade, mas pode ter comprado um reagente (`ItemHyperCatalyst.java:180-191,296-306`).
- O que saiu fica numa bola de despojos: num clique, no bloco clicado; no ar, na cabeça do jogador.
- Entre dois túneis passam 5 ticks (`ItemCatalystStone.java:356-358`, `ItemHyperCatalyst.java:357-359`). O original os conta só com o item na barra rápida; aqui conta o tempo do jogo, e a diferença só aparece se o item sair da barra nesses 5 ticks.
- Som `destruct` (0,5; tom 1), também durante a espera. Um clique cedo demais vira o uso no ar: no catalisador o som toca duas vezes (`ItemCatalystStone.java:23,195`), na lente catalítica uma (`ItemHyperCatalyst.java:165-170,319`).
- O braço balança só quando o túnel é cavado.

A tecla liberar da **lente catalítica** não cava: dispara o projétil da lente hipercinética, com potência (carga + 1) / 2, sem resto, e preço 1, mais 1 a partir das cargas 3, 5 e 7 (`ItemHyperCatalyst.java:14-27,333-338`). Não espera nem faz esperar o túnel.

## Lente hipercinética

`ItemHyperkineticLens.java`. Todo uso dispara um projétil com a potência da carga: uso no ar ou num bloco e tecla liberar, com o som `wall` (1; tom 1); botão de ataque, em silêncio (`:14-60`).

Preço por carga, em unidades de 384 de EMC: 1, 2, 4 e 6 (`:18-34`). Paga-se só no impacto, com a primeira fonte que tenha tudo, nesta ordem (`EntityHyperkinesis.java:229-246`):

| Fonte | Por unidade |
|---|---|
| estrela de Klein | 384 |
| pó de pedra luminosa | 1 |
| pólvora | 2 |
| carvão | 3 |
| redstone | 6 |
| carvão vegetal | 12 |

O carvão vale aqui o dobro do que nas outras contas do mod (12 e 24 por 2 unidades de `EntityWindEssence.java`): é do original.

No impacto (`EntityHyperkinesis.java:188-226`):

1. Com qualquer jogador a até 2 + potência do projétil, para cada lado, quem disparou incluído, ele só apaga, com fumaça e chiado, de graça.
2. Sem com que pagar, some.
3. Pago, explode onde o projétil está, não no alvo: a combustão das novas (`equivalent-exchange-2-novas.md`), de tamanho 1 + 2 × potência / 3 e sem dono; a bola de despojos fica no centro (`:248-259`).

## Projéteis

`EssenceEntity` é a base dos cinco. Todos voam reto, sem gravidade, e só acabam no que atingem, na água ou em 64 blocos além da altura do mundo; onde o mundo não está carregado, somem. Não são salvos, nada os fere, e somem quando quem disparou sai do mundo ou muda de dimensão.

- Saem 0,02 acima dos olhos e 0,16 para o lado: na 1.2.5 os olhos de um jogador ficavam 0,12 acima do seu `y`, menos 0,1 (`EntityHyperkinesis.java:48-51`, `PlayerEntity.java:601-603`).
- Em cada tick andam e depois olham o trecho do próximo, a partir do **terceiro** tick (`:154`): a menos de uns 6 blocos, nada é atingido.
- A criatura mais próxima do trecho, com a caixa 0,3 maior para cada lado, ganha do bloco. Nos de água, lava e vento, mesmo atrás dele; no da lente, só até ele (`:161`).
- O efeito é onde o projétil está, um trecho antes do bloco atingido.
- Quem apaga na água (de qualquer nível: quatro fumaças e um chiado) ainda atinge, nesse tick, o que está à frente.

| Projétil | Blocos por tick | Atravessa | Fonte de líquido o para | Água o apaga |
|---|---|---|---|---|
| `hyperkinesis` | 1,991 | ninguém | não | sim |

Desenho: um quadrado de meio bloco virado para a câmera, com a figura inteira, na luz do lugar (`RenderHyperkinesis.java`).
