package compiler.ast.nodes;

// Return statement: "return expr;" or "return;"
// - value: expression to return (null for void functions)
public class ReturnNode extends ASTNode {
    private final ExprNode value;

    public ReturnNode(ExprNode value) {
        this.value = value;
    }

    public ExprNode getValue() { return value; }
}
