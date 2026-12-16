package vfe;

public class ShellTest {
    private static int passed;
    private static int failed;

    public static void run() {
        passed = 0;
        failed = 0;

        runTest("initial state and empty root",
                ShellTest::testInitialStateAndEmptyRoot);
        runTest("mkdir, touch, ls and inorder sorting",
                ShellTest::testMkdirTouchLsAndInorderSorting);
        runTest("cd and path resolution edge cases",
                ShellTest::testCdAndPathResolutionEdgeCases);
        runTest("stat metadata and error handling",
                ShellTest::testStatMetadataAndErrorHandling);
        runTest("BTree range search via find",
                ShellTest::testBTreeRangeSearchViaFindCommand);
        runTest("symlink tree and cycle detection",
                ShellTest::testSymlinkTreeAndCycleDetection);
        runTest("rm synchronization across structures",
                ShellTest::testRmSynchronizationAcrossAllFourStructures);
        runTest("unknown command and malformed arguments",
                ShellTest::testUnknownCommandAndMalformedArguments);

        int total = passed + failed;
        if (total == 0) {
            System.out.println("[FAIL] No test checks executed");
            failed++;
        }

        System.out.println("Ringkasan ShellTest: "
                + passed + " PASS, " + failed + " FAIL");
    }

    private static void runTest(String name, Runnable test) {
        try {
            test.run();
        } catch (Exception exception) {
            System.out.println("[FAIL] " + name
                    + " | unexpected exception: " + exception);
            failed++;
        }
    }

    private static void check(
            String label,
            boolean condition,
            String expected,
            String actual) {
        if (condition) {
            System.out.println("[PASS] " + label);
            passed++;
        } else {
            System.out.println("[FAIL] " + label
                    + " | expected: " + expected
                    + " | actual: " + actual);
            failed++;
        }
    }

    private static void assertContains(
            String label,
            String actual,
            String expectedSub) {
        String normalizedActual = normalizeNewlines(actual);
        String normalizedExpected = normalizeNewlines(expectedSub);

        check(label,
                normalizedActual.contains(normalizedExpected),
                "output contains: " + normalizedExpected,
                String.valueOf(actual));
    }

    private static void assertNotContains(
            String label,
            String actual,
            String unexpectedSub) {
        String normalizedActual = normalizeNewlines(actual);
        String normalizedUnexpected = normalizeNewlines(unexpectedSub);

        check(label,
                !normalizedActual.contains(normalizedUnexpected),
                "output does not contain: " + normalizedUnexpected,
                String.valueOf(actual));
    }

    private static void assertStartsWithError(String label, String actual) {
        String normalized = actual == null ? "" : actual.trim();

        check(label,
                normalized.startsWith("Error:"),
                "output starts with Error:",
                String.valueOf(actual));
    }

    private static void assertBefore(
            String label,
            String actual,
            String first,
            String second) {
        int firstIndex = actual == null ? -1 : actual.indexOf(first);
        int secondIndex = actual == null ? -1 : actual.indexOf(second);

        check(label,
                firstIndex >= 0 && secondIndex >= 0 && firstIndex < secondIndex,
                first + " appears before " + second,
                String.valueOf(actual));
    }

    private static String normalizeNewlines(String text) {
        return text == null
                ? ""
                : text.replace("\r\n", "\n").replace('\r', '\n');
    }

    private static void assertConsistent(String label, Shell shell) {
        check(label,
                shell.checkConsistency(),
                "checkConsistency() returns true",
                Boolean.toString(shell.checkConsistency()));
    }

    private static void testInitialStateAndEmptyRoot() {
        Shell shell = new Shell();

    check("current path awal root",
            "/".equals(shell.getCurrentPath()), "/", shell.getCurrentPath());
    assertConsistent("root kosong konsisten", shell);

    String output = shell.execute("ls");
    check("ls root kosong bukan error",
            output == null || !output.startsWith("Error:"),
            "bukan error", String.valueOf(output));
    assertConsistent("setelah ls root kosong", shell);

    shell.execute("cd ..");
    check("cd .. dari root tetap root",
            "/".equals(shell.getCurrentPath()), "/", shell.getCurrentPath());
    assertConsistent("setelah cd ..", shell);

    shell.execute("cd .");
    check("cd . dari root tetap root",
            "/".equals(shell.getCurrentPath()), "/", shell.getCurrentPath());
    assertConsistent("setelah cd .", shell);
    }

