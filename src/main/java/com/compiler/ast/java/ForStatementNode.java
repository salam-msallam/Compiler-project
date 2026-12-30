package com.compiler.ast.java;

/** AST node for a {@code for} or enhanced {@code for} statement. */
public final class ForStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "ForStatementNode";

    public ForStatementNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ForStatementNode");
    }
}
