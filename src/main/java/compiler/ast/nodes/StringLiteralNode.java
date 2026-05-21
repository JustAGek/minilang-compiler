package compiler.ast.nodes;

// String literal: e.g., "hello world"
// - value: the string content (quotes stripped)
public class StringLiteralNode extends ExprNode {
    private final String value;

    public StringLiteralNode(String value) {
        this.value = value;
    }

    public String getValue() { return value; }
}
