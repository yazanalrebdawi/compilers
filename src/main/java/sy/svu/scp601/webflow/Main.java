package sy.svu.scp601.webflow;

import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.Vocabulary;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length == 0 || has(args, "--help")) {
            printUsage();
            return;
        }
        Path source = Path.of(args[0]);
        if (!Files.exists(source)) {
            System.err.println("Source file not found: " + source);
            System.exit(2);
        }
        Path output = Path.of("generated");
        for (int i = 1; i < args.length - 1; i++) {
            if ("-o".equals(args[i])) {
                output = Path.of(args[i + 1]);
            }
        }
        boolean showTokens = has(args, "--tokens");
        boolean showAst = has(args, "--ast");
        boolean showSymbols = has(args, "--symbols");
        Compiler compiler = new Compiler();
        Compiler.Result result = compiler.compile(Files.readString(source), output, true);
        if (showTokens) {
            Vocabulary vocabulary = sy.svu.scp601.webflow.parser.WebFlowLexer.VOCABULARY;
            for (Token token : result.tokens) {
                System.out.println(token.getLine() + ":" + (token.getCharPositionInLine() + 1)
                        + " " + vocabulary.getSymbolicName(token.getType()) + " " + token.getText());
            }
        }
        if (result.program != null && showAst) {
            System.out.println(compiler.astText(result.program));
        }
        if (result.symbols != null && showSymbols) {
            System.out.println(result.symbols.dump());
        }
        if (!result.ok()) {
            result.errors.printErrors();
            System.exit(1);
        }
        System.out.println("Generated application in " + output.toAbsolutePath());
    }

    private static boolean has(String[] args, String flag) {
        for (String arg : args) {
            if (flag.equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void printUsage() {
        System.out.println("Usage: webflow <source.wf> [-o outputDir] [--tokens] [--ast] [--symbols]");
    }
}
