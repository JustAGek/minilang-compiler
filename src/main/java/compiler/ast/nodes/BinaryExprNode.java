package compiler.ast.nodes;

// Binary expression: "left op right" (e.g., a + b, x > 10, flag && true)
// - operator: "+", "-", "*", "/", "%", "<", ">", "<=", ">=", "==", "!=", "&&", "||"
// - left, right: operand sub-expressions
public class BinaryExprNode extends ExprNode {
    private final String operator;
    private final ExprNode left;
    private final ExprNode right;

    public BinaryExprNode(String operator, ExprNode left, ExprNode right) {
        this.operator = operator;
        this.left = left;
        this.right = right;
    }

    public String getOperator() { return operator; }
    public ExprNode getLeft() { return left; }
    public ExprNode getRight() { return right; }
}
