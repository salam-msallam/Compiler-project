package com.compiler.ast.java;

/** AST node for a local variable declaration statement. */
public final class LocalVariableStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "LocalVariableStatementNode";

    private final String typeName;

    public LocalVariableStatementNode(String typeName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.typeName = typeName;
    }

    public String getTypeName() {
        throw new UnsupportedOperationException("TODO: implement getTypeName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for LocalVariableStatementNode");
    }
}
