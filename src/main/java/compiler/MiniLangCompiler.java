package compiler;

import compiler.ast.ASTBuilder;
import compiler.ast.nodes.ProgramNode;
import compiler.codegen.CodeGenerator;
import compiler.ir.IRGenerator;
import compiler.ir.TACInstruction;
import compiler.lexer.LexicalErrorListener;
import compiler.parser.SyntaxErrorListener;
import compiler.semantic.SemanticAnalyzer;
import compiler.semantic.SemanticError;
import compiler.viz.ASTDotExporter;
import compiler.viz.CFGDotExporter;
import compiler.viz.ParseTreeDotExporter;
import compiler.viz.ParseTreeXMLExporter;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// Pipeline orchestrator: chains all compiler stages together
// - compile(sourceCode): runs the full pipeline and returns CompilationResult
// - CompilationResult: holds all outputs (tokens, AST, errors, TAC, assembly, visualizations)
// - Pipeline: Lexer → Parser → ASTBuilder → SemanticAnalyzer → IRGenerator → CodeGenerator
// - Skips code generation if semantic errors exist
// - writeOutputs(): saves .dot, .xml, .asm, .txt files to output directory
public class MiniLangCompiler {

    // Holds all outputs from each compilation stage
    public static class CompilationResult {
        public CommonTokenStream tokens;
        public ParseTree parseTree;
        public ProgramNode ast;
        public List<SemanticError> semanticErrors;
        public List<TACInstruction> tac;
        public String assemblyCode;

        public List<String> lexicalErrors;
        public List<String> syntaxErrors;

        public String parseTreeXML;
        public String parseTreeDot;
        public String astDot;
        public String cfgDot;

        public boolean hasLexicalErrors() { return lexicalErrors != null && !lexicalErrors.isEmpty(); }
        public boolean hasSyntaxErrors() { return syntaxErrors != null && !syntaxErrors.isEmpty(); }
        public boolean hasSemanticErrors() { return semanticErrors != null && !semanticErrors.isEmpty(); }
        public boolean hasErrors() { return hasLexicalErrors() || hasSyntaxErrors() || hasSemanticErrors(); }
    }

    // Runs the full compilation pipeline on a source code string
    public CompilationResult compile(String sourceCode) {
        CompilationResult result = new CompilationResult();

        // Stage 1: Lexical Analysis
        MiniLangLexer lexer = new MiniLangLexer(CharStreams.fromString(sourceCode));
        LexicalErrorListener lexErrorListener = new LexicalErrorListener();
        lexer.removeErrorListeners();
        lexer.addErrorListener(lexErrorListener);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        tokens.fill();
        result.tokens = tokens;
        result.lexicalErrors = lexErrorListener.getErrors();

        // Stage 2: Syntax Analysis
        MiniLangParser parser = new MiniLangParser(tokens);
        SyntaxErrorListener syntaxErrorListener = new SyntaxErrorListener();
        parser.removeErrorListeners();
        parser.addErrorListener(syntaxErrorListener);
        ParseTree parseTree = parser.program();
        result.parseTree = parseTree;
        result.syntaxErrors = syntaxErrorListener.getErrors();

        // Visualization: Parse Tree XML and DOT
        result.parseTreeXML = new ParseTreeXMLExporter().export(parseTree, parser);
        result.parseTreeDot = new ParseTreeDotExporter().export(parseTree, parser);

        // Stage 3: AST Construction
        if (result.hasSyntaxErrors()) {
            try {
                ASTBuilder builder = new ASTBuilder();
                result.ast = (ProgramNode) builder.visit(parseTree);
                result.astDot = new ASTDotExporter().export(result.ast);
            } catch (Exception e) {
                // AST build failed due to syntax errors
            }
            return result;
        }

        ASTBuilder builder = new ASTBuilder();
        result.ast = (ProgramNode) builder.visit(parseTree);
        result.astDot = new ASTDotExporter().export(result.ast);

        // Stage 4: Semantic Analysis
        SemanticAnalyzer analyzer = new SemanticAnalyzer();
        analyzer.analyze(result.ast);
        result.semanticErrors = analyzer.getErrors();

        // Stage 5: TAC Generation
        IRGenerator irGen = new IRGenerator();
        result.tac = irGen.generate(result.ast);

        // Visualization: CFG DOT
        result.cfgDot = new CFGDotExporter().export(result.tac);

        // Stage 6: Code Generation (only if no semantic errors)
        if (!result.hasSemanticErrors()) {
            CodeGenerator codeGen = new CodeGenerator();
            result.assemblyCode = codeGen.generate(result.tac, result.ast);
        }

        return result;
    }

    // Convenience: reads a file then compiles it
    public CompilationResult compileFile(String filePath) throws IOException {
        String source = Files.readString(Path.of(filePath));
        return compile(source);
    }

    // Writes all generated files (.dot, .xml, .asm, tac.txt) to the output directory
    public void writeOutputs(CompilationResult result, String outputDir) throws IOException {
        Path dir = Path.of(outputDir);
        Files.createDirectories(dir);

        if (result.parseTreeXML != null) {
            Files.writeString(dir.resolve("parse_tree.xml"), result.parseTreeXML);
        }
        if (result.parseTreeDot != null) {
            Files.writeString(dir.resolve("parse_tree.dot"), result.parseTreeDot);
        }
        if (result.astDot != null) {
            Files.writeString(dir.resolve("ast.dot"), result.astDot);
        }
        if (result.tac != null) {
            StringBuilder tacStr = new StringBuilder();
            for (TACInstruction instr : result.tac) {
                tacStr.append(instr.toQuadruple()).append("\n");
            }
            Files.writeString(dir.resolve("tac.txt"), tacStr.toString());
        }
        if (result.cfgDot != null) {
            Files.writeString(dir.resolve("cfg.dot"), result.cfgDot);
        }
        if (result.assemblyCode != null) {
            Files.writeString(dir.resolve("output.asm"), result.assemblyCode);
        }
    }
}
