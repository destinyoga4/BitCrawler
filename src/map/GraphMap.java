package map;

import entity.Monster;
import entity.Player;
import entity.WanderingBoss;
import java.util.*;

public class GraphMap {

    // Constants: konstanta difficulty, 4 arah gerak ortogonal, dan batas percobaan generate
    public static final int DIFFICULTY_EASY = 1;
    public static final int DIFFICULTY_MEDIUM = 2;
    public static final int DIFFICULTY_HARD = 3;

    private static final int[][] DIRS = { { -1, 0 }, { 0, -1 }, { 1, 0 }, { 0, 1 } };
    private static final int MAX_GEN_ATTEMPTS = 200;
    private static final int MAX_SAFE_ATTEMPTS = 50;

    // Attributes: properti peta dungeon, ID ruangan penting, parameter gameplay, grid 2D, dan adjacency map
    public int floorNumber, startRoomId, exitRoomId, bossSpawnRoomId, difficulty;
    public int gridSize, minRooms, maxRooms, extraEdges, minBfsDist, minBossDist;
    public int bossMoveInterval, dropRollMin, dropRollMax;
    public Room[][] grid;
    public Map<Integer, Room> rooms = new LinkedHashMap<>();
    public WanderingBoss boss;

    private int minExtraEdges, maxExtraEdges;
    private boolean hasCampfire;
    private double monsterRatio, treasureRatio;
    private final Random random = new Random();

    // Constructor: inisialisasi floor & difficulty, generate peta, lalu isi entitas gameplay
    public GraphMap(int floorNumber, int difficulty) {
        this.floorNumber = Math.max(1, floorNumber);
        this.difficulty = difficulty;
        configureDifficulty(difficulty);
        generateFloor();
        initializeGameplayEntities();
    }

    // Konfigurasi Difficulty: mengatur parameter grid, ruangan, siklus, jarak BFS, patroli Boss, dan drop roll
    private void configureDifficulty(int diff) {
        if (diff == DIFFICULTY_EASY) {
            gridSize = 4;
            minRooms = 8;
            maxRooms = 10;
            minExtraEdges = 1;
            maxExtraEdges = 2;
            minBfsDist = 3;
            minBossDist = 2;
            hasCampfire = true;
            monsterRatio = 0.40;
            treasureRatio = 0.25;
            bossMoveInterval = 3;
            dropRollMin = 1;
            dropRollMax = 60;
        } else if (diff == DIFFICULTY_HARD) {
            gridSize = 6;
            minRooms = 18;
            maxRooms = 21;
            minExtraEdges = 4;
            maxExtraEdges = 6;
            minBfsDist = 7;
            minBossDist = 4;
            hasCampfire = false;
            monsterRatio = 0.55;
            treasureRatio = 0.20;
            bossMoveInterval = 1;
            dropRollMin = 45;
            dropRollMax = 100;
        } else {
            this.difficulty = DIFFICULTY_MEDIUM;
            gridSize = 5;
            minRooms = 13;
            maxRooms = 15;
            minExtraEdges = 2;
            maxExtraEdges = 4;
            minBfsDist = 5;
            minBossDist = 3;
            hasCampfire = true;
            monsterRatio = 0.45;
            treasureRatio = 0.25;
            bossMoveInterval = 2;
            dropRollMin = 25;
            dropRollMax = 85;
        }
    }

    // Mengembalikan nama tingkat kesulitan dalam huruf kapital
    public String getDifficultyName() {
        return difficulty == DIFFICULTY_EASY ? "EASY" : (difficulty == DIFFICULTY_HARD ? "HARD" : "MEDIUM");
    }

