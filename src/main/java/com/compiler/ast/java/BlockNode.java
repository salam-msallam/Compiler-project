package com.compiler.ast.java;

/** AST node for a braced block of statements. */
public final class BlockNode extends JavaStatementNode {

    private static final String NODE_NAME = "BlockNode";

    public BlockNode(int lineNumber) {
        super(NODE_NAME, lineNumber);
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for BlockNode");
    }
}
