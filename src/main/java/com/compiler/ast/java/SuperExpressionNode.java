package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a {@code super} expression. */
public final class SuperExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "SuperExpressionNode";

    public SuperExpressionNode(int lineNumber) {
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
