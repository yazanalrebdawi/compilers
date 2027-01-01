package sy.svu.scp601.webflow.semantic;

import sy.svu.scp601.webflow.ast.Ast;
import sy.svu.scp601.webflow.error.ErrorHandler;
import sy.svu.scp601.webflow.symbol.ControllerSymbol;
import sy.svu.scp601.webflow.symbol.FieldSymbol;
import sy.svu.scp601.webflow.symbol.PageSymbol;
import sy.svu.scp601.webflow.symbol.RoleSymbol;
import sy.svu.scp601.webflow.symbol.SymbolTable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SemanticAnalyzer {
    private final ErrorHandler errors;

    public SemanticAnalyzer(ErrorHandler errors) {
        this.errors = errors;
    }

    public SymbolTable analyze(Ast.Program program) {
        SymbolTable table = new SymbolTable();
        table.startPage = program.startPage;
        collectRoles(program, table);
        collectPages(program, table);
        collectControllers(program, table);
        if (!table.pages.containsKey(program.startPage)) {
            errors.semantic(program.line, program.column, "start page '" + program.startPage + "' is not defined");
        }
        resolveInheritance(table);
        checkRoles(table);
        for (ControllerSymbol controller : table.controllers.values()) {
            PageSymbol page = table.pages.get(controller.page);
            if (page != null) {
                checkStatements(controller.decl.body, page, table);
            }
        }
        checkPagesNeedControllers(table);
        return table;
    }

    private void collectRoles(Ast.Program program, SymbolTable table) {
        for (Ast.RoleDecl role : program.roles) {
            if (table.roles.containsKey(role.name)) {
                errors.semantic(role.line, role.column, "duplicate role '" + role.name + "'");
                continue;
            }
            table.roles.put(role.name, new RoleSymbol(role.name, role.allowedPages, role.line, role.column));
        }
    }

    private void collectPages(Ast.Program program, SymbolTable table) {
        for (Ast.PageDecl page : program.pages) {
            if (table.pages.containsKey(page.name)) {
                errors.semantic(page.line, page.column, "duplicate page '" + page.name + "'");
                continue;
            }
            PageSymbol symbol = new PageSymbol(page);
            Set<String> ownNames = new HashSet<>();
            for (Ast.BodyItem item : page.body) {
                if (item instanceof Ast.OutItem out) {
                    symbol.ownOutputs.add(out);
                } else if (item instanceof Ast.LinkItem link) {
                    symbol.ownLinks.add(link);
                }
                if (item instanceof Ast.InItem in) {
                    if (!ownNames.add(in.name)) {
                        errors.semantic(in.line, in.column, "duplicate field '" + in.name + "' on page '" + page.name + "'");
                        continue;
                    }
                    symbol.ownFields.put(in.name, new FieldSymbol(
                            in.name, FieldSymbol.Kind.IN, in.kind, in.options, null, page.name, in.line, in.column
                    ));
                } else if (item instanceof Ast.DataItem data) {
                    if (!ownNames.add(data.name)) {
                        errors.semantic(data.line, data.column, "duplicate field '" + data.name + "' on page '" + page.name + "'");
                        continue;
                    }
                    symbol.ownFields.put(data.name, new FieldSymbol(
                            data.name, FieldSymbol.Kind.DATA, null, List.of(), data.initial, page.name, data.line, data.column
                    ));
                }
            }
            table.pages.put(page.name, symbol);
        }
    }

    private void collectControllers(Ast.Program program, SymbolTable table) {
        for (Ast.ControllerDecl controller : program.controllers) {
            if (table.controllers.containsKey(controller.name)) {
                errors.semantic(controller.line, controller.column, "duplicate controller '" + controller.name + "'");
                continue;
            }
            if (!table.pages.containsKey(controller.page)) {
                errors.semantic(controller.line, controller.column, "controller '" + controller.name + "' controls unknown page '" + controller.page + "'");
            } else if (table.pageControllers.containsKey(controller.page)) {
                errors.semantic(controller.line, controller.column, "page '" + controller.page + "' already has controller '" + table.pageControllers.get(controller.page) + "'");
            } else {
                table.pageControllers.put(controller.page, controller.name);
                table.pages.get(controller.page).controllerName = controller.name;
            }
            table.controllers.put(controller.name, new ControllerSymbol(controller));
        }
    }

    private void resolveInheritance(SymbolTable table) {
        for (PageSymbol page : table.pages.values()) {
            Set<String> seen = new HashSet<>();
            for (String parent : page.parents) {
                if (!seen.add(parent)) {
                    errors.semantic(page.decl.line, page.decl.column, "page '" + page.name + "' extends '" + parent + "' more than once");
                }
                if (!table.pages.containsKey(parent)) {
                    errors.semantic(page.decl.line, page.decl.column, "page '" + page.name + "' extends unknown page '" + parent + "'");
                }
                if (parent.equals(page.name)) {
                    errors.semantic(page.decl.line, page.decl.column, "page '" + page.name + "' cannot extend itself");
                }
            }
        }
        Set<String> visiting = new HashSet<>();
        Set<String> visited = new HashSet<>();
        for (String name : table.pages.keySet()) {
            resolvePage(name, table, visiting, visited);
        }
    }

    private void resolvePage(String name, SymbolTable table, Set<String> visiting, Set<String> visited) {
        if (visited.contains(name) || !table.pages.containsKey(name)) {
            return;
        }
        if (!visiting.add(name)) {
            errors.semantic(table.pages.get(name).decl.line, table.pages.get(name).decl.column, "inheritance cycle involving page '" + name + "'");
            return;
        }
        PageSymbol page = table.pages.get(name);
        Map<String, FieldSymbol> resolved = new LinkedHashMap<>();
        List<Ast.OutItem> outputs = new ArrayList<>();
        List<Ast.LinkItem> links = new ArrayList<>();
        Set<String> contributed = new HashSet<>();
        for (String parentName : page.parents) {
            resolvePage(parentName, table, visiting, visited);
            PageSymbol parent = table.pages.get(parentName);
            if (parent == null) {
                continue;
            }
            for (FieldSymbol field : parent.resolvedFields.values()) {
                resolved.putIfAbsent(field.name, field);
            }
            collectOwnPresentation(parentName, table, outputs, links, contributed);
        }
        for (FieldSymbol own : page.ownFields.values()) {
            resolved.put(own.name, own);
        }
        for (Ast.OutItem out : page.ownOutputs) {
            outputs.add(out);
            if (out.kind == Ast.OutputKind.TEXT_VAR && !isSessionVariable(out.value, resolved, table)) {
                errors.semantic(out.line, out.column, "unknown output variable '" + out.value + "' on page '" + page.name + "'");
            } else if (out.kind == Ast.OutputKind.TEXT_VAR && isPassword(out.value, table)) {
                errors.semantic(out.line, out.column, "password field '" + out.value + "' cannot be shown on a page");
            }
        }
        for (Ast.LinkItem link : page.ownLinks) {
            links.add(link);
            if (!table.pages.containsKey(link.target)) {
                errors.semantic(link.line, link.column, "link target '" + link.target + "' is not a page");
            } else if (link.logout && !table.pages.get(link.target).roles.isEmpty()) {
                errors.semantic(link.line, link.column, "logout target '" + link.target + "' needs a role, but after logout there is no role");
            }
        }
        page.resolvedFields.putAll(resolved);
        page.resolvedOutputs.addAll(outputs);
        page.resolvedLinks.addAll(links);
        visiting.remove(name);
        visited.add(name);
    }

    private void checkRoles(SymbolTable table) {
        for (RoleSymbol role : table.roles.values()) {
            for (String pageName : role.allowedPages) {
                PageSymbol page = table.pages.get(pageName);
                if (page == null) {
                    errors.semantic(role.line, role.column, "role '" + role.name + "' allows unknown page '" + pageName + "'");
                } else if (!page.roles.contains(role.name)) {
                    errors.semantic(role.line, role.column, "role '" + role.name + "' allows '" + pageName + "' but the page does not declare that role");
                }
            }
        }
        for (PageSymbol page : table.pages.values()) {
            for (String roleName : page.roles) {
                RoleSymbol role = table.roles.get(roleName);
                if (role == null) {
                    errors.semantic(page.decl.line, page.decl.column, "page '" + page.name + "' uses unknown role '" + roleName + "'");
                } else if (!role.allowedPages.contains(page.name)) {
                    errors.semantic(page.decl.line, page.decl.column, "page '" + page.name + "' declares role '" + roleName + "' but the role does not allow this page");
                }
            }
        }
    }

    private void collectOwnPresentation(
            String name,
            SymbolTable table,
            List<Ast.OutItem> outputs,
            List<Ast.LinkItem> links,
            Set<String> contributed
    ) {
        if (!contributed.add(name) || !table.pages.containsKey(name)) {
            return;
        }
        PageSymbol page = table.pages.get(name);
        for (String parent : page.parents) {
            collectOwnPresentation(parent, table, outputs, links, contributed);
        }
        outputs.addAll(page.ownOutputs);
        links.addAll(page.ownLinks);
    }

    private void checkPagesNeedControllers(SymbolTable table) {
        for (PageSymbol page : table.pages.values()) {
            boolean hasInput = page.ownFields.values().stream().anyMatch(field -> field.kind == FieldSymbol.Kind.IN);
            if (hasInput && page.controllerName == null) {
                errors.semantic(page.decl.line, page.decl.column, "page '" + page.name + "' has input fields but no controller");
            }
        }
    }

    private void checkStatements(List<Ast.Stmt> statements, PageSymbol page, SymbolTable table) {
        for (Ast.Stmt stmt : statements) {
            if (stmt instanceof Ast.IfStmt ifStmt) {
                checkExpr(ifStmt.condition, page);
                checkStatements(ifStmt.thenBody, page, table);
                checkStatements(ifStmt.elseBody, page, table);
            } else if (stmt instanceof Ast.GoStmt go) {
                if (!table.pages.containsKey(go.target)) {
                    errors.semantic(go.line, go.column, "go target '" + go.target + "' is not a page");
                }
            } else if (stmt instanceof Ast.SetStmt set) {
                if (isPassword(set.name, table)) {
                    errors.semantic(set.line, set.column, "password field '" + set.name + "' cannot be set");
                } else if (!isAssignable(set.name, page)) {
                    errors.semantic(set.line, set.column, "cannot set unknown variable '" + set.name + "'");
                }
                checkExpr(set.value, page);
            }
        }
    }

    private boolean isSessionVariable(String name, java.util.Map<String, FieldSymbol> pageFields, SymbolTable table) {
        if (pageFields.containsKey(name) || "role".equals(name)) {
            return true;
        }
        for (PageSymbol other : table.pages.values()) {
            if (other.ownFields.containsKey(name) || other.resolvedFields.containsKey(name)) {
                return true;
            }
        }
        return false;
    }

    // a password is read from the form in its own controller only; it is never kept in the session
    private boolean isPassword(String name, SymbolTable table) {
        for (PageSymbol other : table.pages.values()) {
            FieldSymbol field = other.ownFields.get(name);
            if (field != null && field.kind == FieldSymbol.Kind.IN && field.inputKind == Ast.InputKind.PASSWORD) {
                return true;
            }
        }
        return false;
    }

    private boolean isAssignable(String name, PageSymbol page) {
        if ("role".equals(name)) {
            return true;
        }
        FieldSymbol field = page.resolvedFields.get(name);
        return field != null && (field.kind == FieldSymbol.Kind.IN || field.kind == FieldSymbol.Kind.DATA);
    }

    private void checkExpr(Ast.Expr expr, PageSymbol page) {
        if (expr instanceof Ast.VarExpr var) {
            if (!"role".equals(var.name) && !page.resolvedFields.containsKey(var.name)) {
                errors.semantic(var.line, var.column, "unknown variable '" + var.name + "'");
            }
        } else if (expr instanceof Ast.CallExpr call) {
            int expected = switch (call.name) {
                case "valid", "equals" -> 2;
                case "empty" -> 1;
                default -> -1;
            };
            if (expected < 0) {
                errors.semantic(call.line, call.column, "unknown built-in function '" + call.name + "'");
            } else if (call.args.size() != expected) {
                errors.semantic(call.line, call.column, "function '" + call.name + "' expects " + expected + " argument(s)");
            }
            for (Ast.Expr arg : call.args) {
                checkExpr(arg, page);
            }
        } else if (expr instanceof Ast.UnaryExpr unary) {
            checkExpr(unary.expr, page);
        } else if (expr instanceof Ast.BinaryExpr binary) {
            checkExpr(binary.left, page);
            checkExpr(binary.right, page);
        }
    }
}
