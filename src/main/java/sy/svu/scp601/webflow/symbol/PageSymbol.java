package sy.svu.scp601.webflow.symbol;

import sy.svu.scp601.webflow.ast.Ast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PageSymbol {
    public final String name;
    public final List<String> parents;
    public final List<String> roles;
    public final String header;
    public final Ast.PageDecl decl;
    public final Map<String, FieldSymbol> ownFields = new LinkedHashMap<>();
    public final List<Ast.OutItem> ownOutputs = new ArrayList<>();
    public final List<Ast.LinkItem> ownLinks = new ArrayList<>();
    public final Map<String, FieldSymbol> resolvedFields = new LinkedHashMap<>();
    public final List<Ast.OutItem> resolvedOutputs = new ArrayList<>();
    public final List<Ast.LinkItem> resolvedLinks = new ArrayList<>();
    public String controllerName;

    public PageSymbol(Ast.PageDecl decl) {
        this.name = decl.name;
        this.parents = decl.parents;
        this.roles = decl.roles;
        this.header = decl.header;
        this.decl = decl;
    }
}
