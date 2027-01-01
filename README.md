# WebFlow

مترجم لغة DSL لتطبيقات الويب، مشروع مقرر المترجمات SCP601.

المشروع ليس موقع ويب جاهزاً. تكتب تطبيقاً بلغة **WebFlow**، والمترجم يقرأه ويتحقق منه ثم يولّد ملفات PHP وHTML. الواجهات التي تظهر في المتصفح هي ناتج الترجمة.

```text
ملف المصدر (.wf)  -->  مترجم Java/ANTLR  -->  تطبيق PHP/HTML  -->  المتصفح
```

## ماذا يفعل المترجم

1. التحليل اللفظي: يقسّم النص إلى رموز مثل `page` و`field` و`valid`.
2. التحليل النحوي: يتأكد أن الجمل تتبع قواعد اللغة.
3. بناء AST: يحوّل البرنامج إلى شجرة تمثل الصفحات والمتحكمات.
4. جدول الرموز والتحليل الدلالي: يتحقق من الصفحات والحقول والانتقالات والأدوار.
5. توليد الكود: ينتج ملفات التطبيق إذا لم توجد أخطاء.

## المتطلبات

- Java 17 أو أحدث
- PHP 8 لتشغيل التطبيق المولَّد
- Gradle Wrapper موجود في المشروع: `gradlew.bat` و`gradle/wrapper/gradle-wrapper.jar` و`gradle-wrapper.properties`

أول تشغيل لـ `gradlew.bat` يحتاج اتصالاً لتنزيل توزيعة Gradle 8.10 إن لم تكن موجودة مسبقاً على الجهاز. بعد ذلك يمكن البناء دون تنزيل Gradle. مكتبة ANTLR نفسها مضمّنة في `libs/` ولا تحتاج تنزيلاً.

## البناء والترجمة والتشغيل

```bat
gradlew.bat jar
java -jar build\libs\webflow.jar examples\login.wf -o generated\login --tokens --ast --symbols
php -S localhost:8080 -t generated\login
```

ثم افتح `http://localhost:8080`.

خيارات المترجم:

- `--tokens`: طباعة الرموز
- `--ast`: طباعة شجرة البرنامج
- `--symbols`: طباعة جدول الرموز

## توصيف اللغة

الشكل العام للبرنامج:

```text
start اسم_صفحة_البداية

page اسم_الصفحة header "العنوان" {
  in: field(اسم_الحقل);
  out: text("نص");
  link: صفحة_أخرى("عنوان الرابط");
}

controller اسم_المتحكم controls اسم_الصفحة {
  if (شرط) {
    go صفحة;
  } else {
    show "رسالة";
    go صفحة;
  }
}
```

قواعد مختصرة:

```text
program: start? roles pages controllers
def_page: 'page' id ('extends' ids)? ('roles' ids)? ('header' string)? '{' body '}'
body: (in | out | link | logout | data)*
in: field | password | textarea | checkbox | radio | select
out: text | heading | image
def_controller: 'controller' id 'controls' id '{' stmt* '}'
stmt: if | go | set | show
if: 'if' '(' expr ')' block ('else' block)?
block: '{' stmt* '}' | stmt
expr: orExpr
orExpr: andExpr ('or' andExpr)*
andExpr: notExpr ('and' notExpr)*
notExpr: 'not'? comparison
```

كل جملة في المتحكم تنتهي بفاصلة منقوطة، مثل `go p2;` و`show "Invalid login";`.

`start` اختياري: بدونه تكون أول صفحة هي البداية. جسم `if` يمكن أن يكون جملة واحدة بلا أقواس كما في مثال التكليف (`if (valid(name, pass)) go p2;`)، و`else` يتبع أقرب `if`. المثال الحرفي من الورقة في `examples/assignment.wf`.

### التعبيرات و`and` / `or`

`and` و`or` جزء من قواعد التعبير، وليسا دالتين مدمجتين. الأولوية:

1. `not`
2. المقارنات والعمليات الحسابية
3. `and`
4. `or`

لذلك:

```text
equals(name, "admin") and equals(pass, "admin123")
```

