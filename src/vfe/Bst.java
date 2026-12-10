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
    private int visitedLast;
    private int size;

    public boolean insert(FsNode node) {
        visitedLast = 0;

        if (node == null || node.name == null) {
            return false;
        }

        if (root == null) {
            root = new Node(node);
            size++;
            visitedLast = 1;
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
                    current.left = new Node(node);
                    size++;
                    visitedLast++;
                    return true;
                }
                current = current.left;
            } else {
                if (current.right == null) {
                    current.right = new Node(node);
                    size++;
                    visitedLast++;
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

    public int visitedLast() {
        return visitedLast;
    }

    public boolean remove(String name) {
        if (name == null) {
            return false;
        }

        boolean[] removed = {false};
        root = removeRec(root, name, removed);

        if (removed[0]) {
            size--;
        }

        return removed[0];
    }

    private Node removeRec(Node current, String name, boolean[] removed) {
        if (current == null) {
            return null;
        }

        int cmp = name.compareTo(current.data.name);

        if (cmp < 0) {
            current.left = removeRec(current.left, name, removed);
        } else if (cmp > 0) {
            current.right = removeRec(current.right, name, removed);
        } else {
            removed[0] = true;

            if (current.left == null) {
                return current.right;
            }

            if (current.right == null) {
                return current.left;
            }

            Node minimum = findMin(current.right);
            current.data = minimum.data;
            current.right = removeMin(current.right);
        }

        return current;
    }

    private Node findMin(Node current) {
        while (current.left != null) {
            current = current.left;
        }
        return current;
    }

    private Node removeMin(Node current) {
        if (current.left == null) {
            return current.right;
        }

        current.left = removeMin(current.left);
        return current;
    }

    public void inorder(Visitor visitor) {
        if (visitor == null) {
            return;
        }

        inorderRec(root, visitor);
    }

    private void inorderRec(Node current, Visitor visitor) {
        if (current == null) {
            return;
        }

        inorderRec(current.left, visitor);
        visitor.visit(current.data);
        inorderRec(current.right, visitor);
    }

    public int height() {
        return heightRec(root);
    }

    private int heightRec(Node current) {
        if (current == null) {
            return 0;
        }

        return 1 + Math.max(
                heightRec(current.left),
                heightRec(current.right));
    }

    public int size() {
        return size;
    }
}