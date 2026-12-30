package com.compiler.ast.java;

/** AST node for the {@code @GetMapping} annotation. */
public final class GetMappingAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "GetMappingAnnotationNode";

    private final String argumentText;

    public GetMappingAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for GetMappingAnnotationNode");
    }
}
