package com.compiler.ast.java;

/** AST node for a class declaration. */
public final class ClassDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "ClassDeclarationNode";

    private final String className;

    public ClassDeclarationNode(String className, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.className = className;
    }

    public String getClassName() {
        throw new UnsupportedOperationException("TODO: implement getClassName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ClassDeclarationNode");
    }
}
