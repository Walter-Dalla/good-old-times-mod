# Portal Gun: torretas

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (a torreta, o item dela e a bala), com as opções do modpack em `.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Descrição com as nossas palavras; nada do código original foi copiado. Os nomes e o visual são nossos; os sons são os arquivos originais. Visão geral da arma em `portal-gun.md`.

Código, sem classes do jogo, em `com.goodoldtimes.portalgun.rule`: `TurretRule` (alvo, visão, giro, colocação), `TurretCycle` (estados, tempos, vozes, canção) e `BulletRule` (a bala).

Três torretas: a **de guarda**, que atira; a **cantora**, que nunca atira e canta em grupo; e a **com defeito**, que imita a de guarda sem nunca atirar.

## Alvo

Regra em `TurretRule`. Caixa de 0,5 x 1,4, olho a 0,98 dos pés.

### Quem é alvo

- Opção do modpack no modo 2: **nunca** um jogador nem um animal domado; toda outra criatura viva é alvo, inclusive animais e aldeões. Os outros modos: 0 e 1 atacam todos; 3 poupa também animais e aldeões; 4 poupa também monstros.
- Outra torreta, o pedestal e o rádio não são alvos.
- A torreta procura a cada 10 tiques do relógio do mundo e fica com a criatura mais próxima que esteja a menos de 20 blocos (dos pés dela aos da criatura), dentro do cone e com a linha de visão livre.

### Visão

- **Cone.** 54 graus para cada lado, medidos como um ângulo no espaço entre a direção para onde ela olha e a linha do olho dela ao olho do alvo. A direção usa o ângulo do **corpo**, não o da cabeça, mas a inclinação é a da cabeça. Um alvo bem em frente no mapa e 60 graus acima fica fora; com a cabeça já inclinada 20 graus para cima, entra.
- **Linha de visão.** Do olho ao olho. Para a visão qualquer bloco com contorno no caminho, inclusive os que não têm colisão (mato, flores) e as fontes de água e de lava; a água corrente não. Barras de ferro não param; vidro e painéis de vidro param (opção do modpack desligada).
- **Companhia.** Também a cada 10 tiques, ela nota se há um alvo possível a menos de 5 blocos, em qualquer direção (sem cone), com a linha de visão comum do jogo. Como a regra de alvo vale aqui, um jogador não conta como companhia.

### Visão por portais

Ligada no modpack; escrita junto com as outras ligações entre aparelhos, na última leva. Vale só para um par de portais **de parede** ligados:

- o centro da célula do portal está a no máximo 20 blocos dela, a menos de 48,6 graus (0,27 pi) da sua direção, e com a linha de visão livre;
- os candidatos são as criaturas que ela atacaria, na caixa da célula do outro portal crescida, para todos os lados, do alcance que sobra (20 menos a distância até o portal). Outra torreta não conta; aqui o original não exclui o pedestal nem o rádio;
- a criatura precisa estar no que se vê pela abertura: na horizontal, entre as duas retas que saem da torreta e passam a 0,4 de cada lado do centro do portal, continuadas do outro lado a partir dos mesmos pontos do portal de saída; na vertical, entre as duas retas que passam pela base da célula e pelo ponto dois blocos acima dela, continuadas do mesmo modo. Basta a caixa da criatura tocar a faixa vertical; na horizontal vale a posição dela;
- e a linha do centro do portal de saída ao olho da criatura precisa estar livre;
- a distância é a soma das duas partes. A criatura vista pelo portal só é escolhida se estiver mais perto do que a vista diretamente. Com mais de um portal servindo, o original fica com o último da sua lista, e compara a distância da última criatura que examinou;
- escolhida uma criatura pelo portal, a cabeça aponta para o portal (o centro dele, um bloco acima da base da célula), e as balas atravessam.

### Giro

- A cabeça gira até 10 graus por tique na horizontal e na vertical, pelo lado mais curto.
- Ela mira o meio da caixa do alvo, 1 grau acima e 0,1 grau à esquerda.
- No começo de cada tique ela é trazida de volta a 40 graus do corpo, no máximo, **e só depois gira**. Por isso um alvo mais de lado que isso (o cone vai a 54) ainda é acompanhado: a cabeça termina o tique, e atira, até 50 graus fora do corpo.
- O corpo nunca gira sozinho.

### Colocação

- A torreta fica virada para onde o jogador olha, arredondado para o múltiplo de 45 graus mais próximo. Uma cantora fica virada ao contrário, de frente para o jogador.
- O item da torreta de guarda coloca uma cantora 1 vez em 11. O item da cantora coloca sempre uma cantora, e o da torreta com defeito, sempre uma com defeito.
