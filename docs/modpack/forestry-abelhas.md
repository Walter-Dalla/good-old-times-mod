# Forestry: abelhas (genes, clima, herança, trabalho, flores e efeitos)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (em `apiculture/genetics/`: `Allele.java`, `AlleleBoolean.java`, `Bee.java`, `Chromosome.java`, `ClimateHelper.java`, `Genome.java`, `MutationEMC.java`, `MutationReqRes.java`, `MutationTimeLimited.java` e `SpeciesTemplates.java`; em `api/apiculture/`: `EnumHumidity.java`, `EnumTemperature.java` e `EnumTolerance.java`; e `config/ConfigureApiculture.java` e `plugins/PluginEE.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.apiculture`, em Java puro (sem classe do jogo), testado sem abrir o jogo.

## Tabelas

Código: `BeeTables`.

As espécies, os alelos, as mutações, as quedas das colmeias e o clima dos biomas são dados, tirados do original por script. Este documento não os repete: a fonte é `BeeTables.java`, que ninguém edita à mão. Para gerar o arquivo de novo, na raiz do repositório:

```bash
python3 -I tools/gen-bee-tables.py           # lê .reference/ e escreve BeeTables.java
python3 -I tools/gen-bee-tables.py --check   # só compara; saída 1 se o arquivo for outro
```

A ferramenta roda `tools/extract/forestry-bees.py` e para em qualquer linha, chave ou item que não conhece. A build não a usa.

| O quê | Quantos |
|---|---|
| Espécies | 32: 10 dominantes, 27 secretas, 25 contadas no total do apicultor, 10 com brilho |
| Alelos, fora as espécies | 66, dos quais 24 dominantes |
| Mutações | 45: 37 podem acontecer, 8 não |
| Mutações presas a biomas | 12 |
| Mutações presas a uma data | 1 |
| Colmeias | 6 |
| Biomas da 1.2.5 com clima | 23 |

Quatro pares de pais têm dois resultados possíveis:

| Pais | Resultados (chance em 100) | No original |
|---|---|---|
| `forest` e `meadows` | `common` 15, `leporine` 10 | `SpeciesTemplates.java:11` e `52-60` |
| `modest` e `wintry` | `common` 15, `darkened` 100 (ainda não acontece) | `SpeciesTemplates.java:16` e `PluginEE.java:52-61` |
| `common` e `cultivated` | `noble` 8, `diligent` 8 | `SpeciesTemplates.java:26` e `29` |
| `modest` e `sinister` | `fiendish` 25, `frugal` 8 | `SpeciesTemplates.java:38` e `41` |

## Genes

Código: `Genome`.

Uma abelha tem 13 genes, sempre nesta ordem: espécie, velocidade, duração da vida, fertilidade, tolerância de temperatura, hábito noturno, tolerância de umidade, voo na chuva, vida em caverna, flor, polinização, território e efeito. O original reserva mais uma posição, a da umidade, que ele mesmo esvazia ao ler a abelha (`Genome.java:39-40`); ela não existe aqui.

Cada gene é um **par ordenado** de alelos, o primário e o secundário. Só um dos dois vale, o **ativo** (`Chromosome.java:48-54`):

1. o primário, se é dominante;
2. senão o secundário, se é dominante;
3. senão o primário.

O outro é o inativo. Como a ordem decide os empates, ela faz parte do que é salvo: o genoma se guarda como 26 ids de alelo, primário e secundário de cada gene. Um id desconhecido, um alelo de outro gene ou um número diferente de 26 é recusado.

Exemplo: `speed_norm` (recessivo) com `speed_slowest` (dominante) dá a velocidade do segundo, em qualquer ordem. Dois recessivos dão a velocidade do primeiro.

**A dominância não segue regra.** Cada alelo tem a sua (`Allele.java:164-229`): entre as velocidades, por exemplo, a normal é recessiva e a rápida é dominante. Nunca se deduz do tipo nem do valor.

