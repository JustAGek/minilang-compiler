package compiler.ast.nodes;

// Base class for all AST nodes
// - Stores line/column from source code for error reporting
// - Every node in the tree extends this
public abstract class ASTNode {
    private int line;
    private int column;

    public int getLine() { return line; }
    public void setLine(int line) { this.line = line; }
    public int getColumn() { return column; }
    public void setColumn(int column) { this.column = column; }
}
