package compiler.ast.nodes;

// Print statement: "print(expr);"
// - value: expression to print (any type)
public class PrintNode extends ASTNode {
    private final ExprNode value;

    public PrintNode(ExprNode value) {
        this.value = value;
    }

    public ExprNode getValue() { return value; }
}
