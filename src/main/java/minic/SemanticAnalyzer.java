package minic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static minic.Ast.Type.*;

final class SemanticAnalyzer {
    record Entry(String name, Ast.Type type, String scope, Position position) { }
    record Result(List<Entry> symbols, List<Diagnostic> diagnostics) { }

    private static final class Scope {
        final String path;
        final Scope parent;
        final Map<String, Entry> locals = new LinkedHashMap<>();
        int childCount;

        Scope(String path, Scope parent) {
            this.path = path;
            this.parent = parent;
        }

        Scope child() {
            return new Scope(path + "/B" + ++childCount, this);
        }

        Entry lookup(String name) {
            for (Scope current = this; current != null; current = current.parent) {
                Entry entry = current.locals.get(name);
                if (entry != null) return entry;
            }
            return null;
        }
    }

    private final List<Entry> symbols = new ArrayList<>();
    private final List<Diagnostic> diagnostics = new ArrayList<>();

    static Result analyze(Ast.Program program) {
        SemanticAnalyzer checker = new SemanticAnalyzer();
        checker.checkStatements(program.statements(), new Scope("global", null));
        return new Result(List.copyOf(checker.symbols), List.copyOf(checker.diagnostics));
    }

    private void checkStatements(List<Ast.Stmt> statements, Scope scope) {
        for (Ast.Stmt statement : statements) {
            if (statement instanceof Ast.Declaration decl) {
                declare(decl, scope);
            } else if (statement instanceof Ast.Assignment assign) {
                Ast.Type target = resolve(assign.name(), scope);
                Ast.Type value = typeOf(assign.value(), scope);
                checkAssignment(assign.name(), target, value);
            } else if (statement instanceof Ast.Conditional branch) {
                Ast.Type condition = typeOf(branch.condition(), scope);
                if (condition == INT) {
                    error(branch.condition().position(),
                        "Na teoria era só um sim ou não. A condição de na_teoria exige boato, recebeu conta.");
                }
                checkStatements(branch.thenBlock().statements(), scope.child());
                if (branch.elseBlock() != null) {
                    checkStatements(branch.elseBlock().statements(), scope.child());
                }
            }
        }
    }

    private void declare(Ast.Declaration decl, Scope scope) {
        Token name = decl.name();
        Entry previous = scope.locals.get(name.text());
        if (previous != null) {
            error(name.position(), "Botaram o mesmo nome na capa duas vezes. Redeclaração de '" + name.text()
                + "' no mesmo escopo (primeira em " + previous.position() + ").");
        }
        Ast.Type initial = typeOf(decl.initializer(), scope);
        checkAssignment(name, decl.type(), initial);
        if (previous == null) {
            Entry entry = new Entry(name.text(), decl.type(), scope.path, name.position());
            scope.locals.put(name.text(), entry);
            symbols.add(entry);
        }
    }

    private Ast.Type resolve(Token name, Scope scope) {
        Entry entry = scope.lookup(name.text());
        if (entry != null) return entry.type();
        error(name.position(), "Essa contribuição só existe no grupo do WhatsApp. A variável '"
            + name.text() + "' não foi declarada neste ponto.");
        return ERROR;
    }

    private void checkAssignment(Token name, Ast.Type target, Ast.Type value) {
        if (target != ERROR && value != ERROR && target != value) {
            error(name.position(), "Mandaram a parte errada no grupo. '" + name.text() + "' exige " + target.text
                + ", recebeu " + value.text + ".");
        }
    }

    private Ast.Type typeOf(Ast.Expr expr, Scope scope) {
        if (expr instanceof Ast.Literal literal) return literal.type();
        if (expr instanceof Ast.Variable variable) return resolve(variable.name(), scope);
        if (expr instanceof Ast.Unary unary) {
            Ast.Type operand = typeOf(unary.operand(), scope);
            if (operand == ERROR) return ERROR;
            Ast.Type required = unary.operator().text().equals("!") ? BOOL : INT;
            if (operand == required) return required;
            error(unary.position(), "Essa gambiarra não fecha. Operador '" + unary.operator().text()
                + "' exige " + required.text + ", recebeu " + operand.text + ".");
            return ERROR;
        }

        Ast.Binary binary = (Ast.Binary) expr;
        Ast.Type left = typeOf(binary.left(), scope);
        Ast.Type right = typeOf(binary.right(), scope);
        if (left == ERROR || right == ERROR) return ERROR;
        Token op = binary.operator();
        switch (op.text()) {
            case "+", "-", "*", "/" -> { return operands(op, left, right, INT, INT); }
            case "<", "<=", ">", ">=" -> { return operands(op, left, right, INT, BOOL); }
            case "&&", "||" -> { return operands(op, left, right, BOOL, BOOL); }
            case "==", "!=" -> {
                if (left == right) return BOOL;
                error(op.position(), "Na capa parecia igual. Operador '" + op.text() + "' exige tipos iguais, recebeu "
                    + left.text + " e " + right.text + ".");
                return ERROR;
            }
            default -> throw new IllegalStateException("Operador inesperado: " + op.text());
        }
    }

    private Ast.Type operands(Token op, Ast.Type left, Ast.Type right,
                              Ast.Type required, Ast.Type result) {
        if (left == required && right == required) return result;
        error(op.position(), "Essa gambiarra não fecha. Operador '" + op.text() + "' exige dois operandos "
            + required.text + ", recebeu " + left.text + " e " + right.text + ".");
        return ERROR;
    }

    private void error(Position position, String message) {
        diagnostics.add(new Diagnostic(Diagnostic.Phase.SEMANTIC, position, message));
    }
}
