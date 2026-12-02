package tests;

import java.util.*;
import tokenizer.*;
import parser.*;
import expressions.*;
import exceptions.parsingExceptions.ParseException;
import exceptions.evaluationExceptions.EvalException;

/*
    Full test suite for Part 2 (tokenizer + parser + expression trees).

    Run from the project root:
        javac -d out $(find . -name "*.java") && java -cp out parsertests.ParserTest

    Four kinds of check:
        tree(latex, expected)    the tree must print exactly like this
        value(latex, expected)   eval() must give this number (to 6 decimals)
        error(latex [, col])     must throw a ParseException (at this column, if given). Any other exception is a CRASH
        same(a, b)               two spellings must give the identical tree

    The last section, DECIDE, is not pass/fail. Those inputs have no single right answer yet:
    it prints what the parser does today so you can choose on purpose.
*/
public class ParserTest {
    static int passed = 0, failed = 0;

    // Every eval check uses these values
    static final Map<String, Double> V = new HashMap<>();
    static {
        V.put("x", 2.0);  V.put("y", 3.0);  V.put("z", 1.0);
        V.put("a", 8.0);  V.put("b", 2.0);  V.put("c", 2.0);  V.put("k", 4.0);  V.put("r", 1.0);
        V.put("g", 9.81); V.put("L", 1.0);  V.put("theta", 1.0); V.put("gamma", 0.2);
        V.put("theta'", 0.03); V.put("x'", 0.5); V.put("x''", -1.0);
        V.put("omega_0", 3.0); V.put("rho", 28.0); V.put("sigma", 10.0); V.put("x_1", 5.0); V.put("k_12", 7.0);
    }

    // ---------------------------------------------------------------- helpers

    static Node parse(String latex) {
        return new Parser(Tokenizer.tokenize(latex)).parse();
    }

    static void tree(String latex, String expected) {
        try {
            String got = parse(latex).tree();
            report(got.equals(expected), latex, "tree " + expected, got);
        } catch (RuntimeException e) {
            report(false, latex, "tree " + expected, describe(e));
        }
    }

    static void value(String latex, double expected) {
        try {
            double got = parse(latex).eval(V);
            boolean ok = (Double.isNaN(expected) && Double.isNaN(got))
                      || (Double.isInfinite(expected) && got == expected)
                      || Math.abs(got - expected) < 1e-6;
            report(ok, latex, "value " + fmt(expected), fmt(got));
        } catch (RuntimeException e) {
            report(false, latex, "value " + fmt(expected), describe(e));
        }
    }

    static void error(String latex) { error(latex, -1); }

    static void error(String latex, int col) {
        String want = col == -1 ? "a ParseException" : "a ParseException at col " + col;
        try {
            String got = parse(latex).tree();
            report(false, latex, want, "no error, tree " + got);
        } catch (ParseException e) {
            boolean ok = col == -1 || e.getCol() == col;
            report(ok, latex, want, "col " + e.getCol() + ": " + e.getMessage());
        } catch (RuntimeException e) {
            report(false, latex, want, "CRASH " + describe(e));
        } catch (StackOverflowError e) {
            report(false, latex, want, "CRASH StackOverflowError (too deep)");
        }
    }

    // Parses fine, but eval must throw EvalException (e.g. a variable with no value)
    static void evalError(String latex) {
        try {
            Node n = parse(latex);
            double got = n.eval(V);
            report(false, latex, "an EvalException", "no error, value " + fmt(got));
        } catch (EvalException e) {
            report(true, latex, "an EvalException", e.getMessage());
        } catch (RuntimeException e) {
            report(false, latex, "an EvalException", describe(e));
        }
    }

    static void same(String a, String b) {
        String label = a + "  ==  " + b;
        try {
            String ta = parse(a).tree(), tb = parse(b).tree();
            report(ta.equals(tb), label, "same tree", ta.equals(tb) ? ta : ta + "  vs  " + tb);
        } catch (RuntimeException e) {
            report(false, label, "same tree", describe(e));
        }
    }

