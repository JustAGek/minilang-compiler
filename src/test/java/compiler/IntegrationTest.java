package compiler;

import compiler.ir.TACInstruction;
import compiler.semantic.SemanticError;
import org.junit.Test;

import static org.junit.Assert.*;

// Integration tests: 25 tests covering the full compilation pipeline
// - 9 successful compilation tests (hello, arithmetic, functions, loops, recursion, types, etc.)
// - 2 lexical error tests (invalid characters)
// - 2 syntax error tests (missing semicolon, missing brace)
// - 8 semantic error tests (type mismatch, undeclared var, redeclaration, etc.)
// - 1 visualization test, 1 assembly structure test, 1 no-codegen-on-error test, 1 shadowing test
public class IntegrationTest {

    private MiniLangCompiler.CompilationResult compile(String code) {
        MiniLangCompiler compiler = new MiniLangCompiler();
        return compiler.compile(code);
    }

    // ===== Successful compilation tests =====

    @Test
    public void testHelloWorld() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { print(\"Hello, World!\"); }");
        assertFalse(result.hasErrors());
        assertNotNull(result.ast);
        assertNotNull(result.tac);
        assertNotNull(result.assemblyCode);
    }

    @Test
    public void testArithmeticProgram() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void {\n" +
            "    int a = 3;\n" +
            "    int b = 4;\n" +
            "    int c = (a + b) * 2;\n" +
            "    if (c > 10) { print(c); } else { print(0); }\n" +
            "}");
        assertFalse(result.hasErrors());
        assertNotNull(result.assemblyCode);
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals("+")));
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals("*")));
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals(">")));
    }

    @Test
    public void testFunctionCalls() {
        MiniLangCompiler.CompilationResult result = compile(
            "func add(int a, int b): int { return a + b; }\n" +
            "func main(): void { int r = add(3, 4); print(r); }");
        assertFalse(result.hasErrors());
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals("CALL")));
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals("RETURN")));
    }

    @Test
    public void testWhileLoop() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void {\n" +
            "    int x = 0;\n" +
            "    while (x < 5) { x = x + 1; }\n" +
            "    print(x);\n" +
            "}");
        assertFalse(result.hasErrors());
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals("IF_FALSE")));
        assertTrue(result.tac.stream().anyMatch(i -> i.getOperator().equals("GOTO")));
    }

    @Test
    public void testVariableShadowing() {
        MiniLangCompiler.CompilationResult result = compile(
            "int x = 1;\n" +
            "func main(): void {\n" +
            "    int x = 2;\n" +
            "    { int x = 3; print(x); }\n" +
            "    print(x);\n" +
            "}");
        assertFalse(result.hasErrors());
    }

    @Test
    public void testRecursion() {
        MiniLangCompiler.CompilationResult result = compile(
            "func factorial(int n): int {\n" +
            "    if (n <= 1) { return 1; }\n" +
            "    return n * factorial(n - 1);\n" +
            "}\n" +
            "func main(): void { int r = factorial(5); print(r); }");
        assertFalse(result.hasErrors());
        assertNotNull(result.assemblyCode);
    }

    @Test
    public void testAllTypes() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void {\n" +
            "    int a = 42;\n" +
            "    float b = 3.14;\n" +
            "    string c = \"hello\";\n" +
            "    bool d = true;\n" +
            "    print(a);\n" +
            "}");
        assertFalse(result.hasErrors());
    }

    @Test
    public void testFloatWidening() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void {\n" +
            "    int a = 3;\n" +
            "    float b = a + 1.5;\n" +
            "    print(a);\n" +
            "}");
        assertFalse(result.hasErrors());
    }

    @Test
    public void testStringConcat() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void {\n" +
            "    string a = \"hello\";\n" +
            "    string b = \" world\";\n" +
            "    string c = a + b;\n" +
            "    print(c);\n" +
            "}");
        assertFalse(result.hasErrors());
    }

    // ===== Lexical error tests =====

    @Test
    public void testLexicalError() {
        MiniLangCompiler.CompilationResult result = compile("int x = @5;");
        assertTrue(result.hasLexicalErrors());
        assertTrue(result.lexicalErrors.get(0).contains("Lexical Error"));
    }

    @Test
    public void testMultipleLexicalErrors() {
        MiniLangCompiler.CompilationResult result = compile("int x = @5;\nint y = #10;");
        assertTrue(result.hasLexicalErrors());
        assertTrue(result.lexicalErrors.size() >= 2);
    }

    // ===== Syntax error tests =====

    @Test
    public void testSyntaxErrorMissingSemicolon() {
        MiniLangCompiler.CompilationResult result = compile("int x = 5");
        assertTrue(result.hasSyntaxErrors());
        assertTrue(result.syntaxErrors.get(0).contains("Syntax Error"));
    }

    @Test
    public void testSyntaxErrorMissingBrace() {
        MiniLangCompiler.CompilationResult result = compile("func main(): void { int x = 5;");
        assertTrue(result.hasSyntaxErrors());
    }

    // ===== Semantic error tests =====

    @Test
    public void testSemanticErrorTypeMismatch() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { int x = \"hello\"; }");
        assertTrue(result.hasSemanticErrors());
        assertTrue(result.semanticErrors.stream().anyMatch(
            e -> e.toString().contains("cannot assign")));
    }

    @Test
    public void testSemanticErrorUndeclaredVariable() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { y = 10; }");
        assertTrue(result.hasSemanticErrors());
        assertTrue(result.semanticErrors.stream().anyMatch(
            e -> e.toString().contains("not declared")));
    }

    @Test
    public void testSemanticErrorRedeclaration() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { int x = 1; int x = 2; }");
        assertTrue(result.hasSemanticErrors());
        assertTrue(result.semanticErrors.stream().anyMatch(
            e -> e.toString().contains("already declared")));
    }

    @Test
    public void testSemanticErrorConditionNotBool() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { if (42) { print(1); } }");
        assertTrue(result.hasSemanticErrors());
    }

    @Test
    public void testSemanticErrorWrongArgCount() {
        MiniLangCompiler.CompilationResult result = compile(
            "func add(int a, int b): int { return a + b; }\n" +
            "func main(): void { int r = add(1); }");
        assertTrue(result.hasSemanticErrors());
        assertTrue(result.semanticErrors.stream().anyMatch(
            e -> e.toString().contains("expects")));
    }

    @Test
    public void testSemanticErrorNarrowFloatToInt() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { int x = 3.14; }");
        assertTrue(result.hasSemanticErrors());
    }

    @Test
    public void testSemanticErrorModOnFloat() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { float x = 3.14 % 2.0; }");
        assertTrue(result.hasSemanticErrors());
    }

    @Test
    public void testSameNameVarAndFuncSameScope() {
        MiniLangCompiler.CompilationResult result = compile(
            "int x = 1;\nfunc x(): void {}\nfunc main(): void {}");
        assertTrue(result.hasSemanticErrors());
    }

    @Test
    public void testSameNameVarAndFuncDifferentScopes() {
        MiniLangCompiler.CompilationResult result = compile(
            "func x(): void {}\nfunc main(): void { int x = 1; }");
        assertFalse(result.hasSemanticErrors());
    }

    // ===== Visualization tests =====

    @Test
    public void testVisualizationOutputs() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { int x = 5; print(x); }");
        assertNotNull(result.parseTreeXML);
        assertTrue(result.parseTreeXML.contains("program"));
        assertNotNull(result.parseTreeDot);
        assertTrue(result.parseTreeDot.contains("digraph"));
        assertNotNull(result.astDot);
        assertTrue(result.astDot.contains("digraph"));
        assertNotNull(result.cfgDot);
        assertTrue(result.cfgDot.contains("digraph"));
    }

    // ===== Assembly output tests =====

    @Test
    public void testAssemblyStructure() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { int x = 5; print(x); }");
        assertNotNull(result.assemblyCode);
        assertTrue(result.assemblyCode.contains("section .data"));
        assertTrue(result.assemblyCode.contains("section .bss"));
        assertTrue(result.assemblyCode.contains("section .text"));
        assertTrue(result.assemblyCode.contains("global main"));
        assertTrue(result.assemblyCode.contains("extern printf"));
        assertTrue(result.assemblyCode.contains("main:"));
        assertTrue(result.assemblyCode.contains("push ebp"));
        assertTrue(result.assemblyCode.contains("ret"));
    }

    @Test
    public void testNoCodegenOnSemanticError() {
        MiniLangCompiler.CompilationResult result = compile(
            "func main(): void { int x = \"hello\"; }");
        assertTrue(result.hasSemanticErrors());
        assertNull(result.assemblyCode);
        assertNotNull(result.tac);
    }
}
