# BuildCraft e IndustrialCraft 2: gatilhos e plantas

Fonte: **IndustrialCraft 2 1.95b**, do modpack FTB Retro SSP (Minecraft 1.2.5), a parte que o IC2 carregava quando o BuildCraft 3.1.5 estava presente, lida como especificação em `.reference/ftb-retro/decompiled-named/industrialcraft-2-client_1.95b/ic2/bcIntegration31x/`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado. Os ícones dos gatilhos são os do original (`textures/gui/gate/trigger_<id>.png`).

Código: `com.goodoldtimes.buildcraft.gate.Ic2Statements` (os ids, Java puro), `com.goodoldtimes.buildcraft.Ic2GateStatements` (quem oferece e como cada gatilho é lido no mundo), `com.goodoldtimes.buildcraft.Ic2BlueprintRules` (as regras de planta) e `com.goodoldtimes.buildcraft.BuildCraftIc2`, que registra tudo isso por último em `BuildCraft.register()`. O código do IC2 não conhece o BuildCraft: a integração só lê os blocos do IC2 pelos seus getters.

## Gatilhos

Dezesseis gatilhos, nenhum com parâmetro, registrados depois dos 28 do BuildCraft (`Statements.TRIGGERS`), nesta ordem. O id é salvo no mundo e nunca muda.

| Id | Nome (en) | Nome (pt) |
|---|---|---|
| `ic2_capacitor_empty` | Energy buffer empty | Energia interna vazia |
| `ic2_capacitor_has_energy` | Energy buffer has energy | Tem energia interna |
| `ic2_capacitor_has_room` | Energy buffer has room | Cabe mais energia |
| `ic2_capacitor_full` | Energy buffer full | Energia interna cheia |
| `ic2_charge_empty` | Item to charge is empty | Item a carregar sem carga |
| `ic2_charge_partial` | Item to charge is part full | Item a carregar com parte da carga |
| `ic2_charge_full` | Item to charge is full | Item a carregar cheio |
| `ic2_discharge_empty` | Item to drain is empty | Item a descarregar sem carga |
| `ic2_discharge_partial` | Item to drain is part full | Item a descarregar com parte da carga |
| `ic2_discharge_full` | Item to drain is full | Item a descarregar cheio |
| `ic2_working` | Machine running | Máquina trabalhando |
| `ic2_not_working` | Machine stopped | Máquina parada |
| `ic2_energy_flowing` | EU passing through cable | EU passando no cabo |
| `ic2_energy_not_flowing` | No EU through cable | Nenhum EU no cabo |
| `ic2_has_fuel` | Generator has fuel | Gerador com combustível |
| `ic2_no_fuel` | Generator out of fuel | Gerador sem combustível |

### Quem oferece

Um provedor de vizinho (`GateStatements.registerNeighbourProvider`) olha a entidade de cada bloco ao lado do cano e oferece, nesta ordem:

| Vizinho | Gatilhos |
|---|---|
| máquina elétrica (macerador, extrator, compressor, fornalha elétrica, reciclador: `ElectricMachineBlockEntity`) | os quatro de energia interna, os três de descarga, trabalhando / parada |
| gerador (gerador, geotérmico, solar, moinho de água, moinho de vento: `GeneratorBlockEntity`) | os quatro de energia interna, os três de carga, trabalhando / parada, com / sem combustível |
| armazenamento (BatBox, MFE, MFSU: `EuStorageBlockEntity`) | os quatro de energia interna, os três de carga, os três de descarga |
| cabo detector de EU (`DetectorCableBlockEntity`) | EU passando / nenhum EU |

Os outros blocos do IC2 (fornalha de ferro, fornalha de indução, máquinas especiais) não oferecem nada, como no original, cuja lista só conhecia esses quatro tipos.

### Como cada gatilho é lido

Como os outros gatilhos de vizinho, um gatilho vale quando vale para algum vizinho do cano que não é cano. O original só perguntava aos vizinhos que tinham entidade de bloco: um vizinho sem entidade (terra, ar) não conta nem para as formas "não".

Energia interna, por tipo de bloco:

| Bloco | "tem energia" quando | "cabe mais" quando |
|---|---|---|
| máquina elétrica | energia > entrada máxima (com os upgrades) | energia < teto − entrada máxima (teto = o mais que a máquina guarda de pacotes, `MachineBuffer.ceiling()`) |
| gerador | energia guardada > 0 | energia guardada < capacidade do gerador |
| armazenamento | energia > pacote que ele emite (32, 128, 512) | energia < capacidade (40 000, 600 000, 10 000 000) |

`ic2_capacitor_empty` = não tem energia; `ic2_capacitor_has_energy` = tem; `ic2_capacitor_has_room` = cabe mais; `ic2_capacitor_full` = não cabe mais. Por isso uma máquina com pouca energia (até a entrada máxima) já conta como vazia, e uma BatBox com até 32 EU também. Num bloco de outro tipo os quatro são falsos.

Carga e descarga leem uma casa pelo seu papel, não o inventário: a casa de cima (carregar) do gerador e do armazenamento, e a casa de baixo (descarregar) da máquina e do armazenamento. Vale a casa qualquer que seja o lado em que o cano está. A regra de inventário dos portões (consulta 08: os gatilhos de inventário veem só as casas que a face do bloco voltada para o cano mostra) vale para os gatilhos genéricos de inventário, que leem o inventário como um cano o vê; estes leem uma casa definida (consulta 10).

