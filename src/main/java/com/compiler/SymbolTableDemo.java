package com.compiler;

import com.compiler.antlr.java.JavaSpringLexer;
import com.compiler.antlr.java.JavaSpringParser;
import com.compiler.ast.ProgramNode;
import com.compiler.printer.SymbolTablePrinter;
import com.compiler.symbols.SymbolTableBuilder;
import com.compiler.visitor.JavaSpringAstBuilder;
import org.antlr.v4.runtime.*;
import java.nio.file.Path;

/** Temporary driver until Main exists: prints the symbol table of one Java file. */
public final class SymbolTableDemo {
    public static void main(String[] args) throws Exception {
        Path file = Path.of(args.length > 0 ? args[0] : "src/test/resources/java/ProductController.java");
        JavaSpringLexer lexer = new JavaSpringLexer(CharStreams.fromPath(file));
        JavaSpringParser parser = new JavaSpringParser(new CommonTokenStream(lexer));
        JavaSpringParser.CompilationUnitContext tree = parser.compilationUnit();
        if(parser.getNumberOfSyntaxErrors() > 0) {
            System.exit(1);
        }

        ProgramNode program = new ProgramNode("compiler-project");
        program.addChild(new JavaSpringAstBuilder(file.getFileName().toString()).build(tree));

        new SymbolTablePrinter().print(new SymbolTableBuilder().build(program));
    }
}