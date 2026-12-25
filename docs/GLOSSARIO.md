# Glossário

Termos do projeto e o nome que cada um tem no código. A coluna "Código" usa os identificadores da 26.4 (nomes da Mojang); os do mod entram aqui quando forem criados.

## Projeto

| Negócio | Código | Evite / nota |
|---|---|---|
| modpack de origem | `docs/modpack/README.md` | FTB Retro SSP, Minecraft 1.2.5. "modpack atual" |
| material original | `.reference/ftb-retro/` | Nunca entra no git nem em `src/` |
| código de referência | `decompiled-named` | A versão para ler; "decompiled" sozinho é a ofuscada |
| delta de API | `docs/fabric-delta/README.md` | O que mudou da 26.1 à 26.4 |
| consulta de API | `scripts/mc-api.sh` | `ABSENT` = a classe não existe na 26.4 |
| guia de port | `.reference/primers/` | Guias do NeoForged; "primer" |
| família (de uma tabela) | `family` em `tools/gen-simple.py` | Uma linha da tabela que vale uma por cor, material ou nível; `{key}` é o valor |
| item quebrado | `CoreEvents.ITEM_BROKEN` | Um item equipado acabou por desgaste; o ouvinte recebe uma cópia dele |
| reposição da mão | `HandRefill`, `HandRefillRule` | A pilha da mão acaba e o mesmo item da fileira de cima desce, como no RedPower 2 |
| recipiente com líquido | `FluidContainers` | Item de qualquer mod que guarda líquido: o que ele tem e o que sobra depois de esvaziado |
| medidor de líquido | `LiquidGauge`, `LiquidGaugeGeometry` | O tanque numa tela: o líquido de baixo para cima, com a escala da folha original por cima |

## Energia

