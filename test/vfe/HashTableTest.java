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

        TestRunner.check("HashTable put/get dasar", table.get("/tidak-ada") == null);

        TestRunner.check("HashTable key tidak ditemukan mengembalikan null", table.get("/tidak-ada") == null);

        TestRunner.check("HashTable size bertambah setelah put", table.size() == 1);

        TestRunner.check("HashTable remove key tidak ada mengembalikan false", table.remove("/tidak-ada") == null);
    }

    private static void testDuplicateKeyUpdate() {
        HashTable table =  new HashTable();

        for (int i = 0; i < 5; i++) {
            table.put("/entry/" + i, node("node-" + i));
        }

        TestRunner.check("HashTable tepat 12 entri tetap 16 capacity", table.size() == 12 && table.capacity() == 16);

        FsNode replacement = node("replacement");
        table.put("/entry/0", replacement);

        TestRunner.check("HashTable update tidak menambah size", table.size() == 12);
            
        TestRunner.check("HashTable update mengganti value", table.get("/entry/0") == replacement);

        TestRunner.check("HashTable update mengganti value", table.capacity() == 16);
    }

    private static void testCollisionAndRemovePositions() {
        // Menguji kapasitas 16 dan hapus node di kepala, tengah, dan ekor chainnya
    }

    private static void testResizeThresholdBoundary() {
        // Uji resize saat count > 0.75 * capacity, lalu pastiin semua key masih bisa diakses
    }

    private static void testEdgeCaseAndNullHandling() {
        // Uji edge case, misal key null, key panjang, dan value null
    }

    private static void testLargeScaleConsistency() {
        // Uji konsistensi saat banyak data, misal 1000+ entri, pastiin tetap konsisten
    }
}