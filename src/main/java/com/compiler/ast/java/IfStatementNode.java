package com.compiler.ast.java;

/** AST node for an {@code if} / {@code else} statement. */
public final class IfStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "IfStatementNode";

    public IfStatementNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for IfStatementNode");
    }
}
