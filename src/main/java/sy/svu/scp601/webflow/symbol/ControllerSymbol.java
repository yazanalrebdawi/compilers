package sy.svu.scp601.webflow.symbol;

import sy.svu.scp601.webflow.ast.Ast;

public final class ControllerSymbol {
    public final String name;
    public final String page;
    public final Ast.ControllerDecl decl;

    public ControllerSymbol(Ast.ControllerDecl decl) {
        this.name = decl.name;
        this.page = decl.page;
        this.decl = decl;
    }
}
