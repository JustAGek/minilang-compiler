package compiler.viz;

import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;

// Exports ANTLR parse tree as XML
// - Rule nodes become XML tags: <varDecl>...</varDecl>
// - Terminal tokens become: <token>int</token>
// - Used for: output/parse_tree.xml
public class ParseTreeXMLExporter {

    // Recursively builds XML from the parse tree
    public String export(ParseTree tree, Parser parser) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        buildXML(tree, parser, sb, 0);
        return sb.toString();
    }

    private void buildXML(ParseTree tree, Parser parser, StringBuilder sb, int indent) {
        String nodeName = Trees.getNodeText(tree, parser);
        String indentStr = "  ".repeat(indent);

        if (tree.getChildCount() == 0) {
            // Terminal node
            sb.append(indentStr).append("<token>").append(escapeXML(nodeName)).append("</token>\n");
        } else {
            // Rule node
            String tagName = escapeTag(nodeName);
            sb.append(indentStr).append("<").append(tagName).append(">\n");
            for (int i = 0; i < tree.getChildCount(); i++) {
                buildXML(tree.getChild(i), parser, sb, indent + 1);
            }
            sb.append(indentStr).append("</").append(tagName).append(">\n");
        }
    }

    private String escapeXML(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    private String escapeTag(String name) {
        return name.replaceAll("[^a-zA-Z0-9_]", "_");
    }
}
