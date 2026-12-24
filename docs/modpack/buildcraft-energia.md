# BuildCraft: energia (MJ e motores)

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-A-core-3.1.5/` (o núcleo, com a regra do receptor) e `buildcraft-client-B-energy-3.1.5/` (os motores). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.buildcraft.energy`, em Java puro (sem classe do jogo), testado sem abrir o jogo. O mundo entra como parâmetro: o sinal de redstone como um booleano, o tempo do mundo como um número e a explosão como uma função que recebe o raio. Os blocos que ligam essas regras ao mundo vêm de outra execução.

## MJ

O **MJ** (minecraft joule) é a energia do BuildCraft. Ela anda de um motor para o bloco que está na frente dele, em golpes do pistão; não há cabo nem rede: quem recebe guarda a energia num reservatório próprio e a gasta trabalhando.

**Não há conversão** entre MJ, EU (IndustrialCraft 2) e blutricity (RedPower 2): no modpack original elas não conversavam, e o dono do projeto manteve assim (`docs/design/energia.md`).

Código: `MjReceiver` é o que um bloco expõe para receber MJ; `MjBuffer` é o reservatório padrão, que todo receptor usa; `MjSide` são as seis faces.

### Valores do receptor

Cada receptor declara quatro números:

| Valor | Para que serve |
|---|---|
| recebimento mínimo | o motor só entrega se tiver pelo menos isso |
| recebimento máximo | o motor entrega no máximo isso por golpe (também limitado pelo próprio motor) |
| mínimo de ativação | o receptor só trabalha num tique em que guarda pelo menos isso |
| capacidade | o que passa disso, ao receber, se perde |

E, opcionalmente, a perda (padrão: 1 MJ a cada 100 tiques do mundo; passo 2 abaixo).

Um receptor pode trocar os três primeiros valores enquanto funciona, sem mexer na capacidade nem no que já guarda (a pedreira faz isso ao passar da montagem da moldura para a escavação).

No modpack só existe um tipo de receptor (o "pneumático"); nele não há espera entre trabalhos: o receptor pode trabalhar em todo tique.

### Tique do receptor

A cada tique, nesta ordem:

1. **Trabalho.** Se a carga é maior ou igual ao mínimo de ativação, o bloco trabalha neste tique (e gasta energia com a regra de uso abaixo).
2. **Perda.** Por padrão, o receptor perde 1 MJ sempre que se passaram 100 tiques do mundo desde a última perda; a carga nunca fica abaixo de 0. A marca da última perda começa em 0, então a primeira perda acontece no tique 100 do mundo, a seguinte no 200, e assim por diante. Se o tempo do mundo voltar para antes da marca, a marca passa a ser esse tempo, sem perda naquele tique. Um receptor pode trocar o padrão pela sua própria perda e pelo seu próprio intervalo (alguns canos fazem isso, `buildcraft-canos.md`); com intervalo 1, a perda acontece em todo tique em que o tempo do mundo avançou.
3. **Marcas de origem.** Cada face que entregou energia recentemente tem a marca diminuída em 1 (sem passar de 0).

O trabalho vem **antes** da perda: num tique de perda, o bloco ainda trabalha com a carga cheia, e a perda sai do que sobrou. Por isso o trabalho é passado ao tique: `MjBuffer.tick(tempo, trabalho)` executa o trabalho entre o passo 1 e o passo 2 e responde se ele rodou; `MjBuffer.tick(tempo)` é o mesmo tique sem trabalho. Quem gasta energia gasta dentro do trabalho, nunca depois do tique.

### Receber e usar

- **Receber:** marca a face de onde veio com 2, soma a quantidade e corta na capacidade. A face continua sendo "origem" por exatamente dois tiques do receptor (a marca 2 cai para 1 e depois para 0); a consulta de origem de uma face responde sim enquanto a marca dela é maior que 0.
- **Usar** (entre um mínimo e um máximo): com carga abaixo do mínimo, nada. Com carga até o máximo, usa tudo e zera. Acima do máximo, usa o máximo. Uma consulta sem uso devolve o mesmo número e não muda nada.

A carga é fracionária (um número com casas decimais): os motores entregam inteiros, mas quem usa pode tirar frações.

## Motores

