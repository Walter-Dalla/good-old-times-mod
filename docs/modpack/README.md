# Modpack de origem: FTB Retro SSP (Minecraft 1.2.5)

O objetivo do projeto é recriar no Minecraft 26.4 o comportamento do modpack **Feed The Beast Retro SSP** (versão 3, Minecraft 1.2.5, Forge 3.3.8.153). Este documento registra o que há no modpack e como o material de estudo é gerado.

## Regra de uso do material original

Os mods originais são obras de terceiros, a maioria sem licença aberta.

- Os jars, o código descompilado, as texturas, os sons e os arquivos de configuração e de idioma originais ficam em `.reference/ftb-retro/`, que o git ignora. Dali entram no repositório só as texturas e os sons (abaixo).
- O código descompilado serve para entender **comportamento**: valores, regras, algoritmos. O código do mod é escrito do zero para a 26.4, sem copiar trechos.
- **Texturas (sprites) e sons originais são reutilizados**, por decisão do dono do projeto em 2026-12-13: copiados do jar do mod para `src/main/resources/assets/good-old-times/`, adaptados só no que o formato da 26.4 exige (recorte do atlas da 1.2.5 em arquivos por bloco e item, conversão de formato). Uma textura desenhada para este projeto vale enquanto o original não a substitui. Os dois modelos 3D das portas do RedPower (`arraycells.obj` e `busxcvr.obj`) também são reaproveitados, convertidos por `tools/extract/redpower-gate-models.py`, por decisão do dono de 2026-12-25.
- Código e textos (arquivos de idioma, descrições) continuam proibidos de copiar: são escritos por nós.

Histórico, anterior à regra de 2026-12-13: os arquivos de som dos itens elétricos do IndustrialCraft 2 (pasta `src/main/resources/assets/good-old-times/sounds/ic2/`) são os originais, copiados por decisão do dono do projeto em 2026-12-12. Entram aí também os sons da furadeira, do sabre nano, do traje quântico e da bateria, que o código da 1.95b nunca tocava e que este mod toca por escolha do dono (um desvio conhecido do silêncio do original). Na mesma pasta e pela mesma regra, por decisão do dono de 2026-12-12, os arquivos de som das máquinas, dos geradores e dos aparelhos do IC2 também são os originais, e só entram os que o código da 1.95b toca para eles: os que ele nunca toca (como `IronFurnaceOp`, `ElectrolyzerLoop`, os do forno de indução, a partida e a parada do forno elétrico e `MachineOverload`) não são copiados, e o forno de ferro, o forno de indução e o eletrolisador ficam em silêncio, como no original. Com a regra de 2026-12-13 isso deixa de ser exceção; o que segue valendo é a escolha de quais sons tocam e quando.

## Como gerar o material de estudo

```bash
export JAVA_HOME=~/.jdks/jdk-25.0.5.1+2
scripts/decompile-modpack.sh "<pasta da instância no Prism Launcher>"
python3 -I scripts/remap-modpack.py
```

Nesta máquina a instância está em `/mnt/c/Users/walter/AppData/Roaming/PrismLauncher/instances/Feed The Beast Retro SSP`. O Minecraft 1.2.5 puro vem da pasta `libraries/` do mesmo Prism; o script aplica sobre ele o Forge da instância e para com erro se não achar o Forge.

A instância do CurseForge (`FTB Retro SSP`), usada até 2026-12-15, não serve de fonte: o `forge-3.3.8.153.jar` dela é o Minecraft puro. Até essa data, `minecraft-1.2.5-forge` em `decompiled-named/` mostrava o jogo sem o Forge, que altera 124 classes dele. Os mods são os mesmos, byte a byte, nas duas instâncias. Número de linha de classe do Minecraft citado antes de 2026-12-16 pode estar deslocado; os dos mods continuam valendo.