| Casa contém | "vazio" | "parte" | "cheio" |
|---|---|---|---|
| item elétrico (bateria, cristal, ferramenta) com carga 0 | sim | não | não |
| item elétrico com carga entre 0 e o máximo | não | sim | não |
| item elétrico com a carga máxima | não | não | sim |
| nada, ou um item que não é elétrico (redstone, bateria de uso único) | não | não | não |

A bateria RE descarregada do original era outro item, lido como "sem carga e cabe mais"; aqui é a mesma `re_battery` com carga 0, lida igual. Os três de carga são falsos na máquina e os três de descarga são falsos no gerador (a casa não existe para eles).

Trabalhando / parada: `ic2_working` vale para uma máquina elétrica acesa (o estado `active` do bloco, o mesmo que o desenho usa). `ic2_not_working` vale para qualquer outro vizinho com entidade: máquina apagada, e também gerador (aceso ou não) e qualquer bloco que não é máquina. O original oferecia o par ao lado de um gerador mas só lia máquinas, então ao lado de um gerador `ic2_working` nunca vale; mantido.

Com / sem combustível: `ic2_has_fuel` vale para um gerador com combustível restante (`GeneratorBlockEntity.fuel()` > 0: ticks de queima no gerador comum, lava no geotérmico, água no moinho de água, as contagens de sol e de vento nos outros). `ic2_no_fuel` vale para qualquer outro vizinho com entidade.

EU passando / nenhum EU: `ic2_energy_flowing` vale para um cabo detector aceso (o estado `active`, posto a cada 20 ticks quando a rede passou energia por ele). `ic2_energy_not_flowing` vale para qualquer outro vizinho com entidade.

## Plantas

O IC2 dava regras de planta (`BlueprintBlockRules.Rule`, ver `buildcraft-plantas.md` § Regras por bloco) a alguns dos seus blocos. Um bloco do IC2 fora desta tabela segue a regra padrão (estado, dados inteiros da entidade, custo = o que ele solta), como no original.

| Blocos | Regra (`Ic2BlueprintRules`) | Guarda | Constrói | Custo |
|---|---|---|---|---|
| máquinas do primeiro bloco de máquinas do original: macerador, extrator, compressor, fornalha elétrica, reciclador, fornalha de ferro, fornalha de indução, enlatadora, eletrolisador, fabricador de massa, minerador, bomba, magnetizador, terraformador; os cinco geradores e o reator nuclear; BatBox, MFE, MFSU e os três transformadores; cofre pessoal e trade-o-mat | `FACING_ONLY` | só o estado (a direção) | o bloco virado para o mesmo lado, vazio e sem energia | um do item do bloco |
| os cabos (todos os tipos) | `CABLE` | estado (tipo, tinta, espuma) e a tinta guardada sob a espuma | como a regra padrão | o item do cabo; um uso do pincel da cor da tinta, se pintado; sob espuma, uma espuma de construção e um uso do pincel da cor da espuma (nenhum para o cinza claro com que a espuma nasce) |
| parede de espuma de construção | `FOAM_WALL` | como a regra padrão (a cor é estado) | como a regra padrão | uma espuma de construção e um uso do pincel da cor (nenhum para o cinza claro) |
| andaime de madeira | `SCAFFOLD` | como a regra padrão (a força é estado) | como a regra padrão | um andaime, mais dois gravetos se ele estava reforçado (força 5) |
| luminária | `LUMINATOR` | como a regra padrão | como a regra padrão | uma luminária |
| porta reforçada | a da família das portas (`BlueprintBlockRules.DOOR`) | | as duas metades a partir da de baixo | uma porta reforçada |

Um "uso do pincel" é um ponto de dano: o construtor paga com o pincel da cor certa que tiver, gastando um dos seus 32 usos (`BlueprintBuild.useItem` já paga itens com durabilidade assim, como o original).

Direção ao girar a planta (o original guardava a direção da entidade e a girava à parte): hoje a direção é estado em todos esses blocos, e cada um gira o próprio estado (`rotate` de `MachineBlock`, `GeneratorBlock`, `EuStorageBlock`, `TransformerBlock`; o cofre e o trade-o-mat são `MachineBlock`). Um giro leva norte a leste, leste a sul, sul a oeste, oeste a norte; para cima e para baixo (armazenamento e transformadores) não mudam, como no original. O reator não tem direção. Por isso `FACING_ONLY` usa o giro padrão.

Diferenças do original:
- Cabo sem tinta: o original pedia um pincel de cor inexistente para um cabo sem tinta, e um construtor em modo sobrevivência nunca o encontrava; aqui um cabo sem tinta custa só o cabo.
- Luminária girada: o original não girava o lado em que ela se prende (a planta girada a construía presa ao lado errado). A luminária de hoje não gira a direção sozinha, então a regra gira.
- Luminária e o passo depois da construção: o original construía a luminária com a verificação de apoio desligada e a religava num passo depois de toda a planta pronta, para ela não cair antes de o seu apoio ser construído. Hoje a luminária só confere o apoio quando o bloco do lado do apoio muda (`LuminatorBlock.updateShape`), e colocar o bloco não confere nada; ela fica no lugar até o apoio chegar, e cai se o bloco posto no apoio não a segura. Não sobra nada para o passo depois da construção (`Rule.postProcess`, da faixa bptmods); a QA final confere com o construtor que uma luminária construída antes do seu apoio continua lá.
