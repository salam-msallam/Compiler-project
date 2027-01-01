# دليل مناقشة مسؤوليات العضو الثالث

ابدئي بالسؤال الآتي. لو أعطينا البرنامج صفحة تعرض اسم منتج وتلوّنه بالأحمر، كيف يعرف أن `name` خاصية لكائن، وأن `color` خاصية CSS، مع أن الكلمتين واردتان في ملف واحد؟ تتبّعي في هذا الدليل أين يتخذ البرنامج كل قرار، ثم جرّبي شرح المثال من شجرة الطباعة وحدها.

## ١. أين يقع عملنا في المترجم؟

المترجم Compiler يقرأ برنامجًا بلغة مصدر، ويحلّل بنيته ومعناه، وقد ينتج تمثيلًا وسيطًا أو برنامجًا بلغة أخرى. في مشروعنا نعمل في الجزء الأمامي Front End. نقرأ القالب ونبني تمثيلًا منظّمًا يصلح للتحليل اللاحق. عند قراءة `${p.name}` نعرف أن هناك وصولًا إلى خاصية. معرفة وجود المتغيّر `p` أو نوعه تحتاج معلومات من مراحل أخرى.

للفريق أيضًا مدخل Java Spring مستقل. يتولّى الجزء الخاص به فهم الشيفرة والتعليقات التوضيحية مثل annotations. يتيح [العقد المشترك](../SHARED_CONTRACTS.md) جمع نتائج اللغات تحت جذر مشروع واحد دون أن يقرأ محلل HTML ملف Java.

## ٢. من الحروف إلى المعنى البنيوي

| المصطلح | ما الذي يفعله؟ | مثال |
| --- | --- | --- |
| Lexer | يقرأ الأحرف ويحدّد حدود الوحدات المعجمية | يقرأ `th:text` كاسم واحد داخل الوسم |
| Token | يحمل النوع والنص وموضع البداية ومعلومات أخرى | نوعه `NAME` ونصه `th:text` |
| Parser | يطابق تسلسل الرموز مع قواعد النحو | يربط الاسم وعلامة المساواة والقيمة في `attribute` |
| Parse Tree | تعرض القواعد التي طابقت المدخل والرموز التابعة لها | تظهر `attributeValue` وعلامة المساواة |
| AST | تمثّل الأجزاء التي نحتاجها في التحليل التالي | تحمل `AttributeNode` الاسم والقيمة وتضم شجرة التعبير |

تخيّلي أن المطلوب استخراج كل أسماء الخصائص. البحث النصي عن نقطة قد يلتقط جزءًا من رابط أو عدد عشري. في AST نبحث عن `MemberAccessNode` ونقرأ `getProperty()`. هنا تظهر فائدة التجريد. نحذف طبقات نحوية مثل `content` ونحافظ على ما يغيّر المعنى. في `(a + b) * c` تختفي عقدة الأقواس، ويبقى الجمع ابنًا للضرب، فيحفظ ترتيب العمليات.

## ٣. لماذا ثلاثة محلّلات؟

المسافة بين `article` و`p` في المحدد `article p` تدلّ على علاقة نسل. المسافة بين عامل حسابي ومعامله في Thymeleaf يمكن تجاوزها. الفراغ داخل نص HTML قد يكون جزءًا من الكلام. وكذلك قد يكون الرمز `<` بداية وسم أو حرفًا في سلسلة CSS. يحدّد HTML حدود المحتوى، ثم يُمرّر كل جزء إلى قواعد لغته. هكذا نستعمل محلّل CSS نفسه مع ملف خارجي ومع كتلة مضمّنة. مقابل ذلك علينا إعادة مواضع الأخطاء إلى إحداثيات الملف الأصلي.