Os três motores do BuildCraft 3.1.5 (de redstone, a vapor e a combustão) seguem uma regra comum, em `EngineRule`; cada um tem a sua classe para o que muda. Um motor aponta para uma das seis faces e só entrega MJ ao bloco que está bem na frente, se esse bloco for um receptor.

### Números

| | Redstone | Vapor | Combustão |
|---|---|---|---|
| energia máxima | 1000 | 10000 | 100000 |
| máximo entregue por golpe | 1 | 100 | 500 |
| aceita de outro motor (por tique) | 50 | 200 | 2000 |
| raio da explosão | 1 | 4 | 8 |
| velocidade do pistão azul / verde / amarelo / vermelho | 0,01 / 0,02 / 0,04 / 0,08 | 0,02 / 0,04 / 0,08 / 0,16 | 0,04 / 0,05 / 0,06 / 0,07 |

No estágio de explosão o pistão para (velocidade 0).

### Estágio

O estágio (a cor do motor) vem da energia guardada em relação à máxima, em porcentagem, com o limite de cima incluído:

| Porcentagem da energia máxima | Estágio |
|---|---|
| até 25 | azul |
| acima de 25 até 50 | verde |
| acima de 50 até 75 | amarelo |
| acima de 75 até 100 | vermelho |
| acima de 100 | explosão |

O motor a combustão troca essa conta pelo calor (seção dele).

### Somar e tirar energia

- **Somar** (queima de combustível, energia recebida): soma; se o estágio passou a ser explosão, o motor explode com o raio do tipo; depois a energia é cortada na máxima.
- **Tirar** para entregar, entre um mínimo e um máximo: nada se a energia está abaixo do mínimo; senão o menor entre o máximo pedido, o limite por golpe do tipo e a energia guardada. Uma consulta sem tirar devolve o mesmo número e não muda nada.

### O motor como receptor

Todo motor é também um receptor de MJ (um motor pode alimentar outro). O reservatório dele é o padrão, com recebimento mínimo 1, máximo igual ao "aceita" da tabela, ativação 1 e capacidade igual à energia máxima. O trabalho desse reservatório é passar para o motor o que recebeu: usa até o "aceita" e soma ao motor **95 % disso, arredondado para baixo** (a conta é feita em número fracionário e depois truncada).

### Tique do motor

A cada tique do servidor, nesta ordem:

1. **Reservatório.** O tique do receptor (seção MJ), com a passagem de energia acima como trabalho.
2. **Atualização do tipo.** Regra comum: sem sinal de redstone e com energia acima de 1, perde 1. Cada tipo acrescenta a sua (seções abaixo).
3. **Golpe do pistão.** O golpe tem duas partes: ida e volta.
   - Com golpe em andamento, o progresso cresce pela velocidade do estágio atual. Na ida, no primeiro tique em que o progresso passa de 0,5, o golpe vira volta e o motor entrega ao bloco da frente: tira entre o mínimo e o máximo de recebimento do receptor e, se tirou algo, o receptor recebe pela face voltada para o motor. Fora isso, quando o progresso chega a 1, o golpe termina (progresso e parte voltam a 0).
   - Sem golpe, se o motor tem sinal de redstone, está ativo e há um receptor na frente que aceitaria algo (consulta sem tirar acima de 0), começa um golpe (ida, progresso 0). Esse começo é avisado a quem chamou, porque o cliente precisa ser sincronizado.
   - O golpe que já começou vai até o fim mesmo se o sinal cair ou o receptor sumir; sem receptor na hora da entrega, a energia não sai.
4. **Queima** do tipo (seções abaixo).

Passo a passo, com o pistão a 0,01 por tique (redstone, azul): o golpe começa num tique; o progresso soma 0,01 a cada tique seguinte; a entrega acontece no 51º tique depois do começo (progresso 0,51; com 50 somas o valor em número fracionário não passa de 0,5) e o golpe termina no 101º (com 100 somas o valor fica logo abaixo de 1). No tique seguinte pode começar outro.

## Motor de redstone

Regra em `RedstoneEngineRule`. Nome no 3.1.5: Redstone Engine (o motor de madeira).

- Com sinal de redstone, nos tiques em que o tempo do mundo é múltiplo de 20, ganha 1 de energia. Esse ganho é direto: não passa pela regra de somar, então não explode nem é cortado na máxima.
- Sem sinal, perde 1 por tique até ficar em 1 (regra comum).
- Fica "queimando" (aceso) enquanto tem sinal de redstone. Não tem combustível nem queima.

