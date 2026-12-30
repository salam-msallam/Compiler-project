package com.compiler.ast.java;

/** Base for Java/Spring statements. */
public abstract class JavaStatementNode extends JavaAstNode {

    protected JavaStatementNode(String nodeName, int lineNumber) {
        super(nodeName, lineNumber);
    }
}
