package inventory;

import java.util.ArrayList;
import java.util.Random;

/**
 * Merepresentasikan entitas Item pada game Bit Crawler sekaligus mengelola
 * katalog item drop berbasis Binary Search Tree (DropTableBST, kunci dropKey
 * 1-100).
 */
public class Item {

    // Konstanta kategori item
    public static final String CATEGORY_WEAPON = "Weapon";
    public static final String CATEGORY_ARMOR = "Armor";
    public static final String CATEGORY_CONSUMABLE = "Consumable";

    // Konstanta tingkat kelangkaan (rarity)
    public static final String RARITY_COMMON = "Common";
    public static final String RARITY_UNCOMMON = "Uncommon";
    public static final String RARITY_RARE = "Rare";
    public static final String RARITY_EPIC = "Epic";
    public static final String RARITY_LEGENDARY = "Legendary";

    // Atribut utama item sesuai spesifikasi data (Tabel 6.1)
    public int itemId;
    public int dropKey;
    public String name;
    public String category;
    public String rarity;
    public int power;
    public int price;
    public int acquiredOrder;

    // Root & penanda inisialisasi BST #2: DropTableBST (kunci = dropKey 1-100)
    private static Inventory.BSTNode dropTableRoot = null;
    private static boolean dropTableLoaded = false;

    /**
     * Constructor lengkap untuk instance item milik pemain di InventoryBST.
     */
    public Item(int itemId, int dropKey, String name, String category,
            String rarity, int power, int price, int acquiredOrder) {
        this.itemId = itemId;
        this.dropKey = dropKey;
        this.name = name;
        this.category = category;
        this.rarity = rarity;
        this.power = power;
        this.price = price;
        this.acquiredOrder = acquiredOrder;
    }

    /**
     * Constructor template untuk entri katalog pada DropTableBST (itemId &
     * acquiredOrder = 0).
     */
    public Item(int dropKey, String name, String category, String rarity, int power, int price) {
        this(0, dropKey, name, category, rarity, power, price, 0);
    }

    /**
     * Membuat salinan objek Item baru dengan itemId unik dan urutan perolehan baru
     * sebelum dimasukkan ke InventoryBST milik pemain.
     */
    public Item createCopy(int newItemId, int newAcquiredOrder) {
        return new Item(newItemId, this.dropKey, this.name, this.category,
                this.rarity, this.power, this.price, newAcquiredOrder);
    }

    /**
     * Mengembalikan label efek item sesuai kategori (ATK / DEF / Heal).
     */
    public String getEffectLabel() {
        if (CATEGORY_WEAPON.equals(category)) {
            return "ATK +" + power;
        } else if (CATEGORY_ARMOR.equals(category)) {
            return "DEF +" + power;
        } else if (CATEGORY_CONSUMABLE.equals(category)) {
            return "Heal +" + power + " HP";
        }
        return "Power +" + power;
    }

    /**
     * Mengembalikan harga beli item di Shop (2x nilai jual agar ekonomi tetap
     * seimbang).
     */
    public int getBuyPrice() {
        return Math.max(price + 5, price * 2);
    }

    /**
     * Mengembalikan peringkat numerik rarity untuk kebutuhan pengurutan Merge Sort.
     */
    public int getRarityRank() {
        if (RARITY_LEGENDARY.equalsIgnoreCase(rarity)) {
            return 5;
        } else if (RARITY_EPIC.equalsIgnoreCase(rarity)) {
            return 4;
        } else if (RARITY_RARE.equalsIgnoreCase(rarity)) {
            return 3;
        } else if (RARITY_UNCOMMON.equalsIgnoreCase(rarity)) {
            return 2;
        } else if (RARITY_COMMON.equalsIgnoreCase(rarity)) {
            return 1;
        }
        return 0;
    }

