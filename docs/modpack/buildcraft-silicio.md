# BuildCraft: silício (mesa de montagem e chips)

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-C-silicon-3.1.5/` (o módulo do silício: laser, mesa de montagem, chips) e `buildcraft-client-B-factory-3.1.5/` (onde mora a lógica da mesa). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Código da regra: `com.goodoldtimes.buildcraft.silicon.AssemblyRule`, em Java puro (sem classe do jogo), testado sem abrir o jogo.

## Mesa de montagem

Regra: `AssemblyRule`.

A mesa de montagem não tem reservatório de MJ nem pede energia a canos: só recebe energia de lasers. Ela guarda 12 espaços de itens e uma lista de receitas planejadas pelo jogador.

- **Receita.** Uma receita de montagem é uma lista de tipos de item de entrada, uma energia (em MJ) e um resultado. Ela **pode ser feita** quando cada tipo de entrada está em algum dos 12 espaços; a quantidade não é conferida (uma receita com a mesma entrada duas vezes pede só que o tipo exista).
- **Saídas possíveis.** A mesa lista, na ordem do livro de receitas, toda receita que pode ser feita com o que está nos espaços. É dessa lista que o jogador escolhe.
- **Planejar.** Escolher uma saída que não está planejada a põe no fim do plano. Ela passa a ser a receita atual quando nenhuma receita planejada é a atual, mesmo que não possa ser feita agora.
- **Cancelar.** Escolher uma saída planejada a tira do plano. Se sobrar alguma receita planejada, a primeira do plano passa a ser a atual (mesmo que a cancelada não fosse a atual); se não sobrar, nenhuma é atual.
- **Próxima receita.** A mesa procura, depois da atual na ordem do plano, a primeira planejada que pode ser feita; não achando, a primeira planejada que pode ser feita desde o começo do plano; não achando, fica sem receita atual.
- **Energia.** Cada laser entrega MJ à mesa, que soma sem limite. A energia fica guardada mesmo sem receita atual.
- **A cada tique**, havendo receita atual: se ela não pode mais ser feita, a mesa passa para a próxima (e para, se não houver). Quando a energia guardada alcança a da receita, a energia vai a 0 (o que passou da conta se perde), sai um item de cada entrada do primeiro espaço que a tem, o resultado é entregue e a mesa passa para a próxima receita.
- **Pôr um item num espaço**, sem receita atual, faz a mesa procurar a próxima receita.
- **Progresso** (a barra da tela): a energia guardada dividida pela da receita atual, no máximo cheio; vazio sem receita atual.
- **Gravado:** a energia, as receitas planejadas e a atual (só se ainda estiver no plano), além dos 12 espaços. Uma mesa nova começa com energia 0, sem plano e sem receita atual.

Diferenças do 1.2.5:

- No 1.2.5 as receitas planejadas eram gravadas pelo item do resultado; aqui são gravadas pelo id da receita. Uma receita que deixou de existir (por um pacote de dados) fica no plano, mas nunca pode ser feita.
