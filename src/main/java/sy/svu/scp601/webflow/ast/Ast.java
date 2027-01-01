package sy.svu.scp601.webflow.ast;

import java.util.ArrayList;
import java.util.List;

public final class Ast {
    private Ast() {
    }

    public static final class Program {
        public final String startPage;
        public final int line;
        public final int column;
        public final List<RoleDecl> roles = new ArrayList<>();
        public final List<PageDecl> pages = new ArrayList<>();
        public final List<ControllerDecl> controllers = new ArrayList<>();

        public Program(String startPage, int line, int column) {
            this.startPage = startPage;
            this.line = line;
            this.column = column;
        }
    }

    public static final class RoleDecl {
        public final String name;
        public final List<String> allowedPages;
        public final int line;
        public final int column;

        public RoleDecl(String name, List<String> allowedPages, int line, int column) {
            this.name = name;
            this.allowedPages = allowedPages;
            this.line = line;
            this.column = column;
        }
    }

    public static final class PageDecl {
        public final String name;
        public final List<String> parents;
        public final List<String> roles;
        public final String header;
        public final List<BodyItem> body;
        public final int line;
        public final int column;

        public PageDecl(
                String name,
                List<String> parents,
                List<String> roles,
                String header,
                List<BodyItem> body,
                int line,
                int column
        ) {
            this.name = name;
            this.parents = parents;
            this.roles = roles;
            this.header = header;
            this.body = body;
            this.line = line;
            this.column = column;
        }
    }

    public interface BodyItem {
        int line();
        int column();
    }

    public enum InputKind { FIELD, PASSWORD, TEXTAREA, CHECKBOX, RADIO, SELECT }

    public static final class InItem implements BodyItem {
        public final InputKind kind;
        public final String name;
        public final List<String> options;
        public final int line;
        public final int column;

        public InItem(InputKind kind, String name, List<String> options, int line, int column) {
            this.kind = kind;
            this.name = name;
            this.options = options;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public enum OutputKind { TEXT_LITERAL, TEXT_VAR, HEADING, IMAGE }

    public static final class OutItem implements BodyItem {
        public final OutputKind kind;
        public final String value;
        public final int line;
        public final int column;

        public OutItem(OutputKind kind, String value, int line, int column) {
            this.kind = kind;
            this.value = value;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class LinkItem implements BodyItem {
        public final String target;
        public final String label;
        // true for "logout: page(...)": the link also ends the session
        public final boolean logout;
        public final int line;
        public final int column;

        public LinkItem(String target, String label, boolean logout, int line, int column) {
            this.target = target;
            this.label = label;
            this.logout = logout;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class DataItem implements BodyItem {
        public final String name;
        public final Literal initial;
        public final int line;
        public final int column;

        public DataItem(String name, Literal initial, int line, int column) {
            this.name = name;
            this.initial = initial;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class ControllerDecl {
        public final String name;
        public final String page;
        public final List<Stmt> body;
        public final int line;
        public final int column;

        public ControllerDecl(String name, String page, List<Stmt> body, int line, int column) {
            this.name = name;
            this.page = page;
            this.body = body;
            this.line = line;
            this.column = column;
        }
    }

    public interface Stmt {
        int line();
        int column();
    }

    public static final class IfStmt implements Stmt {
        public final Expr condition;
        public final List<Stmt> thenBody;
        public final List<Stmt> elseBody;
        public final int line;
        public final int column;

        public IfStmt(Expr condition, List<Stmt> thenBody, List<Stmt> elseBody, int line, int column) {
            this.condition = condition;
            this.thenBody = thenBody;
            this.elseBody = elseBody;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class GoStmt implements Stmt {
        public final String target;
        public final int line;
        public final int column;

        public GoStmt(String target, int line, int column) {
            this.target = target;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class SetStmt implements Stmt {
        public final String name;
        public final Expr value;
        public final int line;
        public final int column;

        public SetStmt(String name, Expr value, int line, int column) {
            this.name = name;
            this.value = value;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class ShowStmt implements Stmt {
        public final String message;
        public final int line;
        public final int column;

        public ShowStmt(String message, int line, int column) {
            this.message = message;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public interface Expr {
        int line();
        int column();
    }

    public static final class Literal implements Expr {
        public enum Kind { STRING, INT, BOOL }
        public final Kind kind;
        public final String value;
        public final int line;
        public final int column;

        public Literal(Kind kind, String value, int line, int column) {
            this.kind = kind;
            this.value = value;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class VarExpr implements Expr {
        public final String name;
        public final int line;
        public final int column;

        public VarExpr(String name, int line, int column) {
            this.name = name;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class CallExpr implements Expr {
        public final String name;
        public final List<Expr> args;
        public final int line;
        public final int column;

        public CallExpr(String name, List<Expr> args, int line, int column) {
            this.name = name;
            this.args = args;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class UnaryExpr implements Expr {
        public final String op;
        public final Expr expr;
        public final int line;
        public final int column;

        public UnaryExpr(String op, Expr expr, int line, int column) {
            this.op = op;
            this.expr = expr;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }

    public static final class BinaryExpr implements Expr {
        public final String op;
        public final Expr left;
        public final Expr right;
        public final int line;
        public final int column;

        public BinaryExpr(String op, Expr left, Expr right, int line, int column) {
            this.op = op;
            this.left = left;
            this.right = right;
            this.line = line;
            this.column = column;
        }

        @Override public int line() { return line; }
        @Override public int column() { return column; }
    }
}
