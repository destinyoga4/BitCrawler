package entity;

import inventory.Inventory;
import inventory.Item;
import map.GraphMap;

/**
 * Merepresentasikan status, perlengkapan, inventory, posisi, dan statistik
 * ekspedisi pemain di dalam game Bit Crawler.
 */
public class Player {

    // Atribut utama pemain sesuai spesifikasi data (Tabel 6.1)
    public String name;
    public int maxHp;
    public int currentHp;
    public int baseAttack;
    public int baseDefense;
    public int gold;
    public Item equippedWeapon;
    public Item equippedArmor;
    public Inventory inventory;
    public int currentRoomId;
    public int previousRoomId;
    public int floorsCleared;
    public int monstersSlain;
    public int bossesSlain;

    // Penanda agar starter kit dari guild hanya diberikan satu kali per ekspedisi
    private boolean starterKitApplied;

    /**
     * Constructor utama dengan nama petualang.
     * Starter kit dapat diterapkan belakangan oleh GameEngine sesuai difficulty.
     */
    public Player(String name) {
        this.name = (name == null || name.trim().isEmpty()) ? "Adventurer" : name.trim();
        this.maxHp = 150;
        this.currentHp = 150;
        this.baseAttack = 10;
        this.baseDefense = 6;
        this.gold = 50;
        this.equippedWeapon = null;
        this.equippedArmor = null;
        this.inventory = new Inventory();
        this.currentRoomId = 0;
        this.previousRoomId = -1;
        this.floorsCleared = 0;
        this.monstersSlain = 0;
        this.bossesSlain = 0;
        this.starterKitApplied = false;
    }

    /**
     * Constructor lengkap dengan difficulty untuk langsung menyiapkan bekal awal guild.
     */
    public Player(String name, int difficulty) {
        this(name);
        setupStarterKit(difficulty);
    }

    /**
     * Memberikan bekal awal dari guild agar pemain siap menghadapi difficulty yang dipilih.
     */
    public final void setupStarterKit(int difficulty) {
        if (starterKitApplied) {
            return;
        }
        starterKitApplied = true;
        Item.ensureDropTableLoaded();

        // Bekal dasar semua difficulty: 2x Crimson Potion (dropKey 25)
        Item crimsonPotion = Item.searchCatalogByKey(25);
        if (crimsonPotion != null) {
            inventory.addFromCatalog(crimsonPotion);
            inventory.addFromCatalog(crimsonPotion);
        }

        if (difficulty == GraphMap.DIFFICULTY_MEDIUM) {
            this.gold = 75;
            giveAndEquipStarterItem(10); // Rusty Dagger
            giveAndEquipStarterItem(20); // Tattered Buckler
        } else if (difficulty == GraphMap.DIFFICULTY_HARD) {
            this.gold = 100;
            giveAndEquipStarterItem(50); // Hunter Bow
            giveAndEquipStarterItem(58); // Chainmail Vest
            Item elixir = Item.searchCatalogByKey(85); // Elixir of Vitality
            if (elixir != null) {
                inventory.addFromCatalog(elixir);
            }
        }
    }

    // Helper: mengambil item katalog berdasarkan dropKey, masukkan ke inventory, lalu pasang
    private void giveAndEquipStarterItem(int dropKey) {
        Item template = Item.searchCatalogByKey(dropKey);
        if (template == null) {
            return;
        }
        Item added = inventory.addFromCatalog(template);
        if (added != null) {
            equipItemInternal(added.itemId);
        }
    }

    // Mengecek apakah starter kit sudah pernah diterapkan
    public boolean isStarterKitApplied() {
        return starterKitApplied;
    }

    // Menghitung total serangan pemain (Base ATK + bonus Weapon aktif)
    public int getTotalAttack() {
        int weaponBonus = equippedWeapon != null ? equippedWeapon.power : 0;
        return baseAttack + weaponBonus;
    }

    // Menghitung total pertahanan pemain (Base DEF + bonus Armor aktif)
    public int getTotalDefense() {
        int armorBonus = equippedArmor != null ? equippedArmor.power : 0;
        return baseDefense + armorBonus;
    }

    // Mengecek apakah pemain masih hidup
    public boolean isAlive() {
        return currentHp > 0;
    }

    // Mengurangi HP pemain saat menerima serangan musuh
    public void takeDamage(int amount) {
        if (amount <= 0) {
            return;
        }
        currentHp = Math.max(0, currentHp - amount);
    }

    // Memulihkan HP pemain hingga maksimal maxHp, mengembalikan jumlah HP yang benar-benar pulih
    public int heal(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = currentHp;
        currentHp = Math.min(maxHp, currentHp + amount);
        return currentHp - before;
    }

    // Menambah Gold pemain
    public void addGold(int amount) {
        if (amount > 0) {
            this.gold += amount;
        }
    }

