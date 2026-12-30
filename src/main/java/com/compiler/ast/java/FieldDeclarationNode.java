package com.compiler.ast.java;

/** AST node for a field declaration. */
public final class FieldDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "FieldDeclarationNode";

    private final String typeName;

    public FieldDeclarationNode(String typeName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.typeName = typeName;
    }

    public String getTypeName() {
        throw new UnsupportedOperationException("TODO: implement getTypeName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for FieldDeclarationNode");
    }
}
