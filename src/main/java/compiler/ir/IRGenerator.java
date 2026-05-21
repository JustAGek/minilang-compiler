package compiler.ir;

import compiler.ast.nodes.*;

import java.util.ArrayList;
import java.util.List;

// Generates Three-Address Code (TAC) from the AST (Stage 5 of the compiler)
// - Walks the AST and emits quadruples: (operator, arg1, arg2, result)
// - newTemp() creates temporary variables: t0, t1, t2, ...
// - newLabel() creates jump labels: L0, L1, L2, ...
// - Booleans are converted to 1 (true) / 0 (false) in TAC
public class IRGenerator {
    private final List<TACInstruction> instructions = new ArrayList<>();
    private int tempCount = 0;
    private int labelCount = 0;

    public List<TACInstruction> generate(ProgramNode program) {
        for (ASTNode node : program.getDeclarations()) {
            generateNode(node);
        }
        return instructions;
    }

    private String newTemp() {
        return "t" + tempCount++;
    }

    private String newLabel() {
        return "L" + labelCount++;
    }

    private void emit(String op, String arg1, String arg2, String result) {
        instructions.add(new TACInstruction(op, arg1, arg2, result));
    }

    private void generateNode(ASTNode node) {
        if (node instanceof VarDeclNode v) generateVarDecl(v);
        else if (node instanceof FuncDeclNode f) generateFuncDecl(f);
        else if (node instanceof AssignNode a) generateAssign(a);
        else if (node instanceof IfNode i) generateIf(i);
        else if (node instanceof WhileNode w) generateWhile(w);
        else if (node instanceof ReturnNode r) generateReturn(r);
        else if (node instanceof PrintNode p) generatePrint(p);
        else if (node instanceof BlockNode b) generateBlock(b);
        else if (node instanceof ExprStmtNode e) generateExpr(e.getExpr());
    }

    // Variable declaration: emit (=, value, _, name) if initializer exists
    private void generateVarDecl(VarDeclNode node) {
        if (node.getInitializer() != null) {
            String val = generateExpr(node.getInitializer());
            emit("=", val, null, node.getName());
        }
    }

    // Function: emit FUNC_BEGIN, generate body, emit FUNC_END
    private void generateFuncDecl(FuncDeclNode node) {
        emit("FUNC_BEGIN", null, null, node.getName());
        for (ASTNode stmt : node.getBody().getStatements()) {
            generateNode(stmt);
        }
        emit("FUNC_END", null, null, node.getName());
    }

    private void generateAssign(AssignNode node) {
        String val = generateExpr(node.getValue());
        emit("=", val, null, node.getName());
    }

    // If statement: emit IF_FALSE cond GOTO elseLabel, then block, GOTO end, else block
    private void generateIf(IfNode node) {
        String cond = generateExpr(node.getCondition());
        String elseLabel = newLabel();
        String endLabel = node.getElseBlock() != null ? newLabel() : elseLabel;

        emit("IF_FALSE", cond, null, elseLabel);

        for (ASTNode stmt : node.getThenBlock().getStatements()) {
            generateNode(stmt);
        }

        if (node.getElseBlock() != null) {
            emit("GOTO", null, null, endLabel);
            emit("LABEL", null, null, elseLabel);
            for (ASTNode stmt : node.getElseBlock().getStatements()) {
                generateNode(stmt);
            }
            emit("LABEL", null, null, endLabel);
        } else {
            emit("LABEL", null, null, elseLabel);
        }
    }

    // While loop: LABEL start, evaluate cond, IF_FALSE GOTO end, body, GOTO start, LABEL end
    private void generateWhile(WhileNode node) {
        String startLabel = newLabel();
        String endLabel = newLabel();

        emit("LABEL", null, null, startLabel);
        String cond = generateExpr(node.getCondition());
        emit("IF_FALSE", cond, null, endLabel);

        for (ASTNode stmt : node.getBody().getStatements()) {
            generateNode(stmt);
        }

        emit("GOTO", null, null, startLabel);
        emit("LABEL", null, null, endLabel);
    }

    private void generateReturn(ReturnNode node) {
        if (node.getValue() != null) {
            String val = generateExpr(node.getValue());
            emit("RETURN", val, null, null);
        } else {
            emit("RETURN", null, null, null);
        }
    }

    // Print: emit PARAM for the value, then CALL print with 1 arg
    private void generatePrint(PrintNode node) {
        String val = generateExpr(node.getValue());
        emit("PARAM", val, null, null);
        emit("CALL", "print", "1", null);
    }

    private void generateBlock(BlockNode node) {
        for (ASTNode stmt : node.getStatements()) {
            generateNode(stmt);
        }
    }

    // Generate TAC for an expression; returns the name/temp holding the result
    // - Literals return their value directly ("42", "3.14", "\"hello\"")
    // - Identifiers return the variable name
    // - Binary/Unary: evaluate operands, emit operation, return temp name
    // - Function call: emit PARAMs, emit CALL, return temp with result
    private String generateExpr(ExprNode node) {
        if (node instanceof IntLiteralNode lit) {
            return String.valueOf(lit.getValue());
        }
        if (node instanceof FloatLiteralNode lit) {
            return String.valueOf(lit.getValue());
        }
        if (node instanceof StringLiteralNode lit) {
            return "\"" + lit.getValue() + "\"";
        }
        if (node instanceof BoolLiteralNode lit) {
            return lit.getValue() ? "1" : "0";
        }
        if (node instanceof IdentifierNode id) {
            return id.getName();
        }
        if (node instanceof BinaryExprNode bin) {
            String left = generateExpr(bin.getLeft());
            String right = generateExpr(bin.getRight());
            String temp = newTemp();
            emit(bin.getOperator(), left, right, temp);
            return temp;
        }
        if (node instanceof UnaryExprNode un) {
            String operand = generateExpr(un.getOperand());
            String temp = newTemp();
            if (un.getOperator().equals("-")) {
                emit("UMINUS", operand, null, temp);
            } else {
                emit("NOT", operand, null, temp);
            }
            return temp;
        }
        if (node instanceof FuncCallNode call) {
            List<String> argTemps = new ArrayList<>();
            for (ExprNode arg : call.getArgs()) {
                argTemps.add(generateExpr(arg));
            }
            for (String argTemp : argTemps) {
                emit("PARAM", argTemp, null, null);
            }
            String temp = newTemp();
            emit("CALL", call.getFuncName(), String.valueOf(call.getArgs().size()), temp);
            return temp;
        }
        return "???";
    }

    public List<TACInstruction> getInstructions() {
        return instructions;
    }
}
