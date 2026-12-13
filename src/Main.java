import java.util.Scanner;

import Map.GraphMap;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("========================================");
            System.out.println("      BIT CRAWLER - MAP GENERATOR       ");
            System.out.println("========================================");

            System.out.println("Pilih Tingkat Kesulitan:");
            System.out.println("  [1] Easy   (Apprentice - 4x4)");
            System.out.println("  [2] Medium (Veteran    - 5x5)");
            System.out.println("  [3] Hard   (Champion   - 6x6)");
            System.out.println("  [0] Keluar");
            System.out.print("Pilihan > ");

            String input = scanner.nextLine().trim();
            int difficulty;

            switch (input) {
                case "1":
                    difficulty = GraphMap.DIFFICULTY_EASY;
                    break;
                case "2":
                    difficulty = GraphMap.DIFFICULTY_MEDIUM;
                    break;
                case "3":
                    difficulty = GraphMap.DIFFICULTY_HARD;
                    break;
                case "0":
                    System.out.println("Keluar dari program.");
                    scanner.close();
                    return;
                default:
                    System.out.println("Pilihan tidak valid.\n");
                    continue;
            }

            GraphMap map = new GraphMap(1, difficulty);
            System.out.println();
            map.printMap();
            System.out.println();
            map.printDebugInfo();
            System.out.println();
        }
    }
}
