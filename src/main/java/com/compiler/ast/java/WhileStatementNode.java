package com.compiler.ast.java;

/** AST node for a {@code while} statement. */
public final class WhileStatementNode extends JavaStatementNode {

    private static final String NODE_NAME = "WhileStatementNode";

    public WhileStatementNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for WhileStatementNode");
    }
}
