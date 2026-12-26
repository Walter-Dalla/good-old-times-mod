# RedPower 2: computador

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `K/` = `RedPowerControl-2.0pr5b2/eloraam/control/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`, `W/` = `WR-CBE_RedPower-Client_1.2.2/codechicken/wirelessredstone/redpower/`.

Um computador do RedPower 2 é um processador de 8 bits (com modo de 16) e o que se liga a ele por um cabo de fita. Ele não usa eletricidade azul. As regras são Java puro em `com.goodoldtimes.redpower.control`.

## Partes

| Parte | Para que serve |
|---|---|
| Processador | roda o programa; tem 8 KiB de memória e a tela com partida, parada e reinício |
| Gabinete | placa atrás do processador, até sete em fila; vazio não faz nada |
| Módulo de memória | entra num gabinete e soma 8 KiB |
| Monitor | mostra 80 × 50 caracteres e recebe as teclas |
| Unidade de disco | lê e grava o disquete que está dentro dela |
| Disquete | guarda dados; o de sistema traz o programa e só se lê |
| Expansor de E/S | liga o barramento a um cabo agrupado: 16 entradas e 16 saídas |
| Cabo de fita | leva o barramento; só liga com as partes do computador e com outro cabo de fita |

O transmissor e o receptor sem fio também atendem no barramento.

## Barramento

O processador não sabe onde está cada parte. Ele pede um **endereço**, de 0 a 255, e fala com quem responder. Cada parte tem até 256 registradores, de 0 a 255, e recebe um byte por escrita.

### A busca

É uma busca em largura (`RedbusSearch`; `C/RedbusLib.java:6-43`, `C/WirePathfinder.java:49-76`):

1. Olha primeiro os seis vizinhos do processador, na ordem baixo, cima, norte, sul, oeste, leste. Uma parte encostada nele não precisa de cabo.
2. Em cada posição, pergunta se há uma parte com o endereço pedido. A primeira que tiver vence, e a busca acaba.
3. Se não, e ali há um fio, segue por onde o fio está ligado: primeiro os vizinhos retos, na mesma ordem das faces, depois os que ele alcança dobrando um canto externo. Uma parte com outro endereço não deixa a busca passar.

O que resulta disso:

- **Qualquer fio serve de caminho.** A busca não pergunta o tipo. Uma liga vermelha encostada no processador leva até outra parte, se estiver ligada a ela.
- **O processador pode achar a si mesmo.** A posição de partida não é excluída: basta um fio ligado nele para que ele responda ao próprio endereço. Sem fio nenhum, não.
- **Duas partes com o mesmo endereço:** vale a que está a menos passos; com passos iguais, a ordem acima decide.
- **Não há limite de distância.** O custo cresce com o cabo: uma linha de 200 cabos com a parte no fim são 207 posições.

O processador guarda a parte achada até o próximo tique. Sem resposta, a leitura dá 0 e ele para até o próximo tique (`K/TileCPU.java:197-261`).

### Quem atende

| Endereço de fábrica | Parte | Registradores | Fonte |
|---|---|---|---|
| 0 | processador | 0 a 255: uma janela de 256 bytes da memória dele, para ler e gravar, só enquanto o programa a mantém aberta; fechada, lê 0 e ignora a escrita | `K/TileCPU.java:120-136` |
| 1 | monitor | 0 a 13 e a linha escolhida em 16 a 95; veja "Monitor" | `K/TileDisplay.java:36-144` |
| 2 | unidade de disco | 0 a 127 o setor, 128 e 129 o número dele, 130 o comando; veja "Disco" | `K/TileDiskDrive.java:38-86` |
| 3 | expansor de E/S | leitura: 0 e 1 as entradas, 2 e 3 as saídas pedidas; escrita: 0 ou 2 e 1 ou 3 mudam as saídas pedidas | `K/TileIOExpander.java:28-65` |
| 10 | transmissor e receptor sem fio | leitura: 0 e 1 a frequência; escrita: 2 guarda o byte baixo, 3 junta o alto e troca a frequência | `W/TileRPWireless.java:22,167-205` |

Todo par de registradores vem com o byte baixo primeiro. Registrador que não existe lê 0 e ignora a escrita.

