package minic;

import java.io.StringReader;
import java.util.List;
import java_cup.runtime.ComplexSymbolFactory;

final class FrontEnd {
    record Result(Ast.Program tree, List<SemanticAnalyzer.Entry> symbols, List<Diagnostic> diagnostics) {
        boolean accepted() { return diagnostics.isEmpty(); }
    }

    static Result analyze(String code) {
        try {
            ComplexSymbolFactory symbols = new ComplexSymbolFactory();
            Lexer lexer = new Lexer(new StringReader(code), symbols);
            Ast.Program tree = (Ast.Program) new Parser(lexer, symbols).parse().value;
            SemanticAnalyzer.Result checked = SemanticAnalyzer.analyze(tree);
            return new Result(tree, checked.symbols(), checked.diagnostics());
        } catch (AnalysisException error) {
            return new Result(null, List.of(), List.of(error.diagnostic));
        } catch (Exception error) {
            throw new IllegalStateException("Falha interna na análise.", error);
        }
    }

    private FrontEnd() { }
}
