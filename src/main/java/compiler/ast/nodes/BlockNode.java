package compiler.ast.nodes;

import java.util.List;

// Block of code enclosed in braces: "{ ... }"
// - Contains a list of statements and declarations
// - Creates a new scope in the symbol table
public class BlockNode extends ASTNode {
    private final List<ASTNode> statements;

    public BlockNode(List<ASTNode> statements) {
        this.statements = statements;
    }

    public List<ASTNode> getStatements() { return statements; }
}
