package com.compiler.ast.java;

/** AST node for the {@code @ModelAttribute} annotation. */
public final class ModelAttributeAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "ModelAttributeAnnotationNode";

    private final String argumentText;

    public ModelAttributeAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ModelAttributeAnnotationNode");
    }
}
