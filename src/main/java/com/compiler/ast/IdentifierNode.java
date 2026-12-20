package com.compiler.ast;

import java.util.Locale;

/** AST leaf that represents a source-level identifier. */
public final class IdentifierNode extends ASTNode {

    private static final String NODE_NAME = "IdentifierNode";

    private final String name;

    public IdentifierNode(String name, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(name=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                name,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
