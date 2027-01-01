# Member 3 implementation

See the [integration guide](INTEGRATION_GUIDE.md) for executable examples and the [Arabic study guide](DISCUSSION_GUIDE_AR.md) for a traced example.

## Boundary and data flow

Member 3 builds a source-located syntax tree for one UTF-8 template including Thymeleaf attributes and embedded stylesheets, and supports independent stylesheet trees. The [shared contracts](../SHARED_CONTRACTS.md) define the common tree API. Java Spring parsing, project discovery and assembly, symbol resolution, cross-file checks and application entry-point wiring remain separate team responsibilities. Analysis does not render templates or execute expressions.

Each language has its own token vocabulary, precedence and whitespace rules. CSS uses spaces as combinators, HTML can discard indentation and Thymeleaf skips spacing between operands. Independent ANTLR pairs keep those decisions local, allow external CSS to reuse the embedded pipeline and let HTML choose a precise start rule per attribute. The cost is explicit source mapping across streams.

```mermaid
flowchart TD
    A[TemplateAnalyzer] --> H[HtmlLexer and HtmlParser]
    H --> V[HtmlAstVisitor]
    V -->|builds| R[TemplateNode]

    V -->|Thymeleaf attribute| T[ThymeleafLexer and ThymeleafParser]
    T --> U[ThymeleafAstVisitor]
    U -->|builds roots for| B[AttributeNode]
    B -->|belongs to an element in| R

    V -->|style body| C[CssLexer and CssParser]
    C --> D[CssAstVisitor]
    D -->|builds| E[Embedded StylesheetNode]
    E -->|direct child of| F[Matching style ElementNode]
    F -->|inside| R

    X[External CSS file] --> Y[CssAnalyzer]
    Y --> J[CssLexer and CssParser]
    J --> K[CssAstVisitor]
    K -->|builds| L[External StylesheetNode]

    R -->|caller adds directly to| P[ProgramNode]
    L -->|caller adds directly to| P
```

Arrows show processing and attachment. The template owns its elements. A normal style element owns its embedded sheet. External files are supplied explicitly by the caller.

## Grammars

### HTML and raw style content

[HtmlParser](../../src/main/antlr4/HtmlCssThymeleafParser.g4) accepts `DOCTYPE? content* EOF`. Content is an element, text or comment. A normal element pairs an opening tag and recursive content with a closing tag. Self-closing syntax ends in `/>`. A void element can end in `>` without a partner. Attributes require `NAME` and optionally `=` with a quoted or unquoted value. The grammar accepts either name token in `tagName` and does not compare the two names.

[HtmlLexer](../../src/main/antlr4/HtmlCssThymeleafLexer.g4) makes the following transitions on well-formed input.

```mermaid
flowchart TD
    D[DEFAULT_MODE] -->|TAG_OPEN pushes| T[TAG_MODE]
    T -->|EQUALS pushes| A[ATTR_VALUE_MODE]
    A -->|value pops| T
    T -->|SELF_CLOSE or ordinary TAG_CLOSE pops| D
    T -->|opening style TAG_CLOSE pops then pushes| S[STYLE_MODE]
    S -->|STYLE_TEXT emits TEXT| S
    S -->|STYLE_END_OPEN switches directly| T
```

- `TAG_OPEN` initializes `firstName` and clears `closing` and `styleOpening`. A slash in `TAG_CLOSE_OPEN` establishes a closing tag. Both name rules call `readName()`. Only the first name of an opening tag can set `styleOpening` by case-insensitive comparison with `style`.
- `VOID_TAG_NAME` now spells `[lL][iI][nN][kK]`, covering all four letters of `link`. The 13 names are input, br, img, hr, meta, link, area, base, col, embed, source, track and wbr. Subsequent names become `NAME` even when spelled like void tags, so `<div link="x">` accepts the attribute.
- `TAG_CLOSE` pops the tag mode before pushing raw mode for an opening style. `SELF_CLOSE` only pops. In raw mode `STYLE_TEXT` consumes a less-than sign unless `styleEndAhead()` sees an immediate slash, ASCII case-insensitive `style` and then `>`, space, tab, CR or LF. Thus `</styleX>` and CSS containing `"<b>"` stay text.
- At a boundary `STYLE_END_OPEN` emits `TAG_OPEN` and switches to tag mode without another push. The slash marks a closing tag. Its final `>` pops back to default. Reusing `TEXT` and `TAG_OPEN` preserves parser contexts. A missing close fails the normal element rule.

### Thymeleaf

[ThymeleafLexer](../../src/main/antlr4/ThymeleafLexer.g4) distinguishes expression openers, words, operators and literals. [ThymeleafParser](../../src/main/antlr4/ThymeleafParser.g4) separates attribute entries from the recursive `expr` rule. Postfix calls, safe access, properties and indices compose with prefix minus, negation, multiplication/division/remainder, addition/subtraction, comparison, equality, conjunction, disjunction and right-associative conditionals. Word aliases such as `gt` and `div` survive as written. A `word` may also be a keyword in a property or path position.

