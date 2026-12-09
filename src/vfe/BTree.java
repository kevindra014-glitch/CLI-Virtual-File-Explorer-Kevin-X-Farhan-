package vfe;

public class BTree 
{
    private final int order;
    private Node root;
    private int liveSize;
    public int visitedLast;

    private static final class Entry implements Comparable<Entry> {
        final long size;
        final int id;
        boolean deleted;

         Entry(long size, int id) {
            this.size = size;
            this.id = id;
        }

        @Override
        public int compareTo(Entry other) {
            int bySize = Long.compare(size, other.size);
            return bySize != 0 ? bySize : Integer.compare(id, other.id);
        }
    }

    private static final class Node {
        final Entry[] keys;
        final Node[] children;
        int keyCount;
        boolean leaf = true;

        Node(int order) {
            keys = new Entry[order];
            children = new Node[order + 1];
        }
    }

    private static final class Split {
        final Entry promoted;
        final Node right;

        Split(Entry promoted, Node right) {
            this.promoted = promoted;
            this.right = right;
        }
    }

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
}