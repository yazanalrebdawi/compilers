package sy.svu.scp601.webflow.symbol;

import java.util.List;

public final class RoleSymbol {
    public final String name;
    public final List<String> allowedPages;
    public final int line;
    public final int column;

    public RoleSymbol(String name, List<String> allowedPages, int line, int column) {
        this.name = name;
        this.allowedPages = allowedPages;
        this.line = line;
        this.column = column;
    }
}
