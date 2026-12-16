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
        Shell shell = new Shell();

        assertCommandSucceeded("buat docs", shell, "mkdir docs");
        shell.execute("cd docs");
        assertCommandSucceeded("buat sub", shell, "mkdir sub");
        assertConsistent("setelah membuat hirarki folder", shell);

        shell.execute("cd docs");
        check("cd docs relatif",
                "/docs".equals(shell.getCurrentPath()),
                "/docs", shell.getCurrentPath());
        assertConsistent("setelah cd relatif", shell);

        shell.execute("cd /docs/sub");
        check("cd path absolut",
                "/docs/sub".equals(shell.getCurrentPath()),
                "/docs/sub", shell.getCurrentPath());
        assertConsistent("setelah cd absolut", shell);

        shell.execute("cd .");
        check("cd titik",
                "/docs/sub".equals(shell.getCurrentPath()),
                "/docs/sub", shell.getCurrentPath());
        assertConsistent("setelah cd titik", shell);

        shell.execute("cd ..");
        check("cd parent",
                "/docs".equals(shell.getCurrentPath()),
                "/docs", shell.getCurrentPath());
        assertConsistent("setelah cd parent", shell);

        shell.execute("cd ../docs/./sub");
        check("cd path relatif dengan dot segments",
                "/docs/sub".equals(shell.getCurrentPath()),
                "/docs/sub", shell.getCurrentPath());
        assertConsistent("setelah cd path gabungan", shell);

        shell.execute("touch target.txt --size 42");
        shell.execute("ln /docs/sub/target.txt broken");
        shell.execute("cd /docs/sub");
        shell.execute("rm target.txt");
        assertConsistent("setelah target symlink dihapus", shell);

        String beforeFailedCd = shell.getCurrentPath();

        assertStartsWithError("cd path tidak ada ditolak",
                shell.execute("cd /not-found"));
        check("cd path tidak ada tidak mengubah current directory",
                beforeFailedCd.equals(shell.getCurrentPath()),
                beforeFailedCd, shell.getCurrentPath());
        assertConsistent("setelah cd path tidak ada ditolak", shell);

        assertStartsWithError("cd ke broken symlink ditolak",
                shell.execute("cd /broken"));
        check("cd broken symlink tidak mengubah current directory",
                beforeFailedCd.equals(shell.getCurrentPath()),
                beforeFailedCd, shell.getCurrentPath());
        assertConsistent("setelah cd broken symlink ditolak", shell);

        shell.execute("cd /");
        shell.execute("touch ordinary-file.txt");
        String beforeFileCd = shell.getCurrentPath();

        assertStartsWithError("cd ke file ditolak",
                shell.execute("cd /ordinary-file.txt"));
        check("cd ke file tidak mengubah current directory",
                beforeFileCd.equals(shell.getCurrentPath()),
                beforeFileCd, shell.getCurrentPath());
        assertConsistent("setelah cd ke file ditolak", shell);
    }

    private static void testStatMetadataAndErrorHandling() {
        Shell shell = new Shell();

        assertCommandSucceeded("buat docs", shell, "mkdir docs");
        assertCommandSucceeded("masuk docs", shell, "cd /docs");
        assertCommandSucceeded("buat a.txt", shell, "touch a.txt --size 120");
        assertCommandSucceeded("kembali ke root", shell, "cd /");
        assertCommandSucceeded("buat symlink shortcut",
                shell, "ln /docs/a.txt shortcut");

        String fileStat = shell.execute("stat /docs/a.txt");
        assertContains("stat file ID", fileStat, "id:");
        assertContains("stat file nama", fileStat, "a.txt");
        assertContains("stat file tipe", fileStat, "FILE");
        assertContains("stat file ukuran", fileStat, "120");
        assertContains("stat file path", fileStat, "/docs/a.txt");

        String folderStat = shell.execute("stat /docs");
        assertContains("stat folder nama", folderStat, "docs");
        assertContains("stat folder tipe", folderStat, "FOLDER");
        assertContains("stat folder path", folderStat, "/docs");

        String linkStat = shell.execute("stat /shortcut");
        assertContains("stat symlink nama", linkStat, "shortcut");
        assertContains("stat symlink target", linkStat, "/docs/a.txt");
        assertContains("stat symlink status aktif", linkStat, "active");
        assertConsistent("setelah stat node yang aktif", shell);

        assertStartsWithError("stat path tidak ditemukan",
                shell.execute("stat /missing"));
        assertConsistent("setelah stat path tidak ada", shell);

        assertCommandSucceeded("masuk docs untuk hapus file", shell, "cd /docs");
        assertCommandSucceeded("hapus a.txt", shell, "rm a.txt");
        assertCommandSucceeded("kembali ke root setelah hapus", shell, "cd /");

        assertStartsWithError("stat file yang sudah dihapus",
                shell.execute("stat /docs/a.txt"));
        assertContains("stat symlink target terhapus menandai broken",
                shell.execute("stat /shortcut"), "broken");
        assertConsistent("setelah stat target terhapus", shell);
    }

    private static void testBTreeRangeSearchViaFindCommand() {
        Shell shell = new Shell();

        assertCommandSucceeded("buat docs", shell, "mkdir docs");
        assertCommandSucceeded("buat zero.txt di root", shell, "touch zero.txt");

        assertCommandSucceeded("masuk docs", shell, "cd /docs");
        assertCommandSucceeded("buat sub di docs", shell, "mkdir sub");
        assertCommandSucceeded("buat a.txt", shell, "touch a.txt --size 120");
        assertCommandSucceeded("buat b.txt", shell, "touch b.txt --size 500");
        assertCommandSucceeded("buat c.txt", shell, "touch c.txt --size 500");

        assertCommandSucceeded("masuk sub", shell, "cd /docs/sub");
        assertCommandSucceeded("buat d.txt di sub", shell, "touch d.txt --size 700");
        assertCommandSucceeded("kembali ke root", shell, "cd /");
        assertConsistent("setelah membuat data find", shell);

        String rangeOutput = shell.execute("find --size 120..500");
        assertContains("find batas inklusif memuat ukuran 120",
                rangeOutput, "/docs/a.txt  120");
        assertContains("find memuat file pertama ukuran 500",
                rangeOutput, "/docs/b.txt  500");
        assertContains("find memuat file kedua ukuran 500",
                rangeOutput, "/docs/c.txt  500");
        assertNotContains("find tidak memuat file ukuran 0",
                rangeOutput, "/zero.txt");
        assertNotContains("find tidak memuat file ukuran 700",
                rangeOutput, "/docs/sub/d.txt");
        assertConsistent("setelah find rentang 120..500", shell);

        String exactSizeOutput = shell.execute("find --size 500..500");
        check("find batas min dan max sama mengembalikan dua file",
                countOccurrences(exactSizeOutput, ".txt") == 2,
                "dua hasil ukuran 500",
                String.valueOf(exactSizeOutput));
        assertContains("find ukuran tepat 500 memuat b.txt",
                exactSizeOutput, "/docs/b.txt  500");
        assertContains("find ukuran tepat 500 memuat c.txt",
                exactSizeOutput, "/docs/c.txt  500");
        assertConsistent("setelah find ukuran tepat", shell);

        String zeroOutput = shell.execute("find --size 0..0");
        assertContains("find 0..0 memuat file default-size",
                zeroOutput, "/zero.txt  0");
        assertNotContains("find 0..0 tidak memuat file ukuran lain",
                zeroOutput, "/docs/a.txt");
        assertConsistent("setelah find 0..0", shell);

        String emptyOutput = shell.execute("find --size 501..699");
        check("find rentang tanpa hasil kosong",
                emptyOutput == null || emptyOutput.isEmpty(),
                "output kosong", String.valueOf(emptyOutput));
        assertConsistent("setelah find rentang kosong", shell);

        assertStartsWithError("find menolak min lebih besar dari max",
                shell.execute("find --size 500..120"));
        assertConsistent("setelah find rentang terbalik ditolak", shell);

        assertStartsWithError("find menolak format rentang salah",
                shell.execute("find --size 120-500"));
        assertConsistent("setelah find format salah ditolak", shell);
    }

    private static void testSymlinkTreeAndCycleDetection() {
        Shell shell = new Shell();

        assertCommandSucceeded("buat docs", shell, "mkdir docs");
        assertCommandSucceeded("masuk docs", shell, "cd /docs");
        assertCommandSucceeded("buat a.txt", shell, "touch a.txt --size 120");
        assertCommandSucceeded("kembali ke root", shell, "cd /");
        assertCommandSucceeded("buat shortcut ke file",
                shell, "ln /docs/a.txt shortcut");
        assertCommandSucceeded("buat symlink up ke root",
                shell, "ln / up");
        assertCommandSucceeded("buat symlink ke folder docs",
                shell, "ln /docs docs-link");
        assertConsistent("setelah membuat symlink file dan folder", shell);

        String regularTree = shell.execute("tree");
        assertContains("tree biasa menampilkan shortcut",
                regularTree, "shortcut");
        assertContains("tree biasa menampilkan docs-link",
                regularTree, "docs-link");
        assertConsistent("setelah tree biasa", shell);

        String followedTree = shell.execute("tree --follow-links");
        assertContains("tree follow-links mendeteksi link ke root sebagai cycle",
                followedTree, "(cycle)");
        check("tree follow-links menelusuri target folder bersama",
                countOccurrences(followedTree, "a.txt")
                        > countOccurrences(regularTree, "a.txt"),
                "target file muncul tambahan saat link diikuti",
                "regular=" + countOccurrences(regularTree, "a.txt")
                        + ", follow=" + countOccurrences(followedTree, "a.txt"));
        assertConsistent("setelah tree follow-links", shell);

        Shell diamondShell = new Shell();

        assertCommandSucceeded("diamond: buat left",
                diamondShell, "mkdir left");
        assertCommandSucceeded("diamond: buat right",
                diamondShell, "mkdir right");
        assertCommandSucceeded("diamond: buat target",
                diamondShell, "touch target.txt --size 10");
        assertCommandSucceeded("diamond: buat link root",
                diamondShell, "ln /target.txt left-link");

        assertCommandSucceeded("diamond: masuk left",
                diamondShell, "cd /left");
        assertCommandSucceeded("diamond: buat shared-link di left",
                diamondShell, "ln /target.txt shared-link");

        assertCommandSucceeded("diamond: masuk right",
                diamondShell, "cd /right");
        assertCommandSucceeded("diamond: buat shared-link di right",
                diamondShell, "ln /target.txt shared-link");

        assertCommandSucceeded("diamond: kembali ke root",
                diamondShell, "cd /");

        String diamondTree = diamondShell.execute("tree --follow-links");
        assertNotContains("shared target bukan cycle",
                diamondTree, "(cycle)");
        assertConsistent("setelah traversal diamond", diamondShell);

        assertStartsWithError("ln menolak target yang tidak ada",
                shell.execute("ln /missing broken"));
        assertConsistent("setelah ln target tidak ada ditolak", shell);
    }

    private static void testRmSynchronizationAcrossAllFourStructures() {
        Shell shell = new Shell();

        assertCommandSucceeded("buat docs", shell, "mkdir docs");
        assertCommandSucceeded("masuk docs", shell, "cd /docs");
        assertCommandSucceeded("buat a.txt", shell, "touch a.txt --size 120");
        assertCommandSucceeded("buat b.txt", shell, "touch b.txt --size 500");
        assertCommandSucceeded("kembali ke root", shell, "cd /");
        assertCommandSucceeded("buat shortcut ke a.txt",
                shell, "ln /docs/a.txt shortcut");
        assertConsistent("sebelum rm file", shell);

        assertCommandSucceeded("masuk docs untuk rm file", shell, "cd /docs");
        assertCommandSucceeded("rm a.txt", shell, "rm a.txt");
        assertConsistent("setelah rm file yang ditarget symlink", shell);

        assertStartsWithError("stat file terhapus tidak ditemukan",
                shell.execute("stat /docs/a.txt"));
        assertConsistent("setelah stat file terhapus", shell);

        String findAfterRemove = shell.execute("find --size 120..500");
        assertNotContains("find tidak memuat file yang dihapus",
                findAfterRemove, "/docs/a.txt");
        assertContains("find tetap memuat file yang masih hidup",
                findAfterRemove, "/docs/b.txt");
        assertConsistent("setelah find pasca-rm file", shell);

        assertCommandSucceeded("kembali ke root untuk cek shortcut",
                shell, "cd /");
        String rootLs = shell.execute("ls");
        assertContains("ls menandai shortcut sebagai broken",
                rootLs, "(broken)");
        assertContains("ls broken link menampilkan target path",
                rootLs, "/docs/a.txt");
        assertConsistent("setelah ls broken link", shell);

        String brokenStat = shell.execute("stat /shortcut");
        assertContains("stat broken symlink menampilkan target",
                brokenStat, "/docs/a.txt");
        assertContains("stat broken symlink menampilkan status",
                brokenStat, "broken");
        assertConsistent("setelah stat broken link", shell);

        String brokenTree = shell.execute("tree");
        assertContains("tree menampilkan broken symlink",
                brokenTree, "(broken)");
        assertConsistent("setelah tree broken link", shell);

        assertCommandSucceeded("rm symlink shortcut", shell, "rm shortcut");
        assertConsistent("setelah rm symlink", shell);

        assertStartsWithError("stat symlink terhapus tidak ditemukan",
                shell.execute("stat /shortcut"));
        assertConsistent("setelah stat symlink terhapus", shell);

        assertContains("file lain tetap ada setelah symlink dihapus",
                shell.execute("stat /docs/b.txt"), "b.txt");
        assertConsistent("setelah verifikasi target lain", shell);

        assertCommandSucceeded("buat recycle.txt pertama",
                shell, "touch recycle.txt --size 777");
        int firstId = readStatId(shell.execute("stat /recycle.txt"));
        assertConsistent("setelah membuat recycle.txt pertama", shell);

        assertCommandSucceeded("hapus recycle.txt pertama",
                shell, "rm recycle.txt");
        assertConsistent("setelah menghapus recycle.txt pertama", shell);

        assertCommandSucceeded("buat ulang recycle.txt",
                shell, "touch recycle.txt --size 777");
        int secondId = readStatId(shell.execute("stat /recycle.txt"));
        check("node hasil buat ulang mendapat ID baru",
                firstId >= 0 && secondId > firstId,
                "ID baru lebih besar dari " + firstId,
                Integer.toString(secondId));
        assertConsistent("setelah membuat ulang nama yang sama", shell);

        String recreatedFind = shell.execute("find --size 777..777");
        check("find tidak menggandakan entry setelah nama dibuat ulang",
                countOccurrences(recreatedFind, "/recycle.txt") == 1,
                "satu hasil",
                String.valueOf(recreatedFind));
        assertConsistent("setelah find entry yang dibuat ulang", shell);

        assertCommandSucceeded("buat folder kosong", shell, "mkdir empty");
        assertStartsWithError("rm folder kosong ditolak sesuai spesifikasi",
                shell.execute("rm empty"));
        assertConsistent("setelah rm folder kosong ditolak", shell);

        assertCommandSucceeded("buat folder nonempty", shell, "mkdir nonempty");
        assertCommandSucceeded("masuk folder nonempty", shell, "cd /nonempty");
        assertCommandSucceeded("buat child di nonempty",
                shell, "touch child.txt");
        assertCommandSucceeded("kembali ke root", shell, "cd /");
        assertConsistent("setelah membuat folder tidak kosong", shell);

        assertStartsWithError("rm folder tidak kosong ditolak",
                shell.execute("rm nonempty"));
        assertConsistent("setelah rm folder tidak kosong ditolak", shell);
    }

    private static void testUnknownCommandAndMalformedArguments() {
        Shell shell = new Shell();

        assertStartsWithError("command tidak dikenal ditolak",
                shell.execute("foobar"));
        assertConsistent("setelah command tidak dikenal", shell);

        assertStartsWithError("mkdir tanpa argumen ditolak",
                shell.execute("mkdir"));
        assertConsistent("setelah mkdir tanpa argumen", shell);

        assertStartsWithError("cd tanpa argumen ditolak",
                shell.execute("cd"));
        assertConsistent("setelah cd tanpa argumen", shell);

        assertStartsWithError("ln dengan satu argumen ditolak",
                shell.execute("ln one-argument"));
        assertConsistent("setelah ln kurang argumen", shell);

        String mkdirWithExtraSpaces = shell.execute("mkdir    spaced");
        check("spasi berlebih dinormalisasi sebagai whitespace",
                mkdirWithExtraSpaces == null || !mkdirWithExtraSpaces.startsWith("Error:"),
                "command diterima", String.valueOf(mkdirWithExtraSpaces));
        assertConsistent("setelah command dengan spasi berlebih", shell);

        assertContains("folder hasil command dengan spasi ada",
                shell.execute("ls"), "spaced/");
        assertConsistent("setelah ls folder spaced", shell);
    }

    private static void assertCommandSucceeded(
        String label,
        Shell shell,
        String command) {
        String output = shell.execute(command);
        check(label,
            output == null || !output.startsWith("Error:"),
            "command berhasil", String.valueOf(output));
        assertConsistent("konsistensi: " + label, shell);
    }

    private static int countOccurrences(String text, String needle) {
        if (text == null || needle == null || needle.isEmpty()) {
                return 0;
        }

        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
                count++;
                index += needle.length();
        }
        return count;
    }

    private static int readStatId(String statOutput) {
        if (statOutput == null) {
                return -1;
        }

        String marker = "id: ";
        int start = statOutput.indexOf(marker);
        if (start < 0) {
                return -1;
        }

        start += marker.length();
        int end = statOutput.indexOf(System.lineSeparator(), start);
        if (end < 0) {
                end = statOutput.length();
        }

        try {
                return Integer.parseInt(statOutput.substring(start, end).trim());
        } catch (NumberFormatException exception) {
                return -1;
        }
    }
}
