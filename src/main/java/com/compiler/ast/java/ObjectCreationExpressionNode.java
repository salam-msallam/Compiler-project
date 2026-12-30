package com.compiler.ast.java;

/** AST node for an {@code new Type(...)} expression. */
public final class ObjectCreationExpressionNode extends JavaExpressionNode {

    private static final String NODE_NAME = "ObjectCreationExpressionNode";

    private final String typeName;

    public ObjectCreationExpressionNode(String typeName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.typeName = typeName;
    }

    public String getTypeName() {
        throw new UnsupportedOperationException("TODO: implement getTypeName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ObjectCreationExpressionNode");
    }
}
