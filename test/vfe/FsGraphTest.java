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
    }

    private static void testBasicTreeHierarchyAndLifoOrder() {
    }

    private static void testSymlinkWithoutAndWithFollowLinks() {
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