| Negócio | Código | Evite / nota |
|---|---|---|
| EU | `docs/design/energia.md` | Energia do IndustrialCraft 2. "FE", "RF" |
| nível do ícone (bateria) | `BatteryChargeProperty.level` | De 0 (vazia) a 4 (cheia): qual dos cinco desenhos a bateria RE, o cristal de energia e o cristal lapotron mostram conforme a carga em EU. Não é o nível 1 a 3 do item elétrico nem o "nível de carga" do EE2 |
| pacote de energia | `docs/design/energia.md` | Quantidade de EU entregue de uma vez; o tamanho dele é a tensão |
| tensão | `docs/design/energia.md` | Tamanho do pacote, um número. "tipo de energia", "voltagem" |
| nível de tensão | `docs/design/energia.md` | Baixa, média, alta, extrema: só rótulo. "tier como tipo" |
| entrada máxima | `docs/design/energia.md` | Maior pacote que a máquina aceita sem explodir |
| adaptador de energia | `EnergyStorage` | Borda com outros mods (Team Reborn Energy); não é o sistema interno |
| MJ | `MjBuffer`, `MjReceiver` | Energia do BuildCraft. Quem recebe expõe um `MjReceiver` pelo `BuildCraftEnergy.MJ`; sem conversão para EU nem blutricity |
| motor | `EngineKind`, `EngineRule` | Os três do BuildCraft 3.1.5: de redstone, a vapor, a combustão. "stirling" |
| estágio de calor | `EnergyStage` | Azul, verde, amarelo, vermelho e explosão; a cor do tronco do motor |
| combustível do motor a combustão | `EngineFuel` | Lava, óleo ou combustível |
| óleo, combustível | `BuildCraftFluids` | Os dois fluidos do BuildCraft (`OIL`, `FUEL`); o combustível não tem bloco no mundo |
| blutricity | `docs/design/energia.md` | Energia do RedPower 2 |
| rede de EU | `EuNetwork` | Caminhos por fonte, guardados até a rede mudar |
| nó de EU | `EuNode` | Fonte, destino ou condutor, exposto pelo `Ic2Energy.EU` |
| cabo | `CableType` | 13 tipos; "fio" é do RedPower |
| nível de tensão (código) | `VoltageTier` | Rótulo do tamanho de pacote; não muda a regra |
| reserva da máquina | `MachineBuffer` | EU guardada numa máquina; teto sobe com upgrades |
| máquina de processamento | `MachineBlock`, `MachineRecipe` | Macerador, extrator, compressor, fornalha elétrica, reciclador |
| upgrade | `UpgradeItem`, `Upgrades` | Overclocker, transformador, armazenamento de energia |
| gerador | `GeneratorKind`, `GeneratorBuffer` | Combustível, geotérmico, moinho de água, painel solar, moinho de vento |
| vento | `Wind` | Força global, atualizada a cada 128 ticks |
| item elétrico | `ElectricItem`, `ElectricSpec` | Item que guarda EU; `ElectricSpec` tem os quatro números: carga máxima, limite de transferência, nível, se fornece energia |
| carga | `Ic2Electric` | EU guardada num item, no componente `good-old-times:charge`; só `Ic2Electric` lê e escreve. "dano do item", "durabilidade" |
| nível do item | `ElectricSpec.tier()` | 1, 2 ou 3; uma fonte de nível menor que o do item não move nada. "tensão" |
| regra de carga | `ElectricRule` | Quanto EU entra ou sai de um item: corta no limite de transferência (salvo quando quem chama o ignora) e no que cabe ou há |
| receita elétrica | `electric_shaped` (`ElectricShapedRecipe`) | Receita moldada cujo resultado elétrico nasce com a soma da carga dos ingredientes |
| chave inglesa do IC2 | `WrenchItem`, `WrenchItem.Electric` | Gira e tira máquinas do IC2. A chave do BuildCraft é `buildcraft_wrench`, outro item |
| bloco que a chave atende | `Wrenchable` | Diz o alvo da chave (gira, sai, chance de sair inteiro) e a propriedade da face |
| item usado antes do bloco | `Wrenchable.UsedFirst` | Age antes da tela do bloco: as chaves e o medidor de EU |
| regra da chave | `WrenchRule` | Girar, tirar inteiro ou como drop, recusar por falta de energia |
| scanner de minério | `ScannerRule`, `ScannerItem` | A coluna lida e o número informado; OD e OV |
| laser de mineração | `LaserRule`, `MiningLaserItem` | Sete modos e o passo do feixe |
| sabre nano | `SaberRule`, `NanoSaberItem` | Dano e gasto enquanto ligado |
| passo de armadura | `ArmorRule.apply`, `ArmorRule.Piece` | A conta do Forge da 1.2.5 num golpe: cada peça segura a sua parte, por prioridade, e se gasta por ela |
| armadura elétrica | `ArmorRule`, `ElectricArmorItem` | Parte do golpe que cada peça segura e o EU que gasta; também a regra de queda das botas de borracha |
| jetpack | `JetpackRule`, `JetpackItem` | A combustível ou elétrico; um tick de voo, flutuar |
| traje quântico | `QuantumRule`, `QuantumArmorItem` | Efeitos de cada peça por tick, cada uma paga com a própria carga |
| combustível juntado | `CannerRule.fuelGathered()`, `CannerRule.Fuel` | Modo de combustível da enlatadora; salvo como `fuel_quality` |

## Forestry

