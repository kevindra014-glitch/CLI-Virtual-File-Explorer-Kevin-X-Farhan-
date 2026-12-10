package vfe.exp;

import vfe.BTree;

public class Exp2BTree {
    private static long nextRandomState(long state) {
        return state * 1664525L + 1013904223L;
    }

    public static void main(String[] args) {
        int n = 10_000;
        int[] orders = {3, 16, 128};
        long seed = 42L;

        long[] sizes = new long[n];
        long state = seed;
        for (int i = 0; i < n; i++) {
            state = nextRandomState(state);
            sizes[i] = 1L + ((state & 0x7fffffffffffffffL) % 1_000_000L);
        }

        System.out.println("=== Eksperimen 2: B-Tree (n = " + n + ", seed = " + seed + ") ===");
        System.out.printf("%-8s | %-8s | %-14s | %-15s | %-14s | %-15s%n",
                "Order", "Height", "Wide Visited", "Wide Time (us)", "Narrow Visited", "Narrow Time (us)");
        System.out.println("----------------------------------------------------------------------------------------");

        for (int order : orders) {
            BTree tree = new BTree(order);
            for (int i = 0; i < n; i++) {
                tree.insert(sizes[i], i + 1);
            }

            if (!tree.validate()) {
                throw new IllegalStateException("Invarian B-Tree gagal pada order " + order);
            }

            // Warm-up JVM
            tree.rangeSearch(100_000L, 200_000L);

            // 1. Wide range query (~50% data: 250.000 - 750.000)
            long t0 = System.nanoTime();
            int[] wideRes = tree.rangeSearch(250_000L, 750_000L);
            long wideTimeUs = (System.nanoTime() - t0) / 1_000L;
            int wideVisited = tree.visitedLast();

            // 2. Narrow range query (~1% data: 495.000 - 505.000)
            long t1 = System.nanoTime();
            int[] narrowRes = tree.rangeSearch(495_000L, 505_000L);
            long narrowTimeUs = (System.nanoTime() - t1) / 1_000L;
            int narrowVisited = tree.visitedLast();

            System.out.printf("%-8d | %-8d | %-14d | %-15d | %-14d | %-15d (hasil: %d & %d)%n",
                    order, tree.height(), wideVisited, wideTimeUs, narrowVisited, narrowTimeUs,
                    wideRes.length, narrowRes.length);
        }
    }
}