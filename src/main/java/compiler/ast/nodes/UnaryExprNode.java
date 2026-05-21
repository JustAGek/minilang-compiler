package compiler.ast.nodes;

// Unary expression: "op operand" (e.g., -x, !flag)
// - operator: "-" (negation) or "!" (logical NOT)
// - operand: the expression being operated on
public class UnaryExprNode extends ExprNode {
    private final String operator;
    private final ExprNode operand;

    public UnaryExprNode(String operator, ExprNode operand) {
        this.operator = operator;
        this.operand = operand;
    }

    public String getOperator() { return operator; }
    public ExprNode getOperand() { return operand; }
}
