package compiler.ast.nodes;

import java.util.List;

// Root node of the AST
// - Contains all top-level declarations and statements
// - declarations list can include VarDeclNode, FuncDeclNode, or statement nodes
public class ProgramNode extends ASTNode {
    private final List<ASTNode> declarations;

    public ProgramNode(List<ASTNode> declarations) {
        this.declarations = declarations;
    }

    public List<ASTNode> getDeclarations() { return declarations; }
}
