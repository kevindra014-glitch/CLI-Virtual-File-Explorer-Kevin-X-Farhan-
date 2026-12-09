package vfe;

public class BTree {
    private final int order;
    public int visitedLast;

    public BTree(int order) {
        this.order = order;
    }

    public void insert(long size, int id) {
    }

    public void markDeleted(long size, int id) {
    }

    public int[] rangeSearch(long minSize, long maxSize) {
        visitedLast = 0;
        return new int[0];
    }

    public int visitedLast() {
        return visitedLast;
    }

    public int height() {
        return 0;
    }
}2