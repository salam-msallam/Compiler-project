package com.compiler.ast.java;

/** AST node for a {@code this} expression. */
public final class ThisExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "ThisExpressionNode";

    public ThisExpressionNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ThisExpressionNode");
    }
}
