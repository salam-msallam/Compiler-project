package com.compiler.ast.java;

/** AST node for a {@code try} statement with its {@code catch} clauses. */
public final class TryCatchStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "TryCatchStatementNode";

    public TryCatchStatementNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for TryCatchStatementNode");
    }
}
