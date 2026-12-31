package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * One valueSequence. Add one or more LiteralNode, IdentifierNode or
 * CssFunctionNode children in source order, without splitting numbers from units.
 */
public final class CssValueNode extends ASTNode {

    private static final String NODE_NAME = "CssValueNode";

    private final String text;

    public CssValueNode(String text, int lineNumber) {
        super(NODE_NAME, lineNumber);
        if (lineNumber < 1) {
            throw new IllegalArgumentException("lineNumber must be at least one");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("text must not be blank");
        }
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public List<ASTNode> getParts() {
        return getChildren();
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        String display = text.replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
        System.out.printf(
                Locale.ROOT,
                "%s%s(text=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                display,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