    // Procedural Map Generation: membangun spanning tree DFS, tambah siklus, validasi, lalu isi semua tipe ruangan
    public final void generateFloor() {
        for (int attempt = 0; attempt < MAX_GEN_ATTEMPTS; attempt++) {
            grid = new Room[gridSize][gridSize];
            rooms = new LinkedHashMap<>();
            startRoomId = 0;
            exitRoomId = -1;
            bossSpawnRoomId = -1;

            buildSpanningTree(randRange(minRooms, maxRooms));
            addControlledCycles(randRange(minExtraEdges, maxExtraEdges));

            if (countReachable(startRoomId, false) != rooms.size())
                continue;

            Map<Integer, Integer> dist = bfsDistances(startRoomId);
            int maxDist = -1;
            List<Integer> farthest = new ArrayList<>();
            for (Map.Entry<Integer, Integer> e : dist.entrySet()) {
                int id = e.getKey(), d = e.getValue();
                if (id == startRoomId || d < minBfsDist)
                    continue;
                if (d > maxDist) {
                    maxDist = d;
                    farthest.clear();
                    farthest.add(id);
                } else if (d == maxDist) {
                    farthest.add(id);
                }
            }
            if (farthest.isEmpty())
                continue;

            exitRoomId = farthest.get(random.nextInt(farthest.size()));
            rooms.get(exitRoomId).type = Room.EXIT;

            if (!placeSafeRooms() || !placeBossRoom(dist))
                continue;

            populateRemainingRooms();
            return;
        }
        throw new IllegalStateException("Gagal membuat peta valid setelah " + MAX_GEN_ATTEMPTS + " percobaan.");
    }

    // Membangun spanning tree menggunakan DFS iteratif dengan stack
    private void buildSpanningTree(int targetRooms) {
        Room start = createRoom(0, random.nextInt(gridSize), random.nextInt(gridSize), Room.START);
        List<Room> stack = new ArrayList<>();
        stack.add(start);

        int nextId = 1;
        while (rooms.size() < targetRooms && !stack.isEmpty()) {
            Room cur = stack.get(stack.size() - 1);
            List<int[]> candidates = new ArrayList<>();
            for (int[] d : DIRS) {
                int nr = cur.row + d[0], nc = cur.col + d[1];
                if (inBounds(nr, nc) && grid[nr][nc] == null)
                    candidates.add(new int[] { nr, nc });
            }
            if (candidates.isEmpty()) {
                stack.remove(stack.size() - 1);
                continue;
            }
            int[] next = candidates.get(random.nextInt(candidates.size()));
            Room nextRoom = createRoom(nextId++, next[0], next[1], Room.EMPTY);
            addEdge(cur.id, nextRoom.id);
            stack.add(nextRoom);
        }
    }

    // Menambahkan edge tambahan secara acak untuk membentuk siklus terkendali
    private void addControlledCycles(int desired) {
        List<int[]> pairs = new ArrayList<>();
        int[][] forward = { { 0, 1 }, { 1, 0 } };
        for (Room room : rooms.values()) {
            for (int[] d : forward) {
                int nr = room.row + d[0], nc = room.col + d[1];
                if (inBounds(nr, nc) && grid[nr][nc] != null && !hasEdge(room.id, grid[nr][nc].id)) {
                    pairs.add(new int[] { room.id, grid[nr][nc].id });
                }
            }
        }
        Collections.shuffle(pairs, random);
        extraEdges = Math.min(desired, pairs.size());
        for (int i = 0; i < extraEdges; i++) {
            addEdge(pairs.get(i)[0], pairs.get(i)[1]);
        }
    }

    // Menempatkan Shop (dan Campfire jika aktif) lalu memvalidasi subgraf non-safe via DFS
    private boolean placeSafeRooms() {
        List<Integer> ids = new ArrayList<>();
        for (Room r : rooms.values()) {
            if (r.id != startRoomId && r.id != exitRoomId)
                ids.add(r.id);
        }
        int needed = hasCampfire ? 2 : 1;
        if (ids.size() < needed)
            return false;

        for (int attempt = 0; attempt < MAX_SAFE_ATTEMPTS; attempt++) {
            Collections.shuffle(ids, random);
            Room shop = rooms.get(ids.get(0));
            Room camp = hasCampfire ? rooms.get(ids.get(1)) : null;

            shop.type = Room.SHOP;
            if (camp != null)
                camp.type = Room.CAMPFIRE;

            if (countReachable(startRoomId, true) == countNonSafe())
                return true;

            shop.type = Room.EMPTY;
            if (camp != null)
                camp.type = Room.EMPTY;
        }
        return false;
    }

