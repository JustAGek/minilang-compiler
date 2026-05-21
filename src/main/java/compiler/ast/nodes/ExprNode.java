package compiler.ast.nodes;

// Abstract base for all expression nodes
// - Adds resolvedType field (filled by SemanticAnalyzer during type checking)
// - e.g., "int", "float", "bool", "string"
public abstract class ExprNode extends ASTNode {
    private String resolvedType;

    public String getResolvedType() { return resolvedType; }
    public void setResolvedType(String resolvedType) { this.resolvedType = resolvedType; }
}
