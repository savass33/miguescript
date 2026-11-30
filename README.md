# MiguéScript

Analisador léxico, sintático e semântico de uma minilinguagem inspirada nos trabalhos em grupo. Projeto de Aspectos Teóricos da Computação, turma T291-26 da Unifor.

## Documentação

- [Documentação em Markdown](docs/README.md)
- [Relatório no modelo da Unifor (PDF)](docs/Relatorio_Analisador_JFlex_JCup.pdf)
- [Relatório editável (Word)](docs/Relatorio_Analisador_JFlex_JCup.docx)

## Como compilar, testar e executar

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