راجعي [قواعد HTML](../../src/main/antlr4/HtmlCssThymeleafParser.g4) و[قواعد Thymeleaf](../../src/main/antlr4/ThymeleafParser.g4) و[قواعد CSS](../../src/main/antlr4/CssParser.g4). ركّزي أولًا على `document` ومداخل الخصائص و`stylesheet`. تنتهي هذه القواعد بـ `EOF` حتى لا نكتفي بقبول بداية صحيحة وترك بقية المدخل.

## ٤. كيف تتكوّن الشجرة؟

### الوراثة وتعدّد الأشكال

تعرّف [ASTNode](../../src/main/java/com/compiler/ast/ASTNode.java) اسم العقدة ورقم السطر وقائمة الأبناء. تستعمل كل عقدة مصدرية سطرًا يبدأ من 1. يمكن أن تضم قائمة من النوع `ASTNode` عنصرًا ونصًا وعقدة تنسيق. عند استدعاء `child.print(indent + 1)` يختار Java تنفيذ النوع الفعلي للابن. هذا تطبيق مباشر لتعدّد الأشكال Polymorphism.

تحظر `addChild` إضافة `null`، وتُرجع `getChildren()` واجهة قراءة فقط. ما زال بالإمكان البناء عبر `addChild`، لذلك لا نفترض أن الكائن كله ثابت. تتحدّد الأدوار بترتيب الأبناء. يستعمل الزائر هذا الترتيب عند البناء، وتقرأه الدوال المتخصّصة بعد اكتمال العقدة. نعيد استخدام [IdentifierNode](../../src/main/java/com/compiler/ast/IdentifierNode.java) للاسم و[LiteralNode](../../src/main/java/com/compiler/ast/LiteralNode.java) للنص الحرفي، بما فيه علامات الاقتباس عندما تكون جزءًا من الرمز.

### HTML في خمس عقد

تبدأ [TemplateNode](../../src/main/java/com/compiler/ast/template/TemplateNode.java) باسم الملف، وقد يكون أول أبنائها `DoctypeNode`. تضم [ElementNode](../../src/main/java/com/compiler/ast/template/ElementNode.java) خصائص `AttributeNode` قبل المحتوى، ثم عناصر متداخلة أو نصوص `TextNode` بالترتيب. في `<input disabled>` تغيب قيمة الخاصية فتكون `null`. في `value=""` توجد قيمة تتكون من علامتَي الاقتباس. لا نضيف ابنًا فارغًا لتمثيل غياب قيمة.

يميّز `ElementType` بين `NORMAL` مثل `<p>نص</p>` و`SELF_CLOSING` مثل `<img/>` و`VOID` مثل `<img>`. لا يكفي النظر إلى اسم الوسم لاستنتاج الشكل الذي كُتب به.

### Thymeleaf في ثماني عشرة عقدة

يمكن تذكّرها على شكل ست مجموعات وظيفية.

- `VariableExprNode` يغلّف `${p}` و`SelectionExprNode` يغلّف `*{name}` المرتبط بكائن الاختيار. يظل نوع المرجع ظاهرًا حتى إن تشابه الاسم الداخلي.
- في `th:each="p,s : ${products}"` تحتوي [EachNode](../../src/main/java/com/compiler/ast/template/EachNode.java) على اسم العنصر ثم اسم الحالة الاختياري ثم المجموعة. عند غياب `s` تصبح المجموعة الابن الثاني. لذلك نقرأها عبر `getCollection()`.
- `MemberAccessNode` و`MethodCallNode` و`IndexAccessNode` تمثّل الخاصية والاستدعاء والفهرسة. في `items[0]?.name` يكون هدف الوصول الآمن هو نتيجة الفهرسة. تحفظ `isSafe()` الفرق بين `.` و`?.`.
- `UnaryExprNode` و`BinaryExprNode` و`ConditionalExprNode` تحفظ العمليات وترتيب المعاملات. في Elvis مثل `a ?: b` يوجد بديل ولا يوجد فرع نجاح مستقل. في `a ? b` يغيب البديل. اقرئي العامل مع الأبناء.
- `LinkExprNode` تحفظ المسار. في `@{/p/{id}(id=${p.id})}` تمثل `PathVariableNode` موضع الاستبدال، وتمثل `AssignmentNode` ربط الاسم بالتعبير. تُستخدم عقدة الإسناد أيضًا في `th:with`، فيتغير تفسيرها حسب الأب.
- `MessageExprNode` تحفظ مفتاح الرسالة ووسائطها، و`FragmentExprNode` تحدّد القالب أو الجزء ووسائطه. ترتّب `LiteralSubstNode` النصوص والتعابير المتداخلة. تميّز `SpecialRefNode` بين `#lists` و`@bean`، وتصف `TypeExprNode` مرجع نوع أو إنشاء كائن. تمثّل `NoOpNode` الرمز `_` بعقدة ورقية فعلية.

