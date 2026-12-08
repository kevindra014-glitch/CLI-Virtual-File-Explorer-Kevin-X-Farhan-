# CLI Virtual File Explorer (VFE)

Implementasi sistem berkas virtual berbasis memori (*in-memory*) dengan antarmuka baris perintah (CLI) untuk studi kasus mata kuliah **Algoritma dan Struktur Data** Program Studi Sistem dan Teknologi Informasi, Universitas Negeri Jakarta.

Program ini membangun empat struktur data utama secara mandiri (tanpa library `Map`, `Tree`, atau `Graph` bawaan Java):
1. **Hash Table (Separate Chaining)**: Indeks lookup cepat dari path absolut menuju objek `FsNode`.
2. **Binary Search Tree (BST)**: Penyimpanan isi direktori per folder secara terurut leksikografis.
3. **B-Tree**: Indeks global ukuran file `(size, nodeId)` untuk pencarian rentang (*range query*).
4. **Directed Graph (Adjacency List)**: Pemodelan relasi hierarki (`CONTAIN`) dan *symbolic link* (`SYMLINK`).

---

## Pembagian Peran Tim

* **Anggota A (Lookup & Shell) — Kevindra Raditya Luthfiansyah (Kevin)**
  * Struktur Data: `HashTable.java` & `Bst.java`
  * Command CLI: `mkdir`, `touch`, `cd`, `ls`, `stat`
  * Eksperimen 1: Analisis tinggi BST & rata-rata node dikunjungi (data terurut vs acak)
* **Anggota B (Index & Graph) — Farhan Nabil Widodo (Farhan)**
  * Struktur Data: `BTree.java` & `FsGraph.java`
  * Command CLI: `find --size`, `ln`, `tree --follow-links`
  * Eksperimen 2: Analisis jumlah node dikunjungi & perbandingan key pada B-Tree order 3, 16, dan 128
* **Bersama**: Implementasi `rm` (konsistensi 4 indeks), parser command, `checkConsistency()`, laporan analisis, dan video demo.

---

## Cara Build dan Menjalankan Program

### 1. Kompilasi (Build)
* **Windows:**
  ```bat
  build.bat
  ```
* **Linux / macOS:**
  ```bash
  chmod +x build.sh
  ./build.sh
  ```

### 2. Menjalankan CLI Virtual File Explorer
```bash
java -cp out vfe.Main
```

### 3. Menjalankan Unit Test & Tes Integrasi
```bash
java -cp out vfe.TestRunner
```

### 4. Menjalankan Eksperimen
* **Eksperimen 1 (BST Terurut vs Acak, n = 1000, seed = `42..51` / 10 variasi seed):**
  ```bash
  java -cp out vfe.exp.Exp1Bst
  ```
* **Eksperimen 2 (B-Tree Order 3, 16, 128, n = 10000, ukuran acak 0..100000, seed = 42):**
  ```bash
  java -cp out vfe.exp.Exp2BTree
  ```

---

## Daftar Command & Contoh Penggunaan

| Command | Deskripsi |
| :--- | :--- |
| `mkdir <name>` | Membuat folder baru di direktori saat ini (*current working directory*). |
| `touch <name> --size <n>` | Membuat file baru berukuran `n` byte (default `0` jika `--size` tidak disertakan). |
| `cd <path>` | Berpindah direktori kerja (mendukung path absolut `/...`, relatif, `.`, dan `..`). |
| `ls` | Menampilkan isi folder saat ini secara terurut alfabetis (*inorder traversal* BST). |
| `stat <path>` | Menampilkan metadata lengkap node (ID, nama, tipe, ukuran, path, target link & status *broken*). |
| `ln <target> <name>` | Membuat *symbolic link* bernama `<name>` yang menunjuk ke `<target>`. |
| `tree [--follow-links]` | Menampilkan pohon direktori dari posisi saat ini; opsi `--follow-links` menelusuri symlink dengan deteksi *cycle*. |
| `find --size <min>..<max>` | Mencari seluruh file hidup dengan ukuran dalam rentang inklusif `[min, max]`. |
| `rm <name>` | Menghapus file atau link di direktori saat ini dari seluruh indeks. |
| `exit` | Keluar dari program. |

### Contoh Sesi Interaktif
```text
/> mkdir docs
/> cd docs
/docs> touch a.txt --size 120
/docs> touch b.txt --size 500
/docs> touch c.txt --size 500
/docs> ls
a.txt  (file, 120)
b.txt  (file, 500)
c.txt  (file, 500)
/docs> find --size 120..500
/docs/a.txt  120
/docs/b.txt  500
/docs/c.txt  500
/docs> ln /docs/a.txt shortcut
/docs> ln / up
/docs> tree --follow-links
docs/
  a.txt
  b.txt
  c.txt
  shortcut -> /docs/a.txt
  up -> / (cycle)
/docs> rm a.txt
/docs> ls
b.txt  (file, 500)
c.txt  (file, 500)
shortcut -> /docs/a.txt (broken)
up -> /
/docs> stat /docs/a.txt
Error: path tidak ditemukan
```