| Negócio | Código | Evite / nota |
|---|---|---|
| apatita | `apatite`, `apatite_ore` (`ForestryResources`) | Gema do minério de apatita; o minério usa o veio de minério do jogo |
| solo de pântano | `bog_earth` (`BogEarthBlock`, `BogEarthRule`) | "bog earth". Com água ao redor amadurece e vira turfa; nunca é gerado no mundo |
| turfa | `peat` | Sai do solo de pântano maduro; combustível do motor a turfa e da fornalha |
| turfa betuminosa | `bituminous_peat` | Combustível mais forte do motor a turfa |
| cinzas | `ash` | Resto do motor a turfa; vira composto. "pó de cinza" |
| composto | `compost` | Feito de trigo ou de cinzas com terra. O fertilizante do Forestry é `forestry_fertilizer`, não o `fertilizer` do IC2 |
| máquina robusta | `sturdy_machine` (`ForestryItems.STURDY_MACHINE`) | "sturdy machine", "casco". Peça das máquinas do Forestry. A versão reforçada é a máquina endurecida, `hardened_machine` |
| motor do Forestry | `ForestryEngineKind`, `ForestryEngineRule` | Os três motores; energia e calor numa regra pura, nunca explodem. Não confundir com o `EngineRule` do BuildCraft |
| estágio de calor do Forestry | `HeatStage` | Sai do calor contra o máximo do tipo; dá a velocidade do pistão e a cor do tronco. Não é o `EnergyStage` do BuildCraft |
| motor a turfa | `peat_fired_engine` (`PeatEngineRule`) | Queima turfa ou turfa betuminosa e deixa cinzas |
| motor a biogás | `biogas_engine` (`BiogasEngineRule`) | Queima água ou biomassa do tanque de combustível; a lava do tanque de aquecimento o esquenta |
| motor elétrico | `electrical_engine` (`ElectricalEngineRule`) | Recebe EU e entrega MJ; não confundir com as máquinas elétricas do IC2 |
| gerador biológico | `bio_generator` (`BioGeneratorRule`, `ForestryGenerator`) | "bio generator". Queima biomassa ou biocombustível e entrega EU |
| biomassa | `biomass` (`ForestryFluids.BIOMASS`) | Líquido sem bloco no mundo, só em balde e tanque |
| biocombustível | `biofuel` (`ForestryFluids.BIOFUEL`) | Líquido sem bloco no mundo. A `biofuel_cell` é do IC2, outro item |
| máquina de fábrica do Forestry | `FactoryMachineBlockEntity`, `FactoryMenu`, `FactoryScreen` | Base das oito máquinas da parte 2. Não é a "máquina de processamento" do IC2 |
| recipiente de líquido | `LiquidContainers`, `LiquidContainerItem` | Balde, garrafa, lata, cápsula ou célula da tabela; sempre 1000 unidades. A lata de combustível do IC2 só é engarrafada (`LiquidContainers.BOTTLED`), não conta como recipiente |
| tanque de chuva | `rain_tank` (`RainTankRule`) | Junta água da chuva. Não é o `tank` do BuildCraft |
| alambique | `still` (`StillRule`) | Biomassa vira biocombustível. "destilaria" |
| carpinteira | `carpenter` (`CarpenterRule`) | Receita em grade com líquido. "carpinteiro" |
| umidificador | `moistener` (`MoistenerRule`) | Apodrece o trigo no escuro; não gasta MJ |
| centrífuga do Forestry | `forestry_centrifuge` (`CentrifugeRule`) | Separa por chance; não é o extrator centrífugo do Advanced Machines |
| plantador | `PlanterKind`, `PlanterRule` (`ForestryPlanters`) | Máquina que limpa o terreno, põe o solo e a água e planta; são sete |
| colhedor | `HarvesterKind`, `HarvesterRule` (`ForestryHarvesters`) | Máquina que corta o que está no ponto em volta dela; são nove |
| moinho | `MillRule` (`ForestryMills`: `forester`, `rainmaker`, `forestry_treetap`) | Os três blocos auxiliares da fazenda: silvicultor, fazedor de chuva e moinho de seiva. Não é o moinho de água nem o de vento do IC2 |
| húmus | `humus` (`HumusRule`) | O solo das fazendas, que se gasta com o uso até virar areia |
| muda de fazenda | `sapling_germling`, `rubber_germling`, `mushroom_germling` (`GermlingRule`) | As três mudas que o plantador põe e que crescem em árvore, seringueira ou cogumelo gigante. Não é a muda do jogo nem a de seringueira do IC2 |
| abelha | `BeeData`, `BeeItem` (`bee_queen`, `bee_princess`, `bee_drone`) | Rainha, princesa ou zangão; genoma, par, saúde e se foi analisada ficam no componente `good-old-times:bee` |
| genoma, gene, alelo | `Genome`, `Genome.Gene`, `BeeTables.Allele` | Cada gene tem dois alelos; o ativo é o que age, o outro é o inativo. "cromossomo" |
| espécie | `BeeTables.Species` | O primeiro gene; dá a cor, o clima e os produtos |
| mutação | `BeeTables.Mutation`, `BreedingRule` | Cruzamento de duas espécies que dá uma terceira |
| clima da abelha, tolerância | `ClimateRule` | Temperatura e umidade do bioma pelas etiquetas `bee_temperature/*` e `bee_humidity/*`; a tolerância alarga a faixa |
| trabalho da abelha, júbilo | `BeeRule` | Júbilo: o clima do bioma é exatamente o da espécie, e saem os produtos especiais |
| efeito de abelha | `EffectRule`, `BeeEffects` | O que a rainha faz em volta do apiário |
| flor de abelha | `FlowerRule`, `BeeFlowers` | As flores que a rainha exige e as que ela planta |
| colmeia | `HiveBlock` (`beehive_*`), `HiveFeature` | A do mundo; quem dá casa à rainha é o apiário |
| apiário | `apiary` (`ApiaryRule`, `ApiaryBlockEntity`) | A máquina das abelhas |
| coletor de abelhas | `scoop` | A ferramenta que colhe a colmeia. "rede" |
| registro de abelhas | `BeeTracker` | Contagens, espécies e mutações achadas, um por mundo |
| favo, gota, própolis, pólen | `ForestryBeeProducts` | Produtos das abelhas |
| analisador de abelhas | `beealyzer` (`BeealyzerMenu`) | Mostra o genoma por uma gota de mel |
| localizador de habitat | `habitat_locator` (`HabitatRule`) | Agulha para o bioma em que a abelha trabalha |
| apicultor | `ForestryApiarist` (`apiarist_chest`, `apiarist_armor`) | Baú, bolsa e armadura; a armadura protege dos efeitos |
| mochila, mochila tecida | `BackpackItem`, `BackpackRule` (`*_backpack`, `woven_*_backpack`) | A tecida tem mais espaços. A do apicultor é a bolsa do apicultor, `apiarist_bag` |
| modo da mochila | `BackpackRule.Mode`, `ResupplyRule` | Comum, trancada, receber e reabastecer |
| caixa | `crate`, `crated_*` (`CrateItem`, `ForestryCrates`) | Nove de um item em um. Não é o baú, nem a caixa de papelão (`carton`) |
| infusor, antídoto | `infuser` (`InfuserRule`), `good-old-times:antidote` | Mistura o hidromel curativo; o antídoto é a força da cura |
| hidromel engarrafado, hidromel curativo | `short_mead`, `curative_mead` | O curativo sai do infusor e dá o antídoto |
| kit de ferramenta | `KitItem` (`pickaxe_kit`, `shovel_kit`) | Vira a ferramenta de bronze ao usar |

