import static colour.ConsoleColour.*;

import java.util.Scanner;

import map.GraphMap;
import map.Room;
import entity.WanderingBoss;
// import entity.Monster;
// import inventory.Inventory;
// import inventory.Item;
// import entity.Player;
// import engine.GameEngine;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            printBanner();
            printMainMenu();
            System.out.print(BOLD + BRIGHT_YELLOW + "  Pilihan > " + RESET);

            if (!scanner.hasNextLine()) {
                break;
            }
            String input = scanner.nextLine().trim();

            switch (input) {
                case "1":
                    handleStartExpedition(scanner);
                    break;
                case "2":
                    showGuide(scanner);
                    break;
                case "3":
                    handleMapDemo(scanner);
                    break;
                case "4":
                    showCredits(scanner);
                    break;
                case "0":
                    System.out.println();
                    System.out.println(BRIGHT_CYAN + "  Lenteramu padam perlahan... "
                            + BRIGHT_YELLOW + "Sampai jumpa di ekspedisi berikutnya!" + RESET);
                    System.out.println();
                    scanner.close();
                    return;
                default:
                    System.out.println(BRIGHT_RED + "\n  [!] Pilihan tidak valid. Masukkan angka 0 - 4." + RESET);
                    pause(scanner);
                    break;
            }
        }

        scanner.close();
    }

    // Menampilkan banner judul utama Bit Crawler
    private static void printBanner() {
        System.out.println();
        printTopBorder();
        printBoxCenter("");
        printBoxCenter(BRIGHT_CYAN + " ____  ___ _____    ____  ____     ___   __        __ _     _____ ____  ");
        printBoxCenter(BRIGHT_CYAN + "| __ )|_ _|_   _|  / ___||  _ \\   / _ \\  \\ \\      / /| |   | ____|  _ \\ ");
        printBoxCenter(BRIGHT_CYAN + "|  _ \\ | |  | |   | |    | |_) | / /_\\ \\  \\ \\ /\\ / / | |   |  _| | |_) |");
        printBoxCenter(BRIGHT_CYAN + "| |_) || |  | |   | |___ |  _ <  |  _  |   \\ V  V /  | |___| |___|  _ < ");
        printBoxCenter(BRIGHT_CYAN + "|____/|___| |_|    \\____||_| \\_\\ |_| |_|    \\_/\\_/   |_____|_____|_| \\_\\");
        printBoxCenter(BOLD + BRIGHT_YELLOW + "C O N S O L E   D U N G E O N   C R A W L E R   -   G R O U P   1 0");
        printMidBorder();
        printBoxCenter(BOLD + BRIGHT_WHITE + "Final Project Algoritma & Struktur Data  "
                + GRAY + "|  " + BOLD + BRIGHT_GREEN + "GROUP 10");
        printBoxCenter(GRAY + "Favian (077) | Destin (100) | Husein (101) | Lucky (150)");
        printMidBorder();
        printBoxCenter(BRIGHT_WHITE + "Algoritma: "
                + BRIGHT_CYAN + "Graph (DFS & BFS)" + GRAY + " | "
                + BRIGHT_PURPLE + "BST Inventory & Loot" + GRAY + " | "
                + BRIGHT_YELLOW + "Merge Sort O(n log n)");
        printBottomBorder();
    }

    // Memulai ekspedisi baru: input nama petualang & pilih tingkat kesulitan
    private static void handleStartExpedition(Scanner scanner) {
        System.out.println();
        printTopBorder();
        printBoxCenter(BOLD + BRIGHT_YELLOW + "PERSIAPAN EKSPEDISI DUNGEON");
        printBottomBorder();

        System.out.print("  " + BRIGHT_WHITE + "Nama Petualang " + GRAY + "(Enter untuk 'Adventurer')" + RESET
                + BRIGHT_YELLOW + " > " + RESET);
        if (!scanner.hasNextLine()) {
            return;
        }
        String playerName = scanner.nextLine().trim();
        if (playerName.isEmpty()) {
            playerName = "Adventurer";
        }

        int difficulty = chooseDifficulty(scanner);
        if (difficulty == -1) {
            return;
        }

        System.out.println();
        System.out.println(BRIGHT_CYAN + "  Mempersiapkan gerbang dungeon untuk " + BOLD + BRIGHT_WHITE + playerName
                + RESET + BRIGHT_CYAN + "..." + RESET);

        // TODO: Sambungkan ke Player & GameEngine setelah class selesai dibuat:
        // Player player = new Player(playerName);
        // GameEngine engine = new GameEngine(player, difficulty, scanner);
        // engine.start();

        // Preview sementara sebelum GameEngine dihubungkan
        GraphMap map = new GraphMap(1, difficulty);
        WanderingBoss boss = WanderingBoss.createForFloor(difficulty, 1, map.bossSpawnRoomId);
        Room bossRoom = map.rooms.get(boss.currentRoomId);

        System.out.println(GRAY + "  [Info] GameEngine belum terhubung - menampilkan preview Floor 1:" + RESET);
        System.out.println();
        map.printMap();
        System.out.println();
        System.out.println(BRIGHT_PURPLE + "  Wandering Boss Floor 1 : " + BOLD + BRIGHT_WHITE + boss.name + RESET
                + GRAY + " (HP: " + BRIGHT_GREEN + boss.maxHp
                + GRAY + " | ATK: " + BRIGHT_RED + boss.attack
                + GRAY + " | Spawn: " + BRIGHT_CYAN + (bossRoom != null ? bossRoom.getCode() : "-")
                + GRAY + " | Patroli: tiap " + BRIGHT_YELLOW + boss.moveInterval + GRAY + " langkah)" + RESET);
        System.out.println();
        map.printDebugInfo();
        pause(scanner);
    }

    // Menu pemilihan tingkat kesulitan (Easy, Medium, Hard)
    private static int chooseDifficulty(Scanner scanner) {
        while (true) {
            printDifficultyMenu();
            System.out.print(BOLD + BRIGHT_YELLOW + "  Difficulty > " + RESET);

            if (!scanner.hasNextLine()) {
                return -1;
            }
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    return GraphMap.DIFFICULTY_EASY;
                case "2":
                    return GraphMap.DIFFICULTY_MEDIUM;
                case "3":
                    return GraphMap.DIFFICULTY_HARD;
                case "0":
                    return -1;
                default:
                    System.out.println(BRIGHT_RED + "  [!] Pilihan tidak valid. Pilih 1, 2, 3, atau 0." + RESET);
                    break;
            }
        }
    }

    // Mode demo cepat untuk menguji procedural map generator & validasi DFS/BFS
    private static void handleMapDemo(Scanner scanner) {
        System.out.println();
        printTopBorder();
        printBoxCenter(BOLD + BRIGHT_PURPLE + "DEMO PROCEDURAL MAP GENERATOR");
        printBottomBorder();

        int difficulty = chooseDifficulty(scanner);
        if (difficulty == -1) {
            return;
        }

        GraphMap map = new GraphMap(1, difficulty);
        WanderingBoss boss = WanderingBoss.createForFloor(difficulty, 1, map.bossSpawnRoomId);

        System.out.println();
        map.printMap();
        System.out.println();
        System.out.println(BRIGHT_PURPLE + "  Boss Spawned : " + BOLD + BRIGHT_WHITE + boss.name + RESET
                + GRAY + " (HP: " + BRIGHT_GREEN + boss.maxHp
                + GRAY + " | ATK: " + BRIGHT_RED + boss.attack
                + GRAY + " | Gold: " + BRIGHT_YELLOW + boss.goldReward + "G"
                + GRAY + " | Patroli: tiap " + BRIGHT_CYAN + boss.moveInterval + GRAY + " langkah)" + RESET);
        System.out.println();
        map.printDebugInfo();
        pause(scanner);
    }
}
