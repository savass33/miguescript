/* Evolução do Lexer.flex da etapa do simulador PDA.
   Referência da etapa anterior: ronaldounifor/Compiler-FrontEnd, ExercicioD.flex. */
package minic;

import java_cup.runtime.Symbol;
import java_cup.runtime.ComplexSymbolFactory;
import java_cup.runtime.ComplexSymbolFactory.Location;

%%
%class Lexer
%unicode
%cupsym Tokens
%cup
%line
%column

%{
    private ComplexSymbolFactory factory;

    Lexer(java.io.Reader reader, ComplexSymbolFactory factory) {
        this(reader);
        this.factory = factory;
    }

    private Symbol token(int kind) {
        Position pos = new Position(yyline + 1, yycolumn + 1);
        Location start = new Location(pos.line(), pos.column());
        Location end = new Location(pos.line(), pos.column() + Math.max(0, yylength() - 1));
        String text = kind == Tokens.EOF ? "" : yytext();
        return factory.newSymbol(Tokens.terminalNames[kind], kind, start, end, new Token(text, pos));
    }
%}

Digit = [0-9]
Letter = [A-Za-z_]
Integer = {Digit}+
Identifier = {Letter}({Letter}|{Digit})*
Comment = "//"[^\r\n]*
Whitespace = [ \t\f\r\n]+

%%
{Whitespace}  { /* descarta espaços em branco */ }
{Comment}     { /* descarta comentários de linha */ }
"conta"       { return token(Tokens.CONTA); }
"boato"       { return token(Tokens.BOATO); }
"procede"     { return token(Tokens.PROCEDE); }
"migue"       { return token(Tokens.MIGUE); }
"na_teoria"   { return token(Tokens.NA_TEORIA); }
"na_pratica"  { return token(Tokens.NA_PRATICA); }
{Integer}     { return token(Tokens.NUM); }
{Identifier}  { return token(Tokens.ID); }
"("           { return token(Tokens.LPAREN); }
")"           { return token(Tokens.RPAREN); }
"{"           { return token(Tokens.LBRACE); }
"}"           { return token(Tokens.RBRACE); }
";"           { return token(Tokens.SEMI); }
"=="          { return token(Tokens.EQ); }
"!="          { return token(Tokens.NE); }
"<="          { return token(Tokens.LE); }
">="          { return token(Tokens.GE); }
"<"           { return token(Tokens.LT); }
">"           { return token(Tokens.GT); }
"="           { return token(Tokens.ASSIGN); }
"+"           { return token(Tokens.PLUS); }
"-"           { return token(Tokens.MINUS); }
"*"           { return token(Tokens.TIMES); }
"/"           { return token(Tokens.DIV); }
"&&"          { return token(Tokens.AND); }
"||"          { return token(Tokens.OR); }
"!"           { return token(Tokens.NOT); }
<<EOF>>       { return token(Tokens.EOF); }
[^]           {
    throw new AnalysisException(new Diagnostic(
        Diagnostic.Phase.LEXICAL, new Position(yyline + 1, yycolumn + 1),
        "Nem no grupo mandaram esse símbolo. Caractere inválido '" + yytext() + "'."));
}
