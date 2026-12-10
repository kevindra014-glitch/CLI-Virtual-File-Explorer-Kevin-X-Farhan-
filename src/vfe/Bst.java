package vfe;

public class Bst {
    private static class Node {
        private FsNode data;
        private Node left;
        private Node right;

        private Node(FsNode data) {
            this.data = data;
        }
    }

    private Node root;
    public int visitedLast;

    public boolean insert(FsNode node) {
        return false;
    }

    public FsNode search(String name) {
        return null;
    }

    public boolean remove(String name) {
        return false;
    }

    public void inorder(Visitor visitor) {
    }

    public int height() {
        return 0;
    }

    public int size() {
        return 0;
    }
}