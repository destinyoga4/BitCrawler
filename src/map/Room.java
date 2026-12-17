package map;

import entity.Monster;
import entity.Player;
import inventory.Inventory;
import inventory.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

public class Room {

    // Room Types
    public static final String START = "START";
    public static final String EMPTY = "EMPTY";
    public static final String MONSTER = "MONSTER";
    public static final String TREASURE = "TREASURE";
    public static final String SHOP = "SHOP";
    public static final String CAMPFIRE = "CAMPFIRE";
    public static final String BOSS = "BOSS";
    public static final String EXIT = "EXIT";

    // Attributes: identitas vertex graph, koordinat grid, tipe ruangan, dan
    // adjacency list
    public int id;
    public int row;
    public int col;
    public String type;
    public List<Integer> neighbors;

    // Atribut tambahan gameplay: status Fog of War, status clear, monster, emas peti, dan stok toko
    public boolean isVisited;
    public boolean isCleared;
    public Monster monster;
    public int treasureGold;
    public ArrayList<Item> shopStock;
    public boolean shopStockInitialized;

    // Constructor: menginisialisasi vertex ruangan dan status awal gameplay
    public Room(int id, int row, int col, String type) {
        this.id = id;
        this.row = row;
        this.col = col;
        this.type = type;
        this.neighbors = new ArrayList<>();
        this.isVisited = false;
        this.isCleared = false;
        this.monster = null;
        this.treasureGold = 0;
        this.shopStock = new ArrayList<>();
        this.shopStockInitialized = false;
    }

    // Mengecek apakah ruangan termasuk zona aman (Shop atau Campfire) yang
    // dihindari Boss
    public boolean isSafe() {
        return SHOP.equals(type) || CAMPFIRE.equals(type);
    }

    // Mengembalikan kode ruangan berformat R00, R01, dst.
    public String getCode() {
        return String.format("R%02d", id);
    }

    // Mengembalikan simbol ASCII 3 karakter untuk representasi ruangan di peta
    public String getSymbol() {
        switch (type) {
            case START:
                return "[S]";
            case EMPTY:
                return "[.]";
            case MONSTER:
                return "[M]";
            case TREASURE:
                return "[T]";
            case SHOP:
                return "[$]";
            case CAMPFIRE:
                return "[C]";
            case BOSS:
                return "[B]";
            case EXIT:
                return "[E]";
            default:
                return "[?]";
        }
    }

    // Mengembalikan nama tipe ruangan dalam bahasa Indonesia untuk tampilan
    // navigasi/log
    public String getLabel() {
        if (START.equals(type)) {
            return "Titik Awal";
        } else if (EMPTY.equals(type)) {
            return "Ruang Kosong";
        } else if (MONSTER.equals(type)) {
            return isCleared ? "Ruang Monster (Cleared)" : "Ruang Monster";
        } else if (TREASURE.equals(type)) {
            return isCleared ? "Ruang Harta (Cleared)" : "Ruang Harta";
        } else if (SHOP.equals(type)) {
            return "Toko Pedagang (Safe)";
        } else if (CAMPFIRE.equals(type)) {
            return isCleared ? "Api Unggun Padam (Safe)" : "Api Unggun (Safe)";
        } else if (BOSS.equals(type)) {
            return "Sarang Boss";
        } else if (EXIT.equals(type)) {
            return "Portal Keluar";
        }
        return "Tidak Dikenal";
    }

    // =========================================================================
    // BAGIAN INTERAKSI RUANGAN (Gabungan RoomInteraction)
    // =========================================================================

    // Membuka peti harta karun sekali pakai: tambah Gold + roll item via
    // DropTableBST ke InventoryBST
    public static void handleTreasureRoom(Player player, Room room, GraphMap map, Random random) {
        if (room.isCleared) {
            return;
        }
        player.gold += room.treasureGold;
        int roll = Item.rollDropKey(map.dropRollMin, map.dropRollMax, false, random);
        Item template = Item.searchClosestDrop(roll);
        Item obtained = player.inventory.addFromCatalog(template);
        room.isCleared = true;

        System.out.println();
        System.out.println("================= [ PETI HARTA KARUN DITEMUKAN! ] =================");
        System.out.println("  >> Emas Ditemukan : +" + room.treasureGold + " G");
        System.out.println("  >> Drop Roll      : " + roll + " -> Terdekat di DropTableBST: key " + template.dropKey);
        System.out.println("  >> Item Diperoleh : " + obtained.toDisplayString());
    }

