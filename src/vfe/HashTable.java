package vfe;

public class HashTable {
    private static class Entry {
        private final String key;
        private FsNode value;
        private Entry next;

        private Entry(String key, FsNode value, Entry next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }
    
    private Entry[] buckets;
    private int count = 0;

    public HashTable() {
        buckets = new Entry[16];
    }

    private int indexFor(String key, int cap) {
        int hash = 0;
        for (int i = 0; i < key.length(); i++) {
            hash = hash * 31 + key.charAt(i);
        }
        return (hash & 0x7fffffff) % cap;
    }

    public void put(String path, FsNode node) {
        if (path == null || node == null) {
            throw new IllegalArgumentException("Path dan Node tidak boleh null");
        }

        int index = indexFor(path, buckets.length);
        for (Entry current = buckets[index]; current != null; current = current.next) {
            if (current.key.equals(path)) {
                current.value = node;
                return;
            }
        }

        buckets[index] = new Entry(path, node, buckets[index]);
        count++;

        if ((double) count / buckets.length > 0.75) {
            resize();
        }
    }

    private void resize() {
        Entry[] newBuckets = new Entry[buckets.length * 2];

        for (Entry bucket : buckets) {
            Entry current = bucket;
            while (current != null) {
                Entry next = current.next;
                int index = indexFor(current.key, newBuckets.length);
                current.next = newBuckets[index];
                newBuckets[index] = current;
                current = next;
            }
        }

        buckets = newBuckets;
    
    }
    
    public FsNode get(String path) {
        if (path == null) {
            return null;
        }

        int index = indexFor(path, buckets.length);
        for (Entry current = buckets[index]; current != null; current = current.next) {
            if (current.key.equals(path)) {
                return current.value;
            }
        }
        
        return null;
    }

    public FsNode remove(String path) {
        if (path == null) {
            return null;
        }

        int index = indexFor(path, buckets.length);
        Entry previous = null;
        Entry current = buckets[index];

        while (current != null) {
            if (current.key.equals(path)) {
                if (previous == null) {
                    buckets[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                count--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }

        return null;
    }

    public int size() {
        return count;
    }

    public int capacity() {
        return buckets.length;
    }
}
