package compiler.ast.nodes;

// Assignment statement: "x = expr;"
// - name: target variable identifier
// - value: expression being assigned
public class AssignNode extends ASTNode {
    private final String name;
    private final ExprNode value;

    public AssignNode(String name, ExprNode value) {
        this.name = name;
        this.value = value;
    }

    public String getName() { return name; }
    public ExprNode getValue() { return value; }
}
