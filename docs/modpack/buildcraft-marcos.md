# BuildCraft: marcos

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-builders-3.1.5/` (o marco de terreno e o marco de caminho) e `buildcraft-client-A-core-3.1.5/` (a ordem da busca em raio). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.buildcraft.builders`, em Java puro (sem classe do jogo), testado sem abrir o jogo: `Box` (uma caixa de blocos, cantos inclusos), `MarkerLinks` (o grupo de marcos de terreno e a caixa que ele dá) e `PathLinks` (as ligações de um marco de caminho e o caminho que elas formam).

## Marco de terreno

### O bloco

Uma haste fina (0,3 de bloco de largura, 0,65 de comprimento) presa a uma das seis faces de um bloco que segura uma tocha na 1.2.5: um cubo sólido e opaco. Não tem colisão (o jogador atravessa), quebra na hora, dá luz **7** (metade de 15, arredondada para baixo) e um pistão a derruba.

Ao ser posto, fica preso ao bloco da face clicada, se ele segura a haste; senão, ao primeiro vizinho que segura, nesta ordem: oeste, leste, norte, sul, embaixo, em cima. Sem nenhum, não é posto. Quando o bloco que o segura deixa de segurá-lo, o marco cai como item.

O clique roda a ligação (acima, no servidor). Quando um vizinho muda, o marco relê o sinal de redstone, que liga ou desliga as linhas de sinal. Quebrado, desfaz o grupo (§ Quebrar).

Código: `LandMarkBlock` e `LandMarkBlockEntity` (pacote `com.goodoldtimes.buildcraft`), id `good-old-times:land_mark`. A origem salva a própria posição (`origin`) e a de cada marco de eixo (`axisX`, `axisY`, `axisZ`); refaz o grupo no primeiro tique depois de carregar. O cliente recebe a caixa (só da origem, `box`) e os eixos que mostram linha de sinal (`signals`, um bit por eixo).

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

Um marco de eixo que foi substituído (terceiro caso da tabela) não é solto: continua preso ao grupo desfeito, como no original, e recusa ligar-se a marcos em grupo até ser quebrado e posto de novo.

### O que é salvo

Só a origem salva o grupo: a sua posição e a de cada marco de eixo que existe. Ao carregar, a origem refaz o grupo com ela mesma como origem e tenta ligar de novo cada marco de eixo salvo, pelas mesmas regras da tabela acima (um marco que já está em outro grupo recusa; um que não existe mais é pulado). Os outros marcos não salvam nada.

## Marco de caminho

Um marco de caminho tem no máximo **duas ligações**, a primeira e a segunda; com as duas ocupadas ele está **completo**.

### O bloco

A mesma haste do marco de terreno (§ Marco de terreno, O bloco): mesmas faces, mesma ordem de apoio, mesma queda sem apoio, mesma luz, sem colisão. O clique começa a busca (abaixo); a busca avança no servidor, um passo de 1000 posições por tique.

Enquanto a busca corre, o bloco mostra outra textura em todas as faces menos a de cima (que mostra sempre a de busca, como no original); no estado do bloco é `active`, ligado quando a busca começa e desligado quando ela acaba, ou no primeiro tique de um marco carregado (a busca não é salva).

O marco de caminho herda do marco de terreno as linhas de sinal e a área, mas nunca entra num grupo de marcos de terreno (a ligação de eixo só aceita marcos de terreno): com sinal de redstone mostra a linha azul nos três eixos (§ Linhas de sinal), e oferece às máquinas o próprio bloco (§ A área para as máquinas).

Código: `PathMarkBlock` (estende `LandMarkBlock`) e `PathMarkBlockEntity`, id `good-old-times:path_mark`. Cada marco salva as suas duas ligações (`link0`, `link1`) e as refaz no primeiro tique depois de carregar; o cliente recebe as mesmas duas posições para desenhar as linhas, e os eixos com linha de sinal no mesmo `signals` do marco de terreno. A busca em andamento não é salva (no original também não).

### Ligar