    // Menempatkan titik spawn Boss minimal sejauh minBossDist dari Start berdasarkan hasil BFS
    private boolean placeBossRoom(Map<Integer, Integer> dist) {
        List<Integer> candidates = new ArrayList<>();
        for (Room r : rooms.values()) {
            if (r.id != startRoomId && r.id != exitRoomId && !r.isSafe()
                    && dist.getOrDefault(r.id, -1) >= minBossDist) {
                candidates.add(r.id);
            }
        }
        if (candidates.isEmpty())
            return false;

        bossSpawnRoomId = candidates.get(random.nextInt(candidates.size()));
        rooms.get(bossSpawnRoomId).type = Room.BOSS;
        return true;
    }

    // Mengisi sisa ruangan dengan Monster, Treasure, dan Empty sesuai rasio difficulty
    private void populateRemainingRooms() {
        List<Room> rest = new ArrayList<>();
        for (Room r : rooms.values()) {
            if (r.id != startRoomId && r.id != exitRoomId && r.id != bossSpawnRoomId && !r.isSafe()) {
                rest.add(r);
            }
        }
        Collections.shuffle(rest, random);
        int monsters = (int) Math.round(rest.size() * monsterRatio);
        int treasures = Math.min(rest.size() - monsters, (int) Math.round(rest.size() * treasureRatio));

        for (int i = 0; i < rest.size(); i++) {
            if (i < monsters)
                rest.get(i).type = Room.MONSTER;
            else if (i < monsters + treasures)
                rest.get(i).type = Room.TREASURE;
            else
                rest.get(i).type = Room.EMPTY;
        }
    }

    // Operasi Graph: pembuatan vertex Room, tambah/cek edge tak berarah, dan hitung jumlah edge
    private Room createRoom(int id, int row, int col, String type) {
        Room room = new Room(id, row, col, type);
        grid[row][col] = room;
        rooms.put(id, room);
        return room;
    }

    public void addEdge(int a, int b) {
        Room ra = rooms.get(a), rb = rooms.get(b);
        if (ra == null || rb == null || a == b)
            return;
        if (!ra.neighbors.contains(b))
            ra.neighbors.add(b);
        if (!rb.neighbors.contains(a))
            rb.neighbors.add(a);
    }

    public boolean hasEdge(int a, int b) {
        Room ra = rooms.get(a);
        return ra != null && ra.neighbors.contains(b);
    }

    public int getEdgeCount() {
        int sum = 0;
        for (Room r : rooms.values())
            sum += r.neighbors.size();
        return sum / 2;
    }

    // Validasi DFS & BFS: cek konektivitas penuh & subgraf non-safe via DFS serta jarak terpendek via BFS
    private int countReachable(int startId, boolean skipSafe) {
        Set<Integer> visited = new HashSet<>();
        dfs(startId, visited, skipSafe);
        return visited.size();
    }

    private void dfs(int id, Set<Integer> visited, boolean skipSafe) {
        Room cur = rooms.get(id);
        if (cur == null || visited.contains(id) || (skipSafe && cur.isSafe()))
            return;
        visited.add(id);
        for (int nb : cur.neighbors)
            dfs(nb, visited, skipSafe);
    }

    private int countNonSafe() {
        int count = 0;
        for (Room r : rooms.values())
            if (!r.isSafe())
                count++;
        return count;
    }

