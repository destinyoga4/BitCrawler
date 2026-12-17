package engine;

import static colour.ConsoleColour.*;

import entity.Monster;
import entity.Player;
import entity.WanderingBoss;
import inventory.Inventory;
import inventory.Item;
import java.util.ArrayList;
import java.util.Random;
import java.util.Scanner;
import map.GraphMap;
import map.Room;

/**
 * Engine utama game Bit Crawler yang menghubungkan seluruh modul
 * (Player, GraphMap, Room, Monster, WanderingBoss, Inventory/Item)
 * serta menjalankan game loop dan sistem pertarungan turn-based.
 */
public class GameEngine {

    // Konstanta hasil akhir pertarungan turn-based
    public static final int RESULT_WIN = 1;
    public static final int RESULT_FLED = 2;
    public static final int RESULT_DEFEAT = 3;
    private static final int RESULT_ABORTED = 0;

    // Konstanta mekanik pertahanan & serangan balik
    private static final double DEFEND_DAMAGE_REDUCTION = 0.50;
    private static final double COUNTER_DEFEND_RATIO = 0.40;
    private static final double COUNTER_REFLECT_RATIO = 0.20;

    // Komponen utama engine permainan
    private final Scanner scanner;
    private final Random random;
    private Player player;
    private GraphMap map;
    private int difficulty;
    private int currentFloor;
    private boolean isRunning;
    private boolean returnedSafely;
    private boolean colorEnabled;
    private boolean inputClosed;

    /**
     * Constructor utama sesuai integrasi di Main.java:
     * menerima objek Player, tingkat difficulty, dan Scanner bersama.
     */
    public GameEngine(Player player, int difficulty, Scanner scanner) {
        this.scanner = (scanner != null) ? scanner : new Scanner(System.in);
        this.random = new Random();
        this.player = player;
        this.difficulty = difficulty;
        this.currentFloor = 1;
        this.isRunning = false;
        this.returnedSafely = false;
        this.colorEnabled = true;

        Item.ensureDropTableLoaded();
        if (this.player != null && !this.player.isStarterKitApplied()) {
            this.player.setupStarterKit(difficulty);
        }
    }

    /**
     * Constructor alternatif untuk memulai ekspedisi langsung via startExpedition().
     */
    public GameEngine(Scanner scanner) {
        this.scanner = (scanner != null) ? scanner : new Scanner(System.in);
        this.random = new Random();
        this.currentFloor = 1;
        this.isRunning = false;
        this.returnedSafely = false;
        this.colorEnabled = true;
        Item.ensureDropTableLoaded();
    }

    /**
     * Memulai permainan menggunakan Player dan difficulty yang telah diset di constructor.
     */
    public void start() {
        if (this.player == null) {
            throw new IllegalStateException("Player belum diinisialisasi sebelum GameEngine.start().");
        }
        this.currentFloor = 1;
        this.isRunning = true;
        this.returnedSafely = false;

        if (!this.player.isStarterKitApplied()) {
            this.player.setupStarterKit(this.difficulty);
        }

        loadFloor(currentFloor);
        runGameLoop();
    }

    /**
     * Memulai ekspedisi baru dari Floor 1 sesuai nama petualang dan difficulty yang dipilih.
     */
    public void startExpedition(String playerName, int difficulty) {
        this.difficulty = difficulty;
        this.player = new Player(playerName, difficulty);
        start();
    }

    // =========================================================================
    // ALUR LANTAI & GAME LOOP UTAMA
    // =========================================================================

    // Membuat peta GraphMap baru untuk lantai tertentu dan menempatkan pemain di titik START
    private void loadFloor(int floorNumber) {
        this.currentFloor = floorNumber;
        this.map = new GraphMap(floorNumber, difficulty);
        this.player.resetPositionForFloor(map.startRoomId);

        Room startRoom = map.rooms.get(map.startRoomId);
        if (startRoom != null) {
            startRoom.isVisited = true;
        }

        System.out.println();
        System.out.println(colorizeBold(
                ">> Memasuki Floor " + floorNumber + " (" + map.getDifficultyName()
                        + String.format(" | Scaling %.2fx)...", Monster.getFloorMultiplier(floorNumber)),
                BRIGHT_CYAN));
    }

    // Loop utama permainan: tampilkan HUD, peta Fog of War, navigasi, lalu proses perintah pemain
    private void runGameLoop() {
        while (isRunning && !inputClosed && player.isAlive()) {
            printHud();
            GraphMap.printFogMap(map, player);
            printNavigationInfo();

            System.out.print(colorizeBold("Input > ", BRIGHT_YELLOW));
            if (!scanner.hasNextLine()) {
                inputClosed = true;
                isRunning = false;
                break;
            }
            String command = scanner.nextLine().trim().toLowerCase();
            handleCommand(command);
        }
        printExpeditionSummary();
    }