Clicar num marco que não está completo começa uma **busca** (um clique durante uma busca não começa outra). A busca percorre o cubo de raio **64** em volta do marco (de -64 a +64 em cada eixo, cantos incluídos) na ordem da distância ao quadrado, da menor para a maior; entre posições à mesma distância, x crescente, depois y crescente, depois z crescente. São **1000 posições por tique**, contando a do próprio marco, que é pulada.

O primeiro marco de caminho encontrado que não está completo e ainda não está ligado a este é ligado a ele, nos dois sentidos (cada um ocupa a sua primeira ligação livre), e a busca acaba. Ela também acaba quando o cubo termina sem achar ninguém (2.146.689 posições: 2147 tiques).

Um marco que fica completo durante a própria busca (outro marco se ligou a ele) ainda liga o que achar: o achado guarda a ligação, este não tem onde guardá-la. Assim no original.

### O caminho

O caminho a partir de um marco anda de marco em marco: de cada um vai para a primeira ligação ainda não visitada, senão para a segunda, e para quando as duas já foram visitadas ou não existem. Partindo de uma ponta, uma fila de marcos sai na ordem em que estão ligados; partindo do meio, só um dos lados é andado.

### Quebrar

Um marco removido desfaz as suas duas ligações: cada vizinho perde a ligação com ele (e fica com uma vaga).

### O que é salvo

Cada marco salva a posição das suas duas ligações. Ao carregar, cada posição salva onde ainda existe um marco de caminho que não esteja já ligado a este é ligada de novo, nos dois sentidos, como na busca. Um vizinho que carrega depois encontra a ligação já feita e não a duplica.

## A área para as máquinas

Uma máquina que usa uma área (a pedreira, o preenchedor, a mesa do arquiteto) pergunta aos seus seis vizinhos, nesta ordem: x+1, x-1, z+1, z-1, y+1, y-1; o primeiro que oferece uma área é o escolhido. Um marco de terreno oferece a caixa do seu grupo, ou o próprio bloco se não estiver em grupo.

Depois de tomar a área, a máquina tira o marco do mundo: todos os marcos do grupo (os de eixo e depois a origem) somem e cada um cai como um item de marco de terreno, uma vez só. Um marco sem grupo não sai do mundo (assim no original).

Um marco de caminho também oferece área: o próprio bloco, como um marco de terreno sem grupo, e também não sai do mundo (no original ele nunca tem grupo, e a remoção só age sobre um grupo). Uma pedreira ao lado dele recebe uma área de um bloco e fica com a caixa padrão (§ Caixa da pedreira, regra 1).

Código: a interface `AreaProvider` (`box()`, `removeFromWorld()` e `AreaProvider.nearby`), implementada por `LandMarkBlockEntity` e `PathMarkBlockEntity`.

## Caixa da pedreira

A pedreira posta ao lado de um marco de terreno usa a área dele (a caixa do grupo, ou o bloco do marco, se ele não estiver em grupo). Regras, nesta ordem (`QuarryArea.fromMarks`):

1. Sem marco, ou com uma área de menos de **3** blocos de largura (x) ou de profundidade (z), a pedreira usa a caixa padrão de 11 x 5 x 11 (`buildcraft-pedreira.md` § Colocação e caixa).
2. Senão, a caixa é a dos marcos, no lugar em que eles estão: a direção em que o jogador olhava ao pôr a pedreira não a move.
3. Uma altura de menos de **5** sobe para 5: o topo passa a ser a base mais 4.

Exemplo: os marcos da seção anterior (x 0 a 10, y 64, z 0 a 7) dão a caixa x 0 a 10, y 64 a 68, z 0 a 7.

## Diferenças

- **As duas ligações do marco de caminho são salvas.** No original, a segunda ligação era gravada por cima da primeira, então cada marco salvava só uma; numa fila, os vizinhos costumavam refazer a que faltava, mas nem sempre. Aqui cada marco salva as duas.
- **Sem entidades.** As linhas (a caixa vermelha, os sinais azuis, as ligações do caminho) são desenhadas a partir do estado sincronizado do bloco, como o contorno da pedreira, não como entidades.
