package com.compiler.analysis;

import com.compiler.symbols.Scope;
import com.compiler.symbols.ScopeKind;
import com.compiler.symbols.Symbol;
import com.compiler.symbols.SymbolKind;
import com.compiler.symbols.SymbolTable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Answers questions about the project's own classes from the symbol table. */
final class ProjectTypes {

    private final Map<String, Scope> classes = new HashMap<>();

    ProjectTypes(SymbolTable table) {
        for (Scope scope : table.getGlobalScope().getChildren()) {
            if (scope.getKind() == ScopeKind.CLASS) {
                classes.putIfAbsent(scope.getName(), scope);
            }
        }
    }

    /** False for library types such as String, whose members are not known here. */
    boolean isKnown(String type) {
        return classes.containsKey(simpleName(type));
    }

    /** Type of a field, or of its getter when there is no such field. */
    Optional<String> propertyType(String type, String property) {
        List<Symbol> members = membersOf(type);
        Optional<String> field = members.stream()
                .filter(s -> s.kind() == SymbolKind.FIELD && s.name().equals(property))
                .map(Symbol::type)
                .findFirst();
        if (field.isPresent()) {
            return field;
        }
        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);
        return returnType(type, "get" + suffix).or(() -> returnType(type, "is" + suffix));
    }

    Optional<String> returnType(String type, String method) {
        return membersOf(type).stream()
                .filter(s -> s.kind() == SymbolKind.METHOD && s.name().equals(method))
                .map(Symbol::type)
                .findFirst();
    }

    /** {@code List<Product>} and {@code Product[]} give Product; anything else is unknown. */
    static String elementType(String type) {
        if (type.endsWith("[]")) {
            return type.substring(0, type.length() - 2);
        }
        int open = type.indexOf('<');
        if (open > 0 && type.endsWith(">")) {
            String argument = type.substring(open + 1, type.length() - 1);
            boolean single = argument.indexOf(',') < 0 && argument.indexOf('?') < 0;
            return single ? argument : Symbol.UNKNOWN_TYPE;
        }
        return Symbol.UNKNOWN_TYPE;
    }

    private List<Symbol> membersOf(String type) {
        Scope scope = classes.get(simpleName(type));
        return scope == null ? List.of() : scope.getSymbols();
    }

    private static String simpleName(String type) {
        return type.substring(type.lastIndexOf('.') + 1);
    }
}
