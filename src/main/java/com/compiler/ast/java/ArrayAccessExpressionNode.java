package com.compiler.ast.java;

/** AST node for an array/index access expression. */
public final class ArrayAccessExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "ArrayAccessExpressionNode";

    public ArrayAccessExpressionNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ArrayAccessExpressionNode");
    }
}
