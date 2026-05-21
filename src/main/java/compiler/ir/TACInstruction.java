package compiler.ir;

// One Three-Address Code instruction in Quadruple form: (operator, arg1, arg2, result)
// - Operators: =, +, -, *, /, %, <, >, ==, !=, &&, ||, UMINUS, NOT
// - Control flow: IF_FALSE, GOTO, LABEL, FUNC_BEGIN, FUNC_END
// - Functions: PARAM, CALL, RETURN
// - toString(): human-readable format; toQuadruple(): formal (op, a1, a2, res) format
public class TACInstruction {
    private final String operator;
    private final String arg1;
    private final String arg2;
    private final String result;

    public TACInstruction(String operator, String arg1, String arg2, String result) {
        this.operator = operator;
        this.arg1 = arg1;
        this.arg2 = arg2;
        this.result = result;
    }

    public String getOperator() { return operator; }
    public String getArg1() { return arg1; }
    public String getArg2() { return arg2; }
    public String getResult() { return result; }

    @Override
    public String toString() {
        return switch (operator) {
            case "LABEL" -> result + ":";
            case "GOTO" -> "  GOTO " + result;
            case "IF_FALSE" -> "  IF_FALSE " + arg1 + " GOTO " + result;
            case "IF_TRUE" -> "  IF_TRUE " + arg1 + " GOTO " + result;
            case "PARAM" -> "  PARAM " + arg1;
            case "CALL" -> "  " + result + " = CALL " + arg1 + ", " + arg2;
            case "RETURN" -> arg1 != null ? "  RETURN " + arg1 : "  RETURN";
            case "FUNC_BEGIN" -> "FUNC_BEGIN " + result;
            case "FUNC_END" -> "FUNC_END " + result;
            case "PRINT" -> "  PRINT " + arg1;
            case "=" -> "  " + result + " = " + arg1;
            default -> "  " + result + " = " + arg1 + " " + operator + " " + arg2;
        };
    }

    public String toQuadruple() {
        return "( " + pad(operator) + ", " + pad(arg1) + ", " + pad(arg2) + ", " + pad(result) + " )";
    }

    private String pad(String s) {
        return s == null ? "_" : s;
    }
}
