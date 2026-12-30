package com.compiler.ast.java;

/** AST node for a left/right binary expression. */
public final class BinaryExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "BinaryExpressionNode";

    private final String operator;

    public BinaryExpressionNode(String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.operator = operator;
    }

    public String getOperator() {
        throw new UnsupportedOperationException("TODO: implement getOperator");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for BinaryExpressionNode");
    }
}
