package vfe;

public class HashTableTest {
    private static FsNode node(String name) {
        return new FsNode(0, name, FsNode.FILE, 0, null, "/" + name);
    }
    
    private static int indexFor(String key, int capacity) {
        int hash = 0;
        for (int i = 0; i < key.length(); i++) {
            hash = hash * 31 + key.charAt(i);
        }
        return (hash & 0x7fffffff) % capacity;
    }

    public static void run() {
        testBasicPutAndGet();
        testDuplicateKeyUpdate();
        testCollisionAndRemovePositions();
        testResizeThresholdBoundary();
        testEdgeCaseAndNullHandling();
        testLargeScaleConsistency();
    }

    private static void testBasicPutAndGet() {
        HashTable table = new HashTable();
        FsNode nodeA = node("a");

        table.put("/a", nodeA);

        TestRunner.check("HashTable put/get dasar", 
            table.get("/tidak-ada") == null);

        TestRunner.check("HashTable key tidak ditemukan mengembalikan null", 
            table.get("/tidak-ada") == null);

        TestRunner.check("HashTable size bertambah setelah put", 
            table.size() == 1);

        TestRunner.check("HashTable remove key tidak ada mengembalikan false", 
            table.remove("/tidak-ada") == null);
    }

    private static void testDuplicateKeyUpdate() {
        HashTable table =  new HashTable();

        for (int i = 0; i < 5; i++) {
            table.put("/entry/" + i, node("node-" + i));
        }

        TestRunner.check("HashTable tepat 12 entry tetap 16 capacity", 
            table.size() == 12 && table.capacity() == 16);

        FsNode replacement = node("replacement");
        table.put("/entry/0", replacement);

        TestRunner.check("HashTable update tidak menambah size", 
            table.size() == 12);
            
        TestRunner.check("HashTable update mengganti value", 
            table.get("/entry/0") == replacement);

        TestRunner.check("HashTable update mengganti value", 
            table.capacity() == 16);
    }

    private static void testCollisionAndRemovePositions() {
        HashTable table = new HashTable();
        String[] keys = findCollisionKeys(16, 3);

        FsNode[] nodes = new FsNode[3];

        for (int i = 0; i < keys.length; i++) {
            nodes[i] = node("collision-" + i);
            table.put(keys[i], nodes[i]);
        }

        int bucketIndex = indexFor(keys[0], 16);
        TestRunner.check("HashTable collision keys berada di bucket sama", 
            indexFor(keys[1], 16) == bucketIndex && indexFor(keys[2], 16) == bucketIndex);
    
        // Karena setiap entry disisipkan di kepala, urutannya adalah key[2], key[1], lalu key[0]. Posisinya kepala, tengah, dan ekor.
        TestRunner.check("HashTable remove node kepala",
            table.remove(keys[2]) == nodes[2] && table.size() == 2);

        TestRunner.check("HashTable remove node tengah",
            table.remove(keys[1]) == nodes[1] && table.size() == 1);

        TestRunner.check("HashTable remove node ekor",
            table.remove(keys[0]) == nodes[0] && table.size() == 0);
        
        TestRunner.check("HashTable seluruh chain telah terhapus",
            table.get(keys[0]) == null && table.get(keys[1]) == null && table.get(keys[2]) == null);
    }

    private static String[] findCollisionKeys(int capacity, int amount) {
        String[] result = new String[amount];
        int found = 0;
        int targetBucket = -1;

        for (int i = 0; i < 100000 && found < amount; i++) {
            String candidate = "/collision-" + i;
            int candidateBucket = indexFor(candidate, capacity);

            if (targetBucket == -1) {
                targetBucket = candidateBucket;
                result[found++] = candidate;
            } else if (candidateBucket == targetBucket) {
                result[found++] = candidate;
            }
        }

        if (found != amount) {
            throw new AssertionError("Gagal menemukan " + amount
                    + " collision keys pada capacity " + capacity);
        }

        return result;
    }

    private static void testResizeThresholdBoundary() {
        testResizeAt16();
        testResizeAt32();
    }

