package vfe;

public class Shell {
    private static final int DEFAULT_BTREE_ORDER = 16;

    private final HashTable pathTable;
    private final BTree sizeIndex;
    private final FsGraph graph;
    private FsNode[] nodesById;
    private final FsNode root;
    private FsNode currentDir;
    private int nextNodeId;

    public Shell() {
        this(DEFAULT_BTREE_ORDER);
    }

    public Shell(int bTreeOrder) {
        pathTable = new HashTable();
        sizeIndex = new BTree(bTreeOrder);
        graph = new FsGraph();
        nodesById = new FsNode[16];

        root = new FsNode(0, "/", FsNode.FOLDER, 0L, null, "/");
        currentDir = root;
        nextNodeId = 1;

        pathTable.put(root.fullPath, root);
        nodesById[root.id] = root;
        graph.addNode(root.id);
    }

    public String getCurrentPath() {
        return currentDir.fullPath;
    }

    public String execute(String line) {
        if (line == null) {
            return "Error: input tidak boleh null";
        }

        String[] tokens = tokenize(line);
        if (tokens.length == 0) {
            return "";
        }

        String[] args = new String[tokens.length - 1];
        for (int i = 1; i < tokens.length; i++) {
            args[i - 1] = tokens[i];
        }

        try {
            switch (tokens[0]) {
                case "mkdir":
                    return cmdMkdir(args);
                case "touch":
                    return cmdTouch(args);
                case "cd":
                    return cmdCd(args);
                case "ls":
                    return cmdLs(args);
                case "stat":
                    return cmdStat(args);
                case "ln":
                    return cmdLn(args);
                case "tree":
                    return cmdTree(args);
                case "find":
                    return cmdFind(args);
                case "rm":
                    return cmdRm(args);
                case "exit":
                    requireArgumentCount(args, 0, "exit");
                    return "";
                default:
                    throw new IllegalArgumentException(
                            "perintah tidak dikenal: " + tokens[0]);
            }
        } catch (IllegalArgumentException exception) {
            return "Error: " + exception.getMessage();
        }
    }

    public boolean checkConsistency() {
        if (!sizeIndex.validate()
                || nodesById.length == 0
                || nodesById[0] != root
                || pathTable.get("/") != root
                || root.parent != null
                || root.type != FsNode.FOLDER
                || root.deleted) {
            return false;
        }

        int[] liveNodeCount = {1};
        boolean[] seenIds = new boolean[nodesById.length];
        seenIds[root.id] = true;

        if (!checkFolderConsistency(root, liveNodeCount, seenIds)) {
            return false;
        }

        if (pathTable.size() != liveNodeCount[0]) {
            return false;
        }

        int[] indexedIds = sizeIndex.rangeSearch(0L, Long.MAX_VALUE);
        boolean[] seenIndexedIds = new boolean[nodesById.length];

        for (int id : indexedIds) {
            if (id < 0 || id >= nodesById.length || seenIndexedIds[id]) {
                return false;
            }

            FsNode node = nodesById[id];
            if (node == null
                    || node.deleted
                    || node.type != FsNode.FILE
                    || pathTable.get(node.fullPath) != node) {
                return false;
            }

            seenIndexedIds[id] = true;

            boolean foundAtExpectedSize = false;
            int[] sameSizeIds = sizeIndex.rangeSearch(node.size, node.size);
            for (int sameSizeId : sameSizeIds) {
                if (sameSizeId == id) {
                    foundAtExpectedSize = true;
                    break;
                }
            }

            if (!foundAtExpectedSize) {
                return false;
            }
        }

        int liveFileCount = 0;
        for (int id = 0; id < nodesById.length; id++) {
            FsNode node = nodesById[id];

            if (node == null) {
                continue;
            }

            if (node.deleted) {
                if (pathTable.get(node.fullPath) == node) {
                    return false;
                }
                continue;
            }

            if (node.type == FsNode.FILE) {
                liveFileCount++;
                if (!seenIndexedIds[id]) {
                    return false;
                }
            }
        }

        return indexedIds.length == liveFileCount
                && sizeIndex.size() == liveFileCount;
    }