    // Memproses perintah pemain dari konsol (W/A/S/D, E, I, P, debug, color, Q)
    private void handleCommand(String command) {
        switch (command) {
            case "w":
                movePlayer(-1, 0);
                break;
            case "a":
                movePlayer(0, -1);
                break;
            case "s":
                movePlayer(1, 0);
                break;
            case "d":
                movePlayer(0, 1);
                break;
            case "e":
                interactCurrentRoom();
                break;
            case "i":
                openInventoryMenu();
                break;
            case "p":
                printPlayerStatus();
                break;
            case "debug":
                GraphMap.printEngineDebug(map, player);
                break;
            case "color":
                colorEnabled = !colorEnabled;
                System.out.println("Warna ANSI sekarang: " + (colorEnabled ? "AKTIF" : "NONAKTIF"));
                break;
            case "q":
                System.out.println(colorize("Mengakhiri ekspedisi dan kembali ke menu utama...", BRIGHT_YELLOW));
                isRunning = false;
                break;
            default:
                System.out.println(colorize(
                        "Perintah tidak dikenal. Gunakan W/A/S/D, E, I, P, debug, color, atau Q.", BRIGHT_RED));
                break;
        }
    }

    // =========================================================================
    // NAVIGASI GRAPH & INTERAKSI RUANGAN
    // =========================================================================

    // Memindahkan pemain sepanjang edge GraphMap ke arah ortogonal lalu memajukan patroli Boss
    private void movePlayer(int dRow, int dCol) {
        Room current = map.rooms.get(player.currentRoomId);
        Room target = findConnectedNeighbor(current, dRow, dCol);

        if (target == null) {
            System.out.println(colorize("Tidak ada lorong terbuka ke arah tersebut!", BRIGHT_RED));
            return;
        }

        player.moveToRoom(target.id);
        target.isVisited = true;

        System.out.println("Berpindah ke " + colorizeBold(target.getCode(), BRIGHT_CYAN)
                + " (" + target.getLabel() + ").");

        // Cek apakah pemain langsung melangkah ke ruangan yang sedang ditempati Wandering Boss
        if (checkBossEncounter()) {
            if (!player.isAlive() || !isRunning) {
                return;
            }
        }

        // Jalankan interaksi otomatis sesuai tipe ruangan; hentikan giliran jika lantai berganti atau keluar
        boolean floorChanged = handleRoomEntry(target);
        if (floorChanged || !isRunning || !player.isAlive()) {
            return;
        }

        // Setelah giliran pemain selesai, majukan giliran patroli Random Walk Wandering Boss
        if (map.boss != null && map.boss.isAlive) {
            map.boss.advanceTurnAndMove(map, random);
            checkBossEncounter();
        }
    }

    // Mencari ruangan tetangga yang terhubung oleh edge GraphMap pada arah (dRow, dCol)
    private Room findConnectedNeighbor(Room current, int dRow, int dCol) {
        if (current == null) {
            return null;
        }
        int nextRow = current.row + dRow;
        int nextCol = current.col + dCol;
        if (nextRow < 0 || nextRow >= map.gridSize || nextCol < 0 || nextCol >= map.gridSize) {
            return null;
        }
        Room candidate = map.grid[nextRow][nextCol];
        if (candidate != null && map.hasEdge(current.id, candidate.id)) {
            return candidate;
        }
        return null;
    }

    // Mengecek pertemuan dengan Wandering Boss pada ruangan saat ini lalu memulai Battle Boss
    private boolean checkBossEncounter() {
        if (map.boss != null && map.boss.isAlive && player.currentRoomId == map.boss.currentRoomId) {
            int result = fightBoss(map.boss);
            if (result == RESULT_WIN) {
                Room current = map.rooms.get(player.currentRoomId);
                if (current != null && Room.BOSS.equals(current.type)) {
                    current.type = Room.EMPTY;
                    current.isCleared = true;
                }
            }
            return true;
        }
        return false;
    }

    // Menangani interaksi otomatis saat memasuki tiap tipe ruangan (mengembalikan true jika pindah lantai)
    private boolean handleRoomEntry(Room room) {
        if (Room.MONSTER.equals(room.type) && !room.isCleared && room.monster != null && room.monster.isAlive()) {
            handleMonsterRoom(room);
        } else if (Room.TREASURE.equals(room.type) && !room.isCleared) {
            Room.handleTreasureRoom(player, room, map, random);
        } else if (Room.SHOP.equals(room.type)) {
            Room.openShopMenu(scanner, player, room, difficulty, random);
        } else if (Room.CAMPFIRE.equals(room.type) && !room.isCleared) {
            Room.handleCampfireRoom(scanner, player, room, random);
        } else if (Room.EXIT.equals(room.type)) {
            return handleExitRoom();
        }
        return false;
    }

    // Memulai battle Monster regular dan mengembalikan pemain ke ruangan sebelumnya jika kabur (Flee)
    private void handleMonsterRoom(Room room) {
        int result = fightMonster(room.monster);
        if (result == RESULT_WIN) {
            room.isCleared = true;
        } else if (result == RESULT_FLED && player.previousRoomId != -1) {
            player.currentRoomId = player.previousRoomId;
            Room prevRoom = map.rooms.get(player.currentRoomId);
            if (prevRoom != null) {
                System.out.println(colorize(
                        "Kamu berhasil kabur kembali ke " + prevRoom.getCode() + " (" + prevRoom.getLabel() + ").",
                        BRIGHT_YELLOW));
            }
        }
    }

