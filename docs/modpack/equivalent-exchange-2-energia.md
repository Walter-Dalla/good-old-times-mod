# Equivalent Exchange 2: energia

A rede de EMC das máquinas do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP): coletores, relés e quem recebe deles. As regras ficam em `com.goodoldtimes.ee2.energy`, sem nenhuma classe do jogo; só `TimeFactor` importa o jogo. As linhas citadas são dos arquivos de `EE2ClientV1.4.6.7/ee/` da referência.

## A rede

- **Unidade.** As máquinas contam em EMC escalado, um inteiro: 80 unidades valem 1 EMC (`TileCollector.java:426`, `TileRelay.java:355`).
- **Pacote.** Quem envia pergunta a cada vizinho se ele aceita o pacote e depois entrega (`EmcNode.receive`, `IEEPowerNet.java`). O pacote é aceito inteiro ou recusado. A resposta é recalculada na entrega, e pode ser outra.
- **Lados.** Toda varredura segue a mesma ordem: cima, baixo, +z (sul), −z (norte), +x (leste), −x (oeste) (`TileCollector.java:334-340`, `TileRelay.java:406-430`). Quem recebe também é informado do lado, mas nenhuma máquina o usa: coletor (`TileCollector.java:322-332`), relé (`TileRelay.java:362-377`), condensador (`TileCondenser.java:340-350`) e fornalhas (`TileDMFurnace.java:618-628`).
- **Bônus.** Cada relé tem um bônus, que o coletor soma ao que oferece e ao que entrega a ele (`TileCollector.java:339`). As outras máquinas têm bônus 0.

## O fator de tempo

O Watch of Flowing Time acelera as máquinas da dimensão, no pedestal ou com os jogadores. Coletores, relés e as duas fornalhas multiplicam o trabalho pelo inverso do fator; o condensador nunca o lê.

- **Conta.** Começa em 1 e é multiplicado por 0,9 uma vez por pedestal, com o arredondamento de `float` do original, e nunca fica abaixo de 0,1 (`EEBase.java:1000-1011`). Os relógios dos jogadores fazem a mesma conta, sem piso (`EEBase.java:1059-1067`): cada relógio ativo conta a sua carga mais 1 (`mod_EE.java:345-362`). As máquinas usam 1 dividido pelo produto dos dois (`TileEE.java:61-64`). O original ainda multiplica por um fator de configuração sobre 16, que no pacote é 16, ou seja, 1.
- **Lugares numerados.** Um pedestal com o relógio, ao ser ligado, ocupa o primeiro número livre a partir de 0 (`EEBase.java:1013-1023`). Toda varredura vai de 0 até a quantidade de entradas menos 1 (`EEBase.java:1004`, `1028`, `1036`).
- **Peculiaridade mantida.** Desligar um pedestal deixa um buraco, e quem está além da quantidade não conta. Com A e B ligados o fator é 0,81; desligado o A, o B fica sozinho no número 1 e o fator volta a 1; um terceiro pedestal ocupa o número 0 e o fator volta a 0,81.
- **Validação.** Sai da lista a entrada cuja posição não tem um pedestal ligado, e também a repetida (`EEBase.java:1025-1048`). Acontece uma vez por tick (`mod_EE.java:175`), a cada leitura do fator e quando o efeito do relógio é desligado (`TilePedestal.java:534-538`, `1133-1135`). A quantidade diminui durante a própria varredura, que por isso termina antes. A validação não pergunta o que o pedestal segura: um que segue ligado continua contando.
- **Pedestal longe.** Um pedestal em chunk descarregado continua contando. No original a própria consulta carregava o chunk (`World.java:364-366`, `1699-1709`; `ChunkCache.getChunk`), encontrava o pedestal ligado e o mantinha. Aqui a entrada fica sem que o chunk seja carregado, o que dá a mesma conta.
- **Ao carregar.** Um pedestal salvo ligado se acrescenta de novo no primeiro tick depois de carregar (`TilePedestal.java:86-89`, `526-531`). A lista nunca é salva: depois de reiniciar o servidor, ela se refaz à medida que os chunks carregam. Quando só o chunk recarrega, o pedestal pode ocupar um número menor, e a varredura tira a entrada antiga. Um que não contava, por estar além da quantidade, volta então a contar.
- **Dimensões.** O original tem uma lista só e a confere contra o mundo que está rodando; com um jogador há um mundo por vez. Aqui há uma lista por dimensão, e um pedestal só acelera as máquinas da sua.
- **Só no servidor** (`EEBase.java:1027`). O cliente mostra o que as máquinas sincronizam.

