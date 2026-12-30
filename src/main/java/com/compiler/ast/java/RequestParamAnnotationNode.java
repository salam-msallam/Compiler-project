package com.compiler.ast.java;

/** AST node for the {@code @RequestParam} annotation. */
public final class RequestParamAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "RequestParamAnnotationNode";

    private final String argumentText;

    public RequestParamAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for RequestParamAnnotationNode");
    }
}