    // Menangani perintah [E] untuk berinteraksi ulang di Shop, Campfire aktif, atau Portal Exit
    private void interactCurrentRoom() {
        Room current = map.rooms.get(player.currentRoomId);
        if (current == null) {
            return;
        }
        if (Room.SHOP.equals(current.type)) {
            Room.openShopMenu(scanner, player, current, difficulty, random);
        } else if (Room.CAMPFIRE.equals(current.type) && !current.isCleared) {
            Room.handleCampfireRoom(scanner, player, current, random);
        } else if (Room.EXIT.equals(current.type)) {
            handleExitRoom();
        } else {
            System.out.println(colorize("Tidak ada objek yang bisa diinteraksikan di ruangan ini.", GRAY));
        }
    }

    // Memproses pilihan pada Portal Exit: lanjut ke floor berikutnya (opsional naik difficulty) atau pulang dengan selamat
    private boolean handleExitRoom() {
        int choice = Room.promptExitChoice(scanner, currentFloor);
        if (choice == 1) {
            int nextFloor = currentFloor + 1;
            int nextDifficulty = Room.promptNextFloorDifficulty(scanner, difficulty, nextFloor);
            if (nextDifficulty != difficulty) {
                this.difficulty = nextDifficulty;
                String diffName = (difficulty == GraphMap.DIFFICULTY_HARD) ? "HARD" : "MEDIUM";
                System.out.println(colorizeBold(
                        "  >> Difficulty ditingkatkan ke " + diffName + " untuk Floor " + nextFloor + "!",
                        BRIGHT_YELLOW));
            }
            player.floorsCleared++;
            loadFloor(nextFloor);
            return true;
        } else if (choice == 2) {
            player.floorsCleared++;
            returnedSafely = true;
            isRunning = false;
            System.out.println(colorizeBold(
                    "\n>> Kamu melewati portal pulang dan kembali ke kota guild dengan selamat!", BRIGHT_GREEN));
        }
        return false;
    }

    // =========================================================================
    // SISTEM PERTARUNGAN TURN-BASED (BATTLE SYSTEM)
    // =========================================================================

    /**
     * Pertarungan turn-based melawan Monster regular (opsi Flee/Kabur diperbolehkan).
     */
    public int fightMonster(Monster monster) {
        System.out.println();
        System.out.println(colorizeBold(
                "===================== [ PERTARUNGAN MONSTER ] =====================", BRIGHT_RED));
        System.out.println("  " + colorizeBold(monster.name, BRIGHT_WHITE)
                + " (" + monster.tier + ") menghadang jalanmu!");

        int pendingMove = -1;
        while (player.isAlive() && monster.isAlive()) {
            if (pendingMove == -1) {
                pendingMove = monster.rollNextMove(random);
            }
            int moveAtk = monster.getMoveAttack(pendingMove);
            String moveName = monster.getMoveName(pendingMove);

            printBattleStatus(monster.name, monster.currentHp, monster.maxHp, monster.attack, false);
            printEnemyIntent(monster.name, pendingMove, moveName, moveAtk, false);
            int action = promptBattleAction(true);

            if (action == RESULT_ABORTED) {
                return RESULT_ABORTED;
            }
            if (action == 5) {
                System.out.println(colorize("  >> Kamu memilih mundur dari pertarungan!", BRIGHT_YELLOW));
                return RESULT_FLED;
            }
            if (action == 4) {
                // Jika batal atau tidak ada consumable, ulangi giliran tanpa terkena serangan musuh
                if (!handleUseConsumableInBattle()) {
                    if (inputClosed) {
                        return RESULT_ABORTED;
                    }
                    continue;
                }
                executeEnemyAttack(monster.name, pendingMove, moveName, moveAtk, 0.0, "");
                monster.onMoveExecuted(pendingMove);
                pendingMove = -1;
            } else if (action == 3) {
                executeCounter(monster.name, pendingMove, moveName, moveAtk, true, monster, null);
                monster.onMoveExecuted(pendingMove);
                pendingMove = -1;
            } else if (action == 2) {
                executeDefend(monster.name, pendingMove, moveName, moveAtk);
                monster.onMoveExecuted(pendingMove);
                pendingMove = -1;
            } else {
                int playerDmg = player.getTotalAttack();
                monster.takeDamage(playerDmg);
                System.out.println("  >> Kamu menyerang " + monster.name + " sebesar "
                        + colorizeBold(playerDmg + " DMG", BRIGHT_CYAN) + "!");
                if (monster.isAlive()) {
                    executeEnemyAttack(monster.name, pendingMove, moveName, moveAtk, 0.0, "");
                    monster.onMoveExecuted(pendingMove);
                }
                pendingMove = -1;
            }
        }

        if (!player.isAlive()) {
            printDefeatBanner();
            return RESULT_DEFEAT;
        }
        grantBattleRewards(monster.name, monster.goldDrop, false);
        return RESULT_WIN;
    }

