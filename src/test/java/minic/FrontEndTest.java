package minic;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

class FrontEndTest {
    @Test void exampleProducesTreeAndSymbolTable() throws IOException {
        FrontEnd.Result result = analyzeExample("valido.mc");
        assertTrue(result.accepted(), () -> result.diagnostics().toString());
        assertEquals(List.of(
            new SemanticAnalyzer.Entry("nomesNaCapa", Ast.Type.INT, "global", new Position(2, 7)),
            new SemanticAnalyzer.Entry("pessoasQueTrabalharam", Ast.Type.INT, "global", new Position(3, 7)),
            new SemanticAnalyzer.Entry("todoMundoAjudou", Ast.Type.BOOL, "global", new Position(4, 7)),
            new SemanticAnalyzer.Entry("meritoPorPessoa", Ast.Type.INT, "global/B1", new Position(7, 11)),
            new SemanticAnalyzer.Entry("desculpas", Ast.Type.INT, "global/B2", new Position(9, 11)),
            new SemanticAnalyzer.Entry("oGitApagouMinhaParte", Ast.Type.BOOL, "global/B2", new Position(10, 11))
        ), result.symbols());

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        AstPrinter.print(result.tree(), new PrintStream(buffer, true, StandardCharsets.UTF_8));
        String printed = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("Bloco na_teoria"));
        assertTrue(printed.contains("Bloco na_pratica"));
        assertTrue(printed.contains("        Binário +" + System.lineSeparator()
            + "          Literal conta 1" + System.lineSeparator() + "          Binário *"));
        assertTrue(printed.contains("Literal boato migue"));
    }

    @Test void groupingPrecedenceAndAssociativity() {
        FrontEnd.Result result = FrontEnd.analyze("""
            conta a = (2 + 3) * 4;
            conta b = 8 - 3 - 2;
            boato c = !migue || procede && a <= b;
            """);
        assertTrue(result.accepted());
        Ast.Binary product = initializer(result, 0);
        assertEquals("*", product.operator().text());
        assertEquals("+", assertInstanceOf(Ast.Binary.class, product.left()).operator().text());
        Ast.Binary difference = initializer(result, 1);
        assertInstanceOf(Ast.Binary.class, difference.left());
        assertInstanceOf(Ast.Literal.class, difference.right());
        Ast.Binary or = initializer(result, 2);
        assertEquals("||", or.operator().text());
        assertInstanceOf(Ast.Unary.class, or.left());
        Ast.Binary and = assertInstanceOf(Ast.Binary.class, or.right());
        assertEquals("&&", and.operator().text());
        assertEquals("<=", assertInstanceOf(Ast.Binary.class, and.right()).operator().text());
    }

    @Test void parentScopeShadowingAndNestedIfWithoutElse() {
        FrontEnd.Result result = FrontEnd.analyze("""
            conta x = 4;
            na_teoria (procede) {
                boato x = x > 0;
                na_teoria (x) {
                    x = migue;
                }
            } na_pratica {
                x = -x / 2;
            }
            x = x + 1;
            """);
        assertTrue(result.accepted(), () -> result.diagnostics().toString());
        assertEquals(List.of("global", "global/B1"),
            result.symbols().stream().map(SemanticAnalyzer.Entry::scope).toList());
    }

    @Test void separateBranchesCanDeclareSameName() {
        FrontEnd.Result result = FrontEnd.analyze(
            "na_teoria (procede) { conta x = 1; } na_pratica { boato x = migue; }");
        assertTrue(result.accepted());
        assertEquals(List.of("global/B1", "global/B2"),
            result.symbols().stream().map(SemanticAnalyzer.Entry::scope).toList());
    }

    @Test void keywordsRequireWholeWordAndCommentsAreSkipped() {
        FrontEnd.Result result = FrontEnd.analyze("conta contaTotal = 3; // @ } \r\nboato na_teoriaX = contaTotal >= 2;");
        assertTrue(result.accepted());
        assertEquals(new Position(2, 7), result.symbols().get(1).position());
    }

    @Test void emptyProgramHasNoSymbols() {
        FrontEnd.Result result = FrontEnd.analyze("// vazio");
        assertTrue(result.accepted());
        assertNotNull(result.tree());
        assertTrue(result.symbols().isEmpty());
    }

    @Test void invalidExamplesShowTheCorrectPhase() throws IOException {
        FrontEnd.Result lexical = analyzeExample("erro_lexico.mc");
        check(lexical, Diagnostic.Phase.LEXICAL, 1, 17,
            "Nem no grupo mandaram esse símbolo. Caractere inválido '@'.");
        assertNull(lexical.tree());

        FrontEnd.Result syntactic = analyzeExample("erro_sintatico.mc");
        check(syntactic, Diagnostic.Phase.SYNTACTIC, 2, 1,
            "Essa desculpa veio fora de ordem. Token inesperado: 'boato'.");
        assertNull(syntactic.tree());

        FrontEnd.Result semantic = analyzeExample("erro_semantico.mc");
        assertFalse(semantic.accepted());
        assertNotNull(semantic.tree());
        assertEquals(1, semantic.symbols().size());
        assertEquals(List.of(Diagnostic.Phase.SEMANTIC, Diagnostic.Phase.SEMANTIC),
            semantic.diagnostics().stream().map(Diagnostic::phase).toList());
        assertEquals(List.of(new Position(1, 14), new Position(2, 1)),
            semantic.diagnostics().stream().map(Diagnostic::position).toList());
        assertEquals("Essa contribuição só existe no grupo do WhatsApp. "
            + "A variável 'contribuicaoDoPedro' não foi declarada neste ponto.",
            semantic.diagnostics().get(0).message());
        assertTrue(semantic.diagnostics().get(1).message().contains("'nota' exige conta, recebeu boato."));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPrograms")
    void rejectsWithPreciseDiagnostics(String description, String code, Diagnostic.Phase phase,
                                       int line, int column, String expectedMessage) {
        check(FrontEnd.analyze(code), phase, line, column, expectedMessage);
    }

    static Stream<Arguments> invalidPrograms() {
        var syntax = Diagnostic.Phase.SYNTACTIC;
        var semantic = Diagnostic.Phase.SEMANTIC;
        return Stream.of(
            Arguments.of("bloco sem fechamento", "na_teoria (procede) {\n", syntax, 2, 1, "fim do arquivo"),
            Arguments.of("expressão ausente", "conta x = ;", syntax, 1, 11, "';'"),
            Arguments.of("chaves obrigatórias", "na_teoria (procede) x = 1;", syntax, 1, 21, "'x'"),
            Arguments.of("na_pratica isolado", "na_pratica { }", syntax, 1, 1, "'na_pratica'"),
            Arguments.of("tipo da sintaxe antiga", "int x = 1;", syntax, 1, 5, "'x'"),
            Arguments.of("uso antes da declaração", "x = 1;\nconta x = 2;", semantic, 1, 1, "não foi declarada"),
            Arguments.of("autorreferência", "conta x = x;", semantic, 1, 11, "não foi declarada"),
            Arguments.of("redeclarada", "conta x = 1;\nconta x = 2;", semantic, 2, 7, "primeira em 1:7"),
            Arguments.of("tipo do inicializador", "conta x = migue;", semantic, 1, 7, "exige conta, recebeu boato"),
            Arguments.of("tipo da condição", "na_teoria (42) { }", semantic, 1, 12, "na_teoria exige boato"),
            Arguments.of("operandos aritméticos", "conta x = procede + 1;", semantic, 1, 19, "dois operandos conta"),
            Arguments.of("operandos relacionais", "boato x = procede < 1;", semantic, 1, 19, "dois operandos conta"),
            Arguments.of("operandos lógicos", "boato x = 2 && procede;", semantic, 1, 13, "dois operandos boato"),
            Arguments.of("operador unário", "boato x = !3;", semantic, 1, 11, "exige boato"),
            Arguments.of("igualdade de tipos diferentes", "boato x = 3 == procede;", semantic, 1, 13, "tipos iguais"),
            Arguments.of("nome de ramo irmão", "na_teoria (procede) { conta x = 1; } na_pratica { x = 2; }",
                semantic, 1, 51, "não foi declarada"),
            Arguments.of("nome após sair do bloco", "na_teoria (procede) { conta x = 1; }\nx = 2;",
                semantic, 2, 1, "não foi declarada")
        );
    }

    private static Ast.Binary initializer(FrontEnd.Result result, int index) {
        var declaration = assertInstanceOf(Ast.Declaration.class, result.tree().statements().get(index));
        return assertInstanceOf(Ast.Binary.class, declaration.initializer());
    }

    private static FrontEnd.Result analyzeExample(String file) throws IOException {
        return FrontEnd.analyze(Files.readString(Path.of("exemplos", file), StandardCharsets.UTF_8));
    }

    private static void check(FrontEnd.Result result, Diagnostic.Phase phase, int line, int column,
                              String expectedMessage) {
        assertFalse(result.accepted());
        assertEquals(1, result.diagnostics().size(), () -> result.diagnostics().toString());
        Diagnostic diagnostic = result.diagnostics().get(0);
        assertEquals(phase, diagnostic.phase());
        assertEquals(new Position(line, column), diagnostic.position());
        assertTrue(diagnostic.message().contains(expectedMessage), diagnostic.message());
    }
}
