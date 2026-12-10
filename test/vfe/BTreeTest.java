package vfe;

public class BTreeTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void run() {
        passed = 0;
        failed = 0;

        testConstructorAndEmptyState();
        testBoundarySizesAndExtremeIds();
        testOrder3TraceAndCascadeSplit();
        testNodeCapacityThresholdAcrossOrders();
        testBulkInsertAscendingDescendingRandom();
        testRangeSearchEdgeCases();
        testRangeSearchIntBufferDoubling();
        testLazyDeleteBehavior();
        testDuplicateKeyRejection();
        testRandomizedBruteForceModel();
        testCrossOrderConsistencyAndVisitedMetric();

        System.out.println("Ringkasan: " + passed + " PASS, " + failed + " FAIL");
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

    private static String arrayToString(int[] values) {
        StringBuilder result = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                result.append(", ");
            }
        result.append(values[i]);
    }

    return result.append(']').toString();
}

    private static boolean expectIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static void testConstructorAndEmptyState() { 
        int[] invalidOrders = {2, 1, 0, -5};
        for (int order : invalidOrders) {
            boolean rejected = expectIllegalArgument(() -> new BTree(order));
            check("constructor rejects order " + order,
                    rejected, "IllegalArgumentException", Boolean.toString(rejected));
        }

        BTree tree = new BTree(3);
        check("constructor retains order",
                tree.order() == 3, "3", Integer.toString(tree.order()));
        check("empty tree size",
                tree.size() == 0, "0", Integer.toString(tree.size()));
        check("empty tree height",
                tree.height() == 1, "1", Integer.toString(tree.height()));
        check("empty tree validates",
                tree.validate(), "true", Boolean.toString(tree.validate()));
        check("empty tree toString is non-null and has no null",
                tree.toString() != null && !tree.toString().contains("null"),
                "non-null string without null",
                String.valueOf(tree.toString()));
    }

    private static void testBoundarySizesAndExtremeIds() { 
        BTree tree = new BTree(3);
        tree.insert(0L, 1);
        tree.insert(Long.MAX_VALUE, 2);

        check("zero and Long.MAX_VALUE accepted",
                tree.size() == 2 && tree.validate(),
                "size=2 and valid",
                "size=" + tree.size() + ", valid=" + tree.validate());

        boolean negativeRejected = expectIllegalArgument(() -> tree.insert(-1L, 3));
        check("negative size rejected",
                negativeRejected && tree.size() == 2,
                "rejected and size remains 2",
                "rejected=" + negativeRejected + ", size=" + tree.size());

        tree.insert(500L, Integer.MIN_VALUE);
        tree.insert(500L, Integer.MAX_VALUE);
        int[] ids = tree.rangeSearch(500L, 500L);

        check("range includes extreme IDs",
                ids.length == 2
                        && ids[0] == Integer.MIN_VALUE
                        && ids[1] == Integer.MAX_VALUE,
                "[" + Integer.MIN_VALUE + ", " + Integer.MAX_VALUE + "]",
                arrayToString(ids));
    }

    private static void testOrder3TraceAndCascadeSplit() { 
        BTree tree = new BTree(3);
        tree.insert(10L, 1);
        tree.insert(20L, 2);

        check("order 3 has no split before third key",
                tree.height() == 1, "height=1", "height=" + tree.height());

        tree.insert(30L, 3);
        String expectedTrace = "Level 0: [(20, 2)]"
                + System.lineSeparator()
                + "Level 1: [(10, 1)] | [(30, 3)]";

        check("order 3 first split height",
                tree.height() == 2, "height=2", "height=" + tree.height());
        check("order 3 first split structure",
                expectedTrace.equals(tree.toString()),
                expectedTrace, tree.toString());

        tree.insert(40L, 4);
        tree.insert(50L, 5);
        tree.insert(60L, 6);
        tree.insert(70L, 7);

        check("order 3 cascading split height",
                tree.height() == 3, "height=3", "height=" + tree.height());
        check("order 3 cascading split validates",
                tree.validate(), "true", Boolean.toString(tree.validate()));
    }

    private static void testNodeCapacityThresholdAcrossOrders() { 
        int[] orders = {3, 4, 5, 6, 7, 16, 128};

        for (int order : orders) {
            BTree tree = new BTree(order);

            for (int i = 0; i < order - 1; i++) {
                tree.insert(i, i);
            }

            check("order " + order + " before split",
                    tree.height() == 1 && tree.validate(),
                    "height=1 and valid",
                    "height=" + tree.height() + ", valid=" + tree.validate());

            tree.insert(order - 1L, order - 1);

            check("order " + order + " splits at key " + order,
                    tree.height() == 2 && tree.validate(),
                    "height=2 and valid",
                    "height=" + tree.height() + ", valid=" + tree.validate());
        }
    }

    private static void testBulkInsertAscendingDescendingRandom() { 

    }

    private static void testRangeSearchEdgeCases() { 

    }

    private static void testRangeSearchIntBufferDoubling() { 

    }

    private static void testLazyDeleteBehavior() { 
        

    }
    private static void testDuplicateKeyRejection() { 

    }

    private static void testRandomizedBruteForceModel() { 

    }

    private static void testCrossOrderConsistencyAndVisitedMetric() { 

    }
}