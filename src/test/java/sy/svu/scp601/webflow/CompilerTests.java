package sy.svu.scp601.webflow;

import sy.svu.scp601.webflow.ast.Ast;
import sy.svu.scp601.webflow.symbol.FieldSymbol;
import sy.svu.scp601.webflow.symbol.PageSymbol;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class CompilerTests {
    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        testAssignmentLogin();
        testMissingSemicolon();
        testUnknownFunction();
        testCycle();
        testFirstParentWins();
        testRolesAgreement();
        testSheetExample();
        testDanglingElse();
        testLexicalError();
        testPasswordRules();
        testLogoutTarget();
        testSafeArithmetic();
        testGeneratedLoginPhp();
        testGeneratedRolesPhp();
        if (failed > 0) {
            System.err.println(failed + " failed, " + passed + " passed");
            for (String failure : failures) {
                System.err.println(failure);
            }
            System.exit(1);
        }
        System.out.println(passed + " tests passed");
    }

    private static void testAssignmentLogin() throws Exception {
        Compiler.Result result = compileFile("examples/login.wf", "build/test-out/login");
        check("login compiles", result.ok());
        String html = Files.readString(Path.of("build/test-out/login/p1.html"));
        check("html uses quoted pass name", html.contains("name=\"pass\"") && !html.contains("name= pass"));
        String php = Files.readString(Path.of("build/test-out/login/c1.php"));
        check("controller calls valid", php.contains("webflow_valid("));
        check("flash is stored", php.contains("webflow_flash('Invalid login')"));
        String index = Files.readString(Path.of("build/test-out/login/index.php"));
        check("index redirects to start page", index.contains("header('Location: p1.php')"));
    }

    private static void testMissingSemicolon() throws Exception {
        String source = """
                start p1
                page p1 { }
                controller c1 controls p1 {
                  go p1
                }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/bad"), false);
        check("missing semicolon is a syntax error", result.errors.hasErrors());
    }

    private static void testUnknownFunction() throws Exception {
        String source = """
                start p1
                page p1 { in: field(name); }
                controller c1 controls p1 {
                  if (login(name)) { go p1; }
                }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/fn"), false);
        check("unknown function is rejected", messageContains(result, "unknown built-in function"));
    }

    private static void testCycle() throws Exception {
        String source = """
                start a
                page a extends b { }
                page b extends a { }
                controller c controls a { go b; }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/cycle"), false);
        check("inheritance cycle is rejected", messageContains(result, "inheritance cycle"));
    }

    private static void testFirstParentWins() throws Exception {
        String source = """
                start child
                page left { data title = "Left"; }
                page right { data title = "Right"; }
                page child extends left, right { out: text(title); }
                controller c controls child { set title = "Child"; go child; }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/inherit"), false);
        check("first parent program compiles", result.ok());
        PageSymbol child = result.symbols.pages.get("child");
        FieldSymbol title = child.resolvedFields.get("title");
        check("first parent owns conflicting field", "left".equals(title.ownerPage));
    }

    private static void testRolesAgreement() throws Exception {
        String source = """
                start login
                role admin { allow secret; }
                page login { in: field(name); }
                page secret header "Secret" { out: text("hidden"); }
                controller c controls login { set role = "admin"; go secret; }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/roles-bad"), false);
        check("role and page must agree", messageContains(result, "does not declare that role"));
    }

    // the example from the assignment sheet: no start, "Controller", if without braces
    private static void testSheetExample() throws Exception {
        Compiler.Result result = compileFile("examples/assignment.wf", "build/test-out/sheet");
        check("sheet example compiles", result.ok());
        check("first page is the start page", "p1".equals(result.symbols.startPage));
        String php = Files.readString(Path.of("build/test-out/sheet/c1.php"));
        check("if without braces still makes if/else", php.contains("webflow_go('p2.php');") && php.contains("} else {"));
    }

    // dangling else: the else goes with the nearest if
    private static void testDanglingElse() throws Exception {
        String source = """
                page p1 { in: field(a); in: field(b); }
                page p2 { }
                controller c controls p1 {
                  if (empty(a)) if (empty(b)) go p1; else go p2;
                }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/dangling"), false);
        check("dangling else compiles", result.ok());
        Ast.IfStmt outer = (Ast.IfStmt) result.program.controllers.get(0).body.get(0);
        Ast.IfStmt inner = (Ast.IfStmt) outer.thenBody.get(0);
        check("else belongs to inner if", outer.elseBody.isEmpty() && inner.elseBody.size() == 1);
    }

    private static void testLexicalError() throws Exception {
        String source = """
                page p1 { out: text("hi"); }
                controller c controls p1 { go p1; # }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/lex"), false);
        boolean lexical = false;
        for (var error : result.errors.getErrors()) {
            if ("Lexical".equals(error.phase)) {
                lexical = true;
            }
        }
        check("bad character is a lexical error", lexical);
    }

    private static void testGeneratedLoginPhp() throws Exception {
        Path dir = Path.of("build/test-out/login-run");
        Compiler.Result result = compileFile("examples/login.wf", dir.toString());
        check("login run compiles", result.ok());
        try (PhpServer server = PhpServer.start(dir)) {
            String denied = server.post("c1.php", "name=&pass=");
            check("empty login shows flash", denied.contains("Invalid login"));
            String home = server.post("c1.php", "name=Ali&pass=secret");
            check("valid login reaches home", home.contains("Welcome") && home.contains("Ali"));
        }
    }

    private static void testGeneratedRolesPhp() throws Exception {
        Path dir = Path.of("build/test-out/roles-run");
        Compiler.Result result = compileFile("examples/roles.wf", dir.toString());
        check("roles example compiles", result.ok());
        try (PhpServer server = PhpServer.start(dir)) {
            String denied = server.get("adminHome.php");
            check("protected page denies guest", denied.contains("Access denied"));
            String admin = server.post("auth.php", "name=admin&pass=admin123");
            check("admin role opens admin page", admin.contains("Admin area"));
            // logout must really end the session: the admin page is closed again
            String afterLogout = server.get("logout.php?to=login");
            check("logout returns to login", afterLogout.contains("<h1>Login</h1>"));
            String again = server.get("adminHome.php");
            check("admin page is closed after logout", again.contains("Access denied") && !again.contains("Admin area"));
            // logout.php only opens our own pages
            String outside = server.get("logout.php?to=http://example.com");
            check("logout ignores an unknown target", outside.contains("<h1>Login</h1>"));
        }
        String auth = Files.readString(dir.resolve("auth.php"));
        check("password is not saved in the session", !auth.contains("webflow_set('pass'") && auth.contains("webflow_post('pass')"));
    }

    private static void testPasswordRules() throws Exception {
        String show = """
                page login { in: field(name); in: password(pass); }
                page home { out: text(pass); }
                controller c controls login { go home; }
                """;
        Compiler.Result shown = new Compiler().compile(show, Path.of("build/test-out/pass-show"), false);
        check("password cannot be shown", messageContains(shown, "cannot be shown"));
        String set = """
                page login { in: password(pass); }
                controller c controls login { set pass = "x"; go login; }
                """;
        Compiler.Result assigned = new Compiler().compile(set, Path.of("build/test-out/pass-set"), false);
        check("password cannot be set", messageContains(assigned, "cannot be set"));
    }

    private static void testLogoutTarget() throws Exception {
        String source = """
                role admin { allow secret; }
                page login { in: field(name); }
                page secret roles admin { logout: secret("Logout"); }
                controller c controls login { go login; }
                """;
        Compiler.Result result = new Compiler().compile(source, Path.of("build/test-out/logout-bad"), false);
        check("logout to a protected page is rejected", messageContains(result, "after logout there is no role"));
    }

    // data without a value starts as '' and a text field can hold any text:
    // arithmetic must not stop PHP with a TypeError
    private static void testSafeArithmetic() throws Exception {
        String source = """
                page counter header "Counter" {
                  in: field(step);
                  data total;
                  out: text(total);
                }
                controller c controls counter {
                  set total = total + step * 2 - 1 / 0;
                  go counter;
                }
                """;
        Path dir = Path.of("build/test-out/arith");
        Compiler.Result result = new Compiler().compile(source, dir, true);
        check("arithmetic program compiles", result.ok());
        try (PhpServer server = PhpServer.start(dir)) {
            String first = server.post("c.php", "step=abc");
            check("text in arithmetic counts as 0", first.contains("<p>0</p>"));
            String second = server.post("c.php", "step=5");
            check("numbers from a form are added", second.contains("<p>10</p>"));
        }
    }

    private static Compiler.Result compileFile(String file, String output) throws Exception {
        return new Compiler().compile(Files.readString(Path.of(file)), Path.of(output), true);
    }

    private static boolean messageContains(Compiler.Result result, String text) {
        return result.errors.getErrors().stream().anyMatch(error -> error.message.contains(text));
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            failures.add("FAIL " + name);
            System.out.println("FAIL " + name);
        }
    }

    private static final class PhpServer implements AutoCloseable {
        private final Process process;
        private final int port;
        private final HttpClient client;

        private PhpServer(Process process, int port) {
            this.process = process;
            this.port = port;
            this.client = HttpClient.newBuilder()
                    .cookieHandler(new CookieManager())
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
        }

        static PhpServer start(Path directory) throws Exception {
            int port = 18080 + (int) (System.nanoTime() % 1000);
            Process process = new ProcessBuilder(
                    "php", "-S", "127.0.0.1:" + port, "-t", directory.toAbsolutePath().toString()
            ).redirectErrorStream(true).start();
            Thread.sleep(900);
            if (!process.isAlive()) {
                String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                throw new IllegalStateException("PHP server failed to start: " + output);
            }
            return new PhpServer(process, port);
        }

        String get(String path) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/" + path)).GET().build();
            return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
        }

        String post(String path, String form) throws Exception {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/" + path))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            return client.send(request, HttpResponse.BodyHandlers.ofString()).body();
        }

        @Override
        public void close() {
            process.destroy();
        }
    }

    @SuppressWarnings("unused")
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
