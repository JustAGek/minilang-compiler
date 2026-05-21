package compiler.ast.nodes;

// Variable declaration: "int x = 5;"
// - type: the declared type (int, float, string, bool)
// - name: variable identifier
// - initializer: optional expression (null if no "= expr")
public class VarDeclNode extends ASTNode {
    private final String type;
    private final String name;
    private final ExprNode initializer;

    public VarDeclNode(String type, String name, ExprNode initializer) {
        this.type = type;
        this.name = name;
        this.initializer = initializer;
    }

    public String getType() { return type; }
    public String getName() { return name; }
    public ExprNode getInitializer() { return initializer; }
}
