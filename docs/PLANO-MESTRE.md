# Plano mestre

Roteiro de todo o projeto até os 12 mods restantes estarem recriados por inteiro. Serve para vários orquestradores, em vários dias: quem pega o projeto lê este arquivo primeiro, escolhe a próxima execução e, ao terminar, atualiza este arquivo no mesmo PR.

O objetivo, as regras e a lista de mods estão em `docs/OBJETIVO.md`; este arquivo diz **em que ordem** e **o que já foi feito**.

## Como usar

1. **Escolher a execução:** uma linha com situação `a fazer` cuja coluna "Depois de" só tenha execuções `feita` (integradas no `master`). Entre as liberadas, quem escolhe é o dono.
2. **Pendência:** cada execução tem a sua pendência em `pending/` (local à máquina do dono, fora do git). Se o arquivo não existir no seu checkout, recrie-o com `/wh:pending` a partir da linha da tabela e da seção "O que cada execução cobre".
3. **Planejar e executar:** `/wh:plan <ids>` (só o plano) ou `/wh:implementation <ids>` (plano e código). O plano detalhado de uma execução só é escrito quando as execuções de que ela depende já estão no `master`: antes disso ele citaria código que não existe.
4. **Fechar:** no PR da execução, marcar a linha como `feita` (com o número do PR), acrescentar uma linha ao Histórico, atualizar a coluna "Situação" de `docs/OBJETIVO.md` ("parte k de n feita" até a última) e registrar a conferência visual do dono como pendência, como a P-015 faz para o Iron Chests.
5. **Mudou o roteiro** (execução dividida, unida, nova dependência descoberta): edite a tabela no mesmo PR e diga o porquê no Histórico.

Os tamanhos são estimativas (`~`). A primeira conta veio do número de linhas do original comparado ao Iron Chests (1.586 linhas = 3 raias, 13 itens) e é o número entre parênteses ("plano"); as cinco execuções medidas saíram 2 a 4 vezes maiores, então a coluna mostra 2,5 vezes esse número e raias de até 5 itens (`.claude/profile/implementation.md` § Enricher reading). O planejador de cada execução mede de novo.

## Execuções

Situação: `feita` (PR integrado), `em andamento` (branch `impl/<slug>` aberta), `planejada` (plano em `.impl/<slug>/`, cópia commitada em `docs/plans/<slug>/`), `a fazer`.

