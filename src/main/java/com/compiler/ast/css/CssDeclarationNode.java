package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.List;
import java.util.Locale;

/**
 * Add a property IdentifierNode, then one or more CssValueNode children
 * in comma order. Supply the original value text excluding the !important suffix.
 */
public final class CssDeclarationNode extends ASTNode {

    private static final String NODE_NAME = "CssDeclarationNode";

    private final String valueText;
    private final boolean important;

    public CssDeclarationNode(String valueText, boolean important, int lineNumber) {
        super(NODE_NAME, lineNumber);
        if (lineNumber < 1) {
            throw new IllegalArgumentException("lineNumber must be at least one");
        }
        if (valueText == null || valueText.isBlank()) {
            throw new IllegalArgumentException("valueText must not be blank");
        }
        this.valueText = valueText;
        this.important = important;
    }

    public String getValueText() {
        return valueText;
    }

    public boolean isImportant() {
        return important;
    }

    /** Requires a completed node with the name as its first child. */
    public IdentifierNode getProperty() {
        return (IdentifierNode) getChildren().getFirst();
    }

    /** Returns the groups after the name once construction is complete. */
    public List<CssValueNode> getValues() {
        return getChildren().stream()
                .skip(1)
                .map(CssValueNode.class::cast)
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
                "%s%s(important=%b, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                important,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
