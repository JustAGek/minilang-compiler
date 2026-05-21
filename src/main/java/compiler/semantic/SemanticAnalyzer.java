package compiler.semantic;

import compiler.ast.nodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// Performs semantic analysis on the AST (Stage 4 of the compiler)
// - Manages scopes via SymbolTable (enter/exit at blocks, functions)
// - Checks: variable declared before use, no redeclaration, type compatibility
// - Checks: function arg count/types, condition must be bool, return type match
// - Collects ALL errors (does not stop at first error)
public class SemanticAnalyzer {
    private final SymbolTable symbolTable = new SymbolTable();
    private final List<SemanticError> errors = new ArrayList<>();
    private String currentFunctionReturnType = null;

    // Entry point: walks the entire AST starting from global scope
    public void analyze(ProgramNode program) {
        symbolTable.enterScope(); // global scope
        for (ASTNode node : program.getDeclarations()) {
            analyzeNode(node);
        }
        symbolTable.exitScope();
    }

    public List<SemanticError> getErrors() { return errors; }
    public boolean hasErrors() { return !errors.isEmpty(); }
    public SymbolTable getSymbolTable() { return symbolTable; }

    private void addError(int line, String message) {
        errors.add(new SemanticError(line, message));
    }

    // Dispatcher: routes each AST node to its specific analysis method
    private void analyzeNode(ASTNode node) {
        if (node instanceof VarDeclNode v) analyzeVarDecl(v);
        else if (node instanceof FuncDeclNode f) analyzeFuncDecl(f);
        else if (node instanceof AssignNode a) analyzeAssign(a);
        else if (node instanceof IfNode i) analyzeIf(i);
        else if (node instanceof WhileNode w) analyzeWhile(w);
        else if (node instanceof ReturnNode r) analyzeReturn(r);
        else if (node instanceof PrintNode p) analyzePrint(p);
        else if (node instanceof BlockNode b) analyzeBlock(b);
        else if (node instanceof ExprStmtNode e) analyzeExpr(e.getExpr());
    }

    // Check var declaration: no redeclaration, initializer type matches declared type
    private void analyzeVarDecl(VarDeclNode node) {
        // Check for redeclaration in same scope
        Symbol existing = symbolTable.lookupLocal(node.getName());
        if (existing != null) {
            addError(node.getLine(), "variable '" + node.getName() + "' already declared in this scope");
            return;
        }

        // Check for name conflict with function in same scope
        Symbol funcConflict = symbolTable.lookupLocal(node.getName());
        if (funcConflict != null && funcConflict.getKind() == Symbol.SymbolKind.FUNCTION) {
            addError(node.getLine(), "'" + node.getName() + "' conflicts with function in same scope");
            return;
        }

        Symbol symbol = new Symbol(node.getName(), node.getType(), Symbol.SymbolKind.VARIABLE, symbolTable.getCurrentLevel());
        symbolTable.declare(symbol);

        // Check initializer type
        if (node.getInitializer() != null) {
            String initType = analyzeExpr(node.getInitializer());
            if (initType != null) {
                checkAssignmentCompatibility(node.getType(), initType, node.getLine());
            }
        }
    }

    // Check function declaration: no redeclaration, enter new scope for params+body
    private void analyzeFuncDecl(FuncDeclNode node) {
        // Check for redeclaration
        Symbol existing = symbolTable.lookupLocal(node.getName());
        if (existing != null) {
            addError(node.getLine(), "'" + node.getName() + "' already declared in this scope");
            return;
        }

        Symbol funcSymbol = new Symbol(node.getName(), node.getReturnType(), Symbol.SymbolKind.FUNCTION, symbolTable.getCurrentLevel());
        List<String> paramTypes = node.getParams().stream().map(ParamNode::getType).collect(Collectors.toList());
        funcSymbol.setParamTypes(paramTypes);
        symbolTable.declare(funcSymbol);

        // Enter function scope
        String prevReturnType = currentFunctionReturnType;
        currentFunctionReturnType = node.getReturnType();
        symbolTable.enterScope();

        // Declare parameters
        for (ParamNode param : node.getParams()) {
            Symbol paramSymbol = new Symbol(param.getName(), param.getType(), Symbol.SymbolKind.PARAMETER, symbolTable.getCurrentLevel());
            if (!symbolTable.declare(paramSymbol)) {
                addError(param.getLine(), "duplicate parameter '" + param.getName() + "'");
            }
        }

        // Analyze body
        for (ASTNode stmt : node.getBody().getStatements()) {
            analyzeNode(stmt);
        }

        symbolTable.exitScope();
        currentFunctionReturnType = prevReturnType;
    }

