package sy.svu.scp601.webflow.error;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ErrorHandler extends BaseErrorListener {
    private final List<CompileError> errors = new ArrayList<>();

    @Override
    public void syntaxError(
            Recognizer<?, ?> recognizer,
            Object offendingSymbol,
            int line,
            int charPositionInLine,
            String msg,
            RecognitionException e
    ) {
        // the same listener is added to the lexer and the parser, so we check who called it
        String phase = recognizer instanceof Lexer ? "Lexical" : "Syntax";
        errors.add(new CompileError(phase, line, charPositionInLine + 1, msg));
    }

    public void semantic(int line, int column, String message) {
        errors.add(new CompileError("Semantic", line, column, message));
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public List<CompileError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public void printErrors() {
        for (CompileError error : errors) {
            System.err.println(error);
        }
    }
}