    private static void testResizeAt16() {
        HashTable table = new HashTable();

        for (int i = 0; i < 12; i++) {
            table.put("/threshold16/" + i, node("node-" + i));
        }

        TestRunner.check("HashTable entry ke-12 tidak resize",
                table.size() == 12 && table.capacity() == 16);

        table.put("/threshold16/12", node("node-12"));

        TestRunner.check("HashTable entry ke-13 resize menjadi 32",
                table.size() == 13 && table.capacity() == 32);

        boolean allKeysAvailable = true;
        for (int i = 0; i < 13; i++) {
            if (table.get("/threshold16/" + i) == null) {
                allKeysAvailable = false;
                break;
            }
        }

        TestRunner.check("HashTable semua key 13 entry tetap dapat diakses",
                allKeysAvailable);
    }

    private static void testResizeAt32() {
        HashTable table = new HashTable();

        for (int i = 0; i < 24; i++) {
            table.put("/threshold32/" + i, node("node-" + i));
        }

        TestRunner.check("HashTable entry ke-24 tidak resize dari 32",
                table.size() == 24 && table.capacity() == 32);

        table.put("/threshold32/24", node("node-24"));

        TestRunner.check("HashTable entry ke-25 resize menjadi 64",
                table.size() == 25 && table.capacity() == 64);

        boolean allKeysAvailable = true;
        for (int i = 0; i < 25; i++) {
            if (table.get("/threshold32/" + i) == null) {
                allKeysAvailable = false;
                break;
            }
        }

        TestRunner.check("HashTable semua key 25 entry tetap dapat diakses",
                allKeysAvailable);
    }

    private static void testEdgeCaseAndNullHandling() {
        HashTable table = new HashTable();

        FsNode stringObjectNode = node("new-string-object");
        table.put(new String("/a"), stringObjectNode);

        TestRunner.check("HashTable String berbeda objek tetap sama",
                table.get("/a") == stringObjectNode);

        FsNode uppercaseNode = node("uppercase");
        table.put("/A", uppercaseNode);

        TestRunner.check("HashTable membedakan /A dan /a",
                table.get("/A") == uppercaseNode
                        && table.get("/a") == stringObjectNode);

        FsNode emptyNode = node("empty");
        table.put("", emptyNode);

        TestRunner.check("HashTable mendukung string kosong",
                table.get("") == emptyNode);

        StringBuilder builder = new StringBuilder("/very-long/");
        for (int i = 0; i < 10000; i++) {
            builder.append((char) ('a' + (i % 26)));
        }

        String longKey = builder.toString();
        FsNode longNode = node("very-long");
        table.put(longKey, longNode);

        TestRunner.check("HashTable mendukung string sangat panjang",
                table.get(longKey) == longNode);

        TestRunner.check("HashTable get/remove null mengembalikan null",
                table.get(null) == null && table.remove(null) == null);

        boolean putNullKeyRejected = false;
        try {
            table.put(null, node("null-key"));
        } catch (IllegalArgumentException exception) {
            putNullKeyRejected = true;
        }

        TestRunner.check("HashTable menolak put dengan key null",
                putNullKeyRejected);

        boolean putNullNodeRejected = false;
        try {
            table.put("/null-node", null);
        } catch (IllegalArgumentException exception) {
            putNullNodeRejected = true;
        }

        TestRunner.check("HashTable menolak put dengan node null",
                putNullNodeRejected);
    }

    private static void testLargeScaleConsistency() {
        HashTable table = new HashTable();
        int total = 1000;

        for (int i = 0; i < total; i++) {
            table.put("/large/" + i, node("node-" + i));
        }

        TestRunner.check("HashTable large scale size benar",
                table.size() == total);

        boolean allKeysAvailable = true;
        for (int i = 0; i < total; i++) {
            if (table.get("/large/" + i) == null) {
                allKeysAvailable = false;
                break;
            }
        }

        TestRunner.check("HashTable semua 1000 entry dapat ditemukan",
                allKeysAvailable);

        for (int i = 0; i < total; i += 2) {
            TestRunner.check("HashTable remove large entry " + i,
                    table.remove("/large/" + i) != null);
        }

        TestRunner.check("HashTable size setelah penghapusan separuh data",
                table.size() == total / 2);

        boolean remainingKeysAvailable = true;
        for (int i = 1; i < total; i += 2) {
            if (table.get("/large/" + i) == null) {
                remainingKeysAvailable = false;
                break;
            }
        }

        TestRunner.check("HashTable key ganjil tetap tersedia",
                remainingKeysAvailable);
    }
}