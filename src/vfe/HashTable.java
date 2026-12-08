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
        // implementasi chaining & resize di load factor > 0.75
    }
    
    public FsNode get(String path) {
        return null;
    }

    public FsNode remove(String path) {
        return null;
    }

    public int size() {
        return 0;
    }

    public int capacity() {
        return 16;
    }
}
