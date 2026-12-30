package com.compiler.ast.java;

/** AST node for a standalone expression statement ending with a semicolon. */
public final class ExpressionStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "ExpressionStatementNode";

    private final String expressionText;

    public ExpressionStatementNode(String expressionText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.expressionText = expressionText;
    }

    public String getExpressionText() {
        throw new UnsupportedOperationException("TODO: implement getExpressionText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ExpressionStatementNode");
    }
}
