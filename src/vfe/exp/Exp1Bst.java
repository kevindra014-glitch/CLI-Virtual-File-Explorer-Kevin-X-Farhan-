package vfe.exp;

import vfe.Bst;
import vfe.FsNode;

public class Exp1Bst {
    private static final int N = 1000;
    private static final int SEED_START = 42;
    private static final int SEED_END = 51;

    public static void main(String[] args) {
        runRandomWorkload();
        runSortedWorkload();
    }

    private static void runSortedWorkload() {
    Bst tree = buildTree(createSortedOrder());
    double averageVisited = averageVisitedPerSearch(tree);

    System.out.println("=== Eksperimen 1B: BST data terurut (n = " + N + ") ===");
    System.out.printf("%-8s | %-8s | %-20s%n", "Data", "Height", "Avg Visited per Search");
    System.out.println("-----------------------------------------------");
    System.out.printf("%-8s | %-8d | %-20.2f%n", "Sorted", tree.height(), averageVisited);
    System.out.println();
}

    private static int[] createRandomOrder(long seed) {
        int[] order = createSortedOrder();
        long state = seed;

        for (int i = order.length - 1; i > 0; i--) {
            state = nextRandomState(state);
            int swapIndex = (int) (
                    (state & 0x7fffffffffffffffL) % (i + 1));

            int temporary = order[i];
            order[i] = order[swapIndex];
            order[swapIndex] = temporary;
        }

        return order;
    }

    private static int[] createSortedOrder() {
        int[] order = new int[N];

        for (int i = 0; i < N; i++) {
            order[i] = i;
        }

        return order;
    }

    private static double averageVisitedPerSearch(Bst tree) {
        long visitedTotal = 0;

        for (int value = 0; value < N; value++) {
            if (tree.search(nameFor(value)) == null) {
                throw new IllegalStateException("Node tidak ditemukan: " + nameFor(value));
            }
            visitedTotal += tree.visitedLast();
        }

        return (double) visitedTotal / N;
    }

    private static long nextRandomState(long state) {
        return state * 1664525L + 1013904223L;
    }

    private static String nameFor(int value) {
        String number = Integer.toString(value);
        StringBuilder name = new StringBuilder("node-");

        for (int i = number.length(); i < 4; i++) {
            name.append('0');
        }

        return name.append(number).toString();
    }
    
    private static void runRandomWorkload() {
        long heightTotal = 0;
        double visitedTotal = 0;
        int runCount = SEED_END - SEED_START + 1;

        System.out.println("=== Eksperimen 1A: BST data acak (n = "
                + N + ", seed = " + SEED_START + ".." + SEED_END + ") ===");
        System.out.printf("%-8s | %-8s | %-20s%n",
                "Seed", "Height", "Avg Visited per Search");
        System.out.println("-----------------------------------------------");

        for (int seed = SEED_START; seed <= SEED_END; seed++) {
            Bst tree = buildTree(createRandomOrder(seed));
            int height = tree.height();
            double averageVisited = averageVisitedPerSearch(tree);

            heightTotal += height;
            visitedTotal += averageVisited;

            System.out.printf("%-8d | %-8d | %-20.2f%n",
                    seed, height, averageVisited);
        }

        System.out.printf("%-8s | %-8.2f | %-20.2f%n",
                "Average",
                (double) heightTotal / runCount,
                visitedTotal / runCount);
        System.out.println();
    }

    private static Bst buildTree(int[] insertionOrder) {
        Bst tree = new Bst();

        for (int value : insertionOrder) {
            String name = nameFor(value);
            FsNode node = new FsNode(
                    value,
                    name,
                    FsNode.FILE,
                    0L,
                    null,
                    "/" + name);

            if (!tree.insert(node)) {
                throw new IllegalStateException(
                        "Gagal memasukkan node: " + name);
            }
        }

        if (tree.size() != insertionOrder.length) {
            throw new IllegalStateException(
                    "Ukuran BST tidak sesuai: " + tree.size());
        }

        return tree;
    }
}