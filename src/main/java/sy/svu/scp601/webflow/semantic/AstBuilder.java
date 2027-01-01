package sy.svu.scp601.webflow.semantic;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import sy.svu.scp601.webflow.ast.Ast;
import sy.svu.scp601.webflow.parser.WebFlowBaseVisitor;
import sy.svu.scp601.webflow.parser.WebFlowParser;

import java.util.ArrayList;
import java.util.List;

public final class AstBuilder extends WebFlowBaseVisitor<Object> {
    public Ast.Program build(WebFlowParser.ProgramContext ctx) {
        // "start" is optional: without it the first page is the start page
        WebFlowParser.StartDeclContext start = ctx.startDecl();
        Ast.Program program;
        if (start != null) {
            program = new Ast.Program(start.ID().getText(), line(start), column(start));
        } else {
            WebFlowParser.PageDeclContext first = ctx.pageDecl(0);
            program = new Ast.Program(first.ID().getText(), line(first), column(first));
        }
        for (WebFlowParser.RoleDeclContext role : ctx.roleDecl()) {
            program.roles.add(buildRole(role));
        }
        for (WebFlowParser.PageDeclContext page : ctx.pageDecl()) {
            program.pages.add(buildPage(page));
        }
        for (WebFlowParser.ControllerDeclContext controller : ctx.controllerDecl()) {
            program.controllers.add(buildController(controller));
        }
        return program;
    }

    private Ast.RoleDecl buildRole(WebFlowParser.RoleDeclContext ctx) {
        return new Ast.RoleDecl(
                ctx.ID().getText(),
                ids(ctx.idList()),
                line(ctx),
                column(ctx)
        );
    }

    private Ast.PageDecl buildPage(WebFlowParser.PageDeclContext ctx) {
        List<String> parents = ctx.extendsClause() == null ? List.of() : ids(ctx.extendsClause().idList());
        List<String> roles = ctx.rolesClause() == null ? List.of() : ids(ctx.rolesClause().idList());
        String header = ctx.headerClause() == null ? null : unquote(ctx.headerClause().STRING().getText());
        List<Ast.BodyItem> body = new ArrayList<>();
        for (WebFlowParser.BodyItemContext item : ctx.bodyItem()) {
            body.add(buildBody(item));
        }
        return new Ast.PageDecl(ctx.ID().getText(), parents, roles, header, body, line(ctx), column(ctx));
    }

    private Ast.BodyItem buildBody(WebFlowParser.BodyItemContext ctx) {
        if (ctx.inItem() != null) {
            return buildIn(ctx.inItem());
        }
        if (ctx.outItem() != null) {
            return buildOut(ctx.outItem());
        }
        if (ctx.linkItem() != null) {
            WebFlowParser.LinkItemContext link = ctx.linkItem();
            return new Ast.LinkItem(link.ID().getText(), unquote(link.STRING().getText()), false, line(link), column(link));
        }
        if (ctx.logoutItem() != null) {
            WebFlowParser.LogoutItemContext logout = ctx.logoutItem();
            return new Ast.LinkItem(logout.ID().getText(), unquote(logout.STRING().getText()), true, line(logout), column(logout));
        }
        WebFlowParser.DataItemContext data = ctx.dataItem();
        Ast.Literal initial = data.literal() == null ? null : buildLiteral(data.literal());
        return new Ast.DataItem(data.ID().getText(), initial, line(data), column(data));
    }

    private Ast.InItem buildIn(WebFlowParser.InItemContext ctx) {
        WebFlowParser.InputWidgetContext widget = ctx.inputWidget();
        if (widget.FIELD() != null) {
            return new Ast.InItem(Ast.InputKind.FIELD, widget.ID().getText(), List.of(), line(widget), column(widget));
        }
        if (widget.PASSWORD() != null) {
            return new Ast.InItem(Ast.InputKind.PASSWORD, widget.ID().getText(), List.of(), line(widget), column(widget));
        }
        if (widget.TEXTAREA() != null) {
            return new Ast.InItem(Ast.InputKind.TEXTAREA, widget.ID().getText(), List.of(), line(widget), column(widget));
        }
        if (widget.CHECKBOX() != null) {
            return new Ast.InItem(Ast.InputKind.CHECKBOX, widget.ID().getText(), List.of(), line(widget), column(widget));
        }
        List<String> options = strings(widget.stringList());
        Ast.InputKind kind = widget.RADIO() != null ? Ast.InputKind.RADIO : Ast.InputKind.SELECT;
        return new Ast.InItem(kind, widget.ID().getText(), options, line(widget), column(widget));
    }

