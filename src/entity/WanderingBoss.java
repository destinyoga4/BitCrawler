package entity;

import java.util.ArrayList;
import java.util.Random;

import map.GraphMap;
import map.Room;

public class WanderingBoss {

    // Atribut utama Wandering Boss
    public String name;
    public int maxHp;
    public int currentHp;
    public int attack;
    public int goldReward;
    public int currentRoomId;
    public int previousRoomId;
    public int moveInterval;
    public int turnCounter;
    public boolean isAlive;

    private static class BossTemplate {
        final String name;
        final int baseHp;
        final int baseAtk;
        final int goldReward;

        BossTemplate(String name, int baseHp, int baseAtk, int goldReward) {
            this.name = name;
            this.baseHp = baseHp;
            this.baseAtk = baseAtk;
            this.goldReward = goldReward;
        }
    }

    // Pool boss difficulty Easy
    private static final BossTemplate[] EASY_BOSSES = {
            new BossTemplate("Crow Mauler", 85, 14, 120),
            new BossTemplate("The Tormented Warden", 92, 13, 125),
            new BossTemplate("Prison Guard", 80, 15, 130)
    };

    // Pool boss difficulty Medium
    private static final BossTemplate[] MEDIUM_BOSSES = {
            new BossTemplate("Andras, Great Marquis of Hell", 130, 23, 220),
            new BossTemplate("Aamon, Prince of Wrath", 140, 21, 225),
            new BossTemplate("Malaphar, Duke of Hell", 145, 20, 235)
    };

    // Pool boss difficulty Hard
    private static final BossTemplate[] HARD_BOSSES = {
            new BossTemplate("Baal, The First King of Hell", 200, 30, 380),
            new BossTemplate("Paimon, Sovereign of the West", 190, 33, 390),
            new BossTemplate("Asmodeus, King of Calamity", 215, 29, 400)
    };

    // Constructor Inisialisasi Wandering Boss di Titik Spawn
    public WanderingBoss(String name, int maxHp, int attack, int goldReward,
            int spawnRoomId, int moveInterval) {
        this.name = name;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.attack = attack;
        this.goldReward = goldReward;
        this.currentRoomId = spawnRoomId;
        this.previousRoomId = -1;
        this.moveInterval = moveInterval;
        this.turnCounter = 0;
        this.isAlive = true;
    }

    // Membuat Wandering Boss sesuai difficulty dan scaling nomor lantai
    public static WanderingBoss createForFloor(int difficulty, int floorNumber, int spawnRoomId) {
        return createForFloor(difficulty, floorNumber, spawnRoomId, null);
    }

    public static WanderingBoss createForFloor(int difficulty, int floorNumber, int spawnRoomId, Random random) {
        double multiplier = Monster.getFloorMultiplier(floorNumber);
        BossTemplate[] pool;
        int moveInterval;

        if (difficulty == GraphMap.DIFFICULTY_EASY) {
            pool = EASY_BOSSES;
            moveInterval = 3;
        } else if (difficulty == GraphMap.DIFFICULTY_HARD) {
            pool = HARD_BOSSES;
            moveInterval = 1;
        } else {
            pool = MEDIUM_BOSSES;
            moveInterval = 2;
        }

        int index;
        if (random != null) {
            index = random.nextInt(pool.length);
        } else {
            int safeFloor = Math.max(1, floorNumber);
            index = (safeFloor - 1) % pool.length;
        }
        BossTemplate picked = pool[index];

        return new WanderingBoss(
                picked.name,
                (int) Math.round(picked.baseHp * multiplier),
                (int) Math.round(picked.baseAtk * multiplier),
                picked.goldReward,
                spawnRoomId,
                moveInterval);
    }

    // Menambah hitungan giliran patroli dan menggerakkan Boss jika mencapai
    // moveInterval
    public boolean advanceTurnAndMove(GraphMap map, Random random) {
        if (!isAlive) {
            return false;
        }
        turnCounter++;
        if (turnCounter < moveInterval) {
            return false;
        }
        turnCounter = 0;
        return moveRandomWalk(map, random);
    }

    // Algoritma Pergerakan Boss (Menghindari ruangan safe dan balik arah kecuali
    // buntu)
    private boolean moveRandomWalk(GraphMap map, Random random) {
        Room currentRoom = map.rooms.get(currentRoomId);
        if (currentRoom == null) {
            return false;
        }

        ArrayList<Integer> preferred = new ArrayList<>();
        ArrayList<Integer> fallback = new ArrayList<>();

        for (int i = 0; i < currentRoom.neighbors.size(); i++) {
            int neighborId = currentRoom.neighbors.get(i);
            Room neighbor = map.rooms.get(neighborId);
            if (neighbor == null || neighbor.isSafe()) {
                continue;
            }
            fallback.add(neighborId);
            if (neighborId != previousRoomId) {
                preferred.add(neighborId);
            }
        }

        ArrayList<Integer> candidates = !preferred.isEmpty() ? preferred : fallback;
        if (candidates.isEmpty()) {
            return false;
        }

        int nextRoomId = candidates.get(random.nextInt(candidates.size()));

        // Titik spawn awal Boss berubah menjadi ruang biasa saat Boss berpindah
        if (Room.BOSS.equals(currentRoom.type)) {
            currentRoom.type = Room.EMPTY;
            currentRoom.isCleared = true;
        }

        previousRoomId = currentRoomId;
        currentRoomId = nextRoomId;
        return true;
    }

    // Mengurangi HP Boss saat menerima serangan dan menandai mati jika HP habis
    public void takeDamage(int amount) {
        if (amount <= 0) {
            return;
        }
        currentHp = Math.max(0, currentHp - amount);
        if (currentHp == 0) {
            isAlive = false;
        }
    }
}