# RedPower 2: o Forth do disquete de sistema

O computador do RedPower 2 (`redpower-2-computador.md`) não faz nada sem um programa. O do original vinha no disquete de sistema: um Forth de terceiros. Ele não é copiado (decisão do dono): **o nosso foi escrito do zero**, para o mesmo processador, com as mesmas palavras e outra saudação.

O que se leu do original para escrevê-lo:

- os nomes das palavras e a ordem delas, que um script tira da imagem (`tools/extract/redpower-forth-words.py`);
- o que o sistema mostra na tela quando roda e se digita nele;
- pedaços da memória e do disquete dele, mostrados na tela durante as sondagens: endereços, bytes de sinalizadores e lugares de palavras já compiladas, lidos com `@` e `C@`, e trechos mostrados por `LIST`, por `.S` com a pilha vazia e por listagens da memória e dos setores.

Da terceira parte se aprenderam a forma de uma palavra na memória (veja "Na memória"), os deslocamentos de `>NAME` e `NAME>`, quais palavras rodam dentro de uma definição, a instrução com que uma palavra começa e o que as repetições deixam compilado. O nosso segue essa mesma forma e essa mesma ordem.

Forth é uma linguagem de pilha. O que se digita são palavras separadas por espaço; um número vai para a pilha, e cada palavra tira e põe números nela. `2 3 + .` mostra `5`.

## As duas imagens

| Arquivo em `data/good-old-times/redpower/` | O que é | Fontes em `tools/redpower-forth/` |
|---|---|---|
| `boot.bin` | programa de partida: lê o disquete, setor por setor, para o endereço 0x0500, até a unidade responder erro, e salta para lá | `boot.s` |
| `system_disk.img` | o sistema, em setores de 128 bytes | `system.s`, `kernel.fs`, `words.fs`, `end.s` |

Cada uma sai do montador, `tools/redpower-asm.py`; o cabeçalho dele diz a sintaxe dos dois tipos de fonte.

```bash
python3 -I tools/redpower-asm.py tools/redpower-forth/boot.s -o src/main/resources/data/good-old-times/redpower/boot.bin
python3 -I tools/redpower-asm.py tools/redpower-forth/system.s tools/redpower-forth/kernel.fs tools/redpower-forth/words.fs \
  tools/redpower-forth/end.s -o src/main/resources/data/good-old-times/redpower/system_disk.img
```

`tools/redpower-forth/words.txt` é a lista das palavras que o original tem, tirada por `tools/extract/redpower-forth-words.py`. `ForthBootTest` liga um computador sem o jogo e exige que o nosso tenha todas.

### Trocar o sistema por um pacote de dados

Um pacote de dados com `data/good-old-times/redpower/system_disk.img` ou `boot.bin` toma o lugar do nosso. Serve qualquer programa para este processador. O programa de partida tem no máximo 256 bytes e roda em 0x0400; o disquete, até 2049 setores, dos quais os que cabem na memória entram a partir de 0x0500. Quem tem a imagem original pode usá-la assim: o nosso programa de partida a inicia, o que o caso `redpower-forth` de `tools/oracle/` confere.

## Na memória

| Endereço | O que é |
|---|---|
| 0 e 1 | endereços da unidade de disco e do monitor, postos pela partida a frio |
| 64 a 84 (`SCRATCH`) | onde um número vira texto |
| 128 a 255 (`TIB`) | a linha digitada, até 119 caracteres; os que passam disso aparecem e não contam |
| até 511 (`SP0` = 512) | pilha de dados, que cresce para baixo |
| até 767 (`RP0` = 768) | pilha de retorno, que cresce para baixo |
| 768 a 1023 | os 256 registradores da parte com que se fala |
| 1024 a 1279 | programa de partida; depois, o que outro computador vê deste |
| 1280 em diante | o sistema, e depois dele as palavras do jogador (`HERE`) |

Uma palavra é: zero, o nome, zero, um byte de sinalizadores (1 = roda também dentro de uma definição, 2 = escondida), o endereço da palavra anterior e o código. As de `:`, `CONSTANT`, `VARIABLE` e `CREATE` começam pela instrução `ent` (34). Com 8 KiB de memória sobram uns 1800 bytes (no original, 600). O primeiro `BLOCK`, `LIST` ou `LOAD` toma 1024 deles; no original isso só cabe com um módulo de memória.

## Palavras