    // Not pass/fail: shows today's behaviour for an open design question
    static void decide(String latex, String question) {
        String now;
        try {
            Node n = parse(latex);
            now = n.tree();
            try { now += "  = " + fmt(n.eval(V)); } catch (RuntimeException ignored) { }
        } catch (RuntimeException e) {
            now = describe(e);
        }
        System.out.printf("DECIDE  %-34s now: %s%n        %-34s %s%n", show(latex), cut(now), "", question);
    }

    static void report(boolean ok, String label, String expected, String got) {
        if (ok) passed++; else failed++;
        System.out.printf("%s  %-34s %s%n", ok ? "PASS" : "FAIL", show(label), cut(ok ? got : "expected " + expected + ", got " + got));
    }

    // Keeps long inputs on one readable line and makes tabs/newlines visible
    static String show(String s) {
        s = s.replace("\t", "\\t").replace("\n", "\\n");
        return s.length() > 34 ? s.substring(0, 31) + "..." : s;
    }

    static void section(String name) { System.out.println("\n--- " + name); }

    static String describe(RuntimeException e) {
        String col = e instanceof ParseException p ? " (col " + p.getCol() + ")" : "";
        return e.getClass().getSimpleName() + col + ": " + e.getMessage();
    }

    // Keeps a result to one screen line
    static String cut(String s) { return s.length() > 150 ? s.substring(0, 147) + "..." : s; }

    static String fmt(double d) { return String.format(Locale.ROOT, "%.6f", d); }

    // Builds random inputs from LaTeX pieces. Two rules must hold for every one of them:
    //   1. it either parses or throws a ParseException (anything else is a crash)
    //   2. if s parses, then (s) parses to the exact same tree
    static void fuzz(int runs) {
        String[] pieces = {"x", "y", "2", ".5", "9.81", "\\theta", "\\omega_0", "x_1", "'", "+", "-", "*", "/", "^",
                           "(", ")", "{", "}", "\\frac", "\\sqrt", "\\sin", "\\cos", "\\dot", "\\ddot", "\\pi",
                           "\\cdot", " ", "\\left(", "\\right)", "\\,", "_", "k_{12}"};
        Random random = new Random(42);
        int crashes = 0, mismatches = 0;
        String firstCrash = null, firstMismatch = null;
        for (int run = 0; run < runs; run++) {
            StringBuilder sb = new StringBuilder();
            int n = 1 + random.nextInt(8);
            for (int i = 0; i < n; i++) sb.append(pieces[random.nextInt(pieces.length)]);
            String s = sb.toString();
            String t;
            try {
                t = parse(s).tree();
            } catch (ParseException e) {
                continue;
            } catch (RuntimeException | StackOverflowError e) {
                crashes++;
                if (firstCrash == null) firstCrash = s + "  ->  " + e.getClass().getSimpleName();
                continue;
            }
            try {
                String wrapped = parse("(" + s + ")").tree();
                if (!wrapped.equals(t)) { mismatches++; if (firstMismatch == null) firstMismatch = s + "  ->  " + t + "  but (s) ->  " + wrapped; }
            } catch (RuntimeException | StackOverflowError e) {
                mismatches++;
                if (firstMismatch == null) firstMismatch = s + "  ->  " + t + "  but (s) ->  " + e.getClass().getSimpleName() + ": " + e.getMessage();
            }
        }
        report(crashes == 0, "never crashes", "0 crashes", crashes + " crashes" + (firstCrash == null ? "" : ", first: " + firstCrash));
        report(mismatches == 0, "(s) gives the same tree as s", "0 mismatches", mismatches + " mismatches" + (firstMismatch == null ? "" : ", first: " + firstMismatch));
    }

    // ---------------------------------------------------------------- tests