تُحسب كـ `(equals(...) and equals(...))`. يمكن استخدام الأقواس للتوضيح. `and` أقوى من `or`.

الدوال المدمجة فقط:

- `valid(a, b)`: الحقلان غير فارغين
- `empty(x)`: القيمة فارغة
- `equals(a, b)`: مساواة نصية

`show` تحفظ الرسالة في الجلسة، و`go` ينقل إلى الصفحة التالية التي تعرض الرسالة.

### `field` و`password`

`password` عنصر إدخال مستقل في القواعد:

```text
in: field | password | textarea | checkbox | radio | select
```

- `in: field(pass);` يولّد `<input type="text" name="pass">`
- `in: password(pass);` يولّد `<input type="password" name="pass">`

مثال التكليف استخدم `field(pass)`. مثالنا يستخدم `password(pass)` حتى لا تظهر كلمة المرور. إذا كُتب `field(pass)` يبقى الحقل نصياً ظاهراً، والاسم يبقى `pass`.

## قواعد الوراثة

`extends` يسمح بأب واحد أو أكثر، كما في `board extends shell, home`.

القواعد المعتمدة:

1. علاقة الصفحات رسم موجّه بلا حلقات DAG. أي دورة مثل `a extends b` و`b extends a` خطأ دلالي.
2. الحقول تُدمج بهذا الترتيب: الآباء من اليسار إلى اليمين، ثم حقول الابن.
3. عند تعارض اسم الحقل بين أبوين: **الأب الأول يفوز**. إذا عرّف `shell` و`home` كلاهما `data x`، تفوز قيمة/تعريف `shell` ما لم يعد الابن تعريف `x`.
4. عناصر `out` و`link` لا يستبدل أحدها الآخر. تُدمج مخرجات الآباء ثم مخرجات الابن. إذا عرض `shell` النص `a` وعرض `home` النص `b`، تظهر الصفحتان معاً في الابن، كل عنصر مرة واحدة حتى مع الوراثة المعيّنة.
5. تعريف الابن يتقدم على الآباء إذا أعاد تعريف الحقل نفسه.

في `examples/portal.wf`:

```text
page shell header "Portal" {
  out: heading("Campus Portal");
  data visits = 0;
}

page home extends shell {
  in: field(student);
  out: text("Enter your name");
}

page board extends shell, home header "Board" {
  out: text(student);
  out: text(visits);
}
```

`visits` متاح في `board` لأن `shell` أب مباشر لـ `board`، وأيضاً لأن `home` يرث `shell`. `student` متاح لأن `home` أب لـ `board`.

## الجلسة و`set` و`role`

كل قيم الصفحات عامة على مستوى التطبيق، وتُحفظ في الجلسة:

- `set x = ...` يكتب `$_SESSION['x']`
- **كلمة المرور استثناء:** حقل `password` لا يُحفظ في الجلسة أبداً، والمتحكم يقرؤه من `$_POST` في الطلب نفسه (`webflow_post`). عرضه بـ `out: text(pass)` أو تغييره بـ `set pass = ...` خطأ دلالي
- عند `set role = ...` يتغير معرّف الجلسة (`session_regenerate_id`) لمنع تثبيت الجلسة
- العمليات `+ - * /` تعمل على الأعداد فقط: أي قيمة غير رقمية تُعد 0، والقسمة على صفر تعطي 0، حتى لا يتوقف PHP 8 بخطأ TypeError
- حقول `in` بعد الإرسال تُحفظ أيضاً في `$_SESSION`
- `data` تُزرع في `$_SESSION` عند أول دخول
- `role` ليست حقلاً داخل صفحة معيّنة. هي حالة جلسة عامة: `$_SESSION['role']`

لذلك ينتقل الدور من صفحة إلى أخرى حتى لو اختلفت الصفحات. التدفق في `examples/roles.wf`:

```text
login.php  -->  auth.php  -->  set role = "admin"  -->  go adminHome  -->  adminHome.php يفحص الدور
```

المصدر الكامل:

```text
start login

role admin {
  allow adminHome;
}

role user {
  allow userHome;
}

page login header "Login" {
  in: field(name);
  in: password(pass);
}

page adminHome roles admin header "Admin" {
  out: text("Admin area");
  out: text(name);
  logout: login("Logout");
}

page userHome roles user header "User" {
  out: text("User area");
  out: text(name);
  logout: login("Logout");
}

controller auth controls login {
  if (equals(name, "admin") and equals(pass, "admin123")) {
    set role = "admin";
    go adminHome;
  } else {
    if (equals(name, "user") and equals(pass, "user123")) {
      set role = "user";
      go userHome;
    } else {
      show "Invalid login";
      go login;
    }
  }
}
```

`auth.php` ينفّذ `webflow_set('role', 'admin')` ثم التحويل. أعلى `adminHome.php`:

```php
$allowedRoles = ['admin'];
webflow_require_roles($allowedRoles, 'login.php');
```

يمكن أيضاً الفحص بدور واحد عبر `webflow_require_role('admin', 'login.php')`.

## `out: text(name)` من أين يأتي `name`؟

في `examples/login.wf` الحقل `name` معرّف في `p1`، و`p2` لا ترث من `p1`. القيمة تصل كالتالي:

1. `c1.php` يقرأ `$_POST['name']` ويحفظها في `$_SESSION['name']`
2. `go p2` يحوّل إلى `p2.php`
3. `p2.php` تعرض `webflow_val('name')`

القاعدة الدلالية المعتمدة: `out: text(id)` مسموح إذا كان `id` هو `role`، أو ظهر كحقل `in` أو `data` في الصفحة الحالية أو آبائها، أو ظهر كحقل `in` أو `data` في أي صفحة أخرى من البرنامج. بهذا يبقى الفحص صارماً، ويُرفض اسم لم يُعرَّف في أي صفحة. العرض نفسه دائماً من الجلسة العامة.

متحولات المتحكم أضيق: يجب أن تكون ظاهرة في الصفحة التي يسيطر عليها المتحكم أو آبائها، أو تكون `role`.

## مثال المصدر: تسجيل الدخول

الملف `examples/login.wf`:

```text
start p1

page p1 header "Login" {
  in: field(name);
  in: password(pass);
}

page p2 header "Home" {
  out: text("Welcome");
  out: text(name);
  link: p1("Logout");
}

controller c1 controls p1 {
  if (valid(name, pass)) {
    go p2;
  } else {
    show "Invalid login";
    go p1;
  }
}
```

## المخرجات المتولدة

بعد ترجمة `examples/login.wf` يظهر المجلد `generated/login`:

| الملف | دوره |
| --- | --- |
| `index.php` | يحوّل إلى صفحة البداية `p1.php` وليس إلى `p1.html` |
| `p1.php` | النسخة الفعلية: جلسة، نموذج، ورسالة الخطأ |
| `p1.html` | نسخة ثابتة للعرض والتوثيق، بلا PHP وبلا رسالة جلسة |
| `c1.php` | المتحكم: يقرأ الإدخال ويقرر الانتقال |
| `p2.php` | صفحة الترحيب وعرض الاسم |
| `helpers.php` | الجلسة والدوال المدمجة والرسائل |
| `style.css` | تنسيق الصفحات |

التكليف يطلب ملفات `.html` و`.php`. لذلك تُولَّد `p1.html` كنسخة ثابتة مطابقة لفكرة المثال، بينما التشغيل الفعلي يتم عبر `p1.php` لأن الرسائل والجلسة تحتاج PHP.

`index.php`:

```php
<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
header('Location: p1.php');
exit;
```

جزء من `p1.php`:

```php
<form action="c1.php" method="post">
<label>name<br><input type="text" name="name"></label>
<label>pass<br><input type="password" name="pass"></label>
<button type="submit">Send</button>
</form>
```

في ملف التكليف ظهر الحقل بالشكل `name= pass`. التوليد يصححه إلى `name="pass"`.

`c1.php`:

```php
if (webflow_valid(webflow_val('name'), webflow_val('pass'))) {
    webflow_go('p2.php');
} else {
    webflow_flash('Invalid login');
    webflow_go('p1.php');
}
```

`webflow_go` تنفّذ التحويل ثم `exit`، لذلك لا يستمر المتحكم بعد `show` و`go`.

