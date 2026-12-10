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

    private static boolean arrayEquals(int[] first, int[] second) {
                if (first.length != second.length) {
                        return false;
                }
                for (int i = 0; i < first.length; i++) {
                        if (first[i] != second[i]) {
                                return false;
                        }
                }
                return true;
        }

        private static long nextRandomState(long state) {
                return state * 1664525L + 1013904223L;
        }

    private static int nextRandomInt(long state, int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound harus lebih besar dari 0");
        }
        return (int) ((state & 0x7fffffffffffffffL) % bound);
    }

    private static int[] modelRange(
            long[] sizes,
            int[] ids,
            boolean[] deleted,
            int count,
            long min,
            long max) {
        if (min > max) {
            return new int[0];
        }

        int resultCount = 0;
        for (int i = 0; i < count; i++) {
            if (!deleted[i] && sizes[i] >= min && sizes[i] <= max) {
                resultCount++;
            }
        }

        long[] resultSizes = new long[resultCount];
        int[] resultIds = new int[resultCount];
        int outputIndex = 0;

        for (int i = 0; i < count; i++) {
            if (!deleted[i] && sizes[i] >= min && sizes[i] <= max) {
                resultSizes[outputIndex] = sizes[i];
                resultIds[outputIndex] = ids[i];
                outputIndex++;
            }
        }

        for (int i = 1; i < resultCount; i++) {
            long currentSize = resultSizes[i];
            int currentId = resultIds[i];
            int j = i - 1;

            while (j >= 0
                    && (resultSizes[j] > currentSize
                    || (resultSizes[j] == currentSize && resultIds[j] > currentId))) {
                resultSizes[j + 1] = resultSizes[j];
                resultIds[j + 1] = resultIds[j];
                j--;
            }

            resultSizes[j + 1] = currentSize;
            resultIds[j + 1] = currentId;
        }

        return resultIds;
    }

    private static int countLive(boolean[] deleted, int count) {
        int liveCount = 0;
        for (int i = 0; i < count; i++) {
            if (!deleted[i]) {
                liveCount++;
            }
        }
        return liveCount;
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
        int[] orders = {3, 4, 16, 128};
        int count = 500;

        for (int order : orders) {
            BTree ascending = new BTree(order);
            boolean ascendingValid = true;
            for (int i = 0; i < count; i++) {
                ascending.insert(i, i + 1);
                if (!ascending.validate()) {
                    ascendingValid = false;
                    break;
                }
            }

            check("order " + order + " ascending inserts validate",
                    ascendingValid && ascending.size() == count,
                    "valid after every insert and size=500",
                    "valid=" + ascendingValid + ", size=" + ascending.size());

            BTree descending = new BTree(order);
            boolean descendingValid = true;
            for (int i = count - 1; i >= 0; i--) {
                descending.insert(i, i + 1);
                if (!descending.validate()) {
                    descendingValid = false;
                    break;
                }
            }

            check("order " + order + " descending inserts validate",
                    descendingValid && descending.size() == count,
                    "valid after every insert and size=500",
                    "valid=" + descendingValid + ", size=" + descending.size());

            BTree random = new BTree(order);
            long state = 42L;
            boolean randomValid = true;
            for (int i = 0; i < count; i++) {
                state = nextRandomState(state);
                long size = (state & 0x7fffffffffffffffL) % 10000;
                random.insert(size, i + 1);
                if (!random.validate()) {
                    randomValid = false;
                    break;
                }
            }

            check("order " + order + " randomized inserts validate",
                    randomValid && random.size() == count,
                    "valid after every insert and size=500",
                    "valid=" + randomValid + ", size=" + random.size());
        }
    }

    private static void testRangeSearchEdgeCases() { 
        BTree empty = new BTree(3);
        int[] emptyResult = empty.rangeSearch(0L, 100L);

        check("empty tree range result",
                emptyResult.length == 0,
                "length=0", "length=" + emptyResult.length);
        check("empty tree visits root",
                empty.visitedLast() == 1,
                "visitedLast=1", "visitedLast=" + empty.visitedLast());

        BTree tree = new BTree(3);
        long[] sizes = {100L, 200L, 300L, 400L, 500L};
        for (int i = 0; i < sizes.length; i++) {
            tree.insert(sizes[i], i + 1);
        }

        int[] reversed = tree.rangeSearch(500L, 100L);
        check("reversed range is empty",
                reversed.length == 0 && tree.visitedLast() == 0,
                "length=0 and visitedLast=0",
                "length=" + reversed.length + ", visitedLast=" + tree.visitedLast());

        check("range below all data is empty",
                tree.rangeSearch(0L, 50L).length == 0,
                "length=0", "length=" + tree.rangeSearch(0L, 50L).length);

        check("range above all data is empty",
                tree.rangeSearch(600L, 700L).length == 0,
                "length=0", "length=" + tree.rangeSearch(600L, 700L).length);

        check("range in gap is empty",
                tree.rangeSearch(201L, 299L).length == 0,
                "length=0", "length=" + tree.rangeSearch(201L, 299L).length);

        check("single-point range finds internal key",
                arrayEquals(tree.rangeSearch(200L, 200L), new int[] {2}),
                "[2]", arrayToString(tree.rangeSearch(200L, 200L)));

        check("single-point range finds leaf key",
                arrayEquals(tree.rangeSearch(100L, 100L), new int[] {1}),
                "[1]", arrayToString(tree.rangeSearch(100L, 100L)));

        check("single-point range misses absent key",
                tree.rangeSearch(250L, 250L).length == 0,
                "length=0", "length=" + tree.rangeSearch(250L, 250L).length);

        tree.rangeSearch(0L, 1000L);
        int wideVisited = tree.visitedLast();
        tree.rangeSearch(100L, 100L);

        check("narrow range prunes some nodes",
                tree.visitedLast() < wideVisited,
                "visited fewer nodes than wide range (" + wideVisited + ")",
                "visitedLast=" + tree.visitedLast());
    }

    private static void testRangeSearchIntBufferDoubling() {
        BTree tree = new BTree(16);
        for (int i = 1; i <= 1000; i++) {
            tree.insert(i, i);
        }

        int[] resultSizes = {0, 1, 2, 15, 16, 17, 31, 32, 33, 1000};
        for (int expectedLength : resultSizes) {
            int[] ids = expectedLength == 0
                    ? tree.rangeSearch(1001L, 2000L)
                    : tree.rangeSearch(1L, expectedLength);

            boolean contentsCorrect = ids.length == expectedLength;
            for (int i = 0; contentsCorrect && i < ids.length; i++) {
                contentsCorrect = ids[i] == i + 1;
            }

            check("IntBuffer result length " + expectedLength,
                    contentsCorrect,
                    "IDs 1.." + expectedLength + " in order",
                    arrayToString(ids));
        }
    }

    private static void testLazyDeleteBehavior() { 
        BTree tree = new BTree(3);
        for (int i = 1; i <= 7; i++) {
            tree.insert(i * 10L, i);
        }

        boolean deleted = tree.markDeleted(40L, 4);
        check("lazy delete internal key succeeds",
                deleted && tree.size() == 6,
                "deleted=true and size=6",
                "deleted=" + deleted + ", size=" + tree.size());

        check("deleted key is marked in toString",
                tree.toString().contains("(40, 4)*"),
                "toString contains (40, 4)*", tree.toString());

        int[] liveIds = tree.rangeSearch(10L, 70L);
        check("range excludes deleted key and retains other entries",
                arrayEquals(liveIds, new int[] {1, 2, 3, 5, 6, 7}),
                "[1, 2, 3, 5, 6, 7]", arrayToString(liveIds));

        int sizeBeforeRepeatedDelete = tree.size();
        boolean deletedAgain = tree.markDeleted(40L, 4);
        check("repeated lazy delete returns false",
                !deletedAgain && tree.size() == sizeBeforeRepeatedDelete,
                "false and unchanged size",
                "deleted=" + deletedAgain + ", size=" + tree.size());

        check("lazy delete rejects wrong ID",
                !tree.markDeleted(40L, 999),
                "false", "result=" + tree.markDeleted(40L, 999));

        check("lazy delete rejects wrong size",
                !tree.markDeleted(999L, 4),
                "false", "result=" + tree.markDeleted(999L, 4));

        boolean reinsertionRejected = expectIllegalArgument(() -> tree.insert(40L, 4));
        check("deleted key cannot be reinserted",
                reinsertionRejected,
                "IllegalArgumentException", Boolean.toString(reinsertionRejected));

        for (int i = 1; i <= 7; i++) {
            if (i != 4) {
                tree.markDeleted(i * 10L, i);
            }
        }

        int[] emptyLiveRange = tree.rangeSearch(0L, 1000L);
        check("all entries deleted leaves no live range results",
                tree.size() == 0 && emptyLiveRange.length == 0 && tree.validate(),
                "size=0, no results, valid",
                "size=" + tree.size() + ", results=" + arrayToString(emptyLiveRange)
                        + ", valid=" + tree.validate());

        check("lazy-deleted structure still visits multiple nodes",
                tree.visitedLast() > 1,
                "visitedLast>1", "visitedLast=" + tree.visitedLast());
    }

    private static void testDuplicateKeyRejection() { 
        BTree tree = new BTree(3);
        tree.insert(250L, 10);

        boolean duplicateRejected = expectIllegalArgument(() -> tree.insert(250L, 10));
        check("duplicate composite key rejected",
                duplicateRejected && tree.size() == 1 && tree.validate(),
                "rejected, size=1, valid",
                "rejected=" + duplicateRejected
                        + ", size=" + tree.size()
                        + ", valid=" + tree.validate());

        tree.insert(250L, 11);
        check("same size with different ID accepted",
                tree.size() == 2 && tree.validate(),
                "size=2 and valid",
                "size=" + tree.size() + ", valid=" + tree.validate());
    }

    private static void testRandomizedBruteForceModel() { 
        int[] orders = {3, 16, 128};
        int steps = 2000;

        for (int order : orders) {
            BTree tree = new BTree(order);
            long[] modelSizes = new long[steps];
            int[] modelIds = new int[steps];
            boolean[] modelDeleted = new boolean[steps];
            int modelCount = 0;
            long state = 1234567L + order;
            boolean modelMatches = true;
            String failure = "none";

            for (int step = 0; step < steps; step++) {
                state = nextRandomState(state);
                int operation = nextRandomInt(state, 100);

                if (operation < 60 && modelCount < steps) {
                    state = nextRandomState(state);
                    long size = nextRandomInt(state, 50);
                    int id = step + 1;

                    tree.insert(size, id);
                    modelSizes[modelCount] = size;
                    modelIds[modelCount] = id;
                    modelDeleted[modelCount] = false;
                    modelCount++;
                } else if (operation < 85 && modelCount > 0) {
                    state = nextRandomState(state);
                    int index = nextRandomInt(state, modelCount);
                    boolean expected = !modelDeleted[index];
                    boolean actual = tree.markDeleted(
                            modelSizes[index], modelIds[index]);

                    if (expected) {
                        modelDeleted[index] = true;
                    }

                    if (actual != expected) {
                        modelMatches = false;
                        failure = "delete mismatch at step " + step
                                + ", expected=" + expected + ", actual=" + actual;
                        break;
                    }
                } else {
                    state = nextRandomState(state);
                    long min = nextRandomInt(state, 50);
                    state = nextRandomState(state);
                    long max = nextRandomInt(state, 50);

                    if (step % 5 == 0 && min <= max) {
                        long temp = min;
                        min = max;
                        max = temp;
                    }

                    int[] expected = modelRange(
                            modelSizes, modelIds, modelDeleted, modelCount, min, max);
                    int[] actual = tree.rangeSearch(min, max);

                    if (!arrayEquals(expected, actual)) {
                        modelMatches = false;
                        failure = "range mismatch at step " + step
                                + " for [" + min + ", " + max + "]"
                                + ", expected=" + arrayToString(expected)
                                + ", actual=" + arrayToString(actual);
                        break;
                    }
                }

                int expectedLiveSize = countLive(modelDeleted, modelCount);
                if (tree.size() != expectedLiveSize || !tree.validate()) {
                    modelMatches = false;
                    failure = "state mismatch at step " + step
                            + ", expected size=" + expectedLiveSize
                            + ", actual size=" + tree.size()
                            + ", valid=" + tree.validate();
                    break;
                }
            }

            check("order " + order + " randomized model, seed "
                            + (1234567L + order),
                    modelMatches,
                    "all operations match model and validate",
                    failure);
        }
    }

    private static void testCrossOrderConsistencyAndVisitedMetric() { 
        int count = 1000;
        int[] insertionOrder = new int[count];
        for (int i = 0; i < count; i++) {
            insertionOrder[i] = i;
        }

        long state = 42L;
        for (int i = count - 1; i > 0; i--) {
            state = nextRandomState(state);
            int swapIndex = nextRandomInt(state, i + 1);
            int temp = insertionOrder[i];
            insertionOrder[i] = insertionOrder[swapIndex];
            insertionOrder[swapIndex] = temp;
        }

        BTree tree3 = new BTree(3);
        BTree tree16 = new BTree(16);
        BTree tree128 = new BTree(128);

        for (int key : insertionOrder) {
            tree3.insert(key, key + 1);
            tree16.insert(key, key + 1);
            tree128.insert(key, key + 1);
        }

        int[] wide3 = tree3.rangeSearch(0L, count - 1L);
        int visited3 = tree3.visitedLast();
        int[] wide16 = tree16.rangeSearch(0L, count - 1L);
        int visited16 = tree16.visitedLast();
        int[] wide128 = tree128.rangeSearch(0L, count - 1L);
        int visited128 = tree128.visitedLast();

        check("wide results match across orders",
                arrayEquals(wide3, wide16) && arrayEquals(wide16, wide128),
                "identical arrays",
                "order3=" + wide3.length + ", order16=" + wide16.length
                        + ", order128=" + wide128.length);

        check("visited count decreases as order increases",
                visited128 < visited16 && visited16 < visited3,
                "order128 < order16 < order3",
                visited128 + " < " + visited16 + " < " + visited3);

        int[] narrow3 = tree3.rangeSearch(490L, 510L);
        int narrowVisited3 = tree3.visitedLast();
        int[] repeatedNarrow3 = tree3.rangeSearch(490L, 510L);

        check("narrow results match across orders",
                arrayEquals(narrow3, tree16.rangeSearch(490L, 510L))
                        && arrayEquals(narrow3, tree128.rangeSearch(490L, 510L)),
                "identical arrays", arrayToString(narrow3));

        check("repeated range query has stable result and metric",
                arrayEquals(narrow3, repeatedNarrow3)
                        && narrowVisited3 == tree3.visitedLast()
                        && tree3.visitedLast() == tree3.visitedLast,
                "same results and visited metric",
                "first=" + arrayToString(narrow3)
                        + ", second=" + arrayToString(repeatedNarrow3)
                        + ", firstVisited=" + narrowVisited3
                        + ", lastVisited=" + tree3.visitedLast());
    }
}