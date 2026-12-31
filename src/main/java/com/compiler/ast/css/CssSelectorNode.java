package com.compiler.ast.css;

import com.compiler.ast.ASTNode;
import java.util.List;
import java.util.Locale;

/**
 * One complex selector with its original text. Add one or more
 * CssSelectorPartNode children, including combinators, in source order.
 */
public final class CssSelectorNode extends ASTNode {

    private static final String NODE_NAME = "CssSelectorNode";

    private final String text;

    public CssSelectorNode(String text, int lineNumber) {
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

    public List<CssSelectorPartNode> getParts() {
        return getChildren().stream()
                .map(CssSelectorPartNode.class::cast)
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
