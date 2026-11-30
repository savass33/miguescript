package minic;

import java.util.List;

final class Ast {
    enum Type {
        INT("conta"), BOOL("boato"), ERROR("<erro>");
        final String text;
        Type(String text) { this.text = text; }
    }

    record Program(List<Stmt> statements) { }

    sealed interface Stmt permits Declaration, Assignment, Conditional { }
    record Declaration(Type type, Token name, Expr initializer) implements Stmt { }
    record Assignment(Token name, Expr value) implements Stmt { }
    record Conditional(Expr condition, Block thenBlock, Block elseBlock) implements Stmt { }
    record Block(List<Stmt> statements) { }

    sealed interface Expr permits Literal, Variable, Unary, Binary {
        Position position();
    }

    record Literal(Token token, Type type) implements Expr {
        @Override public Position position() { return token.position(); }
    }

    record Variable(Token name) implements Expr {
        @Override public Position position() { return name.position(); }
    }

    record Unary(Token operator, Expr operand) implements Expr {
        @Override public Position position() { return operator.position(); }
    }

    record Binary(Expr left, Token operator, Expr right) implements Expr {
        @Override public Position position() { return operator.position(); }
    }

    private Ast() { }
}
