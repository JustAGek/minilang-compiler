package compiler;

import compiler.ir.TACInstruction;
import compiler.semantic.SemanticError;

import org.antlr.v4.runtime.Token;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

// CLI entry point for the MiniLang Compiler
// - Usage: java -jar MiniLangCompiler.jar <input.minilang> [options]
// - Options: --tokens, --parse-tree, --xml, --ast, --tac, --asm, --all, -o <dir>
// - Runs the full pipeline and prints results to console
// - Writes output files (.dot, .xml, .asm) to output directory
public class Main {

    private static final String USAGE = "Usage: java -jar MiniLangCompiler.jar <input.minilang> [options]\n" +
            "Options:\n" +
            "  --tokens       Print token stream\n" +
            "  --parse-tree   Print parse tree (text)\n" +
            "  --xml          Export parse tree as XML\n" +
            "  --ast          Print AST (text)\n" +
            "  --tac          Print Three-Address Code\n" +
            "  --asm          Print x86 assembly\n" +
            "  --all          Print all stages (default)\n" +
            "  -o <dir>       Output directory for .dot, .xml, .asm files (default: output/)";

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println(USAGE);
            System.exit(1);
        }

        String inputFile = args[0];
        String outputDir = "output";
        Set<String> options = new HashSet<>();

        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("-o") && i + 1 < args.length) {
                outputDir = args[++i];
            } else {
                options.add(args[i]);
            }
        }

        boolean showAll = options.isEmpty() || options.contains("--all");
        boolean showTokens = showAll || options.contains("--tokens");
        boolean showParseTree = showAll || options.contains("--parse-tree");
        boolean showXML = showAll || options.contains("--xml");
        boolean showAST = showAll || options.contains("--ast");
        boolean showTAC = showAll || options.contains("--tac");
        boolean showASM = showAll || options.contains("--asm");

        MiniLangCompiler compiler = new MiniLangCompiler();
        MiniLangCompiler.CompilationResult result;

        try {
            result = compiler.compileFile(inputFile);
        } catch (IOException e) {
            System.err.println("Error: cannot read file '" + inputFile + "': " + e.getMessage());
            System.exit(1);
            return;
        }

        String fileName = Path.of(inputFile).getFileName().toString();
        System.out.println("========== MiniLang Compiler ==========");
        System.out.println("Source file: " + fileName);
        System.out.println();

        // --- Lexical Analysis ---
        System.out.println("--- Lexical Analysis ---");
        if (result.hasLexicalErrors()) {
            for (String err : result.lexicalErrors) {
                System.out.println(err);
            }
        }
        if (showTokens) {
            StringBuilder tokenStr = new StringBuilder("Tokens: [");
            boolean first = true;
            for (Token token : result.tokens.getTokens()) {
                if (token.getType() == Token.EOF) continue;
                if (!first) tokenStr.append(", ");
                String typeName = MiniLangLexer.VOCABULARY.getSymbolicName(token.getType());
                tokenStr.append(typeName);
                if (typeName != null && (typeName.contains("LITERAL") || typeName.equals("ID"))) {
                    tokenStr.append("(").append(token.getText()).append(")");
                }
                first = false;
            }
            tokenStr.append("]");
            System.out.println(tokenStr);
        }
        System.out.println();

        // --- Syntax Analysis ---
        System.out.println("--- Syntax Analysis ---");
        if (result.hasSyntaxErrors()) {
            for (String err : result.syntaxErrors) {
                System.out.println(err);
            }
        } else {
            System.out.println("No syntax errors found.");
        }
        if (showParseTree) {
            System.out.println("Parse tree exported to: " + outputDir + "/parse_tree.dot");
        }
        if (showXML) {
            System.out.println("Parse tree XML exported to: " + outputDir + "/parse_tree.xml");
        }
        System.out.println();

        if (result.ast != null) {
            System.out.println("--- AST Construction ---");
            if (showAST) {
                System.out.println("AST constructed successfully.");
                System.out.println("AST exported to: " + outputDir + "/ast.dot");
            }
            System.out.println();

            System.out.println("--- Semantic Analysis ---");
            if (result.hasSemanticErrors()) {
                for (SemanticError err : result.semanticErrors) {
                    System.out.println(err);
                }
            } else {
                System.out.println("No semantic errors found.");
            }
            System.out.println();

            if (result.tac != null) {
                System.out.println("--- IR Generation (TAC) ---");
                if (showTAC) {
                    System.out.println("Three-Address Code (Quadruples):");
                    for (TACInstruction instr : result.tac) {
                        System.out.println(instr.toQuadruple());
                    }
                    System.out.println("TAC exported to: " + outputDir + "/tac.txt");
                    System.out.println("CFG exported to: " + outputDir + "/cfg.dot");
                }
                System.out.println();
            }

            if (result.assemblyCode != null) {
                System.out.println("--- Code Generation (x86) ---");
                if (showASM) {
                    System.out.println(result.assemblyCode);
                }
                System.out.println("Assembly written to: " + outputDir + "/output.asm");
                System.out.println();
            }
        }

        try {
            compiler.writeOutputs(result, outputDir);
        } catch (IOException e) {
            System.err.println("Warning: failed to write output files: " + e.getMessage());
        }

        if (result.hasErrors()) {
            System.out.println("========== Compilation Failed ==========");
            System.exit(1);
        } else {
            System.out.println("========== Compilation Successful ==========");
        }
    }
}
