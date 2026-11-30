# MiguéScript

Analisador léxico, sintático e semântico de uma minilinguagem inspirada nos trabalhos em grupo. Projeto de Aspectos Teóricos da Computação, turma T291-26 da Unifor.

## Entrega

- [Pacote completo com o JAR executável](entrega/Entregaveis_Analisador_JFlex_JCup.zip)
- [Relatório no modelo da Unifor (PDF)](docs/Relatorio_Analisador_JFlex_JCup.pdf)
- [Relatório editável (Word)](docs/Relatorio_Analisador_JFlex_JCup.docx)

## Como executar

Com Java 17 ou superior, extraia o pacote de entrega, abra um terminal na pasta `MigueScript` extraída e rode o exemplo.

```sh
java -jar analisador.jar --arquivo exemplos/valido.mc
```

O programa exibe a árvore sintática abstrata, a tabela de símbolos e os diagnósticos com linha e coluna. Os arquivos `erro_lexico.mc`, `erro_sintatico.mc` e `erro_semantico.mc` ilustram as três fases.

## Como compilar e testar

Com JDK 17 ou superior e Maven, execute na raiz deste repositório:

```sh
mvn clean verify
java -jar target/analisador.jar --arquivo exemplos/valido.mc
```

O Maven gera o lexer a partir de [`Lexer.flex`](src/main/jflex/Lexer.flex) e o parser a partir de [`parser.cup`](src/main/cup/parser.cup). O JFlex reaproveita as regras do simulador da Unidade I e fornece os tokens ao Java CUP. A pilha do parser reconhece o aninhamento na gramática, e a análise semântica usa a árvore para verificar nomes, escopos e tipos.

## Exemplo

```text
conta nomesNaCapa = 4;
conta pessoasQueTrabalharam = 1;
boato todoMundoAjudou = pessoasQueTrabalharam == nomesNaCapa;

na_teoria (todoMundoAjudou) {
    conta meritoPorPessoa = 10 / nomesNaCapa;
} na_pratica {
    boato oGitApagouMinhaParte = migue;
}
```
