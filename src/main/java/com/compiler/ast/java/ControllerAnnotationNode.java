package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for the {@code @Controller} annotation. */
public final class ControllerAnnotationNode extends SpringAnnotationNode {

    private static final String NODE_NAME = "ControllerAnnotationNode";

    private final String argumentText;

    public ControllerAnnotationNode(String argumentText, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.argumentText = argumentText;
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
                "%s%s(argumentText=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                argumentText,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