    public Map<Integer, Integer> bfsDistances(int sourceId) {
        Map<Integer, Integer> dist = new HashMap<>();
        if (!rooms.containsKey(sourceId))
            return dist;

        Queue<Integer> q = new ArrayDeque<>();
        q.add(sourceId);
        dist.put(sourceId, 0);

        while (!q.isEmpty()) {
            int cur = q.poll();
            int d = dist.get(cur);
            for (int nb : rooms.get(cur).neighbors) {
                if (!dist.containsKey(nb)) {
                    dist.put(nb, d + 1);
                    q.add(nb);
                }
            }
        }
        return dist;
    }

    // Print Console (full map tanpa Fog of War): mencetak visualisasi peta 2D beserta lorong ke konsol
    public void printMap() {
        System.out.printf("=== PETA DUNGEON | FLOOR %d (%s - %dx%d) ===%n",
                floorNumber, getDifficultyName(), gridSize, gridSize);

        for (int r = 0; r < gridSize; r++) {
            StringBuilder rowStr = new StringBuilder("  ");
            StringBuilder vertStr = new StringBuilder("  ");
            for (int c = 0; c < gridSize; c++) {
                Room room = grid[r][c];
                rowStr.append(room != null ? room.getSymbol() : "   ");
                if (c < gridSize - 1) {
                    Room east = grid[r][c + 1];
                    rowStr.append(room != null && east != null && hasEdge(room.id, east.id) ? "---" : "   ");
                }
                if (r < gridSize - 1) {
                    Room south = grid[r + 1][c];
                    vertStr.append(room != null && south != null && hasEdge(room.id, south.id) ? " | " : "   ");
                    if (c < gridSize - 1)
                        vertStr.append("   ");
                }
            }
            System.out.println(rowStr);
            if (r < gridSize - 1)
                System.out.println(vertStr);
        }
        System.out.println("Legenda: [S] Start  [.] Empty  [M] Monster  [T] Treasure");
        System.out.println("         [$] Shop   [C] Campfire  [B] Boss Spawn  [E] Exit");
    }

    // Mencetak informasi validasi DFS/BFS peta tanpa status player
    public void printDebugInfo() {
        int v = rooms.size(), e = getEdgeCount(), cycles = Math.max(0, e - v + 1);
        int reachable = countReachable(startRoomId, false);
        int nonSafeTotal = countNonSafe(), nonSafeReach = countReachable(startRoomId, true);
        Map<Integer, Integer> dist = bfsDistances(startRoomId);
        int dExit = dist.getOrDefault(exitRoomId, -1), dBoss = dist.getOrDefault(bossSpawnRoomId, -1);

        List<String> safeIds = new ArrayList<>();
        for (Room r : rooms.values())
            if (r.isSafe())
                safeIds.add(r.getCode());

        System.out.println("------------------------- [ DEBUG / MAP INFO ] -------------------------");
        System.out.printf("Graph Topology   : %d Vertices, %d Edges (%d Independent Cycles)%n", v, e, cycles);
        System.out.printf("DFS Connectivity : %s (%d/%d rooms reachable from %s)%n",
                reachable == v ? "PASS" : "FAIL", reachable, v, rooms.get(startRoomId).getCode());
        System.out.printf("DFS Non-Safe Zone: %s (%d/%d non-safe rooms connected; excludes %s)%n",
                nonSafeReach == nonSafeTotal ? "PASS" : "FAIL", nonSafeReach, nonSafeTotal, String.join(", ", safeIds));
        System.out.printf("BFS Start->Exit  : %d steps (Requirement %s >= %d : %s)%n",
                dExit, getDifficultyName(), minBfsDist, dExit >= minBfsDist ? "PASS" : "FAIL");
        System.out.printf("BFS Start->Boss  : %d steps (Requirement %s >= %d : %s)%n",
                dBoss, getDifficultyName(), minBossDist, dBoss >= minBossDist ? "PASS" : "FAIL");
        System.out.println("------------------------------------------------------------------------");
    }

