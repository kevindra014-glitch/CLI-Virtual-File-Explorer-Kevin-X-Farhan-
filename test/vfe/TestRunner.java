package vfe;

public class TestRunner {
    private static int passed = 0;
    private static int failed = 0;
    
    public static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
            
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    public static void main(String[] args) {
        check("initialSetupCompiles", true);
        
        HashTableTest.run();
        BstTest.run();
        BTreeTest.run();
        FsGraphTest.run();

        System.out.println("Ringkasan: " + passed + " PASS, " + failed + " FAIL");
    }
}