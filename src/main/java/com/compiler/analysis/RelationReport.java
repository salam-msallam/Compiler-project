package com.compiler.analysis;

import java.util.List;
import java.util.Optional;

/** Everything {@link RelationAnalyzer} found in one project. */
public record RelationReport(
        List<ControllerRoute> routes,
        List<TemplateUsage> templates,
        List<RelationProblem> problems) {

    public RelationReport {
        routes = List.copyOf(routes);
        templates = List.copyOf(templates);
        problems = List.copyOf(problems);
    }

    public Optional<TemplateUsage> findTemplate(String name) {
        return templates.stream().filter(t -> t.name().equals(name)).findFirst();
    }

    /** The handler methods that return this template. */
    public List<ControllerRoute> routesTo(String templateName) {
        return routes.stream().filter(r -> r.returnsTemplate(templateName)).toList();
    }

    /** Warnings do not count as errors. */
    public boolean hasErrors() {
        return problems.stream()
                .anyMatch(p -> p.kind().severity() == RelationProblem.Severity.ERROR);
    }
}