## Motor a vapor

Regra em `SteamEngineRule`. Nome no 3.1.5: Steam Engine (o motor de pedra).

**Combustível:** qualquer combustível da fornalha, pelo tempo de queima dele. O 3.1.5 fixava cinco valores, que são os mesmos da fornalha da 1.2.5:

| Item | Tiques de queima |
|---|---|
| bloco de madeira | 300 |
| graveto | 100 |
| carvão | 1600 |
| balde de lava | 20000 |
| muda | 100 |

Os demais vinham da tabela de combustíveis do jogo. A regra não conhece a tabela: quem liga o motor ao bloco consome o item do espaço de combustível e diz quantos tiques ele queima (0 sem combustível).

**Queima**, no fim de cada tique, nesta ordem:

1. Se ainda há tempo de queima, ele diminui 1 e o motor soma 1 de energia (pela regra de somar: pode explodir, raio 4).
2. Depois, se o tempo de queima é 0 e o motor tem sinal de redstone, pega um item novo: o tempo de queima e o tempo total passam a ser os tiques desse item (os dois ficam 0 se não havia combustível).

Consequências:

- Um item de N tiques dá exatamente N de energia, um por tique, a partir do tique seguinte ao que ele entrou. Um carvão dá 1600.
- Sem sinal, o combustível que já está queimando queima até o fim (a energia entra, mas a perda comum de 1 por tique também corre), e nenhum item novo é pego.
- Com o motor cheio (10000) e queimando, a próxima soma passa da máxima e o motor explode.
- Fica "queimando" (aceso) enquanto há tempo de queima.

**Medidor de queima:** tempo restante ÷ tempo total × escala, truncado. Com tempo total 0 (nunca queimou, ou o último pedido de item não achou combustível) o medidor dá 0. O original dividia por zero e o resultado, convertido para inteiro, também dava 0; aqui o 0 é explícito.

O tempo de queima e o tempo total são guardados com o bloco.

## Motor a combustão

Regra em `CombustionEngineRule`; os combustíveis em `EngineFuel`. Nome no 3.1.5: Combustion Engine (o motor de ferro).

### Combustíveis

| Combustível | MJ por tique | Tempo total de queima | Tiques por unidade |
|---|---|---|---|
| lava | 1 | 20000 | 20 |
| óleo | 2 | 10000 | 10 |
| combustível | 5 | 50000 | 50 |
| biocombustível (vem do Forestry) | 5 | 40000 | 40 |

Uma unidade é um milésimo de balde (1000 unidades = 1 balde). O "tempo total" é o tempo de um balde; cada unidade queima o tempo total ÷ 1000.

### Tanques

Dois tanques de 10000 unidades (10 baldes): combustível e refrigerante (água).

- **Encher de combustível:** recusa tudo se o tanque tem combustível de outro tipo; senão aceita o que cabe. O tipo do tanque passa a ser o que entrou e continua registrado mesmo com o tanque vazio (o resto de queima em andamento usa esse tipo). Uma consulta sem encher não muda nada, nem o tipo (o original trocava o tipo também numa consulta aceita; como isso só acontece com o tanque vazio, a única diferença seria o resto de uma queima em andamento, no máximo 50 tiques, contar com o MJ por tique do tipo consultado).
- **Encher de refrigerante:** aceita o que cabe.
- **Balde no espaço do motor:** a cada tique, quem liga o motor ao bloco olha o item do espaço; se for um balde (ou recipiente) de combustível ou de água e o tanque aceitar o balde inteiro (1000), esvazia o item no tanque.

### Tique

Depois da regra comum (sem sinal e com energia acima de 1, perde 1), nesta ordem:

1. **Balde** (acima).
2. **Refrigeração:** com calor acima de 49000, o excesso é tirado da água, uma unidade por ponto de calor. Se a água é mais que o excesso, o calor volta a 49000; senão o calor baixa o tanto de água que havia e a água acaba.
3. **Esfriar:** com calor acima de 0 e (castigo em andamento ou sem sinal), o calor baixa 10. Pode ficar negativo (até −9).
4. **Castigo:** com calor 0 ou menos e castigo em andamento, o castigo diminui 1.

E a **queima**, no fim do tique, só com um tipo de combustível registrado:

