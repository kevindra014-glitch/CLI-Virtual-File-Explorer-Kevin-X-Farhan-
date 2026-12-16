package vfe;

public class FsGraph {
    public static final int CONTAIN = 1;
    public static final int SYMLINK = 2;

    public interface NodeLabeler {
        String label(int nodeId);

        boolean isDeleted(int nodeId);
    }

    private static final NodeLabeler ID_LABELER = new NodeLabeler() {
        @Override
        public String label(int nodeId) {
            return Integer.toString(nodeId);
        }

        @Override
        public boolean isDeleted(int nodeId) {
            return false;
        }
    };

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

    private Vertex vertices;

    public void addNode(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("ID node tidak boleh negatif");
        }

        if (findVertex(id) == null) {
            vertices = new Vertex(id, vertices);
        }
    }

    public void addEdge(int fromId, int toId, int type) {
        if (type != CONTAIN && type != SYMLINK) {
            throw new IllegalArgumentException("Jenis edge tidak valid: " + type);
        }

        Vertex from = findVertex(fromId);
        Vertex to = findVertex(toId);

        if (from == null || to == null) {
            throw new IllegalArgumentException(
                    "Node sumber dan target harus sudah ada");
        }

        for (Edge edge = from.edges; edge != null; edge = edge.next) {
            if (edge.targetId == toId && edge.type == type) {
                return;
            }
        }

        from.edges = new Edge(toId, type, from.edges);
    }

    public void removeEdgesTo(int targetId) {
        for (Vertex vertex = vertices; vertex != null; vertex = vertex.next) {
            Edge previous = null;
            Edge current = vertex.edges;

            while (current != null) {
                if (current.targetId == targetId) {
                    if (previous == null) {
                        vertex.edges = current.next;
                    } else {
                        previous.next = current.next;
                    }

                    current = previous == null ? vertex.edges : previous.next;
                } else {
                    previous = current;
                    current = current.next;
                }
            }
        }
    }

    public void removeContainEdge(int parentId, int childId) {
        Vertex parent = findVertex(parentId);
        if (parent == null) {
            return;
        }

        Edge previous = null;
        Edge current = parent.edges;

        while (current != null) {
            if (current.targetId == childId && current.type == CONTAIN) {
                if (previous == null) {
                    parent.edges = current.next;
                } else {
                    previous.next = current.next;
                }
                return;
            }

            previous = current;
            current = current.next;
        }
    }

    public void removeOutgoingEdges(int nodeId) {
        Vertex vertex = findVertex(nodeId);
        if (vertex != null) {
            vertex.edges = null;
        }
    }

    public void tree(int startId, boolean followLinks, Printer printer) {
        tree(startId, followLinks, printer, ID_LABELER);
    }

    public void tree(
            int startId,
            boolean followLinks,
            Printer printer,
            NodeLabeler labeler) {
        if (printer == null) {
            throw new IllegalArgumentException("Printer tidak boleh null");
        }
        if (labeler == null) {
            throw new IllegalArgumentException("NodeLabeler tidak boleh null");
        }

        Vertex start = findVertex(startId);
        if (start == null) {
            throw new IllegalArgumentException(
                    "Node awal tidak ditemukan: " + startId);
        }

        renderNode(
                start,
                "",
                new PathNode(start.id, null),
                followLinks,
                printer,
                labeler);
    }

    private void renderNode(
            Vertex vertex,
            String indent,
            PathNode path,
            boolean followLinks,
            Printer printer,
            NodeLabeler labeler) {
        printer.print(indent + labeler.label(vertex.id));
        renderEdges(vertex, indent, path, followLinks, printer, labeler);
    }

    private void renderEdges(
            Vertex vertex,
            String indent,
            PathNode path,
            boolean followLinks,
            Printer printer,
            NodeLabeler labeler) {
        for (Edge edge = vertex.edges; edge != null; edge = edge.next) {
            Vertex target = findVertex(edge.targetId);

            if (edge.type == CONTAIN) {
                if (target == null) {
                    continue;
                }

                String targetLabel = labeler.label(target.id);
                if (contains(path, target.id)) {
                    printer.print(indent + "  " + targetLabel + " (cycle)");
                } else {
                    renderNode(
                            target,
                            indent + "  ",
                            new PathNode(target.id, path),
                            followLinks,
                            printer,
                            labeler);
                }
            } else if (edge.type == SYMLINK) {
                String linkLine = indent + "  -> " + labeler.label(edge.targetId);

                if (target == null || labeler.isDeleted(edge.targetId)) {
                    printer.print(linkLine + " (broken)");
                } else if (contains(path, target.id)) {
                    printer.print(linkLine + " (cycle)");
                } else {
                    printer.print(linkLine);

                    if (followLinks) {
                        renderEdges(
                                target,
                                indent + "    ",
                                new PathNode(target.id, path),
                                true,
                                printer,
                                labeler);
                    }
                }
            }
        }
    }

    private boolean contains(PathNode path, int id) {
        for (PathNode current = path;
                current != null;
                current = current.previous) {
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
}