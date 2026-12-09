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
        if (order < 3) {
            throw new IllegalArgumentException("B-tree order must be at least 3");
        }
        this.order = order;
        this.root = new Node(order);
    }

    public int order() {
        return order;
    }

    public int size() {
        return liveSize;
    }

    public int visitedLast() {
        return visitedLast;
    }

    public void insert(long size, int id) {
        if (size < 0) {
            throw new IllegalArgumentException("File size must not be negative");
        }

        Entry entry = new Entry(size, id);
        if (find(entry) != null) {
            throw new IllegalArgumentException("Duplicate (size, id) key");
        }

        Split split = insert(root, entry);
        if (split != null) {
            Node newRoot = new Node(order);
            newRoot.leaf = false;
            newRoot.keys[0] = split.promoted;
            newRoot.children[0] = root;
            newRoot.children[1] = split.right;
            newRoot.keyCount = 1;
            root = newRoot;
        }
        liveSize++;
    }

    public boolean markDeleted(long size, int id) {
        Entry entry = find(new Entry(size, id));
        if (entry == null || entry.deleted) {
            return false;
        }

        entry.deleted = true;
        liveSize--;
        return true;
    }

    public int[] rangeSearch(long minSize, long maxSize) {
        visitedLast = 0;
        if (minSize > maxSize) {
            return new int[0];
        }

        Entry lower = new Entry(minSize, Integer.MIN_VALUE);
        Entry upper = new Entry(maxSize, Integer.MAX_VALUE);
        List<Integer> ids = new ArrayList<Integer>();
        rangeSearch(root, lower, upper, null, null, ids);

        int[] result = new int[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            result[i] = ids.get(i);
        }
        return result;
    }

    public int height() {
        int height = 0;
        Node node = root;
        while (node != null) {
            height++;
            if (node.leaf) {
                break;
            }
            node = node.children[0];
        }
        return height;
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