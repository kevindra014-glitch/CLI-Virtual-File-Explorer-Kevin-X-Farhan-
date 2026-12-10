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
        TestRunner.check("BST height sesuai bentuk pohon", tree.height() == 3);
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
                tree.visitedLast() == 3);

        FsNode missing = tree.search("zulu");
        TestRunner.check("BST search nama yang tidak ada mengembalikan null",
                missing == null);
        TestRunner.check("BST counter search gagal tetap terhitung",
                tree.visitedLast() == 3);

        tree.search(null);
        TestRunner.check("BST search null mereset counter",
                tree.visitedLast() == 0);

        TestRunner.check("BST search root mengembalikan objek yang sama",
                tree.search("mike") == mike);
        TestRunner.check("BST search root mengunjungi satu node",
                tree.visitedLast() == 1);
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
    Bst tree = new Bst();
        tree.insert(node("mike"));
        tree.insert(node("golf"));
        tree.insert(node("tango"));

        FsNode papa = node("papa");
        FsNode romeo = node("romeo");
        tree.insert(papa);
        tree.insert(romeo);

        TestRunner.check("BST remove node dengan dua anak berhasil",
                tree.remove("mike"));
        TestRunner.check("BST successor menggantikan node yang dihapus",
                tree.search("papa") == papa);
        TestRunner.check("BST anak kanan successor tetap ada",
                tree.search("romeo") == romeo);
        TestRunner.check("BST nama lama tidak ditemukan",
                tree.search("mike") == null);
        TestRunner.check("BST inorder benar setelah remove dua anak",
                "golf,papa,romeo,tango".equals(inorderNames(tree)));
        TestRunner.check("BST size benar setelah remove dua anak",
                tree.size() == 4);
    }

    private static void testRemoveRootEdgeCases() {
        Bst emptyTree = new Bst();
        TestRunner.check("BST remove dari pohon kosong",
                !emptyTree.remove("root"));
        TestRunner.check("BST pohon kosong memiliki height 0",
                emptyTree.height() == 0);

        Bst singleNodeTree = new Bst();
        singleNodeTree.insert(node("root"));
        TestRunner.check("BST remove root tunggal",
                singleNodeTree.remove("root"));
        TestRunner.check("BST kosong setelah root tunggal dihapus",
                singleNodeTree.size() == 0 && singleNodeTree.height() == 0);

        Bst leftChildTree = new Bst();
        FsNode leftChild = node("alpha");
        leftChildTree.insert(node("bravo"));
        leftChildTree.insert(leftChild);
        TestRunner.check("BST remove root dengan anak kiri",
                leftChildTree.remove("bravo"));
        TestRunner.check("BST anak kiri menjadi root",
                leftChildTree.search("alpha") == leftChild
                        && leftChildTree.size() == 1);

        Bst rightChildTree = new Bst();
        FsNode rightChild = node("charlie");
        rightChildTree.insert(node("bravo"));
        rightChildTree.insert(rightChild);
        TestRunner.check("BST remove root dengan anak kanan",
                rightChildTree.remove("bravo"));
        TestRunner.check("BST anak kanan menjadi root",
                rightChildTree.search("charlie") == rightChild
                        && rightChildTree.size() == 1);
    }

    private static void testSortedSkewedTreeHeightAndStability() {
        Bst tree = new Bst();
        final int count = 1000;

        boolean allInserted = true;
        for (int i = 0; i < count; i++) {
            if (!tree.insert(node(sortedKey(i)))) {
                allInserted = false;
                break;
            }
        }

        TestRunner.check("BST insert 1000 nama terurut",
                allInserted && tree.size() == count);
        TestRunner.check("BST height pohon miring 1000 node",
                tree.height() == count);

        FsNode last = tree.search(sortedKey(count - 1));
        TestRunner.check("BST search node terakhir pada pohon miring",
                last != null && last.name.equals(sortedKey(count - 1)));
        TestRunner.check("BST search mengunjungi 1000 node",
                tree.visitedLast() == count);

        TestRunner.check("BST inorder pohon miring berisi semua node",
                countNames(tree) == count);
    }

    private static int countNames(Bst tree) {
        final int[] count = {0};

        tree.inorder(new Visitor() {
            @Override
            public void visit(FsNode node) {
                count[0]++;
            }
        });

        return count[0];
    }

    private static String sortedKey(int value) {
        String number = Integer.toString(value);
        StringBuilder key = new StringBuilder("node-");

        for (int i = number.length(); i < 4; i++) {
            key.append('0');
        }

        return key.append(number).toString();
    }
}