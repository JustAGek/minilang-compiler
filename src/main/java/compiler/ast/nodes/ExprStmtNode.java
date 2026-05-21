package compiler.ast.nodes;

// Expression used as a statement: "funcCall();"
// - Wraps an expression so it can appear as a standalone statement
public class ExprStmtNode extends ASTNode {
    private final ExprNode expr;

    public ExprStmtNode(ExprNode expr) {
        this.expr = expr;
    }

    public ExprNode getExpr() { return expr; }
}