    /**
     * Pertarungan turn-based melawan Wandering Boss (tidak bisa kabur/Flee).
     */
    public int fightBoss(WanderingBoss boss) {
        System.out.println();
        System.out.println(colorizeBold(
                "================== [ PERTARUNGAN WANDERING BOSS ] ==================", BRIGHT_RED));
        System.out.println(colorizeBold(
                "  " + boss.name + " muncul dengan aura mematikan! Tidak ada jalan kabur!", BRIGHT_RED));

        int pendingMove = -1;
        while (player.isAlive() && boss.isAlive) {
            if (pendingMove == -1) {
                pendingMove = boss.rollNextMove(random);
            }
            int moveAtk = boss.getMoveAttack(pendingMove);
            String moveName = boss.getMoveName(pendingMove);

            printBattleStatus(boss.name, boss.currentHp, boss.maxHp, boss.attack, true);
            printEnemyIntent(boss.name, pendingMove, moveName, moveAtk, true);
            int action = promptBattleAction(false);

            if (action == RESULT_ABORTED) {
                return RESULT_ABORTED;
            }
            if (action == 4) {
                if (!handleUseConsumableInBattle()) {
                    if (inputClosed) {
                        return RESULT_ABORTED;
                    }
                    continue;
                }
                executeEnemyAttack(boss.name, pendingMove, moveName, moveAtk, 0.0, "");
                boss.onMoveExecuted(pendingMove);
                pendingMove = -1;
            } else if (action == 3) {
                executeCounter(boss.name, pendingMove, moveName, moveAtk, false, null, boss);
                boss.onMoveExecuted(pendingMove);
                pendingMove = -1;
            } else if (action == 2) {
                executeDefend(boss.name, pendingMove, moveName, moveAtk);
                boss.onMoveExecuted(pendingMove);
                pendingMove = -1;
            } else {
                int playerDmg = player.getTotalAttack();
                boss.takeDamage(playerDmg);
                System.out.println("  >> Kamu menyerang " + boss.name + " sebesar "
                        + colorizeBold(playerDmg + " DMG", BRIGHT_CYAN) + "!");
                if (boss.isAlive) {
                    executeEnemyAttack(boss.name, pendingMove, moveName, moveAtk, 0.0, "");
                    boss.onMoveExecuted(pendingMove);
                }
                pendingMove = -1;
            }
        }

        if (!player.isAlive()) {
            printDefeatBanner();
            return RESULT_DEFEAT;
        }
        grantBattleRewards(boss.name, boss.goldReward, true);
        return RESULT_WIN;
    }

    // Menampilkan status HP, ATK, dan DEF pemain serta musuh pada tiap giliran battle
    private void printBattleStatus(String enemyName, int enemyHp, int enemyMaxHp, int enemyAtk, boolean isBoss) {
        String enemyTag = isBoss ? colorizeBold("[BOSS] ", BRIGHT_RED) : colorize("[MONSTER] ", RED);
        System.out.println();
        System.out.println("  " + enemyTag + enemyName
                + " | HP: " + colorize(enemyHp + "/" + enemyMaxHp, BRIGHT_RED)
                + " | ATK: " + enemyAtk);
        System.out.println("  " + colorizeBold("[KAMU] ", BRIGHT_CYAN) + player.name
                + " | HP: " + formatColoredHp(player.currentHp, player.maxHp)
                + " | ATK: " + player.getTotalAttack()
                + " | DEF: " + player.getTotalDefense());
    }

    // Menampilkan peringatan niat serangan musuh (telegraph) sebelum pemain memilih aksi
    private void printEnemyIntent(String enemyName, int moveType, String moveName, int moveAtk, boolean isBoss) {
        if (moveType == Monster.MOVE_HEAVY) {
            String tag = isBoss ? "SERANGAN KHUSUS BOSS" : "HEAVY ATTACK";
            System.out.println(colorizeBold(
                    "  !! PERINGATAN [" + tag + "]: " + enemyName + " sedang menyiapkan ["
                            + moveName + "] (~" + moveAtk + " ATK)! Pertimbangkan Defend / Potion !!",
                    BRIGHT_RED));
        } else if (moveType == Monster.MOVE_SKILL) {
            System.out.println(colorize(
                    "  [!] " + enemyName + " bersiap melancarkan [" + moveName + "] (~" + moveAtk + " ATK).",
                    BRIGHT_YELLOW));
        } else {
            System.out.println(colorize(
                    "  [i] " + enemyName + " bersiap melakukan " + moveName + " (~" + moveAtk + " ATK).",
                    GRAY));
        }
    }

    // Membaca pilihan aksi battle pemain (opsi [5] Flee hanya tersedia untuk monster biasa)
    private int promptBattleAction(boolean allowFlee) {
        while (true) {
            System.out.println("  Aksi: [1] Attack  [2] Defend (-50% DMG)  [3] Counter (-20% DMG & Balas 20% ATK Musuh)");
            System.out.println("        [4] Use Consumable" + (allowFlee ? "  [5] Flee (Kabur)" : ""));
            System.out.print(colorizeBold("  Pilih aksi > ", BRIGHT_YELLOW));

            if (!scanner.hasNextLine()) {
                inputClosed = true;
                isRunning = false;
                return RESULT_ABORTED;
            }
            String input = scanner.nextLine().trim();

            if ("1".equals(input)) {
                return 1;
            } else if ("2".equals(input)) {
                return 2;
            } else if ("3".equals(input)) {
                return 3;
            } else if ("4".equals(input)) {
                return 4;
            } else if ("5".equals(input)) {
                if (allowFlee) {
                    return 5;
                }
                System.out.println(colorize("  Tidak bisa kabur dari Wandering Boss!", BRIGHT_RED));
            } else {
                System.out.println(colorize("  Pilihan tidak valid.", BRIGHT_RED));
            }
        }
    }

