package compiler.ast.nodes;

// Integer literal: e.g., 42, 0, 100
// - value: the integer value
public class IntLiteralNode extends ExprNode {
    private final int value;

    public IntLiteralNode(int value) {
        this.value = value;
    }

    public int getValue() { return value; }
}
