package com.compiler.ast.java;

/** AST node for one {@code catch (Type name)} clause. */
public final class CatchClauseNode extends JavaStatementNode {

    private static final String NODE_NAME = "CatchClauseNode";

    private final String exceptionType;
    private final String exceptionName;

    public CatchClauseNode(String exceptionType, String exceptionName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.exceptionType = exceptionType;
        this.exceptionName = exceptionName;
    }

    public String getExceptionType() {
        throw new UnsupportedOperationException("TODO: implement getExceptionType");
    }

    public String getExceptionName() {
        throw new UnsupportedOperationException("TODO: implement getExceptionName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for CatchClauseNode");
    }
}
