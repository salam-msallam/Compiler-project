package com.compiler.ast.java;

/** Base for Java/Spring expressions. */
public abstract class JavaExpressionNode extends JavaAstNode {

    protected JavaExpressionNode(String nodeName, int lineNumber) {
        super(nodeName, lineNumber);
    }
}
