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

## Amuletos

Evertide Amulet (`ItemEvertide.java`), água de graça, e Volcanite Amulet (`ItemVolcanite.java`), lava paga bloco a bloco. Nenhum usa o medidor de combustível, e **nenhum perde a carga**: um bloco sem pagamento só toca o som `break` (0,5; tom 1) (`ItemEECharged.java:287-307`).

O preço de um bloco de lava é 64 de uma estrela de Klein, senão 1 redstone, senão 2 carvões vegetais (`ItemVolcanite.java:22-28`).

| | Sem carga | Com carga (1 a 4) |
|---|---|---|
| Onde | ao lado da face clicada, ou na própria camada de neve clicada | começa no mesmo lugar |
| Forma | 1 bloco | mirando para baixo, 3 por 3 com qualquer carga; senão uma linha de carga + 1 pela mira |
| Água entra | no que um bloco posto substitui | no ar e em camadas de neve |
| Lava entra | só no ar | no ar e em camadas de neve |
| Som | passo de pedra (1; tom 0,8) | `waterball` ou `transmute` (0,8; tom 1,5) |

- A linha pula o que está no caminho, sem cobrar, e **para** no primeiro bloco sem pagamento (`ItemVolcanite.java:165-233`).
- Um clique recusado vira o uso no ar: o bloco à vista até 5 de distância, e ao lado dele o líquido entra no lugar do ar ou de qualquer coisa não sólida (`ItemEvertide.java:202-270`). No original o que estava ali, uma tocha ou um trilho, sumia sem cair; aqui cai como item.
- O original recusava a forma na altura 127, o teto do mundo de então. Aqui ela vale em qualquer altura (decisão do dono, EC5). Os ramos para carga 7 e 8 nunca rodavam, porque a carga máxima é 4, e ficaram de fora.
- A água entra também no Nether: só o balde evapora lá.

**Função extra do vulcanita** (`ItemVolcanite.java:30-51`): seca, de graça, a água num cubo de 1 + carga para cada lado da cabeça, corrente ou não. Um bloco com água dentro, que não existia na 1.2.5, fica sem ela, ou como está se não a daria a um balde (a barreira, em sobrevivência); uma planta aquática cai. Som `transmute` (0,8; tom 1,5), uma fumaça por bloco e um chiado só.

**Tecla liberar**: braço, som `waterball` ou `transmute` (0,6; tom 1) e o projétil.

**Na barra rápida**: com o evertide o ar nunca fica abaixo de zero, então não há afogamento (`ItemEvertide.java:282-289`); o vulcanita protege do fogo (§ Proteções). Cada um faz voar no seu líquido (§ Voo).

**Receitas** (`EEMaps.java:1264-1267,1074-1075`): matéria escura na linha do meio e baldes de água ou de lava nas outras. Como ingrediente o amuleto fica na bancada, novo e sem carga (`EEItem.java:173-174`): com um balde vazio enche-o de água, com balde e redstone enche-o de lava, e o vulcanita vale pelo balde de lava no Iron Band.

## Vendaval

Swiftwolf's Rending Gale (`ItemSwiftWolfRing.java`). Não carrega. Tem dois modos, que ligam e desligam separados: voo (tecla alternar) e empurrão (função extra). O ícone muda com cada um e com os dois juntos (`:20-28`).

- **Queda**: na barra rápida, ligado ou não, nenhuma queda fere (`:103-107`); a pérola do ender ainda fere. Com uma maça na mão a distância da queda não é zerada, para o golpe dela valer.
- **Voo**: § Voo. Voando, custa 1 tick de tempo pago por tick (16 ticks por ponto de combustível: `equivalent-exchange-2-poder.md`). Parar de voar o desliga, e desligá-lo derruba o jogador, a não ser que um amuleto o esteja levantando num líquido (`:144-149`). Som `heal` ao ligar, `break` ao desligar.
- **Empurrão**: mais 2 ticks por tick (`mod_EE.java:483-497`). Afasta monstros, flechas e bolas de fogo num cubo de 5 para cada lado dos olhos (`:37-95`, `PushRule`): 0,12 para o lado em que estão, em x e em z, contado de meio bloco além dos olhos; para cima, 0,02 × 216 × altura ÷ distância⁴, que vira 0,12 acima de 0,2 e também abaixo de −0,1. Além de 6 blocos, nada. Com os dois modos ligados o empurrão acontece **duas vezes** por tick.
- O som da função extra segue o modo de voo, e não o empurrão que ela liga: `break` com o voo ligado, `heal` com ele desligado.
- Sem combustível o empurrão só desliga (decisão do dono, EC2). O original ligava e desligava o voo a cada tick, repetindo o som.
- **Uso no ar e tecla liberar**: som `gust` (0,6; tom 1) e o projétil de vento. Num bloco vale o uso no ar.
- **Receita** (`EEMaps.java:1299`): matéria escura nos cantos, penas nas bordas, Iron Band no meio.

