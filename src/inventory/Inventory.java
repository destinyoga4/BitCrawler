package inventory;

import static colour.ConsoleColour.*;

import entity.Player;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;

/**
 * Mengelola penyimpanan item pemain menggunakan Binary Search Tree (InventoryBST),
 * pengurutan multi-kriteria menggunakan Merge Sort O(n log n) stabil,
 * serta antarmuka menu konsol [I] Inventory.
 */
public class Inventory {

    /**
     * Node Binary Search Tree sesuai spesifikasi data (Tabel 6.1).
     * Digunakan bersama oleh InventoryBST (kunci itemId) dan DropTableBST (kunci dropKey).
     */
    public static class BSTNode {
        public int key;
        public Item item;
        public BSTNode left;
        public BSTNode right;

        public BSTNode(int key, Item item) {
            this.key = key;
            this.item = item;
            this.left = null;
            this.right = null;
        }
    }

    // Konstanta kriteria Merge Sort (5 kriteria spesifikasi + default Inorder BST)
    public static final int SORT_DEFAULT_ID = 0;
    public static final int SORT_BY_NAME = 1;
    public static final int SORT_BY_RARITY = 2;
    public static final int SORT_BY_PRICE = 3;
    public static final int SORT_BY_POWER = 4;
    public static final int SORT_BY_NEWEST = 5;

    // Atribut internal BST #1: InventoryBST
    private BSTNode root;
    private int size;
    private int acquiredCounter;
    private final Random idRandom;
    private final Set<Integer> usedIds;

    public Inventory() {
        this.root = null;
        this.size = 0;
        this.acquiredCounter = 0;
        this.idRandom = new Random();
        this.usedIds = new HashSet<>();
    }

    // =========================================================================
    // BST #1: OPERASI INVENTORY BST (INSERT, SEARCH, DELETE 3 KASUS, INORDER)
    // =========================================================================

    /**
     * Membuat salinan item dari katalog DropTableBST dengan itemId unik baru,
     * lalu menyisipkannya ke dalam InventoryBST.
     */
    public Item addFromCatalog(Item template) {
        if (template == null) {
            return null;
        }
        int uniqueId = generateUniqueItemId();
        acquiredCounter++;
        Item newItem = template.createCopy(uniqueId, acquiredCounter);
        insert(newItem);
        return newItem;
    }

    // Menghasilkan itemId unik 3-digit (100-999, meluas otomatis jika penuh) agar BST bercabang seimbang
    private int generateUniqueItemId() {
        int upperBound = Math.max(999, 100 + usedIds.size() * 2);
        int span = upperBound - 100 + 1;
        int candidate;
        do {
            candidate = 100 + idRandom.nextInt(span);
        } while (usedIds.contains(candidate));
        usedIds.add(candidate);
        return candidate;
    }

    /**
     * Menyisipkan Item ke dalam InventoryBST berdasarkan itemId - Avg O(log n).
     */
    public void insert(Item item) {
        if (item == null) {
            return;
        }
        if (item.itemId <= 0) {
            item.itemId = generateUniqueItemId();
        } else {
            usedIds.add(item.itemId);
        }
        boolean[] inserted = { false };
        root = insertRec(root, item, inserted);
        if (inserted[0]) {
            size++;
        }
    }

    private BSTNode insertRec(BSTNode node, Item item, boolean[] inserted) {
        if (node == null) {
            inserted[0] = true;
            return new BSTNode(item.itemId, item);
        }
        if (item.itemId < node.key) {
            node.left = insertRec(node.left, item, inserted);
        } else if (item.itemId > node.key) {
            node.right = insertRec(node.right, item, inserted);
        } else {
            node.item = item;
        }
        return node;
    }

    /**
     * Mencari Item berdasarkan itemId di dalam InventoryBST - Avg O(log n).
     */
    public Item search(int itemId) {
        BSTNode current = root;
        while (current != null) {
            if (itemId == current.key) {
                return current.item;
            } else if (itemId < current.key) {
                current = current.left;
            } else {
                current = current.right;
            }
        }
        return null;
    }

