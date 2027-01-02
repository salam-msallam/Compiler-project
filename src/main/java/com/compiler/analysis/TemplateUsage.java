package com.compiler.analysis;

import com.compiler.symbols.Symbol;

import java.util.List;

/**
 * The names one template uses.
 *
 * @param name          path under templates/ without ".html", e.g. {@code products/list}
 * @param variables     names the template expects from a controller
 * @param loopVariables names declared by {@code th:each}
 * @param formObjects   the {@code th:object} expressions, e.g. <code>${product}</code>
 * @param fields        names read through <code>*{...}</code>
 */
public record TemplateUsage(
        String name,
        List<Symbol> variables,
        List<Symbol> loopVariables,
        List<String> formObjects,
        List<String> fields) {

    public TemplateUsage {
        variables = List.copyOf(variables);
        loopVariables = List.copyOf(loopVariables);
        formObjects = List.copyOf(formObjects);
        fields = List.copyOf(fields);
    }

    public String fileName() {
        return name + ".html";
    }

    public boolean uses(String variableName) {
        return variables.stream().anyMatch(v -> v.name().equals(variableName));
    }
}