    public static void main(String[] args) {

        section("1. Numbers");
        tree("7", "7");
        tree("9.81", "9.81");
        tree(".5", ".5");
        value(".5", 0.5);
        value("007", 7);
        value("2.", 2);
        value("0.000001", 0.000001);
        value("12345678901234", 12345678901234.0);
        error("1.2.3", 4);
        error("1..2");
        error(".", 1);

        section("2. Names, subscripts, Greek letters");
        tree("x", "x");
        tree("x_1", "x_1");
        tree("k_{12}", "k_12");
        tree("k_{1 2}", "k_12");
        tree("x_a", "x_a");
        tree("\\theta", "theta");
        tree("\\Omega", "Omega");
        tree("\\omega_0", "omega_0");
        tree("\\omega_{12}", "omega_12");
        value("x_1", 5);
        value("k_{12}", 7);
        error("x_", 2);
        error("x_{}");
        error("k_{12", 3);
        error("x_+");
        error("\\pi_0");          // only Greek letters can carry subscripts

        section("3. Primes and derivative notation");
        tree("x'", "x'");
        tree("x''", "x''");
        tree("x'''", "x'''");
        tree("\\theta'", "theta'");
        tree("\\omega_0'", "omega_0'");
        tree("x_1'", "x_1'");
        tree("\\dot x", "x'");
        tree("\\dot{x}", "x'");
        tree("\\ddot x", "x''");
        tree("\\ddot{x}", "x''");
        tree("\\dot\\theta", "theta'");
        tree("\\dot{\\theta}", "theta'");
        tree("\\dot x_1", "x_1'");
        tree("\\dot\\omega_0", "omega_0'");
        tree("x'y", "(* x' y)");
        tree("2x'", "(* 2 x')");
        tree("\\gamma\\dot\\theta", "(* gamma theta')");
        tree("\\dot{x}y", "(* x' y)");
        same("\\dot\\theta", "\\theta'");
        same("\\ddot x", "x''");
        tree("\\ddot{x}'", "x'''");     // dots and primes add up: 2 + 1
        tree("\\dot x'", "x''");         // 1 + 1
        tree("\\dot\\theta''", "theta'''");
        value("x'", 0.5);
        value("x''", -1);
        error("'");
        error("x(')");
        error("\\dot");
        error("\\dot 5");
        error("\\dot{}");
        error("\\dot{x+y}");
        error("\\dot(x)");
        error("\\ddot 2");

        section("4. Constants");
        tree("\\pi", "pi");
        value("\\pi", Math.PI);
        value("2\\pi", 2 * Math.PI);
        value("2\\pi r", 2 * Math.PI);
        value("\\pi r^2", Math.PI);
        value("\\frac{\\pi}{2}", Math.PI / 2);
        value("\\sin\\pi", Math.sin(Math.PI));

        section("5. Operators, precedence, associativity");
        tree("5-2+x", "(+ (- 5 2) x)");
        tree("a-b-c", "(- (- a b) c)");
        tree("a/b/c", "(/ (/ a b) c)");
        tree("a/b*c", "(* (/ a b) c)");
        tree("a*b/c", "(/ (* a b) c)");
        tree("5-2*x+3", "(+ (- 5 (* 2 x)) 3)");
        tree("2^3^2", "(^ 2 (^ 3 2))");
        tree("2^{3^2}-2^{-1}", "(- (^ 2 (^ 3 2)) (^ 2 (neg 1)))");
        tree("(2^3)^2", "(^ (^ 2 3) 2)");
        value("2^3^2", 512);
        value("(2^3)^2", 64);
        value("a-b-c", 4);
        value("a/b/c", 2);
        value("1-2+3", 2);
        value("2*3+4*5", 26);
        value("2+3*4^2", 50);

        section("6. Unary minus");
        tree("-x", "(neg x)");
        tree("-x^2", "(neg (^ x 2))");
        value("-x^2", -4);
        value("-2^2", -4);
        value("(-2)^2", 4);
        tree("a*-b", "(* a (neg b))");
        tree("x+-y", "(+ x (neg y))");
        tree("x--y", "(- x (neg y))");
        tree("--x", "(neg (neg x))");
        tree("x^-1", "(^ x (neg 1))");
        tree("x^{-1}", "(^ x (neg 1))");
        value("x^-1", 0.5);
        value("2^-x^2", Math.pow(2, -4));
        value("-(-x)", 2);
        value("x/-y", 2.0 / -3.0);
        error("x-", 2);
        error("-");
        error("x*+y");

        section("7. Multiplication spellings");
        same("a*b", "a\\cdot b");
        same("a*b", "a\\times b");
        same("a*b", "ab");
        same("a*b", "a b");
        value("2\\cdot3", 6);
        value("2\\times3", 6);
        error("a\\cdot");
        error("\\times b");

        section("8. Implicit multiplication");
        tree("2x", "(* 2 x)");
        tree("2xy", "(* (* 2 x) y)");
        tree("xy", "(* x y)");
        tree("ab^2", "(* a (^ b 2))");
        tree("x^2y", "(* (^ x 2) y)");
        tree("2(x+1)", "(* 2 (+ x 1))");
        tree("(x+1)(x-1)", "(* (+ x 1) (- x 1))");
        tree("x(\\rho-z)-y", "(- (* x (- rho z)) y)");
        tree("\\sigma(y-x)", "(* sigma (- y x))");
        tree("\\sigma\\rho", "(* sigma rho)");
        tree("2\\sin x", "(* 2 (sin x))");
        tree("x\\sin x", "(* x (sin x))");
        tree("\\sin x\\cos x", "(* (sin x) (cos x))");
        tree("\\omega_0^2x", "(* (^ omega_0 2) x)");
        tree("\\frac{g}{L}\\sin\\theta", "(* (/ g L) (sin theta))");
        tree("\\sqrt{x}y", "(* (sqrt x) y)");
        value("2(x+1)", 6);
        value("(x+1)(x-1)", 3);
        value("2xy", 12);
        error("x2");             // decided: x2 is not x*2
        error("2 3");            // two numbers side by side
        error("1e5");            // no scientific notation

        section("9. Brackets");
        tree("(x)", "x");
        tree("((x))", "x");
        tree("{x}", "x");
        tree("\\left(x+1\\right)", "(+ x 1)");
        tree("\\left(x\\right)^2", "(^ x 2)");
        tree("(a-b)*c", "(* (- a b) c)");
        tree("((((((((((x))))))))))", "x");
        tree("(x)(y)", "(* x y)");
        same("\\left(x+1\\right)", "(x+1)");
        error("()", 1);
        error("{}");
        error("(()x)");
        error("(x", 1);
        error("x)", 2);
        error("((x)", 1);
        error("(x))");
        error("(x}");
        error("{x)");
        error("({)}");
        error("{(})");
        error(")(");
        error("\\left(x");
        error("\\left[x\\right]");
        error("\\right)");

        section("10. \\frac and \\sqrt");
        tree("\\frac{a}{b}", "(/ a b)");
        tree("\\frac{g+L}{2}", "(/ (+ g L) 2)");
        tree("\\frac{\\frac{1}{2}}{x}", "(/ (/ 1 2) x)");
        tree("\\frac{1}{\\frac{1}{x}}", "(/ 1 (/ 1 x))");
        tree("\\frac{a}{b}\\frac{c}{x}", "(* (/ a b) (/ c x))");
        tree("\\frac{a}{b}^2", "(^ (/ a b) 2)");
        tree("\\frac {a} {b}", "(/ a b)");
        tree("\\frac{1}{2}x", "(* (/ 1 2) x)");
        tree("x\\frac{1}{2}", "(* x (/ 1 2))");
        tree("-\\frac{a}{b}", "(neg (/ a b))");
        tree("\\sqrt{x}", "(sqrt x)");
        tree("\\sqrt{x+1}", "(sqrt (+ x 1))");
        tree("\\sqrt{\\sqrt{x}}", "(sqrt (sqrt x))");
        tree("\\sqrt x", "(sqrt x)");
        value("\\frac{a}{b}^2", 16);
        value("\\frac{1}{2}x", 1);
        value("\\sqrt{a+1}", 3);
        error("\\frac{a}b", 1);
        error("\\frac a b");
        error("\\frac{a}");
        error("\\frac");
        error("\\frac{}{x}");
        error("\\frac{a}{}");
        error("\\sqrt{}");
        error("\\sqrt");
        error("\\sqrt[3]{x}");

        section("11. Functions");
        tree("\\sin x", "(sin x)");
        tree("\\sin(x)", "(sin x)");
        tree("\\sin\\left(x\\right)", "(sin x)");
        tree("\\sin\\theta", "(sin theta)");
        tree("\\sin\\cos x", "(sin (cos x))");
        tree("\\sin(x)\\cos x", "(* (sin x) (cos x))");
        tree("\\sin(x)^2", "(^ (sin x) 2)");
        tree("\\sin(x+y)", "(sin (+ x y))");
        tree("\\exp(-x)", "(exp (neg x))");
        value("\\sin x", Math.sin(2));
        value("\\cos x", Math.cos(2));
        value("\\tan x", Math.tan(2));
        value("\\sec x", 1 / Math.cos(2));
        value("\\csc x", 1 / Math.sin(2));
        value("\\cot x", 1 / Math.tan(2));
        value("\\arcsin(0.5)", Math.asin(0.5));
        value("\\arccos(0.5)", Math.acos(0.5));
        value("\\arctan x", Math.atan(2));
        value("\\sinh x", Math.sinh(2));
        value("\\cosh x", Math.cosh(2));
        value("\\tanh x", Math.tanh(2));
        value("\\exp x", Math.exp(2));
        value("\\ln x", Math.log(2));
        value("\\log(100)", 2);
        value("\\sqrt{a}", Math.sqrt(8));
        value("\\sin(\\pi)^2+\\cos(\\pi)^2", 1);
        error("\\sin");
        error("\\sin()");
        error("\\foo x", 1);
        error("x\\foo", 2);
        error("\\Sin x");

        section("12. Whitespace and spacing commands");
        same("x+y", "  x  +  y  ");
        same("x+y", "x\\,+\\;y");
        same("x+y", "x\\quad+\\qquad y");
        same("x+y", "x\\:+\\!y");
        same("x+y", "x\\ +y");
        error("", 1);
        error("   ");

        section("13. Characters that are never allowed");
        error("ab#", 3);
        error("x$", 2);
        error("x&y");
        error("x=y");                // '=' belongs to the line classifier, never inside an expression
        error("x,y");
        error("x[1]");
        error("x!");
        error("\\", 1);
        error("x\\");
        error("\\\\x");
        error("x\u00B2");           // a superscript-two character

        section("14. Evaluation edge cases");
        value("\\frac{1}{0}", Double.POSITIVE_INFINITY);
        value("\\frac{-1}{0}", Double.NEGATIVE_INFINITY);
        value("\\sqrt{-1}", Double.NaN);
        value("\\ln(0)", Double.NEGATIVE_INFINITY);
        value("0^0", 1);
        evalError("w");
        evalError("x+w");
        evalError("\\omega");
        evalError("\\dot w");

        section("15. Real equations (right-hand sides)");
        tree("-\\frac{g}{L}\\sin\\theta-\\gamma\\dot\\theta", "(- (* (neg (/ g L)) (sin theta)) (* gamma theta'))");
        value("-\\frac{g}{L}\\sin\\theta-\\gamma\\dot\\theta", -9.81 * Math.sin(1) - 0.2 * 0.03);
        value("\\sigma(y-x)", 10);
        value("x(\\rho-z)-y", 2 * (28 - 1) - 3);
        value("xy-\\frac{8}{3}z", 6 - 8.0 / 3);
        value("-kx", -8);
        value("-\\omega_0^2x", -18);
        value("x'(1-x^2)-x", 0.5 * (1 - 4) - 2);

        section("16. Size and depth");
        StringBuilder big = new StringBuilder("x");
        for (int i = 0; i < 499; i++) big.append("+x");
        long t0 = System.nanoTime();
        value(big.toString(), 1000);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        report(ms < 2000, "500-term sum timing", "under 2000 ms", ms + " ms");

        StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 300; i++) deep.append('(');
        deep.append('x');
        for (int i = 0; i < 300; i++) deep.append(')');
        tree(deep.toString(), "x");