## Anéis da ignição e zero

Ring of Ignition (`ItemIgnitionRing.java`) e Zero Ring (`ItemZeroRing.java`), carga até 4. A tecla alternar os liga (`heal`) e desliga (`break`); ligados, custam 1 tick de tempo pago por tick. O uso no ar ou num bloco e a tecla liberar fazem o mesmo, de graça, com o som `wall` (1; tom 1).

| | Ignição | Zero |
|---|---|---|
| Liberar | parede de fogo: 3 ao longo da mira, 6 × carga + 1 de largura, de 2 abaixo da cabeça a 1 acima; sem carga, só o som (`:24-71`) | de carga + 1 para cada lado, na mesma altura: neve, gelo e obsidiana (`:23-53`) |
| Onde | no ar e em camadas de neve, com algo embaixo | neve no ar sobre bloco opaco; gelo na água e obsidiana na fonte de lava, com ar em cima |
| Ligado, monstros a até 5 | um em 30 por tick: 5 de dano de fogo e 60 segundos queimando (`:73-87`) | os que andam para leste ou para o sul vão a um quinto da velocidade; os outros, não (`:59-69`) |
| Ligado, blocos | um em 120 por tick (`:89-133`) | neve um em 20, gelo um em 3, obsidiana um em 3, cada um com o seu sorteio (`:71-100`) |
| Botão de ataque | braço, som `wall` e um clarão (`:183-189`) | braço, som de arco (0,5) e uma bola de neve de graça (`:139-145`) |
| Só por estar na barra | não queima (§ Proteções) e apaga o fogo nos 3 por 3 **na altura dos pés** (`:151-159`) | nada |

- "Blocos" é um cubo de 4 para cada lado da cabeça, menos uma cruz de 3 de largura na altura dela (`x` ou `z` de −1 a 1): o original a pula (`ItemIgnitionRing.java:92`, `ItemZeroRing.java:74`).
- Na ignição ligada, o fogo entra no ar que tem algo embaixo. Senão, se o bloco sorteado ou um dos seis vizinhos é tronco ou folha, o fogo toma o lugar do bloco sorteado, mas só se ele queima (a tabela de inflamáveis do jogo) ou se um bloco posto o substituiria. Qualquer outro fica, e nunca some um que guarda dados, como baú ou máquina, mesmo que queime.
- **Diferença do original**: lá o fogo tomava o lugar de qualquer bloco, e pedra, rocha-mãe, baús e máquinas sumiam sem cair (`ItemIgnitionRing.java:96-129`). Foi tratado como defeito que apaga itens (decisão provisória, à espera do dono).
- O anel zero visita `z`, depois `y`, depois `x`, de baixo para cima: a obsidiana que acabou de fazer já recebe neve no mesmo uso.
- Fogo onde ele não se sustenta apaga na hora e deixa ar.
- Decisão do dono, EC1: a bola de fogo da ignição é só um clarão. No original ela acaba no primeiro tick, com 1 fumaça e 9 chamas, e o código do impacto nunca roda (`EntityPyrokinesis.java:42-66,87-89,168`). Ela também nunca é desenhada.
- **Receitas** (`EEMaps.java:1274-1280,1070`): isqueiros nos cantos e Mobius Fuel nas bordas, ou blocos de neve e bolas de neve; matéria escura dos lados e Iron Band no meio. O anel zero fica na bancada, novo (`EEItem.java:176`), e com um balde de água faz gelo; o da ignição é gasto.

## Proteções

O que um item faz só por estar entre os nove da barra rápida, ligado ou não (`HotbarGift`).

- **Fogo** (`mod_EE.java:602-618`, `EEMaps.java:978-980`): vulcanita e anel da ignição. Nada do que queima fere, também a bola de fogo pequena do blaze; o acerto direto da bola do ghast fere, como na 1.2.5 (`FireballEntity.java:193`). Quem já queimava apaga quatro vezes mais depressa, e na lava não pega fogo.
- **Queda**: o vendaval (§ Vendaval).

## Voo

`mod_EE.java:364-448`, uma vez por tick, antes da vez da barra rápida. Só para quem está em sobrevivência ou aventura.

- Evertide com água em volta, ou vulcanita com lava: o jogador **está** voando, queira ou não. "Em volta" é a caixa do jogador com 0,2 a mais para baixo.
- Vendaval: o jogador pode voar. No ar, o primeiro da barra rápida se liga sozinho; no chão, todos se desligam. Com um amuleto levantando o jogador, o vendaval não se liga; se já estava ligado, continua pago, e desliga quando o tempo acaba.
- Só o amuleto na barra rápida atualiza se há água ou lava em volta. Tirado dali dentro do líquido, o último "sim" fica, também depois da morte, até o amuleto voltar à barra ou o jogador sair do jogo (`EEBase.java:951-973`). O efeito aparece no vendaval: desligá-lo não derruba mais o jogador, e sem combustível no ar ele continua voando, com os sons de ligar e desligar a cada tick. É do original, mantido.
- O voo é o do modo criativo. Só se tira a permissão que foi dada aqui: a de outro item ou mod fica. O original tirava qualquer uma.
- Quem saiu do jogo no ar volta voando.

