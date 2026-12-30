package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for {@code return "template_name";} in a Spring controller. */
public final class ReturnViewNode extends JavaStatementNode {

    private static final String NODE_NAME = "ReturnViewNode";

    private final String viewName;

    public ReturnViewNode(String viewName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.viewName = viewName;
    }

    public String getViewName() {
        return viewName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(viewName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                viewName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