Na coluna da pilha, à esquerda o que a palavra tira e à direita o que põe; o topo é o último. `a` é um endereço, `c` um caractere, `f` um sim (-1) ou não (0), `n` um número com sinal, `u` sem sinal, `d` um número de 32 bits em dois lugares, o alto no topo, `t` o endereço de um texto terminado em zero, `x` qualquer coisa.

### Pilha

| Palavra | Pilha | O que faz |
|---|---|---|
| `DUP` | x — x x | repete o topo |
| `?DUP` | x — x x, ou 0 | repete o topo se não é zero |
| `DROP` | x — | tira o topo |
| `SWAP` | x y — y x | troca os dois de cima |
| `OVER` | x y — x y x | copia o segundo |
| `ROT` | x y z — y z x | traz o terceiro para cima |
| `-ROT` | x y z — z x y | leva o topo para terceiro |
| `NIP` | x y — y | tira o segundo |
| `TUCK` | x y — y x y | põe uma cópia do topo sob o segundo |
| `PICK` | u — x | copia o que está u lugares abaixo; 0 é o topo |
| `2DUP` `2DROP` `2SWAP` | | o mesmo que as de cima, com pares |
| `2OVER` | x y z — x y z x | **copia só o terceiro**, veja "Defeitos mantidos" |
| `DEPTH` | — n | quantos números há na pilha |
| `.S` | — | mostra a pilha, do fundo para o topo, sem mexer nela |
| `0SP` | ... — | esvazia a pilha |
| `SP@` `SP!` `SP0` | | lê, muda e dá o começo da pilha |
| `>R` `R>` | x — / — x | leva para a pilha de retorno e traz de volta |
| `RP@` `RP!` `RP0` | | lê, muda e dá o começo da pilha de retorno |

### Contas

| Palavra | Pilha | O que faz |
|---|---|---|
| `+` `-` `*` | n n — n | soma, subtrai, multiplica |
| `U*` | u u — u | multiplica sem sinal |
| `/MOD` | n n — resto n | divide; o quociente arredonda para baixo |
| `/` | n n — n | **deixa o resto**, veja "Defeitos mantidos" |
| `MOD` | n n — n | **deixa o quociente** |
| `M*` `UM*` | n n — d | multiplica com resultado de 32 bits, com e sem sinal |
| `FM/MOD` `SM/REM` `UM/MOD` | d n — resto n | divide 32 por 16 bits: para baixo, em direção ao zero, sem sinal |
| `1+` `1-` `2*` `2/` | n — n | mais um, menos um, dobro, metade para baixo |
| `<<` `U>>` | u n — u | anda n bits para a esquerda, para a direita |
| `NEGATE` `INVERT` | n — n | troca o sinal; troca cada bit |
| `AND` `OR` `XOR` | x x — x | bit a bit |
| `MIN` `MAX` | n n — n | o menor, o maior |
| `CELL` `CELLS` | — 2 / n — n | bytes de um lugar da pilha; de n lugares |

### Comparações

`=` `<>` `<` `>` `<=` `>=` comparam dois números com sinal e `U<` `U>` dois sem sinal; `0=` `0<>` `0<` comparam um com zero. Todas deixam -1 ou 0, que também são `TRUE` e `FALSE`.

### Memória e textos

| Palavra | Pilha | O que faz |
|---|---|---|
| `@` `!` | a — x / x a — | lê e grava dois bytes |
| `C@` `C!` | a — c / c a — | lê e grava um byte |
| `+!` `-!` | n a — | soma ao que está no endereço, ou tira |
| `MOVE` | a b u — | copia u bytes de a para b, do primeiro ao último |
| `FILL` | a u c — | enche u bytes com c |
| `MEMCMP` | a b u — n | 0 se os u bytes são iguais, 1 se não |
| `STRCMP` | t t — n | 0 se os textos são iguais, 1 se não |
| `STRLEN` | t — u | tamanho do texto |
| `RSTRLEN` | a — u | quantos caracteres terminam em a: conta para trás até um zero |
| `SPLIT` | t c — resto t | corta o texto no primeiro c, depois de pular os do começo; deixa o que sobra e o pedaço |
| `WORD` | t — resto t | corta no espaço |
| `ATOI` `UATOI` | t — n | o número que está no começo do texto, com e sem sinal |
| `UITOA` | u — t | o número como texto |
| `ISNUM` `ISUNUM` | c — f | o caractere é um algarismo na base atual? O primeiro aceita também `-` |

### Números na tela

`.` mostra um número com sinal e um espaço, e `U.` um sem sinal. `DECIMAL` e `HEX` escolhem a base, que está em `RADIX`. `BL` é o espaço, 32. `DECIMAL` e `HEX` agem na hora também dentro de uma definição: valem para os números escritos nela, e não para quando ela roda.

