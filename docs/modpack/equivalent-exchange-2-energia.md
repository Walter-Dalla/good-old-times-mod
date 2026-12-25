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
- *Lugar do produto* (`:541-641`): serve a saída vazia, ou com o mesmo item e menos de 64. Com outro item, a saída é passada para a grade. Cheia, primeiro as pilhas de 64 de Mobius Fuel ou do item da trava vão para o baú, e depois a saída vai para a grade.

**Com trabalho** o coletor não envia nada e aceita qualquer pacote, sem limite (`:322-332`, `:415-434`). A produção entra no estoque, e então:

- uma estrela recebe até produção × nível da estrela pontos no tick, 80 do estoque por ponto (`:423-429`);
- um combustível vira o próximo enquanto o estoque pagar a diferença de EMC, também várias vezes no mesmo tick (`:430-434`, `:643-704`).

**Sem trabalho** (`:343-365`) o coletor pergunta a cada vizinho se aceita a produção inteira mais o bônus dele.

- Ninguém aceita: a produção entra no estoque se couber inteira no limite; senão se perde.
- Alguém aceita: a produção é dividida por quantos aceitaram, sem a parte quebrada, e cada um dos **seis** lados recebe a parte mais o seu bônus se a aceitar. Quem recusou a produção inteira pode aceitar a parte, e então sai mais do que se produziu: 16 entre vizinhos com espaço enorme, 10 e enorme dá 8, 8 e 8. O resto da divisão se perde, e tudo se perde quando a parte é menor que 1.
- O estoque nunca é enviado. Só o trabalho o gasta.

**Cadeia de combustíveis sem trava** (`:485-539`): carvão vegetal, redstone, carvão mineral, pólvora, pó de pedra luminosa, Alchemical Coal, pó de blaze, pedra luminosa, Mobius Fuel, Aeternalis Fuel. A vara de blaze é combustível, mas não tem próximo. Com um combustível na trava, tudo o que vale menos que ele vira diretamente o item da trava. Uma trava que não é combustível é jogada para fora na primeira vez em que o próximo é procurado.

**Baú** (`TileEE.java:70-148`). O Aeternalis Fuel e o item da trava, prontos, vão um a um para o primeiro baú (comum ou alquímico) na ordem cima, baixo, +x, −x, +z, −z, que não é a dos pacotes. Só esse baú é tentado; se ele não tem lugar para a pilha inteira, o produto fica na saída.

**Peculiaridades mantidas:**

- *O produto entope a entrada.* Trava em carvão e 2 redstones: acabada a redstone, os 2 carvões voltam da saída para o espaço 0 e ficam, e a redstone posta depois nunca é trabalhada. A vara de blaze sem trava entope do mesmo jeito. Nada se perde.
- *Trabalho pago sem produto.* Se a saída enche no meio de um tick e não há para onde passá-la, cada passo seguinte daquele tick é cobrado sem gastar o combustível nem dar produto (`:430-434`, `:643-644`).
- *Estrelas empilhadas.* Ao passar a saída para a grade, duas estrelas iguais e com a mesma marca de carga formam uma pilha de 2, embora não empilhem (`:566-590`). A pilha fica com os pontos da que já estava na grade.
- *Progresso de uma estrela com trava.* O indicador, que sem trava fica cheio (24), pode mostrar menos: uma estrela com carga vale 0 na comparação com a trava (`:256-266`, `:528-532`).

**Diferença nossa.** O original juntava pilhas olhando só o item e o desgaste, e a que entrava perdia o nome e os encantamentos. Aqui só se juntam pilhas iguais em tudo.

**O que se salva** (`:216-254`): os espaços, o estoque (`sunTime`), o que chegou e ainda não foi somado (`accumulate`), a última luz lida (`sunStatus`) e o fator de tempo (`timeFactor`). Os dois últimos são recalculados em cada tick antes de serem usados.

**Quem confere:** `tools/oracle/run.sh ee2-collector` põe a regra ao lado do original em redes sorteadas de coletores, baús e vizinhos que recebem, e compara estoque, espaços, pontos das estrelas e cada entrega.
