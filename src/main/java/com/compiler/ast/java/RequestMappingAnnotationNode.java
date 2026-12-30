package com.compiler.ast.java;

/** AST node for the {@code @RequestMapping} annotation. */
public final class RequestMappingAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "RequestMappingAnnotationNode";

    private final String argumentText;

    public RequestMappingAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for RequestMappingAnnotationNode");
    }
}
