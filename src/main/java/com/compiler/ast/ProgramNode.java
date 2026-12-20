package com.compiler.ast;

import java.util.Locale;

/** Root AST node that groups every parsed source file in one project. */
public final class ProgramNode extends ASTNode {

    private static final String NODE_NAME = "ProgramNode";
    private static final int SYNTHETIC_LINE_NUMBER = 0;

    private final String projectName;

    public ProgramNode(String projectName) {
        super(NODE_NAME, SYNTHETIC_LINE_NUMBER);

        if (projectName == null || projectName.isBlank()) {
            throw new IllegalArgumentException("projectName must not be blank");
        }

        this.projectName = projectName;
    }

    public String getProjectName() {
        return projectName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        String indentation = "  ".repeat(indent);
        System.out.printf(
                Locale.ROOT,
                "%s%s(project=%s, line=%d)%n",
                indentation,
                getNodeName(),
                projectName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
