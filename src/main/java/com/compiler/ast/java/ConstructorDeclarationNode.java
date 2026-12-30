package com.compiler.ast.java;

/** AST node for a constructor declaration. */
public final class ConstructorDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "ConstructorDeclarationNode";

    private final String constructorName;

    public ConstructorDeclarationNode(String constructorName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.constructorName = constructorName;
    }

    public String getConstructorName() {
        throw new UnsupportedOperationException("TODO: implement getConstructorName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ConstructorDeclarationNode");
    }
}