    // Menjalankan aksi Defend murni: hanya menahan 50% damage musuh tanpa serangan balik
    private void executeDefend(String enemyName, int moveType, String moveName, int moveAtk) {
        System.out.println(colorize("  >> Kamu memasang kuda-kuda bertahan penuh!", BRIGHT_CYAN));
        executeEnemyAttack(enemyName, moveType, moveName, moveAtk, DEFEND_DAMAGE_REDUCTION, " (tertahan Defend -50%)");
    }

    // Menjalankan aksi Counter: menahan 40% dari kekuatan Defend biasa (-20% DMG) dan membalas 20% ATK musuh
    private void executeCounter(String enemyName, int moveType, String moveName, int moveAtk,
            boolean isRegularMonster, Monster monster, WanderingBoss boss) {
        System.out.println(colorize("  >> Kamu bersiap melakukan Counter di saat genting!", BRIGHT_YELLOW));
        double counterMitigation = DEFEND_DAMAGE_REDUCTION * COUNTER_DEFEND_RATIO;
        executeEnemyAttack(enemyName, moveType, moveName, moveAtk, counterMitigation, " (tertahan Counter -20%)");

        if (!player.isAlive()) {
            return;
        }
        int counterDmg = Math.max(1, (int) Math.round(moveAtk * COUNTER_REFLECT_RATIO));
        if (isRegularMonster && monster != null) {
            monster.takeDamage(counterDmg);
        } else if (boss != null) {
            boss.takeDamage(counterDmg);
        }
        System.out.println("  >> Serangan balik (Counter) mengenai " + enemyName + " sebesar "
                + colorizeBold(counterDmg + " DMG", BRIGHT_YELLOW) + "!");
    }

    // Menghitung serangan musuh dengan formula Math.max(1, moveAtk - totalDef) dikurangi mitigationRatio
    private void executeEnemyAttack(String enemyName, int moveType, String moveName, int moveAtk,
            double mitigationRatio, String mitigationLabel) {
        int rawDamage = Math.max(1, moveAtk - player.getTotalDefense());
        int finalDamage = mitigationRatio > 0.0
                ? Math.max(1, (int) Math.round(rawDamage * (1.0 - mitigationRatio)))
                : rawDamage;
        player.takeDamage(finalDamage);
        if (moveType == Monster.MOVE_HEAVY) {
            System.out.println("  >> " + colorizeBold(enemyName + " menghantam dengan [" + moveName + "]!", BRIGHT_RED)
                    + " Damage masuk: " + colorizeBold(finalDamage + " DMG", BRIGHT_RED) + mitigationLabel + "!");
        } else if (moveType == Monster.MOVE_SKILL) {
            System.out.println("  >> " + enemyName + " melancarkan [" + colorize(moveName, BRIGHT_YELLOW) + "] sebesar "
                    + colorizeBold(finalDamage + " DMG", BRIGHT_RED) + mitigationLabel + "!");
        } else {
            System.out.println("  >> " + enemyName + " menyerangmu sebesar "
                    + colorizeBold(finalDamage + " DMG", BRIGHT_RED) + mitigationLabel + "!");
        }
    }

    // Menampilkan daftar item Consumable dari Inventory BST untuk dipakai saat battle
    private boolean handleUseConsumableInBattle() {
        ArrayList<Item> consumables = getPlayerConsumables();
        if (consumables.isEmpty()) {
            System.out.println(colorize("  Kamu tidak punya item Consumable di inventory!", BRIGHT_YELLOW));
            return false;
        }

        System.out.println("  --- Daftar Consumable (Inventory BST) ---");
        for (int i = 0; i < consumables.size(); i++) {
            System.out.println("    " + consumables.get(i).toDisplayString());
        }
        System.out.print("  Masukkan ID item yang ingin dipakai (0 untuk batal) > ");
        if (!scanner.hasNextLine()) {
            inputClosed = true;
            isRunning = false;
            return false;
        }
        String input = scanner.nextLine().trim();

        int itemId;
        try {
            itemId = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println(colorize("  Input harus berupa angka ID.", BRIGHT_RED));
            return false;
        }

        if (itemId == 0) {
            return false;
        }
        Item chosen = player.inventory.search(itemId);
        if (chosen == null || !Item.CATEGORY_CONSUMABLE.equals(chosen.category)) {
            System.out.println(colorize("  ID item Consumable tidak valid.", BRIGHT_RED));
            return false;
        }

        System.out.println("  >> " + colorize(player.useConsumable(itemId), BRIGHT_GREEN));
        return true;
    }

    // Mengambil daftar item Consumable dari hasil Inorder Traversal Inventory BST
    private ArrayList<Item> getPlayerConsumables() {
        ArrayList<Item> allItems = player.inventory.inorderTraversal();
        ArrayList<Item> consumables = new ArrayList<>();
        for (int i = 0; i < allItems.size(); i++) {
            Item item = allItems.get(i);
            if (Item.CATEGORY_CONSUMABLE.equals(item.category)) {
                consumables.add(item);
            }
        }
        return consumables;
    }

