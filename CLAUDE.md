# Good Old Times

Mod Fabric para Minecraft 26.4 que recria mods da era 1.2.5. A implementação antiga (1.20.1, nomes Yarn) está na branch `1.20.1` e serve só como referência de comportamento.

Objetivo, mods a recriar, situação de cada um e decisões já tomadas: `docs/OBJETIVO.md`. Leia antes de planejar ou implementar.

## Regras de base

1. **Fidelidade ao comportamento, não ao código.** O alvo é reproduzir o máximo possível do que os mods da 1.2.5 fazem: valores, regras, receitas, progressão, sensação de jogo. O código original não é copiado nem traduzido linha a linha; ele é lido em `.reference/ftb-retro/decompiled-named/` como especificação. Ver `docs/modpack/README.md`.
2. **Versão de referência é a do modpack.** Quando um mod tem versões posteriores com comportamento diferente (o IndustrialCraft 2 atual, por exemplo), vale a versão do FTB Retro SSP.
3. **Técnica moderna por dentro, quando não muda o comportamento.** A implementação usa os mecanismos atuais do Fabric e do Minecraft no lugar dos de 2012. Se um mecanismo moderno alterar o que o jogador percebe, a decisão é do dono do projeto: pare e pergunte.

## APIs do Minecraft e do Fabric

O conhecimento de treinamento do modelo para na 26.1/26.2; o mod é escrito na 26.4.

- Antes de escrever código que use API do Minecraft ou do Fabric, leia `docs/fabric-delta/README.md` e o arquivo da área em questão.
- Não escreva chamada de API de memória. Confira a assinatura real com `scripts/mc-api.sh show <Classe> [regex]`; `ABSENT` significa que a classe não existe nesta versão.
- Erro de compilação ou de execução ligado a API: procure primeiro em `docs/fabric-delta/`, depois em `.reference/primers/` (se faltar, `scripts/fetch-primers.sh`), e só então na internet.
- Ao descobrir uma diferença que não está documentada, acrescente-a em `docs/fabric-delta/` no mesmo commit da correção.

## Comandos

O Java 25 não está no `PATH`; prefixe os comandos do Gradle:

```bash
export JAVA_HOME=~/.jdks/jdk-25.0.5.1+2 && ./gradlew build
export JAVA_HOME=~/.jdks/jdk-25.0.5.1+2 && ./gradlew runClient
```