    // Check assignment: variable must be declared, value type must be compatible
    private void analyzeAssign(AssignNode node) {
        Symbol symbol = symbolTable.lookup(node.getName());
        if (symbol == null) {
            addError(node.getLine(), "variable '" + node.getName() + "' is not declared");
            return;
        }
        String exprType = analyzeExpr(node.getValue());
        if (exprType != null) {
            checkAssignmentCompatibility(symbol.getType(), exprType, node.getLine());
        }
    }

    // Check if statement: condition must be bool, enter new scope for each branch
    private void analyzeIf(IfNode node) {
        String condType = analyzeExpr(node.getCondition());
        if (condType != null && !condType.equals("bool")) {
            addError(node.getCondition().getLine(), "condition must be bool, got " + condType);
        }
        symbolTable.enterScope();
        for (ASTNode stmt : node.getThenBlock().getStatements()) {
            analyzeNode(stmt);
        }
        symbolTable.exitScope();

        if (node.getElseBlock() != null) {
            symbolTable.enterScope();
            for (ASTNode stmt : node.getElseBlock().getStatements()) {
                analyzeNode(stmt);
            }
            symbolTable.exitScope();
        }
    }

    // Check while loop: condition must be bool, enter new scope for body
    private void analyzeWhile(WhileNode node) {
        String condType = analyzeExpr(node.getCondition());
        if (condType != null && !condType.equals("bool")) {
            addError(node.getCondition().getLine(), "condition must be bool, got " + condType);
        }
        symbolTable.enterScope();
        for (ASTNode stmt : node.getBody().getStatements()) {
            analyzeNode(stmt);
        }
        symbolTable.exitScope();
    }

    // Check return: must be inside a function, return type must match function's declared return type
    private void analyzeReturn(ReturnNode node) {
        if (currentFunctionReturnType == null) {
            addError(node.getLine(), "return statement outside of function");
            return;
        }
        if (node.getValue() != null) {
            String retType = analyzeExpr(node.getValue());
            if (retType != null && !currentFunctionReturnType.equals("void")) {
                checkAssignmentCompatibility(currentFunctionReturnType, retType, node.getLine());
            }
        } else if (!currentFunctionReturnType.equals("void")) {
            addError(node.getLine(), "non-void function must return a value");
        }
    }

    private void analyzePrint(PrintNode node) {
        analyzeExpr(node.getValue());
    }

    private void analyzeBlock(BlockNode node) {
        symbolTable.enterScope();
        for (ASTNode stmt : node.getStatements()) {
            analyzeNode(stmt);
        }
        symbolTable.exitScope();
    }

    // Main type-checking dispatcher for expressions
    // - Returns the resolved type string ("int", "float", "bool", "string", "void")
    // - Sets node.resolvedType for later use by IR generator
    private String analyzeExpr(ExprNode node) {
        if (node instanceof IntLiteralNode) {
            node.setResolvedType("int");
            return "int";
        }
        if (node instanceof FloatLiteralNode) {
            node.setResolvedType("float");
            return "float";
        }
        if (node instanceof StringLiteralNode) {
            node.setResolvedType("string");
            return "string";
        }
        if (node instanceof BoolLiteralNode) {
            node.setResolvedType("bool");
            return "bool";
        }
        if (node instanceof IdentifierNode id) {
            Symbol symbol = symbolTable.lookup(id.getName());
            if (symbol == null) {
                addError(id.getLine(), "variable '" + id.getName() + "' is not declared");
                return null;
            }
            id.setResolvedType(symbol.getType());
            return symbol.getType();
        }
        if (node instanceof BinaryExprNode bin) {
            return analyzeBinaryExpr(bin);
        }
        if (node instanceof UnaryExprNode un) {
            return analyzeUnaryExpr(un);
        }
        if (node instanceof FuncCallNode call) {
            return analyzeFuncCall(call);
        }
        return null;
    }

