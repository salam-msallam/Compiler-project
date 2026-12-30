package com.compiler.ast.java;

/** AST node for non-Spring annotations such as {@code @Entity}. */
public final class GeneralAnnotationNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "GeneralAnnotationNode";

    private final String annotationName;
    private final String argumentText;

    public GeneralAnnotationNode(String annotationName, String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.annotationName = annotationName;
        this.argumentText = argumentText;
    }

    public String getAnnotationName() {
        throw new UnsupportedOperationException("TODO: implement getAnnotationName");
    }

    public String getArgumentText() {
        throw new UnsupportedOperationException("TODO: implement getArgumentText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for GeneralAnnotationNode");
    }
}