## Projéteis

`EssenceEntity` é a base dos cinco. Todos voam reto, sem gravidade, e só acabam no que atingem, na água ou em 64 blocos além da altura do mundo; ao entrar onde o mundo não está carregado ou não anda (longe de qualquer jogador), somem sem efeito. Não são salvos, nada os fere, e somem quando quem disparou sai do mundo ou muda de dimensão.

- Saem 0,02 acima dos olhos e 0,16 para o lado: na 1.2.5 os olhos de um jogador ficavam 0,12 acima do seu `y`, menos 0,1 (`EntityHyperkinesis.java:48-51`, `PlayerEntity.java:601-603`).
- Em cada tick andam e depois olham o trecho do próximo, a partir do **terceiro** tick (`:154`): a menos de uns 6 blocos, nada é atingido.
- A criatura mais próxima do trecho, com a caixa 0,3 maior para cada lado, ganha do bloco. Nos de água, lava e vento, mesmo atrás dele; no da lente, só até ele (`:161`).
- O efeito é onde o projétil está, um trecho antes do bloco atingido.
- Quem apaga na água (de qualquer nível: quatro fumaças e um chiado) ainda atinge, nesse tick, o que está à frente.

| Projétil | Blocos por tick | Atravessa | Fonte de líquido o para | Água o apaga |
|---|---|---|---|---|
| `hyperkinesis` | 1,991 | ninguém | não | sim |
| `water_essence` | 1,991 | quem disparou | sim | sim |
| `lava_essence` | 0,991 | quem disparou | sim | não: seca a água antes de tocá-la |
| `pyrokinesis` | 1,999 | acaba no primeiro tick | | com o som `heal` |
| `wind_essence` | 1,991 | ninguém | sim | sim |

**Água** (`EntityWaterEssence.java`), de graça:

- a cada tick, num cubo de 3 em volta, a fonte de lava vira obsidiana e a lava corrente até o nível 4 vira pedregulho, com fumaça (`:166-180`);
- subindo acima de y = 256 acaba e faz chover por 600 ticks, ou soma 600 à chuva que já cai (`:151-160`);
- ao atingir, põe água no ar da posição dele, ou da criatura; ali, lava parada vira obsidiana e lava ainda em movimento, pedregulho (`:237-251`).

**Lava** (`EntityLavaEssence.java`):

- a cada tick seca a água num cubo de 5, com uma fumaça e um chiado por bloco (`:168-178`). Por isso as quatro fumaças que o original daria dentro da água nunca saem;
- subindo acima de y = 256 acaba, e por 1 ponto de uma estrela ou 1 redstone encerra a chuva e a tempestade (`:134-161`);
- numa criatura: por 2 pontos de uma estrela ou 2 redstones, 12 de dano e 600 segundos de fogo; sem pagar, 1 e 10 segundos. A que não queima não sofre nada, mas o preço sai (`:234-258`);
- num bloco, põe lava onde está, se ali houver ar; o preço sai mesmo sem ar (`:264-280`). Paga com 64 de uma estrela, senão 1 redstone, senão 2 de carvão, e aqui há um **defeito do original, mantido**: o `x` do bloco é passado no lugar do tipo do carvão (`:274`, `EEBase.java:391-393`). Em x = 0 só o mineral paga, em x = 1 só o vegetal, em x = −1 os dois, até misturados, e em qualquer outro x nenhum (`LavaPriceRule`).

**Vento** (`EntityWindEssence.java`):

- subindo, acaba a partir de y = 127 (`:151-177`). Com chuva, por 64 de uma estrela ou 1 redstone, começa 300 ticks de trovoada, ou soma 300 à que já há. Hoje há montanhas acima dessa altura: lá um tiro para cima acaba no primeiro tick;
- numa criatura, com tempo bom ou sem céu aberto, joga-a: o dobro da velocidade do projétil para os lados e 1,267 para cima, por 64 de uma estrela, 1 redstone ou 2 carvões vegetais (`:213-241`);
- com chuva e céu aberto, um raio; com trovoada, de 2 a 4. Cada chamada custa 768 de uma estrela, 2 pós de pedra luminosa, 4 pólvoras, 12 carvões, 24 redstones ou 48 carvões vegetais (`:271-285`);
- depois da criatura, o original segue para o que faria num bloco, e com mau tempo **cobra e chama os raios duas vezes** (`:244-255`): mantido.

Desenho: um quadrado de meio bloco virado para a câmera, com a figura inteira, na luz do lugar (`RenderHyperkinesis.java`).