    // Type-check binary expressions: validates operator+operand type combinations
    // - Arithmetic (+,-,*,/): numeric operands → int or float result
    // - Modulo (%): both must be int
    // - String concat (+): both string → string
    // - Comparison (<,>,<=,>=,==,!=): numeric → bool
    // - Logical (&&,||): both bool → bool
    private String analyzeBinaryExpr(BinaryExprNode node) {
        String leftType = analyzeExpr(node.getLeft());
        String rightType = analyzeExpr(node.getRight());
        if (leftType == null || rightType == null) return null;

        String op = node.getOperator();

        switch (op) {
            case "+":
                if (leftType.equals("string") && rightType.equals("string")) {
                    node.setResolvedType("string");
                    return "string";
                }
                // fall through to arithmetic
            case "-", "*", "/":
                if (isNumeric(leftType) && isNumeric(rightType)) {
                    String resultType = (leftType.equals("float") || rightType.equals("float")) ? "float" : "int";
                    node.setResolvedType(resultType);
                    return resultType;
                }
                addError(node.getLine(), "cannot apply '" + op + "' to " + leftType + " and " + rightType);
                return null;

            case "%":
                if (leftType.equals("int") && rightType.equals("int")) {
                    node.setResolvedType("int");
                    return "int";
                }
                addError(node.getLine(), "operator '%' requires int operands, got " + leftType + " and " + rightType);
                return null;

            case "<", ">", "<=", ">=":
                if (isNumeric(leftType) && isNumeric(rightType)) {
                    node.setResolvedType("bool");
                    return "bool";
                }
                addError(node.getLine(), "cannot apply '" + op + "' to " + leftType + " and " + rightType);
                return null;

            case "==", "!=":
                if ((isNumeric(leftType) && isNumeric(rightType)) || leftType.equals(rightType)) {
                    node.setResolvedType("bool");
                    return "bool";
                }
                addError(node.getLine(), "cannot apply '" + op + "' to " + leftType + " and " + rightType);
                return null;

            case "&&", "||":
                if (leftType.equals("bool") && rightType.equals("bool")) {
                    node.setResolvedType("bool");
                    return "bool";
                }
                addError(node.getLine(), "operator '" + op + "' requires bool operands, got " + leftType + " and " + rightType);
                return null;

            default:
                addError(node.getLine(), "unknown operator '" + op + "'");
                return null;
        }
    }

    // Type-check unary expressions: "-" needs numeric, "!" needs bool
    private String analyzeUnaryExpr(UnaryExprNode node) {
        String operandType = analyzeExpr(node.getOperand());
        if (operandType == null) return null;

        if (node.getOperator().equals("-")) {
            if (isNumeric(operandType)) {
                node.setResolvedType(operandType);
                return operandType;
            }
            addError(node.getLine(), "cannot negate " + operandType);
            return null;
        }
        if (node.getOperator().equals("!")) {
            if (operandType.equals("bool")) {
                node.setResolvedType("bool");
                return "bool";
            }
            addError(node.getLine(), "cannot apply '!' to " + operandType);
            return null;
        }
        return null;
    }

    // Type-check function call: verify function exists, arg count matches, arg types match
    private String analyzeFuncCall(FuncCallNode node) {
        // Special case for print
        if (node.getFuncName().equals("print")) {
            if (node.getArgs().size() != 1) {
                addError(node.getLine(), "print expects 1 argument but got " + node.getArgs().size());
            } else {
                analyzeExpr(node.getArgs().get(0));
            }
            node.setResolvedType("void");
            return "void";
        }

        Symbol symbol = symbolTable.lookup(node.getFuncName());
        if (symbol == null) {
            addError(node.getLine(), "function '" + node.getFuncName() + "' is not declared");
            return null;
        }
        if (symbol.getKind() != Symbol.SymbolKind.FUNCTION) {
            addError(node.getLine(), "'" + node.getFuncName() + "' is not a function");
            return null;
        }

        // Check argument count
        List<String> paramTypes = symbol.getParamTypes();
        if (paramTypes != null && paramTypes.size() != node.getArgs().size()) {
            addError(node.getLine(), "function '" + node.getFuncName() + "' expects " + paramTypes.size() + " arguments but got " + node.getArgs().size());
            return symbol.getType();
        }

        // Check argument types
        for (int i = 0; i < node.getArgs().size(); i++) {
            String argType = analyzeExpr(node.getArgs().get(i));
            if (argType != null && paramTypes != null && i < paramTypes.size()) {
                checkAssignmentCompatibility(paramTypes.get(i), argType, node.getArgs().get(i).getLine());
            }
        }

        node.setResolvedType(symbol.getType());
        return symbol.getType();
    }

    // Core assignment rule: same type OK, int→float OK (widening), everything else ERROR
    private void checkAssignmentCompatibility(String targetType, String sourceType, int line) {
        if (targetType.equals(sourceType)) return;
        if (targetType.equals("float") && sourceType.equals("int")) return; // widening OK
        addError(line, "cannot assign " + sourceType + " to " + targetType);
    }

    private boolean isNumeric(String type) {
        return "int".equals(type) || "float".equals(type);
    }
}
