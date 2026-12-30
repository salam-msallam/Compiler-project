package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for an {@code if} / {@code else} statement. */
public final class IfStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "IfStatementNode";

    public IfStatementNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