No código: `PedestalSlots` (lugares), `TimeFactorRule` (conta) e `TimeFactor` (uma lista por dimensão). O bloco do pedestal implementa `TimeFactor.Pedestal` para a validação saber se está ligado.

## Coletor

`CollectorRule` e `CollectorLevel`. Os três níveis têm o mesmo código e diferem só nestes números (`TileCollector.java`, `TileCollector2.java`, `TileCollector3.java`):

| | Mk1 | Mk2 | Mk3 | Linhas |
|---|---|---|---|---|
| Espaços | 11 | 15 | 19 | `:17` |
| EMC escalado por ponto de luz | 1 | 3 | 10 | Mk1 `:470`, Mk2 e Mk3 `:475` |
| Limite do estoque | 800 000 | 2 400 000 | 4 800 000 | `:353` |
| Luz do bloco | 7 | 11 | 15 | Mk1 `:754`, Mk2 e Mk3 `:759` |

Os espaços: 0 é o de trabalho; do 1 ao antepenúltimo, a grade; o penúltimo é a saída; o último é a trava, que diz em que combustível parar.

**Produção.** O sol vale 16 onde a água evapora e, fora dali, a luz do bloco de cima mais 1 (`:376-384`). A produção do tick é sol × fator do nível × inverso do fator de tempo, sem a parte quebrada (`:465-471`).

**Ordem do tick** (`:390-443`): estoque negativo volta a 0; mede-se o progresso; decide-se se há trabalho; cada pilha da grade anda um espaço em direção à saída, se ele estiver vazio; decide-se de novo; soma-se o que chegou desde o último tick; trabalha-se ou envia-se.

**Há trabalho** quando o espaço 0 pode ser trabalhado e o produto tem lugar. Isso não é um estado guardado: é recalculado a cada pergunta, também na que um vizinho faz ao entregar um pacote, e **mexe nos espaços**:

- *Encher o espaço 0* (`:268-292`): vazio, ele recebe a última pilha da grade que seja combustível, não seja Aeternalis Fuel nem o item da trava; sem nenhuma, recebe a saída, também a que é o item da trava.
- *Estrela de Klein cheia* (`:298-316`): passa à saída; se a saída está ocupada, o que há nela vai antes para o primeiro espaço livre da grade. Sem espaço livre a estrela fica.
- *Lugar do produto* (`:541-641`): serve a saída vazia, ou com o mesmo item e menos que a pilha máxima dele. Com outro item, a saída é passada para a grade. Cheia, primeiro as pilhas completas de Mobius Fuel ou do item da trava vão para o baú, e depois a saída vai para a grade.

**Com trabalho** o coletor não envia nada e aceita qualquer pacote, sem limite (`:322-332`, `:415-434`). A produção entra no estoque, e então:

- uma estrela recebe até produção × nível da estrela pontos no tick, 80 do estoque por ponto (`:423-429`);
- um combustível vira o próximo enquanto o estoque pagar a diferença de EMC, também várias vezes no mesmo tick (`:430-434`, `:643-704`).

**Sem trabalho** (`:343-365`) o coletor pergunta a cada vizinho se aceita a produção inteira mais o bônus dele.

- Ninguém aceita: a produção entra no estoque se couber inteira no limite; senão se perde.
- Alguém aceita: a produção é dividida por quantos aceitaram, sem a parte quebrada, e cada um dos **seis** lados recebe a parte mais o seu bônus se a aceitar. Quem recusou a produção inteira pode aceitar a parte, e então sai mais do que se produziu: 16 entre vizinhos com espaço enorme, 10 e enorme dá 8, 8 e 8. O resto da divisão se perde, e tudo se perde quando a parte é menor que 1.
- O estoque nunca é enviado. Só o trabalho o gasta.

**Combustíveis** (`:485-541`, `EEMaps.java:839-851`). São os 15 itens da tag `good-old-times:ee2/fuels`, que quem usa a regra consulta:

