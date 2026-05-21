package compiler.ast;

import compiler.MiniLangBaseVisitor;
import compiler.MiniLangParser;
import compiler.ast.nodes.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Converts ANTLR parse tree into our custom AST (Abstract Syntax Tree)
// - Extends MiniLangBaseVisitor using the Visitor pattern
// - Each visit*() method handles one grammar alternative (labeled with # in .g4)
// - Returns ASTNode subtree for each grammar rule
// - Strips away syntactic sugar (parens, semicolons, braces) keeping only meaning
public class ASTBuilder extends MiniLangBaseVisitor<ASTNode> {

    // Visits the top-level program rule
    // - Iterates children by index to preserve interleaved declaration/statement order
    // - Returns ProgramNode containing all top-level nodes
    @Override
    public ASTNode visitProgram(MiniLangParser.ProgramContext ctx) {
        List<ASTNode> decls = new ArrayList<>();
        for (int i = 0; i < ctx.getChildCount(); i++) {
            var child = ctx.getChild(i);
            if (child instanceof MiniLangParser.DeclarationContext ||
                child instanceof MiniLangParser.StatementContext) {
                decls.add(visit(child));
            }
        }
        ProgramNode node = new ProgramNode(decls);
        if (ctx.getStart() != null) {
            node.setLine(ctx.getStart().getLine());
            node.setColumn(ctx.getStart().getCharPositionInLine());
        }
        return node;
    }