جزء من `p2.php`:

```php
<h1>Home</h1>
<p>Welcome</p>
<p><?= htmlspecialchars((string) webflow_val('name'), ENT_QUOTES, 'UTF-8') ?></p>
<a href="p1.php">Logout</a>
```

## `helpers.php`

`webflow_boot()` تبدأ الجلسة وتهيّئ القيم المشتركة:

```php
function webflow_boot(): void {
    if (session_status() !== PHP_SESSION_ACTIVE) {
        session_start();
    }
    if (!array_key_exists('flash', $_SESSION)) {
        $_SESSION['flash'] = '';
    }
    if (!array_key_exists('role', $_SESSION)) {
        $_SESSION['role'] = null;
    }
    if (!headers_sent()) {
        header('Content-Type: text/html; charset=UTF-8');
    }
}
```

`webflow_go()`:

```php
function webflow_go(string $page): void {
    header('Location: ' . $page);
    exit;
}
```

ربط المفاهيم:

| لغة المصدر | الكود المولَّد |
| --- | --- |
| `page p1` مع حقول إدخال | نموذج في `p1.php` يرسل إلى المتحكم |
| `controller c1 controls p1` | الملف `c1.php` |
| `valid(name, pass)` | `webflow_valid(...)` |
| `set role = "admin"` | `$_SESSION['role'] = 'admin'` |
| `show "Invalid login"` | `$_SESSION['flash']` |
| `go p2` | `header('Location: p2.php')` ثم `exit` |
| `out: text(name)` | عرض القيمة المحفوظة في الجلسة |
| `roles admin` | `webflow_require_roles(...)` أعلى الصفحة |

## تجربة الواجهات

مثال الدخول `generated/login`:

- أرسل الحقلين فارغين: تظهر `Invalid login`
- أدخل أي اسم وأي كلمة مرور غير فارغين: تظهر صفحة `Welcome` مع الاسم

مثال البوابة:

```bat
php -S localhost:8080 -t generated\portal
```

بعد إدخال الاسم تظهر صفحة اللوحة مع الاسم وعدد الزيارات.

مثال الأدوار:

```bat
php -S localhost:8080 -t generated\roles
```

حسابات التجربة:

- `admin` / `admin123`
- `user` / `user123`

إذا فُتحت صفحة المدير بلا تسجيل دخول تظهر `Access denied`.

### الخروج `logout`

`logout: login("Logout");` رابط مثل `link`، لكنه يذهب إلى `logout.php?to=login`. الملف `logout.php` يفرغ الجلسة (ومنها الدور) ويغيّر معرّفها ثم يفتح الصفحة. `to` يقبل أسماء صفحات التطبيق فقط، وأي قيمة أخرى تفتح صفحة البداية. الصفحة الهدف يجب ألا تحتاج دوراً، وإلا فهو خطأ دلالي. الرابط العادي `link: login("Logout")` لا يُخرج المستخدم.

## أمثلة الأخطاء

`go` بلا فاصلة منقوطة خطأ نحوي:

```text
controller c1 controls p1 {
  go p1
}
```

استدعاء دالة غير موجودة خطأ دلالي:

```text
if (login(name)) {
  go p1;
}
```

المترجم يطبع الخطأ مع رقم السطر والعمود.

## الاختبارات

`runTests` مهمة Gradle مخصّصة معرّفة في `build.gradle`، وليست مهمة `test` القياسية. السبب أن الاختبارات مكتوبة كبرنامج Java مستقل يشغّل المترجم وخادم PHP، دون JUnit.

```bat
gradlew.bat runTests
```

المهمة `check` تعتمد أيضاً على `runTests`.

## بنية المشروع

- `src/main/antlr/WebFlow.g4`: قواعد اللغة
- `src/main/java/sy/svu/scp601/webflow`: المترجم
- `examples/`: برامج المصدر
- `generated/`: التطبيقات المولَّدة
- `libs/antlr-4.5.3-complete.jar`: أداة ومكتبة ANTLR
- `gradle/wrapper/`: ملفات Gradle Wrapper
- `report/تقرير_المشروع.md`: التقرير
- `README.md`: هذا الملف
