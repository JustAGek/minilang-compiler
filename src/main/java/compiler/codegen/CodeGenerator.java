package compiler.codegen;

import compiler.ast.nodes.*;
import compiler.ir.TACInstruction;

import java.util.*;

// Translates TAC instructions into x86 32-bit NASM assembly (Stage 6 of the compiler)
// - Produces three sections: .data (strings, format strings), .bss (global vars), .text (code)
// - Uses resolveOperand() to map variables to memory addresses:
//   * Globals → dword [varName] (in .bss)
//   * Locals/temps → dword [ebp-N] (stack offset)
//   * Literals → used directly as immediates
// - Each function gets: push ebp / mov ebp,esp / sub esp,128 (prologue) and pop ebp / ret (epilogue)
public class CodeGenerator {
    private final StringBuilder dataSection = new StringBuilder();
    private final StringBuilder bssSection = new StringBuilder();
    private final StringBuilder textSection = new StringBuilder();
    private final Set<String> globalVars = new LinkedHashSet<>();
    private final Map<String, String> stringLiterals = new LinkedHashMap<>();
    private int stringCount = 0;
    private final RegisterAllocator regAlloc = new RegisterAllocator();

    // Main entry: collect globals, collect strings, build .data/.bss/.text, assemble
    public String generate(List<TACInstruction> tac, ProgramNode program) {
        collectGlobalVars(program);
        collectStringLiterals(tac);
        buildDataSection();
        buildBssSection();
        buildTextSection(tac);
        return assemble();
    }

    private void collectGlobalVars(ProgramNode program) {
        for (ASTNode node : program.getDeclarations()) {
            if (node instanceof VarDeclNode v) {
                globalVars.add(v.getName());
            }
        }
    }

    private void collectStringLiterals(List<TACInstruction> tac) {
        for (TACInstruction instr : tac) {
            checkAndAddString(instr.getArg1());
            checkAndAddString(instr.getArg2());
        }
    }

    private void checkAndAddString(String val) {
        if (val != null && val.startsWith("\"") && val.endsWith("\"")) {
            if (!stringLiterals.containsKey(val)) {
                stringLiterals.put(val, "str" + stringCount++);
            }
        }
    }

    private void buildDataSection() {
        dataSection.append("section .data\n");
        dataSection.append("    fmt_int db \"%d\", 10, 0\n");
        dataSection.append("    fmt_float db \"%f\", 10, 0\n");
        dataSection.append("    fmt_str db \"%s\", 10, 0\n");
        for (Map.Entry<String, String> entry : stringLiterals.entrySet()) {
            String content = entry.getKey().substring(1, entry.getKey().length() - 1);
            dataSection.append("    ").append(entry.getValue())
                .append(" db \"").append(content).append("\", 0\n");
        }
    }

    private void buildBssSection() {
        bssSection.append("section .bss\n");
        for (String var : globalVars) {
            bssSection.append("    ").append(var).append(" resd 1\n");
        }
    }

    private void buildTextSection(List<TACInstruction> tac) {
        textSection.append("section .text\n");
        textSection.append("    global main\n");
        textSection.append("    extern printf\n\n");

        for (TACInstruction instr : tac) {
            generateInstruction(instr);
        }
    }

