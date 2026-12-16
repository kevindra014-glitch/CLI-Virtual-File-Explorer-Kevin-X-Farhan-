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

    private String cmdLs(String[] args) {
        if (args.length > 1) {
            throw new IllegalArgumentException("format: ls [path]");
        }

        FsNode directory = currentDir;
        if (args.length == 1) {
            directory = pathTable.get(resolvePath(args[0]));
        }

        if (directory == null || directory.deleted) {
            throw new IllegalArgumentException("path tidak ditemukan");
        }
        if (directory.type != FsNode.FOLDER) {
            throw new IllegalArgumentException("path bukan direktori");
        }

        StringBuilder output = new StringBuilder();
        directory.children.inorder(new Visitor() {
            @Override
            public void visit(FsNode node) {
                if (output.length() > 0) {
                    output.append(System.lineSeparator());
                }

                if (node.type == FsNode.FOLDER) {
                    output.append(node.name).append("/  (dir)");
                } else if (node.type == FsNode.FILE) {
                    output.append(node.name)
                            .append("  (file, ")
                            .append(node.size)
                            .append(')');
                } else {
                    output.append(node.name)
                            .append(" -> ")
                            .append(node.targetPath);

                    FsNode target = findNodeById(node.targetId);
                    if (target == null || target.deleted) {
                        output.append(" (broken)");
                    }
                }
            }
        });

        return output.toString();
    }

    private String cmdStat(String[] args) {
        requireArgumentCount(args, 1, "stat <path>");

        String path = resolvePath(args[0]);
        FsNode node = pathTable.get(path);

        if (node == null || node.deleted) {
            throw new IllegalArgumentException("path tidak ditemukan");
        }

        StringBuilder output = new StringBuilder();
        output.append("id: ").append(node.id)
                .append(System.lineSeparator())
                .append("name: ").append(node.name)
                .append(System.lineSeparator())
                .append("type: ").append(typeName(node.type))
                .append(System.lineSeparator())
                .append("size: ").append(node.size)
                .append(System.lineSeparator())
                .append("path: ").append(node.fullPath);

        if (node.type == FsNode.LINK) {
            FsNode target = findNodeById(node.targetId);
            output.append(System.lineSeparator())
                    .append("target: ")
                    .append(node.targetPath)
                    .append(System.lineSeparator())
                    .append("status: ")
                    .append(target == null || target.deleted ? "broken" : "active");
        }

        return output.toString();
    }

    private String cmdLn(String[] args) {
        requireArgumentCount(args, 2, "ln <target> <name>");
        validateEntryName(args[1]);

        String targetPath = resolvePath(args[0]);
        FsNode target = pathTable.get(targetPath);

        if (target == null || target.deleted) {
            throw new IllegalArgumentException("target tidak ditemukan");
        }

        ensureAvailableName(currentDir, args[1]);

        FsNode link = createNode(args[1], FsNode.LINK, 0L, currentDir);
        link.targetId = target.id;
        link.targetPath = target.fullPath;

        registerNode(link);
        return "";
    }

    private String cmdTree(String[] args) {
        boolean followLinks = false;

        if (args.length == 1 && "--follow-links".equals(args[0])) {
            followLinks = true;
        } else if (args.length != 0) {
            throw new IllegalArgumentException("format: tree [--follow-links]");
        }

        StringBuilder output = new StringBuilder();
        Printer printer = new Printer() {
            @Override
            public void print(String line) {
                if (output.length() > 0) {
                    output.append(System.lineSeparator());
                }
                output.append(line);
            }
        };

        FsGraph.NodeLabeler labeler = new FsGraph.NodeLabeler() {
            @Override
            public String label(int nodeId) {
                FsNode node = findNodeById(nodeId);
                if (node == null) {
                    return "<unknown:" + nodeId + ">";
                }

                if (node == root) {
                    return "/";
                }
                if (node.type == FsNode.FOLDER) {
                    return node.name + "/";
                }
                return node.name;
            }

            @Override
            public boolean isDeleted(int nodeId) {
                FsNode node = findNodeById(nodeId);
                return node == null || node.deleted;
            }
        };

        graph.tree(currentDir.id, followLinks, printer, labeler);
        return output.toString();
    }

    private String cmdFind(String[] args) {
        if (args.length != 2 || !"--size".equals(args[0])) {
            throw new IllegalArgumentException("format: find --size <min>..<max>");
        }

        String range = args[1];
        int separator = range.indexOf("..");

        if (separator <= 0
                || separator != range.lastIndexOf("..")
                || separator + 2 >= range.length()) {
            throw new IllegalArgumentException(
                    "format rentang harus <min>..<max>");
        }

        long min = parseNonNegativeLong(
                range.substring(0, separator), "batas minimum");
        long max = parseNonNegativeLong(
                range.substring(separator + 2), "batas maksimum");

        if (min > max) {
            throw new IllegalArgumentException(
                    "batas minimum tidak boleh lebih besar dari maksimum");
        }

        int[] ids = sizeIndex.rangeSearch(min, max);
        StringBuilder output = new StringBuilder();

        for (int id : ids) {
            FsNode node = findNodeById(id);
            if (node == null || node.deleted || node.type != FsNode.FILE) {
                continue;
            }

            if (output.length() > 0) {
                output.append(System.lineSeparator());
            }
            output.append(node.fullPath).append("  ").append(node.size);
        }

        return output.toString();
    }

    private String cmdRm(String[] args) {
        requireArgumentCount(args, 1, "rm <name>");

        String path = resolvePath(args[0]);
        FsNode target = pathTable.get(path);

        if (target == null || target.deleted || target == root) {
            throw new IllegalArgumentException("path tidak ditemukan");
        }

        if (target.parent != currentDir) {
            throw new IllegalArgumentException(
                    "node harus berada langsung di direktori saat ini");
        }

        if (target.type == FsNode.FOLDER) {
            throw new IllegalArgumentException(
                    "penghapusan direktori tidak didukung");
        }

        unregisterNode(target);
        return "";
    }

    private void registerNode(FsNode node) {
        if (node == null
                || node.parent == null
                || node.parent.type != FsNode.FOLDER
                || node.parent.deleted
                || node.id <= 0
                || node.id >= nextNodeId
                || node.type < FsNode.FILE
                || node.type > FsNode.LINK
                || node.fullPath == null
                || pathTable.get(node.fullPath) != null
                || findNodeById(node.id) != null
                || node.parent.children.search(node.name) != null) {
            throw new IllegalStateException("node tidak valid untuk diregistrasikan");
        }

        if (node.type == FsNode.FILE && node.size < 0L) {
            throw new IllegalArgumentException("ukuran file tidak boleh negatif");
        }

        if (!node.parent.children.insert(node)) {
            throw new IllegalStateException(
                    "gagal memasukkan node ke indeks direktori");
        }

        ensureNodeCapacity(node.id);
        nodesById[node.id] = node;
        pathTable.put(node.fullPath, node);
        graph.addNode(node.id);
        graph.addEdge(node.parent.id, node.id, FsGraph.CONTAIN);

        if (node.type == FsNode.FILE) {
            sizeIndex.insert(node.size, node.id);
        } else if (node.type == FsNode.LINK) {
            graph.addEdge(node.id, node.targetId, FsGraph.SYMLINK);
        }
    }

    private void unregisterNode(FsNode node) {
        FsNode parent = node.parent;

        if (node == null
                || parent == null
                || parent.type != FsNode.FOLDER
                || parent.children.search(node.name) != node
                || pathTable.get(node.fullPath) != node
                || node.deleted) {
            throw new IllegalStateException("node tidak valid untuk dihapus");
        }

        if (node.type == FsNode.FILE
                && !hasSizeIndexEntry(node.size, node.id)) {
            throw new IllegalStateException(
                    "file tidak ditemukan pada indeks ukuran");
        }

        if (!parent.children.remove(node.name)) {
            throw new IllegalStateException(
                    "gagal menghapus node dari indeks direktori");
        }

        pathTable.remove(node.fullPath);

        if (node.type == FsNode.FILE
                && !sizeIndex.markDeleted(node.size, node.id)) {
            throw new IllegalStateException(
                    "gagal menandai file terhapus pada indeks ukuran");
        }

        graph.removeContainEdge(parent.id, node.id);

        if (node.type == FsNode.LINK) {
            graph.removeOutgoingEdges(node.id);
        }

        node.deleted = true;
    }

    private boolean hasSizeIndexEntry(long size, int id) {
        int[] ids = sizeIndex.rangeSearch(size, size);
        for (int indexedId : ids) {
            if (indexedId == id) {
                return true;
            }
        }
        return false;
    }

    private FsNode createNode(
            String name,
            int type,
            long size,
            FsNode parent) {
        if (nextNodeId == Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "ID node sudah mencapai batas maksimum");
        }

        int id = nextNodeId++;
        String path = parent == root
                ? "/" + name
                : parent.fullPath + "/" + name;

        return new FsNode(id, name, type, size, parent, path);
    }

    private void ensureNodeCapacity(int id) {
        if (id < nodesById.length) {
            return;
        }

        int newCapacity = nodesById.length;
        while (newCapacity <= id) {
            newCapacity *= 2;
        }

        FsNode[] expanded = new FsNode[newCapacity];
        for (int i = 0; i < nodesById.length; i++) {
            expanded[i] = nodesById[i];
        }
        nodesById = expanded;
    }

    private FsNode findNodeById(int id) {
        if (id < 0 || id >= nodesById.length) {
            return null;
        }
        return nodesById[id];
    }

    private void ensureAvailableName(FsNode directory, String name) {
        if (directory.children.search(name) != null) {
            throw new IllegalArgumentException("nama sudah digunakan: " + name);
        }
    }

    private void validateEntryName(String name) {
        if (name == null
                || name.isEmpty()
                || ".".equals(name)
                || "..".equals(name)
                || name.indexOf('/') >= 0) {
            throw new IllegalArgumentException("nama file/folder tidak valid");
        }
    }

    private void requireArgumentCount(
            String[] args,
            int expected,
            String usage) {
        if (args.length != expected) {
            throw new IllegalArgumentException("format: " + usage);
        }
    }

    private long parseNonNegativeLong(String text, String label) {
        long value;
        try {
            value = Long.parseLong(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(label + " harus berupa angka");
        }

        if (value < 0L) {
            throw new IllegalArgumentException(label + " tidak boleh negatif");
        }
        return value;
    }

    private String resolvePath(String rawPath) {
        if (rawPath == null || rawPath.isEmpty()) {
            throw new IllegalArgumentException("path tidak boleh kosong");
        }

        String combined;
        if (rawPath.charAt(0) == '/') {
            combined = rawPath;
        } else if (currentDir == root) {
            combined = "/" + rawPath;
        } else {
            combined = currentDir.fullPath + "/" + rawPath;
        }

        String[] segments = new String[combined.length() + 1];
        int segmentCount = 0;
        int index = 0;

        while (index < combined.length()) {
            while (index < combined.length()
                    && combined.charAt(index) == '/') {
                index++;
            }

            int start = index;
            while (index < combined.length()
                    && combined.charAt(index) != '/') {
                index++;
            }

            if (start == index) {
                continue;
            }

            String segment = combined.substring(start, index);
            if (".".equals(segment)) {
                continue;
            }

            if ("..".equals(segment)) {
                if (segmentCount > 0) {
                    segmentCount--;
                }
                continue;
            }

            segments[segmentCount++] = segment;
        }

        if (segmentCount == 0) {
            return "/";
        }

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < segmentCount; i++) {
            result.append('/').append(segments[i]);
        }
        return result.toString();
    }

    private String[] tokenize(String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return new String[0];
        }

        String[] tokens = new String[trimmed.length()];
        int tokenCount = 0;
        int index = 0;

        while (index < trimmed.length()) {
            while (index < trimmed.length()
                    && Character.isWhitespace(trimmed.charAt(index))) {
                index++;
            }

            int start = index;
            while (index < trimmed.length()
                    && !Character.isWhitespace(trimmed.charAt(index))) {
                index++;
            }

            if (start < index) {
                tokens[tokenCount++] = trimmed.substring(start, index);
            }
        }

        String[] result = new String[tokenCount];
        for (int i = 0; i < tokenCount; i++) {
            result[i] = tokens[i];
        }
        return result;
    }

    private String typeName(int type) {
        if (type == FsNode.FOLDER) {
            return "FOLDER";
        }
        if (type == FsNode.FILE) {
            return "FILE";
        }
        return "LINK";
    }

    private static class LineCollector implements Printer {
        private String[] lines = new String[8];
        private int count;

        @Override
        public void print(String line) {
            if (count == lines.length) {
                String[] expanded = new String[lines.length * 2];
                for (int i = 0; i < lines.length; i++) {
                    expanded[i] = lines[i];
                }
                lines = expanded;
            }
            lines[count++] = line;
        }

        private boolean contains(String expected) {
            for (int i = 0; i < count; i++) {
                if (expected.equals(lines[i])) {
                    return true;
                }
            }
            return false;
        }
    }
}