package minic;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) {
        System.exit(run(args));
    }

    private static int run(String[] args) {
        String usage = "Uso: java -jar analisador.jar --arquivo CAMINHO | --entrada TEXTO | --stdin";
        if (args.length == 1 && args[0].equals("--help")) {
            System.out.println("MiguéScript - analisador léxico, sintático e semântico");
            System.out.println(usage);
            return 0;
        }

        String code;
        try {
            if (args.length == 2 && args[0].equals("--arquivo")) {
                code = Files.readString(Path.of(args[1]), StandardCharsets.UTF_8);
            } else if (args.length == 2 && args[0].equals("--entrada")) {
                code = args[1];
            } else if (args.length == 1 && args[0].equals("--stdin")) {
                code = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
            } else {
                System.err.println(usage);
                return 2;
            }
        } catch (IOException | InvalidPathException error) {
            System.err.println("Falha ao ler a entrada: " + error.getMessage());
            return 2;
        }
        // Aceita arquivos UTF-8 tanto com quanto sem a marca usada por alguns editores.
        if (code.startsWith("\uFEFF")) code = code.substring(1);

        FrontEnd.Result result = FrontEnd.analyze(code);
        if (result.tree() != null) {
            System.out.println("ÁRVORE SINTÁTICA ABSTRATA");
            AstPrinter.print(result.tree(), System.out);
            System.out.println();
            System.out.println("TABELA DE SÍMBOLOS");
            System.out.println("Nome | Tipo | Escopo | Linha:coluna");
            for (SemanticAnalyzer.Entry entry : result.symbols()) {
                System.out.printf("%s | %s | %s | %s%n", entry.name(), entry.type().text,
                    entry.scope(), entry.position());
            }
            if (result.symbols().isEmpty()) System.out.println("(sem declarações)");
        }
        if (!result.accepted()) {
            System.out.println();
            System.out.println("DIAGNÓSTICOS");
            result.diagnostics().forEach(System.out::println);
        }
        System.out.println();
        System.out.println("RESULTADO: " + (result.accepted() ? "ACEITO" : "REJEITADO"));
        return result.accepted() ? 0 : 1;
    }

    private Main() { }
}
