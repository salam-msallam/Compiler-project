package com.compiler.ast;

import java.util.Locale;
import java.util.Objects;

/** AST leaf that stores a literal exactly as it appeared in the source. */
public final class LiteralNode extends ASTNode {

    private static final String NODE_NAME = "LiteralNode";

    private final String value;

    public LiteralNode(String value, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.value = Objects.requireNonNull(value, "value must not be null");
    }

    public String getValue() {
        return value;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(value=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                value,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
