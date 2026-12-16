# Delta de conhecimento: Fabric 26.1 → 26.4

Este diretório registra o que mudou no Fabric e no Minecraft entre o que o modelo
sabe de treinamento e a versão em que o mod é escrito (Minecraft **26.4**).
O treinamento do modelo cobre a 26.1 e pouco da 26.2; a 26.3 e a 26.4 são posteriores.

Leia antes de escrever código. Quando algo não compilar, procure aqui primeiro.

## Como usar

1. **Antes de usar uma API de memória**, procure o nome na [tabela rápida](#tabela-rápida-nome-antigo--nome-atual) e no arquivo da versão.
2. **Em caso de dúvida ou erro de compilação**, confira a assinatura real, sem internet:

   ```bash
   scripts/mc-api.sh find Fuel              # classes cujo nome contém "Fuel"
   scripts/mc-api.sh show CookingFuel       # membros públicos e protegidos
   scripts/mc-api.sh show MenuScreens register
   ```

   `scripts/mc-api.sh code <Classe> <método>` mostra o bytecode de um método e `scripts/mc-api.sh data <caminho>`, um arquivo de dados ou de assets dos jars; teclas do jogo que um mod também lê: [26.4.md](26.4.md), "Teclas do jogo lidas por um mod".

   Se a resposta for `ABSENT`, a classe não existe na 26.4: foi removida ou renomeada.
3. **Para mudanças do Minecraft não listadas aqui** (principalmente renderização), procure nos guias de port em `.reference/primers/26.x.md`. Se a pasta não existir, rode `scripts/fetch-primers.sh`.

## Arquivos

| Arquivo | Conteúdo |
|---|---|
| [26.1.md](26.1.md) | Jogo sem ofuscação, nomes da Mojang, renomeações do Fabric API |
| [26.2.md](26.2.md) | Ids separados das instâncias, `gui.setScreen`, backend Vulkan |
| [26.3.md](26.3.md) | Combustível e compostagem por componente, dados de geração de mundo, SDL |
| [26.4.md](26.4.md) | Registros de cliente, seções de slot, comandos, fluidos, telas |

## Toolchain que compila

Conferido em 2026-12-10 com `./gradlew build` e `./gradlew runClient`.

| Item | Versão |
|---|---|
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.3+26.4 |
| Loom | 1.19-SNAPSHOT (resolve para 1.19.7) |
| Gradle | 9.8.2 |
| Java | 25 |

- O plugin é `net.fabricmc.fabric-loom` e não remapeia nada. Use `implementation` e `compileOnly`, nunca `modImplementation`; a tarefa é `jar`, nunca `remapJar`.
- Nomes Yarn (`Identifier` do Yarn, `World`, `BlockPos` em outros pacotes, `ScreenHandler`...) não existem. Todo nome é o oficial da Mojang.

## Tabela rápida: nome antigo → nome atual

Coluna "Conferido": **jar** = verificado com `scripts/mc-api.sh` contra os jars da 26.4; **post** = só consta no post do Fabric.

| O que o modelo tende a escrever | Na 26.4 | Desde | Conferido |
|---|---|---|---|
| `ResourceLocation` | `net.minecraft.resources.Identifier` | 26.1 | jar |
| `ItemGroupEvents` | `CreativeModeTabEvents` (`modifyOutputEvent(key)`) | 26.1 | jar |
| `HudRenderCallback` | `HudElementRegistry` (`addFirst`, `addLast`, `attachElementBefore`...) | 26.1 | jar |
| `ColorProviderRegistry.BLOCK` | `BlockColorRegistry.register(List<BlockTintSource>, Block...)` | 26.1 | jar |
| `BlockRenderLayerMap` | nada: a camada vem da transparência da textura | 26.1 | jar |
| `TradeOfferHelper` | JSON em `data/<ns>/villager_trade` | 26.1 | jar |
| `new ItemStack(...)` em dado estático ou receita | `ItemStackTemplate` | 26.1 | jar |
| Classe interna `Serializer implements RecipeSerializer` | `new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC)` | 26.1 | jar |
| `Minecraft.getInstance().setScreen(s)` | `Minecraft.getInstance().gui.setScreen(s)` | 26.2 | jar |
| `FuelRegistry` | componente `DataComponents.COOKING_FUEL` | 26.3 | jar |
| `CompostingChanceRegistry` | componente `DataComponents.COMPOSTABLE` | 26.3 | jar |
| `FabricPotionBrewingBuilder` | receita JSON na pasta `recipe` | 26.3 | jar |
| `StrippableBlockRegistry`, `TillableBlockRegistry`, `FlattenableBlockRegistry` | `BlockTransformerHelper.registerStripping/Tilling/Flattening` | 26.3 | jar |
| `codec()` / `MapCodec<? extends Block>` em bloco | nada: blocos não têm mais codec | 26.3 | jar |
| Constantes `GLFW_*` | `InputConstants` | 26.3 | jar |
| `SoundType.METAL` | `BlockSoundSets.METAL` (`ResourceKey<BlockSoundSet>`) | 26.4 | jar |
| `BlockEntityRendererRegistry.register(...)` | `BlockEntityRenderers.register(registro, tipo, provider)` | 26.4 | jar |
| `EntityRendererRegistry.register(...)` | `EntityRenderers.register(registro, tipo, provider)` | 26.4 | jar |
| `MenuScreens.register(tipo, Tela::new)` | `MenuScreens.register(registro, tipo, Tela::new)` | 26.4 | jar |
| `new Slot(container, i, x, y)` | `new Slot(container, i, x, y, Slot.Section.X)` | 26.4 | jar |
| `GuiGraphics`, `render(g, mouseX, mouseY, delta)` | `GuiGraphicsExtractor`, `extractRenderState(g)` | 26.4 | jar |
| `ArgumentTypeRegistry` | `Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, ...)` | 26.4 | jar (ausência) |
| `StringArgumentType`, `IntegerArgumentType` | `StringArgument`, `IntegerArgument` | 26.4 | jar |
| `PoiHelper` | `PoiTypes#register` | 26.4 | jar (ausência) |
| `OreConfiguration` + `ConfiguredFeature` | `new OreFeature(RuleTest, BlockState, tamanho)` em `Registries.FEATURE` | ≤ 26.4 | jar (ausência) |
| `AddFeaturesBiomeModifier` (ou `BiomeModifications` em código) | `BiomeModifiers.addFeatures(biomas, placedFeatures, step)` no datagen | ≤ 26.4 | jar |
| `EventFactory.createArrayBacked(...)` | continua válido; novo: `EventFactory.create(Class, Behavior)` | 26.4 | jar |
| `EntityType.ITEM`, `EntityType.COW` (constantes em `EntityType`) | `EntityTypes.ITEM`, `EntityTypes.COW` (`net.minecraft.world.entity.EntityTypes`; ver `26.4.md`) | 26.4 | jar |
| `Items.YELLOW_DYE`, `Items.GREEN_DYE` (um campo por cor) | `Items.DYE`, uma `ColorCollection<Item>`: `.yellow()`, `.green()`, `.pick(DyeColor)`; o mesmo vale para `DYED_TERRACOTTA`, `DYED_CANDLE` e outros | ≤ 26.4 | jar |

## Erros dos posts do Fabric encontrados na conferência

Os posts oficiais citam nomes que não existem nos jars da 26.4:

| O post diz | O jar tem |
|---|---|
| `FluidFlowCallback.EVENT` | `FluidFlowEvents.ALLOW` (`allowFlow(FluidState, LevelAccessor, BlockPos)`) |
| `EntityFluidInteractionRegistry`, `FluidBehavior` | interface `FabricFluid`, injetada em `Fluid` e `Fluid.Properties` |
| `FluidRenderHandler` "desnecessário" | a classe ainda existe, ao lado de `FluidRenderingRegistry` |

Por isso a regra: o post e este diretório orientam, o jar decide.

## Fontes

- Posts do Fabric: [26.1](https://fabricmc.net/2026/03/14/261.html), [26.2](https://fabricmc.net/2026/06/15/262.html), [26.3](https://fabricmc.net/2026/09/15/263.html), [26.4](https://fabricmc.net/2026/12/08/264.html)
- [Docs do Fabric](https://docs.fabricmc.net/develop/): em 2026-12-10 cobriam a 26.3; não havia edição para a 26.4
- Guias de port do NeoForged, de ChampionAsh5357 (CC BY 4.0): [repositório](https://github.com/ChampionAsh5357/neoforged-github), baixados por `scripts/fetch-primers.sh`
- [mcsrc.dev](https://mcsrc.dev): código-fonte descompilado do Minecraft, por versão

## Manutenção

Ao subir a versão do Minecraft, crie o arquivo da nova versão, atualize a tabela rápida e a toolchain, e reconfira com `scripts/mc-api.sh` (o índice é refeito sozinho quando `gradle.properties` muda).
