package com.compiler.ast.java;

/** AST node for a {@code super} expression. */
public final class SuperExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "SuperExpressionNode";

    public SuperExpressionNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for SuperExpressionNode");
    }
}
