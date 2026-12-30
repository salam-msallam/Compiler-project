package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

import java.util.Locale;

/** AST node for one {@code catch (Type name)} clause. */
public final class CatchClauseNode extends JavaStatementNode {

    private static final String NODE_NAME = "CatchClauseNode";

    private final String exceptionType;
    private final String exceptionName;

    public CatchClauseNode(String exceptionType, String exceptionName, int lineNumber) {
        super(NODE_NAME, lineNumber);
        this.exceptionType = exceptionType;
        this.exceptionName = exceptionName;
    }

    public String getExceptionType() {
        return exceptionType;
    }

    public String getExceptionName() {
        return exceptionName;
    }

    @Override
    public void print(int indent) {
        if (indent < 0) {
            throw new IllegalArgumentException("indent must be zero or greater");
        }

        System.out.printf(
                Locale.ROOT,
                "%s%s(exceptionType=%s, exceptionName=%s, line=%d)%n",
                "  ".repeat(indent),
                getNodeName(),
                exceptionType,
                exceptionName,
                getLineNumber());

        for (ASTNode child : getChildren()) {
            child.print(indent + 1);
        }
    }
}
