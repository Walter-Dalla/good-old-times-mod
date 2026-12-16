# Good Old Times

Mod Fabric para Minecraft 26.4 que recria, em um único jar, os mods do modpack **FTB Retro SSP** (Minecraft 1.2.5). A ideia é reencontrar em um jogo atual a experiência daqueles mods: os mesmos valores, regras, receitas e progressão.

O código é escrito do zero para a 26.4. Os mods originais servem de especificação de comportamento, não de fonte de código.

## Mods recriados

| Mod (versão do modpack) | Situação |
|---|---|
| Iron Chests 3.4.2.28 | recriado |
| IndustrialCraft 2 1.95b | recriado |
| Advanced Machines 4.1 | recriado |
| Compact Solars 2.3.2.10 | recriado |
| BuildCraft 3.1.5 | recriado |
| EnderStorage 1.1.1 | recriado |
| MusicBox | recriado |
| Forestry 1.4.4.5-FTB | em andamento (parte 2 de 5) |
| Portal Gun | em andamento (parte 1 de 3) |
| Logistics Pipes 0.2.5B | a planejar |
| RedPower 2 pr5b2 | em andamento (parte 1 de 7) |
| Wireless Redstone CBE 1.2.2 | a planejar |
| Equivalent Exchange 2 1.4.6.7 | a planejar |

Os mods marcados como recriados ainda aguardam conferência visual em jogo. A situação detalhada e as pendências de cada um estão em [`docs/OBJETIVO.md`](docs/OBJETIVO.md).

Inventory Tweaks, NotEnoughItems e YUNoMakeGoodMap não são recriados: são utilitários de cliente que o jogo atual ou outros mods já cobrem.

## Requisitos

- Minecraft 26.4
- Fabric Loader 0.20.1 ou mais novo
- Fabric API
- Java 25

## Build e execução

O Java 25 precisa estar em `JAVA_HOME`. Ajuste o caminho para o da sua instalação:

```bash
export JAVA_HOME=~/.jdks/jdk-25.0.5.1+2
./gradlew build       # gera o jar em build/libs/
./gradlew runClient   # abre o jogo com o mod carregado
```

Para jogar fora do ambiente de desenvolvimento, copie o jar de `build/libs/` para a pasta `mods/` de uma instalação Fabric 26.4 com a Fabric API.

## Princípios

1. **Fidelidade ao comportamento, não ao código.** O alvo é o que o jogador percebe. O código original é lido como especificação e descrito com palavras próprias em [`docs/modpack/`](docs/modpack/README.md).
2. **A versão de referência é a do modpack**, mesmo quando o mod tem versões posteriores com comportamento diferente.
3. **Técnica moderna por dentro**, usando os mecanismos atuais do Fabric e do Minecraft, desde que o jogador não perceba diferença.

Todos os mods são sempre registrados; nenhum pode ser desligado por configuração.

## Estrutura

Um projeto Gradle, um jar, um pacote por mod recriado em `src/main/java/com/goodoldtimes/`, mais `core` para o que é comum a todos (metais, energia, utilitários).

| Caminho | Conteúdo |
|---|---|
| `src/main/java/com/goodoldtimes/` | Código do mod, um pacote por mod recriado |
| `src/main/resources/` | Assets, dados e `fabric.mod.json` |
| `docs/` | Objetivo, plano, especificações e decisões |
| `scripts/` | Consulta de API da 26.4, descompilação do modpack, primers |
| `.reference/` | Material de estudo local (fora do git) |

## Documentação

| Preciso de… | Leia |
|---|---|
| Objetivo, situação e decisões tomadas | [`docs/OBJETIVO.md`](docs/OBJETIVO.md) |
| Ordem das execuções e o que já foi feito | [`docs/PLANO-MESTRE.md`](docs/PLANO-MESTRE.md) |
| Inventário do modpack e comportamento de cada mod | [`docs/modpack/README.md`](docs/modpack/README.md) |
| Diferenças de API até a 26.4 | [`docs/fabric-delta/README.md`](docs/fabric-delta/README.md) |
| Decisões de desenho | [`docs/design/`](docs/design/) |
| Vocabulário | [`docs/GLOSSARIO.md`](docs/GLOSSARIO.md) |

A implementação antiga, para Minecraft 1.20.1, está na branch `1.20.1` e serve só como referência de comportamento.

## Material original e licença

O código e os textos deste repositório são escritos do zero e publicados sob [CC0 1.0](LICENSE).

As texturas e os sons vêm dos mods originais e pertencem aos seus autores; a CC0 não se aplica a eles. As texturas do Iron Chests 3.4.2.28 são de cpw, importadas por `tools/import-original-textures.py`. Os jars e o código descompilado do modpack ficam em `.reference/`, fora do git. Como gerar esse material a partir de uma instância do FTB Retro SSP: [`docs/modpack/README.md`](docs/modpack/README.md).
