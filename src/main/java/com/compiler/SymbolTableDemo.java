package com.compiler;

import com.compiler.antlr.java.JavaSpringParser;
import com.compiler.antlr.java.JavaSpringLexer;
import com.compiler.printer.SymbolTablePrinter;
import com.compiler.symbols.SymbolTableBuilder;
import com.compiler.ast.ProgramNode;
import com.compiler.visitor.*;
import org.antlr.v4.runtime.*;
import java.nio.file.Path;

/** Temporary driver until Main exists: one Java file and one template in one symbol table. */
public final class SymbolTableDemo {

    public static void main(String[] args) throws Exception {
        Path java = Path.of(args.length > 0 ? args[0] : "src/test/resources/java/ProductController.java");
        Path html = Path.of(args.length > 1 ? args[1] : "src/test/resources/member3/valid/products.html");

        JavaSpringLexer lexer = new JavaSpringLexer(CharStreams.fromPath(java));
        JavaSpringParser parser = new JavaSpringParser(new CommonTokenStream(lexer));
        JavaSpringParser.CompilationUnitContext tree = parser.compilationUnit();
        if(parser.getNumberOfSyntaxErrors() > 0) {
            System.exit(1);
        }

        TemplateAnalyzer.AnalysisResult template = TemplateAnalyzer.analyze(html);
        if(!template.success()) {
            template.errors().forEach(e -> System.err.println(e.format()));
            System.exit(1);
        }

        ProgramNode program = new ProgramNode("compiler-project");
        program.addChild(new JavaSpringAstBuilder(java.getFileName().toString()).build(tree));
        program.addChild(template.template().orElseThrow());

        new SymbolTablePrinter().print(new SymbolTableBuilder().build(program));
    }
}