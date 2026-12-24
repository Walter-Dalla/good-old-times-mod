# Portal Gun: onde e como os portais abrem

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (o projétil, o bloco do portal e a sua entidade de bloco). Este documento descreve as regras com as nossas palavras; nada do código original foi copiado. A arma, o projétil e as cores estão em `docs/modpack/portal-gun.md`.

Código: as regras sem classes do jogo ficam em `com.goodoldtimes.portalgun.rule`: onde o portal abre, se a superfície serve e se ele continua de pé (`PlacementRule`), a chave do par (`ChannelKey`), a ligação entre o azul e o laranja (`LinkRule`), o que a arma agarra (`GrabRule`), o portal lunar (`MoonRule`) e o criador de portais (`SpawnerRule`).

Fica de fora aqui o gel de conversão, que no original vinha de outro mod (o das gels).

Faces numeradas como na 1.2.5 e como `Direction.get3DDataValue()` hoje: 0 baixo, 1 cima, 2 norte (−z), 3 sul (+z), 4 oeste (−x), 5 leste (+x).

## Onde abre

Regra em `PlacementRule.yawDir`, `PlacementRule.inWorld` e `PlacementRule.attempts`.

Um portal ocupa duas células vizinhas, cada uma com o seu plano (`PortalPlane`: conjunto, tipo, topo). A **primeira célula** é sempre a que fica na frente da face atingida pelo projétil.

- **Altura.** Um acerto abaixo do fundo do mundo, ou na face de baixo de um bloco do fundo, não tenta nada. O original usava a altura 0, que era o fundo de todo mundo na 1.2.5; aqui vale o fundo da dimensão (−64 no mundo comum).
- **Conjunto.** Face de baixo atingida = portal no teto (conjunto 0); face de cima = portal no chão (conjunto 1); qualquer face lateral = portal na parede (conjunto 2).
- **Tipo na parede**, pela face atingida: face sul (3) dá o tipo 1 (virado para +z), oeste (4) o tipo 2 (−x), norte (2) o tipo 3 (−z), leste (5) o tipo 4 (+x).
- **Direção do voo** (só para chão e teto). A rotação horizontal do projétil (convenção da 1.2.5: voo para +z = 0°, para +x = 90°) somada a 180, vezes 4, dividida por 360, menos meio, arredondada para baixo, e os dois bits de baixo: dá 1 para um voo rumo a +z, 2 rumo a +x, 3 rumo a −z e 0 rumo a −x. As divisas caem nas diagonais: a 45° exatos já é 2, a 44,9° ainda é 1; a −45° é 1, a −45,1° já é 0.
- **Tipo no chão e no teto**, pela direção do voo: 0 dá o tipo 4, 1 o tipo 3, 2 o tipo 2, 3 o tipo 1 (o eixo comprido do portal segue o voo).
- **Duas tentativas**, nesta ordem:
  - **Parede.** A: a primeira célula é a de cima (topo) e a de baixo dela completa o portal. B: a primeira célula é a de baixo e a de cima dela é o topo.
  - **Chão ou teto.** A segunda célula fica um passo à frente no sentido do voo (direção 0: x − 1; 1: z + 1; 2: x + 1; 3: z − 1). A: a primeira célula não é o topo e a da frente é. B: a célula um passo atrás da primeira, sem topo, e a primeira como topo.
- **Exemplo.** Um voo rumo a +z que acerta a face de cima do bloco (10, 64, 10) tenta (10, 65, 10) com (10, 65, 11) e depois (10, 65, 10) com (10, 65, 9), ambas do tipo 3. A face norte do mesmo bloco tenta (10, 64, 9) como topo com (10, 63, 9) e depois (10, 64, 9) com (10, 65, 9) como topo, ambas do tipo 3.
- **Plantas.** O projétil só para em blocos com forma de colisão. Trepadeira, grama baixa, samambaia e arbusto seco não o param: ele acerta o bloco atrás, e o portal toma o lugar da planta, que conta como célula livre. O original tem uma exceção que recusaria o portal nessas plantas, mas o seu projétil nunca chega a ela.

## Superfície válida

Regra em `PlacementRule.valid`, `PlacementRule.place` e `PlacementRule.stays`; o jogo responde às perguntas da regra pela interface `PlacementRule.Cells`.

