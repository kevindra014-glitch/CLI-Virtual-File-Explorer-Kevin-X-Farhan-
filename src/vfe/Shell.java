package vfe;

public class Shell {
    private final HashTable pathTable;
    private final BTree sizeIndex;
    private final FsGraph graph;
    private FsNode[] nodesById;
    private final FsNode root;
    private FsNode currentDir;
    private int nextNodeId;

    public Shell() {
        pathTable = new HashTable();
        sizeIndex = new BTree(16);
        graph = new FsGraph();
        nodesById = new FsNode[16];

        root = new FsNode(0, "/", FsNode.FOLDER, 0L, null, "/");
        currentDir = root;
        nextNodeId = 1;

        pathTable.put(root.fullPath, root);
        nodesById[0] = root;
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
                || root.type != FsNode.FOLDER) {
            return false;
        }

        int[] liveNodeCount = {1};
        boolean[] seenIds = new boolean[nodesById.length];
        seenIds[0] = true;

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
        }

        int liveFileCount = 0;
        for (int id = 0; id < nodesById.length; id++) {
            FsNode node = nodesById[id];
            if (node != null && !node.deleted && node.type == FsNode.FILE) {
                liveFileCount++;
                if (!seenIndexedIds[id]) {
                    return false;
                }
            }
        }

        if (indexedIds.length != liveFileCount || sizeIndex.size() != liveFileCount) {
            return false;
        }

        return true;
    }
}