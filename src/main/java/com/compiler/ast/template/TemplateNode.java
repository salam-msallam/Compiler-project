package com.compiler.ast.template;

import com.compiler.ast.ASTNode;
import java.util.Locale;

/** AST root representing an HTML/Thymeleaf template file. */
public final class TemplateNode extends ASTNode {

    private static final String NODE_NAME = "TemplateNode";

    private final String fileName;

    public TemplateNode(String fileName, int lineNumber) {
        super(NODE_NAME, lineNumber);

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "fileName must not be blank");
        }

        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException(
                    "indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(fileName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                fileName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}