        // The 528-token N-body line: x-acceleration of body 1 from bodies 2..9
        StringBuilder nbody = new StringBuilder();
        Map<String, Double> saved = new HashMap<>(V);
        double expected = 0;
        V.put("G", 1.0); V.put("epsilon", 0.1);
        for (int j = 2; j <= 9; j++) {
            String d = "\\left(%s_1-%s_" + j + "\\right)^{2}";
            nbody.append("-\\frac{G m_").append(j).append("\\left(x_1-x_").append(j).append("\\right)}{\\left(")
                 .append(String.format(d, "x", "x")).append("+").append(String.format(d, "y", "y")).append("+")
                 .append(String.format(d, "z", "z")).append("+\\epsilon^{2}\\right)^{3/2}}");
            V.put("x_" + j, (double) j); V.put("y_" + j, 0.5 * j); V.put("z_" + j, 0.1 * j); V.put("m_" + j, 1.0);
            double dx = 1 - j, dy = 0.5 - 0.5 * j, dz = 0.1 - 0.1 * j;
            expected -= dx / Math.pow(dx * dx + dy * dy + dz * dz + 0.01, 1.5);
        }
        V.put("x_1", 1.0); V.put("y_1", 0.5); V.put("z_1", 0.1);
        value(nbody.toString(), expected);
        V.clear(); V.putAll(saved);