    // Visits variable declaration: "int x = 5;"
    // - Extracts type, name, and optional initializer expression
    @Override
    public ASTNode visitVarDecl(MiniLangParser.VarDeclContext ctx) {
        String type = ctx.type().getText();
        String name = ctx.ID().getText();
        ExprNode init = ctx.expr() != null ? (ExprNode) visit(ctx.expr()) : null;
        VarDeclNode node = new VarDeclNode(type, name, init);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // Visits function declaration: "func add(int a, int b): int { ... }"
    // - Extracts name, return type, parameter list, and body block
    @Override
    public ASTNode visitFuncDecl(MiniLangParser.FuncDeclContext ctx) {
        String name = ctx.ID().getText();
        String returnType = ctx.returnType().getText();
        List<ParamNode> params = new ArrayList<>();
        if (ctx.paramList() != null) {
            for (var paramCtx : ctx.paramList().param()) {
                ParamNode p = new ParamNode(paramCtx.type().getText(), paramCtx.ID().getText());
                p.setLine(paramCtx.getStart().getLine());
                p.setColumn(paramCtx.getStart().getCharPositionInLine());
                params.add(p);
            }
        }
        BlockNode body = (BlockNode) visit(ctx.block());
        FuncDeclNode node = new FuncDeclNode(name, params, returnType, body);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // Visits a block: "{ ... }"
    // - Iterates children by index (like visitProgram) to preserve order
    @Override
    public ASTNode visitBlock(MiniLangParser.BlockContext ctx) {
        List<ASTNode> stmts = new ArrayList<>();
        for (int i = 0; i < ctx.getChildCount(); i++) {
            var child = ctx.getChild(i);
            if (child instanceof MiniLangParser.DeclarationContext ||
                child instanceof MiniLangParser.StatementContext) {
                stmts.add(visit(child));
            }
        }
        BlockNode node = new BlockNode(stmts);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitAssignment(MiniLangParser.AssignmentContext ctx) {
        String name = ctx.ID().getText();
        ExprNode value = (ExprNode) visit(ctx.expr());
        AssignNode node = new AssignNode(name, value);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitIfStatement(MiniLangParser.IfStatementContext ctx) {
        ExprNode condition = (ExprNode) visit(ctx.expr());
        BlockNode thenBlock = (BlockNode) visit(ctx.block(0));
        BlockNode elseBlock = ctx.block().size() > 1 ? (BlockNode) visit(ctx.block(1)) : null;
        IfNode node = new IfNode(condition, thenBlock, elseBlock);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitWhileStatement(MiniLangParser.WhileStatementContext ctx) {
        ExprNode condition = (ExprNode) visit(ctx.expr());
        BlockNode body = (BlockNode) visit(ctx.block());
        WhileNode node = new WhileNode(condition, body);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitReturnStatement(MiniLangParser.ReturnStatementContext ctx) {
        ExprNode value = ctx.expr() != null ? (ExprNode) visit(ctx.expr()) : null;
        ReturnNode node = new ReturnNode(value);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitPrintStatement(MiniLangParser.PrintStatementContext ctx) {
        ExprNode value = (ExprNode) visit(ctx.expr());
        PrintNode node = new PrintNode(value);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitExprStatement(MiniLangParser.ExprStatementContext ctx) {
        ExprNode expr = (ExprNode) visit(ctx.expr());
        ExprStmtNode node = new ExprStmtNode(expr);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // ---- Expression visitors ----

    // Parenthesized expr: "(expr)" — just unwrap, parens are only for precedence
    @Override
    public ASTNode visitParenExpr(MiniLangParser.ParenExprContext ctx) {
        return visit(ctx.expr());
    }

    @Override
    public ASTNode visitUnaryExpr(MiniLangParser.UnaryExprContext ctx) {
        String op = ctx.getChild(0).getText();
        ExprNode operand = (ExprNode) visit(ctx.expr());
        UnaryExprNode node = new UnaryExprNode(op, operand);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // Multiplication/Division/Modulo: "expr * expr", "expr / expr", "expr % expr"
    @Override
    public ASTNode visitMulDivExpr(MiniLangParser.MulDivExprContext ctx) {
        ExprNode left = (ExprNode) visit(ctx.expr(0));
        ExprNode right = (ExprNode) visit(ctx.expr(1));
        String op = ctx.op.getText();
        BinaryExprNode node = new BinaryExprNode(op, left, right);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // Addition/Subtraction: "expr + expr", "expr - expr"
    @Override
    public ASTNode visitAddSubExpr(MiniLangParser.AddSubExprContext ctx) {
        ExprNode left = (ExprNode) visit(ctx.expr(0));
        ExprNode right = (ExprNode) visit(ctx.expr(1));
        String op = ctx.op.getText();
        BinaryExprNode node = new BinaryExprNode(op, left, right);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitRelExpr(MiniLangParser.RelExprContext ctx) {
        ExprNode left = (ExprNode) visit(ctx.expr(0));
        ExprNode right = (ExprNode) visit(ctx.expr(1));
        String op = ctx.op.getText();
        BinaryExprNode node = new BinaryExprNode(op, left, right);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitEqExpr(MiniLangParser.EqExprContext ctx) {
        ExprNode left = (ExprNode) visit(ctx.expr(0));
        ExprNode right = (ExprNode) visit(ctx.expr(1));
        String op = ctx.op.getText();
        BinaryExprNode node = new BinaryExprNode(op, left, right);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitAndExpr(MiniLangParser.AndExprContext ctx) {
        ExprNode left = (ExprNode) visit(ctx.expr(0));
        ExprNode right = (ExprNode) visit(ctx.expr(1));
        BinaryExprNode node = new BinaryExprNode("&&", left, right);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitOrExpr(MiniLangParser.OrExprContext ctx) {
        ExprNode left = (ExprNode) visit(ctx.expr(0));
        ExprNode right = (ExprNode) visit(ctx.expr(1));
        BinaryExprNode node = new BinaryExprNode("||", left, right);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // Function call: "add(3, 4)" — extracts function name and argument list
    @Override
    public ASTNode visitFuncCallExpr(MiniLangParser.FuncCallExprContext ctx) {
        String funcName = ctx.ID().getText();
        List<ExprNode> args = new ArrayList<>();
        if (ctx.argList() != null) {
            for (var exprCtx : ctx.argList().expr()) {
                args.add((ExprNode) visit(exprCtx));
            }
        }
        FuncCallNode node = new FuncCallNode(funcName, args);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitIdentExpr(MiniLangParser.IdentExprContext ctx) {
        IdentifierNode node = new IdentifierNode(ctx.ID().getText());
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitIntLitExpr(MiniLangParser.IntLitExprContext ctx) {
        IntLiteralNode node = new IntLiteralNode(Integer.parseInt(ctx.INT_LITERAL().getText()));
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitFloatLitExpr(MiniLangParser.FloatLitExprContext ctx) {
        FloatLiteralNode node = new FloatLiteralNode(Double.parseDouble(ctx.FLOAT_LITERAL().getText()));
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    // String literal: strips surrounding quotes from token text
    @Override
    public ASTNode visitStringLitExpr(MiniLangParser.StringLitExprContext ctx) {
        String text = ctx.STRING_LITERAL().getText();
        String value = text.substring(1, text.length() - 1); // strip quotes
        StringLiteralNode node = new StringLiteralNode(value);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }

    @Override
    public ASTNode visitBoolLitExpr(MiniLangParser.BoolLitExprContext ctx) {
        boolean value = ctx.TRUE() != null;
        BoolLiteralNode node = new BoolLiteralNode(value);
        node.setLine(ctx.getStart().getLine());
        node.setColumn(ctx.getStart().getCharPositionInLine());
        return node;
    }
}
