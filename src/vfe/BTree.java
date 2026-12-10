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

    public boolean validate() {
        if (root == null) {
            return false;
        }

        int[] counts = new int[2]; // semua entri, entri hidup
        int[] leafDepth = new int[] { -1 };
        if (!validateNode(root, true, null, null, 0, leafDepth, counts)) {
            return false;
        }
        return counts[1] == liveSize;
    }

    private Split insert(Node node, Entry entry) {
        int index = 0;
        while (index < node.keyCount
                && node.keys[index].compareTo(entry) < 0) {
            index++;
        }

        if (node.leaf) {
            for (int i = node.keyCount; i > index; i--) {
                node.keys[i] = node.keys[i - 1];
            }
            node.keys[index] = entry;
            node.keyCount++;
        } else {
            Split childSplit = insert(node.children[index], entry);
            if (childSplit != null) {
                for (int i = node.keyCount; i > index; i--) {
                    node.keys[i] = node.keys[i - 1];
                }
                for (int i = node.keyCount + 1; i > index + 1; i--) {
                    node.children[i] = node.children[i - 1];
                }
                node.keys[index] = childSplit.promoted;
                node.children[index + 1] = childSplit.right;
                node.keyCount++;
            }
        }

        if (node.keyCount < order) {
            return null;
        }
        return split(node);
    }

    private Split split(Node node) {
        int middle = order / 2;
        Entry promoted = node.keys[middle];
        Node right = new Node(order);
        right.leaf = node.leaf;

        int rightKeyCount = node.keyCount - middle - 1;
        for (int i = 0; i < rightKeyCount; i++) {
            right.keys[i] = node.keys[middle + 1 + i];
            node.keys[middle + 1 + i] = null;
        }
        right.keyCount = rightKeyCount;

        if (!node.leaf) {
            for (int i = 0; i <= rightKeyCount; i++) {
                right.children[i] = node.children[middle + 1 + i];
                node.children[middle + 1 + i] = null;
            }
        }

        node.keys[middle] = null;
        node.keyCount = middle;
        return new Split(promoted, right);
    }

    private Entry find(Entry target) {
        Node node = root;
        while (node != null) {
            int index = 0;
            while (index < node.keyCount
                    && node.keys[index].compareTo(target) < 0) {
                index++;
            }

            if (index < node.keyCount
                    && node.keys[index].compareTo(target) == 0) {
                return node.keys[index];
            }
            node = node.leaf ? null : node.children[index];
        }
        return null;
    }