    // Inisialisasi entitas gameplay: isi Monster, emas Treasure, status Start/Empty, dan spawn WanderingBoss
    public void initializeGameplayEntities() {
        for (Room room : rooms.values()) {
            if (Room.START.equals(room.type)) {
                room.isVisited = true;
            } else if (Room.EMPTY.equals(room.type)) {
                room.isCleared = true;
            } else if (Room.MONSTER.equals(room.type)) {
                room.monster = Monster.createRandomMonster(difficulty, floorNumber, "M-" + room.getCode(), random);
            } else if (Room.TREASURE.equals(room.type)) {
                int baseGold = difficulty == DIFFICULTY_EASY ? randRange(25, 45)
                        : (difficulty == DIFFICULTY_HARD ? randRange(75, 120) : randRange(45, 80));
                room.treasureGold = baseGold;
            } else if (Room.SHOP.equals(room.type)) {
                room.initShopStock(difficulty, random);
            }
        }
        this.boss = WanderingBoss.createForFloor(difficulty, floorNumber, bossSpawnRoomId);
    }

    // Helper publik untuk validasi & mode debug: hitung jumlah ruangan terjangkau via DFS
    public int getReachableCount(int startId, boolean skipSafe) {
        return countReachable(startId, skipSafe);
    }

    // Helper publik untuk mode debug: hitung total ruangan non-safe
    public int getNonSafeCount() {
        return countNonSafe();
    }

    // Helper publik untuk Radar Boss & debug: hitung jarak terpendek BFS antara dua ruangan
    public int getBfsDistance(int fromRoomId, int toRoomId) {
        Map<Integer, Integer> dist = bfsDistances(fromRoomId);
        return dist.getOrDefault(toRoomId, -1);
    }

    // =========================================================================
    // BAGIAN TAMPILAN PETA FOG OF WAR, RADAR BOSS & DEBUG (Gabungan MapRenderer)
    // =========================================================================

    // Mencetak peta 2D dengan Fog of War ketat dan Radar Boss berbasis BFS (radius <= 2)
    public static void printFogMap(GraphMap map, Player player) {
        int bossDist = getBossDistance(map, player);
        boolean bossDetected = bossDist >= 0 && bossDist <= 2;

        int minRow = map.gridSize;
        int maxRow = -1;
        for (int r = 0; r < map.gridSize; r++) {
            for (int c = 0; c < map.gridSize; c++) {
                if (isRoomVisible(map, player, map.grid[r][c], bossDetected)) {
                    minRow = Math.min(minRow, r);
                    maxRow = Math.max(maxRow, r);
                }
            }
        }

        System.out.println();
        for (int r = minRow; r <= maxRow; r++) {
            printFogMapRow(map, player, r, maxRow, bossDetected);
        }

        printLegend();
        printBossProximityAlert(bossDist);
    }

    // Mencetak 1 baris ruangan beserta garis lorong horizontal dan vertikalnya
    private static void printFogMapRow(GraphMap map, Player player, int r, int maxRow, boolean bossDetected) {
        StringBuilder rowLine = new StringBuilder("  ");
        StringBuilder vertLine = new StringBuilder("  ");

        for (int c = 0; c < map.gridSize; c++) {
            Room room = map.grid[r][c];
            boolean visible = isRoomVisible(map, player, room, bossDetected);
            rowLine.append(visible ? getRoomDisplaySymbol(map, player, room, bossDetected) : "   ");

            if (c < map.gridSize - 1) {
                Room east = map.grid[r][c + 1];
                boolean eastVisible = isRoomVisible(map, player, east, bossDetected);
                boolean showEdge = visible && eastVisible && map.hasEdge(room.id, east.id);
                rowLine.append(showEdge ? "---" : "   ");
            }
            if (r < maxRow) {
                Room south = map.grid[r + 1][c];
                boolean southVisible = isRoomVisible(map, player, south, bossDetected);
                boolean showVert = visible && southVisible && map.hasEdge(room.id, south.id);
                vertLine.append(showVert ? " | " : "   ");
                if (c < map.gridSize - 1) {
                    vertLine.append("   ");
                }
            }
        }
        System.out.println(rowLine);
        if (r < maxRow) {
            System.out.println(vertLine);
        }
    }