    // Membelanjakan Gold jika saldo mencukupi
    public boolean spendGold(int amount) {
        if (amount < 0 || this.gold < amount) {
            return false;
        }
        this.gold -= amount;
        return true;
    }

    // Memperbarui posisi ruangan pemain sambil menyimpan ruangan sebelumnya (untuk opsi kabur/Flee)
    public void moveToRoom(int nextRoomId) {
        this.previousRoomId = this.currentRoomId;
        this.currentRoomId = nextRoomId;
    }

    // Mengatur ulang posisi pemain di titik START saat memasuki lantai baru
    public void resetPositionForFloor(int startRoomId) {
        this.currentRoomId = startRoomId;
        this.previousRoomId = -1;
    }

    // Memasang Weapon atau Armor dari Inventory BST (Search + Delete BST; equipment lama kembali ke BST)
    public String equipItem(int itemId) {
        return equipItemInternal(itemId);
    }

    private String equipItemInternal(int itemId) {
        Item target = inventory.search(itemId);
        if (target == null) {
            return "Item dengan ID " + itemId + " tidak ditemukan di inventory.";
        }
        if (Item.CATEGORY_WEAPON.equals(target.category)) {
            inventory.delete(itemId);
            if (equippedWeapon != null) {
                inventory.insert(equippedWeapon);
            }
            equippedWeapon = target;
            return "Berhasil memasang senjata: " + target.name + " (" + target.getEffectLabel() + ").";
        }
        if (Item.CATEGORY_ARMOR.equals(target.category)) {
            inventory.delete(itemId);
            if (equippedArmor != null) {
                inventory.insert(equippedArmor);
            }
            equippedArmor = target;
            return "Berhasil memasang armor: " + target.name + " (" + target.getEffectLabel() + ").";
        }
        return target.name + " adalah Consumable, gunakan menu Pakai Item untuk meminumnya.";
    }

    // Mencopot Weapon yang sedang dipakai lalu mengembalikannya ke InventoryBST
    public String unequipWeapon() {
        if (equippedWeapon == null) {
            return "Tidak ada senjata yang sedang dipakai.";
        }
        Item removed = equippedWeapon;
        equippedWeapon = null;
        inventory.insert(removed);
        return "Berhasil mencopot senjata: " + removed.name + " (kembali ke Inventory ID:" + removed.itemId + ").";
    }

    // Mencopot Armor yang sedang dipakai lalu mengembalikannya ke InventoryBST
    public String unequipArmor() {
        if (equippedArmor == null) {
            return "Tidak ada armor yang sedang dipakai.";
        }
        Item removed = equippedArmor;
        equippedArmor = null;
        inventory.insert(removed);
        return "Berhasil mencopot armor: " + removed.name + " (kembali ke Inventory ID:" + removed.itemId + ").";
    }

    // Menggunakan item Consumable dari Inventory BST untuk memulihkan HP (Search + Delete BST)
    public String useConsumable(int itemId) {
        Item target = inventory.search(itemId);
        if (target == null) {
            return "Item dengan ID " + itemId + " tidak ditemukan di inventory.";
        }
        if (!Item.CATEGORY_CONSUMABLE.equals(target.category)) {
            return target.name + " bukan Consumable.";
        }
        inventory.delete(itemId);
        int healed = heal(target.power);
        return "Menggunakan " + target.name + " -> HP pulih +" + healed
                + " (HP: " + currentHp + "/" + maxHp + ").";
    }

    // Menghasilkan teks ringkas equipment yang sedang dipakai untuk ditampilkan di HUD & Status
    public String getEquippedSummary() {
        String weaponText = equippedWeapon != null
                ? equippedWeapon.name + " (ATK +" + equippedWeapon.power + ")"
                : "Tanpa Senjata";
        String armorText = equippedArmor != null
                ? equippedArmor.name + " (DEF +" + equippedArmor.power + ")"
                : "Tanpa Armor";
        return weaponText + "  |  " + armorText;
    }

    // Getter untuk akses kondisi pemain secara terenkapsulasi
    public String getName() {
        return name;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public int getBaseAttack() {
        return baseAttack;
    }

    public int getBaseDefense() {
        return baseDefense;
    }

    public int getGold() {
        return gold;
    }

    public Item getEquippedWeapon() {
        return equippedWeapon;
    }

    public Item getEquippedArmor() {
        return equippedArmor;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public int getCurrentRoomId() {
        return currentRoomId;
    }

    public int getPreviousRoomId() {
        return previousRoomId;
    }

    public int getFloorsCleared() {
        return floorsCleared;
    }

    public int getMonstersSlain() {
        return monstersSlain;
    }

    public int getBossesSlain() {
        return bossesSlain;
    }
}
