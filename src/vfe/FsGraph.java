package vfe;

public class FsGraph {
    public static final int CONTAIN = 1;
    public static final int SYMLINK = 2;

    private static class Edge {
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

    private void renderNode(
            Vertex vertex,
            String indent,
            PathNode path,
            boolean followLinks,
            Printer printer) {
        printer.print(indent + vertex.id);
        renderEdges(vertex, indent, path, followLinks, printer);
    }

    private void renderEdges(
            Vertex vertex,
            String indent,
            PathNode path,
            boolean followLinks,
            Printer printer) {
        for (Edge edge = vertex.edges; edge != null; edge = edge.next) {
            Vertex target = findVertex(edge.targetId);
            if (target == null) {
                continue;
            }

            if (edge.type == CONTAIN) {
                if (contains(path, target.id)) {
                    printer.print(indent + "  " + target.id + " (cycle)");
                } else {
                    renderNode(
                            target,
                            indent + "  ",
                            new PathNode(target.id, path),
                            followLinks,
                            printer);
                }
            } else if (edge.type == SYMLINK) {
                String linkLine = indent + "  -> " + target.id;

                if (contains(path, target.id)) {
                    printer.print(linkLine + " (cycle)");
                } else {
                    printer.print(linkLine);
                    if (followLinks) {
                        renderEdges(
                                target,
                                indent + "    ",
                                new PathNode(target.id, path),
                                true,
                                printer);
                    }
                }
            }
        }
    }

    private boolean contains(PathNode path, int id) {
        for (PathNode current = path; current != null; current = current.previous) {
            if (current.id == id) {
                return true;
            }
        }
        return false;
    }

    private Vertex findVertex(int id) {
        for (Vertex vertex = vertices; vertex != null; vertex = vertex.next) {
            if (vertex.id == id) {
                return vertex;
            }
        }
        return null;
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