    /**
     * Format baris ringkas item untuk ditampilkan di tabel Inventory, Shop, dan
     * Battle.
     */
    public String toDisplayString() {
        return String.format("[ID:%-3d] %-19s | %-10s | %-9s | %-12s | %3d G",
                itemId, name, category, rarity, getEffectLabel(), price);
    }

    @Override
    public String toString() {
        return toDisplayString();
    }

    // =========================================================================
    // BST #2: DROP TABLE BST (KATALOG ITEM BERDASARKAN dropKey 1 - 100)
    // =========================================================================

    /**
     * Memastikan katalog item (Tabel 6.3) telah dimuat ke DropTableBST secara
     * seimbang
     * (urutan insert dimulai dari tengah agar tinggi pohon mendekati O(log n)).
     */
    public static void ensureDropTableLoaded() {
        if (dropTableLoaded) {
            return;
        }

        // Katalog item terurut ascending berdasarkan dropKey (1 - 100)
        // Disusun bertahap agar Easy tetap mudah, Medium cukup menantang,
        // dan Hard membutuhkan kombinasi Defend/Counter, gear, serta Potion.
        Item[] sortedCatalog = {
                // Common (dropKey 1 - 35) — pool utama Easy & awal Medium
                new Item(6, "Short Sword", CATEGORY_WEAPON, RARITY_COMMON, 4, 15),
                new Item(10, "Rusty Dagger", CATEGORY_WEAPON, RARITY_COMMON, 5, 20),
                new Item(15, "Leather Armor", CATEGORY_ARMOR, RARITY_COMMON, 2, 16),
                new Item(20, "Tattered Buckler", CATEGORY_ARMOR, RARITY_COMMON, 3, 20),
                new Item(25, "Crimson Potion", CATEGORY_CONSUMABLE, RARITY_COMMON, 35, 25),
                new Item(30, "Iron Mace", CATEGORY_WEAPON, RARITY_COMMON, 7, 32),
                new Item(34, "Small Potion", CATEGORY_CONSUMABLE, RARITY_COMMON, 25, 18),

                // Uncommon (dropKey 38 - 60) — transisi Easy -> Medium & starter Hard
                new Item(38, "Medicinal Herb", CATEGORY_CONSUMABLE, RARITY_UNCOMMON, 30, 22),
                new Item(43, "Iron Armor", CATEGORY_ARMOR, RARITY_UNCOMMON, 4, 42),
                new Item(47, "Steel Sword", CATEGORY_WEAPON, RARITY_UNCOMMON, 8, 48),
                new Item(50, "Hunter Bow", CATEGORY_WEAPON, RARITY_UNCOMMON, 9, 55),
                new Item(54, "Healing Potion", CATEGORY_CONSUMABLE, RARITY_UNCOMMON, 50, 45),
                new Item(58, "Chainmail Vest", CATEGORY_ARMOR, RARITY_UNCOMMON, 5, 60),

                // Rare (dropKey 62 - 78) — progresi utama Medium & awal Hard
                new Item(62, "Battle Axe", CATEGORY_WEAPON, RARITY_RARE, 12, 85),
                new Item(65, "Tower Shield", CATEGORY_ARMOR, RARITY_RARE, 7, 95),
                new Item(70, "Greater Potion", CATEGORY_CONSUMABLE, RARITY_RARE, 65, 70),
                new Item(74, "Knight Armor", CATEGORY_ARMOR, RARITY_RARE, 8, 110),
                new Item(78, "Knight Greatsword", CATEGORY_WEAPON, RARITY_RARE, 15, 115),

                // Epic (dropKey 82 - 92) — gear penting untuk bertahan di Hard
                new Item(82, "Shadow Blade", CATEGORY_WEAPON, RARITY_EPIC, 18, 155),
                new Item(85, "Elixir of Vitality", CATEGORY_CONSUMABLE, RARITY_EPIC, 90, 115),
                new Item(88, "Obsidian Armor", CATEGORY_ARMOR, RARITY_EPIC, 10, 175),
                new Item(92, "Cursed Relic Blade", CATEGORY_WEAPON, RARITY_EPIC, 21, 195),

                // Legendary (dropKey 94 - 100) — loot puncak Hard & Wandering Boss
                new Item(94, "Dragon Slayer", CATEGORY_WEAPON, RARITY_LEGENDARY, 24, 260),
                new Item(95, "Phoenix Elixir", CATEGORY_CONSUMABLE, RARITY_LEGENDARY, 125, 170),
                new Item(96, "Dragon Armor", CATEGORY_ARMOR, RARITY_LEGENDARY, 12, 270),
                new Item(97, "Pedang Iblis Bang Roni", CATEGORY_WEAPON, RARITY_LEGENDARY, 25, 280),
                new Item(98, "Rompi Verrel Bramasta", CATEGORY_ARMOR, RARITY_LEGENDARY, 13, 300),
                new Item(100, "Tianlala", CATEGORY_CONSUMABLE, RARITY_LEGENDARY, 150, 220)
        };

        dropTableRoot = null;
        insertBalanced(sortedCatalog, 0, sortedCatalog.length - 1);
        dropTableLoaded = true;
    }

