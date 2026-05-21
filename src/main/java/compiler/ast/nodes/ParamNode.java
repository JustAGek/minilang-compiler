package compiler.ast.nodes;

// Function parameter: "int a" in func add(int a, int b)
// - type: parameter type
// - name: parameter identifier
public class ParamNode extends ASTNode {
    private final String type;
    private final String name;

    public ParamNode(String type, String name) {
        this.type = type;
        this.name = name;
    }

    public String getType() { return type; }
    public String getName() { return name; }
}
