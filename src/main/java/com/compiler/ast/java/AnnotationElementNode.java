package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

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
        return elementName;
    }

    public String getElementValueText() {
        return elementValueText;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(elementName=%s, elementValueText=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                elementName,
                elementValueText,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