    // Menyisipkan elemen tengah secara rekursif agar bentuk DropTableBST seimbang
    private static void insertBalanced(Item[] sortedCatalog, int low, int high) {
        if (low > high) {
            return;
        }
        int mid = low + (high - low) / 2;
        dropTableRoot = insertDropNode(dropTableRoot, sortedCatalog[mid]);
        insertBalanced(sortedCatalog, low, mid - 1);
        insertBalanced(sortedCatalog, mid + 1, high);
    }

    // Operasi Insert rekursif pada DropTableBST dengan kunci dropKey
    private static Inventory.BSTNode insertDropNode(Inventory.BSTNode node, Item item) {
        if (node == null) {
            return new Inventory.BSTNode(item.dropKey, item);
        }
        if (item.dropKey < node.key) {
            node.left = insertDropNode(node.left, item);
        } else if (item.dropKey > node.key) {
            node.right = insertDropNode(node.right, item);
        } else {
            node.item = item;
        }
        return node;
    }

    /**
     * Mencari item katalog secara eksak berdasarkan dropKey di DropTableBST - Avg
     * O(log n).
     */
    public static Item searchCatalogByKey(int dropKey) {
        ensureDropTableLoaded();
        Inventory.BSTNode current = dropTableRoot;
        while (current != null) {
            if (dropKey == current.key) {
                return current.item;
            } else if (dropKey < current.key) {
                current = current.left;
            } else {
                current = current.right;
            }
        }
        return null;
    }

    /**
     * Melempar angka acak dropKey sesuai rentang difficulty (Wandering Boss +20,
     * maks 100).
     */
    public static int rollDropKey(int minRoll, int maxRoll, boolean isBoss, Random random) {
        Random rng = (random != null) ? random : new Random();
        int safeMin = Math.max(1, Math.min(100, minRoll));
        int safeMax = Math.max(safeMin, Math.min(100, maxRoll));
        int roll = safeMin + rng.nextInt(safeMax - safeMin + 1);
        if (isBoss) {
            roll = Math.min(100, roll + 20);
        }
        return roll;
    }

    /**
     * Mencari item dengan dropKey terdekat terhadap targetKey pada DropTableBST -
     * Avg O(log n).
     */
    public static Item searchClosestDrop(int targetKey) {
        ensureDropTableLoaded();
        if (dropTableRoot == null) {
            return null;
        }

        Inventory.BSTNode current = dropTableRoot;
        Item closestItem = current.item;
        int closestKey = current.key;
        int minDiff = Math.abs(current.key - targetKey);

        while (current != null) {
            int diff = Math.abs(current.key - targetKey);
            if (diff < minDiff || (diff == minDiff && current.key > closestKey)) {
                minDiff = diff;
                closestKey = current.key;
                closestItem = current.item;
            }

            if (targetKey < current.key) {
                current = current.left;
            } else if (targetKey > current.key) {
                current = current.right;
            } else {
                return current.item;
            }
        }
        return closestItem;
    }

