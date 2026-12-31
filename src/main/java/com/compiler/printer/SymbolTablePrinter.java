package com.compiler.printer;

import com.compiler.symbols.*;

/** Prints the symbol table as one row per symbol, followed by any errors. */
public final class SymbolTablePrinter {
    private static final String ROW = "%-58s %-20s %-16s %-16s %s%n";

    public void print(SymbolTable table) {
        System.out.printf(ROW, "SCOPE", "NAME", "KIND", "TYPE", "LINE");
        System.out.println("-".repeat(118));
        for(Scope scope : table.allScopes()) {
            for(Symbol symbol : scope.getSymbols()) {
                System.out.printf(ROW, scope.getFullName(), symbol.name(), symbol.kind(), symbol.type(), symbol.line());
            }
        }
        if(!table.getErrors().isEmpty()) {
            System.out.println("\nErrors:");
            table.getErrors().forEach(e -> System.out.println("  " + e));
        }
    }
}