- **Expansor:** a saída pedida chega ao cabo 2 tiques depois. A entrada é lida quando um vizinho muda.
- **Sem fio:** a frequência só muda se estiver entre 0 e 5000 e se o dono da peça puder transmitir nela. Senão fica a antiga.

O endereço do monitor, da unidade de disco, do expansor e das peças sem fio se troca agachado com a chave de fenda. O do processador se troca na tela dele, e nele a chave de fenda não faz nada.

A tela do endereço (`BusIdMenu`, `BusIdScreen`; `K/GuiBusId.java`, `K/ContainerBusId.java`) é a mesma para todas as partes: oito chaves, uma por bit, com o de menor valor à esquerda, e o número embaixo. Um clique vira a chave e vale na hora. A chave de fenda não se gasta com isso. O servidor só aceita a mudança de quem está com a tela aberta, ao alcance da parte e ainda pode usar a chave nela, enquanto ela existe, e corta o endereço em um byte; o original não conferia nada disso.

**A leitura não é cortada em um byte.** Um caractere de 128 a 255 lido da tela do monitor chega ao processador como número negativo, de -128 a -1. O original faz assim, e o resultado de um programa depende disso (`K/TileDisplay.java:51-54`).

## Monitor

A tela tem 80 colunas e 50 linhas, 4000 bytes, e começa cheia de espaços (`DisplayRule`; `K/TileDisplay.java`). Só uma linha é vista pelo barramento de cada vez.

| Registrador | O que é |
|---|---|
| 0 | a linha vista em 16 a 95; acima de 49 vira 49 |
| 1 e 2 | coluna e linha do cursor, sem limite: fora da tela ele não aparece |
| 3 | cursor: 0 escondido, 1 fixo, 2 piscando (o de fábrica) |
| 4 | de onde o programa lê a próxima tecla, 0 a 15 |
| 5 | onde entra a próxima tecla, 0 a 15 |
| 6 | a tecla na posição do registrador 4 |
| 7 | operação de bloco; volta a 0 quando termina |
| 8 e 9 | coluna e linha de origem; em 8 vai também o caractere que preenche |
| 10 e 11 | coluna e linha de destino |
| 12 e 13 | largura e altura |
| 16 a 95 | os 80 caracteres da linha escolhida |

**Teclas.** São 16 lugares em roda, e cabem 15 teclas: a que chega com a roda cheia se perde. Ler o registrador 6 não anda: o programa é que avança o 4.

**Operações de bloco.** Uma por tique:

| Registrador 7 | Efeito |
|---|---|
| 1 | preenche o retângulo com um caractere |
| 2 | inverte: soma ou tira 128 de cada caractere |
| 3 | copia da origem para o destino |

O retângulo é cortado na borda direita e na de baixo. Se o destino, ou a origem na cópia, começa além da borda, nada muda e a operação termina. A cópia anda da esquerda para a direita e de cima para baixo: quando o destino está logo depois da origem, ela relê o que acabou de escrever e repete o começo.

Outro número com medidas válidas **nunca termina**: o registrador 7 fica como está até o programa escrever nele.

**O bloco.** O vidro fica virado para quem coloca (`K/TileDisplay.java:158-160`); de resto é o mesmo bloco do processador: a mesma dureza, a mesma picareta, sem conduzir sinal (`DisplayBlock`). O vidro é um desenho fixo: o texto só aparece na tela aberta.

**A tela.** Abre com um clique, com qualquer coisa na mão; agachado, não (`K/TileDisplay.java:162-187`). Mostra a tela inteira de uma vez, em verde, com a fonte do original, e não tem inventário (`DisplayScreen`; `K/GuiDisplay.java:46-77`). O cursor inverte o caractere onde está; piscando, fica 4 tiques invertido e 4 normal. O servidor manda a tela inteira ao abrir e, a cada tique, só o cursor e as linhas que mudaram, a quem está com ela aberta (`DisplayMenu`, `DisplayPayloads`; o original mandava um pacote por caractere mudado, `K/ContainerDisplay.java:31-59`).

**O teclado.** Escape fecha a tela e nunca é enviado (`K/GuiDisplay.java:34-44`). Toda outra tecla vai para o computador, a do inventário também:

