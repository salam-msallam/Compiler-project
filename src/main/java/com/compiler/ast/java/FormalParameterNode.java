package com.compiler.ast.java;

/** AST node for one formal parameter in a method or constructor. */
public final class FormalParameterNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "FormalParameterNode";

    private final String typeName;
    private final String parameterName;

    public FormalParameterNode(String typeName, String parameterName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.typeName = typeName;
        this.parameterName = parameterName;
    }

    public String getTypeName() {
        throw new UnsupportedOperationException("TODO: implement getTypeName");
    }

    public String getParameterName() {
        throw new UnsupportedOperationException("TODO: implement getParameterName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for FormalParameterNode");
    }
}