- Sem castigo e com sinal: o motor lembra que estava ligado e, se há queima em andamento ou combustível no tanque, queima: com queima em andamento ela diminui 1; senão gasta uma unidade e começa uma queima de (tempo total ÷ 1000) tiques. Em ambos os casos soma o MJ por tique (pela regra de somar) e o calor sobe o mesmo tanto.
- Sem castigo, sem sinal e lembrando que estava ligado: esquece e começa um **castigo de 600 tiques**.

Consequências, conferidas passo a passo:

- Uma unidade dá (tempo por unidade + 1) tiques de queima: o tique em que ela é gasta e os tiques da queima. Lava 21 MJ, óleo 22, combustível 255, biocombustível 205 (um balde: 41000 tiques, 205000 MJ).
- O calor só sobe enquanto o motor queima; com sinal e sem castigo ele não esfria. Com água, o calor fica preso em 49000 no começo de cada tique (49000 mais um tique de queima no fim) enquanto a água dura; sem água ele sobe até passar de 100000 e o motor explode. Exemplo: combustível, calor 48990 e 100 de água: a água acaba no 23º tique e a primeira explosão vem no tique 10224.
- Cortar o sinal começa o castigo; o calor baixa 10 por tique e o castigo só conta quando o calor chega a 0 ou menos, ou seja, o motor fica parado pelo menos 600 tiques. Durante o castigo o motor não começa golpe nem queima, mesmo com o sinal de volta; no tique em que o castigo chega a 0, já queima.

### Estágio pelo calor

| Calor | Estágio |
|---|---|
| até 25000 | azul |
| acima de 25000 até 50000 | verde |
| acima de 50000 até 75000 | amarelo |
| acima de 75000 até 100000 | vermelho |
| acima de 100000 | explosão |

A explosão continua sendo verificada ao somar energia (raio 8), mas com o estágio do calor: a energia guardada pode chegar ao máximo (100000) sem explodir; o calor acima de 100000, não.

### Outros

- Fica "queimando" (aceso) com combustível no tanque, sem castigo e com sinal.
- Só começa golpe sem castigo.
- Medidores de combustível e de água: quantidade ÷ 10000 × escala, truncado.
- São guardados com o bloco: tipo e quantidade de combustível, água, tempo de queima, calor, castigo e se estava ligado.

## Engrenagens e chave inglesa

Do BuildCraft Core 3.1.5. Código: `BuildCraftItems`; receitas no provedor "BuildCraft recipes" de `BuildCraftData`.

As cinco engrenagens são itens simples (pilha de 64) e ingredientes das máquinas: cada uma se faz com a anterior no meio e quatro do material em cruz.

| Item | Receita (3 × 3) |
|---|---|
| engrenagem de madeira (`wooden_gear`) | quatro gravetos em cruz, o meio vazio |
| engrenagem de pedra (`stone_gear`) | quatro pedregulhos em cruz, engrenagem de madeira no meio |
| engrenagem de ferro (`iron_gear`) | quatro barras de ferro em cruz, engrenagem de pedra no meio |
| engrenagem de ouro (`gold_gear`) | quatro barras de ouro em cruz, engrenagem de ferro no meio |
| engrenagem de diamante (`diamond_gear`) | quatro diamantes em cruz, engrenagem de ouro no meio |
| chave inglesa (`buildcraft_wrench`) | barra de ferro nos dois cantos de cima, engrenagem de pedra no centro, barra de ferro embaixo no meio |

A chave inglesa não tem durabilidade e empilha até 64; o id leva a palavra do mod porque "chave inglesa" é nome genérico que outros mods recriados também têm (`ids.md`, regra 2). Ela serve para virar um motor (seção seguinte).

Os ingredientes são os itens do jogo (pedregulho comum, barras e diamante), sem etiqueta: na 1.2.5 só existiam esses.

## Blocos dos motores

Código: `BuildCraftEnergy` (blocos, itens, tipo de block entity `buildcraft_engine` e a consulta `good-old-times:mj`), `EngineKind`, `EngineBlock`, `EngineBlockEntity`. As regras das seções acima decidem; o bloco só as liga ao mundo.