| Tecla | Byte |
|---|---|
| uma que escreve um caractere | o byte baixo do código dele |
| Enter, dos dois teclados | 13 |
| Backspace | 8; com Ctrl, 127 |
| Tab | 9 |
| Ctrl e uma letra | 1 a 26, a posição da letra no alfabeto |
| Ctrl e `[`, `\` ou `]` | 27, 28 ou 29 |
| setas, Delete, F1 e outras sem caractere | nada |

A tecla que tem byte próprio não manda também o caractere dela, e segurar uma tecla não a repete (`MonitorKeys`): o original ligava a repetição do teclado no bate-papo e nas placas, e não aqui. O servidor só aceita a tecla de quem está com a tela daquele monitor aberta e ao alcance dele.

## Disco

Um disquete tem 2049 setores de 128 bytes, de 0 a 2048 (`DiskRule`; `K/TileDiskDrive.java`). O programa põe o número do setor em 128 e 129, escreve o comando em 130 e espera. A unidade cumpre no tique dela e deixa o resultado em 130: 0 deu certo, 255 deu errado.

| Comando | Efeito | Resultado |
|---|---|---|
| 1 | põe o nome do disquete nos 128 bytes, com zeros no fim | sempre 0 |
| 2 | grava o nome: os bytes até o primeiro zero, 64 no máximo | 255 no de sistema |
| 3 | põe o número de série nos 128 bytes, com zeros no fim | sempre 0 |
| 4 | lê o setor | 255 acima de 2048, ou se o setor não está inteiro no disquete |
| 5 | grava o setor | 255 acima de 2048, ou no de sistema |

Sem disquete, ou com outro número, o resultado é 255. O 255 escrito pelo programa também é um comando errado.

- **Setor nunca gravado.** O arquivo só cresce até onde foi gravado. Ler além do fim dá erro, e é assim que um programa sabe que o disquete acabou. Os 128 bytes ficam como estavam; se só um pedaço do setor existe, esse pedaço entra.
- **Luz.** Acende no tique do comando e fica até o quarto tique seguinte. Sem disquete não acende. Acesa, a unidade não solta o disquete.
- **Letras fora do ASCII** no nome viram "?".

### Arquivos

O conteúdo não fica no item: fica em `<mundo>/redpower/disk_<série>.img`, e o item guarda a série e o nome. A série são 16 algarismos de `0-9a-f`, sorteados na primeira vez que o disquete é lido, gravado ou tem a série pedida. Dois itens com a mesma série são o mesmo disquete.

A série vem de um item, que um jogador no criativo pode forjar. Por isso só `DiskRule.fileName` faz o nome do arquivo, e só para 16 desses algarismos. Qualquer outro texto não vira caminho.

### O disquete de sistema

Não tem arquivo: o conteúdo vem do mod e é igual em todos. Recusa gravar setor e nome (comandos 5 e 2). O nome é "System Disk" e a série, `0000000000000001`.

## Processador

- **Orçamento:** ganha 1000 instruções por tique e acumula até 100 000. Cada instrução custa 1, seja qual for. O tique dele acaba quando o orçamento acaba, quando o programa manda esperar (0xCB), quando ninguém responde no barramento ou quando ele troca o endereço da parte com que fala tendo uma já achada no tique (`K/TileCPU.java:197-215, 869-878`).
- **Memória:** 64 KiB de endereços. Os primeiros 8 KiB são dele; cada um dos sete gabinetes atrás dele dá os 8 KiB seguintes. Sem módulo, lê 255 e a escrita se perde.
- **Mapa de memória:** a instrução 0xEF, com um byte que diz o que fazer, escolhe o endereço da parte com que se fala, em que lugar da memória aparecem os 256 registradores dela, e a janela que o próprio processador oferece aos outros. Também abre e fecha as duas janelas, e guarda os endereços de partida e de interrupção (`K/TileCPU.java:869-936`).
- **Partida a frio** (o botão de reinício, e a colocação do bloco): carrega o programa de partida em 0x0400, põe nos bytes 0 e 1 da memória os endereços do disco e do monitor escolhidos na tela (2 e 1 de fábrica), e deixa o processador parado. O resto da memória não é limpo (`K/TileCPU.java:64-101`).
- **Botão de partida:** parado, continua de onde estava. Rodando, recomeça no endereço de partida, que é 0x2000 até o programa trocar (`K/TileCPU.java:103-111`).

### O bloco

- **Direção:** a frente, com a grade de ventilação, fica virada para quem coloca; os gabinetes saem pelas costas (`K/TileCPU.java:150-152, 179-195`).
- **Quebra:** dureza 1 e resistência a explosão 2, na escala de hoje; só cai com picareta. O construtor do original pede dureza 2, mas o registro troca por 1 logo depois (`K/BlockPeripheral.java`, `RedPowerControl.java:39-42`).
- **Não conduz sinal** nem sufoca, embora seja um cubo cheio; segura fio em qualquer face.
- **Colocar** faz a partida a frio: o processador nasce parado.
- **Programa de partida e disquete de sistema** são recursos de dados, `redpower/boot.bin` e `redpower/system_disk.img`, que um pacote de dados pode trocar (`ControlImages`). Sem o arquivo, a memória do programa fica como está e nada trava.
- **A instrução de parada (0xDB)** desliga o processador e, se houver ar em cima dele, acende fogo ali, com o som do isqueiro (`K/TileCPU.java:1719-1725`).

### A tela do processador

Abre com um clique; agachado, não (`K/TileCPU.java:154-165`). Não tem inventário (`CpuMenu`, `CpuScreen`; `K/GuiCPU.java`, `K/ContainerCPU.java`).

- **Três endereços,** cada um em oito chaves, uma por bit, com o bit de menor valor à esquerda, e o número escrito em cima: o da unidade de disco, o do monitor e o do próprio processador. Um clique vira a chave.
- **Os dois primeiros** só valem na próxima partida a frio, quando vão para os bytes 0 e 1 da memória. O do processador vale na hora.
- **Partir, Parar e Reiniciar.** Partir liga, ou recomeça no endereço de partida se já estiver ligado. Parar deixa tudo como está, e Partir continua dali. Reiniciar é a partida a frio: deixa o processador parado, e é preciso Partir depois.
- **A luz** fica ao lado de Partir quando ele roda e ao lado de Parar quando não.

O servidor só aceita uma mudança de quem está com a tela daquele processador aberta e ao alcance dele, e corta o endereço em um byte.

## Gabinete e módulo de memória

O gabinete (no jogo, "Painel Traseiro") é uma placa de 2/16 de altura. Com um módulo dentro, o bloco fica cheio. É um bloco só, `backplane`, com o estado `module`; `ram_module` é um item (`BackplaneBlock`).

- **Onde se coloca:** sobre um bloco cheio ou sobre um bloco de microblocos com uma capa inteira no lado de cima (vazada ou de vidro não serve), logo atrás do processador ou atrás do último gabinete da fila, até sete. As posições em volta são tentadas com as costas para leste, sul, oeste e norte, nessa ordem, e o gabinete fica com a direção da fila (`K/ItemBackplane.java:59-91`).
- **O módulo** só entra num gabinete vazio já colocado, clicando nele, agachado ou não (`K/ItemBackplane.java:26-53`). Um módulo novo vem zerado.
- **O que o segura:** embaixo, o mesmo apoio que a colocação pede; na frente, um gabinete ou o processador, virado para onde for. Sem um dos dois, cai com o módulo, e a fila atrás dele cai junto (`K/TileBackplane.java:36-50`). Um vizinho em área não carregada conta como presente. No original, depois de colocado, o teste olha a capa de baixo do bloco de microblocos em vez da de cima (`K/TileBackplane.java:37`), e o gabinete cai na primeira mudança ao lado; é um engano, e aqui vale a de cima.
- **Quebra:** dez tiques com qualquer ferramenta ou com a mão. Com módulo, sai só o módulo, em qualquer altura que se bata, e o gabinete fica (`K/TileRAM.java:39-51`). O conteúdo do módulo se perde.
- **Explosão** derruba os dois, sempre inteiros.
- **Leitura da fila:** uma vez por tique, antes de o programa rodar, da frente para trás, até a primeira posição sem gabinete (`K/TileCPU.java:179-195, 207`). A direção dos gabinetes não importa aqui. O gabinete vazio conta como posição: lê 255, ignora a escrita, e a fila segue depois dele.

## Expansor de E/S

Meio bloco de altura (`ExpanderBlock`, `ExpanderBlockEntity`; `K/TileIOExpander.java`). As luzes ficam viradas para quem coloca, e o cabo agrupado entra pelo lado oposto (`:72-74, 88-90`). Os outros três lados ligam com o cabo de fita. Só liga com cabos no chão: não na parede nem no teto (`:68-70`).

- **Canais:** o branco é o bit 0 do byte baixo, o preto é o bit 7 do alto.
- **Saídas:** o programa pede, e 2 tiques depois o cabo acende. Um segundo pedido nesse meio tempo não adia o primeiro, e os dois acendem juntos. Ler 2 e 3 dá o que foi pedido, aceso ou não.
- **Luzes:** dezesseis, em quatro quadrados de duas por duas, do branco ao preto, da esquerda para a direita de quem olha para elas. Mostram as saídas **acesas**, não as pedidas que ainda esperam os 2 tiques, nem as entradas (`K/RenderIOExpander.java:33-37` lê `WBuf`). O servidor só as manda ao cliente quando mudam. No item estão apagadas.
- **Modelo:** convertido do `modem.obj` por `tools/extract/redpower-modem.py`: dois modelos de bloco, que diferem no fundo e no lado do cabo conforme a direção, e a tabela das luzes (`ExpanderLamps`), que `ExpanderModel` desenha.
- **Entradas:** o que está no cabo, venha de onde vier: a saída que o próprio expansor acende também aparece nelas. São lidas a cada aviso de um vizinho e, na troca das saídas, antes de o cabo saber dela e de novo quando ele responde (`:114-141`).
- **Chunk do cabo não carregado:** vale a última leitura.
- **Quebra:** dez tiques com qualquer ferramenta ou com a mão, e sempre cai inteiro, na explosão também. Nada se apoia nele.

## Defeitos mantidos

O processador do original tem erros em relação ao chip que imita, e eles ficam (decisão do dono); a lista é a dos testes de `CpuCoreTest`.

## O que cada parte guarda

| Parte | No original | Aqui |
|---|---|---|
| Processador | `ram` (os 8 KiB), `rot` (direção), `por` e `brk` (endereços de partida e de interrupção), `ra`, `rx`, `ry`, `rd`, `rr`, `ri`, `rsp`, `rpc` (registradores, 16 bits cada; o B vai no byte alto de `ra` quando A tem 8 bits), `fl` (sinalizadores), `efl` (emulação e as duas janelas abertas), `mmrb`, `mmra`, `mmrbw` (mapa de memória), `cyc` (orçamento), `b0`, `b1` (bytes 0 e 1 da tela), `rbaddr` (endereço) | `memory`, `start_address`, `break_address`, `a`, `b`, `x`, `y`, `d`, `rp`, `i`, `sp`, `pc` (inteiros sem corte), `flags`, `emulation`, `short_a`, `short_x`, `broke`, `bus_enabled`, `bus_base`, `device_address`, `window_enabled`, `window_base`, `debt`, `disk_address`, `console_address`, `address`; a direção é o estado `facing` do bloco |
| Gabinete e módulo | `rot` (direção); o módulo, também `ram` (os seus 8 KiB) | `memory`, só com módulo; a direção e o módulo são os estados `facing` e `module` do bloco |
| Monitor | `rot` (direção), `fb` (a tela, 4000 bytes), `row`, `cx`, `cy`, `cm` (registradores 0 a 3), `kbs`, `kbp` (4 e 5), `kbb` (as 16 teclas), `blmd` (7), `blxs`, `blys`, `blxd`, `blyd`, `blw`, `blh` (8 a 13), `rbaddr` (endereço) | `screen`, `registers` (os 14, na ordem dos números), `keys`, `address`; a direção é o estado `facing` do bloco |
| Unidade de disco | `rot` (direção), `fl` (com disquete, luz acesa), `actime` (tiques de luz), `dbuf` (os 128 bytes), `sect` (setor), `cmd` (comando ou resultado), `rbaddr` (endereço), `Items` (o disquete, com `serno` e `label` nas marcas dele) | `disk` (o disquete, com os componentes `disk_serial` e `disk_label`), `buffer`, `sector`, `command`, `lit`, `address`; a direção, com disquete e luz acesa são os estados `facing`, `disk` e `active` do bloco |
| Expansor | `rot` (direção), `rb` (entradas), `wb` (saídas acesas), `wbn` (saídas pedidas), `rbaddr` (endereço), `sched` (a hora do próximo tique) | `inputs`, `outputs`, `asked`, `address`; a direção é o estado `facing` do bloco; a espera de 2 tiques fica nos tiques de bloco que o jogo salva com o chunk |
| Peça sem fio | `Freq` (frequência), `Owner` (dono) e as chaves da peça de face; o endereço e o byte baixo à espera não são guardados | `frequency`, `powered`, `face` e `rotation`, no `core` do bloco; o endereço e o byte à espera também não (V7). Não há dono (V6) |

Três diferenças ao recarregar o mundo, que o original causava por guardar menos do que tinha (critério de 2026-12-15: o que está salvo volta como estava e o trabalho segue):

- **Unidade de disco:** depois de um erro, ela tomava o 255 guardado por um comando novo e acendia a luz por um instante. Aqui o erro continua sendo um erro já dado.
- **Monitor:** um número de operação de 128 a 255 voltava negativo no registrador 7. Aqui volta igual.
- **Processador:** cada registrador era cortado em 16 bits, o sinalizador de parada (BRK) não era guardado, e em emulação A e X/Y voltavam com 16 bits em vez de 8. Aqui cada um volta inteiro, com a sua largura. A parte achada no barramento e as duas pausas do tique não são guardadas, nem lá nem aqui: duram um tique.

## Custo

Medido em 2026-12-26, numa máquina ocupada com outros trabalhos, com `scripts/gw runGameTest -Pgametest=RedPowerComputerGameTests -q` (a linha "computer cost" do registro, do teste `catchUpCostIsMeasured`).

| O quê | Primeira vez | Melhor de 20 |
|---|---|---|
| um tique de 100 000 instruções, o máximo que se acumula: sete módulos, e a parte no fim de 30 cabos; o programa lê a parte e o último módulo sem parar | 11,8 ms | 1,2 ms |
| uma busca no barramento pelos mesmos 30 cabos | 0,11 ms | 0,08 ms |

A primeira vez é o código ainda frio. Um processador em dia roda 1000 instruções por tique. A busca acontece no máximo uma vez por tique, porque a parte achada fica até o tique seguinte e não achar encerra o tique. O teste só falha acima de 500 ms.

## Verificações

| Passo | Pergunta | Resposta |
|---|---|---|
| V5 | O que o monitor recebe com Ctrl e uma letra? | O código de controle, de 1 (Ctrl+A) a 26 (Ctrl+Z): Ctrl+C é 3. A tela não trata Ctrl; ela passa adiante o caractere que o teclado do jogo lhe dá, se não for 0 (`K/GuiDisplay.java:37-42`), e no Windows esse caractere já vem como código de controle. Aqui quem faz a conta é `MonitorKeys`, porque o jogo de hoje não dá caractere com Ctrl. Um jogo de hoje guarda uma combinação para si: com o narrador disponível e o atalho dele ligado, Ctrl+B também o liga ou desliga |
| V6 | Quem decide, no nosso éter, se o dono pode transmitir numa frequência? | Ninguém: em um jogador o original responde que toda frequência é livre antes de olhar o dono (`WC/RedstoneEther.java:548-549`), e aqui não existem frequências privadas (`wireless-redstone.md`). Sobra o limite: `FrequencyRule.isSettable` aceita de 0 a 5000. Fora disso a peça fica com a frequência que tem. |
| V7 | O endereço da peça sem fio é guardado, e pode ser trocado? | Pode ser trocado, agachado com a chave de fenda (`W/TileRPWireless.java:120-135`), mas não é guardado: `rbaddr` não está nos dois métodos de salvar (`:42-58`). Aqui é igual: ao recarregar, a peça volta ao endereço 10. |
