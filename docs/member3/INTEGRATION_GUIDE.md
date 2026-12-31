# Using the template and stylesheet ASTs

Read the [shared contracts](../SHARED_CONTRACTS.md) and [technical reference](IMPLEMENTATION.md) before writing a consumer. These examples are standalone drivers. The existing [Main](../../src/main/java/Main.java) uses the syntax analyzers and does not assemble this project tree.

## Build and test on Windows

From the repository root use a JDK 21 installation for both `JAVA_HOME` and `PATH`, PowerShell and the checked-in Maven Wrapper. Maven resolves ANTLR 4.13.2 through the [POM](../../pom.xml). The first run may need repository access.

```powershell
java -version
javac -version
.\mvnw.cmd -version
.\mvnw.cmd compile
.\scripts\run-member3-tests.ps1
```

The [runner](../../scripts/run-member3-tests.ps1) compiles tests, resolves dependencies and invokes three Java main methods. Expect `PASS Member 3: 18 methods, 1429 checks` at the Phase 8 baseline. Check the process exit code. `mvnw.cmd test` alone does not run these mains. Generated Java belongs under `target/generated-sources`. Rely on Maven for generation even when a local editor task rearranges generated files for indexing.

| Package | Consumer entry |
| --- | --- |
| `com.compiler.antlr.html`, `com.compiler.antlr.thymeleaf`, `com.compiler.antlr.css` | Generated lexers, parsers and visitor bases |
| `com.compiler.visitor` | [TemplateAnalyzer](../../src/main/java/com/compiler/visitor/TemplateAnalyzer.java), [HtmlAstVisitor](../../src/main/java/com/compiler/visitor/HtmlAstVisitor.java), [ThymeleafAstVisitor](../../src/main/java/com/compiler/visitor/ThymeleafAstVisitor.java), [CssAstVisitor](../../src/main/java/com/compiler/visitor/CssAstVisitor.java) |
| `com.compiler.ast.template` | [TemplateNode](../../src/main/java/com/compiler/ast/template/TemplateNode.java), elements, attributes and Thymeleaf expressions |
| `com.compiler.ast.css` | [StylesheetNode](../../src/main/java/com/compiler/ast/css/StylesheetNode.java), selectors, declarations and values |
| `com.compiler.ast` | [ASTNode](../../src/main/java/com/compiler/ast/ASTNode.java), [ProgramNode](../../src/main/java/com/compiler/ast/ProgramNode.java), identifier and literal leaves |
| `com.compiler.printer` | [ASTPrinter](../../src/main/java/com/compiler/printer/ASTPrinter.java) |

## Analyze one template from a named package

Save this independent example as `TemplateDemo.java` outside the repository. Supply a UTF-8 HTML path. File I/O failures propagate as `IOException`. Syntax and tag validation failures are returned as diagnostics.

```java
package demo;

import java.io.IOException;
import java.nio.file.Path;
import com.compiler.visitor.TemplateAnalyzer;
import com.compiler.ast.template.TemplateNode;

public class TemplateDemo {
    public static void main(String[] args) throws IOException {
        var result = TemplateAnalyzer.analyze(Path.of(args[0]));
        if (!result.success()) {
            result.errors().forEach(error -> System.err.println(error.format()));
            return;
        }
        TemplateNode root = result.template().orElseThrow();
        System.out.println(root.getFileName() + " children=" + root.getChildren().size());
    }
}
```

`TemplateAnalyzer.AnalysisResult` exposes `success()`, `template()` and `errors()`. The optional is empty on any reported failure. A `TemplateAnalyzer.AnalysisError` also exposes `file()`, `line()`, `column()`, `stage()`, `context()` and `message()` for UI consumers. Lines and columns start at one. Keep the input path alongside the root because the root retains only the file name.

## Attach a template and an external stylesheet

Save as `TeamDemo.java` in the same scratch directory. [CssAnalyzer](../../src/main/java/CssAnalyzer.java) is in the default package. Java classes in named packages cannot import it. Keep this example in the default package. A named-package consumer can accept a completed sheet from a driver, or operate the generated CSS lexer and parser with its own error listeners and pass a successful `stylesheet()` context to the visitor.