| # | Execução | Mod | Pendência | Depois de | Tamanho | Situação |
|---|---|---|---|---|---|---|
| 0 | `pending-001-014` | base + Iron Chests | P-001, P-010 | — | 3 raias / 13 itens | feita (PR #4) |
| 1 | `core-foundation` | fundação comum | P-016 | — | 2 raias / 6 itens | feita (PR #6) |
| 2 | `ic2-energy` | IndustrialCraft 2 (1/6) | P-002 | 1 | 4 raias / 16 itens | feita (PR #7) |
| 3 | `ic2-machines` | IndustrialCraft 2 (2/6) | P-017 | 2 | 8 raias / 41 itens | feita (PR #8, sobre o #7) |
| 4 | `addons-chests` | Advanced Machines + Compact Solars (+ cabos P-052, receitas de ferro refinado do Iron Chests) | P-003, P-004, P-052, P-010 | 3 | 7 raias / 23 itens | feita (execução `addons-chests`) |
| 30 | `storage-music` | EnderStorage + MusicBox | P-011, P-014 | 1 | 8 raias / 26 itens em 4 ondas | feita (PR, ver `docs/reports/2026-12-15-storage-music.md`) |
| 5 | `ic2-electric-items` | IndustrialCraft 2 (3/6) | P-018 | 3 | 11 raias / 51 itens | feita (PR #11) |
| 6 | `ic2-devices` | IndustrialCraft 2 (4/6) | P-019 | 5 | 29 raias / 123 itens em 5 ondas (as duas linhas juntas) | feita (execução `ic2-rest`, um PR) |
| 7+8 | `ic2-reactor-crops` | IndustrialCraft 2 (5 e 6/6) | P-020, P-021 | 3 | ver 6 | feita (execução `ic2-rest`, um PR) |
| 9 | `bc-energy` | BuildCraft (1/5) | P-005 | 1 | 4 raias / 14 itens | feita (PR #10) |
| 10 | `bc-transport` | BuildCraft (2/5) | P-022 | 9 | 8 raias / 36 itens | feita (PR #12) |
| 11 | `bc-factory` | BuildCraft (3/5) | P-023 | 10 | 12 raias / 41 itens em 5 ondas | feita (PR, ver `docs/reports/2026-12-13-bc-factory.md`) |
| 12+13 | `bc-builders-gates` | BuildCraft (4 e 5/5) | P-024, P-025 | 10 | 25 raias / 81 itens em 5 ondas | feita (PR, ver `docs/reports/2026-12-14-bc-builders-gates.md`) |
| 14+15 | `logistics` | Logistics Pipes (inteiro) | P-006, P-026 | 10 | 21 raias / 86 itens em 6 ondas | feita (PR, ver `docs/reports/2026-12-15-logistics.md`) |
| 16 | `forestry-core` | Forestry (1/5) | P-007 | 2, 9, 12+13 | 7 raias / 27 itens em 4 ondas | feita (PR, ver `docs/reports/2026-12-14-forestry-core.md`) |
| 17 | `forestry-factory` | Forestry (2/5) | P-027 | 16 | 18 raias / 70 itens em 4 ondas | feita (PR, ver `docs/reports/2026-12-15-forestry-factory.md`) |
| 18 | `forestry-cultivation` | Forestry (3/5) | P-028 | 16 | 11 raias / 36 itens em 4 ondas | feita (PR, ver `docs/reports/2026-12-17-forestry-cultivation.md`) |
| 21 | `redpower-world` | RedPower 2 (1/7) | P-008 | 1, 12+13 | 16 raias / 56 itens em 3 ondas | feita (PR do branch `impl/redpower-world`) |
| 31 | `portalgun-core` | Portal Gun (1/3) | P-013 | 1 | ~5 raias / ~25 (plano: ~10) | feita (PR #21) |
| 32 | `portalgun-devices` | Portal Gun (2/3) | P-038 | 31 | 19 raias / 79 itens em 4 ondas | feita (PR, ver `docs/reports/2026-12-18-portalgun-devices.md`) |
| 33 | `portalgun-view` | Portal Gun (3/3) | P-039 | 31 | 5 raias / 17 itens em 4 ondas, com parada do dono após o protótipo | feita (PR, ver `docs/reports/2026-12-23-portalgun-view.md`); câmera que segue o jogador: P-094 |
| 37 | `redpower-microblocks` | RedPower 2 microblocos + Wireless Redstone parte A | P-031, P-012 | 21, 44 | ~7 raias / ~34 itens | a fazer |
| 38 | `ee2-transmutation` | Equivalent Exchange 2 (transmutação) | P-009 | 44 | ~5 raias / ~23 itens | a fazer |
| 39 | `forestry-finish` | Forestry abelhas, mochilas e integrações | P-029, P-030 | 18, 44 | ~10 raias / ~39 itens | a fazer |
| 40 | `redpower-signals` | RedPower 2 fios, portas e Wireless Redstone parte B | P-032, P-033, P-037 | 37 | ~8 raias / ~33 itens | a fazer |
| 41 | `redpower-machines` | RedPower 2 tubos, máquinas e computador | P-034, P-036 | 40 | ~8 raias / ~38 itens | a fazer |
| 42 | `redpower-blutricity-frames` | RedPower 2 blutricity e molduras | P-035 | 41 | ~7 raias / ~34 itens; começa por protótipo | a fazer |
| 43 | `ee2-finish` | Equivalent Exchange 2 máquinas e itens de poder | P-040, P-041 | 38 | ~10 raias / ~41 itens | a fazer |
| 44 | `generator-and-fixes` | gerador por tabela, extratores, correções de fidelidade e sprites originais | P-092, P-093, P-058, P-081, P-082, P-088, P-091 | 18, 32 | 21 raias / 73 itens em 4 ondas | feita (PR #37, ver `docs/reports/2026-12-23-generator-and-fixes.md`) |

Total restante: 7 execuções, as de 37 a 43 (2026-12-23). Liberadas: a 37, a 38 e a 39. As demais esperam: 40 (37), 41 (40), 42 (41) e 43 (38).

Custo medido (transcripts até 2026-12-12): cada execução leva cerca de 1 h fixa (análise, QA, PR) mais ~2,4 min por item de tempo ativo, e ~6 M tokens lidos do cache e ~32 k de saída por item; 87% dos tokens são das raias. Por isso as execuções pequenas foram unidas em pares (4+30, 7+8, 12+13, 14+15) e as raias ficam com até 5 itens.

## O que cada execução cobre

1. **core-foundation:** pontos de entrada vazios para os 12 pacotes (cada execução depois só mexe na sua pasta); auxiliar de registro de blocos com um provedor único das tags `minecraft:mineable/*` e `c:`; script de texturas dividido em um módulo por mod (saída do Iron Chests idêntica byte a byte); estanho (minério, lingote, bloco, geração) e lingote de bronze; regra de ids de registro.
2. **ic2-energy:** rede de EU (regras em Java puro, ligação ao mundo pelo API Lookup), os 13 cabos (detector e divisor incluídos), BatBox, MFE, MFSU e os três transformadores.
3. **ic2-machines:** recursos, máquinas de processamento e geradores.
4. **addons-chests:** Advanced Machines e Compact Solars inteiros, cada mod em raias próprias; junto, a resistência a explosão dos cabos do IC2 (P-052) e as quatro receitas de ferro refinado do Iron Chests.
30. **storage-music:** EnderStorage e MusicBox inteiros, cada mod em raias próprias (pacotes diferentes, sem arquivo comum além dos de união). A execução 4+30 foi dividida em 2026-12-13: os dois addons do IC2 saíram antes.
5. **ic2-electric-items:** itens elétricos, ferramentas e armaduras.
6. **ic2-devices:** aparelhos de mundo, explosivos e blocos de construção.
7+8. **ic2-reactor-crops:** reator nuclear; plantações, cruzamento e bebidas.
9. **bc-energy:** base do BuildCraft (engrenagens, chave inglesa, regra de MJ em Java puro pelo API Lookup) e o módulo energy inteiro (motores de redstone, a vapor e a combustão com calor e explosão; óleo e combustível como fluidos; geração de óleo).
10. **bc-transport:** tubos de itens, líquidos, energia e estrutura.
11. **bc-factory:** pedreira, poço de mineração, bomba, tanque, refinaria, mesa automática.
12+13. **bc-builders-gates:** marcos, preenchedor, arquiteto, construtor, plantas; lasers, mesa de montagem e portões.
14+15. **logistics:** roteamento (descoberta, caminho mais curto, item roteado) em Java puro; tubos básico, provedor, de pedido (com tela), fornecedor, de fabricação e satélite; ferramentas; chassis, módulos e fornecedores especiais.
16. **forestry-core:** apatita e sua geração, turfa e pântano, cinzas, materiais e peças; motores a turfa, elétrico (EU para MJ) e a biogás; gerador de EU. A cópia da API do BuildCraft que o original traz não é recriada.
17. **forestry-factory:** máquinas de processamento e líquidos.
18. **forestry-cultivation:** fazendas automáticas (plantadores, colhedores, moinhos).
21. **redpower-world:** módulo World (prata, tungstênio, nikolita, rubi, safira, mármore, basalto e vulcão, linho, flor índigo, seringueira, ferramentas de gema, foices, athame, pincéis, latas de tinta), módulo Lighting e os aparelhos da base que não dependem de microblocos (fornalha de liga, trefila). Traz o minério de prata, que torna o baú de prata obtível.
31. **portalgun-core:** a arma, o projétil, os dois portais ligados (onde abrem, quando fecham), travessia com continuidade de movimento, superfície do portal como plano animado.
32. **portalgun-devices:** blocos e entidades associados e o portal lunar (o disparo na lua, cujo par suga blocos e criaturas).
33. **portalgun-view:** ver o outro lado através do portal. **Começa por protótipo**; se não for viável, volta ao dono com as medições e fica o plano animado da 31.
37. **redpower-microblocks:** microblocos e multipartes do RedPower 2; Wireless Redstone parte A (éter de frequências em Java puro gravado com o mundo, tela de frequência, itens e todos os addons), em pacote próprio.
38. **ee2-transmutation:** tabela de EMC em Java puro, pedra filosofal, mesa de transmutação, pós de covalência, combustíveis e matérias, baú e bolsa alquímicos.
39. **forestry-finish:** abelhas, genética e apicultura; mochilas, comida, gatilhos e integrações.
40. **redpower-signals:** fios de liga vermelha, isolados, cabos agrupados e fio azul; portas lógicas, temporizadores e contadores; Wireless Redstone parte B (transmissor, receptor, bloqueador e ligação ao barramento).
41. **redpower-machines:** tubos pneumáticos e máquinas de itens; computador e periféricos.
42. **redpower-blutricity-frames:** blutricity, máquinas elétricas, fluidos e molduras. **Começa por protótipo** (mover blocos com block entities).
43. **ee2-finish:** coletores, relés, condensador, fornalhas e pedestal; ferramentas, armaduras, anéis, amuletos e pedras.
44. **generator-and-fixes:** gerador por tabela e extratores de tabela e de sprites, correções de fidelidade, sprites originais e regras novas do harness.

## Regras entre execuções

- Só a coluna "Depois de" obriga. Duas execuções sem dependência entre si podem ser planejadas e executadas em paralelo, em sessões separadas, cada uma com sua branch e seu PR; se mexem no mesmo pacote, uma é integrada antes de a outra começar. Os arquivos que todas tocam (`docs/modpack/ids.md`, arquivos de tradução, `src/main/generated/`, este arquivo e `docs/OBJETIVO.md`) dão conflito: a segunda a integrar faz merge do `master` e roda `runDatagen` de novo. Podem andar juntas hoje: `redpower-microblocks`, `ee2-transmutation` e `forestry-finish`.
- Ids de registro são contrato: a tabela de ids e a regra de prefixo para substantivos genéricos (bomba, chave, motor, tanque…) nascem na `core-foundation`; cada execução acrescenta as suas linhas.
- Cada execução começa lendo as classes do original em `.reference/ftb-retro/decompiled-named/` e descrevendo o comportamento com palavras próprias em `docs/modpack/<mod>.md`; um número só vira teste a partir desse documento. Nada do original é copiado.
- Integração entre dois mods recriados pertence à execução que vier depois.
- Execução integrada depois da `ee2-transmutation` acrescenta o EMC dos seus próprios itens.
- Depois da última execução: revisar `docs/design/mapa-insanity.md` (conversão do mapa padrão do modpack de origem) e só então criar a pendência e a linha dela na tabela.

## Decisões do dono (2026-12-11)

- **Forma do trabalho:** um plano por mod ou grupo de mods; um mod pode ocupar várias execuções e uma execução pode ter vários mods. O objetivo é cada mod inteiro, não uma amostra.
- **Estanho:** um único minério, compatível com outros mods pelas tags comuns `c:`; geração = a passagem do IC2 somada à do RedPower (abundância do pack). A esmeralda do jogo serve como a do RedPower.
- **Portal Gun:** mecânica 1:1, e a visão através do portal se for possível (execução 33). Nomes, personagens, logotipos e visual do jogo comercial de terceiros não são reproduzidos (regra de obras de terceiros): a arma usa nomes e visual próprios.
- **MusicBox:** toca as músicas dos discos do próprio jogo, escolhidas pelo nome na tela.
- **EE2:** tabela de EMC original para o que existia na 1.2.5; itens dos mods recriados com o valor do pack, ou derivado da receita; itens posteriores à 1.2.5 sem EMC por enquanto.

Em 2026-12-12 (ic2-machines):

- **Seringueira:** uma só para o mod inteiro, a do IndustrialCraft 2 (dá resina), como o estanho; a execução redpower-world não cria árvore e usa esta.
- **Macerador:** bloco de minério e metal bruto dão 2 pós, pelas tags comuns `c:`.

Em 2026-12-12 (ic2-electric-items):

- **Uma execução, um PR**, apesar do tamanho (11 raias em 4 ondas).
- **Teclas:** três teclas próprias e configuráveis, ALT = Alt esquerdo, Boost = Ctrl esquerdo, Mode Switch = M; a tecla compartilhada com a corrida do jogo ainda conta.
- **Laser de mineração:** os sete modos, custos e alcances do original; o modo explosivo usa a explosão do jogo de força 5 até a `ic2-devices` trazer a do IC2.
- **Recarga do golpe:** a do jogo, com a velocidade vanilla de cada tipo de ferramenta e o dano do original.
- **Sons:** os arquivos de som originais desses itens são copiados para `assets/good-old-times/sounds/ic2/`, exceção à regra de obras de terceiros só para eles (o dono foi avisado); os sons que o 1.95b tinha no jar mas não tocava (furadeira, sabre, traje quântico, bateria) tocam também, em momentos lidos do nome do arquivo.
- **Documentos protegidos:** esta execução pôde editar `docs/design/energia.md`, `docs/GLOSSARIO.md` e `docs/modpack/README.md`.
- **A confirmar pelo dono:** o golpe do sabre nano ligado num jogador destrói todas as peças nano que ele veste, como no 1.95b (uma constante, `NanoSaberItem.HIT_BREAKS_NANO_PIECES`; a alternativa é só esvaziar a carga).
- **Decididas pelo planejador, que o dono pode rever:** carga no componente `good-old-times:charge`, escrita só por `Ic2Electric`; a carga passa pela bancada numa receita própria, `good-old-times:electric_shaped`; um id só para a bateria RE e para o sabre; manias do 1.2.5 mantidas como o jogador as via (jetpack a combustível gasta 13 por tick voando e 10 flutuando, nasce com 17998; ferramentas de bronze cavam e batem como as de ferro); receita do capacete quântico, mochila CF, modo de espuma da enlatadora e as quatro conquistas dos itens elétricos (fazer o peitoral quântico, passar fome com o capacete quântico sem carga, matar o dragão com o laser de mineração, matar um creeper com a motosserra) ficam para a `ic2-devices`.

Em 2026-12-12 (ic2-rest):

- **Explosões:** com a potência do pack (35 e 45), num tick só.
- **Terraformador:** alcances originais e bioma por célula de 4 x 4.
- **Teletransportador:** pesa por categoria qualquer ser vivo.
- **Plantas modernas:** oito como espécies novas, com números inventados no estilo da 1.95b (cenoura, batata, beterraba, bagas doces, bagas luminosas, bambu, flor-tocha, planta-jarro); o cacau já era espécie da 1.95b.
- **Valores de minério:** pela regra do dicionário (cobre 2, estanho 2, urânio 4, esmeralda 4, outros minérios 1).
- **Sons:** os originais das máquinas, geradores e aparelhos são copiados.
- **Escolhas da P-048:** as onze mantidas como na 1.95b (`docs/modpack/industrialcraft-2-itens.md`).
- **Tamanho da execução:** até 6 raias por onda.

Decisões tomadas pelo planejador, que o dono pode rever: regra de prefixo dos ids; minérios dropam o próprio bloco, como na 1.2.5; o inventário do EnderStorage é do mundo inteiro, como no original; a configuração do Forestry no pack (cobre, estanho e bronze dele desligados) é comportamento fixo; o CodeChickenCore não é uma parte separada.

Ainda em aberto, sem execução que precise: adaptador Team Reborn Energy e conversão entre EU, MJ e blutricity (`docs/design/energia.md`).

## Histórico

| Data | Execução | O que aconteceu |
|---|---|---|
| 2026-12-10 | `pending-001-014` | Base do mod e Iron Chests recriados (PR #4). Falta a conferência visual do dono (P-015). |
| 2026-12-11 | roteiro | Este plano mestre: 36 execuções para os 12 mods restantes; pendências P-002…P-014 recortadas e P-016…P-041 criadas. |
| 2026-12-11 | `core-foundation` | Fundação comum (PR #6): pontos de entrada dos 12 mods, `CoreBlocks.register`, `CoreData` como único escritor de tags e de geração de mundo, texturas por módulo, estanho e lingote de bronze, `docs/modpack/ids.md`. Dividida em duas raias em sequência (base, tin). Ficam liberadas as execuções 2, 9, 21, 30 e 31. Falta a conferência visual do dono (P-042). |
| 2026-12-12 | `ic2-energy` | Rede de EU do IC2 (PR #7): regras em Java puro (`com.goodoldtimes.ic2.energy`, perda somada em `double` como no original), ligação ao mundo pelo lookup `good-old-times:eu`, 13 cabos com os ids da 1.2.5 (decisão do dono), choque, detector e divisor, BatBox, MFE, MFSU com tela e seis modos de redstone, três transformadores, 4 receitas. Saiu com 4 raias / 16 itens em 3 ondas (estimativa 2 / ~10). O que depende de borracha, circuito, bateria e bloco de máquina ficou em `docs/modpack/industrialcraft-2.md` § Adiado e foi levado a P-017, P-018 e P-019. Fica liberada a execução 3. Falta a conferência visual do dono (P-043). |
| 2026-12-12 | `ic2-machines` | IC2, parte 2 de 6: seringueira (resina, torneira, borracha), minério de urânio, pós, lingotes, peças, células, latas e caixa de sucata (`Ic2Resources`, `Ic2Materials`); forno de ferro, forno elétrico, macerador, extrator, compressor, reciclador, forno de indução, enlatadora, eletrolisador e fabricador de massa, com as receitas de máquina como dados (`Ic2Machines`, `Ic2MachinesData`); os cinco geradores (`Ic2Generators`); as receitas de bancada que cruzam as áreas, as dos cabos e transformadores que a ic2-energy deixou, as de matéria UU e os valores de combustível (`Ic2CraftingData`, `Ic2Data`). 8 raias / 41 itens em 3 ondas (estimativa 3 / ~15). Deixou em `docs/modpack/industrialcraft-2.md` § Adiado: para a ic2-electric-items as receitas com bateria RE ou cristais (BatBox, MFE, MFSU, transformador HV, gerador a combustível, melhoria de armazenamento, fabricador de massa) e a bateria SU da caixa de sucata; para a ic2-devices grade de ferro, cano de mineração, bomba, magnetizador, moeda, espuma, andaime e os blocos de metal; para a ic2-crops a célula de hidratação e a bola de planta dos itens das plantações; para a ic2-reactor as células de urânio. O diamante industrial não é criado (nada o faz na 1.95b; as formas com o diamante do jogo existem). |
| 2026-12-12 | `bc-energy` | BuildCraft, parte 1 de 5 (PR #10): regra de MJ em Java puro (`com.goodoldtimes.buildcraft.energy`, o trabalho do receptor roda antes da perda de 1 MJ, como no original), lookup `good-old-times:mj`, cinco engrenagens e chave inglesa, motores de redstone, a vapor ("Steam Engine" na 3.1.5; queima qualquer combustível de fornalha, decisão do dono) e a combustão, com calor, explosão, telas e pistão animado; óleo e combustível como fluidos com baldes; geração de óleo como a original, com a poça grande limitada ao raio 16 (decisão do dono: a geração moderna só escreve um chunk em volta). Sem conversão MJ/EU (decisão do dono). 4 raias em 3 ondas, 14 itens. Conferência visual do dono: P-045; quatro escolhas de fidelidade abertas: P-046. |
| 2026-12-12 | `ic2-electric-items` | IC2, parte 3 de 6 (PR #11): regra de carga em Java puro (`ElectricRule`, `ElectricSpec`), carga no componente `good-old-times:charge` escrita só por `Ic2Electric`, receita `good-old-times:electric_shaped` que soma a carga; baterias RE e SU, cristais de energia e lapotron; furadeiras, motosserra, enxada e torneira elétricas, sabre nano, laser de mineração (sete modos, feixe como entidade), chave inglesa comum e elétrica (`Wrenchable` nos blocos do IC2), alicate, medidor de EU, scanners OD e OV; armaduras de bronze, borracha, compósito, nano, solar e estática, batpack e lappack, jetpacks a combustível e elétrico, traje quântico; três teclas próprias; espaços de carga nos blocos de armazenamento, no gerador e nas máquinas; modo de combustível da enlatadora; sons originais. Saiu com 11 raias / 51 itens em 4 ondas (estimativa: 3 / ~14). Falta a conferência visual do dono (P-047); peculiaridades da 1.95b mantidas que o dono pode reverter: P-048. |
| 2026-12-12 | `bc-transport` | BuildCraft, parte 2 de 5 (PR #12): os 17 canos do 3.1.5 (8 de itens, 5 de líquidos, 3 de energia, 1 de estrutura) e o Pipe Waterproof, com ids nas palavras do 3.1.5; regras em Java puro (`com.goodoldtimes.buildcraft.transport`), três tipos de block entity, tela de filtro do cano de diamante e três renderizadores; perda configurável e pedido de energia no núcleo de MJ (motores pedem 0). Decisões do dono: sem soquete de fios e portões (ficam para a `bc-silicon-gates`); o cano enche o bloco pelas faces de hoje, como o funil; o cano listrado não quebra ar, líquidos nem blocos inquebráveis (o 1.2.5 quebrava a bedrock). 8 raias / 36 itens em 4 ondas (estimativa 3 / ~14). Conferência visual do dono: P-049. |
| 2026-12-12 | roteiro | Revisão de custo (tempo e tokens dos transcripts das execuções 2, 3, 5, 9 e 10): quatro pares de execuções pequenas unidos (4+30, 7+8, 12+13, 14+15; 30 → 26 execuções restantes), tamanhos da tabela multiplicados por 2,5, raias de até 5 itens com tipo `mechanical`/`structural` e modelo por tipo, folha de API por execução (`.impl/<slug>/api.md`), leitura de documento grande por seção, Gradle fora do contexto e `scripts/commit-item.sh` (commit e push de um item numa chamada) nos perfis do harness. |
| 2026-12-12 | `ic2-rest` | IC2, partes 4, 5 e 6 de 6 (execuções 6 e 7+8 unidas, um PR): aparelhos de mundo, explosivos, blocos de construção, terraformador, teletransportador, moeda, reator nuclear, plantações com cruzamento e bebidas, com sons originais copiados e as onze escolhas de fidelidade da P-048 mantidas pelo dono. 29 raias / 123 itens em 5 ondas (estimativa 18 / ~90). IC2 fica inteiro; falta a conferência visual do dono. |
| 2026-12-13 | `addons-chests` | Execução 4 (a 4+30 dividida: EnderStorage e MusicBox ficam na 30). Advanced Machines 4.1 inteiro (macerador rotativo, compressor de singularidade, extrator centrífugo, pó de ferro refinado; regra de rotação em Java puro, `com.goodoldtimes.advancedmachines`), Compact Solars 2.3.2.10 inteiro (painéis LV, MV e HV, `com.goodoldtimes.compactsolars`), cabos do IC2 com resistência 6 a explosão, cubo normal sob espuma e um segundo mixin para TNT e creeper verem os 90 da espuma dura (P-052), e as quatro receitas de ferro refinado do Iron Chests (P-010 fecha). Decisões do dono: mixin sim; fenda de baixo como no 4.1; máquina quebrada solta tudo. 7 raias / 23 itens em 3 ondas. Conferência visual do dono: P-054; escolhas de fidelidade abertas: P-053; espuma de construção como cubo normal: P-055. |
| 2026-12-13 | roteiro | Plano da `portalgun-core` (execução 31): o portal lunar sai dela e vai para a `portalgun-devices` (execução 32), porque o par do portal lunar suga blocos e precisa do bloco agarrado, que é da 32 (decisão do dono). |
| 2026-12-14 | `portalgun-core` | Portal Gun, parte 1 de 3 (PR #21): arma `good-old-times:portal_gun` com componentes de canal e cor e dez receitas; projétil; dois portais ligados por cor numa `PortalNetwork` salva por dimensão (onde abrem, quando fecham); travessia de criaturas, itens e jogadores com as fórmulas do original; no cliente tiro, reset (R), zoom (tecla Z, decisão do dono), indicadores da mira, superfície animada, projétil e faíscas; os 22 sons originais. Regras em Java puro em `com.goodoldtimes.portalgun.rule`. Falta a conferência visual do dono (P-063) e a revisão das decisões sem o dono (P-064). |
| 2026-12-14 | `forestry-core` | Forestry, parte 1 de 5: minério de apatita com geração (veios entre Y 16 e 91), solo de pântano que amadurece em turfa, turfa, turfa betuminosa, cinzas, fertilizante, composto, engrenagens de bronze, cobre e estanho, máquina robusta, chave; biomassa e biocombustível com baldes; motores a turfa, a biogás e elétrico (EU para MJ) com regra comum em Java puro (`ForestryEngineRule`), telas e renderizador; gerador biológico (biocombustível para EU) com tela e renderizador; sprites originais. Energia e progresso do pistão sobrevivem ao recarregar (decisão do dono). Falta a conferência visual do dono (P-068) e a revisão das decisões sem o dono (P-067). |
| 2026-12-15 | planos | Planos das execuções 14+15 (`logistics`, 21 raias / 86 itens), 17 (`forestry-factory`, 18 / 70), 18 (`forestry-cultivation`, 13 / 56), 32 (`portalgun-devices`, 22 / 87) e 33 (`portalgun-view`, 3 / 13, parada do dono após o protótipo), com as decisões do dono em cada `ANALYSIS.md`. Todas saíram maiores que a estimativa. Receitas do Forestry que cruzam partes ficam na `forestry-storage` (20). Portal Gun: áudio do jogo original copiado inteiro, vozes e músicas incluídas (decisão do dono). |
| 2026-12-15 | `storage-music` | Execução 30: EnderStorage 1.1.1 inteiro (`com.goodoldtimes.enderstorage`: inventário de 27 casas por combinação de cores, do mundo inteiro, num só arquivo salvo; baú do Ender com três botões de tintura, tampa animada, inquebrável aberto, acesso de funis e canos; bolsa; receita de recolorir; 33 receitas; sprites originais; renderizador do baú e do item) e MusicBox inteiro (`com.goodoldtimes.musicbox`: bloco só do criativo que toca na borda de subida da redstone, tela de escolha, as três músicas originais). 8 raias / 26 itens em 4 ondas. Conferência visual do dono: P-069; escolhas de fidelidade abertas: P-070. |
| 2026-12-15 | `redpower-world` | RedPower 2, parte 1 de 7: minérios de rubi, safira, prata, tungstênio e nikolita, com a passagem de estanho do pack; mármore, basalto e vulcões; linho e flor índigo; materiais e ligas; fornalha de liga com tela, 39 receitas como dados e 5 conquistas; 16 lâmpadas; ferramentas de gema, foices, athame e Disjunção; trefila, carda, latas e pincéis; musgo e rachaduras nas pedras do jogo. Regras em Java puro (`com.goodoldtimes.redpower.world` e vizinhos). 16 raias / 56 itens em 3 ondas. O baú de prata passa a ser obtível. Ficam liberadas as execuções que só esperavam esta (22). Conferência visual do dono: P-073; fidelidade: P-074; riscos baixos: P-075. |
| 2026-12-15 | `forestry-factory` | Forestry, parte 2 de 5: fermentador, alambique, engarrafadora, tanque de chuva, carpinteira, umidificador, centrífuga (sem receita até a parte 4) e espremedor, com telas e tanques desenhados no mundo; óleo de sementes, suco de maçã, mel, hidromel e leite; latas e cápsulas; receitas de máquina como dados. Motor a biogás, motor a combustão e refinaria do BuildCraft ganham os combustíveis do Forestry. Regras em Java puro (`com.goodoldtimes.forestry.factory`). Decisão do dono: toda máquina continua de onde parou ao recarregar o mundo. 18 raias / 70 itens em 4 ondas. Conferência visual em P-076, fidelidade em P-077. |
| 2026-12-15 | `logistics` | Execuções 14+15: Logistics Pipes 0.2.5B inteiro (`com.goodoldtimes.logisticspipes`). Regras em Java puro (`routing`, `request`, `logic`): descoberta da rede, rota mais curta, escolha do destino, pedidos com fabricação em cadeia. Treze canos (básico, pedido, provedor, fabricação, satélite, três fornecedores e cinco chassis), nove módulos, monitor de rede, pedidor remoto, gatilho e ação de portão, 38 receitas, telas e sprites originais. Os canos do BuildCraft carregam o destino do item. Tudo em andamento é salvo: filas, pedidos, extras, contas a caminho e destino dos itens em viagem (decisão do dono). |
| 2026-12-16 | `technical-fixes` | Ajustes técnicos (P-055, P-059, P-062, P-065, P-066, P-071, P-075, P-080): 18 abas do criativo, uma por mod ou módulo; espuma de construção e cabo com espuma contam como cubo normal (redstone, tocha, alavanca); limite de pedidos no Logistics Pipes e número do satélite que sobrevive ao recarregar; dois gametests instáveis corrigidos; checagens novas no `build` e em `tools/` (textos copiados, tradução, união de arquivos gerados); código repetido do cliente e dos lados reunido. 21 raias / 70 itens em 7 ondas. Sprites originais (P-058) ficam para execução própria. Sobras técnicas: P-083; decisões do dono: P-084; conferência visual: P-085. |
| 2026-12-17 | `forestry-cultivation` | Forestry, parte 3 de 5: húmus e as três mudas de fazenda; sete plantadores, nove colhedores e três moinhos (silvicultor, fazedor de chuva, moinho de seiva), com telas e desenho próprio. O plano de 2026-12-14 foi refeito antes do código (de 56 para 36 itens). Decisões do dono: seringueira como no original (os dois blocos de borracha só no criativo), moinhos na velocidade real, muda de cogumelo no escuro. Regras em Java puro (`com.goodoldtimes.forestry.cultivation`). O silvicultor só tem catalisador na sobrevivência com a parte 5. Conferência visual em P-086, fidelidade em P-087. |
| 2026-12-18 | `portalgun-devices` | Portal Gun, parte 2 de 3: cubos e dutos, rádio e discos, lançador e coletor da esfera de energia, emissor, receptor e sensor do raio de calor com o cubo prisma, torretas e suas balas, pedestal da arma, placas de lançamento, indicador, campo dissolvente, criador de portais, ponto de controle, botas de queda, blocos agarrados e o portal lunar; as ligações entre eles pelos portais e o desenho próprio de cada um. O plano de 2026-12-15 foi revisto em 2026-12-17 e corrigido contra o original durante as ondas (de 87 para 79 itens). Mudou a parte 1: entidades que não são criaturas saem do portal na altura do original. Conferência visual em P-090, decisões de fidelidade em P-089. |
| 2026-12-22 | roteiro | O dono adotou o roteiro de `.impl/smart-strategies/PLAN.md` § 2: dezesseis execuções viraram sete, juntando os mods que compartilham um motor. O gerador por tabela e os extratores vêm primeiro (`generator-and-fixes`, 44), porque as outras os usam. |
| 2026-12-23 | `portalgun-view` | Portal Gun, parte 3 de 3: os dois portais de um par ligado mostram o outro lado dentro do oval, com a borda do original, o terreno e as entidades do lado de lá. Só os portais na tela são redesenhados, dentro de um limite de tempo por quadro. Decisões do dono após testar o protótipo: a câmera que segue o jogador, o jogador na imagem e os itens distantes ficam para a próxima execução (P-094); imagem menor para portal distante, adiada (P-095). Também corrige a tela preta do cliente que vinha da `portalgun-devices` e portais que não abriam abaixo da altura 0. |
| 2026-12-23 | `generator-and-fixes` | Gerador de registros por tabela (famílias, linhas com classe própria, receitas) e extratores de números, receitas e sprites do original. Correções de fidelidade no IC2, RedPower, BuildCraft, Logistics Pipes, Forestry e MusicBox, entre elas a reposição da mão do RedPower e os recipientes de líquido de qualquer mod. As faces, os itens e as telas passam a ser os sprites originais; o que ficou desenhado está em `docs/modpack/texturas/`. |
