package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import com.compiler.ast.IdentifierNode;
import java.util.List;
import java.util.Locale;

/**
 * Add the function name (IdentifierNode) followed by zero or more
 * CssValueNode argument groups in source order. Groups may contain nested calls.
 */
public final class CssFunctionNode extends ASTNode {

    private static final String NODE_NAME = "CssFunctionNode";

    private final String text;

    public CssFunctionNode(String text, int lineNumber) {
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

    /** Requires a completed node with the name as its first child. */
    public IdentifierNode getFunctionName() {
        return (IdentifierNode) getChildren().getFirst();
    }

    /** Returns the groups after the name once construction is complete. */
    public List<CssValueNode> getArguments() {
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
