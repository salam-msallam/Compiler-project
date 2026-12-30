package com.compiler.ast.java;

/** AST node for a {@code throw ...;} statement. */
public final class ThrowStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "ThrowStatementNode";

    private final String expressionText;

    public ThrowStatementNode(String expressionText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.expressionText = expressionText;
    }

    public String getExpressionText() {
        throw new UnsupportedOperationException("TODO: implement getExpressionText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ThrowStatementNode");
    }
}
