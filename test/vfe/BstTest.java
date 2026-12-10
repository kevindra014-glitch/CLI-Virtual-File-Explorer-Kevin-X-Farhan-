package vfe;

public class BstTest {

    public static void run() {
        testInsertAndInorderOrder();
        testDuplicateAndNullRejection();
        testSearchAndVisitedCount();
        testRemoveLeafAndSingleChild();
        testRemoveTwoChildrenAndSuccessorWithRightChild();
        testRemoveRootEdgeCases();
        testSortedSkewedTreeHeightAndStability();
    }

    private static FsNode node(String name) {
    return new FsNode(0, name, FsNode.FILE, 0L, null, name);
}

    private static String inorderNames(Bst tree) {
        StringBuilder names = new StringBuilder();

        tree.inorder(new Visitor() {
            @Override
            public void visit(FsNode node) {
                if (names.length() > 0) {
                    names.append(',');
                }
                names.append(node.name);
            }
        });

        return names.toString();
}

    private static void testInsertAndInorderOrder() {
    Bst tree = new Bst();
        FsNode charlie = node("charlie");
        FsNode alpha = node("alpha");
        FsNode bravo = node("bravo");

        boolean inserted = tree.insert(charlie)
                && tree.insert(alpha)
                && tree.insert(bravo);

        TestRunner.check("BST insert beberapa node", inserted);
        TestRunner.check("BST size setelah insert", tree.size() == 3);
        TestRunner.check("BST inorder terurut",
                "alpha,bravo,charlie".equals(inorderNames(tree)));
        TestRunner.check("BST height sesuai bentuk pohon", tree.height() == 2);
    }

    private static void testDuplicateAndNullRejection() {
        Bst tree = new Bst();

        TestRunner.check("BST menolak insert null", !tree.insert(null));

        FsNode first = node("same");
        FsNode duplicate = node("same");

        TestRunner.check("BST menerima nama pertama", tree.insert(first));
        TestRunner.check("BST menolak nama duplikat", !tree.insert(duplicate));
        TestRunner.check("BST size tidak berubah setelah duplikat",
                tree.size() == 1);

        FsNode nullName = node(null);
        TestRunner.check("BST menolak node dengan nama null",
                !tree.insert(nullName));
        TestRunner.check("BST search null mengembalikan null",
                tree.search(null) == null);
        TestRunner.check("BST remove null mengembalikan false",
                !tree.remove(null));
        TestRunner.check("BST tetap berisi satu node", tree.size() == 1);
    }

    private static void testSearchAndVisitedCount() {
        Bst tree = new Bst();
        FsNode mike = node("mike");
        tree.insert(mike);
        tree.insert(node("golf"));
        tree.insert(node("tango"));
        tree.insert(node("delta"));
        tree.insert(node("juliet"));
        tree.insert(node("papa"));
        tree.insert(node("whiskey"));

        FsNode found = tree.search("papa");
        TestRunner.check("BST search menemukan node yang benar",
                found != null && found.name.equals("papa"));
        TestRunner.check("BST search mengunjungi tiga node",
                tree.visitedLast == 3);

        FsNode missing = tree.search("zulu");
        TestRunner.check("BST search nama yang tidak ada mengembalikan null",
                missing == null);
        TestRunner.check("BST counter search gagal tetap terhitung",
                tree.visitedLast == 3);

        tree.search(null);
        TestRunner.check("BST search null mereset counter",
                tree.visitedLast == 0);

        TestRunner.check("BST search root mengembalikan objek yang sama",
                tree.search("mike") == mike);
        TestRunner.check("BST search root mengunjungi satu node",
                tree.visitedLast == 1);
    }

    private static void testRemoveLeafAndSingleChild() {
        Bst tree = new Bst();
        tree.insert(node("mike"));
        tree.insert(node("golf"));
        tree.insert(node("tango"));
        tree.insert(node("delta"));
        FsNode juliet = node("juliet");
        tree.insert(juliet);

        TestRunner.check("BST remove leaf berhasil", tree.remove("delta"));
        TestRunner.check("BST leaf yang dihapus tidak ditemukan",
                tree.search("delta") == null);
        TestRunner.check("BST size setelah menghapus leaf",
                tree.size() == 4);

        TestRunner.check("BST remove node dengan satu anak berhasil",
                tree.remove("golf"));
        TestRunner.check("BST anak tetap ada setelah parent dihapus",
                tree.search("juliet") == juliet);
        TestRunner.check("BST size setelah menghapus node satu anak",
                tree.size() == 3);
        TestRunner.check("BST tetap terurut setelah penghapusan",
                "juliet,mike,tango".equals(inorderNames(tree)));

        TestRunner.check("BST remove nama yang tidak ada mengembalikan false",
                !tree.remove("not-found"));
        TestRunner.check("BST size tidak berubah saat remove gagal",
                tree.size() == 3);
    }

    private static void testRemoveTwoChildrenAndSuccessorWithRightChild() {
    }

    private static void testRemoveRootEdgeCases() {
    }

    private static void testSortedSkewedTreeHeightAndStability() {
    }
}