## Logistics Pipes

| Negócio | Código | Evite / nota |
|---|---|---|
| cano logístico | `LogisticsPipeBlockEntity`, `LogisticsPipeKind` | Treze tipos num só block entity. "tubo" |
| lógica do cano | `PipeLogic` | O que muda de um cano para outro; o que o cano oferece a ela é o `PipeHost` |
| rede, roteador | `RouterNet` | Cada cano logístico é um roteador, com id próprio salvo |
| destino do item | `RoutedTag` | Dado de rota que o item leva em viagem, também nos canos do BuildCraft |
| sumidouro | `SinkChooser`, `SinkPriority` | Quem aceita um item sem destino; a maior prioridade ganha |
| rota padrão | `DEFAULT_ROUTE` | O sumidouro de prioridade mais baixa: recebe o que ninguém quis |
| modo de extração | `ExtractionMode` | O que um provedor deixa no inventário |
| slot fantasma | `GhostSlots`, `GhostMenu` | Mostra um item sem gastar nenhum |
| módulo | `ModuleKind`, `PipeModule` | Encaixa num chassi e dá a ele uma função |
| lado do extrator | `SneakySide` | Face do inventário por onde o módulo tira |

## Portal Gun

| Negócio | Código | Evite / nota |
|---|---|---|
| canal | `PortalChannel` | Padrão, dois tingidos (cooperativo A e B) e o do porco (por jogador); cada canal tem um par de portais |
| chave do canal | `ChannelKey` | Canal mais o nome do jogador (só no canal do porco) |
| cor do portal | `PortalColour` | Azul ou laranja; "cor" sozinha é ambígua com o tingimento da arma |
| arma de cor única | `GunRule.Single` | Arma que só atira uma cor; duas no inventário viram uma arma comum |
| rede de portais | `PortalNetwork` | Dado salvo por dimensão; único lugar que abre, fecha e liga portais |
| célula do portal | `PortalBlock`, `PortalBlockEntity` | Um portal tem duas células (de cima e de baixo); "bloco do portal" sozinho pode ser uma só |
| travessia | `TravelRule`, `PortalTravel` | Passar de um portal ao par, com posição, ângulo e velocidade do original. "teleporte" |
| visão através do portal | `PortalView` | A imagem do outro lado desenhada num portal ligado. "câmera do portal" é só o ponto de onde ela é feita (`PortalViewCamera`) |
| captura | `PortalView` | Um redesenho da imagem de um portal; um quadro do jogo pode não ter nenhuma |
| faísca | `SparkRule`, `PortalSparkParticle` | Partícula do tiro que acerta |

