---
aliases: [core, base do mod, fundação, aba criativa, estanho, bronze]
---

# Base comum

Fundação comum a todos os mods recriados: registro de blocos, itens, tags e abas criativas, uma por mod original (ou por módulo, no BuildCraft e no RedPower); metais compartilhados (estanho, bronze). Também ficam aqui a reposição da mão do RedPower 2, o evento de item quebrado e a leitura de recipientes com líquido de qualquer mod.

Todo pacote de mod importa `core`; `GoodOldTimes.onInitialize` define a ordem de registro, que também é a ordem dos itens dentro de cada aba; a ordem das abas é a de `CoreCreativeTab.Tab`. Não há aba do mod inteiro: quem registra um item diz a aba, em `CoreCreativeTab.add(Tab, ...)`.

## Símbolos de entrada

`Core`, `CoreBlocks`, `CoreItems`, `CoreTags`, `CoreCreativeTab`, `FeatureStepArea`, `CoreEvents`, `HandRefill`, `FluidContainers`, `ClientRegistries`, `GoodOldTimes`

## Interações

Nenhuma: não depende de outro mod.
