package compiler.semantic;

// Represents one entry in the symbol table
// - Stores name, type, kind (VARIABLE/FUNCTION/PARAMETER), and scope level
// - Functions also store paramTypes (list of expected parameter types)
public class Symbol {
    public enum SymbolKind { VARIABLE, FUNCTION, PARAMETER }

    private final String name;
    private final String type;
    private final SymbolKind kind;
    private final int scopeLevel;
    private java.util.List<String> paramTypes; // for functions only

    public Symbol(String name, String type, SymbolKind kind, int scopeLevel) {
        this.name = name;
        this.type = type;
        this.kind = kind;
        this.scopeLevel = scopeLevel;
    }

    public String getName() { return name; }
    public String getType() { return type; }
    public SymbolKind getKind() { return kind; }
    public int getScopeLevel() { return scopeLevel; }
    public java.util.List<String> getParamTypes() { return paramTypes; }
    public void setParamTypes(java.util.List<String> paramTypes) { this.paramTypes = paramTypes; }

    @Override
    public String toString() {
        return name + " : " + type + " (" + kind + ", scope=" + scopeLevel + ")";
    }
}