| Pasta em `.reference/ftb-retro/` | Conteúdo |
|---|---|
| `original/` | Cópia dos jars (`mods/`, `jarmods/`, `minecraft/`: `minecraft-1.2.5-vanilla.jar` é o jogo puro e `minecraft-1.2.5-forge.jar`, o jogo com o Forge) e das configurações (`config/`, `redpower/`, `buildcraft/`, `resources/`, `mod_EE.props`) |
| `decompiled/` | Descompilação direta: nomes do mod legíveis, nomes do Minecraft ofuscados (`aan`, `yw`...) |
| `decompiled-named/` | Descompilação após traduzir os nomes do Minecraft com os mapeamentos Feather do Ornithe para a 1.2.5. **É a versão para ler.** |
| `remapped/` | Jars com os nomes traduzidos |
| `logs/` | Saída do descompilador por mod |

Ferramentas, baixadas para `.reference/tools/`: Vineflower 1.12.0 (descompilador), tiny-remapper 0.15.0 e Feather `1.2.5+build.2`.

Resultado em 2026-12-16: 34 unidades descompiladas sem falha; 32 de 33 traduzidas. A exceção é o NotEnoughItems, que sobrescreve classes do próprio Minecraft e falha na tradução; ele só existe em `decompiled/` e não precisa ser recriado.

Nomes do Minecraft em `decompiled-named/` seguem o Feather, não o MCP da época nem os nomes da Mojang de hoje. Quando um mod já tinha um método com o mesmo nome do traduzido, o método do Minecraft recebe o sufixo `_mc` (exemplo: `tick_mc`).

## Inventário

Arquivos Java por unidade, contados na descompilação direta.

### Tecnologia e energia

| Mod | Versão | Arquivos | Papel |
|---|---|---|---|
| IndustrialCraft 2 | 1.95b | 336 | Energia EU, máquinas, cabos, reator, ferramentas elétricas, plantações |
| Advanced Machines | 4.1 | 17 | Três máquinas avançadas para o IC2 |
| Compact Solars | 2.3.2.10 | 40 | Painéis solares compactos para o IC2 |
| BuildCraft core | 3.1.5 | 127 | Base, energia MJ, API |
| BuildCraft builders | 3.1.5 | 34 | Construtor, preenchedor, plantas |
| BuildCraft energy | 3.1.5 | 31 | Motores, óleo, combustível |
| BuildCraft factory | 3.1.5 | 34 | Pedreira, bomba, tanque, mesa automática |
| BuildCraft transport | 3.1.5 | 64 | Tubos |
| BuildCraft silicon | 3.1.5 | 7 | Lasers, mesa de montagem |
| Logistics Pipes | 0.2.5B | 231 | Rede logística sobre os canos |
| Forestry | 1.4.4.5-FTB | 500 | Fazendas, abelhas, motores, mochilas |

### RedPower 2 (pr5b2)

| Módulo | Arquivos | Papel |
|---|---|---|
| Core | 95 | Base, microblocos, multipartes |
| Wiring | 11 | Fios de redstone, cabos agrupados |
| Logic | 40 | Portas lógicas |
| Machine | 89 | Tubos pneumáticos, máquinas, molduras, energia blutricity |
| Lighting | 5 | Lâmpadas |
| World | 32 | Minérios, plantas, ferramentas |
| Control | 25 | Computador e periféricos |

### Magia, armazenamento e utilidades

| Mod | Versão | Arquivos | Papel |
|---|---|---|---|
| Equivalent Exchange 2 | 1.4.6.7 | 180 | Transmutação por EMC, itens de poder |
| EnderStorage | 1.1.1 | 14 | Baús ligados por cor |
| Iron Chests | 3.4.2.28 | 20 | Baús maiores |
| Wireless Redstone CBE (core, addons, RedPower) | 1.2.2 | 73 | Redstone sem fio |
| Portal Gun | — | 49 | Arma de portais, torretas |
| MusicBox | — | 5 | Caixa de música |
| Inventory Tweaks | 1.41b | 33 | Organização de inventário (cliente) |
| NotEnoughItems + CodeChickenCore | 1.2.2.4 / 0.5.3 | 97 | Visualizador de receitas (cliente) |
| NEI RedPower Plugin | 1.2.2.3 | 5 | Integração do NEI |
| YUNoMakeGoodMap | — | 1 | Geração de mundo vazio para os mapas do FTB |
| Timer | — | 1 | Utilitário |

