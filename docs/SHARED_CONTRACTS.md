# Shared project contracts

These names and APIs are the common boundary between all team members. Changes
to them should be agreed on before they are merged.

## Package layout

| Package                        | Responsibility                              |
|--------------------------------|---------------------------------------------|
| `com.compiler.antlr.java`      | Generated Java/Spring lexer and parser      |
| `com.compiler.antlr.html`      | Generated HTML lexer and parser             |
| `com.compiler.antlr.thymeleaf` | Generated Thymeleaf lexer and parser        |
| `com.compiler.antlr.css`       | Generated CSS lexer and parser              |
| `com.compiler.ast`             | Shared AST base and root nodes              |
| `com.compiler.ast.java`        | Java/Spring AST nodes                       |
| `com.compiler.ast.template`    | HTML/Thymeleaf AST nodes                    |
| `com.compiler.ast.css`         | CSS AST nodes                               |
| `com.compiler.visitor`         | Parse-tree-to-AST visitors                  |
| `com.compiler.symbols`         | Symbols, scopes and symbol table            |
| `com.compiler.analysis`        | Cross-file and controller-template analysis |
| `com.compiler.printer`         | AST, symbol-table and relation output       |

## AST contract

Every concrete AST node extends `com.compiler.ast.ASTNode` and uses a name that
ends in `Node`. Source nodes store the one-based line reported by ANTLR. A
synthetic project root may use line `0`.

The shared API is:

```java
String getNodeName();
int getLineNumber();
void addChild(ASTNode child);
List<ASTNode> getChildren();
void print(int indent);
```

`getChildren()` is read-only. Visitors construct trees through `addChild()` and
must never add `null` children.

`ProgramNode` is the synthetic root of the complete project AST. It stores the
project name, uses line `0`, and contains each parsed Java, template and CSS
file node as a child.

`IdentifierNode` is the shared node for names such as variables, fields and
properties. `LiteralNode` stores a literal's original source text, including
quotes when the parser token contains them. Both nodes use the real source line
reported by ANTLR.

`com.compiler.printer.ASTPrinter` is the single entry point used by the driver
to print a complete tree. It starts with the root node at indentation `0`; each
concrete node prints its details and recursively prints its children.

Every grammar declares its package in an ANTLR `@header` block. Maven therefore
generates the lexers, parsers, listeners and visitors in the language package
listed above. Generated Java files belong under `target/generated-sources` and
must not be committed separately.