- **Célula válida** para a face atingida: a célula está livre (ar, fogo ou um bloco que se substitui ao colocar outro), não tem água nem lava, e o bloco atrás dela (o vizinho do lado do bloco atingido) é sólido naquela face ou é pedra luminosa; folhas nunca servem, mesmo quando sólidas.
- **Sólido numa face**, como a 1.2.5 entendia: qualquer cubo inteiro opaco, em todas as faces; a laje de cima só na face de cima e a laje dupla em todas; o solo arado nas quatro faces laterais (não em cima nem em baixo); a escada na face das costas, e a escada de ponta-cabeça também na face de cima. Vidro não é opaco e não serve; a pedra luminosa (que também não é opaca) é a exceção explícita.
- **Pedestal da arma.** Uma célula de chão não serve quando há um pedestal de pé a menos de 0,4 bloco do ponto no centro da base dela. Teto e parede não olham o pedestal.
- **Apoio lido um bloco abaixo.** Alguns blocos passam a pergunta do apoio para o que está debaixo deles (no original, só o ponto de controle): quando o bloco atrás da célula é um deles, vale o bloco logo abaixo dele, uma vez só. São os da etiqueta `good-old-times:portal_support_below`.
- **Ordem ao abrir.** A regra confere a primeira célula, depois a segunda da tentativa A e, se esta falha, a segunda da tentativa B. Se a primeira célula falha, nada mais é conferido e nada abre.
- **Portal já aberto numa célula conferida.** Se é da mesma cor do projétil ou de outra chave (outro canal, ou o `self` de outro jogador), ele fecha e a célula conta como livre. Se é da mesma chave e da outra cor, ele fica e a célula não serve. Um portal fechado assim continua fechado mesmo quando o novo não consegue abrir; um portal que ocupa duas células conferidas fecha uma vez só.
- **Continua de pé** (conferido quando um vizinho muda, § Quando fecha): no teto, o bloco de cima é um cubo sólido; no chão, o bloco de baixo é um cubo opaco; na parede, as mesmas condições da célula válida para a sua face, sem exigir a célula livre (ela é o próprio portal).
- A lista de blocos permitidos ou proibidos para portais está desligada no modpack (`portalWhitelist = 0`, lista vazia) e não foi recriada.

## Ligação

Regra em `LinkRule`, com a chave `ChannelKey`.

- **Chave do par.** Cada portal pertence a uma chave: o canal da arma e, só no canal `self`, o nome do jogador. Os canais `def`, `coop_a` e `coop_b` têm um par por dimensão, comum a todos os jogadores; `self` tem um par por jogador. No original a chave era o "dono" gravado no portal, comparado sem diferenciar maiúsculas; hoje dois jogadores não podem ter nomes que só diferem nisso, então a comparação exata dá o mesmo resultado.
- **Um portal por chave e cor.** Quando um portal abre, o anterior da mesma chave e da mesma cor (se houver, e se for outro) fecha.
- **Ligação.** O portal novo fica ligado ao da outra cor da mesma chave, se ele estiver aberto; os dois passam a se apontar. Só a célula que não é o topo guarda a ligação; a de topo a consulta pela sua par.
- **Fechar** um portal desfaz a ligação: o da outra cor fica aberto, sem par, até outro abrir.
- **Reinício** da arma fecha os dois portais da chave dela.
- **Máscara** de uma chave: 1 quando o azul está aberto, 2 quando o laranja está (3 com os dois). Diz, num número só, quais portais da chave existem.
- O estado (cada portal aberto com a sua chave e cor) é gravado com o mundo, para reabrir as ligações ao carregar.

## Quando fecha

Um portal aberto fecha inteiro (as duas células) quando:

