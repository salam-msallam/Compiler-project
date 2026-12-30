package com.compiler.ast.java;

/** AST node for a general {@code return ...;} statement. */
public final class ReturnStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "ReturnStatementNode";

    private final String expressionText;

    public ReturnStatementNode(String expressionText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.expressionText = expressionText;
    }

    public String getExpressionText() {
        throw new UnsupportedOperationException("TODO: implement getExpressionText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ReturnStatementNode");
    }
}
