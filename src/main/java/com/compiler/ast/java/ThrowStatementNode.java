package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a {@code throw ...;} statement. */
public final class ThrowStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "ThrowStatementNode";

    private final String expressionText;

    public ThrowStatementNode(String expressionText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.expressionText = expressionText;
    }

    public String getExpressionText() {
        return expressionText;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(expressionText=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                expressionText,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