- **A outra célula some** ou deixa de ser a sua par.
- **O apoio falha**, conferido quando um bloco vizinho muda: no teto, o bloco de cima deixa de ser um cubo sólido; no chão, o bloco de baixo deixa de ser um cubo opaco; na parede, a célula deixa de ser válida para a sua face (§ Superfície válida, sem exigir célula livre). No chão a conferência pede mais do que a abertura: sobre pedra luminosa, laje de cima ou um bloco que passa o apoio para o de baixo, o portal abre e fecha na primeira mudança de um vizinho. A própria abertura não conta como mudança.
- **Um portal novo da mesma chave e da mesma cor abre** em outro lugar: o antigo é trocado (§ Ligação).
- **Um projétil o atinge** ao abrir outro portal por cima dele, se é da mesma cor que o projétil ou de outra chave (§ Superfície válida).
- **A arma reinicia** a sua chave: os dois portais da chave fecham.

Ao fechar, toca o som de portal se desfazendo no centro da célula (volume 0,15) e o portal ligado a ele fica sem ligação.

Diferenças em relação ao original:

- **Célula removida por qualquer meio** (explosão, água que entra, pistão, comando) fecha o portal na hora, pelo gancho de remoção do bloco. No original a célula removida desfazia a ligação e a outra fechava só quando notava o vizinho sumir; o resultado para o jogador é o mesmo.
- **Bloco de portal sem dados** (posto por comando) some no primeiro tique do servidor, como no original.
- **Areia vermelha** também cai, além da areia e do cascalho: na 1.2.5 ela não existia, e hoje é areia. No original a queda só acontecia no jogo de um jogador; aqui ela acontece no servidor, para todos.

## Bloco do portal

- Não tem forma de colisão, não é um cubo, não dá item ao ser quebrado e é desenhado por um desenhista próprio (não pelo modelo de bloco).
- Brilha com luz 11 (três quartos de 15, arredondado para baixo).
- Areia ou cascalho logo acima de um portal que abre, ou de um portal cujo vizinho muda, começam a cair.

## Agarrar

Regra em `GrabRule`. A tecla de agarrar alterna: sem nada preso, tenta pegar o que o jogador olha; com algo preso, solta.

- **Alcance.** 4 blocos a partir dos olhos: a entidade mais próxima na linha do olhar, se não houver um bloco antes dela; senão o bloco.
- **Opções do modpack**, constantes da regra: `grabEntityMode = 0`, `grabBlockWhitelist = 1` com `grabBlockListIDs` vazia e `grabBlockMode = 1`. O modo 0 não é nenhum dos três modos e a lista vazia não permite bloco algum; no jogo, portanto, a tecla só pega um **bloco agarrado** que já está solto no ar (por exemplo, puxado por um portal lunar). A regra inteira está escrita e testada com os outros valores.
- **Entidades.** Nunca: o veículo do próprio jogador, o pedestal da arma, a esfera de energia, um quadro e a torreta elástica. Sempre: um bloco agarrado. O resto depende do modo: 1 pega qualquer entidade; 2 pega seres vivos (o rádio e as torretas contam como vivos) e cubos; 3 pega cubos e torretas.
- **Arma na mão.** É preciso ter a arma de portais na mão para pegar e para continuar segurando, exceto um cubo ou o rádio.
- **Blocos** (só com a arma na mão). Nunca a rocha matriz nem um bloco deste mod. O bloco precisa ser um cubo inteiro opaco, ou vidro, pedra luminosa, bolo ou dinamite. Com a lista de permitidos ligada, só um bloco da lista; desligada, a lista passa a ser a dos proibidos. O jogador também precisa poder quebrar aquele bloco: fora de área protegida, num modo de jogo que constrói ali e, para os blocos de comando e parecidos, com permissão para usá-los (o original, sem multijogador, não perguntava). Uma recusa toca o som de falha.
- **Enquanto está preso**, a coisa flutua até um ponto 3 blocos à frente dos olhos, na direção do olhar. A mais de 3 blocos desse ponto, ela salta primeiro para os olhos do jogador. A velocidade é trocada (não somada) por uma fração da distância entre o centro da sua caixa e o ponto, e a distância de queda é zerada. A posição do jogador na 1.2.5 fica na altura dos olhos, não dos pés.
- **Soltar e lançar.** Tiro azul com algo preso não dispara: solta e empurra, 0,2 para longe do jogador na horizontal e 0,2 para cima. Um ser vivo (o rádio e as torretas também) só é solto, sem empurrão. Com menos de 0,01 bloco de distância horizontal, a direção do empurrão é sorteada. Tiro laranja só solta. A tecla de zoom solta e também liga ou desliga o zoom.

