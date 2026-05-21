package compiler.ast.nodes;

import java.util.List;

// Function declaration: "func add(int a, int b): int { ... }"
// - name: function identifier
// - params: list of ParamNode (parameter type + name)
// - returnType: "int", "float", "bool", "string", or "void"
// - body: BlockNode containing the function body
public class FuncDeclNode extends ASTNode {
    private final String name;
    private final List<ParamNode> params;
    private final String returnType;
    private final BlockNode body;

    public FuncDeclNode(String name, List<ParamNode> params, String returnType, BlockNode body) {
        this.name = name;
        this.params = params;
        this.returnType = returnType;
        this.body = body;
    }

    public String getName() { return name; }
    public List<ParamNode> getParams() { return params; }
    public String getReturnType() { return returnType; }
    public BlockNode getBody() { return body; }
}