- *Os da cadeia.* Sem trava, cada um vira o seguinte: carvão vegetal, redstone, carvão mineral, pólvora, pó de pedra luminosa, Alchemical Coal, pó de blaze, pedra luminosa, Mobius Fuel, Aeternalis Fuel.
- *Os que só têm próximo com trava.* A vara de blaze e os quatro que vêm dos outros mods: célula de lava e Uranium Drop (`EEAddonIC2.java:96-102`), nikolite (`EEAddonRP2.java:64`) e balde de óleo (`EEAddonBC.java:14`).
- *Com um combustível na trava*, qualquer um dos 15, tudo o que vale menos que ele vira diretamente o item da trava. Uma trava que não é combustível é jogada para fora na primeira vez em que o próximo é procurado.
- *O balde de óleo* não empilha e, usado, deixa o balde vazio no espaço 0 (`:693-697`). O balde vazio não é combustível e fica ali até o jogador tirá-lo. Se o estoque ainda pagar a diferença naquele mesmo tick, porém, ele também vira o item da trava, porque vale 768 e só o começo do tick pergunta se é combustível.

**Baú** (`TileEE.java:70-148`). O Aeternalis Fuel e o item da trava, prontos, vão um a um para o primeiro baú (comum ou alquímico) na ordem cima, baixo, +x, −x, +z, −z, que não é a dos pacotes. Só esse baú é tentado; se ele não tem lugar para a pilha inteira, o produto fica na saída.

**Peculiaridades mantidas:**

- *O produto entope a entrada.* Trava em carvão e 2 redstones: acabada a redstone, os 2 carvões voltam da saída para o espaço 0 e ficam, e a redstone posta depois nunca é trabalhada. Um combustível sem próximo entope do mesmo jeito. Nada se perde.
- *Trabalho pago sem produto.* Se a saída enche no meio de um tick e não há para onde passá-la, cada passo seguinte daquele tick é cobrado sem gastar o combustível nem dar produto (`:430-434`, `:643-644`).
- *Estrelas empilhadas.* Ao passar a saída para a grade, duas estrelas iguais e com a mesma marca de carga formam uma pilha de 2, embora não empilhem (`:566-590`). A pilha fica com os pontos da que já estava na grade.
- *Progresso de uma estrela com trava.* O indicador, que sem trava fica cheio (24), pode mostrar menos: uma estrela com carga vale 0 na comparação com a trava (`:256-266`, `:528-532`).

**Diferenças nossas**, todas porque o original perdia itens:

- O original juntava pilhas olhando só o item e o desgaste, e a que entrava perdia o nome e os encantamentos. Aqui só se juntam pilhas iguais em tudo.
- Uma saída cheia ia para o baú sem o subtipo (`:612`), e 64 nikolites da trava chegavam como 64 rubis, o subtipo 0 do mesmo item do RedPower (`RedPowerBase.java:78-84`). Aqui chegam como nikolite.
- Dois baldes de óleo podem formar uma pilha de 2 na grade, porque ali a junção só para em 64. O original trocava a pilha inteira por um balde vazio. Aqui sai um balde de óleo da pilha, os outros ficam, e o vazio é jogado para fora como a trava que não serve.

**O que se salva** (`:216-254`): os espaços, o estoque (`sunTime`), o que chegou e ainda não foi somado (`accumulate`), a última luz lida (`sunStatus`) e o fator de tempo (`timeFactor`). Os dois últimos são recalculados em cada tick antes de serem usados.

**Quem confere:** `tools/oracle/run.sh ee2-collector` põe a regra ao lado do original em redes sorteadas de coletores, baús e vizinhos que recebem, e compara estoque, espaços, pontos das estrelas e cada entrega. As duas últimas diferenças são montadas de propósito e conferidas dos dois lados.

## Relé

`RelayRule` e `RelayLevel`. Os três níveis têm o mesmo código e diferem nestes números e num detalhe da automação (`TileRelay.java`, `TileRelay2.java`, `TileRelay3.java`, mesmas linhas):