---

## Keputusan Desain

| Aspek | Keputusan & Alasan |
| :--- | :--- |
| **Definisi Order B-Tree** | Menggunakan definisi **Knuth**: order $m$ berarti setiap node memiliki maksimum $m$ anak dan maksimum $m - 1$ key (minimal $\lceil m/2 \rceil$ anak untuk node non-root). Contoh: order 3 adalah *2-3 tree* (maksimum 2 key per node). |
| **Key B-Tree** | Pasangan komposit `(size, id)` karena banyak file dapat memiliki ukuran yang sama; ID unik menjamin urutan total dan memungkinkan *lazy deletion* pada satu file spesifik. |
| **ID Node** | Menggunakan counter monotonik naik (`0, 1, 2, ...`). ID **tidak pernah dipakai ulang** setelah `rm` untuk mencegah tabrakan dengan entri *lazy-deleted* di B-Tree dan ambiguitas *broken link*. |
| **Format Path** | Seluruh path dinormalisasi menjadi bentuk absolut kanonik diawali `/` tanpa trailing `/` (kecuali root `/`). Segmen `.` dan `..` diselesaikan sebelum lookup ke Hash Table. |
| **Penghapusan Folder (`rm`)** | `rm` hanya menghapus **file** atau **link**. Jika target berupa folder, command ditolak dengan pesan error yang jelas. |
| **Validasi Nama & Ukuran** | Nama tidak boleh kosong, mengandung `/`, atau bernilai `.` maupun `..`. Duplikat nama dalam folder yang sama ditolak. Ukuran file bertipe `long` dan harus $\ge 0$. |
| **Pengindeksan Link** | Hanya objek bertipe `FILE` yang dimasukkan ke B-Tree. `FOLDER` dan `LINK` tidak diindeks berdasarkan ukuran. |
| **Navigasi `cd` ke Link** | `cd` ke link diizinkan apabila targetnya masih hidup (`!deleted`) dan bertipe `FOLDER`; jika target berupa file atau *broken*, perintah ditolak. |
| **Deteksi Cycle pada `tree`** | Menggunakan array `onPath` (himpunan node pada jalur rekursi aktif) dengan mekanisme *backtracking* (`onPath[id] = false` saat kembali). Dengan demikian, target yang dirujuk oleh dua link berbeda (*diamond*) tetap tampil pada masing-masing cabang, sedangkan siklus berulang ditandai `(cycle)`. |
| **Kebijakan Broken Link** | Saat file target dihapus dengan `rm`, node target ditandai `deleted = true` dan *symlink* tidak ikut dihapus. Perintah `ls`, `stat`, dan `tree` memeriksa flag `deleted` untuk menampilkan status `(broken)`. |

---

## Kontrak Antarmuka Antar Modul

```java
// HashTable (Orang A)
void put(String path, FsNode n)
FsNode get(String path)
FsNode remove(String path)
int size(); int capacity();

// Bst (Orang A)
boolean insert(FsNode n)
FsNode search(String name)
boolean remove(String name)
void inorder(Visitor v)
int height(); int visitedLast;

// BTree (Orang B)
BTree(int order)
void insert(long size, int id)
boolean markDeleted(long size, int id)
List<Integer> rangeSearch(long min, long max)
int visitedLast; int height();

// FsGraph (Orang B)
void addNode(int id)
void addEdge(int from, int to, int kind)
void removeEdgesTo(int id, int kind)
void removeContainEdge(int parentId, int childId)
void tree(int startId, boolean followLinks, Printer p)
```

---

## Batasan yang Diketahui (*Known Limitations*)

1. Perintah `rm` tidak mendukung penghapusan direktori (`FOLDER`).
2. Nama file/folder tidak mendukung karakter spasi (pemecahan argumen berbasis spasi).
3. Rentang `find --size <min>..<max>` mewajibkan kedua batas eksplisit diisi dan `min <= max` (format terbuka seperti `..500` atau `500..` ditolak).
4. Penghapusan di B-Tree menggunakan *lazy deletion* (`deleted = true`) tanpa penggabungan node (*merge/redistribute*).

---

## Video Demo & Transparansi Penggunaan AI

* **Link Video Demo (YouTube Unlisted)**: *Akan ditambahkan setelah tahap pengujian & integrasi selesai (maks. 10 menit).*
* **Transparansi AI**: Seluruh penggunaan AI sebagai mitra diskusi desain, debugging, maupun tinjauan analisis dicatat secara lengkap dan jujur pada file [`AI_DISCLOSURE.md`](AI_DISCLOSURE.md).