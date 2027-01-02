package com.compiler.printer;

import com.compiler.analysis.ControllerRoute;
import com.compiler.analysis.RelationProblem;
import com.compiler.analysis.RelationReport;
import com.compiler.analysis.TemplateUsage;
import com.compiler.analysis.ViewReference;
import com.compiler.symbols.Symbol;

import java.util.List;
import java.util.stream.Collectors;

/** Prints which controller method feeds which template, then the problems found. */
public final class RelationReportPrinter {

    private static final String DETAIL = "    %-10s %s%n";

    public void print(RelationReport report) {
        System.out.println("CONTROLLERS -> TEMPLATES");
        System.out.println("-".repeat(80));
        if (report.routes().isEmpty()) {
            System.out.println("  (no controller methods)");
        }
        report.routes().forEach(route -> printRoute(route, report));

        System.out.println();
        System.out.println("TEMPLATES");
        System.out.println("-".repeat(80));
        if (report.templates().isEmpty()) {
            System.out.println("  (no templates)");
        }
        report.templates().forEach(template -> printTemplate(template, report));

        System.out.println();
        System.out.println("PROBLEMS: " + report.problems().size());
        System.out.println("-".repeat(80));
        if (report.problems().isEmpty()) {
            System.out.println("  All checked relations are valid");
        }
        for (RelationProblem problem : report.problems()) {
            System.out.println("  " + problem.format());
        }
    }

    private static void printRoute(ControllerRoute route, RelationReport report) {
        System.out.printf("  %s (%s:%d)%n", route.displayName(), route.file(), route.line());
        System.out.printf(DETAIL, "route", route.httpMethod() + " " + route.path());
        for (Symbol attribute : route.attributes()) {
            System.out.printf(DETAIL, "passes", attribute.name() + " : " + attribute.type()
                    + " (line " + attribute.line() + ")");
        }
        for (ViewReference view : route.views()) {
            System.out.printf(DETAIL, "returns", view.name() + " (line " + view.line() + ") "
                    + status(view, report));
        }
    }

    private static String status(ViewReference view, RelationReport report) {
        return switch (view.kind()) {
            case REDIRECT -> "[redirect]";
            case DYNAMIC -> "[not checked]";
            case TEMPLATE -> report.findTemplate(view.name()).isPresent() ? "[found]" : "[MISSING]";
        };
    }

    private static void printTemplate(TemplateUsage template, RelationReport report) {
        System.out.println("  " + template.name());
        List<ControllerRoute> routes = report.routesTo(template.name());
        System.out.printf(DETAIL, "used by", routes.isEmpty()
                ? "(no controller method)"
                : routes.stream().map(ControllerRoute::displayName).collect(Collectors.joining(", ")));
        printNames("variables", template.variables().stream()
                .map(v -> v.name() + " (line " + v.line() + ")").toList());
        printNames("loops", template.loopVariables().stream().map(Symbol::name).toList());
        printNames("objects", template.formObjects());
        printNames("fields", template.fields());
    }

    private static void printNames(String label, List<String> names) {
        if (!names.isEmpty()) {
            System.out.printf(DETAIL, label, String.join(", ", names));
        }
    }
}
