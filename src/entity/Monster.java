package entity;

import java.util.Random;
import map.GraphMap;

public class Monster {

    // Atribut utama monster
    public String id;
    public String name;
    public int maxHp;
    public int currentHp;
    public int attack;
    public int goldDrop;
    public String tier;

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
            new MonsterTemplate("Dread Executioner", 95, 26, 95),
            new MonsterTemplate("Cursed Lich", 75, 28, 92),
            new MonsterTemplate("Obsidian Sentinel", 125, 19, 88),
            new MonsterTemplate("Hellhound Alpha", 88, 25, 90)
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
    }

    // Scaling HP & ATK Monster tiap lantai (naik +5% per lantai, batas maksimal
    // 1.50x)
    public static double getFloorMultiplier(int floorNumber) {
        int extraFloors = Math.max(0, floorNumber - 1);
        int cappedFloors = Math.min(extraFloors, 10);
        return 1.0 + (0.05 * cappedFloors);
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
        if (amount <= 0) return;
        currentHp = Math.max(0, currentHp - amount);
    }

    // Cek Apakah Monster Hidup?
    public boolean isAlive() {
        return currentHp > 0;
    }
}