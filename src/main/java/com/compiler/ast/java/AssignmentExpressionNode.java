package com.compiler.ast.java;

/** AST node for an assignment expression. */
public final class AssignmentExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "AssignmentExpressionNode";

    private final String operator;

    public AssignmentExpressionNode(String operator, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.operator = operator;
    }

    public String getOperator() {
        throw new UnsupportedOperationException("TODO: implement getOperator");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for AssignmentExpressionNode");
    }
}
