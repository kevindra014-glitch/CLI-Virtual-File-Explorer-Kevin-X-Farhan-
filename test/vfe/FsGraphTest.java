package vfe;

public class FsGraphTest {
    private static int passed;
    private static int failed;

    public static void run() {
        passed = 0;
        failed = 0;

        runTest("add node and edge validation",
                FsGraphTest::testAddNodeAndEdgeValidation);
        runTest("basic hierarchy and LIFO order",
                FsGraphTest::testBasicTreeHierarchyAndLifoOrder);
        runTest("symlink follow behavior",
                FsGraphTest::testSymlinkWithoutAndWithFollowLinks);
        runTest("active-path cycle and shared subtree",
                FsGraphTest::testCycleDetectionActivePathVsSharedSubtree);
        runTest("edge removal",
                FsGraphTest::testRemoveContainEdgeAndRemoveEdgesTo);
    
        int total = passed + failed;
        if (total == 0) {
            System.out.println("[FAIL] No test checks executed");
            failed++;
        }

        System.out.println("Ringkasan: " + passed + " PASS, " + failed + " FAIL");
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
            String name,
            boolean condition,
            String expected,
            String actual) {
        if (condition) {
            System.out.println("[PASS] " + name);
            passed++;
        } else {
            System.out.println("[FAIL] " + name
                    + " | expected: " + expected
                    + " | actual: " + actual);
            failed++;
        }
    }

    private static boolean expectIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }
    
    private static void testAddNodeAndEdgeValidation() {
        FsGraph graph = new FsGraph();

        boolean negativeIdRejected = expectIllegalArgument(
                () -> graph.addNode(-1));
        check("addNode menolak ID negatif",
                negativeIdRejected,
                "IllegalArgumentException",
                Boolean.toString(negativeIdRejected));

        graph.addNode(0);
        graph.addNode(1);
        graph.addNode(1);
        graph.addEdge(0, 1, FsGraph.CONTAIN);

        check("addNode menerima ID 0 dan ID duplikat idempoten",
                lines("0", "  1").equals(render(graph, 0, false).joined()),
                lines("0", "  1"),
                render(graph, 0, false).joined());

        for (int invalidType : new int[] {0, 3}) {
            boolean rejected = expectIllegalArgument(
                    () -> graph.addEdge(0, 1, invalidType));
            check("addEdge menolak type " + invalidType,
                    rejected,
                    "IllegalArgumentException",
                    Boolean.toString(rejected));
        }

        boolean missingFromRejected = expectIllegalArgument(
                () -> graph.addEdge(9, 1, FsGraph.CONTAIN));
        check("addEdge menolak fromId yang belum terdaftar",
                missingFromRejected,
                "IllegalArgumentException",
                Boolean.toString(missingFromRejected));

        boolean missingToRejected = expectIllegalArgument(
                () -> graph.addEdge(0, 9, FsGraph.CONTAIN));
        check("addEdge menolak toId yang belum terdaftar",
                missingToRejected,
                "IllegalArgumentException",
                Boolean.toString(missingToRejected));

        graph.addEdge(0, 1, FsGraph.CONTAIN);
        check("addEdge duplikat tidak menggandakan cabang",
                lines("0", "  1").equals(render(graph, 0, false).joined()),
                lines("0", "  1"),
                render(graph, 0, false).joined());

        graph.addEdge(0, 1, FsGraph.SYMLINK);
        check("pasangan node sama dengan type berbeda diizinkan",
                lines("0", "  -> 1", "  1")
                        .equals(render(graph, 0, false).joined()),
                lines("0", "  -> 1", "  1"),
                render(graph, 0, false).joined());

        boolean missingStartRejected = expectIllegalArgument(
                () -> graph.tree(999, false, new RecordingPrinter()));
        check("tree menolak startId yang tidak terdaftar",
                missingStartRejected,
                "IllegalArgumentException",
                Boolean.toString(missingStartRejected));

        boolean nullPrinterRejected = expectIllegalArgument(
                () -> graph.tree(1, false, null));
        check("tree menolak Printer null",
                nullPrinterRejected,
                "IllegalArgumentException",
                Boolean.toString(nullPrinterRejected));
    }

    private static void testBasicTreeHierarchyAndLifoOrder() {
        FsGraph graph = graphWithNodes(1, 2, 3, 4);
        graph.addEdge(1, 2, FsGraph.CONTAIN);
        graph.addEdge(1, 3, FsGraph.CONTAIN);
        graph.addEdge(2, 4, FsGraph.CONTAIN);

        String expected = lines("1", "  3", "  2", "    4");
        String actual = render(graph, 1, false).joined();

        check("tree hierarchy mengikuti urutan LIFO dan indentasi",
                expected.equals(actual), expected, actual);

        expected = lines("4");
        actual = render(graph, 4, false).joined();
        check("tree pada leaf hanya mencetak node leaf",
                expected.equals(actual), expected, actual);
    }

    private static void testSymlinkWithoutAndWithFollowLinks() {
        FsGraph graph = graphWithNodes(1, 2, 3, 4);
        graph.addEdge(1, 2, FsGraph.CONTAIN);
        graph.addEdge(2, 3, FsGraph.CONTAIN);
        graph.addEdge(1, 4, FsGraph.CONTAIN);
        graph.addEdge(4, 2, FsGraph.SYMLINK);

        String expectedWithoutFollow = lines(
                "1",
                "  4",
                "    -> 2",
                "  2",
                "    3");
        String actualWithoutFollow = render(graph, 1, false).joined();

        check("followLinks false tidak menelusuri target melalui symlink",
                expectedWithoutFollow.equals(actualWithoutFollow),
                expectedWithoutFollow,
                actualWithoutFollow);

        String expectedWithFollow = lines(
                "1",
                "  4",
                "    -> 2",
                "        3",
                "  2",
                "    3");
        String actualWithFollow = render(graph, 1, true).joined();

        check("followLinks true menelusuri target dengan indentasi implementasi",
                expectedWithFollow.equals(actualWithFollow),
                expectedWithFollow,
                actualWithFollow);
    }

    private static void testCycleDetectionActivePathVsSharedSubtree() {
    }

    private static void testRemoveContainEdgeAndRemoveEdgesTo() {
    }
    
    private static FsGraph graphWithNodes(int... ids) {
        FsGraph graph = new FsGraph();
        for (int id : ids) {
            graph.addNode(id);
        }
        return graph;
    }

    private static RecordingPrinter render(
            FsGraph graph,
            int startId,
            boolean followLinks) {
        RecordingPrinter printer = new RecordingPrinter();
        graph.tree(startId, followLinks, printer);
        return printer;
    }

    private static String lines(String... values) {
        StringBuilder output = new StringBuilder();

        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                output.append(System.lineSeparator());
            }
            output.append(values[i]);
        }

        return output.toString();
    }

    private static class RecordingPrinter implements Printer {
        private String[] lines = new String[4];
        private int count;

        @Override
        public void print(String line) {
            if (count == lines.length) {
                String[] expanded = new String[lines.length * 2];
                for (int i = 0; i < lines.length; i++) {
                    expanded[i] = lines[i];
                }
                lines = expanded;
            }

            lines[count++] = line;
        }

        private String joined() {
            StringBuilder output = new StringBuilder();

            for (int i = 0; i < count; i++) {
                if (i > 0) {
                    output.append(System.lineSeparator());
                }
                output.append(lines[i]);
            }

            return output.toString();
        }
    }
}