Diferenças em relação ao original:

- **Passo do movimento.** O original refazia a velocidade a cada quadro desenhado, multiplicando a distância pela fração do tique em que o quadro caía: o resultado dependia da taxa de quadros. Aqui ela é refeita a cada tique do servidor, com a média dessa fração, 0,5.
- **A lista** nomeia blocos pela identidade de hoje, sem os números de variação da 1.2.5.

## Bloco agarrado

Entidade `GrabbedBlockEntity` (`good-old-times:grabbed_block`): um bloco tirado do lugar, com o seu estado e os dados da sua entidade de bloco. Sai do mundo sem dar item e sem derramar o conteúdo.

- **Corpo.** Um cubo de 0,925 com o centro no meio da célula de onde saiu. Nada o fere nem queima, criaturas o empurram, e ele é sólido para as outras entidades. Qualquer entidade com corpo também o detém, até um item no chão.
- **Preso ou puxado**, só anda com a velocidade que lhe dão: não cai nem volta a ser bloco.
- **Solto**, a cada tique:
  1. anda com a velocidade que tem;
  2. a velocidade vertical perde 0,04 e depois os três eixos são multiplicados por 0,98;
  3. se bateu em algo ao andar, a velocidade horizontal é multiplicada por 0,7 e ele volta a ser bloco na célula em que o seu centro estava antes de andar;
  4. se não bateu, uma linha do centro ao longo da nova velocidade procura um bloco com colisão; se acha, ele volta a ser bloco na célula encostada na face atingida.
- **Ao voltar a ser bloco**, o que houver na célula dá os seus itens e some, e os dados da entidade de bloco voltam com o bloco. Uma célula que um pistão está movendo não o detém: ele segue como entidade. Se o bloco não pode ficar ali, cai o item dele, com o conteúdo de um baú ou de outro recipiente ao lado; os dados de outra entidade de bloco vão no item.

Diferenças em relação ao original:

- **Estado em vez de número.** São salvos o estado do bloco e os dados, e não o número do bloco em um byte. O bloco cai com a orientação que tinha, sem se virar para a face atingida.
- **Recusa.** O original punha qualquer bloco e deixava o jogo derrubar o que não se sustenta; aqui o item cai logo, e o que estava na célula fica. Quando o mundo recusava o bloco, o original soltava só o item e o conteúdo se perdia; aqui nada se perde.
- **Água.** Um bloco alagado deixa a água no lugar e volta a ficar alagado se cair em água.
- **Abaixo do mundo** ele desaparece; o original o deixava cair para sempre.

## Portal lunar

Regra em `MoonRule`. Um tiro dado enquanto se olha para a lua é um tiro comum e, além disso, abre um portal daquela cor "no espaço", sem bloco no mundo.

- **Olhar para a lua.** Só no mundo principal, com nada no caminho do olhar por 300 blocos (líquidos contam). A conta usa a fração do dia celeste `f`: 0 ao meio-dia, 0,5 à meia-noite.
  - `f` precisa estar entre 0,26 e 0,74.
  - **Vertical:** o alvo é (menor entre `f` e 1 − `f`, menos 0,26) / 0,26 × −94 − 4 graus, com folga de 2,5 para cada lado. À meia-noite dá −90,77: reto para cima.
  - **Horizontal:** até a meia-noite o alvo é 270 quando a rotação do jogador é positiva e −90 quando não é; depois da meia-noite, 90 ou −270. A folga para cada lado é uma base elevada a 4,92574 × `f`. A base sai da fração espelhada (menor entre `f` e 1 − `f`): 2,71828183 até 0,475; 3,88377 até 0,4875; 4,91616 até 0,4935; 5,40624 até 0,4965; 9,8 até 0,5. O expoente usa `f` sem espelhar, e por isso a folga é maior depois da meia-noite: cerca de 4,4 graus em `f` = 0,30 e 31,4 em `f` = 0,70. À meia-noite ela passa de 270 graus e quase toda direção serve.
