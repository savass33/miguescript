# Documentação do MiguéScript

O MiguéScript é uma minilinguagem com tipos estáticos e blocos condicionais. O analisador usa JFlex e Java CUP para transformar o código-fonte em uma árvore sintática abstrata, verificar tipos e escopos e imprimir a tabela de símbolos e os diagnósticos.

## Como executar

Com Java 17 ou superior, baixe o [pacote da entrega](../entrega/Entregaveis_Analisador_JFlex_JCup.zip), extraia o ZIP e abra um terminal na pasta `MigueScript` extraída.

```sh
java -jar analisador.jar --arquivo exemplos/valido.mc
```

Para gerar o lexer e o parser e rodar os testes, instale o JDK 17 ou superior e o Maven. Na raiz do repositório, execute a sequência abaixo. A primeira compilação baixa as dependências.

```sh
mvn clean verify
java -jar target/analisador.jar --arquivo exemplos/valido.mc
```

O código de saída é `0` para aceitação, `1` para erro de análise e `2` para erro de uso ou leitura. A opção `--entrada` recebe código por argumento e `--stdin` lê da entrada padrão. Os arquivos de código usam UTF-8.

## Sintaxe

| Palavra reservada | Significado |
| --- | --- |
| `conta` | Tipo inteiro |
| `boato` | Tipo booleano |
| `procede` / `migue` | Literais verdadeiro e falso |
| `na_teoria` / `na_pratica` | Condicional e ramo alternativo opcional |

Declarações exigem um inicializador. Declarações e atribuições terminam em `;`, e os ramos das condicionais usam chaves. Os comentários de linha começam com `//`.

### Gramática livre de contexto

O símbolo inicial é `Programa`, e `ε` representa a cadeia vazia. `ID` e `NUM` são os tokens reconhecidos pelas expressões `[A-Za-z_][A-Za-z0-9_]*` e `[0-9]+`, respectivamente. As demais cadeias entre aspas são terminais.

```text
Programa    ::= Stmts
Stmts       ::= Stmts Stmt | ε
Stmt        ::= Tipo ID "=" Expr ";"
              | ID "=" Expr ";"
              | "na_teoria" "(" Expr ")" Bloco Alternativa
Bloco       ::= "{" Stmts "}"
Alternativa ::= "na_pratica" Bloco | ε
Tipo        ::= "conta" | "boato"
Expr        ::= Ou
Ou          ::= Ou "||" E | E
E           ::= E "&&" Igual | Igual
Igual       ::= Igual "==" Rel | Igual "!=" Rel | Rel
Rel         ::= Rel "<" Soma | Rel "<=" Soma
              | Rel ">" Soma | Rel ">=" Soma | Soma
Soma        ::= Soma "+" Prod | Soma "-" Prod | Prod
Prod        ::= Prod "*" Un | Prod "/" Un | Un
Un          ::= "!" Un | "-" Un | Prim
Prim        ::= NUM | "procede" | "migue" | ID | "(" Expr ")"
```

A precedência aumenta de `Ou` para `Prim`. A recursão à esquerda nos níveis binários faz `8 - 3 - 2` agrupar como `(8 - 3) - 2`. Os parênteses podem mudar o agrupamento.

## Integração e papel da pilha

O [`Lexer.flex`](../src/main/jflex/Lexer.flex) reaproveita as regras de identificadores, inteiros, comentários, espaços, operadores aritméticos e delimitadores da Unidade I, além da contagem de linha e coluna. A diretiva `%cup` adapta a leitura ao JCup. A cada chamada de `next_token()`, o lexer fornece um símbolo com o tipo do token, o lexema e a posição.

O [`FrontEnd.java`](../src/main/java/minic/FrontEnd.java) passa o lexer ao parser gerado a partir de [`parser.cup`](../src/main/cup/parser.cup). Na Unidade I, a pilha do simulador guardava aberturas pendentes de parênteses e chaves. No MiguéScript, o parser LALR empilha símbolos com seus estados e os combina nas reduções da gramática. As ações das reduções constroem a árvore entregue à análise semântica.

## Escopo e tipos

O [analisador semântico](../src/main/java/minic/SemanticAnalyzer.java) consulta o escopo atual e depois os escopos pais. Uma variável precisa estar visível no ponto de uso. A análise verifica o inicializador antes de declarar o nome, rejeita redeclaração no mesmo bloco e permite repetir o nome em um escopo interno. A tabela final guarda nome, tipo, caminho do escopo e posição da declaração.

| Construção | Regra |
| --- | --- |
| Atribuição e inicialização | A expressão precisa ter o tipo declarado. |
| Aritmética, incluindo menos unário | Recebe e produz `conta`. |
| Comparações de ordem | Recebem dois operandos `conta` e produzem `boato`. |
| Igualdade e desigualdade | Recebem operandos do mesmo tipo e produzem `boato`. |
| Operações lógicas | Recebem e produzem `boato`. |
| Condição de `na_teoria` | Exige `boato`. |

## Exemplos de saída

No [programa válido](../exemplos/valido.mc), o trecho abaixo mostra a multiplicação no ramo direito da soma. Na tabela de símbolos, a linha `desculpas | conta | global/B2 | 9:11` identifica a declaração no bloco `na_pratica`.

```text
Declaração conta desculpas
  Binário +
    Literal conta 1
    Binário *
      Literal conta 3
      Binário -
        Variável nomesNaCapa
        Variável pessoasQueTrabalharam
```

| Exemplo | Resultado |
| --- | --- |
| [Caractere inválido](../exemplos/erro_lexico.mc) | Erro léxico em `1:17`, no caractere `@`. |
| [Ponto e vírgula ausente](../exemplos/erro_sintatico.mc) | Erro sintático em `2:1`, no próximo token `boato`. |
| [Contribuição fantasma](../exemplos/erro_semantico.mc) | Erro semântico em `1:14`, pelo nome ausente, e em `2:1`, pela atribuição de `boato` a `conta`. |

O analisador para no primeiro erro léxico ou sintático. Se a sintaxe estiver correta, a etapa semântica acumula erros independentes e a saída inclui a árvore e a tabela. A entrega foi verificada com [24 testes automatizados](../src/test/java/minic/FrontEndTest.java).

## Relatório da Unifor

[PDF](Relatorio_Analisador_JFlex_JCup.pdf) · [Word editável](Relatorio_Analisador_JFlex_JCup.docx)