**"Sim" e "não" são os dois recessivos** (`AlleleBoolean.java:5-13`). Nos três genes de sim ou não (noturno, voo na chuva e caverna) vale sempre o primário.

## Clima

Código: `ClimateRule`.

Todo bioma tem uma temperatura e uma umidade, e a abelha só trabalha se as duas servem (`Bee.java:202`).

- Temperatura, da mais fria à mais quente: gelada, fria, normal, morna, quente, infernal.
- Umidade, da mais seca à mais úmida: árida, normal, úmida.

A espécie **ativa** traz os seus níveis, e os dois alelos ativos de tolerância os alargam: para cima, para baixo ou para os dois lados, por um número de graus. Os níveis vizinhos alcançados passam a servir também. Nas pontas da escala, não há para onde alargar.

Exceções do original, mantidas:

- **Só alguns graus contam.** Na temperatura, só os graus 1 e 2 (`ClimateHelper.java:43-103`); na umidade, só o grau 1 (`ClimateHelper.java:12-34`). Os maiores, que existem como alelos, valem **nenhuma** tolerância (`ClimateHelper.java:35-36` e `104-105`). Uma tolerância de umidade de grau 2 é pior que uma de grau 1.
- **Um passo abaixo de gelada é normal.** A escala do original tem um nível sem nome antes de gelada, e a lista de biomas dele é a dos normais (`EnumTemperature.java:6` e `21-35`). Uma espécie gelada com tolerância para baixo trabalha, então, nos biomas gelados e nos normais, mas não nos frios. Uma espécie fria com dois graus para baixo ganha os normais do mesmo jeito.
- **Isso não acontece na umidade**, cuja escala começa em árida (`EnumHumidity.java:6-8`).
- **Taiga e End são frios** (`ConfigureApiculture.java:49-51`), e a ilha de cogumelos é normal (`ConfigureApiculture.java:61-62`). A umidade de todos eles é normal (`ConfigureApiculture.java:72-74` e `84-85`).

Um bioma sem nível não serve a nenhuma abelha.

## O que não se alcança

A partir das colmeias e da abelha `steadfast` das masmorras, cruzando:

| Contando | Espécies alcançadas |
|---|---|
| só o que acontece em qualquer dia | 25, as mesmas do total do apicultor |
| também a data da `leporine` | 26 |
| também o Equivalent Exchange 2, como no original | 29 |

**A `leporine`** nasce de `meadows` com `forest`, só de 6 a 15 de abril, os dois dias incluídos, pela data do computador (`SpeciesTemplates.java:52-60`, `MutationTimeLimited.java`). Decisão do dono, 2026-12-22: fica assim.

**`vindictive`, `vengeful` e `avenging`** existem, mas nada as produz, nem no original. As cinco mutações que dariam a `vindictive` só são registradas quando uma conferência do ambiente falha (`SpeciesTemplates.java:480-485`), e ela nunca falha (`ClimateHelper.java:109`). As outras duas dependem dela.

**`darkened`, `reddened` e `omega`** existem, mas as suas três mutações esperam os relés do Equivalent Exchange 2 (P-040). Estão em `BeeTables`, marcadas como não registradas, com o que vão pedir. Os blocos estão em `PluginEE.java:36-37`, os relés em `38-41` e as três mutações, com o custo de cada uma, em `52-61`, `62-71` e `72-83`. O bloco é conferido em `MutationReqRes.java:26-28`, o relé em `MutationEMC.java:35-64`, e o fator 80 está em `MutationEMC.java:53` e `57`:

| Resultado | Pais | Bloco embaixo do apiário (`eeStone`) | Relé encostado num dos quatro lados | Carga que o relé precisa ter, e perde |
|---|---|---|---|---|
| `darkened` | `modest` e `wintry` | metadado 8 | nível 2 | 139.264 × 80 = 11.141.120 |
| `reddened` | `darkened` e `tropical` | metadado 9 | nível 3 | 466.944 × 80 = 37.355.520 |
| `omega` | `darkened` e `reddened` | metadado 9 | nível 3 | 933.888 × 80 = 74.711.040 |

