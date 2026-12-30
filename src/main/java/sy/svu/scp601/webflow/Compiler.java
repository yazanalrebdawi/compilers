package sy.svu.scp601.webflow;

import org.antlr.v4.runtime.ANTLRInputStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;
import sy.svu.scp601.webflow.ast.Ast;
import sy.svu.scp601.webflow.ast.AstPrinter;
import sy.svu.scp601.webflow.codegen.CodeGenerator;
import sy.svu.scp601.webflow.error.ErrorHandler;
import sy.svu.scp601.webflow.parser.WebFlowLexer;
import sy.svu.scp601.webflow.parser.WebFlowParser;
import sy.svu.scp601.webflow.semantic.AstBuilder;
import sy.svu.scp601.webflow.semantic.SemanticAnalyzer;
import sy.svu.scp601.webflow.symbol.SymbolTable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Compiler {
    public static final class Result {
        public final ErrorHandler errors;
        public final Ast.Program program;
        public final SymbolTable symbols;
        public final List<Token> tokens;

        public Result(ErrorHandler errors, Ast.Program program, SymbolTable symbols, List<Token> tokens) {
            this.errors = errors;
            this.program = program;
            this.symbols = symbols;
            this.tokens = tokens;
        }

        public boolean ok() {
            return !errors.hasErrors() && program != null;
        }
    }

    public Result compile(String source, Path outputDir, boolean generate) throws Exception {
        ErrorHandler errors = new ErrorHandler();
        ANTLRInputStream input = new ANTLRInputStream(source);
        WebFlowLexer lexer = new WebFlowLexer(input);
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        WebFlowParser parser = new WebFlowParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(errors);
        WebFlowParser.ProgramContext tree = parser.program();
        tokens.fill();
        List<Token> tokenList = new ArrayList<>();
        for (Token token : tokens.getTokens()) {
            if (token.getType() != Token.EOF) {
                tokenList.add(token);
            }
        }
        if (errors.hasErrors()) {
            return new Result(errors, null, null, tokenList);
        }
        Ast.Program program = new AstBuilder().build(tree);
        SymbolTable symbols = new SemanticAnalyzer(errors).analyze(program);
        if (generate && !errors.hasErrors()) {
            new CodeGenerator().generate(symbols, outputDir);
        }
        return new Result(errors, program, symbols, tokenList);
    }

    public String astText(Ast.Program program) {
        return new AstPrinter().print(program);
    }
}
