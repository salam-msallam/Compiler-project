package com.compiler.ast.java;

/** AST node for the {@code @Controller} annotation. */
public final class ControllerAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "ControllerAnnotationNode";

    private final String argumentText;

    public ControllerAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for ControllerAnnotationNode");
    }
}
