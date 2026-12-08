package vfe;

public class FsNode {
    public static final int FILE = 0;
    public static final int FOLDER = 1;
    public static final int LINK = 2;

    public int id;                  // unik, naik terus, tidak dipakai ulang
    public String name;
    public int type;                // FILE=0, FOLDER=1, LINK=2
    public long size;               // hanya untuk FILE, untuk FOLDER=0, untuk LINK=0
    public FsNode parent;           // null untuk root
    public String fullPath;         // path absolut kanonikal
    public Bst children;            // hanya untuk folder: BST isi folder (kunci =  nama)
    public int targetId;            // hanya untuk LINK: id node target
    public String targetPath;       // hanya untuk LINK: path target saat link dibuat
    public boolean deleted;         // true setelah rm (dipakai deteksi borken)

    public FsNode(int id, String name, int type, long size, FsNode parent, String fullPath) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.size = (type == FILE) ? size : 0L;
        this.parent = parent;
        this.fullPath = fullPath;
        this.children = (type == FOLDER) ? new Bst() : null;
        this.targetId = -1;
        this.targetPath = null;
        this.deleted = false;
    }
}