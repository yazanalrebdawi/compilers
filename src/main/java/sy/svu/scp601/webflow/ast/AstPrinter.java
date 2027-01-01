package sy.svu.scp601.webflow.ast;

public final class AstPrinter {
    private final StringBuilder out = new StringBuilder();
    private int indent;

    public String print(Ast.Program program) {
        line("Program start=" + program.startPage);
        indent++;
        for (Ast.RoleDecl role : program.roles) {
            line("Role " + role.name + " allow " + String.join(", ", role.allowedPages));
        }
        for (Ast.PageDecl page : program.pages) {
            line("Page " + page.name
                    + (page.parents.isEmpty() ? "" : " extends " + String.join(", ", page.parents))
                    + (page.roles.isEmpty() ? "" : " roles " + String.join(", ", page.roles))
                    + (page.header == null ? "" : " header " + page.header));
            indent++;
            for (Ast.BodyItem item : page.body) {
                printBody(item);
            }
            indent--;
        }
        for (Ast.ControllerDecl controller : program.controllers) {
            line("Controller " + controller.name + " controls " + controller.page);
            indent++;
            for (Ast.Stmt stmt : controller.body) {
                printStmt(stmt);
            }
            indent--;
        }
        indent--;
        return out.toString();
    }

    private void printBody(Ast.BodyItem item) {
        if (item instanceof Ast.InItem in) {
            line("in " + in.kind + "(" + in.name + ")"
                    + (in.options.isEmpty() ? "" : " " + in.options));
        } else if (item instanceof Ast.OutItem outItem) {
            line("out " + outItem.kind + " " + outItem.value);
        } else if (item instanceof Ast.LinkItem link) {
            line((link.logout ? "logout " : "link ") + link.target + " \"" + link.label + "\"");
        } else if (item instanceof Ast.DataItem data) {
            line("data " + data.name + (data.initial == null ? "" : " = " + data.initial.value));
        }
    }

    private void printStmt(Ast.Stmt stmt) {
        if (stmt instanceof Ast.IfStmt ifStmt) {
            line("if " + expr(ifStmt.condition));
            indent++;
            for (Ast.Stmt child : ifStmt.thenBody) {
                printStmt(child);
            }
            indent--;
            if (!ifStmt.elseBody.isEmpty()) {
                line("else");
                indent++;
                for (Ast.Stmt child : ifStmt.elseBody) {
                    printStmt(child);
                }
                indent--;
            }
        } else if (stmt instanceof Ast.GoStmt go) {
            line("go " + go.target);
        } else if (stmt instanceof Ast.SetStmt set) {
            line("set " + set.name + " = " + expr(set.value));
        } else if (stmt instanceof Ast.ShowStmt show) {
            line("show \"" + show.message + "\"");
        }
    }

    private String expr(Ast.Expr expr) {
        if (expr instanceof Ast.Literal literal) {
            return literal.kind == Ast.Literal.Kind.STRING ? "\"" + literal.value + "\"" : literal.value;
        }
        if (expr instanceof Ast.VarExpr var) {
            return var.name;
        }
        if (expr instanceof Ast.CallExpr call) {
            StringBuilder args = new StringBuilder();
            for (int i = 0; i < call.args.size(); i++) {
                if (i > 0) {
                    args.append(", ");
                }
                args.append(expr(call.args.get(i)));
            }
            return call.name + "(" + args + ")";
        }
        if (expr instanceof Ast.UnaryExpr unary) {
            return unary.op + expr(unary.expr);
        }
        if (expr instanceof Ast.BinaryExpr binary) {
            return "(" + expr(binary.left) + " " + binary.op + " " + expr(binary.right) + ")";
        }
        return "?";
    }

    private void line(String text) {
        out.append("  ".repeat(indent)).append(text).append('\n');
    }
}