    // Aturan Fog of War ketat: tampil jika sudah dikunjungi, terhubung langsung dengan player, atau radar Boss <= 2
    private static boolean isRoomVisible(GraphMap map, Player player, Room room, boolean bossDetected) {
        if (room == null) {
            return false;
        }
        if (room.isVisited) {
            return true;
        }
        if (map.hasEdge(player.currentRoomId, room.id)) {
            return true;
        }
        if (bossDetected && map.boss != null && map.boss.isAlive && room.id == map.boss.currentRoomId) {
            return true;
        }
        return false;
    }

    // Menentukan simbol ruangan yang sedang terlihat di peta Fog of War
    private static String getRoomDisplaySymbol(GraphMap map, Player player, Room room, boolean bossDetected) {
        if (room.id == player.currentRoomId) {
            return "[@]";
        }
        if (bossDetected && map.boss != null && map.boss.isAlive && room.id == map.boss.currentRoomId) {
            return "[!]";
        }
        if (!room.isVisited) {
            return "[?]";
        }
        return formatVisitedRoomSymbol(room);
    }

    // Memformat simbol ruangan yang sudah pernah dikunjungi berdasarkan tipe dan status isCleared
    private static String formatVisitedRoomSymbol(Room room) {
        if (Room.START.equals(room.type)) {
            return "[S]";
        } else if (Room.EMPTY.equals(room.type)) {
            return "[.]";
        } else if (Room.SHOP.equals(room.type)) {
            return "[$]";
        } else if (Room.EXIT.equals(room.type)) {
            return "[E]";
        } else if (room.isCleared) {
            return "[m]";
        } else if (Room.MONSTER.equals(room.type)) {
            return "[M]";
        } else if (Room.TREASURE.equals(room.type)) {
            return "[T]";
        } else if (Room.CAMPFIRE.equals(room.type)) {
            return "[C]";
        }
        return "[.]";
    }

    // Mencetak legenda simbol peta Fog of War
    private static void printLegend() {
        System.out.println();
        System.out.println("Legenda: [@] Kamu  [S] Start  [.] Kosong  [m] Cleared  [?] Belum Dibuka");
        System.out.println("         [M] Monster  [T] Treasure  [$] Shop  [C] Campfire  [E] Exit  [!] Bahaya Boss (Radius <= 2)");
    }

    // Menampilkan peringatan radar BFS jika jarak antara player dan Wandering Boss <= 2 langkah
    private static void printBossProximityAlert(int bossDist) {
        if (bossDist == 0) {
            System.out.println();
            System.out.println("!! BAHAYA: Wandering Boss berada di ruangan ini bersamamu !!");
        } else if (bossDist >= 1 && bossDist <= 2) {
            System.out.println();
            System.out.println("!! PERINGATAN: Langkah berat bergema di lorong dekatmu (jarak " + bossDist + " langkah) !!");
        }
    }