    /**
     * Mengambil seluruh item kategori Consumable dari DropTableBST (Inorder
     * Traversal) untuk Shop.
     */
    public static ArrayList<Item> getConsumableCatalog() {
        ensureDropTableLoaded();
        ArrayList<Item> consumables = new ArrayList<>();
        collectConsumablesInorder(dropTableRoot, consumables);
        return consumables;
    }

    private static void collectConsumablesInorder(Inventory.BSTNode node, ArrayList<Item> result) {
        if (node == null) {
            return;
        }
        collectConsumablesInorder(node.left, result);
        if (node.item != null && CATEGORY_CONSUMABLE.equals(node.item.category)) {
            result.add(node.item);
        }
        collectConsumablesInorder(node.right, result);
    }

    /**
     * Mengambil item katalog berdasarkan kategori dan batas maksimal rarityRank (Inorder Traversal).
     * Contoh: maxRarityRank = 3 mengambil Common, Uncommon, dan Rare (sebelum Epic).
     */
    public static ArrayList<Item> getCatalogByCategoryAndMaxRarity(String targetCategory, int maxRarityRank) {
        ensureDropTableLoaded();
        ArrayList<Item> filtered = new ArrayList<>();
        ArrayList<Item> all = getDropTableInorder();
        for (int i = 0; i < all.size(); i++) {
            Item item = all.get(i);
            if (targetCategory.equals(item.category) && item.getRarityRank() <= maxRarityRank) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    /**
     * Mengambil seluruh item katalog (Weapon, Armor, Consumable) dengan rarity tertentu (Inorder Traversal).
     */
    public static ArrayList<Item> getCatalogByRarity(String targetRarity) {
        ensureDropTableLoaded();
        ArrayList<Item> filtered = new ArrayList<>();
        ArrayList<Item> all = getDropTableInorder();
        for (int i = 0; i < all.size(); i++) {
            Item item = all.get(i);
            if (targetRarity.equalsIgnoreCase(item.rarity)) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    /**
     * Mengembalikan seluruh katalog DropTableBST terurut ascending berdasarkan
     * dropKey (Inorder).
     */
    public static ArrayList<Item> getDropTableInorder() {
        ensureDropTableLoaded();
        ArrayList<Item> list = new ArrayList<>();
        collectAllInorder(dropTableRoot, list);
        return list;
    }

    private static void collectAllInorder(Inventory.BSTNode node, ArrayList<Item> result) {
        if (node == null) {
            return;
        }
        collectAllInorder(node.left, result);
        if (node.item != null) {
            result.add(node.item);
        }
        collectAllInorder(node.right, result);
    }

    /**
     * Mencetak visualisasi struktur pohon DropTableBST untuk kebutuhan demo/debug.
     */
    public static void printDropTableStructure() {
        ensureDropTableLoaded();
        if (dropTableRoot == null) {
            System.out.println("  (DropTableBST kosong)");
            return;
        }
        printDropNode(dropTableRoot, "  ", true, "ROOT");
    }

    private static void printDropNode(Inventory.BSTNode node, String prefix, boolean isTail, String branch) {
        if (node == null) {
            return;
        }
        System.out.println(prefix + (isTail ? "`-- " : "|-- ")
                + "[" + branch + "] Key:" + node.key + " " + node.item.name
                + " (" + node.item.rarity + ", " + node.item.getEffectLabel() + ")");
        String childPrefix = prefix + (isTail ? "    " : "|   ");
        if (node.left != null && node.right != null) {
            printDropNode(node.left, childPrefix, false, "L");
            printDropNode(node.right, childPrefix, true, "R");
        } else if (node.left != null) {
            printDropNode(node.left, childPrefix, true, "L");
        } else if (node.right != null) {
            printDropNode(node.right, childPrefix, true, "R");
        }
    }
}
