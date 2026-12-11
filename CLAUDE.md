# Good Old Times

Mod Fabric para Minecraft 26.4 que recria mods da era 1.2.5. A implementação antiga (1.20.1, nomes Yarn) está na branch `1.20.1` e serve só como referência de comportamento.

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
