package vfe;

public class HashTableTest {

    public static void run() {
        testBasicPutAndGet();
        testDuplicateKeyUpdate();
        testCollisionAndRemovePositions();
        testResizeThresholdBoundary();
        testEdgeCaseAndNullHandling();
        testLargeScaleConsistency();
    }

    private static void testBasicPutAndGet() {
        // Uji Put/Get dasar, lalu size awal = 0, capacity awal = 16, dan key tidak ada (null)
    }

    private static void testDuplicateKeyUpdate() {
        // Untuk Uji put pada key yang sama, update value tanpa nambahin size()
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