# MiniLang Compiler

A full pipeline compiler for MiniLang, from lexing and parsing to semantic analysis, intermediate code, and x86 assembly generation. The project includes visualizers for parse trees, ASTs, and CFGs, plus a small suite of example programs.

## Features
- Lexer and parser generated with ANTLR4
- AST construction and semantic analysis
- Three-Address Code (TAC) IR generation
- x86 code generation
- Visual exports: parse tree, AST, and CFG (.dot, .xml)
- CLI with stage-by-stage output controls

## Requirements
- Java 17+
- Maven 3.8+

## Build
```bash
mvn clean package
```

This produces a runnable shaded JAR in target/.

## Run
```bash
java -jar target/MiniLangCompiler-1.0-SNAPSHOT.jar examples/hello.minilang
```

### Options
```text
--tokens       Print token stream
--parse-tree   Print parse tree (text)
--xml          Export parse tree as XML
--ast          Print AST (text)
--tac          Print Three-Address Code
--asm          Print x86 assembly
--all          Print all stages (default)
-o <dir>       Output directory for .dot, .xml, .asm files (default: output/)
```

### Example
```bash
java -jar target/MiniLangCompiler-1.0-SNAPSHOT.jar examples/full_program.minilang --tac --asm -o output
```

## Output Artifacts
By default, outputs are written to output/:
- parse_tree.dot
- parse_tree.xml
- ast.dot
- tac.txt
- cfg.dot
- output.asm

Tip: Use Graphviz to render .dot files, for example:
```bash
dot -Tpng output/ast.dot -o output/ast.png
```

## Project Layout
```text
src/main/antlr4/compiler/        MiniLang grammar
src/main/java/compiler/          Compiler implementation
src/main/java/compiler/ast/       AST builder and node types
src/main/java/compiler/ir/        TAC IR generation
src/main/java/compiler/codegen/   x86 code generation
src/main/java/compiler/viz/       DOT/XML exporters
examples/                         Sample MiniLang programs
```

## Tests
```bash
mvn test
```