### CSS في سبع عقد

حلّلي ذهنيًا `.card > p { padding: var(--gap, 8px); }`. تحتوي `StylesheetNode` على `CssRuleNode`. يأتي المحدد `CssSelectorNode` قبل التصريح `CssDeclarationNode`. تتعاقب أجزاء `CssSelectorPartNode` من الأنواع `CLASS` و`CHILD` و`TYPE`. أول ابن للتصريح اسم الخاصية، ثم `CssValueNode` لمجموعة القيمة. تحتوي هذه على `CssFunctionNode` باسم `var` ومجموعتي وسائط تفصل بينهما فاصلة. يختلف ذلك عن `padding: 8px 4px` الذي يحتوي مجموعة واحدة من جزأين.

## ٥. من يزور القواعد ومن ينسّق العمل؟

يولّد ANTLR لكل قواعد Parser زائرًا أساسيًا. يختار نوع السياق الدالة المتخصصة عند `visit`. يبني [HtmlAstVisitor](../../src/main/java/com/compiler/visitor/HtmlAstVisitor.java) الأب، ثم يزور أبناء السياق ويضيف النتيجة، فتتكرر العملية حتى الوصول إلى ورقة. يستطيع الزائر إرجاع عقدة واحدة بدل طبقات من القواعد الوسيطة. نستخدم `ASTNode` نوعًا مشتركًا للنتيجة. في حالة الإسنادات المتعددة تستعمل الواجهة `buildAttributeNodes` قائمة حتى لا يضيع أي إسناد.

عند تشغيل زائر HTML وحده تبقى الخاصية بقيمتها الأصلية ويظهر CSS ذي المحتوى غير الفارغ كنص. عند الدخول من [TemplateAnalyzer](../../src/main/java/com/compiler/visitor/TemplateAnalyzer.java) يُنشأ زائر مرتبط بالمنسّق. هذا المقطع من `visitAttribute` يشرح نقطة الربط.

```java
if (analyzer != null && name.regionMatches(true, 0, "th:", 0, 3)) {
    analyzer.analyzeThymeleafAttribute(ctx).forEach(attribute::addChild);
}
```

يفحص الشرط أول ثلاثة أحرف دون حساسية لحالة الأحرف. تحتفظ العقدة بالاسم والقيمة الخام. يحذف المحلّل علامتَي الاقتباس الخارجيتين من نسخة التحليل فقط، ويحافظ على الفراغ والأسطر. ثم يختار المدخل الملائم قبل استدعاء [ThymeleafAstVisitor](../../src/main/java/com/compiler/visitor/ThymeleafAstVisitor.java).

| الخاصية | المدخل | سبب الاختيار |
| --- | --- | --- |
| `th:each` | `eachAttr()` | متغيّر وحالة اختيارية ثم نقطتان ومجموعة |
| `th:with` و`th:attr` | `withAttr()` | إسناد واحد أو عدة إسنادات |
| `th:replace` و`th:insert` و`th:include` | `fragmentAttr()` | مواصفات جزء مباشرة أو داخل `~{...}` |
| بقية أسماء `th:` مثل `th:text` و`th:if` | `exprAttr()` | تعبير واحد كامل |