    // Memberikan hadiah Gold & item drop dari DropTable BST (searchClosest) -> masuk Inventory BST
    private void grantBattleRewards(String enemyName, int goldReward, boolean isBoss) {
        player.addGold(goldReward);
        if (isBoss) {
            player.bossesSlain++;
        } else {
            player.monstersSlain++;
        }

        int minRoll = (map != null) ? map.dropRollMin : 1;
        int maxRoll = (map != null) ? map.dropRollMax : 60;
        int roll = Item.rollDropKey(minRoll, maxRoll, isBoss, random);
        Item dropTemplate = Item.searchClosestDrop(roll);
        Item obtained = (dropTemplate != null) ? player.inventory.addFromCatalog(dropTemplate) : null;

        System.out.println();
        System.out.println(colorizeBold(
                "  *** KEMENANGAN! " + enemyName + " berhasil dikalahkan! ***", BRIGHT_GREEN));
        System.out.println("  >> Hadiah Gold  : +" + colorize(goldReward + " G", BRIGHT_YELLOW));
        if (dropTemplate != null && obtained != null) {
            System.out.println("  >> Drop Roll    : " + roll
                    + (isBoss ? " (termasuk bonus Boss +20, maks 100)" : "")
                    + " -> Terdekat di DropTableBST: key " + dropTemplate.dropKey);
            System.out.println("  >> Item Diperoleh (masuk InventoryBST): " + obtained.toDisplayString());
        }
    }

    // =========================================================================
    // MENU INVENTORY & TAMPILAN HUD / NAVIGASI / STATUS / RINGKASAN
    // =========================================================================