        section("17. Hostile input (what a 'break the parser' contest would try)");
        error("\\dot\\dot x");      // today: silently becomes the variable dot'
        error("\\dot\\sin x");
        error("\\pi'");             // a constant can't have a derivative
        error("{x+y}'");            // a derivative of an expression: not supported (v2)
        error("\\frac{a}{b}'");
        error("\\sin'");
        error("(x)'");
        error("x^^y");
        error("x_1_2");
        error("x'_1");
        error("\\cdot\\cdot");
        error("2 .5");
        error("\\left(x\\right");
        // Size limits: must be a clean error, never a StackOverflowError
        error("(".repeat(5000) + "x" + ")".repeat(5000));
        error("-".repeat(5000) + "x");
        error("\\sin ".repeat(3000) + "x");
        error("x" + "+x".repeat(9999));
        error("x".repeat(20000));
        error("\\frac{1}{".repeat(2000) + "x" + "}".repeat(2000));

        section("18. Fuzz: 20,000 random inputs (same inputs every run)");
        fuzz(20000);

        section("DECIDE: open design questions (not counted)");
        decide("\\sin x^2",  "sin(x^2) like textbooks, or (sin x)^2?");
        decide("\\sin 2x",   "sin(2x) like textbooks, or sin(2)*x?");
        decide("\\sin^2 x",  "common notation for (sin x)^2: support it or reject with a clear message?");
        decide("1/2x",       "1/(2x) or (1/2)x? Desmos reads (1/2)x");
        decide("2x/3y",      "(2x)/(3y) or ((2x)/3)y?");
        decide("\\frac12",   "LaTeX (and the MathLive editor) mean 1/2 here: digits after \\frac are single arguments");
        decide("\\sqrt2x",   "LaTeX means sqrt(2)*x");
        decide("x^23",       "LaTeX means x^2*3; MathLive writes x^{23} when it means x to the 23");
        decide("e^x",        "plain e: Euler's number (Desmos) or a variable?");
        decide("\\e^x",      "\\e is not real LaTeX; MathLive writes \\exponentialE");
        decide("(x+1)2",     "multiply, or reject? Today's error message says 'Not handled yet'");
        decide("x_{+}",      "should a subscript allow any character?");
        decide("\u03B8",     "a typed Unicode letter (here: θ) becomes a name");
        decide("x\t+y",      "a tab (or a pasted newline): skip it like a space?");
        decide("\\varepsilon", "MathLive offers \\varepsilon, \\varphi, \\vartheta, \\ell: support them?");
        decide("\\left|x\\right|", "absolute value bars");
        decide("\\operatorname{sgn}(x)", "how Desmos and MathLive write sgn");
        decide("\\left (x\\right )", "real LaTeX allows a space after \\left / \\right");
        decide("1" + "0".repeat(400), "a number too big for a double becomes Infinity silently");

        System.out.println("\n" + passed + " passed, " + failed + " failed");
    }
}
