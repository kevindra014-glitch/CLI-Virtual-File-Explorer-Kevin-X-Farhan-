package vfe;

public class TestRunner {
    private static int passed;
    private static int failed;

    public static void check(String name, boolean condition) {
        check(name, condition,
                condition ? "true" : "false",
                condition ? "true" : "false");
    }

    public static void check(
            String name,
            boolean condition,
            String expected,
            String actual) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name
                    + " | expected: " + expected
                    + " | actual: " + actual);
        }
    }

    private static void runSuite(String name, Runnable suite) {
        try {
            suite.run();
        } catch (RuntimeException exception) {
            check(name + " unexpected exception",
                    false,
                    "suite completes",
                    exception.toString());
        }
    }

    public static void main(String[] args) {
        passed = 0;
        failed = 0;

        runSuite("HashTableTest", HashTableTest::run);
        runSuite("BstTest", BstTest::run);
        runSuite("BTreeTest", BTreeTest::run);
        runSuite("FsGraphTest", FsGraphTest::run);
        runSuite("ShellTest", ShellTest::run);

        if (passed + failed == 0) {
            check("No test checks executed",
                    false,
                    "at least one check",
                    "zero checks");
        }

        System.out.println("Ringkasan: " + passed
                + " PASS, " + failed + " FAIL");

        if (failed > 0) {
            System.exit(1);
        }
    }
}