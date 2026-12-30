package com.compiler.ast.java;

/** AST node for one key/value element inside an annotation, e.g. {@code value = "/products"}. */
public final class AnnotationElementNode extends JavaDeclarationNode {

    private static final String NODE_NAME = "AnnotationElementNode";

    private final String elementName;
    private final String elementValueText;

    public AnnotationElementNode(String elementName, String elementValueText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.elementName = elementName;
        this.elementValueText = elementValueText;
    }

    public String getElementName() {
        throw new UnsupportedOperationException("TODO: implement getElementName");
    }

    public String getElementValueText() {
        throw new UnsupportedOperationException("TODO: implement getElementValueText");
    }

    @Override
    public void print(int indent) {
        throw new UnsupportedOperationException("TODO: implement print for AnnotationElementNode");
    }
}
