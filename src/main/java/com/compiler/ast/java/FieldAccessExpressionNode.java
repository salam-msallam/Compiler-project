package com.compiler.ast.java;

/** AST node for a field/member access expression such as {@code product.name}. */
public final class FieldAccessExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "FieldAccessExpressionNode";

    private final String memberName;

    public FieldAccessExpressionNode(String memberName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.memberName = memberName;
    }

    public String getMemberName() {
        throw new UnsupportedOperationException("TODO: implement getMemberName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for FieldAccessExpressionNode");
    }
}