### Base

| Unidade | Arquivos |
|---|---|
| Minecraft 1.2.5 original | 1109 |
| Minecraft 1.2.5 com Forge 3.3.8.153 | 1248 |

Na 26.4, Inventory Tweaks, NEI e o gerador de mapa vazio não precisam ser recriados: há equivalentes modernos ou recursos do próprio jogo.

## Configurações extraídas

57 arquivos em `original/config/`, `original/redpower/` e `original/buildcraft/`, mais `mod_EE.props`.

A maior parte das chaves são ids numéricos de bloco e item, que não existem mais (a 26.4 usa identificadores com nome). O que importa para a recriação:

### Valores de jogo

| Mod | Arquivo | Configuração | Valor |
|---|---|---|---|
| IC2 | `config/IC2.cfg` | Energia base do gerador | 10 |
| IC2 | | Energia do geotérmico | 20 |
| IC2 | | Energia do nuclear | 10 |
| IC2 | | Fator do solar, do hídrico e do eólico | 100 |
| IC2 | | Potência da explosão da bomba nuclear | 35.0 |
| IC2 | | Potência máxima da explosão do reator | 45.0 |
| IC2 | | Geração de cobre, estanho, urânio e seringueira | ligada |
| IC2 | | Minerador aceita cristal lapotron | desligado |
| IC2 | | Receitas de balde, moeda, pó de glowstone, pólvora, bomba nuclear e trilho | ligadas |
| IC2 | | Minérios valiosos (id:valor) | 14:3, 15:4, 16:1, 21:3, 56:5, 73:3 |
| Compact Solars | `config/IC2CompactSolars.cfg` | Fator de escala | 1 |
| EE2 | `mod_EE.props` | Fator das máquinas | 16 |
| BuildCraft | `buildcraft/config/buildcraft.cfg` | Máximo de itens por tubo | 100 |
| BuildCraft | | Agrupamento de itens | 32 |
| BuildCraft | | Mineração e alteração do mundo | ligadas |
| Logistics Pipes | `buildcraft/config/LogisticsPipes.cfg` | Detecção: contagem / frequência / comprimento | 100 / 20 / 50 |
| RedPower | `redpower/redpower.cfg` | Geração de cobre, prata e estanho | ligada |
| RedPower | | Tamanho máximo de ligação de moldura | 1000 |
| Forestry | `config/forestry/base.conf` | Geração de apatita e colmeias | ligada |
| Forestry | | Geração de cobre e estanho | desligada (vêm do IC2 e do RedPower) |
| Forestry | | Receita de bronze | desligada |
| Forestry | | Blocos olhados por passo de trabalho, colhedor / plantador | 200 / 10 |
| Wireless Redstone | `config/WirelessRedstone.cfg` | Alcance / tempo limite | 10 / 60 |

Os valores do IC2 marcados como "energia" são os da configuração; a unidade e a fórmula exatas de cada gerador estão no código e ainda não foram lidas.

### Nomes de itens

- `config/IC2.lang`: 277 entradas.
- `redpower/redpower.lang`: 2221 entradas (a maioria são combinações de microblocos).
- `config/itemdescriptions/templates/forestry.csv`: descrições de itens do Forestry.

### O que não está nas configurações

Receitas, tempos de processamento, consumo e armazenamento de energia, tabelas de EMC do EE2 e genética das abelhas estão no código, não nos arquivos de configuração. Serão extraídos de `decompiled-named/` mod a mod, em documentos de comportamento dentro de `docs/modpack/`.
