package sy.svu.scp601.webflow.symbol;

import sy.svu.scp601.webflow.ast.Ast;

import java.util.List;

public final class FieldSymbol {
    public enum Kind { IN, DATA }

    public final String name;
    public final Kind kind;
    public final Ast.InputKind inputKind;
    public final List<String> options;
    public final Ast.Literal initial;
    public final String ownerPage;
    public final int line;
    public final int column;

    public FieldSymbol(
            String name,
            Kind kind,
            Ast.InputKind inputKind,
            List<String> options,
            Ast.Literal initial,
            String ownerPage,
            int line,
            int column
    ) {
        this.name = name;
        this.kind = kind;
        this.inputKind = inputKind;
        this.options = options;
        this.initial = initial;
        this.ownerPage = ownerPage;
        this.line = line;
        this.column = column;
    }
}