- **Abertura.** 60 tiques depois do tiro o portal lunar abre e se liga ao da outra cor do mesmo par, se ele estiver aberto. Há um portal lunar por par e cor; ele conta como qualquer portal para o reinício da arma e para a troca por um portal novo da mesma cor. O reinício, ou outro portal daquela cor aberto antes dos 60 tiques, cancela a abertura. Um segundo tiro para a lua durante a contagem não a recomeça: os dois portais abrem no fim da primeira. Só o terreno carregado conta no caminho do olhar.
- **Sucção.** O portal do chão, da parede ou do teto ligado a um portal lunar puxa, em cada uma das suas duas células e a cada tique:
  - **Blocos.** Até 15 sorteios de uma célula: em cada eixo, uma distância de 0 a 8 e um lado. O eixo para o qual o portal está virado tem o lado fixo, para a frente do portal (no teto para baixo, no chão para cima, na parede para fora dela); nos outros dois o lado é sorteado. Vale a célula a até 7,5 do centro, fora as duas do próprio portal. Se ela não é ar nem rocha matriz, o primeiro bloco na linha entre o portal e ela vira um bloco agarrado puxado, e os sorteios desse tique acabam. Se é ar ou rocha matriz, sai fumaça rumo ao portal uma vez em 30 (uma em oito delas, fumaça grande). A linha só para em blocos com forma de colisão: água, plantas e os nossos dispositivos sem colisão nunca são puxados. O sorteio que encontra um bloco encerra o tique mesmo quando esse bloco não pode sair. Só ar e rocha matriz ficam, como no original (dono, 2026-12-23): saem também a moldura do portal do End, a barreira, os blocos de operador e qualquer outro que um jogador não quebra.
  - **Entidades.** Uma vez em 15 tiques, sorteada, toda entidade a até 7,5 do centro, na frente do portal e à vista dele passa a ser puxada, jogadores também. O projétil da arma não é puxado. A vista parte do meio do portal, encostado no apoio, e qualquer bloco com contorno a tampa, até grama. Uma criatura que passa a ser puxada faz o seu som uma vez em 25.
  - **Movimento.** A cada tique a velocidade da coisa puxada é trocada: em cada eixo, (distância até o centro da célula − velocidade atual) / 10, e o resultado vezes 7,5 / distância. Na vertical, a distância do eixo é medida do meio da caixa; a distância do divisor é a da posição da entidade. Essa posição, em todas as distâncias da sucção e da chegada, é a do original: os pés mais o deslocamento antigo de `portal-gun-travessia.md` (Coordenadas), isto é, os olhos do jogador, o meio da caixa dos itens, blocos e veículos, e os pés das criaturas, do rádio, das flechas, dos objetos arremessados, da esfera de energia e do pedestal da arma (uma criatura na 1.2.5). Distância zero conta como um centésimo do raio. Quem passa de 7,5 deixa de ser puxado. Um bloco que passa de 7,5 não cai: segue no ar com a velocidade que tinha, sem gravidade e sem perder velocidade, como no original (dono, 2026-12-23), mesmo depois de o portal fechar; volta a ser puxado se entrar de novo no raio, e cai quando o mundo é recarregado. Quando um dos dois portais fecha, tudo o que ele ainda puxa é solto, e os blocos caem e voltam a ser blocos.
- **Chegada.** Uma coisa que entra no portal como em qualquer outro, ou chega a 1 bloco do centro da célula:
  - o projétil da arma, o pedestal da arma, um quadro e o que um jogador segura não chegam: ficam encostados no portal;
  - se não é jogador, desaparece, sem item, sem som e sem avisar ninguém: o lançador de uma esfera de energia não dispara de novo por causa dela;
  - se é jogador, fica com 1 de vida e recebe 20 de dano (mortal sem proteção; no modo criativo, como na 1.2.5, o dano não entra e ele fica com 1 de vida), sobe 400 blocos com velocidade vertical 1 e distância de queda −250; a câmera vira para a lua com a vista ampliada 9 vezes de uma vez, que volta 0,4 por tique (relógio de 21). Um zoom que já estava ligado continua ligado: abaixo de 5 ele puxa a ampliação de volta para 5.
- **Proteção contra mortes em sequência.** Se o jogador morre da chegada e o seu ponto de renascimento (a cama ou, sem ela, o do mundo) fica a até 8 blocos do portal que o puxou, o portal lunar fecha.