    // Membuka ruangan Api Unggun (zona aman, sekali pakai, pulih 40-50% Max HP
    // pemain)
    public static void handleCampfireRoom(Scanner scanner, Player player, Room room, Random random) {
        if (room.isCleared) {
            System.out.println("  Api unggun di ruangan ini sudah padam.");
            return;
        }
        System.out.println();
        System.out.println("=================== [ API UNGGUN - ZONA AMAN ] ===================");
        System.out.println("  HP saat ini: " + player.currentHp + "/" + player.maxHp
                + " (Api unggun memulihkan 40-50% Max HP, 1x pakai).");
        System.out.print("  Istirahat sekarang? (y/n) > ");
        String answer = scanner.nextLine().trim().toLowerCase();

        if ("y".equals(answer)) {
            int percent = 40 + random.nextInt(11);
            int healAmount = (int) Math.round(player.maxHp * (percent / 100.0));
            int healed = player.heal(healAmount);
            room.isCleared = true;
            System.out.println("  >> Kamu beristirahat (" + percent + "% Max HP) -> HP pulih +" + healed
                    + " (HP: " + player.currentHp + "/" + player.maxHp + "). Api unggun pun padam.");
        } else {
            System.out.println("  Kamu menyimpan api unggun untuk nanti. (Tekan [E] jika ingin memakainya sekarang)");
        }
    }

    // Inisialisasi stok terbatas untuk 1 ruangan Shop per floor:
    // Wajib: 1 Weapon, 1 Armor, 2 Consumable (rarity Common s/d Rare, sebelum Epic)
    // Bonus: roll chance terpisah untuk 1 item Epic/Legendary (tergantung difficulty)
    public void initShopStock(int difficulty, Random random) {
        if (shopStockInitialized) {
            return;
        }
        shopStockInitialized = true;
        shopStock.clear();
        Random rng = (random != null) ? random : new Random();

        // Slot wajib (Common - Rare, rarityRank <= 3): 1 Weapon, 1 Armor, 2 Consumable
        addRandomStockItems(Item.getCatalogByCategoryAndMaxRarity(Item.CATEGORY_WEAPON, 3), 1, rng);
        addRandomStockItems(Item.getCatalogByCategoryAndMaxRarity(Item.CATEGORY_ARMOR, 3), 1, rng);
        addRandomStockItems(Item.getCatalogByCategoryAndMaxRarity(Item.CATEGORY_CONSUMABLE, 3), 2, rng);

        // Roll terpisah untuk peluang munculnya 1 item Epic atau Legendary
        int rareSlotChance;
        int legendarySplitChance;
        if (difficulty == GraphMap.DIFFICULTY_EASY) {
            rareSlotChance = 15;
            legendarySplitChance = 15;
        } else if (difficulty == GraphMap.DIFFICULTY_HARD) {
            rareSlotChance = 35;
            legendarySplitChance = 35;
        } else {
            rareSlotChance = 25;
            legendarySplitChance = 25;
        }

        if (rng.nextInt(100) < rareSlotChance) {
            String targetRarity = (rng.nextInt(100) < legendarySplitChance)
                    ? Item.RARITY_LEGENDARY
                    : Item.RARITY_EPIC;
            ArrayList<Item> rarePool = Item.getCatalogByRarity(targetRarity);
            if (!rarePool.isEmpty()) {
                shopStock.add(rarePool.get(rng.nextInt(rarePool.size())));
            }
        }
    }

    // Helper: memilih hingga count item acak unik dari pool untuk masuk ke stok toko
    private void addRandomStockItems(ArrayList<Item> pool, int count, Random rng) {
        if (pool == null || pool.isEmpty()) {
            return;
        }
        ArrayList<Item> copy = new ArrayList<>(pool);
        for (int i = 0; i < count && !copy.isEmpty(); i++) {
            int idx = rng.nextInt(copy.size());
            shopStock.add(copy.remove(idx));
        }
    }

