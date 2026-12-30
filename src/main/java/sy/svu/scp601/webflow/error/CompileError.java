package sy.svu.scp601.webflow.error;

public final class CompileError {
    public final String phase;
    public final int line;
    public final int column;
    public final String message;

    public CompileError(String phase, int line, int column, String message) {
        this.phase = phase;
        this.line = line;
        this.column = column;
        this.message = message;
    }

    @Override
    public String toString() {
        return phase + " error at " + line + ":" + column + " - " + message;
    }
}