## Equivalent Exchange 2

| Negócio | Código | Evite / nota |
|---|---|---|
| EMC, valor | `EmcTable`, `data/good-old-times/ee2/emc.json` | O valor inteiro de um item. Não é a energia `EU` nem `MJ` |
| sem valor | `no_emc.json` | Item que não entra nem sai em troca nenhuma; não é valor zero |
| valor derivado | `derived` em `tools/tables/ee2-emc.json` | Matéria-prima sem valor no pacote: o custo da receita mais barata |
| pagamento em essência, em reagente | `FuelPayer` | O custo de um poder, tirado das estrelas e dos combustíveis do inventário; uma fonte só paga o preço inteiro |
| pó de covalência, conserto com pó | `CovalenceRepairRecipe` | Conserto na bancada; não é o reparo do talismã |
| estrela de Klein | `KleinStarItem`, `KleinStarRule` | Bateria de EMC em seis tamanhos |
| Pedra Filosofal | `philosophers_stone` (`PhilosophersStoneItem`) | "pedra" sozinha, só quando o assunto já é o EE2 |
| modo cubo, linha, painel | `StoneAreaRule` | A forma da área que a pedra troca |
| nível de carga | `ChargeRule`, `good-old-times:ee2_charge_goal` | De 0 ao máximo do item, pela tecla de carga. Não é a carga em EU do IC2 |
| espera | `good-old-times:ee2_stone_ready` | O tempo em que a pedra não age de novo |
| tecla do EE2 | `Ee2KeyItem`, `Ee2Power`, payloads `ee2_key` e `ee2_held` | Carregar, alternar, liberar, extra e o clique esquerdo, que são apertos; pulo e agachar são teclas seguras, contadas ao servidor por `ee2_held`. As armaduras respondem por `ArmorKeys` |
| essência | `PhilosopherEssenceEntity` | O projétil da pedra, que troca criaturas |
| bancada portátil | função extra da pedra | A grade de 3 por 3 sem bloco |
| mesa de transmutação | `TransmutationTabletBlock`, `TransmutationMenu` | A versão de mão é a mesa portátil |
| tomo | `alchemical_tome` | Na mesa, ensina todos os itens |
| energia latente | `TransmutationState` | O EMC guardado por jogador na mesa, comum a todas as mesas |
| trava | `TransmutationRule` | O tipo com que a mesa trabalha por vez: sem trava, combustível ou matéria |
| alvo | `TransmutationRule` | O item posto no espaço do alvo; limita e dirige o que a mesa oferece, e nunca é gasto |
| queima | `TransmutationRule` | Item destruído na mesa em troca do valor; também o ensina |
| armazenamento alquímico | `AlchemicalStorageMenu`, `StorageEffects` | O que o baú e a bolsa têm em comum: 104 espaços e os efeitos |
| baú alquímico, bolsa alquímica | `alchemical_chest`, `<cor>_alchemy_bag` (`AlchemyBagState`) | O conteúdo da bolsa é do jogador e da cor, não do item |
| item em ação | `StorageAdapter` | Gema ou anel ligados por estarem num armazenamento; o talismã não tem estado ativo |
| condensação | `CondenseRule` | A gema gasta itens e faz outro mais valioso |
| EMC guardado | `STORED_EMC` (`Ee2Components`) | O que a gema já comeu e ainda não virou item |
| atração | `AttractRule` | O anel puxa itens do chão para o armazenamento |
| bola de saque | `loot_ball` (`LootBallEntity`, `LootBallItem`) | "loot ball". Vários itens juntos numa entidade só |
| combustível do item | `good-old-times:ee2_fuel`, `FuelMeter` | O saldo guardado num item de poder, comprado aos poucos; pode ficar negativo (dívida). Não é o combustível de fornalha |
| duração, modo | `PowerState` | O que um poder ainda tem de tempo e o modo de cada tecla, por jogador; some ao sair do servidor |
| barra rápida | `Ee2HotbarItem`, `HotbarTicker` | Item que age só por estar num dos nove espaços |
| dom da barra rápida | `HotbarGift`, `Flight` | Voo, queda macia ou proteção contra fogo que um item dá enquanto está na barra rápida |
| lista de caídos | `DropList`, `DropListRule` | O que uma ação quebrou, junto numa bola de saque só |
| área, forma | `Shape`, `AreaAction`, `AreaRule`, `AreaBinding` | As células que um item de poder visita e em que ordem |
| veio | `Shape.vein` | Os blocos ligados do mesmo minério que martelo e picareta levam juntos |
| coletor de energia | `CollectorBlockEntity`, `CollectorRule` | Máquina que faz EMC da luz, em três níveis. "coletor" sozinho confunde com o coletor de abelhas |
| relé de antimatéria | `RelayBlockEntity`, `RelayRule` | Máquina que queima itens, guarda EMC e o passa adiante |
| EMC escalado | `EmcNode` | A unidade das máquinas: 80 valem 1 EMC |
| condensador de energia | `CondenserBlockEntity`, `CondenserRule` | Baú que faz cópias do item-alvo. Não é a condensação da gema (`CondenseRule`) |
| fornalha de matéria | `MatterFurnaceBlockEntity`, `FurnaceRule` | A fornalha de matéria escura e a de matéria vermelha |
| fator de tempo | `TimeFactor`, `TimeFactorRule` | Quanto os relógios ligados, na barra rápida ou no pedestal, apressam as máquinas do EE2 de uma dimensão |
| nova, combustão | `NovaBlock`, `NovaLevel`, `BlastRule`, `BlastKind` | As duas explosões próprias do mod: a dos blocos nova e a dos itens |
| pavio, quem colocou | `NovaPrimedEntity`, `placer` | O tempo até a nova acesa explodir, e o jogador que recebe os itens |
| pedestal de matéria escura | `PedestalBlockEntity`, `PedestalRule` | "pedestal" sozinho confunde com o da arma de portais (`GunPedestalEntity`) |
| efeito de pedestal | `PedestalEffect`, `PedestalEffects` | O que cada item faz no pedestal ligado |
| tocha de interdição | `InterdictionTorch`, `Interdiction` | Empurra monstros e projéteis |
| disparo elemental | `EssenceEntity` e as cinco subclasses | Projétil de água, lava, vento e das lentes. "essência" sozinha é o projétil da pedra |
| matéria escura, matéria vermelha (armadura) | `MatterArmorItem`, `MatterArmorRule` | As oito peças sem poder |
| matéria vermelha melhorada | `RedPlus*` | As quatro peças com poderes e teclas próprias |

