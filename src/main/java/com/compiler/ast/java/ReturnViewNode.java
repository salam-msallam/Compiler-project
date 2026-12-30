package com.compiler.ast.java;

/** AST node for {@code return "template_name";} in a Spring controller. */
public final class ReturnViewNode extends JavaStatementNode {

    private static final String NODE_NAME = "ReturnViewNode";

    private final String viewName;

    public ReturnViewNode(String viewName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.viewName = viewName;
    }

    public String getViewName() {
        throw new UnsupportedOperationException("TODO: implement getViewName");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ReturnViewNode");
    }
}
