package com.compiler.ast.java;

/** AST node for a method declaration. */
public final class MethodDeclarationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "MethodDeclarationNode";

    private final String methodName;
    private final String returnTypeName;

    public MethodDeclarationNode(String methodName, String returnTypeName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.methodName = methodName;
        this.returnTypeName = returnTypeName;
    }

    public String getMethodName() {
        throw new UnsupportedOperationException("TODO: implement getMethodName");
    }

    public String getReturnTypeName() {
        throw new UnsupportedOperationException("TODO: implement getReturnTypeName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for MethodDeclarationNode");
    }
}
