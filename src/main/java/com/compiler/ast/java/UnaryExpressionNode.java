package com.compiler.ast.java;

/** AST node for a prefix or postfix unary expression. */
public final class UnaryExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "UnaryExpressionNode";

    private final String operator;

    public UnaryExpressionNode(String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.operator = operator;
    }

    public String getOperator() {
        throw new UnsupportedOperationException("TODO: implement getOperator");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for UnaryExpressionNode");
    }
}