### كيف نحمي CSS من تقطيع HTML؟

يتنقل [HtmlLexer](../../src/main/antlr4/HtmlCssThymeleafLexer.g4) بين `DEFAULT_MODE` للمحتوى و`TAG_MODE` للوسم و`ATTR_VALUE_MODE` للقيمة. عند قراءة أول اسم يحدّد `readName()` هل هو وسم فتح `style`. لذلك لا تؤدي خاصية اسمها `style` إلى تغيير نمط المحتوى. كما تُصنَّف `link` اسم وسم فارغ عند ورودها أولًا واسم خاصية إذا وردت لاحقًا.

عند `>` لفتح `style` يخرج المحلل من نمط الوسم ويدخل `STYLE_MODE`. تعيد `STYLE_TEXT` النوع المعتاد `TEXT`. يسمح ذلك بوجود `<` في تعليق أو سلسلة. يتحقق `styleEndAhead()` من الاسم وحدوده، فيبقى `</styleX>` نصًا. عند الإغلاق الصحيح تعيد `STYLE_END_OPEN` النوع `TAG_OPEN` وتبدّل النمط مباشرة إلى `TAG_MODE`. إضافة مستوى جديد إلى المكدس هنا كانت ستترك نمطًا زائدًا بعد الإغلاق. أما `<style/>` فيخرج مباشرة.

يستخرج المنسّق محتوى الكتلة من تيار الملف الأصلي. المقطع التالي من `analyzeStyleElement` يستعمل حدّين مشمولين.

```java
int start = endOfOpen.getStopIndex() + 1;
int end = startOfClose.getStartIndex() - 1;
String css = start > end ? "" : htmlSource.getText(Interval.of(start, end));
```

الحرف الأول بعد `>` والأخير قبل `<`. عندما يتجاور الوسمان نحصل على سلسلة فارغة. نبني تيار CSS واحدًا لهذا الجزء ونمرّره إلى المحلل المعجمي وإلى [CssAstVisitor](../../src/main/java/com/compiler/visitor/CssAstVisitor.java). يحتفظ التيار بالفراغات والتعليقات ويتفادى الخلط بين فهارس ANTLR وفهارس UTF-16 في Java عند وجود رموز مثل 😀. نضيف الشجرة بعد خصائص العنصر، دون تكرار المحتوى بعقدة نصية.

## ٦. تتبّع كامل لقالب صغير

هذا المثال من ملف `item.html`. قبل النظر إلى المخرجات، توقعي عدد أبناء الجذر، ومكان كلمة «منتج»، والسطر الذي ستحمله عقدة `name`.

```html
<style>p{color:red}</style>
<p th:text="${p.name}">منتج</p>
```

### الرموز وشجرة التحليل الخارجية

هذه أسماء الرموز بالترتيب ثم مخرجات شجرة HTML. لا يظهر فاصل السطر بين الوسمين كعقدة نصية.

```text
TAG_OPEN NAME TAG_CLOSE TEXT TAG_OPEN TAG_CLOSE_OPEN NAME TAG_CLOSE TAG_OPEN NAME NAME EQUALS DOUBLE_QUOTED_STRING TAG_CLOSE TEXT TAG_OPEN TAG_CLOSE_OPEN NAME TAG_CLOSE EOF
(document (content (element (normalElement (openTag < (tagName style) >) (content p{color:red}) (closeTag < / (tagName style) >)))) (content (element (normalElement (openTag < (tagName p) (attribute th:text = (attributeValue "${p.name}")) >) (content منتج) (closeTag < / (tagName p) >)))) <EOF>)
```

قيمة `th:text` كلها رمز واحد بالنسبة إلى HTML. في هذه اللحظة لا تظهر دلالة النقطة داخل التعبير. كذلك يُقرأ `p{color:red}` دفعة واحدة. يبدأ الزائر بالعنصر الأول ويفوّض محتواه إلى CSS.

