package com.compiler.analysis;

import com.compiler.symbols.Symbol;

import java.util.List;

/**
 * One handler method of a {@code @Controller} class.
 *
 * @param httpMethod GET, POST..., or ANY for a plain {@code @RequestMapping}
 * @param path       class path followed by method path
 * @param attributes data the method passes to its templates
 * @param views      one entry per return statement, in source order
 */
public record ControllerRoute(
        String controller,
        String method,
        String file,
        int line,
        String httpMethod,
        String path,
        List<Symbol> attributes,
        List<ViewReference> views) {

    public ControllerRoute {
        attributes = List.copyOf(attributes);
        views = List.copyOf(views);
    }

    /** e.g. {@code ProductController.listProducts}. */
    public String displayName() {
        return controller + "." + method;
    }

    public boolean passes(String attributeName) {
        return attributes.stream().anyMatch(a -> a.name().equals(attributeName));
    }

    public boolean returnsTemplate(String templateName) {
        return views.stream().anyMatch(v ->
                v.kind() == ViewReference.Kind.TEMPLATE && v.name().equals(templateName));
    }
}
