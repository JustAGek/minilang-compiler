package compiler.ast.nodes;

// Variable reference in an expression: e.g., "x" in "x + 1"
// - name: the identifier being referenced
// - resolvedType is set by SemanticAnalyzer after looking up the symbol table
public class IdentifierNode extends ExprNode {
    private final String name;

    public IdentifierNode(String name) {
        this.name = name;
    }

    public String getName() { return name; }
}
