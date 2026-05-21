package compiler.ast.nodes;

// While loop: "while (cond) { ... }"
// - condition: must resolve to bool, re-evaluated each iteration
// - body: loop body block
public class WhileNode extends ASTNode {
    private final ExprNode condition;
    private final BlockNode body;

    public WhileNode(ExprNode condition, BlockNode body) {
        this.condition = condition;
        this.body = body;
    }

    public ExprNode getCondition() { return condition; }
    public BlockNode getBody() { return body; }
}