    private boolean checkFolderConsistency(
            FsNode folder,
            int[] liveNodeCount,
            boolean[] seenIds) {
        if (folder.type != FsNode.FOLDER || folder.children == null) {
            return false;
        }

        int[] directChildCount = {0};
        boolean[] valid = {true};

        folder.children.inorder(new Visitor() {
            @Override
            public void visit(FsNode child) {
                directChildCount[0]++;

                if (child == null
                        || child.deleted
                        || child.id < 0
                        || child.id >= nodesById.length
                        || nodesById[child.id] != child
                        || seenIds[child.id]
                        || child.parent != folder
                        || pathTable.get(child.fullPath) != child
                        || !expectedPath(folder, child).equals(child.fullPath)) {
                    valid[0] = false;
                    return;
                }

                seenIds[child.id] = true;
                liveNodeCount[0]++;

                if (!graphHasDirectEdge(folder.id, child.id, FsGraph.CONTAIN)) {
                    valid[0] = false;
                    return;
                }

                if (child.type == FsNode.FOLDER) {
                    if (!checkFolderConsistency(child, liveNodeCount, seenIds)) {
                        valid[0] = false;
                    }
                } else if (child.type == FsNode.FILE) {
                    if (child.size < 0L) {
                        valid[0] = false;
                    }
                } else if (child.type == FsNode.LINK) {
                    if (child.targetPath == null) {
                        valid[0] = false;
                        return;
                    }

                    FsNode target = findNodeById(child.targetId);
                    if (target == null
                            || !child.targetPath.equals(target.fullPath)
                            || !graphHasDirectEdge(
                                    child.id,
                                    child.targetId,
                                    FsGraph.SYMLINK)) {
                        valid[0] = false;
                    }
                } else {
                    valid[0] = false;
                }
            }
        });

        return valid[0] && folder.children.size() == directChildCount[0];
    }

    private boolean graphHasDirectEdge(int fromId, int toId, int edgeType) {
        LineCollector collector = new LineCollector();

        try {
            graph.tree(fromId, false, collector);
        } catch (IllegalArgumentException exception) {
            return false;
        }

        String expectedLine = edgeType == FsGraph.SYMLINK
                ? "  -> " + toId
                : "  " + toId;

        return collector.contains(expectedLine)
                || collector.contains(expectedLine + " (cycle)")
                || collector.contains(expectedLine + " (broken)");
    }

    private String expectedPath(FsNode parent, FsNode child) {
        return parent == root
                ? "/" + child.name
                : parent.fullPath + "/" + child.name;
    }

    private String cmdMkdir(String[] args) {
        requireArgumentCount(args, 1, "mkdir <name>");
        validateEntryName(args[0]);
        ensureAvailableName(currentDir, args[0]);

        FsNode node = createNode(args[0], FsNode.FOLDER, 0L, currentDir);
        registerNode(node);
        return "";
    }

    private String cmdTouch(String[] args) {
        if (args.length != 1 && args.length != 3) {
            throw new IllegalArgumentException(
                    "format: touch <name> [--size <n>]");
        }

        validateEntryName(args[0]);
        ensureAvailableName(currentDir, args[0]);

        long size = 0L;
        if (args.length == 3) {
            if (!"--size".equals(args[1])) {
                throw new IllegalArgumentException("format ukuran: --size <n>");
            }
            size = parseNonNegativeLong(args[2], "ukuran file");
        }

        FsNode node = createNode(args[0], FsNode.FILE, size, currentDir);
        registerNode(node);
        return "";
    }

    private String cmdCd(String[] args) {
        requireArgumentCount(args, 1, "cd <path>");

        String path = resolvePath(args[0]);
        FsNode node = pathTable.get(path);

        if (node == null || node.deleted) {
            throw new IllegalArgumentException("path tidak ditemukan");
        }

        if (node.type == FsNode.LINK) {
            node = findNodeById(node.targetId);
            if (node == null || node.deleted) {
                throw new IllegalArgumentException("link rusak");
            }
        }

        if (node.type != FsNode.FOLDER) {
            throw new IllegalArgumentException("path bukan direktori");
        }

        currentDir = node;
        return "";
    }
}