    private static void testMkdirTouchLsAndInorderSorting() {
        Shell shell = new Shell();

    assertCommandSucceeded("mkdir docs", shell, "mkdir docs");
    assertCommandSucceeded("touch z.txt", shell, "touch z.txt --size 120");
    assertCommandSucceeded("touch a.txt", shell, "touch a.txt --size 500");
    assertCommandSucceeded("touch m.txt default size", shell, "touch m.txt");
    assertCommandSucceeded("mkdir left", shell, "mkdir left");
    assertCommandSucceeded("mkdir right", shell, "mkdir right");

    shell.execute("cd /left");
    assertCommandSucceeded("buat common.txt di left",
            shell, "touch common.txt");
    shell.execute("cd /right");
    assertCommandSucceeded("nama sama di direktori berbeda",
            shell, "touch common.txt");
    shell.execute("cd /");

    String output = shell.execute("ls");
    assertContains("ls menampilkan z.txt", output, "z.txt");
    assertContains("ls menampilkan a.txt", output, "a.txt");
    assertContains("ls menampilkan m.txt", output, "m.txt");
    assertContains("ls menampilkan docs", output, "docs");
    assertContains("ls menampilkan ukuran 120", output, "120");
    assertContains("ls menampilkan ukuran 500", output, "500");
    assertContains("ls menampilkan ukuran default 0", output, "0");
    assertBefore("urutan ls alfabetis", output, "a.txt", "docs");
    assertBefore("urutan ls alfabetis", output, "docs", "left");
    assertBefore("urutan ls alfabetis", output, "left", "m.txt");
    assertBefore("urutan ls alfabetis", output, "right", "z.txt");
    assertConsistent("setelah pembuatan file dan folder", shell);

    for (int i = 0; i < 6; i++) {
        assertCommandSucceeded("buat entry resize-" + i,
                shell, "touch resize-" + i);
    }
    assertConsistent("setelah memicu resize HashTable", shell);

    assertContains("path lama tetap terbaca setelah resize",
            shell.execute("stat /a.txt"), "/a.txt");
    assertContains("path baru tetap terbaca setelah resize",
            shell.execute("stat /resize-5"), "/resize-5");
    assertConsistent("setelah verifikasi path pasca-resize", shell);

    shell.execute("cd /left");
    assertContains("common.txt di left tersedia",
            shell.execute("stat common.txt"), "common.txt");
    shell.execute("cd /right");
    assertContains("common.txt di right tersedia",
            shell.execute("stat common.txt"), "common.txt");
    shell.execute("cd /");

    assertStartsWithError("nama duplikat ditolak",
            shell.execute("touch a.txt"));
    assertConsistent("setelah touch duplikat ditolak", shell);

    assertStartsWithError("nama mengandung slash ditolak",
            shell.execute("touch invalid/name"));
    assertConsistent("setelah nama invalid ditolak", shell);

    assertStartsWithError("ukuran negatif ditolak",
            shell.execute("touch negative.txt --size -5"));
    assertConsistent("setelah ukuran negatif ditolak", shell);

    assertStartsWithError("ukuran bukan angka ditolak",
            shell.execute("touch invalid-size.txt --size abc"));
    assertConsistent("setelah ukuran bukan angka ditolak", shell);
    }

    private static void testCdAndPathResolutionEdgeCases() {
    }

    private static void testStatMetadataAndErrorHandling() {
    }

    private static void testBTreeRangeSearchViaFindCommand() {
    }

    private static void testSymlinkTreeAndCycleDetection() {
    }

    private static void testRmSynchronizationAcrossAllFourStructures() {
    }

    private static void testUnknownCommandAndMalformedArguments() {
    }
}
