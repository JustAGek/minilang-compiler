package compiler.semantic;

import java.util.*;

// Symbol table implemented as a stack of hash maps (one map per scope)
// - enterScope(): push a new empty scope onto the stack
// - exitScope(): pop the top scope (destroys all its symbols)
// - declare(): add a symbol to the current scope (detects redeclaration)
// - lookup(): search from innermost to outermost scope (supports shadowing)
// - lookupLocal(): check only the current scope (for redeclaration detection)
public class SymbolTable {
    private final Deque<Map<String, Symbol>> scopes = new ArrayDeque<>();
    private int currentLevel = -1;

    // Push a new scope onto the stack (called at: global, function, block, if, while)
    public void enterScope() {
        scopes.push(new LinkedHashMap<>());
        currentLevel++;
    }

    // Pop the current scope — all symbols declared in it are gone
    public void exitScope() {
        scopes.pop();
        currentLevel--;
    }

    // Add a symbol to the current scope; returns false if already declared
    public boolean declare(Symbol symbol) {
        Map<String, Symbol> current = scopes.peek();
        if (current.containsKey(symbol.getName())) {
            return false; // already declared in this scope
        }
        current.put(symbol.getName(), symbol);
        return true;
    }

    // Search from inner scope to outer scope — first match wins (shadowing)
    public Symbol lookup(String name) {
        for (Map<String, Symbol> scope : scopes) {
            Symbol s = scope.get(name);
            if (s != null) return s;
        }
        return null;
    }

    // Check only the current (innermost) scope — used for redeclaration detection
    public Symbol lookupLocal(String name) {
        return scopes.peek().get(name);
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public Map<String, Symbol> getCurrentScope() {
        return scopes.peek();
    }

    public List<Map<String, Symbol>> getAllScopes() {
        return new ArrayList<>(scopes);
    }
}