## RedPower 2: microblocos

| Negócio | Código | Evite / nota |
|---|---|---|
| microbloco, peça | `MicroPart` | Uma forma cortada de um material, dentro de um bloco. "multipart" |
| cobertura | `Micro` | A peça que cobre uma face; com tira, canto e coluna, é uma das formas |
| forma | `Micro` | Cobertura, cobertura vazada, tira, canto ou coluna, com a espessura em oitavos |
| lugar | `MicroPart`, `Micro` | Onde a peça fica no bloco, de 0 a 28 |
| hospedeiro | `MicroHostBlockEntity` | O bloco que guarda as peças |
| núcleo | `HostCore` | O que divide o hospedeiro com as coberturas: fio, tubo, moldura |
| troca | `MicroHostSwap.place` | Um bloco de microblocos vira o hospedeiro de um núcleo sem perder as peças |
| levantar, pousar | `MicroHostSwap.lift`, `MicroHostSwap.land` | Tirar um hospedeiro inteiro do mundo, com as suas peças, e pôr em outro lugar |
| mira | `MicroAim` | A peça que o jogador aponta |
| prévia, colocação | `MicroHighlight`, `MicroPlacement` | O desenho de onde a peça vai ficar; a regra que escolhe o lugar |
| serra manual, afiação | `SawItem` | Corta blocos em peças; a afiação limita a dureza do material |
| chave de fenda, peça que gira | `ScrewdriverItem`, `Rotatable` | |
| mesa de projeto, grade, estoque | `ProjectTableBlockEntity`, `BenchRefillRule` | A bancada avançada do RedPower 2: a grade se repõe do estoque de baixo |

## RedPower 2: fios e portas lógicas

