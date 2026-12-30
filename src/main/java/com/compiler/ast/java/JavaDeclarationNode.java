package com.compiler.ast.java;

/** Base for Java/Spring declarations and file-level constructs. */
public abstract class JavaDeclarationNode extends JavaAstNode {

    protected JavaDeclarationNode(String nodeName, int lineNumber) {
        super(nodeName, lineNumber);
    }
}