Variable and selection wrappers hold expressions. Messages take a dotted key and optional arguments. A URL requires one or more path parts and may have a parenthesized parameter list. Each parameter requires `word = expr`. A fragment can name a template, a selector after `::`, or both, with positional arguments on the selector. Substitutions between pipes accept text, variables, selections, messages and links. Other primaries include utility and bean references, static types, construction, literals, identifiers and the no-op marker.

### CSS

[CssLexer](../../src/main/antlr4/CssLexer.g4) preserves whitespace and comments for [CssParser](../../src/main/antlr4/CssParser.g4). A stylesheet is leading spacing, zero or more rules and EOF. Each rule has a comma-separated selector list and a braced optional declaration list. Complex selectors alternate compound selectors and combinators. Pseudo arguments can contain selectors or a value. Declarations require a property, colon and value, optionally followed by `!important`. Semicolons separate declarations and the final one is optional. Commas separate value sequences. Atoms include identifiers, negative or unsigned numeric forms with units or percent, hashes, strings, punctuation and nested functions.

## AST reference

All 30 concrete classes below directly extend [ASTNode](../../src/main/java/com/compiler/ast/ASTNode.java). It owns `String nodeName`, `int lineNumber` and `List<ASTNode> children`. Read through `getNodeName()`, `getLineNumber()` and `getChildren()`. The latter is a read-only view. `addChild(ASTNode)` rejects null and appends in order. Constructors supply metadata. Visitors populate children before role getters are used. Ordering is a construction contract. The base list does not enforce role types. Source lines start at one. Zero is reserved for synthetic nodes.

Each entry lists instance fields beyond the inherited state. Static naming constants are omitted. Each class implements `print(int indent)` with two spaces per level and recursive descent for children. Examples use compact structural notation with selected metadata in parentheses and ordered children in brackets. `Id` denotes [IdentifierNode(String name, int lineNumber)](../../src/main/java/com/compiler/ast/IdentifierNode.java) with `getName()`. `Lit` denotes [LiteralNode(String value, int lineNumber)](../../src/main/java/com/compiler/ast/LiteralNode.java) with `getValue()`. For exact printing see the [snapshot](../../src/test/resources/member3/expected/products.ast.txt).

### HTML

```mermaid
classDiagram
    ASTNode <|-- TemplateNode
    ASTNode <|-- DoctypeNode
    ASTNode <|-- ElementNode
    ASTNode <|-- AttributeNode
    ASTNode <|-- TextNode
```

#### [TemplateNode](../../src/main/java/com/compiler/ast/template/TemplateNode.java)

One HTML file. Package `com.compiler.ast.template`.

`public TemplateNode(String fileName, int lineNumber)`

- Own fields — `String fileName`.
- Children — Optional doctype, then surviving top-level content in order.
- Accessors — `String getFileName()`.
- Line — First document token, possibly EOF.
- Example — `<p/>` → `TemplateNode("a.html")[ElementNode(p)]`.

#### [DoctypeNode](../../src/main/java/com/compiler/ast/template/DoctypeNode.java)

Document declaration. Package `com.compiler.ast.template`.

`public DoctypeNode(String declaration, int lineNumber)`

- Own fields — `String declaration`.
- Children — Leaf, keeps the full declaration.
- Accessors — `String getDeclaration()`.
- Line — DOCTYPE.
- Example — `<!DOCTYPE html>` → `DoctypeNode("<!DOCTYPE html>")`.

#### [ElementNode](../../src/main/java/com/compiler/ast/template/ElementNode.java)

Tag with original spelling and syntactic form. Package `com.compiler.ast.template`.

`public ElementNode(String tagName, ElementType elementType, int lineNumber)`

- Own fields — `String tagName`, `ElementType elementType`.
- Children — Attributes first, then text and elements in source order. Integrated normal style gets one sheet instead of content. Void and self-closing forms have attributes only.
- Accessors — `String getTagName()`, `ElementType getElementType()`.
- Line — Opening less-than sign.
- Example — `<p id="a">Hi</p>` → `ElementNode(p)[AttributeNode(id), TextNode(Hi)]`.

#### [AttributeNode](../../src/main/java/com/compiler/ast/template/AttributeNode.java)

Name and optional raw HTML value, including any quotes. Package `com.compiler.ast.template`.

`public AttributeNode(String name, String value, int lineNumber)`

- Own fields — `String name`, `String value`.
- Children — Ordinary or standalone attributes are leaves. Integrated th:* has one root or ordered assignments. Missing HTML value is null.
- Accessors — `String getName()`, `String getValue()`.
- Line — Name token.
- Example — `th:text="${x}"` → `AttributeNode(th:text)[VariableExprNode[Id(x)]]`.

#### [TextNode](../../src/main/java/com/compiler/ast/template/TextNode.java)

Surviving verbatim HTML text. Package `com.compiler.ast.template`.

`public TextNode(String text, int lineNumber)`

- Own fields — `String text`.
- Children — Leaf.
- Accessors — `String getText()`.
- Line — Start of TEXT, including any leading whitespace.
- Example — `Hi` → `TextNode(Hi)`.