    // Membuka menu Inventory lengkap: Equip, Pakai Consumable, Merge Sort, dan lihat struktur BST
    private void openInventoryMenu() {
        int currentSort = 0;
        boolean inMenu = true;

        while (inMenu) {
            ArrayList<Item> baseItems = player.inventory.inorderTraversal();
            ArrayList<Item> displayed = (currentSort == 0)
                    ? baseItems
                    : Inventory.sort(baseItems, currentSort);

            printInventoryTable(displayed, currentSort);
            System.out.println("  [1] Equip Senjata/Armor   [2] Pakai Consumable   [3] Urutkan (Merge Sort)");
            System.out.println("  [4] Lihat Struktur Pohon Inventory   [5] Copot Senjata/Armor   [0] Kembali");
            System.out.print(colorizeBold("  Pilihan > ", BRIGHT_YELLOW));

            if (!scanner.hasNextLine()) {
                isRunning = false;
                return;
            }
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1":
                    handleEquipPrompt();
                    break;
                case "2":
                    handleConsumePrompt();
                    break;
                case "3":
                    currentSort = promptSortCriteria();
                    break;
                case "4":
                    System.out.println();
                    System.out.println(colorizeBold("--- [ STRUKTUR POHON INVENTORY ] ---", BRIGHT_CYAN));
                    player.inventory.printTreeStructure();
                    break;
                case "5":
                    handleUnequipPrompt();
                    break;
                case "0":
                    inMenu = false;
                    break;
                default:
                    System.out.println(colorize("  Pilihan tidak valid.", BRIGHT_RED));
                    break;
            }
        }
    }

    // Mencetak tabel isi Inventory BST sesuai kriteria sorting aktif
    private void printInventoryTable(ArrayList<Item> items, int sortCriteria) {
        System.out.println();
        System.out.println(colorizeBold(
                "======================= [ INVENTORY (" + items.size() + " Item) ] =======================",
                BRIGHT_YELLOW));
        System.out.println("  Equipped : " + player.getEquippedSummary());
        System.out.println("  Urutan   : " + getSortCriteriaLabel(sortCriteria));
        System.out.println("  -------------------------------------------------------------------");
        if (items.isEmpty()) {
            System.out.println("  (Inventory kosong)");
        } else {
            for (int i = 0; i < items.size(); i++) {
                System.out.println("  " + items.get(i).toDisplayString());
            }
        }
        System.out.println();
    }

    // Meminta ID Weapon/Armor untuk dipasang dari Inventory BST
    private void handleEquipPrompt() {
        int itemId = readIntPrompt("  Masukkan ID Weapon/Armor yang ingin dipasang (0 batal) > ");
        if (itemId <= 0) {
            return;
        }
        System.out.println("  >> " + colorize(player.equipItem(itemId), BRIGHT_CYAN));
    }

    // Menampilkan pilihan untuk mencopot Weapon atau Armor yang sedang dipakai kembali ke Inventory
    private void handleUnequipPrompt() {
        if (player.equippedWeapon == null && player.equippedArmor == null) {
            System.out.println(colorize("  Tidak ada senjata atau armor yang sedang dipakai.", BRIGHT_YELLOW));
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
            isRunning = false;
            return;
        }
        String choice = scanner.nextLine().trim();
        if ("1".equals(choice)) {
            System.out.println("  >> " + colorize(player.unequipWeapon(), BRIGHT_CYAN));
        } else if ("2".equals(choice)) {
            System.out.println("  >> " + colorize(player.unequipArmor(), BRIGHT_CYAN));
        }
    }

    // Meminta ID Consumable untuk dipakai dari Inventory BST
    private void handleConsumePrompt() {
        int itemId = readIntPrompt("  Masukkan ID Consumable yang ingin dipakai (0 batal) > ");
        if (itemId <= 0) {
            return;
        }
        System.out.println("  >> " + colorize(player.useConsumable(itemId), BRIGHT_GREEN));
    }

    // Memilih kriteria Merge Sort (5 kriteria spesifikasi + default Inorder BST)
    private int promptSortCriteria() {
        System.out.println();
        System.out.println("  Pilih Kriteria Merge Sort:");
        System.out.println("    [1] Nama (A - Z)");
        System.out.println("    [2] Rarity (Tertinggi)");
        System.out.println("    [3] Harga Jual (Tertinggi)");
        System.out.println("    [4] Kekuatan / Power (Tertinggi)");
        System.out.println("    [5] Item Terbaru");
        System.out.println("    [0] Default Inorder BST (ID Item)");
        System.out.print("  Pilih urutan > ");

        if (!scanner.hasNextLine()) {
            isRunning = false;
            return 0;
        }
        String input = scanner.nextLine().trim();
        switch (input) {
            case "1":
                return Inventory.SORT_BY_NAME;
            case "2":
                return Inventory.SORT_BY_RARITY;
            case "3":
                return Inventory.SORT_BY_PRICE;
            case "4":
                return Inventory.SORT_BY_POWER;
            case "5":
                return Inventory.SORT_BY_NEWEST;
            default:
                return 0;
        }
    }

    // Label deskriptif kriteria pengurutan untuk header tabel inventory
    private String getSortCriteriaLabel(int criteria) {
        if (criteria == Inventory.SORT_BY_NAME) {
            return "Nama (A - Z)";
        } else if (criteria == Inventory.SORT_BY_RARITY) {
            return "Rarity (Tertinggi)";
        } else if (criteria == Inventory.SORT_BY_PRICE) {
            return "Harga Jual (Tertinggi)";
        } else if (criteria == Inventory.SORT_BY_POWER) {
            return "Kekuatan (Tertinggi)";
        } else if (criteria == Inventory.SORT_BY_NEWEST) {
            return "Item Terbaru";
        }
        return "ID Item (Inorder BST)";
    }

    // Mencetak header status pemain (HUD) di atas peta pada setiap giliran
    private void printHud() {
        String border = colorize(
                "========================================================================", BRIGHT_CYAN);
        String title = colorizeBold("BIT CRAWLER", BRIGHT_CYAN);
        String hpText = formatColoredHp(player.currentHp, player.maxHp);
        String goldText = colorize(player.gold + " G", BRIGHT_YELLOW);

        System.out.println();
        System.out.println(border);
        System.out.println("  " + title + "  |  FLOOR " + currentFloor + " (" + map.getDifficultyName() + ")"
                + "  |  HP: " + hpText + "  |  Gold: " + goldText);
        System.out.println("  Equipped: " + player.getEquippedSummary());
        System.out.println(border);
    }

    // Mencetak informasi posisi ruangan saat ini serta daftar lorong W/A/S/D yang terhubung
    private void printNavigationInfo() {
        Room current = map.rooms.get(player.currentRoomId);
        if (current == null) {
            return;
        }
        int bossDist = GraphMap.getBossDistance(map, player);
        boolean bossDetected = bossDist >= 0 && bossDist <= 2;

        System.out.println();
        System.out.println("Posisi Sekarang : " + current.getCode() + " - " + current.getLabel()
                + " (" + current.row + "," + current.col + ")");
        System.out.println("Lorong Tersedia :");

        printDirectionOption(current, -1, 0, "[W] Utara  ", bossDetected);
        printDirectionOption(current, 0, -1, "[A] Barat  ", bossDetected);
        printDirectionOption(current, 1, 0, "[S] Selatan", bossDetected);
        printDirectionOption(current, 0, 1, "[D] Timur  ", bossDetected);

        System.out.println();
        String interactHint = getRoomInteractHint(current);
        System.out.println("Aksi Lain: " + interactHint
                + "[I] Inventory  [P] Status  [debug] Info Engine  [Q] Keluar");
    }

    // Mencetak 1 opsi arah gerak jika terdapat edge aktif ke ruangan tetangga
    private void printDirectionOption(Room current, int dRow, int dCol, String label, boolean bossDetected) {
        Room neighbor = findConnectedNeighbor(current, dRow, dCol);
        if (neighbor == null) {
            return;
        }
        String info;
        if (bossDetected && map.boss != null && map.boss.isAlive && neighbor.id == map.boss.currentRoomId) {
            info = colorizeBold("[!] BAHAYA BOSS!", BRIGHT_RED);
        } else if (!neighbor.isVisited) {
            info = colorize("[?]", GRAY);
        } else {
            info = "(" + neighbor.getLabel() + ")";
        }
        System.out.println("  " + label + " -> " + neighbor.getCode() + " " + info);
    }

    // Menampilkan petunjuk tombol [E] jika pemain berada di Shop, Campfire aktif, atau Exit
    private String getRoomInteractHint(Room room) {
        if (Room.SHOP.equals(room.type)) {
            return colorize("[E] Buka Toko  ", BRIGHT_CYAN);
        } else if (Room.CAMPFIRE.equals(room.type) && !room.isCleared) {
            return colorize("[E] Api Unggun  ", BRIGHT_GREEN);
        } else if (Room.EXIT.equals(room.type)) {
            return colorize("[E] Portal Exit  ", BRIGHT_PURPLE);
        }
        return "";
    }

    // Mencetak panel detail status petualang saat memilih perintah [P] Status
    private void printPlayerStatus() {
        int weaponBonus = player.equippedWeapon != null ? player.equippedWeapon.power : 0;
        int armorBonus = player.equippedArmor != null ? player.equippedArmor.power : 0;
        int itemCount = player.inventory.inorderTraversal().size();

        System.out.println();
        System.out.println(colorizeBold(
                "==================== [ STATUS PETUALANG ] ====================", BRIGHT_CYAN));
        System.out.println("  Nama             : " + player.name);
        System.out.println("  Difficulty/Floor : " + map.getDifficultyName() + " - Floor " + currentFloor
                + String.format(" (Scaling %.2fx)", Monster.getFloorMultiplier(currentFloor)));
        System.out.println("  HP               : " + formatColoredHp(player.currentHp, player.maxHp));
        System.out.println("  Attack Total     : " + player.getTotalAttack()
                + " (Base " + player.baseAttack + " + Weapon " + weaponBonus + ")");
        System.out.println("  Defense Total    : " + player.getTotalDefense()
                + " (Base " + player.baseDefense + " + Armor " + armorBonus + ")");
        System.out.println("  Gold             : " + colorize(player.gold + " G", BRIGHT_YELLOW));
        System.out.println("  Equipped         : " + player.getEquippedSummary());
        System.out.println("  Isi Inventory    : " + itemCount + " item");
        System.out.println("  Rekor Ekspedisi  : " + player.floorsCleared + " Floor selesai | "
                + player.monstersSlain + " Monster | " + player.bossesSlain + " Boss");
        System.out.println(colorizeBold(
                "==============================================================", BRIGHT_CYAN));
    }

    // Menampilkan banner kekalahan jika HP pemain mencapai 0
    private void printDefeatBanner() {
        System.out.println();
        System.out.println(colorizeBold(
                "=================== [ KAMU GUGUR DI DUNGEON ] ===================", BRIGHT_RED));
        System.out.println("  HP mencapai 0. Ekspedisi berakhir.");
    }

    // Menampilkan ringkasan akhir saat ekspedisi selesai (Pulang / Gugur / Keluar)
    private void printExpeditionSummary() {
        String statusText;
        if (!player.isAlive()) {
            statusText = colorizeBold("GUGUR DI DUNGEON", BRIGHT_RED);
        } else if (returnedSafely) {
            statusText = colorizeBold("PULANG DENGAN SELAMAT", BRIGHT_GREEN);
        } else {
            statusText = colorize("EKSPEDISI DIHENTIKAN", BRIGHT_YELLOW);
        }

        int remainingItems = player.inventory.inorderTraversal().size();

        System.out.println();
        System.out.println(colorizeBold(
                "=================== [ RINGKASAN EKSPEDISI ] ===================", BRIGHT_CYAN));
        System.out.println("  Status Ekspedisi  : " + statusText);
        System.out.println("  Petualang         : " + player.name);
        System.out.println("  Lantai Terakhir   : Floor " + currentFloor + " (" + map.getDifficultyName() + ")");
        System.out.println("  Floor Diselesaikan: " + player.floorsCleared);
        System.out.println("  Monster Dikalahkan: " + player.monstersSlain);
        System.out.println("  Boss Dikalahkan   : " + player.bossesSlain);
        System.out.println("  Total Gold        : " + colorize(player.gold + " G", BRIGHT_YELLOW));
        System.out.println("  Sisa Item di Tas  : " + remainingItems + " item");
        System.out.println("  Equipped Akhir    : " + player.getEquippedSummary());
        System.out.println(colorizeBold(
                "===============================================================", BRIGHT_CYAN));
        System.out.println();
    }

    // =========================================================================
    // HELPER INPUT & WARNA CONSOLE
    // =========================================================================

    private int readIntPrompt(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            isRunning = false;
            return -1;
        }
        String raw = scanner.nextLine().trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            System.out.println(colorize("  Input harus berupa angka.", BRIGHT_RED));
            return -1;
        }
    }

    private String formatColoredHp(int currentHp, int maxHp) {
        String text = currentHp + "/" + maxHp;
        double ratio = maxHp > 0 ? (double) currentHp / maxHp : 0.0;
        if (ratio <= 0.25) {
            return colorizeBold(text, BRIGHT_RED);
        } else if (ratio <= 0.50) {
            return colorize(text, BRIGHT_YELLOW);
        }
        return colorize(text, BRIGHT_GREEN);
    }

    private String colorize(String text, String colorCode) {
        if (!colorEnabled) {
            return text;
        }
        return colorCode + text + RESET;
    }

    private String colorizeBold(String text, String colorCode) {
        if (!colorEnabled) {
            return text;
        }
        return BOLD + colorCode + text + RESET;
    }
}