| | Mk1 | Mk2 | Mk3 | Linha |
|---|---|---|---|---|
| Espaços | 8 | 14 | 22 | `:17` |
| Bônus por pacote de um coletor | 4 | 12 | 40 | `:461` |
| Saída por tick, escalada | 64 | 192 | 640 | `:465` |
| Estoque máximo, em EMC | 100 000 | 1 000 000 | 10 000 000 | `:469` |
| Ticks entre dois itens queimados | 20 | 5 | 1 | `:504` |
| Luz do bloco | 7 | 11 | 15 | `:661` |

Os espaços: 0 é o que se queima ou se drena; o último guarda a estrela a carregar; os do meio reabastecem o 0.

**Receber** (`:362-404`). O pacote passa direto aos vizinhos que não são relés, com o bônus já somado:

- Todos são perguntados se aceitam o pacote inteiro. Se alguém aceita, o pacote é dividido pelos que aceitaram e a parte é oferecida aos seis lados, como no coletor: um pacote de 20 entre vizinhos com espaço enorme, 10 e enorme entrega 10, 10 e 10.
- Se ninguém aceita, ou se a parte fica abaixo de 1, o relé guarda o pacote quando o estoque é no máximo o limite menos o pacote. Senão recusa.
- O que chega só entra no estoque no tick seguinte do relé, e o teste do limite não o conta (`:367`). Seis coletores Mk3 em volta de um Mk1 quase cheio o deixam acima do máximo.

Um relé nunca entrega nada a outro relé (`:406-430`).

**Ordem do tick** (`:480-521`):

1. O que chegou entra no estoque.
2. Uma estrela de Klein no espaço 0 é drenada: até saída × nível da estrela pontos, cada um 80 no estoque, enquanto o estoque em EMC estiver abaixo do máximo (`:495-501`).
3. Com o contador em 0 e algo que queime, o contador volta ao intervalo e um item é queimado.
4. Se o estoque é pelo menos a saída, ela é enviada; depois, ainda dentro desse teste e só com mais de 80 no estoque, a estrela do último espaço recebe até saída × nível pontos, cada um exigindo 80 (`:509-517`).
5. O contador diminui 1.

A saída é a do nível × inverso do fator de tempo, sem a parte quebrada (`:476-478`).

**Enviar do estoque** (`:432-456`). Pergunta-se com a saída inteira e divide-se pelos que aceitaram. Na entrega, lado a lado, a rodada acaba assim que pagar a parte deixaria o estoque em 0; só se desconta o que um lado aceitou. Assim, com 64 no estoque de um Mk1, um vizinho não recebe nada, dois recebem 32 e 0, e três recebem 21 cada, sobrando 1. Vizinhos com espaço enorme, 63 e enorme recebem 32 cada: saem 96 de uma saída de 64. O que sai do estoque não leva bônus.

**Queimar** (`:559-593`). O espaço 0 vazio é reabastecido pela última pilha do meio que tenha EMC, também uma estrela de Klein. Um item queima só se o estoque em EMC mais o valor dele não passar do máximo. O valor é o da pilha como está: um item gasto vale a fração que lhe resta (`EEMaps.java:308-322`).

**Peculiaridades mantidas:**

- A Dark Matter vale 139 264, mais que o máximo do Mk1: nele ela nunca queima e fica no espaço 0, à frente do resto.
- Uma estrela no espaço 0 conta como algo que queima e reinicia o contador, mas só é drenada. Vazia, fica ali e segura as outras pilhas.
- Queimar um item com recipiente, como o balde de lava, não devolve o recipiente.

**O que se salva** (`:303-339`): os espaços, o estoque (`scaledEnergy`), o contador (`arrayCounter`) e o fator de tempo, que é recalculado em cada tick antes do uso. O que chegou desde o último tick não é salvo e se perde.

**Automação por face.** Para quem usa os lados do inventário, a face de cima alcança só o último espaço, e as outras alcançam todos menos ele (`:623-629`). Os canos do BuildCraft seguem outra regra (`:195-300`):

- *Entrada de um item comum:* completa uma pilha igual ou ocupa o primeiro espaço livre, por qualquer face. No Mk1 a busca inclui o último espaço; no Mk2 e no Mk3, não (`:208`).
- *Entrada de uma estrela:* pelas faces que não são a de cima, uma com carga vai ao espaço 0 se ele estiver livre. Por cima, uma que não está cheia vai ao último espaço livre, mas só no Mk1, porque a busca dos outros não chega a ele.
- *Saída:* só estrelas, com qualquer carga. Por cima sai a do último espaço; pelas outras faces, a do espaço 0.

