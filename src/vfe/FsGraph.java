package vfe;

public class FsGraph {
    public static final int CONTAIN = 1;
    public static final int SYMLINK = 2;

    public void addNode(int id) {
    }

    public void addEdge(int fromId, int toId, int type) {
    }

    public void removeEdgesTo(int targetId) {
    }

    public void removeContainEdge(int parentId, int childId) {
    }

    public void tree(int startId, boolean followLinks, Printer printer) {
    }
}