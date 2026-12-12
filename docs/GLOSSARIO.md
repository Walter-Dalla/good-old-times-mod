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

## Energia

| Negócio | Código | Evite / nota |
|---|---|---|
| EU | `docs/design/energia.md` | Energia do IndustrialCraft 2. "FE", "RF" |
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