**Quem confere:** `tools/oracle/run.sh ee2-relay` monta redes sorteadas de até dois relés, quatro coletores e três vizinhos, com a ordem dos ticks sorteada e igual nos dois lados, e compara tudo a cada tick, com o estoque e os pontos das estrelas separados.

## Os blocos

Os seis são blocos de pedra que qualquer picareta quebra e que se dropam; o conteúdo cai junto.

| | Coletores | Relés | Origem |
|---|---|---|---|
| Dureza | 1,5 | 5 | `BlockEEStone.java:58-87` |
| Resistência a explosão | 1,5 | 5 | `BlockEEStone.java:207-209`: responde a dureza, que a explosão da 1.2.5 usa sem a conta de 3/5 (`Explosion.java:64-66`) |

- **Frente.** Fica virada para quem coloca o bloco (`TileEE.java:177-198`). A face de baixo tem a mesma textura dos lados (`TileCollector.java:734-750`, `TileRelay2.java:641-657`).
- **Agachado.** Um jogador agachado não abre a máquina (`BlockEEStone.java:158-165`). O alcance para usá-la é de 8 blocos (`TileCollector.java:713`, `TileRelay.java:620`).
- **Receitas.** Coletores em `EEMaps.java:1185-1188`, relés em `EEMaps.java:1231-1233`.

## A luz do coletor no mundo

O coletor lê a luz bruta do bloco de cima e soma 1 (`TileCollector.java:380`). Ela é a maior entre a luz do céu, já escurecida pela hora e pelo tempo, e a luz de blocos.

- **Luz própria.** O bloco emite 7, 11 ou 15 e clareia o ar de cima com 6, 10 ou 14. Por isso, à noite ou fechado numa caverna com ar por cima, ele produz 7, 33 ou 150 por tick. Ao meio-dia sob o céu são 16, 48 e 160.
- **Bloco inteiro em cima.** Dentro dele a luz é 0, e a produção é a mínima: 1, 3 ou 10.
- **Laje, escada ou terra arada em cima.** Vale a maior luz entre cinco vizinhos daquela posição: cima, +x, −x, +z e −z (`World.java:561-582`). A 1.2.5 fazia isso com a laje e as escadas que tinha; aqui vale para todas as de hoje, menos a laje dupla, que é um bloco inteiro.
- **Nether.** Luz máxima, seja o que for que esteja em cima.
- **End.** O End da 1.2.5 não tinha céu (`TheEndDimension.java:17`), e o chunk contava a luz do céu como 0 (`WorldChunk.java:506`). O de hoje tem luz de céu 15. Para dar o mesmo que o original, ali só conta a luz de blocos: 7, 33 ou 150.

## Canos e funis

O bloco do original responde aos canos do BuildCraft por `addItem` e `extractItem`, e só por eles. Aqui essa regra vale para `ItemStorage.SIDED` e para os funis. Sem face, vale a regra de uma face que não é a de cima.

**Coletor** (`TileCollector.java:112-209`), igual em todas as faces:

- *Entrada:* combustível em pilha igual ou no primeiro espaço livre, do 0 até o último da grade; uma estrela de Klein só no espaço 0 livre; nada mais.
- *Saída:* a estrela do espaço 0; da grade e da saída, só Aeternalis Fuel e o item igual ao da trava. A trava nunca sai.

**Relé** (`TileRelay.java:195-300`): a regra está na seção do relé, com uma peculiaridade mantida. Por cima, se o último espaço tem algo que não é estrela, sai a estrela do espaço 0.

**Faixas do inventário por lado, ainda sem uso aqui.** Só os tubos do RedPower as leem (`MachineLib.java:49-56`, `TubeLib.java:143-147`):

| | Face | Espaços |
|---|---|---|
| Coletor (`TileCollector.java:716-722`) | baixo | 0 |
| | outras | 1 até a saída |
| Relé (`TileRelay.java:623-629`) | cima | o último |
| | outras | todos menos o último |

