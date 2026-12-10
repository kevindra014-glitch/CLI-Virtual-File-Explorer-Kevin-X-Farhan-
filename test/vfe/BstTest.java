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
    }

    private static void testRemoveLeafAndSingleChild() {
    }

    private static void testRemoveTwoChildrenAndSuccessorWithRightChild() {
    }

    private static void testRemoveRootEdgeCases() {
    }

    private static void testSortedSkewedTreeHeightAndStability() {
    }
}