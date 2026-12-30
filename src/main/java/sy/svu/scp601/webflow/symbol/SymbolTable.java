package sy.svu.scp601.webflow.symbol;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SymbolTable {
    public String startPage;
    public final Map<String, RoleSymbol> roles = new LinkedHashMap<>();
    public final Map<String, PageSymbol> pages = new LinkedHashMap<>();
    public final Map<String, ControllerSymbol> controllers = new LinkedHashMap<>();
    public final Map<String, String> pageControllers = new LinkedHashMap<>();

    public String dump() {
        StringBuilder out = new StringBuilder();
        out.append("Symbol Table\n");
        out.append("start = ").append(startPage).append('\n');
        out.append("roles:\n");
        for (RoleSymbol role : roles.values()) {
            out.append("  ").append(role.name).append(" -> ").append(role.allowedPages).append('\n');
        }
        out.append("pages:\n");
        for (PageSymbol page : pages.values()) {
            out.append("  page ").append(page.name);
            if (!page.parents.isEmpty()) {
                out.append(" extends ").append(page.parents);
            }
            if (!page.roles.isEmpty()) {
                out.append(" roles ").append(page.roles);
            }
            if (page.controllerName != null) {
                out.append(" controller=").append(page.controllerName);
            }
            out.append('\n');
            for (FieldSymbol field : page.resolvedFields.values()) {
                out.append("    ").append(field.kind).append(' ').append(field.name)
                        .append(" owner=").append(field.ownerPage).append('\n');
            }
        }
        out.append("controllers:\n");
        for (ControllerSymbol controller : controllers.values()) {
            out.append("  ").append(controller.name).append(" controls ").append(controller.page).append('\n');
        }
        return out.toString();
    }
}
