package vfe;

public class FsGraph {
    public static final int CONTAIN = 1;
    public static final int SYMLINK = 2;

    private static class Egde {
        private int targetId;
        private int type;
        private Edge next; 
    
        private Edge(int targetId, int type, Edge next) {
            this.targetId = targetId;
            this.type = type;
            this.next = next;
        }
    }

    private static class Vertex {
        private int id;
        private Edge edges;
        private Vertex next;

        private Vertex(int id, Vertex next) {
            this.id = id;
            this.next = next;
        }
    }

    private static class PathNode {
        private int id;
        private PathNode previous;

        private PathNode(int id, PathNode previous) {
            this.id = id;
            this.previous = previous;
        }
    }

    private Vertex vertices;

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