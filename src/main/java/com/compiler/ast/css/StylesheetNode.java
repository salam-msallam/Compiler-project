package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * External or embedded stylesheet. Add zero or more CssRuleNode children in source order.
 */
public final class StylesheetNode extends ASTNode {

    private static final String NODE_NAME = "StylesheetNode";

    private final String fileName;

    public StylesheetNode(String fileName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        if (lineNumber < 1) {
            throw new IllegalArgumentException("lineNumber must be at least one");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be blank");
        }
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName;
    }

    public List<CssRuleNode> getRules() {
        return getChildren().stream()
                .map(CssRuleNode.class::cast)
                .toList();
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(fileName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                fileName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
