# BuildCraft: silício (mesa de montagem e chips)

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-C-silicon-3.1.5/` (o módulo do silício: laser, mesa de montagem, chips) e `buildcraft-client-B-factory-3.1.5/` (onde mora a lógica da mesa). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Código da regra: `com.goodoldtimes.buildcraft.silicon.AssemblyRule`, em Java puro (sem classe do jogo), testado sem abrir o jogo.

## Mesa de montagem

Regra: `AssemblyRule`.

A mesa de montagem não tem reservatório de MJ nem pede energia a canos: só recebe energia de lasers. Ela guarda 12 espaços de itens e uma lista de receitas planejadas pelo jogador.

- **Receita.** Uma receita de montagem é uma lista de tipos de item de entrada, uma energia (em MJ) e um resultado. Ela **pode ser feita** quando cada tipo de entrada está em algum dos 12 espaços; a quantidade não é conferida (uma receita com a mesma entrada duas vezes pede só que o tipo exista).
- **Saídas possíveis.** A mesa lista, na ordem do livro de receitas, toda receita que pode ser feita com o que está nos espaços. É dessa lista que o jogador escolhe.
- **Planejar.** Escolher uma saída que não está planejada a põe no fim do plano. Ela passa a ser a receita atual quando nenhuma receita planejada é a atual, mesmo que não possa ser feita agora.
- **Cancelar.** Escolher uma saída planejada a tira do plano. Se sobrar alguma receita planejada, a primeira do plano passa a ser a atual (mesmo que a cancelada não fosse a atual); se não sobrar, nenhuma é atual.
- **Próxima receita.** A mesa procura, depois da atual na ordem do plano, a primeira planejada que pode ser feita; não achando, a primeira planejada que pode ser feita desde o começo do plano; não achando, fica sem receita atual.
- **Energia.** Cada laser entrega MJ à mesa, que soma sem limite. A energia fica guardada mesmo sem receita atual.
- **A cada tique**, havendo receita atual: se ela não pode mais ser feita, a mesa passa para a próxima (e para, se não houver). Quando a energia guardada alcança a da receita, a energia vai a 0 (o que passou da conta se perde), sai um item de cada entrada do primeiro espaço que a tem, o resultado é entregue e a mesa passa para a próxima receita.
- **Pôr um item num espaço**, sem receita atual, faz a mesa procurar a próxima receita.
- **Progresso** (a barra da tela): a energia guardada dividida pela da receita atual, no máximo cheio; vazio sem receita atual.
- **Gravado:** a energia, as receitas planejadas e a atual (só se ainda estiver no plano), além dos 12 espaços. Uma mesa nova começa com energia 0, sem plano e sem receita atual.

Diferenças do 1.2.5:

- No 1.2.5 as receitas planejadas eram gravadas pelo item do resultado; aqui são gravadas pelo id da receita. Uma receita que deixou de existir (por um pacote de dados) fica no plano, mas nunca pode ser feita.

## O bloco da mesa

Bloco `assembly_table`: de metal, dureza 0,5, uma mesa baixa (9/16 de bloco de altura). Um clique abre a tela; a regra roda só no servidor, com as receitas do tipo `good-old-times:assembly` do servidor.

- **Espaços:** os 12 espaços ficam abertos a canos por todas as faces.
- **Saídas possíveis na tela:** ordenadas pelo id da receita, para que servidor e tela concordem sobre a posição de cada uma; clicar numa planeja ou cancela (o botão do menu é a posição na lista). O plano, a receita atual e as saídas possíveis chegam ao cliente pela atualização do bloco; o progresso, por um valor do menu de 0 a 1000.
- **Para onde vai o resultado:** para um inventário vizinho (enchendo vizinhos ao acaso enquanto couber), senão para um cano vizinho que aceite (um ao acaso), senão cai no mundo, no centro da mesa, 0,7 acima da base. É a mesma ordem da saída das máquinas da fábrica (`MachineOutput`), que a mesa usa, trocando só o ponto onde o item cai.
- **Quebrar a mesa** apaga o que está nos 12 espaços, como no 3.1.5, cuja mesa não tinha nada que devolvesse os itens (escolha do dono, 2026-12-13).

Diferenças do 1.2.5:

- No 1.2.5, quando o inventário vizinho aceitava só parte do resultado e nenhum cano aceitava o resto, o resultado inteiro ainda caía no mundo (duplicando a parte guardada); aqui cai só o que sobrou.
- A ordem das saídas possíveis no 1.2.5 era a do registro das receitas no código; aqui é a do id da receita.

## Laser

Regra: `com.goodoldtimes.buildcraft.silicon.LaserRule`, em Java puro, testada sem abrir o jogo. Fonte: `TileLaser` e `BlockLaser` do módulo do silício.

O laser é quem alimenta a mesa de montagem: guarda MJ vindo de motores ou canos e o repassa, aos poucos, a uma mesa à sua frente.

- **Reservatório.** Recebe no mínimo 25 e no máximo 25 MJ por entrega, ativa com 25 e guarda até 1000. Não perde energia com o tempo e não tem trabalho periódico: no 3.1.5 o laser não passava pela rotina comum das máquinas, que é quem aplicava a perda.
- **Pedido aos canos.** Pede 25 MJ, a não ser que já tenha 200 ou mais guardados e não esteja mirando nenhuma mesa; aí não pede nada.
- **Volume de busca.** Um cubo de 5 blocos para cada lado do laser, cortado na metade para onde ele aponta: no eixo da frente, vai da camada do próprio laser até 5 blocos adiante (a camada do laser entra).
- **A cada tique**, nesta ordem:
  - Sem nada guardado, o laser apaga o feixe e esquece a mesa; não faz mais nada.
  - Se passaram tiques suficientes desde a última busca (200 para a primeira, contando do tempo 0 do mundo; depois 190 mais um sorteio de 0 a 19), procura no volume as mesas que têm receita atual e escolhe uma ao acaso; achando, mira nela e reposiciona a ponta do feixe. Não achando nenhuma, fica com a mira que já tinha.
  - Se a mesa mirada sumiu ou não tem mais receita atual, o feixe apaga.
  - Com o feixe aceso, a ponta muda de lugar de tempos em tempos (a primeira vez depois de 10 tiques; depois a cada 5 mais um sorteio de 0 a 9).
  - Com o feixe aceso, tira até 4 MJ do reservatório (tudo o que houver, se for menos) e entrega à mesa.
- **Cor do feixe.** Segue a média da energia entregue nos últimos 100 tiques (`PowerAverage`): até 1 MJ a primeira textura, até 2 a segunda, até 3 a terceira, acima disso a quarta. Um feixe que acaba de acender conta como zero os tiques que ainda não teve, então começa na cor mais fraca e, com 4 MJ por tique, chega à mais forte em 76 tiques; uma falha ou um pico de um tique quase não aparece. Apagado o feixe, a média recomeça. O laser do robô do construtor usa a mesma média, sobre o tamanho da fila (`buildcraft-plantas.md`). Fonte: `EntityEnergyLaser` do núcleo.
- **Ponta do feixe.** No centro da mesa, a 9/16 da altura do bloco, deslocada ao acaso até 0,1 bloco em x e em z. O feixe sai do laser 0,3 bloco à frente do centro do bloco.

O bloco `buildcraft_laser`: de metal, dureza 0,5, um cubo que não esconde os vizinhos. Aponta para longe da face em que foi colocado (seis direções); recebe MJ por todas as faces. Grava só a energia guardada (`mj`); a mira e o feixe não são gravados e voltam com a busca seguinte. O cliente recebe a mesa mirada, a ponta do feixe e a energia entregue no último tique, para desenhar o feixe sem entidade; a média da cor é feita no cliente e não é gravada.

Diferenças do 1.2.5:

- No 1.2.5 o feixe era uma entidade; aqui é desenhado a partir do estado sincronizado do bloco.
- No 1.2.5 a ponta do feixe ficava 0,025 bloco antes do centro da mesa em x e z; aqui fica no centro.

## Receitas

Duas receitas de bancada e quinze da mesa de montagem (tipo `good-old-times:assembly`, arquivo `assembly/<resultado>`). Fonte: os registros de receitas de `BuildCraftSilicon` e `BuildCraftTransport` do 3.1.5; o teste `BuildCraftSiliconDataTest` fixa cada linha.

Bancada (as duas na mesa de trabalho comum, sem sobras):

- `buildcraft_laser`: `ORR` / `DDR` / `ORR`, com O obsidiana, R redstone e D diamante.
- `assembly_table`: `ORO` / `ODO` / `OGO`, com O obsidiana, R redstone, D diamante e G engrenagem de diamante.

Mesa de montagem (uma unidade de cada entrada; o jogo antigo gravava chips e portões como valores de dano de um item só, aqui cada um tem seu id):

| Resultado | Entradas | Energia (MJ) |
|---|---|---|
| `redstone_chipset` | redstone | 10000 |
| `redstone_iron_chipset` | redstone, lingote de ferro | 20000 |
| `redstone_golden_chipset` | redstone, lingote de ouro | 40000 |
| `redstone_diamond_chipset` | redstone, diamante | 80000 |
| `red_pipe_wire` (8) | corante vermelho, redstone, lingote de ferro | 500 |
| `blue_pipe_wire` (8) | lápis-lazúli, redstone, lingote de ferro | 500 |
| `green_pipe_wire` (8) | corante verde, redstone, lingote de ferro | 500 |
| `yellow_pipe_wire` (8) | corante amarelo, redstone, lingote de ferro | 500 |
| `buildcraft_gate` | chip de redstone | 20000 |
| `iron_and_gate`, `iron_or_gate` | chip de ferro, fio vermelho | 40000 cada |
| `gold_and_gate`, `gold_or_gate` | chip de ouro, fio vermelho, fio azul | 80000 cada |
| `diamond_and_gate`, `diamond_or_gate` | chip de diamante, os quatro fios | 160000 cada |
