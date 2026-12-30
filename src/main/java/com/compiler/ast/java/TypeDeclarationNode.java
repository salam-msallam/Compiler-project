package com.compiler.ast.java;

import java.util.List;

/** AST node grouping annotations/modifiers with a class or interface declaration. */
public final class TypeDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "TypeDeclarationNode";

    private final List<String> modifiers;

    public TypeDeclarationNode(List<String> modifiers, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.modifiers = modifiers;
    }

    public List<String> getModifiers() {
        throw new UnsupportedOperationException("TODO: implement getModifiers");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for TypeDeclarationNode");
    }
}