Uma palavra digitada que não existe é um número quando começa com um algarismo da base ou com `-`; conta até onde houver algarismos, então `5X` vale 5 e `-X` vale 0. O que começa com outra coisa é um erro, que apaga a pilha e o resto da linha.

### Monitor

| Palavra | Pilha | O que faz |
|---|---|---|
| `EMIT` | c — | escreve um caractere e anda; na coluna 80 muda de linha |
| `TYPE` | t — | escreve um texto |
| `CR` | — | linha nova; na última, a tela sobe |
| `SPACE` | — | escreve um espaço |
| `BS` | — | volta um lugar e apaga |
| `PAGE` | — | apaga a tela |
| `SCROLL` | — | sobe a tela uma linha |
| `AT-XY` | coluna linha — | põe o cursor |
| `KEY` | — c | espera uma tecla |
| `KEY?` | — f | há tecla esperando? |
| `ACCEPT` | a u — a | lê uma linha para o endereço, até u - 1 caracteres |
| `TERMADDR` | — a | onde está o endereço do monitor no barramento |

### Definições

| Palavra | O que faz |
|---|---|
| `:` nome ... `;` | define uma palavra |
| `CONSTANT` nome, `VARIABLE` nome | uma palavra que deixa um número, ou o endereço de um |
| `CREATE` nome | uma palavra que deixa o endereço do que vem depois dela |
| `DOES>` | o que as palavras feitas com `CREATE` fazem com esse endereço |
| `HEADER` nome | só o cabeçalho |
| `IMMEDIATE` | a última palavra passa a rodar dentro das definições |
| `HIDE` `REVEAL` | esconde e mostra a última palavra |
| `LITERAL` nome | dentro de uma definição, deixa o endereço da palavra |
| `POSTPONE` nome | dentro de uma definição, chama uma palavra que rodaria na hora |
| `RECURSE` | a definição chama a si mesma |
| `[` `]` | entra na definição e sai dela |
| `'` nome | o endereço de uma palavra |
| `EXECUTE` | roda a palavra do endereço |
| `EXIT` | sai da palavra |
| `FORGET` nome | apaga a palavra e as que vieram depois |
| `WORDS` | mostra os nomes, do mais novo para o mais velho |
| `FIND` | t — a: o endereço da palavra, ou 0 |
| `>NAME` `NAME>` | da palavra para o nome, e do nome para dois bytes além da palavra |
| `(` ... `)` e `\` | comentário até o parêntese, e até o fim da linha |

### Decisões e repetições

`IF` ... `ELSE` ... `THEN`; `BEGIN` ... `UNTIL`; `BEGIN` ... `AGAIN`; `BEGIN` ... `WHILE` ... `REPEAT`; limite começo `DO` ... `LOOP` ou n `+LOOP`. `?DO` não entra quando os dois são iguais, `LEAVE` sai da repetição, `UNLOOP` limpa a pilha de retorno antes de um `EXIT`. `I` é o contador e `J` o da repetição de fora. `n TIMES nome` roda uma palavra n vezes, também fora de uma definição. `." texto"` escreve e `" texto"` deixa o endereço de um texto; as duas só funcionam dentro de uma definição.

### Espaço

`HERE` é o primeiro endereço livre, guardado em `(HERE)`; `TOP` guarda o último da memória, que `PROBE` procura; `FREE` diz quantos bytes sobram. `,` grava dois bytes em `HERE` e anda, `,C` um byte e `,S` um texto. `ALLOT` reserva u bytes e **deixa o endereço deles**; sem espaço, tudo o que reserva para com um aviso.

### Disquete

Um bloco são 1024 bytes, 16 linhas de 64 caracteres, e ocupa 8 setores; o primeiro é o bloco 1. Um bloco fica na memória de cada vez.

| Palavra | Pilha | O que faz |
|---|---|---|
| `BLOCK` | u — a | traz o bloco e dá o endereço; antes grava o anterior, se mudou |
| `UPDATE` | — | marca que o bloco mudou |
| `FLUSH` | — | grava o bloco, se está marcado |
| `REVERT` | — | lê o bloco de novo do disquete |
| `WIPE` | — | enche o bloco de espaços |
| `LIST` | u — | mostra o bloco |
| `PP` texto | linha — | põe o resto da linha digitada numa linha do bloco |
| `LOAD` | u — | roda as 16 linhas do bloco como se fossem digitadas |
| `DISKRS` `DISKWS` | a setor — | lê e grava um setor |
| `DISKID` | — | mostra o número de série |
| `DISKNAME"` nome`"` | — | dá nome ao disquete |
| `SAVE"` nome`"` | — | grava o sistema, com as palavras do jogador, num disquete que inicia o computador |
| `DISKADDR` | — a | onde está o endereço da unidade no barramento |

`(blkno)`, `(blkup)` e `(blkbuf)` guardam o número do bloco, se mudou e onde está. `PP` e `WIPE` já marcam a mudança; o que muda por `!`, `MOVE` ou `FILL` pede `UPDATE`.

### Expansor de E/S e tempo

| Palavra | Pilha | O que faz |
|---|---|---|
| `IOX@` | — u | lê as 16 entradas |
| `IOX!` | u — | muda as 16 saídas |
| `IOXSET` `IOXRST` | u — | liga, ou desliga, só as saídas que estão em u |
| `IOXADDR` | — a | onde está o endereço do expansor no barramento |
| `RBP!` | u — | passa a falar com a parte desse endereço |
| `TICK` | — | espera o próximo tique |
| `TICKS` | u — | espera u tiques |

### Do próprio sistema

`COLD` recomeça sem apagar as palavras do jogador. `QUIT` volta a esperar uma linha e `ABORT` também esvazia a pilha. `INTERPRET` ( t — ) roda um texto como se fosse uma linha, e o que faltava da linha se perde; `TIBPTR` guarda o que ainda falta dela. `TIBWORD` tira da linha a próxima palavra e `TIBSPLIT` o texto até um caractere. `STATE` diz se há uma definição aberta e `VOCAB` guarda a última palavra. `(lit)`, `(branch)`, `(?branch)`, `(do)`, `(?do)`, `(loop)`, `(+loop)`, `(leave)`, `(does)`, `(")`, `(.")`, `DOCON`, `DOVAR` e `DODOES` são o que as palavras de definição deixam compilado; ninguém as digita.

## Com que parte cada palavra fala

| Parte | Palavras |
|---|---|
| Monitor (`TERMADDR`) | `EMIT` `CR` `BS` `PAGE` `SCROLL` `AT-XY` `KEY` `KEY?` e tudo o que escreve ou lê teclas por elas |
| Unidade de disco (`DISKADDR`) | `DISKRS` `DISKWS` `DISKID` `DISKNAME"` `SAVE"` e, por elas, `BLOCK` `FLUSH` `REVERT` `LIST` `LOAD` |
| Expansor (`IOXADDR`) | `IOX@` `IOX!` `IOXSET` `IOXRST` |
| Qualquer uma | `RBP!`; depois dela, `768 registrador + C@` lê um registrador até outra palavra trocar de parte |

As três variáveis valem 1, 2 e 3 na partida: o monitor e a unidade vêm dos bytes 0 e 1.

## Defeitos mantidos

O original faz assim, e um programa escrito para ele depende disso:

- `/` deixa o resto e `MOD` o quociente. `/MOD` está certa.
- `[` entra na definição e `]` sai: o contrário do Forth padrão.
- `<`, `>`, `<=`, `>=`, `MIN` e `MAX` erram quando a diferença entre os dois passa de 32767.
- `NAME>` para dois bytes depois da palavra.
- `PAGE` deixa o cursor na coluna 1, e não na 0.
- `2OVER` copia um número, e não o par.
- `U>>` por 0 lugares deixa 0, e não o número.
- `PP` não confere o número da linha: abaixo de 0 ou acima de 15 grava 64 bytes fora do bloco, por cima do que houver ali. Isso pode apagar palavras do jogador ou do próprio sistema, que então falha até ser reiniciado pelo disquete.
- `FORGET` de uma palavra mais velha que o bloco não solta o lugar dele, que passa a ser escrito por cima.
- Um erro de leitura do disquete não aparece: `DISKRS` copia o que estava na unidade.
- `" texto"` pula aspas no começo, então `" "` não é um texto de um espaço: vai até as próximas aspas ou o fim da linha.

## Diferenças para o original

- A saudação e os avisos são nossos: `No such word: X` (palavra que não existe), `Stack is empty` (tirou mais do que havia), `No room left` (sem memória).
- `DISKID` sem disquete não escreve nada; o do original escreve o que restou na unidade.
- O nosso é menor e mais rápido: sobra mais memória e uma repetição longa leva menos tiques.

## Faltam

Nenhuma: as 205 palavras existem. Uma que venha a faltar entra aqui numa linha começada por "- " e o nome dela entre crases, com o motivo; o teste lê esta lista.
