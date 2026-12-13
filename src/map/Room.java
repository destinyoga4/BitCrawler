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

    // Attributes: identitas vertex graph, koordinat grid, tipe ruangan, dan adjacency list
    public int id;
    public int row;
    public int col;
    public String type;
    public List<Integer> neighbors;

    // Atribut tambahan gameplay: status Fog of War, status clear, monster, dan emas peti
    public boolean isVisited;
    public boolean isCleared;
    public Monster monster;
    public int treasureGold;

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
    }

    // Mengecek apakah ruangan termasuk zona aman (Shop atau Campfire) yang dihindari Boss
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

    // Mengembalikan nama tipe ruangan dalam bahasa Indonesia untuk tampilan navigasi/log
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

    // Membuka peti harta karun sekali pakai: tambah Gold + roll item via DropTableBST ke InventoryBST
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

    // Membuka ruangan Api Unggun (zona aman, sekali pakai, pulih 40-50% Max HP pemain)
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

    // Membuka ruangan Shop (zona aman, berulang): jual item (Merge Sort + Delete BST) & beli Potion
    public static void openShopMenu(Scanner scanner, Player player) {
        boolean inShop = true;
        while (inShop) {
            System.out.println();
            System.out.println("================= [ TOKO PEDAGANG - ZONA AMAN ] =================");
            System.out.println("  Gold Kamu: " + player.gold + " G");
            System.out.println("  [1] Jual Item (Merge Sort Harga + Delete InventoryBST)");
            System.out.println("  [2] Beli Potion (Consumable)");
            System.out.println("  [0] Keluar dari Toko");
            System.out.print("  Pilihan > ");

            String input = scanner.nextLine().trim();
            if ("1".equals(input)) {
                handleSellItemInShop(scanner, player);
            } else if ("2".equals(input)) {
                handleBuyPotionInShop(scanner, player);
            } else if ("0".equals(input)) {
                inShop = false;
            } else {
                System.out.println("  Pilihan tidak valid.");
            }
        }
    }

    // Menjual item inventory terurut harga jual tertinggi (Merge Sort) lalu menghapusnya via BST Delete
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

    // Membeli item Consumable/Potion dari katalog DropTableBST lalu memasukkannya ke InventoryBST
    private static void handleBuyPotionInShop(Scanner scanner, Player player) {
        ArrayList<Item> potions = Item.getConsumableCatalog();
        System.out.println();
        System.out.println("  --- Daftar Potion Tersedia ---");
        for (int i = 0; i < potions.size(); i++) {
            Item potion = potions.get(i);
            System.out.printf("  [%d] %-20s | %-12s | Harga Beli: %d G%n",
                    i + 1, potion.name, potion.getEffectLabel(), potion.getBuyPrice());
        }
        System.out.print("  Pilih nomor Potion (0 batal) > ");
        int choice = readIntInput(scanner);
        if (choice <= 0 || choice > potions.size()) {
            return;
        }

        Item selected = potions.get(choice - 1);
        int buyPrice = selected.getBuyPrice();
        if (player.gold < buyPrice) {
            System.out.println("  Gold tidak cukup! Butuh " + buyPrice + " G.");
            return;
        }

        player.gold -= buyPrice;
        Item bought = player.inventory.addFromCatalog(selected);
        System.out.println("  >> Berhasil membeli " + bought.name + " seharga " + buyPrice + " G! "
                + "(Masuk InventoryBST ID:" + bought.itemId + ")");
    }

    // Menampilkan menu Portal Exit: mengembalikan 1 (Lanjut Floor), 2 (Pulang), atau 0 (Tetap)
    public static int promptExitChoice(Scanner scanner, int currentFloor) {
        System.out.println();
        System.out.println("=================== [ PORTAL KELUAR - EXIT ] ===================");
        System.out.println("  Portal lantai " + currentFloor + " terbuka! Kamu tidak wajib mengalahkan Boss.");
        System.out.println("  [1] Lanjut ke Floor " + (currentFloor + 1) + " (bawa semua HP, Equipment, Gold & Inventory)");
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