A `omega` pede ainda um bioma: o Nether ou o deserto (`PluginEE.java:82-83`). A chance das três é 100 em 100 (`PluginEE.java:56`, `66` e `76`). O produto especial delas pede o mesmo bloco embaixo do apiário (`PluginEE.java:47-51`), e por isso também espera.

## Herança e mutação

Código: `BreedingRule`. Linhas de `Bee.java`, quando não há outro arquivo.

A rainha morre e deixa **uma princesa** (`403-405`) e **tantos zangões quanto a sua fertilidade ativa**, no mínimo um (`408-432`). O modo do pack é o normal: a chance é a da tabela e a fertilidade não é sorteada (`base.conf:39`, em `original/config/forestry/`; `Mutation.java:75-82`; `Bee.java:415-419`).

Cada filhote é feito à parte, do zero (`435-455`):

1. **Sorteia a mutação do lado da rainha** e depois a do lado do par, cada uma com o seu sorteio.
2. O lado que muta não dá mais nada do pai: **vira o modelo puro da espécie nova**, nos 13 genes. O outro lado segue como estava.
3. **Gene a gene**, sorteia um dos dois alelos de cada lado e depois qual dos dois fica como primário (`483-499`).

**Como a mutação é sorteada** (`458-480`):

1. Um cara ou coroa escolhe o cruzamento: a espécie **primária** de um lado com a **secundária** do outro, ou o contrário. Conta a posição no par, não quem está ativo.
2. As mutações registradas são embaralhadas. Vale a primeira que serve aos dois pais, em qualquer ordem, e passa na sua chance em 100. Quando um par tem dois resultados, cada um faz o seu sorteio, na ordem do embaralhamento.
3. A mutação que sai é avisada pelo id, para o registro de descobertas.

**Condições:**

- **Bioma** (`Mutation.java:71-73`): as 12 mutações presas a biomas comparam a **identidade** do bioma, nunca o clima. Floresta e planície têm o mesmo clima, e uma não vale pela outra. A regra só conhece os seis nomes da 1.2.5 que as mutações citam (`BreedingRule.BIOMES_125`): `hell`, `forest`, `forest_hills`, `desert`, `desert_hills` e `plains`. Os biomas de hoje que respondem por cada um são as tags `good-old-times:bee_biome/<nome>`, em `forestry-colmeias.md`.
- **Data** (`MutationTimeLimited.java:31-41`): a `leporine` vale de 6 a 15 de abril, os dois dias incluídos.
- Nenhuma mutação pede dia ou noite, embora o original saiba conferir isso.

**Primária e secundária têm dois sentidos no original.** Na mutação, são as posições do par. Em todo o resto (clima, produtos, nome e dica do item), `getPrimary` e `getSecondary` devolvem a espécie **ativa** e a **inativa** (`Genome.java:80-87`); neste documento, fora desta seção, é sempre assim que se diz.

## Trabalho, produtos e vida

## Flores

## Efeitos

## Diferenças

Todas são decisões do dono de 2026-12-22.

- **Chuva no Nether e no End:** as abelhas nunca param por chuva ali. No original, se chovia no mundo normal quando a dimensão carregava, a chuva ficava presa nela.
- **Biomas sem chuva:** todo bioma em que não chove nem neva dispensa a conferência da chuva. No original, só o deserto e as colinas dele (`Bee.java:189`).
- **Biomas novos:** os que não existiam na 1.2.5 recebem o clima mais próximo. No original, bioma fora da lista ficava sem abelhas.
- **Flores novas:** a flor comum aceita todas as flores pequenas do jogo atual, mas as abelhas continuam plantando só papoula e dente-de-leão. No original, só essas duas serviam.
- **Céu do Nether:** conta sempre como aberto. No original, um bloco opaco posto acima do apiário depois do terreno (pedra luminosa, fortaleza, teto do jogador) parava as abelhas.