    // Membuka ruangan Shop (Safe Zone): jual item (Merge Sort + Delete BST) & beli item terbatas
    public static void openShopMenu(Scanner scanner, Player player) {
        Room tempShop = new Room(-1, 0, 0, SHOP);
        openShopMenu(scanner, player, tempShop, GraphMap.DIFFICULTY_MEDIUM, new Random());
    }

    public static void openShopMenu(Scanner scanner, Player player, Room room, int difficulty, Random random) {
        if (room != null && !room.shopStockInitialized) {
            room.initShopStock(difficulty, random);
        }

        boolean inShop = true;
        while (inShop) {
            int remaining = (room != null) ? room.shopStock.size() : 0;
            String stockNote = remaining > 0 ? " (Sisa stok: " + remaining + ")" : " (Stok habis)";

            System.out.println();
            System.out.println("================= [ TOKO PEDAGANG - SAFE ZONE ] =================");
            System.out.println("  Gold Kamu: " + player.gold + " G");
            System.out.println("  [1] Jual Item");
            System.out.println("  [2] Beli Item" + stockNote);
            System.out.println("  [0] Keluar dari Toko");
            System.out.print("  Pilihan > ");

            if (!scanner.hasNextLine()) {
                return;
            }
            String input = scanner.nextLine().trim();
            if ("1".equals(input)) {
                handleSellItemInShop(scanner, player);
            } else if ("2".equals(input)) {
                handleBuyItemInShop(scanner, player, room);
            } else if ("0".equals(input)) {
                inShop = false;
            } else {
                System.out.println("  Pilihan tidak valid.");
            }
        }
    }

    // Menjual item inventory terurut harga jual tertinggi (Merge Sort) lalu
    // menghapusnya via BST Delete
    private static void handleSellItemInShop(Scanner scanner, Player player) {
        ArrayList<Item> items = player.inventory.inorderTraversal();
        if (items.isEmpty()) {
            System.out.println("  Tidak ada item di inventory yang bisa dijual.");
            return;
        }
        ArrayList<Item> sortedByPrice = Inventory.sort(items, Inventory.SORT_BY_PRICE);

        System.out.println();
        System.out.println("  --- Daftar Item untuk Dijual (Diurutkan Merge Sort: Harga Tertinggi) ---");
        for (int i = 0; i < sortedByPrice.size(); i++) {
            System.out.println("  " + sortedByPrice.get(i).toDisplayString());
        }

        int itemId = readItemId(scanner, "  Masukkan ID item yang ingin dijual (0 batal) > ");
        if (itemId <= 0) {
            return;
        }
        Item target = player.inventory.search(itemId);
        if (target == null) {
            System.out.println("  Item dengan ID " + itemId + " tidak ditemukan.");
            return;
        }

        player.inventory.delete(itemId);
        player.gold += target.price;
        System.out.println("  >> Terjual: " + target.name + " seharga +" + target.price + " G"
                + " (dihapus dari InventoryBST). Gold sekarang: " + player.gold + " G");
    }

    // Membeli item (Weapon, Armor, atau Consumable) dari stok terbatas pedagang lantai ini
    private static void handleBuyItemInShop(Scanner scanner, Player player, Room room) {
        if (room == null || room.shopStock.isEmpty()) {
            System.out.println("  Stok barang pedagang di lantai ini sudah habis terjual!");
            return;
        }

        System.out.println();
        System.out.println("  --- Daftar Barang Pedagang (Stok Terbatas - 1x Beli per Slot) ---");
        for (int i = 0; i < room.shopStock.size(); i++) {
            Item stockItem = room.shopStock.get(i);
            String specialTag = stockItem.getRarityRank() >= 4 ? " *LANGKA*" : "";
            System.out.printf("  [%d] %-22s | %-10s | %-9s | %-12s | Beli: %d G%s%n",
                    i + 1, stockItem.name, stockItem.category, stockItem.rarity,
                    stockItem.getEffectLabel(), stockItem.getBuyPrice(), specialTag);
        }
        System.out.print("  Pilih nomor barang yang ingin dibeli (0 batal) > ");
        int choice = readIntInput(scanner);
        if (choice <= 0 || choice > room.shopStock.size()) {
            return;
        }

        Item selected = room.shopStock.get(choice - 1);
        int buyPrice = selected.getBuyPrice();
        if (player.gold < buyPrice) {
            System.out.println("  Gold tidak cukup! Butuh " + buyPrice + " G.");
            return;
        }

        player.gold -= buyPrice;
        Item bought = player.inventory.addFromCatalog(selected);
        room.shopStock.remove(choice - 1);
        System.out.println("  >> Berhasil membeli " + bought.name + " (" + bought.rarity + ", "
                + bought.getEffectLabel() + ") seharga " + buyPrice + " G! "
                + "(Masuk Inventory ID:" + bought.itemId + ")");
    }

