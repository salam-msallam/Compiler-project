package com.compiler.ast.java;

/** Base for Spring Boot annotation nodes. */
public abstract class SpringAnnotationNode extends JavaDeclarationNode {

    protected SpringAnnotationNode(String nodeName, int lineNumber) {
        super(nodeName, lineNumber);
    }
}
