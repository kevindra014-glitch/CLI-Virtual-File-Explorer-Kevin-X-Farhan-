package vfe;

public class BTree 
{
    private final int order;
    private Node root;
    private int liveSize;
    private int visitedLast;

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

    private static final class IntBuffer {
        private int[] data = new int[16];
        private int size = 0;

        void add(int value) {
            if (size == data.length) {
                int[] next = new int[data.length * 2];
                for (int i = 0; i < size; i++) {
                    next[i] = data[i];
                }
                data = next;
            }
            data[size++] = value;
        }

        int[] toArray() {
            int[] result = new int[size];
            for (int i = 0; i < size; i++) {
                result[i] = data[i];
            }
            return result;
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
        IntBuffer ids = new IntBuffer();
        rangeSearch(root, lower, upper, null, null, ids);

        return ids.toArray();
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

    private void rangeSearch(
            Node node,
            Entry lower,
            Entry upper,
            Entry subtreeLower,
            Entry subtreeUpper,
            IntBuffer result) {
        if (node == null
                || (subtreeUpper != null && subtreeUpper.compareTo(lower) <= 0)
                || (subtreeLower != null && subtreeLower.compareTo(upper) >= 0)) {
            return;
        }

        visitedLast++;
        for (int i = 0; i < node.keyCount; i++) {
            if (!node.leaf) {
                Entry childLower = i == 0 ? subtreeLower : node.keys[i - 1];
                rangeSearch(node.children[i], lower, upper, childLower,
                        node.keys[i], result);
            }

            Entry key = node.keys[i];
            if (key.compareTo(lower) >= 0
                    && key.compareTo(upper) <= 0
                    && !key.deleted) {
                result.add(key.id);
            }
        }

        if (!node.leaf) {
            Entry childLower = node.keys[node.keyCount - 1];
            rangeSearch(node.children[node.keyCount], lower, upper,
                    childLower, subtreeUpper, result);
        }
    }

    private boolean validateNode(
            Node node,
            boolean isRoot,
            Entry lower,
            Entry upper,
            int depth,
            int[] leafDepth,
            int[] counts) {
        if (node == null || node.keyCount < 0 || node.keyCount > order - 1) {
            return false;
        }
        if (isRoot) {
            if (!node.leaf && node.keyCount == 0) {
                return false;
            }
        } else if (node.keyCount < (order + 1) / 2 - 1) {
            return false;
        }

        for (int i = 0; i < node.keyCount; i++) {
            Entry key = node.keys[i];
            if (key == null
                    || (i > 0 && node.keys[i - 1].compareTo(key) >= 0)
                    || (lower != null && key.compareTo(lower) <= 0)
                    || (upper != null && key.compareTo(upper) >= 0)) {
                return false;
            }
            counts[0]++;
            if (!key.deleted) {
                counts[1]++;
            }
        }

        for (int i = node.keyCount; i < node.keys.length; i++) {
            if (node.keys[i] != null) {
                return false;
            }
        }

        if (node.leaf) {
            for (Node child : node.children) {
                if (child != null) {
                    return false;
                }
            }
            if (leafDepth[0] == -1) {
                leafDepth[0] = depth;
            }
            return leafDepth[0] == depth;
        }

        for (int i = 0; i <= node.keyCount; i++) {
            if (node.children[i] == null) {
                return false;
            }
            Entry childLower = i == 0 ? lower : node.keys[i - 1];
            Entry childUpper = i == node.keyCount ? upper : node.keys[i];
            if (!validateNode(node.children[i], false, childLower,
                    childUpper, depth + 1, leafDepth, counts)) {
                return false;
            }
        }
        for (int i = node.keyCount + 1; i < node.children.length; i++) {
            if (node.children[i] != null) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        StringBuilder output = new StringBuilder();
        if (root == null) {
            return "";
        }
        Node[] level = new Node[] { root };
        int levelCount = 1;
        int depth = 0;

        while (levelCount > 0) {
            if (depth > 0) {
                output.append(System.lineSeparator());
            }
            output.append("Level ").append(depth).append(": ");

            int nextCap = 0;
            for (int n = 0; n < levelCount; n++) {
                Node node = level[n];
                if (node != null && !node.leaf) {
                    nextCap += node.keyCount + 1;
                }
            }

            Node[] next = nextCap > 0 ? new Node[nextCap] : new Node[0];
            int nextCount = 0;

            for (int n = 0; n < levelCount; n++) {
                if (n > 0) {
                    output.append(" | ");
                }
                Node node = level[n];
                if (node == null) {
                    output.append("null");
                    continue;
                }
                output.append('[');
                for (int i = 0; i < node.keyCount; i++) {
                    if (i > 0) {
                        output.append(", ");
                    }
                    Entry key = node.keys[i];
                    output.append('(').append(key.size).append(", ")
                            .append(key.id).append(')');
                    if (key.deleted) {
                        output.append('*');
                    }
                }
                output.append(']');

                if (!node.leaf) {
                    for (int i = 0; i <= node.keyCount; i++) {
                        next[nextCount++] = node.children[i];
                    }
                }
            }
            level = next;
            levelCount = nextCount;
            depth++;
        }
        return output.toString();
    }
}