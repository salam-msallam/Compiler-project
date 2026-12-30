package com.compiler.ast.java;

/** AST node for a parenthesized expression. */
public final class ParenthesizedExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "ParenthesizedExpressionNode";

    public ParenthesizedExpressionNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ParenthesizedExpressionNode");
    }
}
