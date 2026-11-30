package minic;

import java.io.PrintStream;
import java.util.List;

final class AstPrinter {
    static void print(Ast.Program tree, PrintStream out) {
        line(out, 0, "Programa");
        printStatements(tree.statements(), out, 1);
    }

    private static void printStatements(List<Ast.Stmt> statements, PrintStream out, int depth) {
        for (Ast.Stmt stmt : statements) {
            if (stmt instanceof Ast.Declaration decl) {
                line(out, depth, "Declaração " + decl.type().text + " " + decl.name().text());
                printExpr(decl.initializer(), out, depth + 1);
            } else if (stmt instanceof Ast.Assignment assign) {
                line(out, depth, "Atribuição " + assign.name().text());
                printExpr(assign.value(), out, depth + 1);
            } else if (stmt instanceof Ast.Conditional cond) {
                line(out, depth, "Condicional na_teoria");
                line(out, depth + 1, "Condição");
                printExpr(cond.condition(), out, depth + 2);
                line(out, depth + 1, "Bloco na_teoria");
                printStatements(cond.thenBlock().statements(), out, depth + 2);
                if (cond.elseBlock() != null) {
                    line(out, depth + 1, "Bloco na_pratica");
                    printStatements(cond.elseBlock().statements(), out, depth + 2);
                }
            }
        }
    }

    private static void printExpr(Ast.Expr expr, PrintStream out, int depth) {
        if (expr instanceof Ast.Binary binary) {
            line(out, depth, "Binário " + binary.operator().text());
            printExpr(binary.left(), out, depth + 1);
            printExpr(binary.right(), out, depth + 1);
        } else if (expr instanceof Ast.Unary unary) {
            line(out, depth, "Unário " + unary.operator().text());
            printExpr(unary.operand(), out, depth + 1);
        } else if (expr instanceof Ast.Variable variable) {
            line(out, depth, "Variável " + variable.name().text());
        } else if (expr instanceof Ast.Literal literal) {
            line(out, depth, "Literal " + literal.type().text + " " + literal.token().text());
        }
    }

    private static void line(PrintStream out, int depth, String text) {
        out.println("  ".repeat(depth) + text);
    }

    private AstPrinter() { }
}
