package com.compiler.ast.java;

/** AST node for one variable declarator in a field or local variable declaration. */
public final class VariableDeclaratorNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "VariableDeclaratorNode";

    private final String variableName;

    public VariableDeclaratorNode(String variableName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.variableName = variableName;
    }

    public String getVariableName() {
        throw new UnsupportedOperationException("TODO: implement getVariableName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for VariableDeclaratorNode");
    }
}
