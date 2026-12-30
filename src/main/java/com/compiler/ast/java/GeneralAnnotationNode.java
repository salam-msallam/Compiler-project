package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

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
        return annotationName;
    }

    public String getArgumentText() {
        return argumentText;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(annotationName=%s, argumentText=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                annotationName,
                argumentText,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
