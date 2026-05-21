package compiler.ast.nodes;

// If statement: "if (cond) { ... } else { ... }"
// - condition: must resolve to bool
// - thenBlock: executed if condition is true
// - elseBlock: optional (null if no else branch)
public class IfNode extends ASTNode {
    private final ExprNode condition;
    private final BlockNode thenBlock;
    private final BlockNode elseBlock;

    public IfNode(ExprNode condition, BlockNode thenBlock, BlockNode elseBlock) {
        this.condition = condition;
        this.thenBlock = thenBlock;
        this.elseBlock = elseBlock;
    }

    public ExprNode getCondition() { return condition; }
    public BlockNode getThenBlock() { return thenBlock; }
    public BlockNode getElseBlock() { return elseBlock; }
}
