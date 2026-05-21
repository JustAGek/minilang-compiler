package compiler.viz;

import compiler.ast.nodes.*;

// Exports the AST as Graphviz DOT format
// - Visits all AST node types and generates labeled graph nodes
// - Labels include node type + key info (e.g., "VarDecl\nint x", "BinOp\n+")
// - Used for: output/ast.dot
public class ASTDotExporter {
    private int nodeCount = 0;

    public String export(ASTNode root) {
        nodeCount = 0;
        StringBuilder sb = new StringBuilder();
        sb.append("digraph AST {\n");
        sb.append("    node [shape=box, fontname=\"Courier\"];\n");
        buildDot(root, sb);
        sb.append("}\n");
        return sb.toString();
    }

    private int buildDot(ASTNode node, StringBuilder sb) {
        int id = nodeCount++;
        String label = getLabel(node);
        sb.append("    node").append(id).append(" [label=\"").append(escapeDot(label)).append("\"];\n");

        if (node instanceof ProgramNode p) {
            for (ASTNode child : p.getDeclarations()) {
                int childId = buildDot(child, sb);
                sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
            }
        } else if (node instanceof VarDeclNode v) {
            if (v.getInitializer() != null) {
                int childId = buildDot(v.getInitializer(), sb);
                sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
            }
        } else if (node instanceof FuncDeclNode f) {
            for (ParamNode p : f.getParams()) {
                int childId = buildDot(p, sb);
                sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
            }
            int bodyId = buildDot(f.getBody(), sb);
            sb.append("    node").append(id).append(" -> node").append(bodyId).append(";\n");
        } else if (node instanceof BlockNode b) {
            for (ASTNode stmt : b.getStatements()) {
                int childId = buildDot(stmt, sb);
                sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
            }
        } else if (node instanceof AssignNode a) {
            int childId = buildDot(a.getValue(), sb);
            sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
        } else if (node instanceof IfNode i) {
            int condId = buildDot(i.getCondition(), sb);
            sb.append("    node").append(id).append(" -> node").append(condId).append(";\n");
            int thenId = buildDot(i.getThenBlock(), sb);
            sb.append("    node").append(id).append(" -> node").append(thenId).append(";\n");
            if (i.getElseBlock() != null) {
                int elseId = buildDot(i.getElseBlock(), sb);
                sb.append("    node").append(id).append(" -> node").append(elseId).append(";\n");
            }
        } else if (node instanceof WhileNode w) {
            int condId = buildDot(w.getCondition(), sb);
            sb.append("    node").append(id).append(" -> node").append(condId).append(";\n");
            int bodyId = buildDot(w.getBody(), sb);
            sb.append("    node").append(id).append(" -> node").append(bodyId).append(";\n");
        } else if (node instanceof ReturnNode r) {
            if (r.getValue() != null) {
                int childId = buildDot(r.getValue(), sb);
                sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
            }
        } else if (node instanceof PrintNode pr) {
            int childId = buildDot(pr.getValue(), sb);
            sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
        } else if (node instanceof ExprStmtNode e) {
            int childId = buildDot(e.getExpr(), sb);
            sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
        } else if (node instanceof BinaryExprNode bin) {
            int leftId = buildDot(bin.getLeft(), sb);
            sb.append("    node").append(id).append(" -> node").append(leftId).append(";\n");
            int rightId = buildDot(bin.getRight(), sb);
            sb.append("    node").append(id).append(" -> node").append(rightId).append(";\n");
        } else if (node instanceof UnaryExprNode un) {
            int childId = buildDot(un.getOperand(), sb);
            sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
        } else if (node instanceof FuncCallNode call) {
            for (ExprNode arg : call.getArgs()) {
                int childId = buildDot(arg, sb);
                sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
            }
        }
        return id;
    }

    private String getLabel(ASTNode node) {
        if (node instanceof ProgramNode) return "Program";
        if (node instanceof VarDeclNode v) return "VarDecl\\n" + v.getType() + " " + v.getName();
        if (node instanceof FuncDeclNode f) return "FuncDecl\\n" + f.getName() + ": " + f.getReturnType();
        if (node instanceof ParamNode p) return "Param\\n" + p.getType() + " " + p.getName();
        if (node instanceof BlockNode) return "Block";
        if (node instanceof AssignNode a) return "Assign\\n" + a.getName();
        if (node instanceof IfNode) return "If";
        if (node instanceof WhileNode) return "While";
        if (node instanceof ReturnNode) return "Return";
        if (node instanceof PrintNode) return "Print";
        if (node instanceof ExprStmtNode) return "ExprStmt";
        if (node instanceof BinaryExprNode b) return "BinOp\\n" + b.getOperator();
        if (node instanceof UnaryExprNode u) return "UnaryOp\\n" + u.getOperator();
        if (node instanceof IntLiteralNode i) return "IntLit\\n" + i.getValue();
        if (node instanceof FloatLiteralNode f) return "FloatLit\\n" + f.getValue();
        if (node instanceof StringLiteralNode s) return "StringLit\\n" + s.getValue();
        if (node instanceof BoolLiteralNode b) return "BoolLit\\n" + b.getValue();
        if (node instanceof IdentifierNode id) return "Ident\\n" + id.getName();
        if (node instanceof FuncCallNode c) return "Call\\n" + c.getFuncName();
        return node.getClass().getSimpleName();
    }

    private String escapeDot(String text) {
        return text.replace("\\n", "\\n").replace("\"", "\\\"");
    }
}