**Baú do coletor.** O combustível pronto vai para o primeiro baú encontrado em cima, baixo, +x, −x, +z, −z, e só um baú comum ou alquímico serve (`TileEE.java:70-148`). A pilha vai inteira para a primeira pilha igual em que caiba toda, senão para o primeiro espaço vazio; se não há nenhum dos dois, fica na máquina, e o baú seguinte não é tentado. De um baú duplo conta só a metade encontrada, com os seus 27 espaços. Um baú em uso ou com a tampa bloqueada recebe do mesmo jeito.

**Estoque do relé para outras máquinas.** `RelayBlockEntity.scaledEnergy()` diz o estoque e `takeScaled(quantidade)` tira dele tudo o que se pede ou nada, na mesma unidade escalada. O que chegou depois do último tick ainda não está no estoque.

## As telas

Todos os espaços das máquinas aceitam qualquer item. Posições em pixels, a partir do canto da tela.

**Coletores** (`ContainerCollector.java`, `ContainerCollector2.java`, `ContainerCollector3.java`; `GuiCollector.java`, `GuiCollector2.java`, `GuiCollector3.java`). A tela não tem título.

| | Mk1 | Mk2 | Mk3 |
|---|---|---|---|
| Tamanho | 176 × 166 | 200 × 165 | 218 × 165 |
| Espaço 0 | 124, 58 | 140, 58 | 158, 58 |
| Grade, de 18 em 18 | 2 × 4 em 20, 8, numerada por linhas | 3 × 4 em 18, 8, por colunas | 4 × 4 em 18, 8, por colunas |
| Saída | 124, 13 | 140, 13 | 158, 13 |
| Trava | 153, 36 | 169, 36 | 187, 36 |
| Inventário | 8, 84 | 20, 84 | 30, 84 |

- **Sol.** Cresce para cima com a luz, de 1 a 16. A figura tem 13 linhas, e acima delas a imagem é vazia: de 13 em diante o sol está inteiro.
- **Medidores.** Progresso até 24, estoque e estrela até 48 (`TileCollector.java:390-405`). O do estoque é o do começo do tick.
- **Números.** O estoque em EMC; os pontos da estrela só enquanto ela está no espaço 0 e a máquina trabalha.

**Relés** (`ContainerRelay.java`, `ContainerRelay2.java`, `ContainerRelay3.java`; `GuiRelay.java`, `GuiRelay2.java`, `GuiRelay3.java`)

| | Mk1 | Mk2 | Mk3 |
|---|---|---|---|
| Tamanho | 175 × 176 | 193 × 182 | 212 × 194 |
| Espaço 0 | 67, 43 | 84, 44 | 104, 58 |
| Grade, por colunas | 2 × 3 em 27, 17 | 3 × 4 em 26, 18 | 4 × 5 em 28, 18 |
| Último espaço | 127, 43 | 144, 44 | 164, 58 |
| Inventário | 8, 95 | 16, 101 | 26, 113 |

- **Medidores** (`TileRelay.java:484-489`, `531-557`), todos do começo do tick: chama 12 ou 0, seta 24 com uma estrela no último espaço e 0 sem ela, as duas estrelas até 30 e o estoque até 102.

**Shift-clique** (`ContainerCollector.java:146-206`, `ContainerRelay.java:161-229`):

- *Coletor:* da máquina para o jogador, do fim para o começo. Combustível vai para a grade e o espaço 0, menos o último espaço da grade. Outro item vai do inventário para a barra, e da barra não sai.
- *Relé:* um item com EMC vai para qualquer espaço menos o último. Os outros vão do inventário para a barra e da barra para o inventário.

**Peculiaridades mantidas:**

- O medidor da estrela no coletor só é refeito com uma estrela no espaço 0: ele fica desenhado depois que ela sai.
- A conta desse medidor é de 32 bits. Acima de 44 739 242 pontos, numa estrela Omega, ela estoura e o medidor some.
- A chama do relé fica apagada para um item gasto e para uma estrela com carga, embora os dois sejam consumidos: o original procura o valor também pelo desgaste.
- Nenhum shift-clique alcança o último espaço da barra. Do último espaço de um relé Mk2, os dois anteriores também não.