    // Mencetak panel mode Debug lengkap (DFS, BFS, posisi Boss, dan Adjacency List)
    public static void printEngineDebug(GraphMap map, Player player) {
        int vertices = map.rooms.size();
        int edges = map.getEdgeCount();
        int cycles = Math.max(0, edges - vertices + 1);
        int reachable = map.getReachableCount(map.startRoomId, false);
        int nonSafeTotal = map.getNonSafeCount();
        int nonSafeReach = map.getReachableCount(map.startRoomId, true);
        int distExit = map.getBfsDistance(map.startRoomId, map.exitRoomId);
        int distBoss = getBossDistance(map, player);

        List<String> safeIds = new ArrayList<>();
        for (Room room : map.rooms.values()) {
            if (room.isSafe()) {
                safeIds.add(room.getCode());
            }
        }

        System.out.println();
        System.out.println("------------------------- [ DEBUG / ENGINE INFO ] -------------------------");
        System.out.printf("  Graph Topology   : %d Vertices, %d Edges (%d Independent Cycles)%n", vertices, edges, cycles);
        System.out.println("  DFS Connectivity : " + (reachable == vertices ? "PASS" : "FAIL")
                + " (" + reachable + "/" + vertices + " rooms reachable from " + map.rooms.get(map.startRoomId).getCode() + ")");
        System.out.println("  DFS Boss Zone    : " + (nonSafeReach == nonSafeTotal ? "PASS" : "FAIL")
                + " (" + nonSafeReach + "/" + nonSafeTotal + " non-safe rooms connected; excludes " + String.join(", ", safeIds) + ")");
        System.out.println("  BFS Start->Exit  : " + distExit + " steps (Requirement " + map.getDifficultyName()
                + " >= " + map.minBfsDist + " : " + (distExit >= map.minBfsDist ? "PASS" : "FAIL") + ")");

        printBossDebugLine(map, distBoss);
        printAdjacencyDebugLine(map, player.currentRoomId);
        System.out.println("---------------------------------------------------------------------------");
    }

    // Mencetak baris status Wandering Boss dan jarak BFS Player->Boss pada mode Debug
    private static void printBossDebugLine(GraphMap map, int distBoss) {
        if (map.boss == null) {
            System.out.println("  Boss Entity      : Tidak ada");
            return;
        }
        if (!map.boss.isAlive) {
            System.out.println("  Boss Entity      : " + map.boss.name + " (DIKALAHKAN)");
            System.out.println("  BFS Player->Boss : - (Boss sudah mati)");
            return;
        }
        Room bossRoom = map.rooms.get(map.boss.currentRoomId);
        System.out.println("  Boss Entity      : " + map.boss.name + " @ " + bossRoom.getCode()
                + " (" + bossRoom.row + "," + bossRoom.col + ") | Move Counter: "
                + map.boss.turnCounter + "/" + map.boss.moveInterval + " turns");
        String alertStatus = distBoss <= 2 ? "PROXIMITY ALERT ACTIVE" : "Aman (> 2 langkah)";
        System.out.println("  BFS Player->Boss : " + distBoss + " steps (" + alertStatus + ")");
    }

    // Mencetak daftar Adjacency List ruangan pemain saat ini lengkap dengan arah mata angin
    private static void printAdjacencyDebugLine(GraphMap map, int currentRoomId) {
        Room cur = map.rooms.get(currentRoomId);
        ArrayList<String> neighborTexts = new ArrayList<>();
        for (int i = 0; i < cur.neighbors.size(); i++) {
            Room nb = map.rooms.get(cur.neighbors.get(i));
            String dir = getDirectionName(cur, nb);
            neighborTexts.add(nb.getCode() + " (" + dir + ")");
        }
        System.out.println("  Adjacency [" + cur.getCode() + "]  : [" + String.join(", ", neighborTexts) + "]");
    }

    // Helper: menghitung jarak BFS dari posisi player ke posisi Boss saat ini (-1 jika Boss sudah mati)
    public static int getBossDistance(GraphMap map, Player player) {
        if (map.boss == null || !map.boss.isAlive) {
            return -1;
        }
        return map.getBfsDistance(player.currentRoomId, map.boss.currentRoomId);
    }

    // Helper: menentukan nama arah mata angin dari ruangan asal ke ruangan tujuan
    private static String getDirectionName(Room from, Room to) {
        if (to.row < from.row) {
            return "Utara";
        } else if (to.row > from.row) {
            return "Selatan";
        } else if (to.col < from.col) {
            return "Barat";
        }
        return "Timur";
    }

    // Helper: cek batas koordinat grid dan generate angka acak dalam rentang tertentu
    private boolean inBounds(int r, int c) {
        return r >= 0 && r < gridSize && c >= 0 && c < gridSize;
    }

    private int randRange(int min, int max) {
        return min >= max ? min : min + random.nextInt(max - min + 1);
    }
}