```text
IDENT LBRACE IDENT COLON IDENT RBRACE EOF
(stylesheet spacing (cssRule (selectorList (complexSelector (compoundSelector (typeSelector (identifier p))))) spacing { spacing (declarationList (declaration (identifier color) spacing : spacing (value (valueSequence (valueAtom (identifier red))))) spacing spacing) } spacing) <EOF>)
```

يُبنى المحدد أولًا ثم التصريح. لاحظي أن `red` طابقت قاعدة اسم، لذلك تظهر `IdentifierNode`. بعد ذلك يزور HTML العنصر الثاني ويحلّل قيمة الخاصية بمدخل `exprAttr`.

```text
DOLLAR_LBRACE IDENTIFIER DOT IDENTIFIER RBRACE EOF
(exprAttr (expr (variableExpr ${ (expr (expr p) . (word name)) })) <EOF>)
```

الهدف `p` والخاصية `name` ابنان مرتبان لعقدة الوصول. يغلّفهما تعبير المتغيّر الذي يُضاف تحت الخاصية. يظل النص «منتج» ابنًا للعنصر بعد الخاصية، لأن مرحلة التحليل لا تنفّذ الاستبدال.

### الشجرة الموحّدة كما طُبعت

يبدأ [ASTPrinter](../../src/main/java/com/compiler/printer/ASTPrinter.java) باستدعاء `print(root, 0)`، ويتحقق من الجذر ومستوى الإزاحة ثم يفوّض إلى `root.print(initialIndent)`. كل مستوى يضيف مسافتين. هذه نتيجة طباعة المثال.

```text
TemplateNode(fileName=item.html, line=1)
  ElementNode(tagName=style, type=NORMAL, line=1)
    StylesheetNode(fileName=item.html, line=1)
      CssRuleNode(line=1)
        CssSelectorNode(text=p, line=1)
          CssSelectorPartNode(kind=TYPE, text=p, line=1)
            IdentifierNode(name=p, line=1)
        CssDeclarationNode(important=false, line=1)
          IdentifierNode(name=color, line=1)
          CssValueNode(text=red, line=1)
            IdentifierNode(name=red, line=1)
  ElementNode(tagName=p, type=NORMAL, line=2)
    AttributeNode(name=th:text, value="${p.name}", line=2)
      VariableExprNode(line=2)
        MemberAccessNode(safe=false, line=2)
          IdentifierNode(name=p, line=2)
          IdentifierNode(name=name, line=2)
    TextNode(text=منتج, line=2)
```

للجذر ابنان. لا توجد عقدة `EOF` أو `spacing`. ظهر الحرف `p` في ثلاثة أدوار مختلفة بحسب موقعه في الشجرة، فهو محدد CSS واسم وسم واسم متغيّر. هذه نقطة جيدة لشرح قيمة السياق في المناقشة.

## ٧. كيف نعيد الخطأ إلى مكانه الحقيقي؟

احفظي أن السطر يبدأ من 1 والعمود الداخلي في ANTLR يبدأ من 0. نعرض كليهما من 1 للمستخدم. تسجّل عقد AST السطر، أما الخطأ فيسجّل السطر والعمود. تأملي الحساب من مستمع الأخطاء في المنسّق.

```java
int column = charPositionInLine + 1 + (line == 1 ? startColumn : 0);
```

السطر الأصلي يساوي `startLine + line - 1`. في الخصائص ننطلق من رمز القيمة، ونضيف خانة للاقتباس إن وجد. لو بدأ اسم الخاصية في السطر 6 والقيمة في 7 وظهرت الخاصية الداخلية في ثاني أسطر القيمة، تحمل عقدة الاسم الداخلي السطر 8. لا نضيف إزاحة العمود بعد السطر المحلي الأول لأننا تجاوزنا نهاية السطر الأصلي.

