package compiler.viz;

import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

// Exports ANTLR parse tree as Graphviz DOT format
// - Each node gets a unique ID (node0, node1, ...)
// - Edges connect parent → child
// - Used for: output/parse_tree.dot (render with Graphviz or online viewer)
public class ParseTreeDotExporter {
    private int nodeCount = 0;

    public String export(ParseTree tree, Parser parser) {
        nodeCount = 0;
        StringBuilder sb = new StringBuilder();
        sb.append("digraph ParseTree {\n");
        sb.append("    node [shape=box, fontname=\"Courier\"];\n");
        buildDot(tree, parser, sb);
        sb.append("}\n");
        return sb.toString();
    }

    private int buildDot(ParseTree tree, Parser parser, StringBuilder sb) {
        int id = nodeCount++;
        String label = escapeDot(Trees.getNodeText(tree, parser));
        sb.append("    node").append(id).append(" [label=\"").append(label).append("\"];\n");

        for (int i = 0; i < tree.getChildCount(); i++) {
            int childId = buildDot(tree.getChild(i), parser, sb);
            sb.append("    node").append(id).append(" -> node").append(childId).append(";\n");
        }
        return id;
    }

    private String escapeDot(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
