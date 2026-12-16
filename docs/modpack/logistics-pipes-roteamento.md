# Logistics Pipes: descoberta da rede e tabela de rotas

Fonte: **Logistics Pipes 0.2.5B**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/buildcraft/krapht/` (`routing/PathFinder.java`, `routing/Router.java`, `routing/RouterManager.java`, `logic/LogicSatellite.java`, `logic/LogicCrafting.java`, `CoreRoutedPipe.java`). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Código das regras: pacote `com.goodoldtimes.logisticspipes.routing`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `PathSearch` (a busca), `RouteTable` (as rotas mais curtas) e `RouterNet` (a rede de uma dimensão).

Cada cano logístico é um **roteador**, com um UUID próprio. Os demais canos de itens ("canos comuns") só ligam um roteador a outro.

## Descoberta

Cada roteador procura os roteadores vizinhos: os que ele alcança sem passar por outro cano logístico. A busca sai do próprio cano, em profundidade, e segue pelos canos de itens ligados, na ordem das seis faces (baixo, cima, norte, sul, oeste, leste).

A cada cano em que entra, a busca faz estas verificações, nesta ordem:

1. **Contador.** Há um único contador para a busca inteira, que começa em 100 (`DETECTION_COUNT`). Toda entrada num cano gasta 1, inclusive a que volta a um cano já percorrido. Com o contador esgotado, a entrada não dá em nada.
2. **Comprimento e volta.** Se a lista de canos já percorridos neste caminho tem mais de 50 (`DETECTION_LENGTH`), ou já contém o cano, o caminho termina. É o que encerra um anel de canos comuns.
3. **Cano logístico.** Se não é o de partida, é anotado como vizinho e o caminho termina: nunca se atravessa um cano logístico.
4. **Cano de ferro ou de obsidiana.** O caminho termina ali: esses canos separam redes. A entrada neles já gastou 1 do contador.
5. Nos outros casos, o cano entra na lista do caminho e a busca segue por cada cano ligado a ele.

De cada vizinho encontrado ficam anotados (`Found`):

- a **face do cano de partida** por onde a rota sai;
- a **métrica**: quantos canos o caminho percorreu antes de chegar, contando o de partida (dois canos logísticos encostados: 1);
- a **lista dos canos** do caminho, do de partida ao encontrado, os dois incluídos (usada para mostrar a rota).

Se dois caminhos levam ao mesmo vizinho, fica o de menor métrica; com métricas iguais, fica o primeiro encontrado, ou seja, o da face que vem antes na ordem acima.

A busca é refeita no primeiro tick do cano e depois a cada 20 ticks (`DETECTION_FREQUENCY`). Para espalhar o trabalho, cada roteador tem o seu deslocamento dentro dos 20 ticks: o número de ordem com que entrou na rede (o primeiro é 1), módulo 20.

## Limites medidos

Linha reta com `n` canos comuns entre dois canos logísticos, medida passo a passo com um protótipo da busca original (contador 100, comprimento 50):

| Canos comuns (`n`) | Encontrado | Métrica | Entradas em canos |
|---|---|---|---|
| 0 | sim | 1 | 2 |
| 1 | sim | 2 | 4 |
| 48 | sim | 49 | 98 |
| 49 | sim | 50 | 100 |
| 50 | **não** | - | 102 |

- Cada cano comum da linha custa duas entradas, porque a busca também olha para trás e encontra o cano de onde veio. Por isso os dois limites se esgotam juntos: 49 canos comuns usam exatamente as 100 entradas.
- Ramificações gastam o mesmo contador. Com 10 canos comuns em linha, cada um com um ramo sem saída de 4 canos, o cano logístico do fim (métrica 11) só é encontrado se a busca olhar a linha antes dos ramos; olhando os ramos antes, o contador acaba no caminho. Com 9 canos comuns e os mesmos ramos ele é encontrado nas duas ordens (92 entradas).

## Tabela de rotas

- **Estado de enlace.** O que um roteador encontrou na última busca (vizinho → face de saída e métrica) é o seu estado de enlace. Ele só é publicado quando muda: um vizinho a mais, a menos, outra face ou outra métrica.
- **Versão.** A rede tem um número de versão, que sobe a cada publicação e a cada entrada ou saída de roteador. A tabela de um roteador é calculada quando alguém a consulta e vale até a versão mudar.
- **Rotas mais curtas.** A tabela soma as métricas dos enlaces e fica com o menor total até cada roteador (algoritmo de Dijkstra). Os enlaces valem só no sentido publicado: se A encontrou B mas B não encontrou A, há rota de A para B e não o contrário. Um roteador que ainda não publicou nada pode ser destino, mas não leva a nenhum outro.
- **Face de saída.** A rota guarda a face do roteador de partida que leva ao primeiro roteador do caminho. O próprio roteador está na tabela, com custo 0 e sem face.
- **Ordem "por custo".** Quem procura um destino (para guardar, pedir ou fabricar um item) percorre os roteadores nesta ordem: primeiro o próprio, depois os outros por custo crescente.
- **Empates.** Com custos iguais vem antes quem entrou antes na rede. A mesma regra decide qual de dois caminhos de custo igual é usado: o que passa pelo roteador aprovado primeiro.
- **Roteador que saiu.** Deixa de ser destino e passagem na hora, mesmo que os vizinhos ainda não tenham refeito a busca.
- **Faces roteadas.** As faces de saída dos enlaces do próprio roteador são as que levam a outro cano logístico. As demais (inventários, canos sem saída) são as não roteadas.

## Satélites

- Cada cano satélite tem um número, escolhido pelo jogador; **0 é desligado** e nunca fica ocupado.
- Um número pertence a um satélite só. Trocar de número, escolher 0 ou sair da rede libera o anterior.
- Os botões da tela andam para o **próximo número livre**, para cima ou para baixo, pulando os ocupados. Para baixo nunca passa de 0: do 1 vai para 0.
- O cano de fabricação escolhe entre os satélites que a sua tabela de rotas alcança, em ordem crescente de número.

## Diferenças para o original

- **Estado por dimensão.** O original guarda roteadores, enlaces, versão e satélites em variáveis únicas para o jogo inteiro. Aqui cada dimensão tem a sua rede, só no servidor; o mesmo número de satélite pode existir em duas dimensões.
- **Empates pela ordem de entrada.** No original, a ordem entre custos iguais dependia da ordem interna de uma tabela de dispersão e não era previsível.
- **Só canos carregados.** A busca percorre o que está carregado e não carrega nada. Um cano descarregado sai da rede e volta a entrar quando é carregado, no fim da ordem de entrada.
- **Número de satélite repetido.** O original não conferia o número lido de um mundo salvo e aceitava dois satélites iguais; aqui o segundo é recusado.
- **Deslocamento da busca.** O original desconta 1 do contador de canos a cada cano destruído; aqui o número de ordem nunca é reutilizado. Muda só em que tick cada cano refaz a busca.
- **Canos de teletransporte** de outros mods, que o original seguia quando presentes, não são recriados.