في [مثال الخطأ](../../src/test/resources/member3/invalid/invalid-style.html) نقرأ `<style>p{x:@red}</style>`. هناك سبعة أحرف حتى نهاية وسم الفتح، وموضع `@` المحلي يبدأ من 4 بالعد من صفر. إذن العمود المعروض `7 + 4 + 1 = 12`. هذا ما ظهر فعليًا عند التشغيل.

```text
invalid-style.html:1:12 [CSS lexer] <style> at 1:1: token recognition error at: '@'
```

قد يتخطى Lexer الحرف المرفوض ويتابع Parser بنجاح. لذلك نجمع أخطاء المرحلتين. إذا فشل HTML نتوقف قبل زيارة بنيته. إذا كان HTML صالحًا نتابع بقية الخصائص والكتل بعد خطأ داخلي، ونقارن عدد الأخطاء قبل كل عملية وبعدها. كما نفحص توافق اسمي الفتح والإغلاق دون حساسية لحالة الأحرف. في `<p></div>` يمكن أن يطابق الاسمان القاعدة العامة، ويكتشف التحقق الفرق عند اسم الإغلاق.

يقدّم `AnalysisResult` شجرة كاملة عند النجاح، أو قائمة أخطاء مع `Optional.empty()` عند الفشل. لا نمرّر شجرة جزئية إلى من سيحلل الرموز. يختلف فشل قراءة الملف، إذ ينتقل إلى المستدعي عبر `IOException`.

## ٨. كيف نثبت صحة العمل ونسلّمه للفريق؟

يشغّل [السكربت](../../scripts/run-member3-tests.ps1) ثلاث دوال `main` بعد التجميع. تشغيل Maven test وحده لا يستدعيها. الفرق بين 18 طريقة و1429 تحققًا أن الطريقة الواحدة قد تزور مئة عقدة وتفحص الاسم والسطر وهوية كل واحدة وقائمة أبنائها.

- [TemplateIntegrationTest](../../src/test/java/com/compiler/visitor/TemplateIntegrationTest.java) يفحص ترتيب الأبناء والمداخل الأربعة والمواقع والطباعة. قارني [قالب المنتجات](../../src/test/resources/member3/valid/products.html) مع [الشجرة المتوقعة](../../src/test/resources/member3/expected/products.ast.txt) التي تضم 100 عقدة. حتى تغيير الإزاحة يظهر في المقارنة.
- [TemplateErrorTest](../../src/test/java/com/compiler/visitor/TemplateErrorTest.java) يفحص الرفض وموقع الخطأ ومصدره ومنع تسريب الشجرة. يبيّن [ملف الأخطاء المتعددة](../../src/test/resources/member3/invalid/mixed-errors.html) إمكان تسجيل خطأين من CSS وخطأين من Thymeleaf في تحليل واحد.
- [CssAstVisitorTest](../../src/test/java/com/compiler/visitor/CssAstVisitorTest.java) يفحص الملفات الخارجية والمحددات والدوال المتداخلة وإزاحات الأسطر ورفض تيار مختلف. تعتمد الاختبارات على `AssertionError` صريح فلا تحتاج إلى تفعيل `-ea`.

يستطيع برنامج القيادة جمع `TemplateNode` و`StylesheetNode` الخارجية وجذور ملفات Java تحت [ProgramNode](../../src/main/java/com/compiler/ast/ProgramNode.java) ذي السطر 0. تبقى الشجرة المضمّنة داخل عنصرها. يستطيع مسؤول الرموز فحص اسم التكرار ونطاقه، ويستطيع مسؤول العلاقات مقارنة مسار الرابط مع معلومات المتحكّم. هذه أمثلة على الاستهلاك اللاحق. يشرح [دليل التكامل](INTEGRATION_GUIDE.md) تشغيل برنامجين مستقلين دون تعديل `Main.java`.

## ٩. أسئلة متوقعة وإجابات قصيرة