    // Translates one TAC instruction to x86 assembly
    // - Arithmetic: mov eax, left; op eax, right; mov dst, eax
    // - Comparison: cmp + setl/setg/sete/... + movzx
    // - Control: jmp, je (IF_FALSE), labels
    // - Functions: push ebp/mov ebp,esp (begin), pop ebp/ret (end)
    // - Calls: push args, call func, clean stack, mov result from eax
    private void generateInstruction(TACInstruction instr) {
        switch (instr.getOperator()) {
            case "FUNC_BEGIN" -> {
                regAlloc.reset();
                localOffsets.clear();
                nextLocalOffset = 4;
                textSection.append(instr.getResult()).append(":\n");
                textSection.append("    push ebp\n");
                textSection.append("    mov ebp, esp\n");
                textSection.append("    sub esp, 128\n");
            }
            case "FUNC_END" -> {
                textSection.append("    mov esp, ebp\n");
                textSection.append("    pop ebp\n");
                textSection.append("    ret\n\n");
            }
            case "=" -> {
                String src = resolveOperand(instr.getArg1());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(src).append("\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "+", "-", "*" -> {
                String left = resolveOperand(instr.getArg1());
                String right = resolveOperand(instr.getArg2());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(left).append("\n");
                String asmOp = switch (instr.getOperator()) {
                    case "+" -> "add";
                    case "-" -> "sub";
                    case "*" -> "imul";
                    default -> "";
                };
                textSection.append("    ").append(asmOp).append(" eax, ").append(right).append("\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "/" -> {
                String left = resolveOperand(instr.getArg1());
                String right = resolveOperand(instr.getArg2());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(left).append("\n");
                textSection.append("    cdq\n");
                textSection.append("    mov ebx, ").append(right).append("\n");
                textSection.append("    idiv ebx\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "%" -> {
                String left = resolveOperand(instr.getArg1());
                String right = resolveOperand(instr.getArg2());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(left).append("\n");
                textSection.append("    cdq\n");
                textSection.append("    mov ebx, ").append(right).append("\n");
                textSection.append("    idiv ebx\n");
                textSection.append("    mov ").append(dst).append(", edx\n");
            }
            case "<", ">", "<=", ">=", "==", "!=" -> {
                String left = resolveOperand(instr.getArg1());
                String right = resolveOperand(instr.getArg2());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(left).append("\n");
                textSection.append("    cmp eax, ").append(right).append("\n");
                String setInstr = switch (instr.getOperator()) {
                    case "<" -> "setl";
                    case ">" -> "setg";
                    case "<=" -> "setle";
                    case ">=" -> "setge";
                    case "==" -> "sete";
                    case "!=" -> "setne";
                    default -> "sete";
                };
                textSection.append("    ").append(setInstr).append(" al\n");
                textSection.append("    movzx eax, al\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "UMINUS" -> {
                String src = resolveOperand(instr.getArg1());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(src).append("\n");
                textSection.append("    neg eax\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "NOT" -> {
                String src = resolveOperand(instr.getArg1());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(src).append("\n");
                textSection.append("    xor eax, 1\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "&&" -> {
                String left = resolveOperand(instr.getArg1());
                String right = resolveOperand(instr.getArg2());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(left).append("\n");
                textSection.append("    and eax, ").append(right).append("\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "||" -> {
                String left = resolveOperand(instr.getArg1());
                String right = resolveOperand(instr.getArg2());
                String dst = resolveOperand(instr.getResult());
                textSection.append("    mov eax, ").append(left).append("\n");
                textSection.append("    or eax, ").append(right).append("\n");
                textSection.append("    mov ").append(dst).append(", eax\n");
            }
            case "LABEL" -> textSection.append(instr.getResult()).append(":\n");
            case "GOTO" -> textSection.append("    jmp ").append(instr.getResult()).append("\n");
            case "IF_FALSE" -> {
                String cond = resolveOperand(instr.getArg1());
                textSection.append("    cmp dword ").append(cond).append(", 0\n");
                textSection.append("    je ").append(instr.getResult()).append("\n");
            }
            case "IF_TRUE" -> {
                String cond = resolveOperand(instr.getArg1());
                textSection.append("    cmp dword ").append(cond).append(", 0\n");
                textSection.append("    jne ").append(instr.getResult()).append("\n");
            }
            case "PARAM" -> {
                String val = resolveOperand(instr.getArg1());
                textSection.append("    push dword ").append(val).append("\n");
            }
            case "CALL" -> {
                String func = instr.getArg1();
                int argCount = Integer.parseInt(instr.getArg2());
                if (func.equals("print")) {
                    textSection.append("    push dword fmt_int\n");
                    textSection.append("    call printf\n");
                    textSection.append("    add esp, ").append((argCount + 1) * 4).append("\n");
                } else {
                    textSection.append("    call ").append(func).append("\n");
                    textSection.append("    add esp, ").append(argCount * 4).append("\n");
                    if (instr.getResult() != null) {
                        String dst = resolveOperand(instr.getResult());
                        textSection.append("    mov ").append(dst).append(", eax\n");
                    }
                }
            }
            case "RETURN" -> {
                if (instr.getArg1() != null) {
                    String val = resolveOperand(instr.getArg1());
                    textSection.append("    mov eax, ").append(val).append("\n");
                }
                textSection.append("    mov esp, ebp\n");
                textSection.append("    pop ebp\n");
                textSection.append("    ret\n");
            }
        }
    }

    // Resolves a TAC operand to an x86 operand
    // - Integer literal → used directly (e.g., "42")
    // - String literal → label from .data section (e.g., "str0")
    // - Global var → dword [varName]
    // - Local var/temp → dword [ebp-N] (stack offset)
    private String resolveOperand(String operand) {
        if (operand == null) return "0";
        try {
            Integer.parseInt(operand);
            return operand;
        } catch (NumberFormatException ignored) {}
        try {
            Double.parseDouble(operand);
            return operand;
        } catch (NumberFormatException ignored) {}
        if (operand.startsWith("\"") && operand.endsWith("\"")) {
            return stringLiterals.getOrDefault(operand, operand);
        }
        if (operand.equals("true")) return "1";
        if (operand.equals("false")) return "0";
        if (globalVars.contains(operand)) {
            return "dword [" + operand + "]";
        }
        return "dword [ebp-" + getLocalOffset(operand) + "]";
    }

    private final Map<String, Integer> localOffsets = new HashMap<>();
    private int nextLocalOffset = 4;

    private int getLocalOffset(String name) {
        return localOffsets.computeIfAbsent(name, k -> {
            int offset = nextLocalOffset;
            nextLocalOffset += 4;
            return offset;
        });
    }

    private String assemble() {
        return dataSection.toString() + "\n" +
               bssSection.toString() + "\n" +
               textSection.toString();
    }
}
