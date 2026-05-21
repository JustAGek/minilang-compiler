package compiler.ast.nodes;

// Float literal: e.g., 3.14, 0.5
// - value: the floating-point value (stored as double)
public class FloatLiteralNode extends ExprNode {
    private final double value;

    public FloatLiteralNode(double value) {
        this.value = value;
    }

    public double getValue() { return value; }
}
