# BuildCraft: marcos

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-builders-3.1.5/` (o marco de terreno e o marco de caminho) e `buildcraft-client-A-core-3.1.5/` (a ordem da busca em raio). Este documento descreve as regras com as nossas palavras; nada do código, das texturas ou dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.buildcraft.builders`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `Box` (uma caixa de blocos, cantos inclusos), `MarkerLinks` (o grupo de marcos de terreno e a caixa que ele dá) e `PathLinks` (as ligações de um marco de caminho e o caminho que elas formam).

## Marco de terreno

### Ligar

Um marco de terreno clicado procura parceiros nos três eixos (x, y, z), um eixo por vez, nessa ordem. Só procura num eixo quando ainda não está num grupo, ou quando o grupo dele ainda não tem marco nesse eixo.

Num eixo, a busca anda as distâncias de **1 a 63** blocos (o alcance do original é 64, sem contar o próprio marco). Em cada distância olha primeiro o lado **positivo** e depois o **negativo**; para no primeiro marco com que consegue se ligar. Um marco encontrado que recusa a ligação não interrompe a busca: ela continua para mais longe.

A ligação entre o marco clicado e o encontrado, conforme cada um já esteja num grupo:

| Clicado | Encontrado | Resultado |
|---|---|---|
| em grupo | em grupo | recusa |
| sem grupo | sem grupo | nasce um grupo: o clicado é a **origem**, o encontrado é o marco do eixo |
| sem grupo | em grupo | o clicado entra no grupo do encontrado como o marco daquele eixo |
| em grupo | sem grupo | o encontrado entra no grupo do clicado como o marco daquele eixo |

No terceiro caso o clicado ocupa o eixo mesmo que o grupo já tivesse um marco nele: o anterior deixa de contar para a caixa, como no original.

Um marco recém-colocado começa sem grupo (origem vazia).

### A caixa

A caixa do grupo sai da origem e de até três marcos de eixo. Em cada eixo, o intervalo vai da coordenada da origem até a coordenada do marco daquele eixo (na ordem que der); um eixo sem marco fica só com a coordenada da origem. As outras coordenadas do marco de eixo não contam.

Exemplo: marcos em (0, 64, 0), (10, 64, 0) e (0, 64, 7); clicando no primeiro, a caixa vai de x 0 a 10, y 64 a 64, z 0 a 7.

Um marco sem grupo oferece a caixa de um bloco só, na sua posição.

### Linhas de sinal

Com sinal de redstone, um marco mostra, em cada eixo que ainda não tem marco (todos, se não estiver em grupo), uma linha azul de 64 blocos para cada lado, contando o próprio marco (do marco até 63 blocos adiante, e de 63 blocos atrás até o marco). Um eixo com marco não mostra linha.

### Quebrar

Quebrar qualquer marco do grupo desfaz o grupo inteiro: a origem e os marcos de eixo que ainda existem voltam a ficar sem grupo (e reavaliam suas linhas de sinal). O marco quebrado sai do mundo.

### O que é salvo

Só a origem salva o grupo: a sua posição e a de cada marco de eixo que existe. Ao carregar, a origem refaz o grupo com ela mesma como origem e tenta ligar de novo cada marco de eixo salvo, pelas mesmas regras da tabela acima (um marco que já está em outro grupo recusa; um que não existe mais é pulado). Os outros marcos não salvam nada.
