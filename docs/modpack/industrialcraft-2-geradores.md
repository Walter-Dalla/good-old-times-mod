# IndustrialCraft 2: geradores

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`. A rede de EU que recebe a energia está em `docs/modpack/industrialcraft-2.md`.

Código: pacote `com.goodoldtimes.ic2.generator`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A tabela `GeneratorKind` é a fonte única dos números abaixo; o tique comum fica em `GeneratorBuffer`, a aparência acesa dos geradores lentos em `ActivityMeter`, e a regra de combustível de cada gerador numa classe própria, citada na sua seção.

Os valores de configuração do modpack (`docs/modpack/README.md` § Valores de jogo) são comportamento fixo, não configuração: energia base do gerador 10, do geotérmico 20, fator 100 do solar, do hídrico e do eólico.

## Tabela

| Gerador | Id | Pacote (EU por tique) | Buffer (EU) |
|---|---|---|---|
| Gerador | `good-old-times:ic2_generator` | 10 | 4000 |
| Gerador geotérmico | `good-old-times:geothermal_generator` | 20 | 100 |
| Moinho de água | `good-old-times:water_mill` | 2 com água no tanque; sem ela, o que a água em volta dá (começa em 2) | 100 |
| Painel solar | `good-old-times:ic2_solar_panel` | 1 | 100 |
| Moinho de vento | `good-old-times:wind_mill` | pela altura e pelo vento (começa em 4) | 100 |

O pacote é também a saída máxima que o gerador declara à rede (a que limita a descoberta dos caminhos). No moinho de água e no de vento ele muda com a regra; vale o do último tique.

## Regra comum

Todo gerador guarda **combustível** em unidades: cada tique que produz queima uma unidade e soma um pacote ao buffer. A cada tique, nesta ordem:

1. **Decide se converte**, pelo estado do começo do tique: por padrão, converte quando há combustível (acima de 0) e um pacote ainda cabe no buffer (carga + pacote ≤ buffer).
2. **Pede combustível** quando precisa: por padrão, quando o combustível acabou (0 ou menos) e um pacote cabe no buffer. Cada gerador tem a sua forma de ganhar combustível (seções abaixo). Como a decisão do passo 1 veio antes, o combustível ganho num tique só começa a queimar no tique seguinte.
3. **Converte**, se o passo 1 decidiu: soma um pacote (o valor atual, depois do passo 2) à carga e queima uma unidade.
4. **Entrega**, com carga acima de 0: primeiro o espaço de carga carrega um item elétrico com o que puder; depois o gerador emite min(pacote, carga) na rede e fica com o que a rede não usou.
5. A carga nunca passa do buffer: o excesso se perde.

**Aparência acesa.** O gerador e o geotérmico ficam acesos no tique em que convertem. O painel solar, o moinho de água e o de vento decidem a cada 256 tiques: ficam acesos se, desde a última decisão, os tiques que produziram foram mais numerosos que os que não produziram. Cada bloco começa numa fase aleatória dessa contagem, para não trocarem todos juntos.

## O que cai ao minerar

Todo gerador cai como um `ic2_generator`, menos o moinho de água, que cai como ele mesmo. O painel solar, o geotérmico e o moinho de vento minerados devolvem, portanto, só o gerador que entrou na receita deles.

## Receitas

As receitas de bancada dos geradores estão em `industrialcraft-2-materiais.md` § Receitas de bancada. O gerador a combustível tem duas formas, ambas com a bateria RE (uma com a fornalha do jogo e um bloco de máquina, outra com a fornalha de ferro e ferro refinado); o geotérmico, o moinho de água, o painel solar e o moinho de vento levam um gerador a combustível.

## Gerador

Regra em `FuelBurner`; o espaço de combustível, visto do mundo, em `FuelSlot`.

- Pacote 10, buffer 4000.
- Com o combustível acabado e um pacote cabendo no buffer, pega um item do espaço de combustível: o tempo de queima do item na fornalha do jogo, dividido por 4 (arredondado para baixo), vira tiques de combustível. Um item com sobra de receita (o balde de um balde com algo dentro) deixa a sobra no lugar.
- O balde de lava nunca é aceito. Um item cujo valor dá 0 (não é combustível, ou queima menos de 4 tiques) também não.
- O tempo de queima é o do jogo para todo item, **sem exceção para a sucata**: a 1.95b zera o da sucata só quando a opção `enableBurningScrap` está desligada, e o modpack a deixa ligada. A sucata queima 350 tiques na fornalha (valor que o mod dá a ela, ver `industrialcraft-2-materiais.md` § Combustível): no gerador, 350 ÷ 4 = 87 tiques de 10 EU, ou seja 870 EU por sucata.
- Um carvão (1600 tiques na fornalha) dá 400 tiques de combustível, ou seja **4000 EU** quando a rede leva todo pacote: 400 tiques de 10 EU.
- **Continua queimando com o buffer cheio.** Ao contrário dos outros geradores, decide converter só por ter combustível, sem olhar se o pacote cabe; o que passa do buffer se perde. Com a rede sem levar nada, o combustível que já entrou queima até o fim e a energia sobrando some. Um item novo, porém, só entra quando um pacote cabe no buffer.
- O medidor de combustível usa como marca cheia o valor do último item que entrou.
- A lata de combustível cheia (item de outra execução) usa outro valor na 1.95b, e não o da fornalha; fica para quando ela existir.

## Gerador geotérmico

Regra em `GeothermalTank`; o espaço do fluido, visto do mundo, em `TankSlot` (o mesmo do moinho de água).

- Pacote 20, buffer 100, tanque de 24000 unidades de lava.
- Um balde de lava (devolve o balde vazio) ou uma `lava_cell` (consumida) acrescenta 1000 unidades, só enquanto cabem 1000 inteiras no tanque.
- Qualquer outro item que guarda lava e consegue dar exatamente um balde dela também acrescenta 1000 (ver "Fluidos" em § No mundo).
- Pede combustível a todo tique (sempre que o tanque não passa do máximo), e não só com o tanque vazio: um balde no espaço entra assim que houver lugar.
- Cada tique que produz gasta uma unidade. Um balde dá **1000 tiques** produzindo, ou seja 20000 EU com a rede levando tudo. Com o buffer cheio não produz e não gasta lava.
- Lava vinda de uma bomba encostada (seção Bomba de `industrialcraft-2-mineracao.md`): das unidades oferecidas, o tanque aceita o que cabe e guarda **metade** do aceito; devolve o resto. As 3000 da bomba num tanque vazio viram 1500 unidades.
- Lava vinda de canos (só com o BuildCraft presente, no original; ele está no modpack): entra por qualquer face, uma unidade por milibalde, sem a metade perdida da bomba, até as 24000 do tanque. Só lava; nada sai do tanque por cano. Os portões do BuildCraft leem o conteúdo do tanque. O moinho de água não tem essa ligação: cano nenhum se conecta a ele.

## Moinho de água

Regra em `WaterMillRule`.

- Buffer 100, tanque de 2000 unidades de água; pacote inicial 2.
- Um balde de água (devolve o balde vazio) ou uma `water_cell` (consumida) acrescenta 500 unidades, só enquanto cabem 500 inteiras. **Só o balde põe o pacote em 2.** A célula acrescenta as 500 unidades e deixa o pacote como estava: depois de um tique seco (sem água em volta) o pacote é 0, e as 500 unidades queimam em 500 tiques sem dar nenhum EU; depois de um balde o pacote continua 2.
- Qualquer outro item que guarda água e consegue dar exatamente um balde dela conta como a célula: 500 unidades, sem mexer no pacote (ver "Fluidos" em § No mundo).
- Com o tanque vazio, usa a água em volta: conta os blocos de água (parada ou corrente) no cubo 3×3×3 em volta do moinho, de 0 a 26. A contagem é refeita a cada 128 tiques, a primeira no primeiro tique (cada moinho começa numa fase aleatória). A cada tique em que começa sem água no tanque, soma essa contagem a um pequeno estoque; o pacote passa a ser o estoque ÷ 100 (inteiro) e o resto fica para o tique seguinte. Pacote acima de 0 dá uma unidade de combustível.
- Como a decisão de converter vem antes de ganhar o combustível (regra comum), cada pacote da água só é produzido no tique seguinte, e nesse tique a água não é somada ao estoque. Por isso a média fica abaixo de contagem ÷ 100 por tique. **Medido** (`WaterMillRuleTest`, contagem independente da regra): com 26 blocos de água, 2063 EU em 10000 tiques, cerca de 0,206 EU por tique, e não 0,26.
- Sem água em volta e com o tanque vazio, não produz nada.
- **Bloco com água, hoje.** Conta todo bloco do cubo cujo fluido é água, parada ou corrente, inclusive um bloco alagado (*waterlogged*): é a forma atual de um bloco de água ao lado do moinho.

## Painel solar

Regra em `SolarRule`.

- Pacote 1, buffer 100.
- Olha para o sol no primeiro tique e depois a cada 128 tiques; cada painel começa numa fase aleatória, para não olharem todos juntos.
- O sol está visível quando: é dia, a dimensão tem céu, o bloco acima do painel vê o céu aberto, e não chove nem troveja, a não ser que o bioma não tenha chuva (o deserto da 1.2.5).
- Sol visível na última olhada: uma unidade de combustível por tique (o fator 100 do modpack quer dizer sempre), ou seja **1 EU por tique**. Sol não visível ao olhar: o combustível acumulado vai a 0 e o painel para.
- Pede combustível a todo tique; o combustível acumula enquanto o buffer está cheio, e só se perde na próxima olhada sem sol.
- Uma nuvem (ou o anoitecer) só é percebida na olhada seguinte: o painel continua produzindo até lá, até 127 tiques a mais. No próprio tique da olhada ainda produz uma vez, porque a decisão de converter vem antes (regra comum); o combustível fica então em −1, e quando o sol volta o primeiro tique de sol só o traz de volta a 0.
- De noite não produz nada.

## Moinho de vento

Regras em `Wind` (o vento do servidor) e `WindMillRule`; o lugar do moinho, visto do mundo, em `WindSite`.

**Vento.** Uma força só para o servidor inteiro, que começa em 10 + um sorteio de 0 a 9. É atualizada no primeiro tique do jogo e depois a cada **128 tiques** (na 1.95b, no gancho de tique do jogo do mod, uma vez por tique de jogo). Em cada atualização:

- a chance de subir é 10 em 100, menos 1 por unidade acima de 20; a de descer é 10 em 100, menos 1 por unidade abaixo de 10;
- tenta subir primeiro e só tenta descer se não subiu; cada tentativa sorteia de 0 a 99 e tem sucesso com o sorteio **menor ou igual** à chance. Por causa do "igual", uma chance 0 ainda acerta com o sorteio 0: a força pode chegar a 31 e descer até −1, embora fique quase sempre entre 10 e 20.
- A força não é salva com o mundo: volta a ser sorteada quando o jogo abre.

**Moinho.** Buffer 100, pacote inicial 4.

- A cada 128 tiques (o primeiro no primeiro tique, cada moinho numa fase aleatória) calcula um valor em EU por tique: força × (Y − 64 − obstrução) ÷ 750. A obstrução é o número de blocos que não são ar na caixa de 9 de largura, 7 de altura (de 2 abaixo a 4 acima) e 9 de fundo em volta do moinho, menos 1 pelo próprio moinho, recontada a cada 1024 tiques.
- Valor 0 ou menos: não produz nada.
- Com trovoada o valor é multiplicado por 1,5; senão, com chuva, por 1,2.
- **Quebra:** com o valor acima de 5, cada cálculo sorteia de 0 a 4999; um sorteio menor ou igual a (valor − 5) quebra o moinho: o bloco vira um `ic2_generator` e caem de 0 a 4 lingotes de ferro. Valor exatamente 5 nunca quebra.
- A cada tique o valor é somado a um estoque fracionário; a parte inteira é o pacote do tique e sai do estoque. Pacote acima de 0 dá uma unidade de combustível.
- Como a decisão de converter vem antes de ganhar o combustível (regra comum), um tique com pacote 0 ainda queima a unidade ganha no tique anterior, e o pacote positivo seguinte entra sem queimar: cada tique de pacote 0 custa um pacote. Por isso a produção fica um pouco abaixo de valor × tiques, bem abaixo quando o valor está perto de 1. **Medido** (`WindMillRuleTest`, contagem independente da regra), força 20, sem obstrução, 12800 tiques:

| Y | Valor (EU/tique) | Valor × 12800 | Produzido |
|---|---|---|---|
| 100 | 0,96 | 12288 | 11775 |
| 160 | 2,56 | 32768 | 32766 |
| 160, chuva | 3,072 | 39321,6 | 39318 |
| 160, trovoada | 3,84 | 49152 | 49148 |
| 250 | 4,96 | 63488 | 63483 |

**Mundo mais alto.** Na 1.2.5 o mundo ia até Y 255 (força 20: valor 5,09, quase sem risco de quebra). Hoje vai até Y 319, e a fórmula é mantida: em Y 319, sem obstrução, o valor é 3,4 com força 10, **6,8 com força 20** e 10,54 com força 31. Com força 20 ali, cada cálculo tem 2 chances em 5000 de quebrar o moinho (sorteios 0 e 1), o que dá em média uns 320000 tiques, cerca de 4 horas e meia de jogo; com trovoada (valor 10,2) são 6 em 5000.

O medidor do rotor mostra valor ÷ 3, e o de aquecimento, o quanto o valor passa de 5 (cheio em 10).

## Sons

Na 1.95b o gerador toca um som em laço, no centro do bloco e no volume padrão, enquanto está aceso, e o corta quando apaga; não há som de partida nem de parada. Como o aceso segue a regra de cada um (seção "Regra comum"), o gerador e o geotérmico tocam enquanto convertem, e os moinhos seguem a contagem de 256 tiques.

| Gerador | Arquivo |
|---|---|
| Gerador | `generator_loop` |
| Gerador geotérmico | `geothermal_loop` |
| Moinho de água | `watermill_loop` |
| Moinho de vento | `wind_gen_loop` |
| Painel solar | nenhum: silencioso na 1.95b |

Aqui: `Ic2Sounds.blockLoop` com o bloco de cada tipo e o som, lido pelo cliente da propriedade `active` do bloco (`Ic2BlockLoopSounds`, ouvido até 16 blocos).

## No mundo

Código: `GeneratorBlock`, `GeneratorBlockEntity`, `GeneratorMenu` e `Ic2Generators` (pacote `com.goodoldtimes.ic2`), `Ic2Wind` para o vento do servidor, `GeneratorScreen` no cliente.

- **Bloco.** Dureza 3, metal, minerado com picareta (sem picareta não cai nada). A frente fica virada para o jogador ao colocar, só na horizontal. Clique direito abre a tela.
- **Rede.** Todo gerador emite pelas seis faces e não recebe por nenhuma. A saída máxima que declara à rede é o pacote do último tique, nunca abaixo de 0 (o do moinho de vento pode ficar negativo na regra).
- **Espaços.** O de cima aceita só um item elétrico de nível 1 e o carrega como fonte de nível 1, com o limite de transferência do item, antes de emitir (passo 4); um cristal de energia ou lapotron não entra. No shift-clique, um item que ele aceita vai para ele. O gerador, o geotérmico e o moinho de água têm também o espaço de combustível, que só aceita, à mão e por funil, o que aquele gerador usa: no gerador, um combustível da fornalha que dê ao menos um tique (o balde de lava não); no geotérmico e no moinho de água, um recipiente do seu fluido (item Fluidos abaixo). Diferença: na 1.2.5 era um espaço simples, que aceitava qualquer item e o deixava parado (decisão do dono do projeto, 2026-12-23). Um item que não serve, deixado ali num mundo mais antigo, continua no lugar e pode ser tirado. O painel solar e o moinho de vento só têm o de cima.
- **Funis.** Pela face de baixo, o espaço de combustível; pelas outras cinco, o de cima.
- **Fluidos.** O espaço do geotérmico e do moinho de água: o balde do fluido certo vira balde vazio no lugar; a célula (`lava_cell`, `water_cell`) é consumida, sem devolver a célula vazia. Qualquer outro item que guarda o fluido serve também (`FluidContainers`), se consegue dar exatamente um balde (81000 gotas): a lata e a cápsula do Forestry são gastas, inclusive a última, como no original, que já as aceitava com o BuildCraft presente; um recipiente de outro mod vira o que a sua própria reserva de fluido diz, e de uma pilha some um. O que não dá um balde exato (a garrafa de água) não entra no espaço. Diferença: o original só conhecia os recipientes registrados no BuildCraft (decisão D4 do dono do projeto, 2026-12-22).
- **Canos de fluido.** `GeneratorBlockEntity.fluidStorage`, registrado em `FluidStorage.SIDED`, responde só no geotérmico: 81 gotas por unidade, só unidades inteiras.
- **Salvo com o mundo:** o combustível (`fuel`), a carga (`storage`) e os espaços. A fase aleatória de cada regra não é salva: é sorteada de novo ao carregar.
- **Aceso.** O gerador acende no tique em que converte e solta fumaça e chama na frente, embaixo; o geotérmico acende no tique em que converte; o painel solar e os moinhos seguem a contagem de 256 tiques.
- **Céu do painel.** "O bloco acima vê o céu" é lido das fontes de luz do céu do chunk, que mudam junto com o bloco: vidro deixa passar, folhas não (como na 1.2.5).
- **Moinho de vento.** A altura é o Y do bloco; a obstrução conta a caixa no mundo. Ao quebrar, o bloco vira um `ic2_generator` vazio, com a mesma frente, e caem de 0 a 4 lingotes de ferro.
- **Tela** (176 × 166). Gerador e geotérmico: espaços em (65, 17) e (65, 53), o medidor de combustível entre eles e a barra de carga à direita. Moinho de água: espaços em (80, 17) e (80, 53), o medidor do tanque entre eles. Painel solar e moinho de vento: um espaço em (80, 26) e, abaixo, o sol (aceso quando o sol foi visto na última olhada) ou o rotor (valor ÷ 3, cheio em 3 EU/t) com o aquecimento por cima (o quanto o valor passa de 5, cheio em 10).
- **Item.** O gerador, o geotérmico e o painel solar dizem a sua saída fixa ("Output: 10 EU/t").