```java
import java.nio.file.Path;
import com.compiler.ast.ASTNode;
import com.compiler.ast.ProgramNode;
import com.compiler.ast.template.TemplateNode;
import com.compiler.ast.css.StylesheetNode;
import com.compiler.printer.ASTPrinter;
import com.compiler.visitor.CssAstVisitor;
import com.compiler.visitor.TemplateAnalyzer;

public class TeamDemo {
    static int count(ASTNode node) {
        int total = 1;
        for (ASTNode child : node.getChildren()) {
            total += count(child);
        }
        return total;
    }

    public static void main(String[] args) throws Exception {
        var result = TemplateAnalyzer.analyze(Path.of(args[0]));
        if (!result.success()) {
            result.errors().forEach(e -> System.err.println(e.format()));
            return;
        }
        TemplateNode template = result.template().orElseThrow();
        Path file = Path.of(args[1]);
        var css = CssAnalyzer.analyze(file);
        if (!css.success()) {
            css.errors().forEach(e -> System.err.println(e.format()));
            return;
        }
        var source = css.tree().getStart().getInputStream();
        StylesheetNode sheet = new CssAstVisitor(
                file.getFileName().toString(), source
        ).visitStylesheet(css.tree());
        var project = new ProgramNode("Shop");
        project.addChild(template);
        project.addChild(sheet);
        new ASTPrinter().print(project);
        System.out.println(count(project));
    }
}
```

The external analyzer returns a parse tree. Check both lexer and parser diagnostics through `success()` before visiting. A lexer may discard an invalid character and still leave a parseable token sequence. Reuse the token's actual `CharStream` because the visitor checks identity and slices original source intervals. Reopening the same file creates a different stream. The two-argument visitor starts at line 1.

The synthetic root is line 0. The external sheet is a sibling of the template. Embedded sheets already belong to their style elements. Do not duplicate them under the project root. A `link` element does not trigger a file read. The driver supplies external files and any Java file roots independently. The recursive count includes the synthetic root. `ASTPrinter.print` delegates to each node in child order.

## Reproduce the four runs

Set `$samples` to your scratch directory containing both files. Run after the test runner from the repository root.

```powershell
$samples = Join-Path $env:TEMP 'member3-examples'
$deps = (Get-Content -Raw target/member3-classpath.txt).Trim()
$cp = "$samples;target/classes;$deps"
javac -encoding UTF-8 -cp $cp -d $samples "$samples/TemplateDemo.java" "$samples/TeamDemo.java"
$tests = 'src/test/resources'
$html = "$tests/member3/valid/products.html"
java -cp $cp demo.TemplateDemo $html
java -cp $cp demo.TemplateDemo "$tests/member3/invalid/invalid-style.html"
java -cp $cp TeamDemo $html "$tests/css/valid/basic.css"
java -cp $cp TeamDemo $html "$tests/css/invalid/missing-colon.css"
```

Observed with JDK 21 and these fixtures, omitting directory prefixes and the intermediate tree lines where indicated below.

| Inputs | Observed result |
| --- | --- |
| [products.html](../../src/test/resources/member3/valid/products.html) | `products.html children=2` (doctype and html element) |
| [invalid-style.html](../../src/test/resources/member3/invalid/invalid-style.html) | `invalid-style.html:1:12 [CSS lexer] <style> at 1:1: token recognition error at: '@'` |
| products + [basic.css](../../src/test/resources/css/valid/basic.css) | `ProgramNode(project=Shop, line=0)` followed by the template, embedded sheets at lines 7 and 13, external sheet at line 1 and final count `141` |
| products + [missing-colon.css](../../src/test/resources/css/invalid/missing-colon.css) | `missing-colon.css:2:11: CSS parser error: missing ':' at 'red'` |

Both sample error branches print to stderr and return normally. These examples use diagnostic output to signal rejection. The permanent runner independently sets a failing exit code for failed assertions.

## Traversal and handoff

Treat `getChildren()` as a read-only ordered view. The example uses preorder counting. For role-sensitive work inspect node types before descending. Avoid visiting the same children twice through both role getters and the generic list.

- A template has an optional doctype followed by content. An element lists attributes first, followed by retained content or an embedded sheet. Read `getTagName()` and `getElementType()`. An attribute's `getValue()` includes original quotes or is null for a valueless HTML attribute. Read parsed roots through its children. Several assignments can share one attribute.
- For Member 4, a possible scope pass in `com.compiler.symbols` can inspect `EachNode.getCollection()` in the enclosing scope and distinguish `getIterationVariable()` from nullable `getStatusVariable()` before walking loop content. Distinguish `AssignmentNode.getName()` and `getValue()` by context. URL parameters are not local declarations. `MemberAccessNode.getProperty()` names a member of `getTarget()`.
- For Member 5, a possible relation pass in `com.compiler.analysis` can collect `LinkExprNode.getPath()`, `getDynamicPathParts()` and `getParameters()` together with file and line. Compare resolvable paths with controller data supplied by the Java team. Leave dynamic targets unresolved when evidence is missing. Fragment names and template names may be absent individually.
- For CSS, walk `getRules()`, then `getSelectors()` and `getDeclarations()` on each rule. A declaration gives `getProperty()` and comma groups via `getValues()`. `getValueText()` preserves the value separately from `isImportant()`.

These are consumption suggestions. Driver integration, scope rules, symbol tables, controller matching and semantic diagnostics remain team work. No template evaluation, automatic external file discovery or inline style parsing occurs here.