    private Ast.OutItem buildOut(WebFlowParser.OutItemContext ctx) {
        WebFlowParser.OutputWidgetContext widget = ctx.outputWidget();
        if (widget.TEXT() != null) {
            if (widget.STRING() != null) {
                return new Ast.OutItem(Ast.OutputKind.TEXT_LITERAL, unquote(widget.STRING().getText()), line(widget), column(widget));
            }
            return new Ast.OutItem(Ast.OutputKind.TEXT_VAR, widget.ID().getText(), line(widget), column(widget));
        }
        if (widget.HEADING() != null) {
            return new Ast.OutItem(Ast.OutputKind.HEADING, unquote(widget.STRING().getText()), line(widget), column(widget));
        }
        return new Ast.OutItem(Ast.OutputKind.IMAGE, unquote(widget.STRING().getText()), line(widget), column(widget));
    }

    private Ast.ControllerDecl buildController(WebFlowParser.ControllerDeclContext ctx) {
        List<Ast.Stmt> body = new ArrayList<>();
        for (WebFlowParser.StmtContext stmt : ctx.stmt()) {
            body.add(buildStmt(stmt));
        }
        return new Ast.ControllerDecl(ctx.ID(0).getText(), ctx.ID(1).getText(), body, line(ctx), column(ctx));
    }

    private Ast.Stmt buildStmt(WebFlowParser.StmtContext ctx) {
        if (ctx.ifStmt() != null) {
            WebFlowParser.IfStmtContext ifStmt = ctx.ifStmt();
            // block(0) is the then part, block(1) is the else part (if there is one)
            List<Ast.Stmt> thenBody = buildBlock(ifStmt.block(0));
            List<Ast.Stmt> elseBody = ifStmt.ELSE() == null ? new ArrayList<>() : buildBlock(ifStmt.block(1));
            return new Ast.IfStmt(buildExpr(ifStmt.expr()), thenBody, elseBody, line(ifStmt), column(ifStmt));
        }
        if (ctx.goStmt() != null) {
            return new Ast.GoStmt(ctx.goStmt().ID().getText(), line(ctx.goStmt()), column(ctx.goStmt()));
        }
        if (ctx.setStmt() != null) {
            WebFlowParser.SetStmtContext set = ctx.setStmt();
            return new Ast.SetStmt(set.ident().getText(), buildExpr(set.expr()), line(set), column(set));
        }
        WebFlowParser.ShowStmtContext show = ctx.showStmt();
        return new Ast.ShowStmt(unquote(show.STRING().getText()), line(show), column(show));
    }

    // a block is "{ stmt* }" or a single stmt without braces
    private List<Ast.Stmt> buildBlock(WebFlowParser.BlockContext ctx) {
        List<Ast.Stmt> body = new ArrayList<>();
        for (WebFlowParser.StmtContext stmt : ctx.stmt()) {
            body.add(buildStmt(stmt));
        }
        return body;
    }

    private Ast.Expr buildExpr(WebFlowParser.ExprContext ctx) {
        return buildOr(ctx.orExpr());
    }

    private Ast.Expr buildOr(WebFlowParser.OrExprContext ctx) {
        Ast.Expr expr = buildAnd(ctx.andExpr(0));
        for (int i = 1; i < ctx.andExpr().size(); i++) {
            expr = new Ast.BinaryExpr("or", expr, buildAnd(ctx.andExpr(i)), line(ctx), column(ctx));
        }
        return expr;
    }

    private Ast.Expr buildAnd(WebFlowParser.AndExprContext ctx) {
        Ast.Expr expr = buildNot(ctx.notExpr(0));
        for (int i = 1; i < ctx.notExpr().size(); i++) {
            expr = new Ast.BinaryExpr("and", expr, buildNot(ctx.notExpr(i)), line(ctx), column(ctx));
        }
        return expr;
    }

