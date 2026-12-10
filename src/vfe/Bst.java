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
        visitedLast = 0;

        if (node == null || node.name == null) {
            return false;
        }

        if (root == null) {
            visitedLast = 1;
            root = new Node(node);
            return true;
        }

        Node current = root;

        while (true) {
            visitedLast++;

            int cmp = node.name.compareTo(current.data.name);

            if (cmp == 0) {
                return false;
            }

            if (cmp < 0) {
                if (current.left == null) {
                    visitedLast++;
                    current.left = new Node(node);
                    return true;
                }
                current = current.left;
            } else {
                if (current.right == null) {
                    visitedLast++;
                    current.right = new Node(node);
                    return true;
                }
                current = current.right;
            }
        }
    }

    public FsNode search(String name) {
        visitedLast = 0;

        if (name == null) {
            return null;
        }

        Node current = root;

        while (current != null) {
            visitedLast++;

            int cmp = name.compareTo(current.data.name);

            if (cmp == 0) {
                return current.data;
            }

            if (cmp < 0) {
                current = current.left;
            } else {
                current = current.right;
            }
        }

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