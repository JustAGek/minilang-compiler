package compiler.ast.nodes;

import java.util.List;

// Function call expression: "add(3, 4)" or "print(x)"
// - funcName: name of the function being called
// - args: list of argument expressions
public class FuncCallNode extends ExprNode {
    private final String funcName;
    private final List<ExprNode> args;

    public FuncCallNode(String funcName, List<ExprNode> args) {
        this.funcName = funcName;
        this.args = args;
    }

    public String getFuncName() { return funcName; }
    public List<ExprNode> getArgs() { return args; }
}
