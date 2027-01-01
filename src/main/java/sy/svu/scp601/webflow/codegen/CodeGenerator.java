package sy.svu.scp601.webflow.codegen;

import sy.svu.scp601.webflow.ast.Ast;
import sy.svu.scp601.webflow.symbol.FieldSymbol;
import sy.svu.scp601.webflow.symbol.PageSymbol;
import sy.svu.scp601.webflow.symbol.SymbolTable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CodeGenerator {
    // the page whose controller is being generated (to know which fields are passwords)
    private PageSymbol currentPage;

    public void generate(SymbolTable table, Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        write(outputDir.resolve("helpers.php"), helpers());
        write(outputDir.resolve("index.php"), index(table.startPage));
        write(outputDir.resolve("style.css"), css());
        for (PageSymbol page : table.pages.values()) {
            write(outputDir.resolve(page.name + ".php"), pagePhp(page, table));
            if (hasOwnInputs(page)) {
                write(outputDir.resolve(page.name + ".html"), pageHtml(page, table));
            }
        }
        for (var controller : table.controllers.values()) {
            write(outputDir.resolve(controller.name + ".php"), controllerPhp(controller.decl, table));
        }
        if (hasLogout(table)) {
            write(outputDir.resolve("logout.php"), logoutPhp(table));
        }
    }

    private boolean hasLogout(SymbolTable table) {
        for (PageSymbol page : table.pages.values()) {
            for (Ast.LinkItem link : page.resolvedLinks) {
                if (link.logout) {
                    return true;
                }
            }
        }
        return false;
    }

    // logout.php?to=page  ends the session and opens the page.
    // "to" must be one of our pages, so the link cannot send the user to another site.
    private String logoutPhp(SymbolTable table) {
        return """
                <?php
                require_once __DIR__ . '/helpers.php';
                webflow_boot();
                $pages = %s;
                $to = $_GET['to'] ?? '';
                if (!in_array($to, $pages, true)) {
                    $to = '%s';
                }
                webflow_logout();
                webflow_go($to . '.php');
                """.formatted(phpArray(new ArrayList<>(table.pages.keySet())), phpString(table.startPage));
    }

    private boolean hasOwnInputs(PageSymbol page) {
        return page.ownFields.values().stream().anyMatch(field -> field.kind == FieldSymbol.Kind.IN);
    }

    private String index(String startPage) {
        return """
                <?php
                require_once __DIR__ . '/helpers.php';
                webflow_boot();
                header('Location: %s.php');
                exit;
                """.formatted(startPage);
    }

    private String pagePhp(PageSymbol page, SymbolTable table) {
        StringBuilder php = new StringBuilder();
        php.append("""
                <?php
                require_once __DIR__ . '/helpers.php';
                webflow_boot();
                """);
        if (!page.roles.isEmpty()) {
            php.append("$allowedRoles = ").append(phpArray(page.roles)).append(";\n");
            php.append("webflow_require_roles($allowedRoles, '").append(table.startPage).append(".php');\n");
        }
        php.append("webflow_seed(").append(dataSeed(page)).append(");\n");
        php.append("$flash = webflow_take_flash();\n");
        php.append("?>\n");
        php.append(document(page, table, true));
        return php.toString();
    }

    private String pageHtml(PageSymbol page, SymbolTable table) {
        return document(page, table, false);
    }

    private String document(PageSymbol page, SymbolTable table, boolean dynamic) {
        String title = page.header == null ? page.name : page.header;
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n");
        html.append("<meta charset=\"UTF-8\">\n");
        html.append("<title>").append(escape(title)).append("</title>\n");
        html.append("<link rel=\"stylesheet\" href=\"style.css\">\n");
        html.append("</head>\n<body>\n<main class=\"card\">\n");
        if (dynamic) {
            html.append("<?php if ($flash !== ''): ?>\n");
            html.append("<p class=\"flash\"><?= htmlspecialchars($flash, ENT_QUOTES, 'UTF-8') ?></p>\n");
            html.append("<?php endif; ?>\n");
        }
        html.append("<h1>").append(escape(title)).append("</h1>\n");
        for (Ast.OutItem out : page.resolvedOutputs) {
            html.append(renderOutput(out, dynamic));
        }
        String controller = page.controllerName;
        List<FieldSymbol> inputs = page.ownFields.values().stream()
                .filter(field -> field.kind == FieldSymbol.Kind.IN)
                .toList();
        if (controller != null && !inputs.isEmpty()) {
            html.append("<form action=\"").append(escape(controller)).append(".php\" method=\"post\">\n");
            for (FieldSymbol field : inputs) {
                html.append(renderInput(field, dynamic));
            }
            html.append("<button type=\"submit\">Send</button>\n</form>\n");
        }
        if (!page.resolvedLinks.isEmpty()) {
            html.append("<nav class=\"links\">\n");
            for (Ast.LinkItem link : page.resolvedLinks) {
                String href = link.logout ? "logout.php?to=" + link.target : link.target + ".php";
                html.append("<a href=\"").append(escape(href)).append("\">")
                        .append(escape(link.label)).append("</a>\n");
            }
            html.append("</nav>\n");
        }
        html.append("</main>\n</body>\n</html>\n");
        return html.toString();
    }

    private String renderOutput(Ast.OutItem out, boolean dynamic) {
        return switch (out.kind) {
            case HEADING -> "<h2>" + escape(out.value) + "</h2>\n";
            case IMAGE -> "<img src=\"" + escape(out.value) + "\" alt=\"\">\n";
            case TEXT_LITERAL -> "<p>" + escape(out.value) + "</p>\n";
            case TEXT_VAR -> dynamic
                    ? "<p><?= htmlspecialchars((string) webflow_val('" + phpString(out.value) + "'), ENT_QUOTES, 'UTF-8') ?></p>\n"
                    : "<p></p>\n";
        };
    }

    private String renderInput(FieldSymbol field, boolean dynamic) {
        String name = escape(field.name);
        String label = "<label>" + name;
        String value = dynamic
                ? "<?= htmlspecialchars((string) webflow_val('" + phpString(field.name) + "'), ENT_QUOTES, 'UTF-8') ?>"
                : "";
        return switch (field.inputKind) {
            case PASSWORD -> label + "<br><input type=\"password\" name=\"" + name + "\"></label>\n";
            case TEXTAREA -> label + "<br><textarea name=\"" + name + "\">" + value + "</textarea></label>\n";
            case CHECKBOX -> label + "<br><input type=\"hidden\" name=\"" + name + "\" value=\"\">"
                    + "<input type=\"checkbox\" name=\"" + name + "\" value=\"1\""
                    + (dynamic ? " <?= webflow_val('" + phpString(field.name) + "') === '1' ? 'checked' : '' ?>" : "")
                    + "></label>\n";
            case RADIO -> renderChoices(field, true, dynamic);
            case SELECT -> renderChoices(field, false, dynamic);
            default -> label + "<br><input type=\"text\" name=\"" + name + "\" value=\"" + value + "\"></label>\n";
        };
    }

    private String renderChoices(FieldSymbol field, boolean radio, boolean dynamic) {
        StringBuilder html = new StringBuilder();
        html.append("<fieldset><legend>").append(escape(field.name)).append("</legend>\n");
        if (!radio) {
            html.append("<select name=\"").append(escape(field.name)).append("\">\n");
        }
        for (String option : field.options) {
            if (radio) {
                html.append("<label><input type=\"radio\" name=\"").append(escape(field.name))
                        .append("\" value=\"").append(escape(option)).append("\"");
                if (dynamic) {
                    html.append(" <?= webflow_val('").append(phpString(field.name)).append("') === '")
                            .append(phpString(option)).append("' ? 'checked' : '' ?>");
                }
                html.append("> ").append(escape(option)).append("</label>\n");
            } else {
                html.append("<option value=\"").append(escape(option)).append("\"");
                if (dynamic) {
                    html.append(" <?= webflow_val('").append(phpString(field.name)).append("') === '")
                            .append(phpString(option)).append("' ? 'selected' : '' ?>");
                }
                html.append(">").append(escape(option)).append("</option>\n");
            }
        }
        if (!radio) {
            html.append("</select>\n");
        }
        html.append("</fieldset>\n");
        return html.toString();
    }

    private String controllerPhp(Ast.ControllerDecl controller, SymbolTable table) {
        PageSymbol page = table.pages.get(controller.page);
        StringBuilder php = new StringBuilder();
        php.append("""
                <?php
                require_once __DIR__ . '/helpers.php';
                webflow_boot();
                """);
        php.append("webflow_seed(").append(dataSeed(page)).append(");\n");
        currentPage = page;
        for (FieldSymbol field : page.resolvedFields.values()) {
            // a password is not copied to the session; the controller reads it from $_POST
            if (field.kind == FieldSymbol.Kind.IN && field.inputKind != Ast.InputKind.PASSWORD) {
                php.append("if (array_key_exists('").append(phpString(field.name)).append("', $_POST)) {\n");
                php.append("    webflow_set('").append(phpString(field.name)).append("', $_POST['")
                        .append(phpString(field.name)).append("']);\n");
                php.append("}\n");
            }
        }
        php.append(statements(controller.body, page, 0));
        php.append("webflow_go('").append(phpString(controller.page)).append(".php');\n");
        return php.toString();
    }

    private String statements(List<Ast.Stmt> statements, PageSymbol page, int indent) {
        StringBuilder php = new StringBuilder();
        for (Ast.Stmt stmt : statements) {
            php.append(" ".repeat(indent));
            if (stmt instanceof Ast.IfStmt ifStmt) {
                php.append("if (").append(expr(ifStmt.condition)).append(") {\n");
                php.append(statements(ifStmt.thenBody, page, indent + 4));
                php.append(" ".repeat(indent)).append("}");
                if (!ifStmt.elseBody.isEmpty()) {
                    php.append(" else {\n");
                    php.append(statements(ifStmt.elseBody, page, indent + 4));
                    php.append(" ".repeat(indent)).append("}");
                }
                php.append("\n");
            } else if (stmt instanceof Ast.GoStmt go) {
                php.append("webflow_go('").append(phpString(go.target)).append(".php');\n");
            } else if (stmt instanceof Ast.SetStmt set) {
                php.append("webflow_set('").append(phpString(set.name)).append("', ")
                        .append(expr(set.value)).append(");\n");
            } else if (stmt instanceof Ast.ShowStmt show) {
                php.append("webflow_flash('").append(phpString(show.message)).append("');\n");
            }
        }
        return php.toString();
    }

    private String expr(Ast.Expr expr) {
        if (expr instanceof Ast.Literal literal) {
            return switch (literal.kind) {
                case STRING -> "'" + phpString(literal.value) + "'";
                case INT -> literal.value;
                case BOOL -> "true".equals(literal.value) ? "true" : "false";
            };
        }
        if (expr instanceof Ast.VarExpr var) {
            if (isPassword(var.name)) {
                return "webflow_post('" + phpString(var.name) + "')";
            }
            return "webflow_val('" + phpString(var.name) + "')";
        }
        if (expr instanceof Ast.CallExpr call) {
            List<String> args = new ArrayList<>();
            for (Ast.Expr arg : call.args) {
                args.add(expr(arg));
            }
            return "webflow_" + call.name + "(" + String.join(", ", args) + ")";
        }
        if (expr instanceof Ast.UnaryExpr unary) {
            if ("not".equals(unary.op)) {
                return "(!" + expr(unary.expr) + ")";
            }
            return "(-webflow_num(" + expr(unary.expr) + "))";
        }
        if (expr instanceof Ast.BinaryExpr binary) {
            String left = expr(binary.left);
            String right = expr(binary.right);
            return switch (binary.op) {
                case "and" -> "(" + left + " && " + right + ")";
                case "or" -> "(" + left + " || " + right + ")";
                // a value from a form is a string: webflow_num turns it into a number (0 if it is not one)
                case "+", "-", "*" -> "(webflow_num(" + left + ") " + binary.op + " webflow_num(" + right + "))";
                case "/" -> "webflow_div(" + left + ", " + right + ")";
                default -> "(" + left + " " + binary.op + " " + right + ")";
            };
        }
        return "null";
    }

    private boolean isPassword(String name) {
        if (currentPage == null) {
            return false;
        }
        FieldSymbol field = currentPage.resolvedFields.get(name);
        return field != null && field.kind == FieldSymbol.Kind.IN && field.inputKind == Ast.InputKind.PASSWORD;
    }

    private String dataSeed(PageSymbol page) {
        StringBuilder seed = new StringBuilder("[");
        boolean first = true;
        for (FieldSymbol field : page.resolvedFields.values()) {
            if (field.kind != FieldSymbol.Kind.DATA) {
                continue;
            }
            if (!first) {
                seed.append(", ");
            }
            first = false;
            String value = field.initial == null ? "''" : expr(field.initial);
            seed.append("'").append(phpString(field.name)).append("' => ").append(value);
        }
        seed.append("]");
        return seed.toString();
    }

    private String phpArray(List<String> values) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                out.append(", ");
            }
            out.append("'").append(phpString(values.get(i))).append("'");
        }
        out.append("]");
        return out.toString();
    }

    private String helpers() {
        return """
                <?php
                function webflow_boot(): void {
                    if (session_status() !== PHP_SESSION_ACTIVE) {
                        session_start();
                    }
                    if (!array_key_exists('flash', $_SESSION)) {
                        $_SESSION['flash'] = '';
                    }
                    if (!array_key_exists('role', $_SESSION)) {
                        $_SESSION['role'] = null;
                    }
                    if (!headers_sent()) {
                        header('Content-Type: text/html; charset=UTF-8');
                    }
                }

                function webflow_val(string $name): mixed {
                    return $_SESSION[$name] ?? '';
                }

                function webflow_set(string $name, mixed $value): void {
                    if ($name === 'role') {
                        // new session id when the role changes (protects against session fixation)
                        session_regenerate_id(true);
                    }
                    $_SESSION[$name] = $value;
                }

                function webflow_post(string $name): mixed {
                    return $_POST[$name] ?? '';
                }

                function webflow_logout(): void {
                    $_SESSION = [];
                    session_regenerate_id(true);
                    $_SESSION['flash'] = '';
                    $_SESSION['role'] = null;
                }

                function webflow_num(mixed $value): int|float {
                    return is_numeric($value) ? $value + 0 : 0;
                }

                function webflow_div(mixed $a, mixed $b): int|float {
                    $divisor = webflow_num($b);
                    return $divisor == 0 ? 0 : webflow_num($a) / $divisor;
                }

                function webflow_flash(string $message): void {
                    $_SESSION['flash'] = $message;
                }

                function webflow_take_flash(): string {
                    $message = (string) ($_SESSION['flash'] ?? '');
                    unset($_SESSION['flash']);
                    return $message;
                }

                function webflow_go(string $page): void {
                    header('Location: ' . $page);
                    exit;
                }

                function webflow_seed(array $defaults): void {
                    foreach ($defaults as $name => $value) {
                        if (!array_key_exists($name, $_SESSION)) {
                            $_SESSION[$name] = $value;
                        }
                    }
                }

                function webflow_require_role(string $role, string $startPage): void {
                    webflow_require_roles([$role], $startPage);
                }

                function webflow_require_roles(array $allowed, string $startPage): void {
                    $role = $_SESSION['role'] ?? null;
                    if ($role === null || $role === '' || !in_array($role, $allowed, true)) {
                        webflow_flash('Access denied');
                        webflow_go($startPage);
                    }
                }

                function webflow_valid(mixed $a, mixed $b): bool {
                    return trim((string) $a) !== '' && trim((string) $b) !== '';
                }

                function webflow_empty(mixed $value): bool {
                    return trim((string) $value) === '';
                }

                function webflow_equals(mixed $a, mixed $b): bool {
                    return (string) $a === (string) $b;
                }
                """;
    }

    private String css() {
        return """
                body { font-family: Georgia, serif; background: #f4f1ea; color: #1d1a16; margin: 0; }
                .card { max-width: 640px; margin: 48px auto; background: #fff; padding: 32px; border: 1px solid #ddd4c6; }
                h1 { margin-top: 0; }
                label, fieldset { display: block; margin: 16px 0; }
                input[type=text], input[type=password], textarea, select { width: 100%; padding: 8px; box-sizing: border-box; }
                button { background: #1d4e4a; color: white; border: 0; padding: 10px 16px; cursor: pointer; }
                .flash { background: #fff4d6; border: 1px solid #e2c56a; padding: 10px; }
                .links { margin-top: 24px; display: flex; gap: 16px; }
                a { color: #1d4e4a; }
                """;
    }

    private String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String phpString(String text) {
        return text.replace("\\", "\\\\").replace("'", "\\'");
    }

    private void write(Path path, String content) throws IOException {
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }
}
