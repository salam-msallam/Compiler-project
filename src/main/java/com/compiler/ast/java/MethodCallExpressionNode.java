package com.compiler.ast.java;

/** AST node for a method call expression. */
public final class MethodCallExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "MethodCallExpressionNode";

    private final String calleeText;
    private final String argumentText;

    public MethodCallExpressionNode(String calleeText, String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.calleeText = calleeText;
        this.argumentText = argumentText;
    }

    public String getCalleeText() {
        throw new UnsupportedOperationException("TODO: implement getCalleeText");
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for MethodCallExpressionNode");
    }
}
