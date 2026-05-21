package compiler.semantic;

// Represents one semantic error with line number and message
// - Created by SemanticAnalyzer when type/scope violations are found
// - toString() produces: "Semantic Error at line X: message"
public class SemanticError {
    private final int line;
    private final String message;

    public SemanticError(int line, String message) {
        this.line = line;
        this.message = message;
    }

    public int getLine() { return line; }
    public String getMessage() { return message; }

    @Override
    public String toString() {
        return "Semantic Error at line " + line + ": " + message;
    }
}