**Blocos.** Motor de redstone (`redstone_engine`), motor a vapor (`steam_engine`) e motor a combustão (`combustion_engine`): dureza 0,5, som de metal, picareta mais rápida mas qualquer ferramenta (ou a mão) o recolhe; cada um cai como ele mesmo. Não é um cubo cheio: não esconde a face dos vizinhos nem conduz redstone. Receita (3 × 3): três do material em cima, vidro no meio, engrenagem, pistão e engrenagem embaixo; redstone com tábuas (qualquer madeira) e engrenagem de madeira, vapor com pedregulho e engrenagem de pedra, combustão com barra de ferro e engrenagem de ferro.

**Consulta MJ.** `BuildCraftEnergy.MJ` acha o receptor de um bloco. Todo motor responde em todas as faces com o próprio reservatório (seção "O motor como receptor"); é ele que o motor de trás alimenta.

**Direção.** O motor aponta para uma das seis direções (`facing`), onde fica o bloco que recebe. Ao ser colocado, começa apontando para cima e se vira; o clique com a chave inglesa também o vira. Virar: a partir da direção seguinte à atual, na ordem baixo, cima, norte, sul, oeste, leste (e de volta ao começo), o motor pega a primeira cujo vizinho tem receptor MJ; a direção atual é a última tentada, então sem receptor nenhum ele fica como está. Exemplos ao colocar: só um receptor a oeste → oeste; receptores ao norte e a leste → norte; nenhum → cima. Sem a chave, o clique no motor de redstone não faz nada.

**Tique.** No servidor, a cada tique: sinal de redstone de qualquer vizinho, tempo do mundo e o receptor do bloco da frente (ou nenhum) vão para a regra. A explosão da regra é uma explosão de raio igual ao do tipo, no centro do bloco, que quebra blocos; o próprio motor (dureza 0,5) vai com ela.

**Guardado com o bloco.** `energy` (inteiro), `progress` (fracionário) e `mj` (a carga do reservatório). A parte do golpe não é guardada, como no original: um motor recarregado no meio de um golpe fica parado com o progresso salvo, e o próximo golpe começa dali.

**Espaço de item.** Todo motor tem um espaço. No motor a vapor é o do combustível, aberto à automação (funil, cano) por todas as faces, para pôr e para tirar; nos outros, nenhuma face o mostra. Quando a regra pede combustível (tempo de queima 0 e sinal de redstone), o bloco lê o tempo de queima do item na fornalha (o componente de combustível do item, como a fornalha o resolve); acima de 0, consome um item e devolve esse tempo. O último item de uma pilha que tem sobra de receita deixa a sobra no espaço: o balde de lava deixa o balde vazio. O espaço só aceita item com tempo de queima na fornalha, pela mão, pelo shift-clique e pela automação. Diferença: o original aceitava qualquer item, que ficava ali sem nunca queimar (decisão D1 do dono do projeto, 2026-12-22); um item assim, de um mundo salvo antes, fica no espaço até ser tirado e nunca é consumido. O conteúdo do espaço cai no chão quando o bloco sai.

**Tela do motor a vapor.** Clique sem a chave inglesa abre a tela "Motor a Vapor": o espaço em (80, 41), o inventário do jogador em (8, 84) e a barra em (8, 142); a tela recebe o tempo de queima restante e o total do item. O motor a vapor guarda também `burnTime` e `totalBurnTime`, e o item do espaço.

**Tanques do motor a combustão.** O espaço aceita, pela mão e pelo shift-clique, qualquer item que guarda água, lava, óleo, combustível ou biocombustível e consegue dar exatamente um balde (`FluidContainers`): os baldes, as latas e cápsulas do Forestry, as células do IndustrialCraft 2 e os recipientes de outros mods; outro líquido (leite, biomassa) ou outro item é recusado. Diferença: no original a mão punha qualquer item (decisão D1 do dono do projeto, 2026-12-22) e só esvaziavam os recipientes registrados no BuildCraft (decisão D4, mesma data). A cada tique a regra olha o espaço: um balde de lava, de óleo (`oil_bucket`), de combustível (`fuel_bucket`) ou de biocombustível (`biofuel_bucket`) vai para o tanque de combustível, um de água para o de água, só quando uma consulta sem encher aceita o balde inteiro (1000 unidades); o recipiente vazio fica no espaço (de uma pilha, só o do último item; os outros são gastos). Um balde de outro combustível com o tanque ocupado fica cheio no espaço. As latas e cápsulas do Forestry são gastas, uma por tique: nenhuma vazia volta (como no 1.2.5, em que só o balde deixava sobra). A garrafa de água não serve: guarda um terço de balde, e no 1.2.5 nunca foi registrada no BuildCraft. O espaço do motor a combustão é fechado à automação. As células de água e de lava do IndustrialCraft 2 também são gastas, como na 1.2.5.