#### ElementType

[ElementType](../../src/main/java/com/compiler/ast/template/ElementType.java) records the matched form. `NORMAL` has paired tags, `SELF_CLOSING` ends with `/>` and `VOID` represents a void production such as `<br>`. The form of `<br/>` is self-closing.

### Thymeleaf bindings and access

```mermaid
classDiagram
    ASTNode <|-- VariableExprNode
    ASTNode <|-- SelectionExprNode
    ASTNode <|-- EachNode
    ASTNode <|-- MemberAccessNode
    ASTNode <|-- MethodCallNode
    ASTNode <|-- IndexAccessNode
```

#### [VariableExprNode](../../src/main/java/com/compiler/ast/template/VariableExprNode.java)

Variable expression. Package `com.compiler.ast.template`.

`public VariableExprNode(int lineNumber)`

- Own fields — none.
- Children — One expression.
- Accessors — `ASTNode getExpression()`.
- Line — Opening ${.
- Example — `${p}` → `VariableExprNode[Id(p)]`.

#### [SelectionExprNode](../../src/main/java/com/compiler/ast/template/SelectionExprNode.java)

Selection relative to a selected object. Package `com.compiler.ast.template`.

`public SelectionExprNode(int lineNumber)`

- Own fields — none.
- Children — One expression.
- Accessors — `ASTNode getExpression()`.
- Line — Opening *{.
- Example — `*{name}` → `SelectionExprNode[Id(name)]`.

#### [EachNode](../../src/main/java/com/compiler/ast/template/EachNode.java)

Iteration binding. Package `com.compiler.ast.template`.

`public EachNode(int lineNumber)`

- Own fields — none.
- Children — Iteration identifier, optional status identifier, collection expression. Absent status returns null.
- Accessors — `IdentifierNode getIterationVariable()`, `IdentifierNode getStatusVariable()`, `ASTNode getCollection()`.
- Line — First binding name.
- Example — `p,s : ${items}` → `EachNode[Id(p), Id(s), VariableExprNode[Id(items)]]`.

#### [MemberAccessNode](../../src/main/java/com/compiler/ast/template/MemberAccessNode.java)

Property access with safe navigation flag. Package `com.compiler.ast.template`.

`public MemberAccessNode(boolean safe, int lineNumber)`

- Own fields — `boolean safe`.
- Children — Target, property identifier.
- Accessors — `boolean isSafe()`, `ASTNode getTarget()`, `IdentifierNode getProperty()`.
- Line — Dot or ?..
- Example — `p?.name` → `MemberAccessNode(true)[Id(p), Id(name)]`.

#### [MethodCallNode](../../src/main/java/com/compiler/ast/template/MethodCallNode.java)

Receiver call with safe navigation flag. Package `com.compiler.ast.template`.

`public MethodCallNode(boolean safe, int lineNumber)`

- Own fields — `boolean safe`.
- Children — Target, method identifier, zero or more arguments.
- Accessors — `boolean isSafe()`, `ASTNode getTarget()`, `IdentifierNode getMethodName()`, `List<ASTNode> getArguments()`.
- Line — Method name.
- Example — `p.cost(2)` → `MethodCallNode(false)[Id(p), Id(cost), Lit(2)]`.

#### [IndexAccessNode](../../src/main/java/com/compiler/ast/template/IndexAccessNode.java)

Subscript. Package `com.compiler.ast.template`.

`public IndexAccessNode(int lineNumber)`

- Own fields — none.
- Children — Target, index expression.
- Accessors — `ASTNode getTarget()`, `ASTNode getIndex()`.
- Line — Opening bracket.
- Example — `items[0]` → `IndexAccessNode[Id(items), Lit(0)]`.

### Thymeleaf operations and links

```mermaid
classDiagram
    ASTNode <|-- BinaryExprNode
    ASTNode <|-- UnaryExprNode
    ASTNode <|-- ConditionalExprNode
    ASTNode <|-- LinkExprNode
    ASTNode <|-- AssignmentNode
    ASTNode <|-- PathVariableNode
```

#### [BinaryExprNode](../../src/main/java/com/compiler/ast/template/BinaryExprNode.java)

Two-operand operation, preserving spelling. Package `com.compiler.ast.template`.

`public BinaryExprNode(String operator, int lineNumber)`

- Own fields — `String operator`.
- Children — Left, right.
- Accessors — `String getOperator()`, `ASTNode getLeft()`, `ASTNode getRight()`.
- Line — Operator.
- Example — `a gt 0` → `BinaryExprNode(gt)[Id(a), Lit(0)]`.

#### [UnaryExprNode](../../src/main/java/com/compiler/ast/template/UnaryExprNode.java)

Prefix operation. Package `com.compiler.ast.template`.

`public UnaryExprNode(String operator, int lineNumber)`

- Own fields — `String operator`.
- Children — Operand.
- Accessors — `String getOperator()`, `ASTNode getOperand()`.
- Line — Operator.
- Example — `!ok` → `UnaryExprNode(!)[Id(ok)]`.

#### [ConditionalExprNode](../../src/main/java/com/compiler/ast/template/ConditionalExprNode.java)

Ternary, if-then or Elvis. Package `com.compiler.ast.template`.

`public ConditionalExprNode(String operator, int lineNumber)`

- Own fields — `String operator`.
- Children — For `? :` use condition, then, fallback. For `?` omit fallback. For `?:` use value, fallback. Missing roles return null.
- Accessors — `String getOperator()`, `ASTNode getConditionOrValue()`, `ASTNode getThenExpression()`, `ASTNode getFallback()`.
- Line — Question mark or Elvis token.
- Example — `a ?: b` → `ConditionalExprNode(?:)[Id(a), Id(b)]`.

#### [LinkExprNode](../../src/main/java/com/compiler/ast/template/LinkExprNode.java)

URL expression retaining the path slice. Package `com.compiler.ast.template`.

`public LinkExprNode(String path, int lineNumber)`

- Own fields — `String path`.
- Children — Dynamic path variables or variable expressions first, then assignments. Static path text stays in path.
- Accessors — `String getPath()`, `List<ASTNode> getDynamicPathParts()`, `List<AssignmentNode> getParameters()`.
- Line — Opening @{.
- Example — `@{/p/{id}(id=1)}` → `LinkExprNode(/p/{id})[PathVariableNode[Id(id)], AssignmentNode[Id(id), Lit(1)]]`.

#### [AssignmentNode](../../src/main/java/com/compiler/ast/template/AssignmentNode.java)

Named binding or URL parameter. Package `com.compiler.ast.template`.

`public AssignmentNode(int lineNumber)`

- Own fields — none.
- Children — Identifier, required expression.
- Accessors — `IdentifierNode getName()`, `ASTNode getValue()`.
- Line — Binding name.
- Example — `x=1` → `AssignmentNode[Id(x), Lit(1)]`.

#### [PathVariableNode](../../src/main/java/com/compiler/ast/template/PathVariableNode.java)

URL placeholder. Package `com.compiler.ast.template`.

`public PathVariableNode(int lineNumber)`

- Own fields — none.
- Children — One identifier.
- Accessors — `IdentifierNode getName()`.
- Line — Opening placeholder brace.
- Example — `{id} in a URL` → `PathVariableNode[Id(id)]`.

### Thymeleaf messages, fragments and other primaries

```mermaid
classDiagram
    ASTNode <|-- MessageExprNode
    ASTNode <|-- FragmentExprNode
    ASTNode <|-- LiteralSubstNode
    ASTNode <|-- SpecialRefNode
    ASTNode <|-- TypeExprNode
    ASTNode <|-- NoOpNode
```

#### [MessageExprNode](../../src/main/java/com/compiler/ast/template/MessageExprNode.java)

Dotted message key. Package `com.compiler.ast.template`.

`public MessageExprNode(String key, int lineNumber)`

- Own fields — `String key`.
- Children — Zero or more arguments.
- Accessors — `String getKey()`, `List<ASTNode> getArguments()`.
- Line — Opening #{.
- Example — `#{home.title(p)}` → `MessageExprNode(home.title)[Id(p)]`.

#### [FragmentExprNode](../../src/main/java/com/compiler/ast/template/FragmentExprNode.java)

Template and optional fragment selector. Either name can be absent, but at least one is required. Package `com.compiler.ast.template`.

`public FragmentExprNode(String templateName, String fragmentName, int lineNumber)`

- Own fields — `String templateName`, `String fragmentName`.
- Children — Zero or more positional arguments.
- Accessors — `String getTemplateName()`, `String getFragmentName()`, `List<ASTNode> getArguments()`.
- Line — Opening ~{ or start of bare spec.
- Example — `~{layout :: header(p)}` → `FragmentExprNode(layout, header)[Id(p)]`.

#### [LiteralSubstNode](../../src/main/java/com/compiler/ast/template/LiteralSubstNode.java)

Interpolated text. Package `com.compiler.ast.template`.

`public LiteralSubstNode(int lineNumber)`

- Own fields — none.
- Children — Literal segments and embedded expressions interleaved. Empty gaps are omitted.
- Accessors — `List<ASTNode> getParts()`.
- Line — First pipe. A gap starts on the preceding delimiter’s line.
- Example — `|Hi ${p}|` → `LiteralSubstNode[Lit("Hi "), VariableExprNode[Id(p)]]`.

#### [SpecialRefNode](../../src/main/java/com/compiler/ast/template/SpecialRefNode.java)

Utility object or bean, preserving prefix. Package `com.compiler.ast.template`.

`public SpecialRefNode(String prefix, int lineNumber)`

- Own fields — `String prefix`.
- Children — One identifier.
- Accessors — `String getPrefix()`, `IdentifierNode getName()`.
- Line — # or @ prefix.
- Example — `#lists` → `SpecialRefNode(#)[Id(lists)]`.

#### [TypeExprNode](../../src/main/java/com/compiler/ast/template/TypeExprNode.java)

Qualified static type or construction. Package `com.compiler.ast.template`.

`public TypeExprNode(String typeName, boolean creation, int lineNumber)`

- Own fields — `String typeName`, `boolean creation`.
- Children — Static reference has no children. Creation takes zero or more arguments.
- Accessors — `String getTypeName()`, `boolean isCreation()`, `List<ASTNode> getArguments()`.
- Line — T or new.
- Example — `new java.util.Date()` → `TypeExprNode(java.util.Date, true)`.

#### [NoOpNode](../../src/main/java/com/compiler/ast/template/NoOpNode.java)

Explicit no-operation expression. Package `com.compiler.ast.template`.

`public NoOpNode(int lineNumber)`

- Own fields — none.
- Children — Leaf.
- Accessors — inherited only.
- Line — Underscore.
- Example — `_` → `NoOpNode`.

### CSS

```mermaid
classDiagram
    ASTNode <|-- StylesheetNode
    ASTNode <|-- CssRuleNode
    ASTNode <|-- CssSelectorNode
    ASTNode <|-- CssSelectorPartNode
    ASTNode <|-- CssDeclarationNode
    ASTNode <|-- CssValueNode
    ASTNode <|-- CssFunctionNode
```

#### [StylesheetNode](../../src/main/java/com/compiler/ast/css/StylesheetNode.java)

One external file or embedded block. Package `com.compiler.ast.css`.

`public StylesheetNode(String fileName, int lineNumber)`

- Own fields — `String fileName`.
- Children — Zero or more rules.
- Accessors — `String getFileName()`, `List<CssRuleNode> getRules()`.
- Line — Start of stylesheet including spacing, or EOF for empty input.
- Example — `p{}` → `StylesheetNode[CssRuleNode[…]]`.

#### [CssRuleNode](../../src/main/java/com/compiler/ast/css/CssRuleNode.java)

One rule set. Package `com.compiler.ast.css`.

`public CssRuleNode(int lineNumber)`

- Own fields — none.
- Children — One or more selectors, then zero or more declarations.
- Accessors — `List<CssSelectorNode> getSelectors()`, `List<CssDeclarationNode> getDeclarations()`.
- Line — First selector.
- Example — `p{color:red}` → `CssRuleNode[CssSelectorNode(…), CssDeclarationNode(…)]`.

#### [CssSelectorNode](../../src/main/java/com/compiler/ast/css/CssSelectorNode.java)

One complex selector retaining source text. Package `com.compiler.ast.css`.

`public CssSelectorNode(String text, int lineNumber)`

- Own fields — `String text`.
- Children — Parts and combinators interleaved.
- Accessors — `String getText()`, `List<CssSelectorPartNode> getParts()`.
- Line — First compound selector.
- Example — `p > a` → `CssSelectorNode[CssSelectorPartNode(TYPE), CssSelectorPartNode(CHILD), CssSelectorPartNode(TYPE)]`.

#### [CssSelectorPartNode](../../src/main/java/com/compiler/ast/css/CssSelectorPartNode.java)

Simple selector or combinator with source spelling and optional attribute operator. Package `com.compiler.ast.css`.

`public CssSelectorPartNode(Kind kind, String text, int lineNumber)`

`public CssSelectorPartNode(Kind kind, String text, String operator, int lineNumber)`

- Own fields — `Kind kind`, `String text`, `String operator`.
- Children — Name if applicable, then value or pseudo arguments. See Kind below.
- Accessors — `Kind getKind()`, `String getText()`, `String getOperator()`, `IdentifierNode getName()`, `List<ASTNode> getArguments()`.
- Line — Part token, explicit combinator or first descendant spacing token.
- Example — `[href^="https"]` → `CssSelectorPartNode(ATTRIBUTE, ^=)[Id(href), Lit("https")]`.

#### [CssDeclarationNode](../../src/main/java/com/compiler/ast/css/CssDeclarationNode.java)

Property with value source and importance flag. Package `com.compiler.ast.css`.

`public CssDeclarationNode(String valueText, boolean important, int lineNumber)`

- Own fields — `String valueText`, `boolean important`.
- Children — Property identifier, then one value per comma group. Value text excludes the priority marker.
- Accessors — `String getValueText()`, `boolean isImportant()`, `IdentifierNode getProperty()`, `List<CssValueNode> getValues()`.
- Line — Property name.
- Example — `color:red!important` → `CssDeclarationNode(true)[Id(color), CssValueNode[Id(red)]]`.

#### [CssValueNode](../../src/main/java/com/compiler/ast/css/CssValueNode.java)

One value sequence. Package `com.compiler.ast.css`.

`public CssValueNode(String text, int lineNumber)`

- Own fields — `String text`.
- Children — Identifiers, literals and function calls in order.
- Accessors — `String getText()`, `List<ASTNode> getParts()`.
- Line — First atom.
- Example — `10px auto` → `CssValueNode[Lit(10px), Id(auto)]`.

#### [CssFunctionNode](../../src/main/java/com/compiler/ast/css/CssFunctionNode.java)

CSS call retaining complete text. Package `com.compiler.ast.css`.

`public CssFunctionNode(String text, int lineNumber)`

- Own fields — `String text`.
- Children — Function identifier followed by zero or more value groups.
- Accessors — `String getText()`, `IdentifierNode getFunctionName()`, `List<CssValueNode> getArguments()`.
- Line — Function name.
- Example — `var(--gap, 8px)` → `CssFunctionNode[Id(var), CssValueNode[Id(--gap)], CssValueNode[Lit(8px)]]`.

#### CssSelectorPartNode.Kind

The [nested enum](../../src/main/java/com/compiler/ast/css/CssSelectorPartNode.java) distinguishes `TYPE`, `CLASS` and `ID` with one identifier, and `UNIVERSAL` with none. `ATTRIBUTE` has a name and, when an operator is present, one identifier or literal. The operators are `=`, `~=`, `|=`, `^=`, `$=` and `*=`. `PSEUDO_CLASS` and `PSEUDO_ELEMENT` take a name followed by optional selector or value arguments. `DESCENDANT` (required spacing), `CHILD` (`>`), `ADJACENT_SIBLING` (`+`) and `GENERAL_SIBLING` (`~`) have no children. Only descendants allow whitespace-only text. `getName()` returns null for combinators and the universal selector.

## Parse trees to ASTs

ANTLR dispatches a context to its visitor override. Separating this pass keeps AST allocation out of grammar actions. Each generated base visitor is parameterized with `ASTNode` so different alternatives can return different concrete types. Visitors omit punctuation and forwarding rules while retaining decisions such as precedence in the tree shape.

### [HtmlAstVisitor](../../src/main/java/com/compiler/visitor/HtmlAstVisitor.java)

`public HtmlAstVisitor(String fileName)` is the standalone path for an already successful parse. The package-private `HtmlAstVisitor(String fileName, TemplateAnalyzer analyzer)` enables delegation and matching-tag validation. Both extend the behavior of `HtmlParserBaseVisitor<ASTNode>` through `public TemplateNode visitDocument(HtmlParser.DocumentContext ctx)`.

- The document adds an optional doctype before `addContent`. `visitContent` follows nested elements and retains the complete nonblank text token. Comments and blank text return null, which the helper filters.
- `visitNormalElement` calls `addAttributes` before recursively adding content. In integrated mode it delegates normal style bodies to the analyzer and checks the closing name after visiting. `visitSelfClosingElement` and `visitVoidElement` add attributes only.
- `visitAttribute` records the spelling, name line and raw value including quotes or null. Case-insensitive `regionMatches` at offset zero detects `th:` when the analyzer is present. Standalone traversal preserves uninterpreted attributes and nonblank style text. It assumes valid HTML and does not check closing names.

### [ThymeleafAstVisitor](../../src/main/java/com/compiler/visitor/ThymeleafAstVisitor.java)

`ThymeleafParserBaseVisitor<ASTNode>` is specialized by `public ThymeleafAstVisitor(CharStream source)` and `public ThymeleafAstVisitor(CharStream source, int valueStartLine)`, defaulting to line 1. Call `public List<ASTNode> buildAttributeNodes(ParserRuleContext entry)` after a successful parse. It checks the entry type, start stream identity and EOF, then `rejectRecoveredSyntax` checks for parser recovery. The result is unmodifiable.

- `visitExprAttr`, `visitEachAttr` and `visitFragmentAttr` yield one root. The list entry uses `buildAssignments` directly to preserve every assignment. There is no artificial list node.
- `visitVariableExpr` and `visitSelectionExpr` retain wrappers. `visitParenExpr` forwards the grouped expression. `visitMemberAccess`, `visitSafeMemberAccess` and `buildMethodCall` preserve the receiver before the name and arguments. `visitIndexAccess` puts the target first. `buildBinary` takes the actual operator token and orders operands left to right.
- `buildFragment` separates names from arguments. `sourceText` and `sourceSlice` recover path and literal spelling. `addLiteralSegment` captures even intervening spaces skipped by the lexer. `originalLine` applies the value offset. `requiredVisit` guards required results and `visitChildren` rejects unsupported fall-through.

### [CssAstVisitor](../../src/main/java/com/compiler/visitor/CssAstVisitor.java)

The `CssParserBaseVisitor<ASTNode>` subclass exposes `public CssAstVisitor(String fileName, CharStream source)` and `public CssAstVisitor(String fileName, CharStream source, int sourceStartLine)`. External CSS defaults to line 1. `public StylesheetNode visitStylesheet(CssParser.StylesheetContext ctx)` checks that start and EOF belong to the supplied stream and rejects recovered syntax. Check lexer errors separately before visiting.

- `visitCssRule` calls `addSelectors` before visiting declarations. `visitComplexSelector` flattens compound parts via `addCompoundParts` and interleaves `visitCombinator` results. Surrounding spaces stay in the selector slice. Explicit combinators use the operator's own line.
- `visitDeclaration` separates the property, value slice and priority. `addValueGroups` preserves comma boundaries. `visitValueSequence` collects `visitValueAtom` results. `visitFunctionCall` attaches the name first and recurses into groups.
- `sourceText` reads character intervals, `originalLine` maps tokens, `requiredVisit` enforces non-null results and `visitChildren` rejects unsupported rules. For external files, [CssAnalyzer](../../src/main/java/CssAnalyzer.java) supplies the syntax result. Use the same stream as its parse tree, as shown in the [guide](INTEGRATION_GUIDE.md).

## [TemplateAnalyzer](../../src/main/java/com/compiler/visitor/TemplateAnalyzer.java)

`public static AnalysisResult analyze(Path file) throws IOException` creates per-file state and reads UTF-8 once into `htmlSource`. Its constructor is private. File failures propagate. Syntax diagnostics are collected through listeners installed on both recognizers in each language.

```mermaid
sequenceDiagram
    participant Driver
    participant A as TemplateAnalyzer
    participant H as HTML lexer and parser
    participant V as HtmlAstVisitor
    participant T as Thymeleaf pipeline
    participant C as CSS pipeline
    Driver->>A: analyze(file)
    A->>H: document through EOF
    H-->>A: context and diagnostics
    alt HTML syntax errors
        A-->>Driver: errors and empty template
    else HTML syntax accepted
        A->>V: visitDocument
        loop source traversal
            opt Thymeleaf attribute
                V->>A: analyzeThymeleafAttribute
                A->>T: parse selected entry and visit on success
                T-->>A: roots or diagnostics
                A-->>V: ordered roots or empty list
            end
            opt normal style
                V->>A: analyzeStyleElement
                A->>C: parse original interval and visit on success
                C-->>A: sheet or diagnostics
                A-->>V: optional sheet
            end
            opt mismatched closing name
                V->>A: reportTagMismatch
            end
        end
        V-->>A: candidate template
        A-->>Driver: complete template or errors
    end
```

### Attribute dispatch

A missing value produces a `Thymeleaf attribute` diagnostic at the name. For a present value the analyzer removes just the two HTML quote delimiters when quoted. It preserves leading lines and spaces and creates a per-value stream. Dispatch uses `Locale.ROOT` lowercasing while the original name remains in the AST and diagnostics.

| Attribute | Parser entry through EOF | Children attached to the attribute |
| --- | --- | --- |
| `th:each` | `eachAttr()` | One iteration with an optional status name |
| `th:with`, `th:attr` | `withAttr()` | One or more assignments in source order |
| `th:replace`, `th:insert`, `th:include` | `fragmentAttr()` | One fragment from a bare spec or wrapped expression |
| Other `th:` names including text, if, href, src, action, object and field | `exprAttr()` | One expression |

### Source coordinates and errors

A normal style body uses the inclusive interval from `endOfOpen.getStopIndex() + 1` through `startOfClose.getStartIndex() - 1` on the original HTML stream. An inverted interval is empty. This preserves leading newlines, comments and supplementary characters without mixing ANTLR character offsets with Java UTF-16 indices. Each block has a new CSS stream shared by lexer and visitor. Its sheet uses the HTML file name. Even an empty valid block gets a sheet. No raw text sibling is added.

For HTML the base is line 1 and column 0. For an attribute use the value token's line and zero-based column plus one for a quote, zero otherwise. For CSS use the opening tag's final `>` line and its zero-based column plus one. For a one-based local line and zero-based local column the mapping is

```text
fileLine   = startLine + localLine - 1
fileColumn = localColumn + 1 + (localLine == 1 ? startColumn : 0)
```

Only diagnostics store columns. After a newline, the embedded source starts at the file's left margin. Node lines use the same line mapping.

`AnalysisError(Path file, int line, int column, String stage, String context, String message)` is a nested record. `format()` produces `file:line:column [stage] context: message`. Lexer and parser stages identify HTML with context `document`, Thymeleaf with the attribute name or CSS with the style opening location. Case-insensitive tag mismatch produces `HTML validation` at the closing name.

HTML syntax errors stop traversal. Each embedded operation compares the diagnostic count with its previous value, so earlier failures do not suppress later diagnostics. Missing EOF or recovery markers without diagnostics indicate an internal inconsistency. The code guards these cases rather than publishing a recovered tree. `AnalysisResult(Optional<TemplateNode> template, List<AnalysisError> errors)` copies the errors and enforces exactly one outcome. `success()` means a present complete template and zero errors. Even a late mismatch discards the candidate root.

## Permanent verification

Run [run-member3-tests.ps1](../../scripts/run-member3-tests.ps1) from PowerShell. The verified Phase 8 baseline is **18 passing methods and 1,429 checks**. Maven test alone does not invoke custom main methods. The script runs wrapper `test-compile dependency:build-classpath`, combines test classes, production classes and dependencies, invokes each suite and verifies exit codes, distinct PASS lines and positive summary counts.

### TemplateIntegrationTest · 8 methods · 847 checks

| Method and source | Coverage |
| --- | --- |
| [`testCompleteProductTemplate`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | 100 unique nodes, two sheets, selectors, properties and lines |
| [`testHtmlChildOrdering`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Doctype, text, element forms and attribute positions |
| [`testThymeleafEntryRules`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Fragment, conditional, call, iteration, assignment and link roles across four entries |
| [`testEmbeddedStylesheets`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Mixed-case, empty, whitespace, comment, self-closing and inline cases |
| [`testRawStyleContent`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Less-than signs, comments and Unicode in raw style input |
| [`testMultilineSourceLocations`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Line mapping for LF and CRLF |
| [`testStandaloneHtmlVisitor`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Uninterpreted attributes and raw style text |
| [`testCompleteAstPrinting`](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) | Full printer comparison with the reviewed snapshot |

### TemplateErrorTest · 6 methods · 142 checks

| Method and source | Coverage |
| --- | --- |
| [`testInvalidHtmlStopsAnalysis`](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) | HTML lexer and parser failures stop delegation |
| [`testMismatchedTags`](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) | Validation at closing name on line 2 |
| [`testMissingStyleClosingTag`](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) | EOF without a complete style close |
| [`testInvalidThymeleafExpression`](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) | Expression diagnostic on the second line |
| [`testCssLexerOnlyError`](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) | CSS lexer error despite zero parser errors |
| [`testMultipleEmbeddedErrors`](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) | Four ordered diagnostics across blocks and attributes plus multiline offsets |

### CssAstVisitorTest · 4 methods · 440 checks

| Method and source | Coverage |
| --- | --- |
| [`testExternalStylesheet`](../../src/test/java/com/compiler/visitor/CssAstVisitorTest.java) | Independent trees, three rules, property order, values and lines |
| [`testSelectorsAndDeclarations`](../../src/test/java/com/compiler/visitor/CssAstVisitorTest.java) | Four combinators, selector order, attribute operator, calc and importance |
| [`testFunctionsAndSourceOffsets`](../../src/test/java/com/compiler/visitor/CssAstVisitorTest.java) | Nested max/min arguments, line base 20 and wrong stream rejection |
| [`testInvalidStylesheetRejected`](../../src/test/java/com/compiler/visitor/CssAstVisitorTest.java) | Unknown character versus missing colon and missing brace |

### Seven Member 3 fixtures

- [products.html](../../src/test/resources/member3/valid/products.html) combines Arabic text, element forms, two stylesheets and all four attribute entries.
- [styles.html](../../src/test/resources/member3/valid/styles.html) exercises raw text, style boundaries, Unicode, empty blocks and inline attributes.
- [multiline.html](../../src/test/resources/member3/valid/multiline.html) is exercised with LF and CRLF.
- [invalid-html.html](../../src/test/resources/member3/invalid/invalid-html.html) isolates outer syntax failure.
- [invalid-style.html](../../src/test/resources/member3/invalid/invalid-style.html) isolates a CSS lexer diagnostic.
- [mixed-errors.html](../../src/test/resources/member3/invalid/mixed-errors.html) checks continued analysis and ordered locations.
- [products.ast.txt](../../src/test/resources/member3/expected/products.ast.txt) is the reviewed 100-node printer snapshot. The test normalizes CRLF before full comparison, preserving indentation and ordering.

CSS tests also reuse [basic.css](../../src/test/resources/css/valid/basic.css), [core-features.css](../../src/test/resources/css/valid/core-features.css), [unknown-character.css](../../src/test/resources/css/invalid/unknown-character.css), [missing-colon.css](../../src/test/resources/css/invalid/missing-colon.css) and [missing-brace.css](../../src/test/resources/css/invalid/missing-brace.css).

[Checks](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) uses explicit `check`, `equal`, typed `child` and `immutable` checks. `verifyTree` walks identities, names and lines. `run` requires a check count increase. Failures raise `AssertionError` without requiring `-ea`. In Phase 8 an isolated change of the expected node count from 100 to 999 produced runner exit 1 and no success summary. This historical negative check is separate from tests expecting invalid syntax.

The earlier parser regression baseline was 85 expected outcomes out of 85 across [HTML](../../src/main/java/HtmlParserTest.java) (2), [Thymeleaf](../../src/main/java/ThymeleafTest.java) (75) and [CSS fixtures](../../src/test/resources/css) (8, including expected rejections). These are separate from the 18 permanent methods.

## Limits to keep visible

- HTML is a grammar subset. Blank-only text may disappear even between inline elements. Comments are skipped by the visitor. A slash can be part of an unquoted value immediately before `>`. Quote values or separate `/>` with whitespace.
- Raw mode recognizes a literal closing boundary even inside a CSS string or comment. Recognizing raw text alone says nothing about CSS validity. Inline `style` and external links remain ordinary attributes.
- Only `th:` triggers dispatch. No `data-th-` alias or HTML entity decoding is provided. The fallback expression rule does not validate processor names. `OTHER` can turn unexpected characters into parser diagnostics. No evaluation or variable lookup occurs.
- CSS supports the listed rule subset. At-rules such as `@media` are outside it. A comment alone can count as descendant spacing. Property semantics and browser rendering are outside this pass.
- The tree preserves selected source slices and structure. It cannot reconstruct all formatting. Standalone HTML traversal and the integrated analyzer have different validation responsibilities.