    private Ast.Expr buildNot(WebFlowParser.NotExprContext ctx) {
        if (ctx.NOT() != null) {
            return new Ast.UnaryExpr("not", buildNot(ctx.notExpr()), line(ctx), column(ctx));
        }
        return buildCompare(ctx.compareExpr());
    }

    private Ast.Expr buildCompare(WebFlowParser.CompareExprContext ctx) {
        Ast.Expr left = buildAdd(ctx.addExpr(0));
        if (ctx.addExpr().size() == 1) {
            return left;
        }
        String op = ctx.getChild(1).getText();
        return new Ast.BinaryExpr(op, left, buildAdd(ctx.addExpr(1)), line(ctx), column(ctx));
    }

    private Ast.Expr buildAdd(WebFlowParser.AddExprContext ctx) {
        Ast.Expr expr = buildMul(ctx.mulExpr(0));
        for (int i = 1; i < ctx.mulExpr().size(); i++) {
            String op = ctx.getChild(i * 2 - 1).getText();
            expr = new Ast.BinaryExpr(op, expr, buildMul(ctx.mulExpr(i)), line(ctx), column(ctx));
        }
        return expr;
    }

    private Ast.Expr buildMul(WebFlowParser.MulExprContext ctx) {
        Ast.Expr expr = buildUnary(ctx.unaryExpr(0));
        for (int i = 1; i < ctx.unaryExpr().size(); i++) {
            String op = ctx.getChild(i * 2 - 1).getText();
            expr = new Ast.BinaryExpr(op, expr, buildUnary(ctx.unaryExpr(i)), line(ctx), column(ctx));
        }
        return expr;
    }

    private Ast.Expr buildUnary(WebFlowParser.UnaryExprContext ctx) {
        if (ctx.MINUS() != null) {
            return new Ast.UnaryExpr("-", buildUnary(ctx.unaryExpr()), line(ctx), column(ctx));
        }
        return buildPrimary(ctx.primary());
    }

    private Ast.Expr buildPrimary(WebFlowParser.PrimaryContext ctx) {
        if (ctx.literal() != null) {
            return buildLiteral(ctx.literal());
        }
        if (ctx.ident() != null && ctx.LPAREN() != null) {
            List<Ast.Expr> args = new ArrayList<>();
            if (ctx.argList() != null) {
                for (WebFlowParser.ExprContext expr : ctx.argList().expr()) {
                    args.add(buildExpr(expr));
                }
            }
            return new Ast.CallExpr(ctx.ident().getText(), args, line(ctx), column(ctx));
        }
        if (ctx.ident() != null) {
            return new Ast.VarExpr(ctx.ident().getText(), line(ctx), column(ctx));
        }
        return buildExpr(ctx.expr());
    }

    private Ast.Literal buildLiteral(WebFlowParser.LiteralContext ctx) {
        if (ctx.STRING() != null) {
            return new Ast.Literal(Ast.Literal.Kind.STRING, unquote(ctx.STRING().getText()), line(ctx), column(ctx));
        }
        if (ctx.INT() != null) {
            return new Ast.Literal(Ast.Literal.Kind.INT, ctx.INT().getText(), line(ctx), column(ctx));
        }
        return new Ast.Literal(Ast.Literal.Kind.BOOL, ctx.getText().toLowerCase(), line(ctx), column(ctx));
    }

    private List<String> ids(WebFlowParser.IdListContext ctx) {
        List<String> ids = new ArrayList<>();
        for (var id : ctx.ID()) {
            ids.add(id.getText());
        }
        return ids;
    }

    private List<String> strings(WebFlowParser.StringListContext ctx) {
        List<String> values = new ArrayList<>();
        for (var token : ctx.STRING()) {
            values.add(unquote(token.getText()));
        }
        return values;
    }

    public static String unquote(String text) {
        String inner = text.substring(1, text.length() - 1);
        return inner.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private int line(ParserRuleContext ctx) {
        return ctx.getStart().getLine();
    }

    private int column(ParserRuleContext ctx) {
        Token token = ctx.getStart();
        return token.getCharPositionInLine() + 1;
    }
}