    // Menampilkan menu Portal Exit: mengembalikan 1 (Lanjut Floor), 2 (Pulang),
    // atau 0 (Tetap)
    public static int promptExitChoice(Scanner scanner, int currentFloor) {
        System.out.println();
        System.out.println("=================== [ PORTAL KELUAR - EXIT ] ===================");
        System.out.println("  Portal lantai " + currentFloor + " terbuka! Kamu tidak wajib mengalahkan Boss.");
        System.out.println(
                "  [1] Lanjut ke Floor " + (currentFloor + 1) + " (bawa semua HP, Equipment, Gold & Inventory)");
        System.out.println("  [2] Pulang ke Kota (akhiri ekspedisi dengan selamat)");
        System.out.println("  [0] Tetap di Floor " + currentFloor + " (lanjut eksplorasi)");
        System.out.print("  Pilihan > ");

        String input = scanner.nextLine().trim();
        if ("1".equals(input)) {
            return 1;
        } else if ("2".equals(input)) {
            return 2;
        }
        return 0;
    }

    // Prompt naik difficulty sebelum masuk floor berikutnya (hanya bisa tetap atau naik; Hard langsung lanjut)
    public static int promptNextFloorDifficulty(Scanner scanner, int currentDifficulty, int nextFloor) {
        if (currentDifficulty == GraphMap.DIFFICULTY_HARD) {
            return GraphMap.DIFFICULTY_HARD;
        }

        while (true) {
            System.out.println();
            System.out.println("----------- [ PILIH DIFFICULTY UNTUK FLOOR " + nextFloor + " ] -----------");
            if (currentDifficulty == GraphMap.DIFFICULTY_EASY) {
                System.out.println("  Difficulty saat ini: EASY");
                System.out.println("  [1] Tetap Easy");
                System.out.println("  [2] Naik ke Medium");
                System.out.println("  [3] Naik ke Hard");
            } else {
                System.out.println("  Difficulty saat ini: MEDIUM");
                System.out.println("  [1] Tetap Medium");
                System.out.println("  [2] Naik ke Hard");
            }
            System.out.print("  Pilihan > ");

            if (!scanner.hasNextLine()) {
                return currentDifficulty;
            }
            String input = scanner.nextLine().trim();

            if (currentDifficulty == GraphMap.DIFFICULTY_EASY) {
                if ("1".equals(input)) {
                    return GraphMap.DIFFICULTY_EASY;
                } else if ("2".equals(input)) {
                    return GraphMap.DIFFICULTY_MEDIUM;
                } else if ("3".equals(input)) {
                    return GraphMap.DIFFICULTY_HARD;
                }
            } else {
                if ("1".equals(input)) {
                    return GraphMap.DIFFICULTY_MEDIUM;
                } else if ("2".equals(input)) {
                    return GraphMap.DIFFICULTY_HARD;
                }
            }
            System.out.println("  Pilihan tidak valid.");
        }
    }

    // Helper: membaca input integer ID item dengan aman dari kesalahan ketik huruf
    private static int readItemId(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return readIntInput(scanner);
    }

    // Helper: parsing angka integer dari baris input Scanner
    private static int readIntInput(Scanner scanner) {
        String raw = scanner.nextLine().trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            System.out.println("  Input harus berupa angka.");
            return -1;
        }
    }
}
