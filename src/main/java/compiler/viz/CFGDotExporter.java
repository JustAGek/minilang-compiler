package compiler.viz;

import compiler.ir.TACInstruction;

import java.util.*;

// Builds and exports the Control Flow Graph (CFG) as Graphviz DOT
// - Splits TAC into basic blocks by identifying leaders:
//   1. First instruction is a leader
//   2. LABEL and FUNC_BEGIN are leaders
//   3. Instruction after GOTO/IF_FALSE/RETURN/FUNC_END is a leader
// - Links blocks with edges: GOTO → target, IF_FALSE → target + fall-through
// - Used for: output/cfg.dot
public class CFGDotExporter {

    // Entry point: build basic blocks, link them, generate DOT
    public String export(List<TACInstruction> tac) {
        List<BasicBlock> blocks = buildBasicBlocks(tac);
        linkBlocks(blocks, tac);
        return generateDot(blocks);
    }

    private List<BasicBlock> buildBasicBlocks(List<TACInstruction> tac) {
        // Identify leaders
        Set<Integer> leaders = new LinkedHashSet<>();
        leaders.add(0);
        for (int i = 0; i < tac.size(); i++) {
            String op = tac.get(i).getOperator();
            if (op.equals("LABEL") || op.equals("FUNC_BEGIN")) {
                leaders.add(i);
            }
            if (op.equals("GOTO") || op.equals("IF_FALSE") || op.equals("IF_TRUE")
                || op.equals("RETURN") || op.equals("FUNC_END")) {
                if (i + 1 < tac.size()) leaders.add(i + 1);
            }
        }

        List<Integer> sortedLeaders = new ArrayList<>(leaders);
        Collections.sort(sortedLeaders);

        List<BasicBlock> blocks = new ArrayList<>();
        for (int idx = 0; idx < sortedLeaders.size(); idx++) {
            int start = sortedLeaders.get(idx);
            int end = (idx + 1 < sortedLeaders.size()) ? sortedLeaders.get(idx + 1) : tac.size();
            if (start >= tac.size()) continue;
            List<TACInstruction> instrs = tac.subList(start, end);
            BasicBlock bb = new BasicBlock("BB" + blocks.size(), instrs);
            bb.startIndex = start;
            bb.endIndex = end;
            blocks.add(bb);
        }
        return blocks;
    }

    private void linkBlocks(List<BasicBlock> blocks, List<TACInstruction> tac) {
        // Build label -> block mapping
        Map<String, BasicBlock> labelToBlock = new HashMap<>();
        for (BasicBlock bb : blocks) {
            for (TACInstruction instr : bb.instructions) {
                if (instr.getOperator().equals("LABEL") || instr.getOperator().equals("FUNC_BEGIN")) {
                    labelToBlock.put(instr.getResult(), bb);
                }
            }
        }

        for (int i = 0; i < blocks.size(); i++) {
            BasicBlock bb = blocks.get(i);
            if (bb.instructions.isEmpty()) continue;
            TACInstruction last = bb.instructions.get(bb.instructions.size() - 1);
            String op = last.getOperator();

            if (op.equals("GOTO")) {
                BasicBlock target = labelToBlock.get(last.getResult());
                if (target != null) bb.successors.add(target);
            } else if (op.equals("IF_FALSE") || op.equals("IF_TRUE")) {
                BasicBlock target = labelToBlock.get(last.getResult());
                if (target != null) bb.successors.add(target);
                // Fall-through
                if (i + 1 < blocks.size()) bb.successors.add(blocks.get(i + 1));
            } else if (op.equals("RETURN") || op.equals("FUNC_END")) {
                // No successors
            } else {
                // Fall-through
                if (i + 1 < blocks.size()) bb.successors.add(blocks.get(i + 1));
            }
        }
    }

    private String generateDot(List<BasicBlock> blocks) {
        StringBuilder sb = new StringBuilder();
        sb.append("digraph CFG {\n");
        sb.append("    node [shape=box, fontname=\"Courier\"];\n");

        for (BasicBlock bb : blocks) {
            StringBuilder label = new StringBuilder(bb.name + "\\l");
            for (TACInstruction instr : bb.instructions) {
                label.append(escapeDot(instr.toString().trim())).append("\\l");
            }
            sb.append("    ").append(bb.name).append(" [label=\"").append(label).append("\"];\n");
        }
        for (BasicBlock bb : blocks) {
            for (BasicBlock succ : bb.successors) {
                sb.append("    ").append(bb.name).append(" -> ").append(succ.name).append(";\n");
            }
        }
        sb.append("}\n");
        return sb.toString();
    }

    private String escapeDot(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static class BasicBlock {
        String name;
        List<TACInstruction> instructions;
        List<BasicBlock> successors = new ArrayList<>();
        int startIndex;
        int endIndex;

        BasicBlock(String name, List<TACInstruction> instructions) {
            this.name = name;
            this.instructions = new ArrayList<>(instructions);
        }
    }
}
