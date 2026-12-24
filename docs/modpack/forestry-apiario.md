# Forestry: apiário

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (em `apiculture/`: `MachineApiary.java`, `ContainerApiary.java`, `GuiApiary.java`, `PackagesApiculture.java`, `EntityBeeFX.java` e `genetics/Bee.java`; e `BlockMachine.java`, `ContainerForestry.java`, `Proxy.java` e `EnumErrorCode.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado. Uma linha citada sem arquivo é de `MachineApiary.java`.

Código: `forestry/apiculture/ApiaryRule` (a regra, em Java puro), `forestry/ForestryApiary` (registro), `ApiaryBlockEntity`, `ApiaryMenu` e, no cliente, `ApiaryScreen`, `ApiaryScreenGeometry` e `ForestryBeesClient`. As duas ferramentas de mão, o analisador e o localizador, têm as suas seções abaixo. Os genes, a herança e quando uma abelha trabalha estão em `forestry-abelhas.md`; os itens das abelhas, em `forestry-abelhas-itens.md`.

O apiário (`apiary`) é a única casa de abelhas desta versão. É um bloco de máquina do Forestry (dureza 1,5, picareta; `BlockMachine.java:20-23`), sem energia: motores e canos de energia não ligam nele. Receita: máquina robusta no centro, vidro nos quatro lados e engrenagens de estanho nos cantos (`PackagesApiculture.java:18-20`).

## Compartimentos

| Compartimento | O que é | Lugar na tela (`ContainerApiary.java:15-20`) |
|---|---|---|
| 0 | rainha ou princesa | 35, 19 |
| 1 | zangão | 35, 55 |
| 2 a 10 | produtos e filhotes | três linhas de três a partir de 98, 19, de 18 em 18 |

**À mão**, qualquer item entra em qualquer compartimento, até nos dos produtos: o original usa compartimentos comuns, sem filtro. O shift-clique os preenche em ordem, então uma princesa e depois um zangão vão para os lugares certos num apiário vazio. O que não é abelha e fica no 0 ou no 1 só impede o trabalho; nada o consome.

**Automação** (`470-528`; a opção `apiary.sidesensitive` é falsa no modpack), igual em todas as faces:

- entra só uma rainha ou princesa no compartimento 0 e só um zangão no 1, cada um apenas se estiver vazio;
- saem só os compartimentos 2 a 10.

Quebrado, o bloco solta o que há nos 11 compartimentos. Os filhotes que ainda esperavam por espaço se perdem.

## Um tique

Na ordem do original (`129-216`). Vale o primeiro caso que se aplica:

1. **Há filhote esperando:** o último da pilha vai para o primeiro compartimento de produto vazio. Coube: sem erro. Não coube: "sem espaço". É um por tique, e o apiário não faz mais nada enquanto houver algum.
2. **Compartimento 0 vazio, ou com algo que não é rainha nem princesa:** "sem rainha".
3. **Princesa:** sem zangão no 1, "sem zangão" e o cruzamento volta a zero. Com zangão, o cruzamento conta 1 tique; no **100º** ela vira rainha, com a mesma vida, os mesmos genes e o genoma do zangão como par; gasta 1 zangão, e a rainha entra no registro do mundo. Tirar a princesa, em vez do zangão, não zera a contagem.
4. **Rainha morta** (vida 0), ver abaixo.
5. **Rainha viva:** se algo a impede de trabalhar (chuva, noite, escuro, céu tapado ou bioma, nesta ordem), mostra o motivo e para aí. Senão é um tique de trabalho:
   - o efeito dela age, **também com o erro "sem flores"**;
   - o ciclo conta 1. No **550º** tique (`config/Config.java:37`) ele recomeça e a rainha procura uma flor.
   - **Sem flor:** "sem flores". Não há produto, e ela não envelhece. O erro fica até o fim do próximo ciclo.
   - **Com flor:** faz os produtos, tenta fazer crescer uma flor e perde 1 de vida.

**Produtos** (`284-310`): cada um vai para o primeiro compartimento vazio ou com o mesmo item e algum espaço, o que vier antes. **O que não cabe é perdido.** As especialidades pedem que as duas espécies da rainha estejam em seu clima exato.

**Morte** (`312-355`):

- Rainha com par: nascem uma princesa e os zangões, todos novos e no registro do mundo. No mesmo tique cada um procura um compartimento vazio, primeiro o último zangão e por fim a princesa. Os que não couberem esperam, e saem na ordem inversa: a princesa primeiro.
- Rainha sem par (só por criativo ou comando): volta a ser princesa, ainda com vida 0. Se cruzar, morre no tique seguinte e deixa filhotes.

O original tem ainda um caso de bioma inválido, antes de todos (`134`). Ele nunca acontece: o campo nasce verdadeiro (`41`) e nada no apiário o torna falso (só o tanque de chuva tem um igual que muda, `storage/MachineRaintank.java:51`). Por isso não existe aqui; o erro "bioma inadequado" do apiário vem sempre da abelha.

## O que o mundo responde

O jogo atual responde diferente da 1.2.5 no Nether e no End, então o apiário tem respostas próprias por dimensão (`ApiaryBlockEntity.worldAround`). As linhas `World`, `NetherDimension` e `TheEndDimension` são de `minecraft-1.2.5-forge/net/minecraft/world/`.

| Pergunta | Mundo normal | Nether | End |
|---|---|---|---|
| chove? | sim, se chove no mundo, em qualquer bioma (`World.java:2869`) | nunca | nunca |
| é dia? | a do jogo (`World.java:739`) | nunca: a hora é sempre meia-noite (`dimension/NetherDimension.java:49`) | sempre: a hora é sempre meio-dia (`dimension/TheEndDimension.java:26`) |
| luz | a maior entre a do céu, já com a noite e a chuva, e a dos blocos (`World.java:557`) | a mesma conta; não há luz do céu | só a dos blocos, porque o End da 1.2.5 não tinha luz do céu (`dimension/TheEndDimension.java:17`): pede uma tocha |
| céu aberto? | nada tapa a coluna (`World.java:541`) | sempre | nada tapa a coluna |

- A abelha que não é noturna pede luz **12 ou mais** (`genetics/Bee.java:193`).
- A luz e o céu são lidos **no bloco acima** do apiário. No original o céu era lido no próprio apiário, que não tapava a coluna; hoje um bloco com essa forma escurece o próprio lugar, e a resposta seria sempre "tapado".
- O **bioma** é lido uma vez, ao colocar o bloco, e salvo (`46-52`). Dele saem a temperatura (`good-old-times:bee_temperature/<nível>`), a umidade (`good-old-times:bee_humidity/<nível>`), a dispensa da chuva (todo bioma sem precipitação) e os biomas da 1.2.5 que ele representa para as mutações (`good-old-times:bee_biome/<nome>`; membros em `forestry-colmeias.md`). O efeito glacial também usa essa temperatura salva. Num bioma sem temperatura ou sem umidade nenhuma abelha trabalha.
- O dia e o mês das mutações com data são os do computador.

## Tela

Título em 70, 6. A barra de vida (`GuiApiary.java:27-54`) tem 5 pixels de largura e até 16 de altura, em 54, 19:

- com rainha, a vida que resta sobre a duração da vida;
- com princesa, os tiques do cruzamento sobre 100;
- a cor muda em 5, 30, 60 e 90 por cento.

O ícone do erro fica em 4, 4, com o texto sob o mouse. Os dois números da barra e o erro vêm do servidor.

## Partículas

- **Pó cor de mel** (`183-194`): um grão em cada um dos quatro lados nos tiques 100, 200, 300, 400 e 500 do ciclo, também sem flores.
- **Abelhas voando** (`179-182`, `Proxy.java:133-146`): uma a cada dois tiques de trabalho sem erro, na cor primária da espécie da rainha. Metade nasce no apiário e metade num ponto ao acaso até 10 blocos para os lados e de 1 a 10 acima. Com o efeito miasmático, metade delas é veneno, e com o de ignição, brasa, sem cor própria e sem depender de o efeito acertar alguém. Dois efeitos que combinam mostram uma partícula cada.

O servidor manda ao cliente só a cor e os efeitos, quando mudam. Nada do original ficou sem desenho.

## O que é salvo

| Chave | O que é | No original |
|---|---|---|
| `Items` | os compartimentos | `Items` |
| `BreedingTime` | tiques do cruzamento | `BreedingTime` |
| `Throttle` | tiques do ciclo | `Throttle` |
| `Offspring` | filhotes esperando, o último sai primeiro | `Offspring` |
| `Status` | o erro, pelo nome; "sem flores" dura entre ciclos | não salvo pelo apiário |
| `Biome` | id do bioma ao colocar o bloco | `BiomeId` |
| `EffectTime` | oito números, quatro por efeito: tiques desde o último disparo, pavio, força da explosão e um zero; de outro tamanho, é cortado ou completado com zeros | não salvo |

O `TotalTime` do original é sempre 100, e o `IsValidBiome`, sempre verdadeiro: os dois são constantes aqui. Ao recarregar o mundo, o apiário continua de onde parou, no meio do cruzamento, do ciclo ou da espera por espaço.

## Analisador

O `beealyzer` é uma ferramenta de mão (pilha de 1) que lê os genes de uma abelha. Fonte: `ItemBeealyzer.java`, `ContainerBeealyzer.java` e `GuiBeealyzer.java`. Código: `forestry/HoneyToolMenu` (o que ele divide com o localizador) e `forestry/BeealyzerMenu`.

Receita, na carpinteira (`factory/MachineCarpenter.java:676-682`): 100 de tempo, 2.000 mB de água, sem caixa; lingotes de estanho nos lados das duas linhas de cima, com painel de vidro no meio, e embaixo redstone, diamante, redstone.

Usado, abre a sua tela. Os compartimentos ficam na coluna x 172 (`ContainerBeealyzer.java:17-22`):

| Compartimento | y | O que aceita |
|---|---|---|
| mel | 8 | gota de mel, gota carregada, gota ômega ou melada (o original compara só o id do item, e as três gotas eram um item só) |
| abelha a ler | 32 | qualquer abelha |
| páginas I a IV | 75, 93, 111 e 129 | qualquer abelha |

- Com as **quatro páginas vazias**, a abelha a ler passa para a página I (`ItemBeealyzer.java`, `tryAnalyze`). Se ainda não foi analisada, isso gasta **um mel** e a marca como analisada; sem mel, ela fica onde está. Uma abelha já analisada passa de graça.
- A tela mostra a página do primeiro compartimento, de I a IV, com uma abelha **analisada**. Para trocar de página o jogador muda a abelha de compartimento.
- O shift-clique leva do inventário ao primeiro compartimento que aceita o item, e de volta a partir do fim do inventário.
- Ao fechar, o **mel fica** na ferramenta (componente `minecraft:container`) e as **abelhas caem no chão**, também quando o jogador morre ou se desconecta.

### As páginas

Tela de 196 por 238; o visor preto vai de x 8 a 166. Não há botões: só os seis compartimentos, com os números das páginas pintados neles. As linhas citadas são de `GuiBeealyzer.java`. Código: `BeealyzerScreen` e `BeealyzerGeometry`.

| Página | O que mostra |
|---|---|
| nenhuma (`90-99`) | em branco: o título em 60, 18; duas linhas de instrução em y 42 e 54; e a lista das quatro páginas, de y 78 em diante, de 12 em 12 |
| I (`101-206`) | espécie, duração da vida, velocidade, flores, fertilidade (número e um zangão ao lado), área e efeito |
| II (`208-315`) | temperatura e umidade da espécie, cada uma com a sua tolerância; e se trabalha à noite, na chuva e sem céu |
| III (`317-349`) | os produtos, a partir de 10, 30, e as especialidades, a partir de 10, 94: ícones de 18 em 18, oito por linha |
| IV (`351-398`) | as mutações, a partir de 8, 20: sete por coluna, colunas de 53 |

**Páginas I e II:** três colunas, em x 10 (nome da linha, cinza), 60 (alelo ativo) e 113 (inativo), com o cabeçalho em y 18 e linhas de 12 em 12. O alelo **dominante** é vermelho e o **recessivo**, azul; a temperatura e a umidade usam a cor da espécie. A tolerância é um desenho (para baixo, para cima, para os dois lados ou nenhum) e o seu grau entre parênteses.

**Página III:** os produtos são os da espécie ativa e os da inativa; se as duas são espécies diferentes que fazem o mesmo favo, ele aparece duas vezes, como no original. As especialidades são só as da ativa.

**Página IV:** as mutações em que entra uma das duas espécies da abelha. Cada uma é o par, uma seta e o resultado; a seta tem seis cores, pela chance: 20 ou mais, 15, 12, 10, 5 e menos de 5 (`genetics/EnumMutateChance.java:12-24`). A que ainda não aconteceu neste mundo mostra dois pontos de interrogação e a seta, e uma mutação secreta não descoberta não aparece. Quem sabe disso é o registro do mundo (`BeeTracker`), enviado à tela pelo servidor.

## Localizador

O `habitat_locator` é uma ferramenta de mão (pilha de 1) que aponta para o bioma mais perto em que uma abelha pode viver. Fonte: `ItemHabitatLocator.java`, `ContainerHabitatLocator.java`, `GuiHabitatLocator.java` e `TextureHabitatLocatorFX.java`. Código: `forestry/HabitatLocatorItem`, `forestry/HabitatLocatorMenu`, `apiculture/HabitatRule` e, no cliente, `HabitatLocatorScreen`.

Receita na bancada: redstone no centro e lingotes de bronze em cima, embaixo, à esquerda e à direita (`config/Config.java:293-297`).

**Tela** de 176 por 184. Compartimentos em x 152 (`ContainerHabitatLocator.java:17-19`): o mel em y 8, a abelha a ler em y 32 e a abelha lida em y 75; cada um aceita o mesmo que no analisador. No visor, centralizados numa largura de 138 a partir de x 8, o título em y 16 (branco) e o aviso de que a procura começa ao fechar, em y 76 (cinza). Entre eles, doze ícones de habitat, seis por linha, de 20 em 20 a partir de 18, 32 e de 18, 50 (`GuiHabitatLocator.java:43-53`). O ícone fica aceso se a abelha lida pode viver em algum dos seus biomas, e com um quinto do brilho se não pode. O nome aparece sob o mouse.

- Com a abelha a ler no lugar, mel e o compartimento de abelha lida vazio, gasta **um mel por abelha, sempre**, analisada ou não, e a abelha passa para baixo.
- A **procura** do original é feita ao fechar a tela, se alguma abelha foi lida, e vale a última. Aqui ela também é feita quando o mel é gasto (§ Diferenças). Parte da coluna do jogador e anda até 100 passos de 10 blocos; em cada passo olha oito direções, na ordem leste, sudeste, nordeste, oeste, sudoeste, noroeste, sul e norte (`ItemHabitatLocator.java:54-94`). O primeiro lugar em que a abelha pode viver é o alvo. Oceanos e praias nunca são (`38-42`).
- Até o passo 24 (240 blocos) qualquer lugar serve. Do 25 em diante, só os de chunks carregados (`96-107`).
- Sem lugar, o localizador fica **sem alvo**. Fechado sem ler uma abelha, ele mantém o que tinha.
- O **ponteiro** do ícone aponta para o alvo e gira ao acaso quando não há alvo. O mel fica na ferramenta e as abelhas caem no chão, como no analisador.

O bioma é lido no alto do mundo, onde não há bioma de caverna. O de um chunk que não está carregado vem do ruído do gerador (`LevelReader.getBiome`), então a procura não carrega nem gera nada; são no máximo 800 lugares por procura.

| Ícone | Biomas de hoje |
|---|---|
| Oceano | os oceanos sem gelo, praia e praia com neve |
| Planície | planície e planície de girassóis |
| Deserto | deserto, as três terras áridas e as três savanas |
| Floresta | as florestas, o jardim pálido e o rio |
| Selva | as três selvas |
| Taiga | as quatro taigas e o bosque nevado |
| Colinas | as três colinas ventosas, costa e picos rochosos, prado e bosque de cerejeiras |
| Pântano | pântano e manguezal |
| Neve | oceanos e rio congelados, planície nevada, picos de gelo, encostas nevadas, picos congelados e irregulares, e cavernas de gelo |
| Cogumelos | campos de cogumelos |
| Nether | os cinco do Nether |
| End | os cinco do End |

As outras cavernas (espeleotemas, exuberantes, de enxofre e o escuro profundo) e o vazio não têm ícone.

## Diferenças

- **Chuva no Nether e no End:** nunca para as abelhas de lá (decisão do dono, 2026-12-22).
- **Chuva em bioma seco:** o original só dispensava o deserto e as colinas do deserto (`genetics/Bee.java:189`). Aqui todo bioma sem precipitação dispensa (decisão do dono, 2026-12-22).
- **Céu no Nether:** no original um bloco opaco posto depois do terreno (teto do jogador, fortaleza, pedra luminosa) tapava o céu. Aqui ele é sempre aberto (decisão do dono, 2026-12-22).
- **Recarregar:** o original zerava os contadores dos efeitos; aqui eles são salvos (regra do dono, 2026-12-15).
- **Brilho das abelhas:** as partículas do original somavam a sua cor à do fundo, e as partes escuras do desenho sumiam. Aqui usam a mistura comum das partículas do jogo. Com as partículas em "mínimas" nas opções, nenhuma abelha é desenhada.

- **Analisador, nome científico:** a página I do original terminava com o nome científico da espécie, em y 126 (`GuiBeealyzer.java:200-205`). Ele não é desenhado: esses nomes são textos do original, que não reaproveitamos.
- **Analisador, nomes curtos:** cada coluna tem 53 pixels. Um nome que não cabe aparece encurtado (chaves `gui.good-old-times.beealyzer.short.*`); o nome inteiro está na descrição da abelha.
- **Analisador, ordem das mutações:** no original era a de uma tabela de dispersão, sem ordem certa. Aqui vêm as da espécie ativa e depois as da inativa, na ordem da tabela.
- **Localizador, alvo:** o original tinha um só ponteiro por jogo aberto, igual em todos os localizadores e esquecido ao sair. Aqui o alvo é de cada item, com a dimensão, e é salvo. Em outra dimensão o ponteiro gira.
- **Localizador, hora da procura:** o jogo salva o jogador que se desconecta antes de fechar a tela dele. Só com a procura do fechamento, ele perderia o mel e o alvo. Por isso o alvo já é gravado quando a abelha é lida, com a tela aberta, e procurado de novo ao fechar (decisão do orquestrador, 2026-12-23, QA-analyzer-04).
- **Localizador, chunks:** o original carregava os chunks dos primeiros 25 passos. Aqui a resposta é a mesma sem carregar nada.
- **Localizador, ícones:** os biomas que não existiam em 1.2.5 foram postos por nós no ícone mais parecido (tabela acima). Um bioma de datapack não acende ícone, mas é encontrado se tiver temperatura e umidade.
- **Localizador, ponteiro:** o original o desenhava a cada tique; aqui são 32 desenhos feitos do mesmo jeito (`tools/textures/forestry.py`), escolhidos pela bússola do jogo, que balança como a de antes.
- **Ferramenta de mão aberta:** o original a achava por um número salvo no item, e o jogador podia mudá-la de lugar com a tela aberta. Aqui ela fica presa no seu compartimento enquanto a tela está aberta, como o analisador de plantas do IndustrialCraft (decisão do orquestrador, 2026-12-23, QA-analyzer-05, à espera da revisão do dono). O mel é salvo a cada mudança, não só ao fechar.

## Testes

`ApiaryRuleTest` cobre a regra inteira sem o jogo. `ForestryApiaryGameTests` cobre o bloco no mundo, com clima, bioma e flores dados pelo teste. **Limite:** o mundo de teste é um mundo normal; as respostas do Nether e do End são conferidas pedindo-as pela chave da dimensão num lugar do mundo normal. As dimensões de verdade ficam para a conferência no jogo, assim como as telas e as partículas. `BeealyzerGeometryTest` mede os textos das duas línguas nas colunas do analisador com as larguras da fonte padrão do jogo. `HabitatRuleTest` cobre a ordem e os limites da procura e os ícones, e um gametest confere que todo bioma do jogo está em um ícone ou na lista dos que não têm.