Diferenças em relação ao original:

- **Dispositivos nossos.** No original, um dispositivo puxado também deixava cair um item do tipo padrão, uma duplicação. Aqui ele voa com os seus dados e volta inteiro, sem item. Os cubos de um duto puxado somem, e o duto que pousa se enche de novo.
- **Metade de um bloco de duas células** (porta, cama, plataforma de salto). A outra metade sai quando a puxada sai; ao todo cai um item só, mesmo que a metade puxada não possa pousar.

## Criador de portais

Regra em `SpawnerRule`. É um item que, usado numa face, reserva duas células vizinhas onde um sinal de redstone abre e fecha um portal.

- **Células.** A primeira é a que fica na frente da face clicada (ou a própria célula clicada por cima, quando ela é neve fina ou grama). Uma célula serve quando um portal caberia nela ou quando já tem um portal aberto; uma célula que já é de outro criador nunca serve. Se a primeira não serve, nada acontece.
  - **Chão e teto.** A segunda fica um passo no sentido do olhar do jogador, em quartos de volta: com a rotação horizontal somada a 180, vezes 4, dividida por 360, menos meio, arredondada para baixo, e os dois bits de baixo, 0 dá x + 1, 1 dá z + 1, 2 dá x − 1 e 3 dá z − 1. Ela é o topo. Se não serve, vale a do lado oposto, e o topo passa a ser a primeira.
  - **Parede.** A primeira é o topo e a de baixo completa o par; se a de baixo não serve, vale a de cima, que passa a ser o topo.
- **Plano do portal.** Na parede, o mesmo do tiro (§ Onde abre). No chão e no teto, pela direção acima: 0 dá o tipo 2, 1 o tipo 3, 2 o tipo 4 e 3 o tipo 1. Os números 0 e 2 trocam de tipo em relação ao tiro porque a direção do jogador e a do projétil contam o eixo x ao contrário; o portal que resulta é o mesmo, com o topo no sentido do olhar.
- **Redstone.** O sinal vale em qualquer das duas células.
  - Quando o sinal chega, o portal do criador abre; um portal diferente (outra cor, outro par ou outra posição do topo) que esteja nas células fecha antes. Toca o som de abrir da cor.
  - Quando o sinal some das duas células, o portal fecha se a opção "fechar sem sinal" está ligada e se o portal é o do próprio criador.
  - Sem mudança no sinal, nada acontece.
- **Tela.** Abre ao colocar o item: a opção "fechar sem sinal" e oito botões, quatro colunas por duas linhas. A linha de cima é azul, a de baixo laranja; as colunas são `def`, `coop_a`, `coop_b` e `self`. Sem escolha valem os padrões: fechar sem sinal ligado, azul, canal `def`. Qualquer jogador vivo a até 8 blocos, menos o espectador, pode mudar as opções, também no modo aventura: o bloco não confere a permissão de construir, como no original (decisão do dono, 2026-12-23).
- **Célula sem portal aberto.** Continua sendo um bloco, invisível, sem luz e sem colisão, e cede lugar a outro bloco colocado ali. A mira encontra nela uma placa de 0,1 bloco encostada no apoio, e por isso ela pode ser quebrada; os tiros da arma passam, e abrem um portal ali como em qualquer célula livre. Com um portal aberto a célula não tem forma nenhuma, como a de qualquer portal. No bloco, a propriedade `open` é falsa só na célula de criador sem portal.
- **Fim do criador.** Quando o apoio ou a outra célula some, o criador acaba: a célula sem portal some, e a que tem um portal aberto só perde a função de criador (acontece quando um tiro abriu um portal que divide só uma célula com ele). O apoio é conferido como o do portal aberto (§ Quando fecha), e com ele vai também o portal que estiver na célula.
- **O que cai.** Um criador de portais, da célula do topo, quando ela é removida por qualquer meio enquanto ainda é de um criador, também no modo criativo. Quando só a função de criador se perde, nada cai. Numa célula que já tem um portal aberto o apoio do criador não é conferido ao colocar o item, como no original: se ele falta ali, a próxima mudança de um vizinho acaba com o criador, e o item pode se perder.
