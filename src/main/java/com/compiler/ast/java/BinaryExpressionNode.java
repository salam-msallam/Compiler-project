package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for a left/right binary expression. */
public final class BinaryExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "BinaryExpressionNode";

    private final String operator;

    public BinaryExpressionNode(String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.operator = operator;
    }

    public String getOperator() {
        return operator;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(operator=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                operator,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
