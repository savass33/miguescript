package minic;

record Diagnostic(Phase phase, Position position, String message) {
    enum Phase {
        LEXICAL("LÉXICO"), SYNTACTIC("SINTÁTICO"), SEMANTIC("SEMÂNTICO");

        final String label;
        Phase(String label) { this.label = label; }
    }

    @Override public String toString() {
        return "%s [%s] %s".formatted(phase.label, position, message);
    }
}