Por fora, o motor a combustão recebe fluido (cano, bomba ou outro mod pelo sistema de transferência do Fabric) em todas as faces menos a da frente: água vai para o tanque de água; lava, óleo, combustível e biocombustível para o de combustível, com a regra de um tipo só. Nada sai. Uma unidade é um milésimo de balde (`FluidConstants.BUCKET / 1000` gotas); o que chega é contado em unidades inteiras, arredondado para baixo. A inserção participa de transações: abortada, os tanques voltam ao que eram.

**Tela do motor a combustão.** Clique sem a chave inglesa abre a tela "Motor a Combustão": o espaço em (52, 41), inventário e barra como no motor a vapor; a tela recebe as unidades de combustível, o tipo de combustível e as unidades de água.

O motor a combustão guarda `fuel` (o nome do tipo, ausente enquanto nenhum tipo foi registrado), `fuelQty`, `coolantQty`, `heat`, `penaltyCooling` e `burnTime`. "Estava ligado" não é guardado, como no original: um motor recarregado não começa castigo por ter perdido o sinal antes de salvar.

**Cliente.** O servidor manda estágio, progresso, parte do golpe, velocidade do pistão e se está aceso quando um golpe começa e a cada 20 tiques; entre dois envios o cliente avança o progresso pela velocidade recebida e para o golpe quando ele passa de 1. Enquanto o motor está aceso, sobe pó vermelho nos quatro lados, perto da base. No mundo, o modelo fixo é só a base; o renderizador desenha, virados para a frente do motor, a placa empurrada pelo golpe (até 7,99/16 de bloco na metade do golpe, de volta na outra metade), o fole (caixas de 10 × 2 × 10 empilhadas a cada 2/16 até a placa) e o tronco na cor do estágio (azul, verde, amarelo, vermelho; vermelho também na explosão). Um progresso de 1 ou mais no cliente é o pistão parado. O item mostra o motor inteiro, virado para cima, a um quarto do golpe, como o original: tronco azul, placa a 4/16 acima da base (3,995/16 no original, arredondado ao pixel) e três caixas de fole, a terceira escondida dentro da placa. Base, placa, fole e tronco usam as folhas originais inteiras (64 × 32), no mundo e no item. As lascas ao quebrar são cinza, do topo da grama sem cor, como no original, que não dava textura própria ao bloco.

**Telas no cliente.** A do motor a vapor desenha sobre o espaço uma chama de 14 de largura que baixa com o tempo de queima restante (12 linhas, tempo × 12 ÷ total). A do motor a combustão desenha os dois medidores de 16 × 58, combustível em (104, 19) e água em (122, 19), cheios de baixo para cima (unidades × 58 ÷ 10000) com o sprite parado do líquido (lava, óleo, combustível ou biocombustível; água), na cor dele, em ladrilhos de 16; o ladrilho de cima, cortado, mostra as primeiras linhas do sprite. As marcas vêm por cima do medidor inteiro, também da parte vazia, mas só quando o líquido enche ao menos uma linha: tanque vazio, medidor sem marcas. É o desenho do original, o mesmo em todas as telas com tanque deste motor e da Forestry (`LiquidGauge`).

## Adiado

O que o módulo energy do 3.1.5 tem e esta execução não fez, e a execução que o traz:

- ~~Canos~~: feitos na `bc-transport` (`docs/modpack/buildcraft-canos.md` e `buildcraft-canos-fluidos-energia.md`); o MJ agora corre pelos canos condutores.
- ~~Refinaria e a receita do combustível~~ (óleo para combustível): feitas na `bc-factory` (`docs/modpack/buildcraft-fabrica-maquinas.md`).
- ~~Plantas (blueprints) dos motores~~: feitas na `bc-builders-gates` (`docs/modpack/buildcraft-plantas.md`, seção Regras dos blocos do BuildCraft): a planta guarda só a direção do motor, que gira com ela.
- ~~Gatilhos de calor do motor~~ (azul, verde, amarelo, vermelho) para os portões: feitos na `bc-builders-gates` (`docs/modpack/buildcraft-portoes.md`, seção Gatilhos dos vizinhos).
