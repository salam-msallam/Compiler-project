package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a standalone expression statement ending with a semicolon. */
public final class ExpressionStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "ExpressionStatementNode";

    private final String expressionText;

    public ExpressionStatementNode(String expressionText, int lineNumber) {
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