    /**
     * Menghapus Item berdasarkan itemId dari InventoryBST - Avg O(log n).
     * Menangani 3 kasus penghapusan BST:
     * (1) Node daun / 0 anak, (2) 1 anak, (3) 2 anak via Inorder Successor.
     */
    public boolean delete(int itemId) {
        boolean[] deleted = { false };
        root = deleteRec(root, itemId, deleted);
        if (deleted[0]) {
            size--;
        }
        return deleted[0];
    }

    private BSTNode deleteRec(BSTNode node, int itemId, boolean[] deleted) {
        if (node == null) {
            return null;
        }

        if (itemId < node.key) {
            node.left = deleteRec(node.left, itemId, deleted);
        } else if (itemId > node.key) {
            node.right = deleteRec(node.right, itemId, deleted);
        } else {
            deleted[0] = true;

            // Kasus 1: Node daun (0 anak)
            if (node.left == null && node.right == null) {
                return null;
            }
            // Kasus 2: Node memiliki tepat 1 anak
            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }
            // Kasus 3: Node memiliki 2 anak -> ganti dengan Inorder Successor (nilai terkecil di subtree kanan)
            BSTNode successor = findMinNode(node.right);
            node.key = successor.key;
            node.item = successor.item;
            node.right = deleteRec(node.right, successor.key, new boolean[1]);
        }
        return node;
    }

    // Mencari node dengan kunci terkecil pada subtree (Inorder Successor)
    private BSTNode findMinNode(BSTNode node) {
        BSTNode current = node;
        while (current.left != null) {
            current = current.left;
        }
        return current;
    }

    /**
     * Menelusuri seluruh isi InventoryBST secara Inorder (Left -> Root -> Right)
     * sehingga menghasilkan daftar item terurut ascending berdasarkan itemId - O(n).
     */
    public ArrayList<Item> inorderTraversal() {
        ArrayList<Item> result = new ArrayList<>(size);
        inorderRec(root, result);
        return result;
    }

    private void inorderRec(BSTNode node, ArrayList<Item> result) {
        if (node == null) {
            return;
        }
        inorderRec(node.left, result);
        result.add(node.item);
        inorderRec(node.right, result);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Mencetak visualisasi struktur pohon InventoryBST di konsol (untuk demo & verifikasi BST).
     */
    public void printTreeStructure() {
        if (root == null) {
            System.out.println("  (Pohon InventoryBST kosong)");
            return;
        }
        printTreeNode(root, "  ", true, "ROOT");
    }

    private void printTreeNode(BSTNode node, String prefix, boolean isTail, String branch) {
        if (node == null) {
            return;
        }
        System.out.println(prefix + (isTail ? "`-- " : "|-- ")
                + "[" + branch + "] ID:" + node.key + " " + node.item.name
                + " (" + node.item.rarity + ", " + node.item.getEffectLabel() + ")");
        String childPrefix = prefix + (isTail ? "    " : "|   ");
        if (node.left != null && node.right != null) {
            printTreeNode(node.left, childPrefix, false, "L");
            printTreeNode(node.right, childPrefix, true, "R");
        } else if (node.left != null) {
            printTreeNode(node.left, childPrefix, true, "L");
        } else if (node.right != null) {
            printTreeNode(node.right, childPrefix, true, "R");
        }
    }

    // =========================================================================
    // MERGE SORT O(n log n) STABIL — PENGURUTAN MULTI-KRITERIA
    // =========================================================================

    /**
     * Mengurutkan daftar item menggunakan algoritma Merge Sort (Divide & Conquer)
     * yang stabil dengan kompleksitas waktu O(n log n).
     */
    public static ArrayList<Item> sort(ArrayList<Item> items, int criteria) {
        if (items == null) {
            return new ArrayList<>();
        }
        if (items.size() <= 1) {
            return new ArrayList<>(items);
        }
        return mergeSort(new ArrayList<>(items), criteria);
    }

    private static ArrayList<Item> mergeSort(ArrayList<Item> list, int criteria) {
        if (list.size() <= 1) {
            return list;
        }
        int mid = list.size() / 2;
        ArrayList<Item> left = new ArrayList<>(list.subList(0, mid));
        ArrayList<Item> right = new ArrayList<>(list.subList(mid, list.size()));

        left = mergeSort(left, criteria);
        right = mergeSort(right, criteria);

        return merge(left, right, criteria);
    }

    private static ArrayList<Item> merge(ArrayList<Item> left, ArrayList<Item> right, int criteria) {
        ArrayList<Item> merged = new ArrayList<>(left.size() + right.size());
        int i = 0;
        int j = 0;

        while (i < left.size() && j < right.size()) {
            // Menggunakan <= 0 menjaga sifat stabil (elemen kiri didahulukan jika setara)
            if (compareItems(left.get(i), right.get(j), criteria) <= 0) {
                merged.add(left.get(i));
                i++;
            } else {
                merged.add(right.get(j));
                j++;
            }
        }
        while (i < left.size()) {
            merged.add(left.get(i));
            i++;
        }
        while (j < right.size()) {
            merged.add(right.get(j));
            j++;
        }
        return merged;
    }

    // Pembanding 2 item berdasarkan 5 kriteria Merge Sort spesifikasi
    private static int compareItems(Item a, Item b, int criteria) {
        switch (criteria) {
            case SORT_BY_NAME:
                return a.name.compareToIgnoreCase(b.name);
            case SORT_BY_RARITY:
                return Integer.compare(b.getRarityRank(), a.getRarityRank());
            case SORT_BY_PRICE:
                return Integer.compare(b.price, a.price);
            case SORT_BY_POWER:
                return Integer.compare(b.power, a.power);
            case SORT_BY_NEWEST:
                return Integer.compare(b.acquiredOrder, a.acquiredOrder);
            default:
                return Integer.compare(a.itemId, b.itemId);
        }
    }

    /**
     * Mengembalikan label deskriptif dari kriteria pengurutan aktif.
     */
    public static String getSortCriteriaLabel(int criteria) {
        if (criteria == SORT_BY_NAME) {
            return "Nama (A - Z)";
        } else if (criteria == SORT_BY_RARITY) {
            return "Rarity (Tertinggi)";
        } else if (criteria == SORT_BY_PRICE) {
            return "Harga Jual (Tertinggi)";
        } else if (criteria == SORT_BY_POWER) {
            return "Kekuatan / Power (Tertinggi)";
        } else if (criteria == SORT_BY_NEWEST) {
            return "Item Terbaru";
        }
        return "ID Item (Inorder BST)";
    }

    // =========================================================================
    // MENU INTERAKTIF [I] INVENTORY (CONSOLE UI)
    // =========================================================================

    /**
     * Menu utama [I] Inventory: melihat isi tas, Equip Weapon/Armor,
     * memakai Consumable, mengurutkan via Merge Sort, dan melihat struktur pohon BST.
     */
    public static void openInventoryMenu(Scanner scanner, Player player) {
        if (scanner == null || player == null || player.inventory == null) {
            return;
        }

        int currentSort = SORT_DEFAULT_ID;
        boolean inMenu = true;

        while (inMenu) {
            ArrayList<Item> baseItems = player.inventory.inorderTraversal();
            ArrayList<Item> displayed = (currentSort == SORT_DEFAULT_ID)
                    ? baseItems
                    : Inventory.sort(baseItems, currentSort);

            printInventoryTable(player, displayed, currentSort);
            System.out.println("  [1] Equip Senjata/Armor   [2] Pakai Consumable   [3] Urutkan (Merge Sort)");
            System.out.println("  [4] Lihat Struktur Pohon Inventory   [5] Copot Senjata/Armor   [0] Kembali");
            System.out.print(BOLD + BRIGHT_YELLOW + "  Pilihan > " + RESET);

            if (!scanner.hasNextLine()) {
                return;
            }
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1":
                    handleEquipPrompt(scanner, player);
                    break;
                case "2":
                    handleConsumePrompt(scanner, player);
                    break;
                case "3":
                    currentSort = promptSortCriteria(scanner);
                    break;
                case "4":
                    System.out.println();
                    System.out.println(BOLD + BRIGHT_CYAN
                            + "--- [ STRUKTUR POHON INVENTORY ] ---" + RESET);
                    player.inventory.printTreeStructure();
                    break;
                case "5":
                    handleUnequipPrompt(scanner, player);
                    break;
                case "0":
                    inMenu = false;
                    break;
                default:
                    System.out.println(BRIGHT_RED + "  Pilihan tidak valid." + RESET);
                    break;
            }
        }
    }

    /**
     * Mencetak tabel daftar item inventory sesuai urutan aktif beserta ringkasan equipment pemain.
     */
    public static void printInventoryTable(Player player, ArrayList<Item> items, int sortCriteria) {
        System.out.println();
        System.out.println(BOLD + BRIGHT_YELLOW
                + "======================= [ INVENTORY (" + items.size() + " Item) ] ======================="
                + RESET);
        if (player != null) {
            System.out.println("  Equipped : " + player.getEquippedSummary());
            System.out.println("  HP / Gold: " + player.currentHp + "/" + player.maxHp
                    + " HP  |  " + BRIGHT_YELLOW + player.gold + " G" + RESET);
        }
        System.out.println("  Urutan   : " + BRIGHT_CYAN + getSortCriteriaLabel(sortCriteria) + RESET);
        System.out.println("  ----------------------------------------------------------------------------");
        if (items.isEmpty()) {
            System.out.println("  (Inventory kosong)");
        } else {
            System.out.println(GRAY
                    + "  ID       Nama Item           | Kategori   | Rarity    | Efek         | Jual"
                    + RESET);
            for (int i = 0; i < items.size(); i++) {
                System.out.println("  " + items.get(i).toDisplayString());
            }
        }
        System.out.println();
    }

    /**
     * Overload printInventoryTable tanpa parameter Player untuk pencetakan daftar item mandiri.
     */
    public static void printInventoryTable(ArrayList<Item> items, int sortCriteria) {
        printInventoryTable(null, items, sortCriteria);
    }

    /**
     * Prompt interaktif untuk memasang (equip) Weapon atau Armor dari InventoryBST.
     */
    public static void handleEquipPrompt(Scanner scanner, Player player) {
        if (scanner == null || player == null || player.inventory == null) {
            return;
        }
        ArrayList<Item> equippables = new ArrayList<>();
        ArrayList<Item> allItems = player.inventory.inorderTraversal();
        for (int i = 0; i < allItems.size(); i++) {
            Item item = allItems.get(i);
            if (Item.CATEGORY_WEAPON.equals(item.category) || Item.CATEGORY_ARMOR.equals(item.category)) {
                equippables.add(item);
            }
        }
        if (equippables.isEmpty()) {
            System.out.println(BRIGHT_YELLOW + "  Tidak ada Weapon atau Armor di inventory." + RESET);
            return;
        }

        int itemId = readIntPrompt(scanner, "  Masukkan ID Weapon/Armor yang ingin dipasang (0 batal) > ");
        if (itemId <= 0) {
            return;
        }
        System.out.println("  >> " + BRIGHT_CYAN + player.equipItem(itemId) + RESET);
    }

    /**
     * Prompt interaktif untuk mencopot (unequip) Weapon atau Armor yang sedang dipakai kembali ke InventoryBST.
     */
    public static void handleUnequipPrompt(Scanner scanner, Player player) {
        if (scanner == null || player == null) {
            return;
        }
        if (player.equippedWeapon == null && player.equippedArmor == null) {
            System.out.println(BRIGHT_YELLOW + "  Tidak ada senjata atau armor yang sedang dipakai." + RESET);
            return;
        }
        String weaponLabel = player.equippedWeapon != null
                ? player.equippedWeapon.name + " (" + player.equippedWeapon.getEffectLabel() + ")"
                : "(Kosong)";
        String armorLabel = player.equippedArmor != null
                ? player.equippedArmor.name + " (" + player.equippedArmor.getEffectLabel() + ")"
                : "(Kosong)";

        System.out.println();
        System.out.println("  --- Copot Equipment ---");
        System.out.println("  [1] Copot Senjata : " + weaponLabel);
        System.out.println("  [2] Copot Armor   : " + armorLabel);
        System.out.println("  [0] Batal");
        System.out.print("  Pilihan > ");

        if (!scanner.hasNextLine()) {
            return;
        }
        String choice = scanner.nextLine().trim();
        if ("1".equals(choice)) {
            System.out.println("  >> " + BRIGHT_CYAN + player.unequipWeapon() + RESET);
        } else if ("2".equals(choice)) {
            System.out.println("  >> " + BRIGHT_CYAN + player.unequipArmor() + RESET);
        }
    }

    /**
     * Prompt interaktif untuk memakai item Consumable dari InventoryBST (memulihkan HP).
     */
    public static void handleConsumePrompt(Scanner scanner, Player player) {
        if (scanner == null || player == null || player.inventory == null) {
            return;
        }
        ArrayList<Item> consumables = new ArrayList<>();
        ArrayList<Item> allItems = player.inventory.inorderTraversal();
        for (int i = 0; i < allItems.size(); i++) {
            Item item = allItems.get(i);
            if (Item.CATEGORY_CONSUMABLE.equals(item.category)) {
                consumables.add(item);
            }
        }
        if (consumables.isEmpty()) {
            System.out.println(BRIGHT_YELLOW + "  Tidak ada item Consumable di inventory." + RESET);
            return;
        }

        int itemId = readIntPrompt(scanner, "  Masukkan ID Consumable yang ingin dipakai (0 batal) > ");
        if (itemId <= 0) {
            return;
        }
        System.out.println("  >> " + BRIGHT_GREEN + player.useConsumable(itemId) + RESET);
    }

    /**
     * Menampilkan menu pilihan 5 kriteria Merge Sort + opsi default Inorder BST.
     */
    public static int promptSortCriteria(Scanner scanner) {
        if (scanner == null) {
            return SORT_DEFAULT_ID;
        }
        while (true) {
            System.out.println();
            System.out.println(BOLD + BRIGHT_CYAN + "  Pilih Kriteria Merge Sort:" + RESET);
            System.out.println("    [1] Nama (A - Z)");
            System.out.println("    [2] Rarity (Tertinggi)");
            System.out.println("    [3] Harga Jual (Tertinggi)");
            System.out.println("    [4] Kekuatan / Power (Tertinggi)");
            System.out.println("    [5] Item Terbaru");
            System.out.println("    [0] Default Inorder BST (ID Item)");
            System.out.print(BOLD + BRIGHT_YELLOW + "  Pilih urutan > " + RESET);

            if (!scanner.hasNextLine()) {
                return SORT_DEFAULT_ID;
            }
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1":
                    return SORT_BY_NAME;
                case "2":
                    return SORT_BY_RARITY;
                case "3":
                    return SORT_BY_PRICE;
                case "4":
                    return SORT_BY_POWER;
                case "5":
                    return SORT_BY_NEWEST;
                case "0":
                    return SORT_DEFAULT_ID;
                default:
                    System.out.println(BRIGHT_RED + "  Pilihan tidak valid. Pilih angka 0 - 5." + RESET);
                    break;
            }
        }
    }

    // Helper: membaca angka ID item secara aman dari Scanner
    private static int readIntPrompt(Scanner scanner, String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return -1;
        }
        String raw = scanner.nextLine().trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            System.out.println(BRIGHT_RED + "  Input harus berupa angka." + RESET);
            return -1;
        }
    }
}
