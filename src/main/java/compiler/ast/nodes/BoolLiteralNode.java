package compiler.ast.nodes;

// Boolean literal: true or false
// - value: the boolean value
public class BoolLiteralNode extends ExprNode {
    private final boolean value;

    public BoolLiteralNode(boolean value) {
        this.value = value;
    }

    public boolean getValue() { return value; }
}
