package com.compiler.ast.java;

import com.compiler.ast.ASTNode;

/** Common base for every Java/Spring AST node. */
public abstract class JavaAstNode extends ASTNode {

    protected JavaAstNode(String nodeName, int lineNumber) {
        super(nodeName, lineNumber);
    }
}
