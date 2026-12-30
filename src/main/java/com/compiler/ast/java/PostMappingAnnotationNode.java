package com.compiler.ast.java;

/** AST node for the {@code @PostMapping} annotation. */
public final class PostMappingAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "PostMappingAnnotationNode";

    private final String argumentText;

    public PostMappingAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for PostMappingAnnotationNode");
    }
}