| Negócio | Código | Evite / nota |
|---|---|---|
| fio | `WireCore`, `WireKind` | Do RedPower; "cabo" sozinho é do IndustrialCraft 2 |
| fio encapado, cabo em feixe | `WireKind` | O fio de uma cor; o cabo que leva as 16 |
| canal de cor | `WireKind.lanes` | Cada uma das 16 cores de um cabo em feixe |
| rede | `SignalEngine` | Os fios ligados entre si, que têm o sinal calculado juntos |
| peça de face | `FacePartCore` | O núcleo que ocupa uma face só: porta lógica ou peça sem fio |
| porta lógica | `GateCore`, `GateKind` | As 25 do RedPower 2. Não é a porta do BuildCraft (gate) nem a de abrir |
| lado local | `FaceFrame` | Frente, direita, costas e esquerda, contados na face e no giro da peça |
| célula de matriz | `ArrayRule` | A porta com um fio que passa por cima e outro por baixo |
| placa, peças da placa | `GateParts` | O desenho da porta: a pedra, as trilhas e as tochas |

## Wireless Redstone

| Negócio | Código | Evite / nota |
|---|---|---|
| éter | `Ether`, `EtherState` | Quem transmite e quem ouve em cada frequência; gravado com o mundo |
| frequência | `WirelessFrequency` | De 1 a 5000; 0 é nenhuma. Não é a frequência do IndustrialCraft 2 |
| emissor | `WirelessNode.Transmitter` | Quem transmite: bloco, controle remoto ou rastreador |
| receptor | `WirelessNode.Receiver` | Quem ouve uma frequência |
| bloqueio | `JamServer`, `JamRule` | O tempo em que um aparelho, bloco ou criatura fica sem funcionar. "interferência" |
| transmissor, receptor, bloqueador | `WirelessPartCore` | As três peças de face sem fio; o bloqueador bloqueia as outras duas |
| pérola, foco | `WirelessPartGeometry`, `BoltServer` | A esfera que gira sobre a peça; o ponto de onde sai o raio |
| raio | `BoltServer`, `BoltRule` | O que fere e bloqueia. Não é o raio da tempestade |
| controle remoto | `RemoteItem` | |
| triangulador, agulha | `TriangulatorItem`, `NeedleRule` | Aponta para quem transmite na frequência |
| farejador | `SnifferItem` | Mostra as frequências ligadas |
| rastreador | `TrackerItem`, `TrackerEntity` | Gruda numa criatura e transmite |
| REP | `RepItem`, `RepEntity` | Pulso do éter: arremessado, solta raios |
| item só na busca | `search-only` | Aparece na busca do modo criativo, e em nenhuma outra aba |

## Minecraft 26.4

| Negócio | Código | Evite / nota |
|---|---|---|
| identificador | `Identifier` | "ResourceLocation" |
| entidade de bloco | `BlockEntity` | "TileEntity" |
| menu | `AbstractContainerMenu` | "ScreenHandler", "Container" |
| tela de menu | `AbstractContainerScreen` | "HandledScreen", "GuiContainer" |
| seção de slot | `Slot.Section` | Obrigatória no construtor de `Slot` |
| desenho de tela | `GuiGraphicsExtractor` | "GuiGraphics", "DrawContext" |
| componente de dados | `DataComponents` | "NBT do item", "valor de dano" |
| combustível | `CookingFuel` | "FuelRegistry" |
| som de bloco | `BlockSoundSets` | "SoundType" |
| registro de cliente | `BuiltInClientRegistries` | "BlockEntityRendererRegistry", "EntityRendererRegistry" |
| transferência de itens e fluidos | `ItemStorage` `FluidStorage` | API de transferência do Fabric; "IInventory", "ISidedInventory" |
| capacidade de bloco | `BlockApiLookup` | Como um bloco expõe energia, itens ou fluidos a outro |

## Armadilhas

| No código | Significa | Por quê |
|---|---|---|
| `tick_mc` | Método do Minecraft 1.2.5 renomeado na tradução | O mod original já tinha um método com o mesmo nome; só aparece em `.reference/` |
| `good-old-times` | Id do mod (namespace dos registros) | Tem hífen; o template usava `modid` |
| `com.goodoldtimes` | Pacote raiz; um subpacote por mod recriado mais `core` | O template usava `com.example` |
| `FluidFlowEvents` | Evento de fluxo de fluido do Fabric | O post do Fabric chama de "FluidFlowCallback", que não existe |
