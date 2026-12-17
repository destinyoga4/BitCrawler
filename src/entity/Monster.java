package entity;

import java.util.Random;
import map.GraphMap;

public class Monster {

    // Konstanta tipe serangan musuh saat battle
    public static final int MOVE_NORMAL = 0;
    public static final int MOVE_SKILL = 1;
    public static final int MOVE_HEAVY = 2;

    // Atribut utama monster
    public String id;
    public String name;
    public int maxHp;
    public int currentHp;
    public int attack;
    public int goldDrop;
    public String tier;
    public int heavyCooldown;
    public int maxHeavyCooldown;

    private static class MonsterTemplate {
        final String name;
        final int baseHp;
        final int baseAtk;
        final int goldDrop;

        MonsterTemplate(String name, int baseHp, int baseAtk, int goldDrop) {
            this.name = name;
            this.baseHp = baseHp;
            this.baseAtk = baseAtk;
            this.goldDrop = goldDrop;
        }
    }

    // Pool monster difficulty Easy
    private static final MonsterTemplate[] EASY_POOL = {
            new MonsterTemplate("Green Slime", 25, 6, 15),
            new MonsterTemplate("Cave Bat", 20, 8, 18),
            new MonsterTemplate("Goblin", 32, 8, 22),
            new MonsterTemplate("Skeleton Warrior", 38, 9, 28),
            new MonsterTemplate("Centipede", 44, 5, 25),
            new MonsterTemplate("Kobold", 30, 10, 32)
    };

    // Pool monster difficulty Medium
    private static final MonsterTemplate[] MEDIUM_POOL = {
            new MonsterTemplate("Ghoul", 55, 13, 40),
            new MonsterTemplate("Dark Cultist", 48, 16, 48),
            new MonsterTemplate("Cave Spider", 45, 17, 45),
            new MonsterTemplate("Fallen Knight", 70, 15, 55),
            new MonsterTemplate("Stone Gargoyle", 82, 12, 58),
            new MonsterTemplate("Shadow Walker", 58, 18, 62)
    };

    // Pool monster difficulty Hard
    private static final MonsterTemplate[] HARD_POOL = {
            new MonsterTemplate("Abyssal Wraith", 80, 22, 75),
            new MonsterTemplate("Blood Golem", 115, 20, 85),
            new MonsterTemplate("Executioner", 95, 26, 95),
            new MonsterTemplate("Lich", 75, 28, 92),
            new MonsterTemplate("Obsidian Sentinel", 125, 19, 88),
            new MonsterTemplate("Hellhound", 88, 25, 90)
    };

    // Constructor Inisialisasi Data Monster untuk Room
    public Monster(String id, String name, int maxHp, int attack, int goldDrop, String tier) {
        this.id = id;
        this.name = name;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.attack = attack;
        this.goldDrop = goldDrop;
        this.tier = tier;
        this.maxHeavyCooldown = getHeavyCooldownForDifficulty(getDifficultyCode());
        this.heavyCooldown = 0;
    }

    // Cooldown Heavy Attack menyesuaikan difficulty (Easy: 4, Medium: 3, Hard: 2)
    public static int getHeavyCooldownForDifficulty(int difficulty) {
        if (difficulty == GraphMap.DIFFICULTY_EASY) {
            return 4;
        } else if (difficulty == GraphMap.DIFFICULTY_HARD) {
            return 2;
        }
        return 3;
    }

    // Mengubah label tier monster menjadi kode difficulty GraphMap
    public int getDifficultyCode() {
        if ("Easy".equalsIgnoreCase(tier)) {
            return GraphMap.DIFFICULTY_EASY;
        } else if ("Hard".equalsIgnoreCase(tier)) {
            return GraphMap.DIFFICULTY_HARD;
        }
        return GraphMap.DIFFICULTY_MEDIUM;
    }

    // Roll tipe serangan monster untuk giliran ini sesuai difficulty & status cooldown
    public int rollNextMove(Random random) {
        Random rng = (random != null) ? random : new Random();
        int diff = getDifficultyCode();
        int heavyChance;
        int skillChance;

        if (diff == GraphMap.DIFFICULTY_EASY) {
            heavyChance = 20;
            skillChance = 20;
        } else if (diff == GraphMap.DIFFICULTY_HARD) {
            heavyChance = 40;
            skillChance = 30;
        } else {
            heavyChance = 30;
            skillChance = 25;
        }

        int roll = rng.nextInt(100);
        if (heavyCooldown == 0 && roll < heavyChance) {
            return MOVE_HEAVY;
        }
        if (roll < heavyChance + skillChance) {
            return MOVE_SKILL;
        }
        return MOVE_NORMAL;
    }

    // Nama serangan monster sesuai tipe move
    public String getMoveName(int moveType) {
        if (moveType == MOVE_HEAVY) {
            return "Heavy Attack";
        } else if (moveType == MOVE_SKILL) {
            return "Fierce Strike";
        }
        return "Serangan Biasa";
    }

    // Menghitung kekuatan ATK serangan sesuai tipe move (Normal 1.0x, Skill 1.35x, Heavy 1.75x)
    public int getMoveAttack(int moveType) {
        if (moveType == MOVE_HEAVY) {
            return (int) Math.round(attack * 1.75);
        } else if (moveType == MOVE_SKILL) {
            return (int) Math.round(attack * 1.35);
        }
        return attack;
    }

    // Memperbarui cooldown Heavy Attack setelah monster selesai menyerang
    public void onMoveExecuted(int moveType) {
        if (moveType == MOVE_HEAVY) {
            heavyCooldown = maxHeavyCooldown;
        } else if (heavyCooldown > 0) {
            heavyCooldown--;
        }
    }

    // Scaling HP & ATK Monster/Boss tiap lantai (naik +10% per lantai, batas maksimal
    // 3.00x)
    public static double getFloorMultiplier(int floorNumber) {
        int extraFloors = Math.max(0, floorNumber - 1);
        int cappedFloors = Math.min(extraFloors, 20);
        return 1.0 + (0.10 * cappedFloors);
    }

    // Membuat 1 monster regular acak dari pool difficulty dengan scaling floor
    public static Monster createRandomMonster(int difficulty, int floorNumber, String monsterId, Random random) {
        double multiplier = getFloorMultiplier(floorNumber);
        MonsterTemplate[] pool;
        String tier;

        if (difficulty == GraphMap.DIFFICULTY_EASY) {
            pool = EASY_POOL;
            tier = "Easy";
        } else if (difficulty == GraphMap.DIFFICULTY_HARD) {
            pool = HARD_POOL;
            tier = "Hard";
        } else {
            pool = MEDIUM_POOL;
            tier = "Medium";
        }

        MonsterTemplate picked = pool[random.nextInt(pool.length)];
        return buildScaled(monsterId, picked, tier, multiplier);
    }

    // Scaling HP dan ATK monster dengan floorMultiplier
    private static Monster buildScaled(String id, MonsterTemplate template, String tier, double multiplier) {
        int scaledHp = (int) Math.round(template.baseHp * multiplier);
        int scaledAtk = (int) Math.round(template.baseAtk * multiplier);
        return new Monster(id, template.name, scaledHp, scaledAtk, template.goldDrop, tier);
    }

    // Monster menerima damage
    public void takeDamage(int amount) {
        if (amount <= 0)
            return;
        currentHp = Math.max(0, currentHp - amount);
    }

    // Cek Apakah Monster Hidup?
    public boolean isAlive() {
        return currentHp > 0;
    }
}