package entity;

import java.util.ArrayList;
import java.util.Random;

import map.GraphMap;
import map.Room;

public class WanderingBoss {

    // Atribut utama Wandering Boss
    public String name;
    public String signatureAttackName;
    public int maxHp;
    public int currentHp;
    public int attack;
    public int goldReward;
    public int currentRoomId;
    public int previousRoomId;
    public int moveInterval;
    public int turnCounter;
    public int heavyCooldown;
    public int maxHeavyCooldown;
    public boolean isAlive;

    private static class BossTemplate {
        final String name;
        final String signatureAttackName;
        final int baseHp;
        final int baseAtk;
        final int goldReward;

        BossTemplate(String name, String signatureAttackName, int baseHp, int baseAtk, int goldReward) {
            this.name = name;
            this.signatureAttackName = signatureAttackName;
            this.baseHp = baseHp;
            this.baseAtk = baseAtk;
            this.goldReward = goldReward;
        }
    }

    // Pool boss difficulty Easy
    private static final BossTemplate[] EASY_BOSSES = {
            new BossTemplate("Gate Guardian", "Tectonic Charge", 85, 14, 120),
            new BossTemplate("Skeleton King", "King's Slash", 92, 13, 125),
            new BossTemplate("Buto Ijo", "Hantaman Gada Raksasa", 80, 15, 130)
    };

    // Pool boss difficulty Medium
    private static final BossTemplate[] MEDIUM_BOSSES = {
            new BossTemplate("Minotaur", "Minoan Fury", 130, 23, 220),
            new BossTemplate("Dracula", "Crimson Tide", 140, 21, 225),
            new BossTemplate("Nogogeni", "Semburan Api Nogogeni", 145, 20, 235)
    };

    // Pool boss difficulty Hard
    private static final BossTemplate[] HARD_BOSSES = {
            new BossTemplate("Fafnir, The Dragon King", "Fafnir's Dragon Breath", 200, 30, 380),
            new BossTemplate("Behemoth, The Calamity", "Cataclysm", 190, 33, 390),
            new BossTemplate("Final Project ASD.", "Deadline Pengumpulan Maju", 215, 29, 400)
    };

    // Constructor Inisialisasi Wandering Boss di Titik Spawn
    public WanderingBoss(String name, int maxHp, int attack, int goldReward,
            int spawnRoomId, int moveInterval) {
        this(name, name + " Heavy Smash", maxHp, attack, goldReward, spawnRoomId, moveInterval);
    }

    public WanderingBoss(String name, String signatureAttackName, int maxHp, int attack, int goldReward,
            int spawnRoomId, int moveInterval) {
        this.name = name;
        this.signatureAttackName = signatureAttackName;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.attack = attack;
        this.goldReward = goldReward;
        this.currentRoomId = spawnRoomId;
        this.previousRoomId = -1;
        this.moveInterval = moveInterval;
        this.turnCounter = 0;
        this.maxHeavyCooldown = Monster.getHeavyCooldownForDifficulty(getDifficultyCode());
        this.heavyCooldown = 0;
        this.isAlive = true;
    }

    // Menentukan kode difficulty berdasarkan interval patroli Boss
    public int getDifficultyCode() {
        if (moveInterval >= 3) {
            return GraphMap.DIFFICULTY_EASY;
        } else if (moveInterval <= 1) {
            return GraphMap.DIFFICULTY_HARD;
        }
        return GraphMap.DIFFICULTY_MEDIUM;
    }

    // Roll tipe serangan Boss sesuai difficulty & status cooldown
    public int rollNextMove(Random random) {
        Random rng = (random != null) ? random : new Random();
        int diff = getDifficultyCode();
        int heavyChance;
        int skillChance;

        if (diff == GraphMap.DIFFICULTY_EASY) {
            heavyChance = 25;
            skillChance = 25;
        } else if (diff == GraphMap.DIFFICULTY_HARD) {
            heavyChance = 45;
            skillChance = 25;
        } else {
            heavyChance = 35;
            skillChance = 25;
        }

        int roll = rng.nextInt(100);
        if (heavyCooldown == 0 && roll < heavyChance) {
            return Monster.MOVE_HEAVY;
        }
        if (roll < heavyChance + skillChance) {
            return Monster.MOVE_SKILL;
        }
        return Monster.MOVE_NORMAL;
    }

    // Nama serangan Boss (serangan khusus menggunakan nama unik tiap Boss)
    public String getMoveName(int moveType) {
        if (moveType == Monster.MOVE_HEAVY) {
            return signatureAttackName;
        } else if (moveType == Monster.MOVE_SKILL) {
            return "Brutal Strike";
        }
        return "Serangan Biasa";
    }

    // Menghitung kekuatan ATK serangan Boss (Normal 1.0x, Skill 1.35x, Signature Heavy 2.10x)
    public int getMoveAttack(int moveType) {
        if (moveType == Monster.MOVE_HEAVY) {
            return (int) Math.round(attack * 2.10);
        } else if (moveType == Monster.MOVE_SKILL) {
            return (int) Math.round(attack * 1.35);
        }
        return attack;
    }

    // Memperbarui cooldown serangan khusus Boss setelah selesai menyerang
    public void onMoveExecuted(int moveType) {
        if (moveType == Monster.MOVE_HEAVY) {
            heavyCooldown = maxHeavyCooldown;
        } else if (heavyCooldown > 0) {
            heavyCooldown--;
        }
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
                picked.signatureAttackName,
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