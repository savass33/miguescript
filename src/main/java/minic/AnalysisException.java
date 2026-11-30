package minic;

final class AnalysisException extends RuntimeException {
    final Diagnostic diagnostic;

    AnalysisException(Diagnostic diagnostic) {
        super(diagnostic.toString());
        this.diagnostic = diagnostic;
    }
}