**لماذا لا نأخذ نص Parse Tree ونحلّله مباشرة؟** قد لا يحتوي النص المجمع على الفراغات التي تجاوزها Lexer. المقطع الأصلي يحمي بدايات الأسطر والمسافات ويتيح حساب الإزاحات.

**ماذا يحدث إن كان وسم style فارغًا؟** إذا كان مزدوجًا وصالحًا يحصل على ورقة بلا قواعد. إذا كان ذاتي الإغلاق فلا يوجد مجال نصي لتحليله. وتبقى خاصية `style="..."` قيمة HTML عادية.

**هل يضمن STYLE_MODE صحة CSS؟** يضمن حدود النص وفق القاعدة الحالية فقط. المحلل المستقل يقرر صحة CSS. ظهور الإغلاق الحرفي `</style>` داخل سلسلة CSS ينهي الكتلة أيضًا.

**هل نقبل كل Thymeleaf؟** ندعم ما تعرّفه القواعد. التعرّف يبدأ بـ `th:`، ولا يشمل `data-th-` أو فك كيانات HTML. قبول تعبير مع اسم خاصية جديد لا يثبت وجود معالج له في Thymeleaf.

**هل نضمن حفظ كل الفراغات؟** نحتفظ بالنص غير الفارغ كما ورد. قد تضيع مسافة منفردة بين عنصرين، ونتجاوز التعليقات في شجرة HTML. كذلك قد تبتلع القيمة غير المقتبسة الشرطة المائلة الملاصقة في `/>`. الاقتباس يزيل الالتباس.

**هل ندعم كل CSS؟** تقبل القواعد مجموعات محددات وتصريحات ودوال ضمن النطاق المعرّف. لا تشمل `@media`، وقد يُعامل تعليق منفرد كفاصل نسل. لا نتحقق من ملاءمة القيمة للخاصية.

**هل تؤدي قراءة link إلى فتح الملف؟** يحتفظ HTML بالخصائص فقط. يختار برنامج القيادة الملف الخارجي ويحلّله على حدة.

**كيف أميّز فشلًا صحيحًا في اختبار سلبي من فشل الاختبار نفسه؟** ينجح الاختبار عندما يرفض المحلّل الملف المعيب في المرحلة والموضع المتوقعين. إذا قبل الملف أو أبلغ عن موقع خاطئ يفشل التحقق.

**لماذا نحتفظ بقيمة الخاصية مع شجرة تعبيرها؟** القيمة تحفظ الصياغة وعلامات الاقتباس، والأبناء يوفّرون بنية قابلة للزيارة. يمكن عرض ما كتبه المستخدم واستخراج العلاقات دون إعادة تحليل النص.

## ١٠. نص عرض شفهي قصير

«مسؤوليتي هي تحويل ملفات القوالب والتنسيق إلى شجرة يستطيع بقية الفريق استخدامها. أبدأ بتحليل HTML لأنه يحدّد أين توجد الخاصية وأين تبدأ كتلة التنسيق. إذا وجدت خاصية Thymeleaf أختار قاعدة الدخول المناسبة وأربط ناتجها بالخاصية. وعند وسم style أستخرج الأحرف الأصلية وأبني شجرة CSS تحته. أحافظ على أرقام الأسطر وأصحّح مواضع الأخطاء بعد فصل كل جزء. أعرض هنا مثال المنتج، حيث نرى اسم الخاصية تحت المتغيّر، وقاعدة اللون تحت عنصر التنسيق. أتحقق من النتيجة باختبارات للبنية والطباعة والأخطاء، وأسلّم شجرة كاملة فقط عند النجاح.»

للمراجعة الأخيرة، اختاري عقدة من [المرجع التقني](IMPLEMENTATION.md)، وحدّدي الرمز الذي أعطاها السطر، والأب الذي أضافها، وما الذي يمكن لعضو آخر استنتاجه منها.
