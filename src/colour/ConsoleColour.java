package colour;

import java.nio.charset.Charset;
import java.util.Scanner;

public class ConsoleColour {

    // ANSI Console Colors
    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String DIM = "\u001B[2m";

    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String PURPLE = "\u001B[35m";
    public static final String CYAN = "\u001B[36m";
    public static final String WHITE = "\u001B[37m";
    public static final String GRAY = "\u001B[90m";

    public static final String BRIGHT_RED = "\u001B[91m";
    public static final String BRIGHT_GREEN = "\u001B[92m";
    public static final String BRIGHT_YELLOW = "\u001B[93m";
    public static final String BRIGHT_PURPLE = "\u001B[95m";
    public static final String BRIGHT_CYAN = "\u001B[96m";
    public static final String BRIGHT_WHITE = "\u001B[97m";

    public static final int BOX_WIDTH = 82;
    private static final boolean USE_UNICODE_BOX = supportsUnicodeBox();

    private static final String TL = USE_UNICODE_BOX ? "╔" : "+";
    private static final String TR = USE_UNICODE_BOX ? "╗" : "+";
    private static final String BL = USE_UNICODE_BOX ? "╚" : "+";
    private static final String BR = USE_UNICODE_BOX ? "╝" : "+";
    private static final String ML = USE_UNICODE_BOX ? "╠" : "+";
    private static final String MR = USE_UNICODE_BOX ? "╣" : "+";
    private static final String H = USE_UNICODE_BOX ? "═" : "=";
    private static final String V = USE_UNICODE_BOX ? "║" : "|";

    // Cek apakah encoding terminal saat ini (Cp437 / Cp850 / UTF-8) mendukung
    // karakter box
    private static boolean supportsUnicodeBox() {
        try {
            String enc = System.getProperty("stdout.encoding", Charset.defaultCharset().name());
            return Charset.forName(enc).newEncoder().canEncode('\u2554');
        } catch (Exception e) {
            return false;
        }
    }

    // Menghapus kode warna ANSI saat menghitung panjang teks agar border kanan
    // selalu sejajar
    public static String stripAnsi(String text) {
        return text.replaceAll("\u001B\\[[;\\d]*m", "");
    }

    public static void printTopBorder() {
        System.out.println(BRIGHT_CYAN + TL + H.repeat(BOX_WIDTH) + TR + RESET);
    }

    public static void printMidBorder() {
        System.out.println(BRIGHT_CYAN + ML + H.repeat(BOX_WIDTH) + MR + RESET);
    }

    public static void printBottomBorder() {
        System.out.println(BRIGHT_CYAN + BL + H.repeat(BOX_WIDTH) + BR + RESET);
    }

    public static void printBoxCenter(String text) {
        int len = stripAnsi(text).length();
        int totalPad = Math.max(0, BOX_WIDTH - len);
        int leftPad = totalPad / 2;
        int rightPad = totalPad - leftPad;
        System.out.println(BRIGHT_CYAN + V + RESET
                + " ".repeat(leftPad) + text + RESET + " ".repeat(rightPad)
                + BRIGHT_CYAN + V + RESET);
    }

    public static void printBoxLeft(String text) {
        int len = stripAnsi(text).length();
        int rightPad = Math.max(0, BOX_WIDTH - len - 2);
        System.out.println(BRIGHT_CYAN + V + RESET
                + "  " + text + RESET + " ".repeat(rightPad)
                + BRIGHT_CYAN + V + RESET);
    }

    // Menjeda layar agar pemain sempat membaca output sebelum kembali ke menu
    public static void pause(Scanner scanner) {
        System.out.print("\n" + GRAY + "  Tekan [ENTER] untuk kembali ke Main Menu..." + RESET);
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    // Menampilkan daftar opsi pada Main Menu
    public static void printMainMenu() {
        System.out.println();
        printTopBorder();
        printBoxCenter(BOLD + BRIGHT_YELLOW + "GUILD KOTA - PAPAN EKSPEDISI");
        printMidBorder();
        printBoxLeft(BRIGHT_GREEN + "[1]" + RESET + " " + BOLD + BRIGHT_WHITE + "Mulai Ekspedisi Baru" + RESET
                + GRAY + "      - Pilih difficulty & masuki dungeon");
        printBoxLeft(BRIGHT_CYAN + "[2]" + RESET + " " + BOLD + BRIGHT_WHITE + "Panduan & Legenda" + RESET
                + GRAY + "         - Kontrol, simbol ruangan & mekanik");
        printBoxLeft(BRIGHT_PURPLE + "[3]" + RESET + " " + BOLD + BRIGHT_WHITE + "Demo Map Generator" + RESET
                + GRAY + "        - Uji graph peta, validasi DFS & BFS");
        printBoxLeft(BRIGHT_YELLOW + "[4]" + RESET + " " + BOLD + BRIGHT_WHITE + "Tentang & Kredit Tim" + RESET
                + GRAY + "      - Info Final Project ASD 2026");
        printBoxLeft(BRIGHT_RED + "[0]" + RESET + " " + BOLD + BRIGHT_WHITE + "Keluar");
        printBottomBorder();
    }

    // Menampilkan box pilihan tingkat difficulty
    public static void printDifficultyMenu() {
        System.out.println();
        printTopBorder();
        printBoxLeft(BOLD + BRIGHT_WHITE + "Pilih Tingkat Kesulitan:");
        printMidBorder();
        printBoxLeft(BRIGHT_GREEN + "[1] Easy   (Apprentice)" + GRAY
                + " - 4x4 | 8-10 ruang  | Boss tiap 3 turn | Campfire: Ya");
        printBoxLeft(BRIGHT_YELLOW + "[2] Medium (Veteran)" + GRAY
                + "    - 5x5 | 13-15 ruang | Boss tiap 2 turn | Campfire: Ya");
        printBoxLeft(BRIGHT_RED + "[3] Hard   (Champion)" + GRAY
                + "   - 6x6 | 18-21 ruang | Boss tiap 1 turn | Campfire: Tidak");
        printBoxLeft(GRAY + "[0] Kembali ke Main Menu");
        printBottomBorder();
    }

    // Menampilkan panduan bermain, kontrol, dan legenda simbol ruangan
    public static void showGuide(Scanner scanner) {
        System.out.println();
        printTopBorder();
        printBoxCenter(BOLD + BRIGHT_CYAN + "PANDUAN BERMAIN & LEGENDA");
        printMidBorder();
        printBoxLeft(BOLD + BRIGHT_YELLOW + "1. Konsep Gameplay");
        printBoxLeft(BRIGHT_WHITE + "   - Endless dungeon crawler tanpa sistem level.");
        printBoxLeft(BRIGHT_WHITE + "   - Progresi bergantung pada equipment, potion & strategi navigasi.");
        printBoxLeft(BRIGHT_WHITE + "   - Cari [E] Exit untuk lanjut ke floor berikutnya atau pulang ke kota.");
        printBoxLeft("");
        printBoxLeft(BOLD + BRIGHT_YELLOW + "2. Kontrol Navigasi & Aksi");
        printBoxLeft(
                "   " + BRIGHT_GREEN + "[W / A / S / D]" + RESET + "  Bergerak ke Atas / Kiri / Bawah / Kanan");
        printBoxLeft("   " + BRIGHT_CYAN + "[I]" + RESET + "              Buka Inventory ");
        printBoxLeft("   " + BRIGHT_CYAN + "[P]" + RESET + "              Lihat Status Adventurer & Equipment");
        printBoxLeft("   " + BRIGHT_PURPLE + "[debug]" + RESET
                + "          Tampilkan informasi algoritma DFS, BFS & patroli Boss");
        printBoxLeft("   " + BRIGHT_RED + "[Q]" + RESET + "              Keluar dari ekspedisi");
        printBoxLeft("");
        printBoxLeft(BOLD + BRIGHT_YELLOW + "3. Legenda Simbol Ruangan");
        printBoxLeft("   " + BRIGHT_CYAN + "[@]" + RESET + " Kamu         "
                + BRIGHT_GREEN + "[S]" + RESET + " Start           "
                + GRAY + "[.]" + RESET + " Ruang Kosong / Cleared");
        printBoxLeft("   " + BRIGHT_RED + "[M]" + RESET + " Monster      "
                + BRIGHT_YELLOW + "[T]" + RESET + " Treasure        "
                + BRIGHT_GREEN + "[$]" + RESET + " Shop (Aman dari Boss)");
        printBoxLeft("   " + BRIGHT_YELLOW + "[C]" + RESET + " Campfire     "
                + BRIGHT_PURPLE + "[E]" + RESET + " Portal Exit     "
                + BRIGHT_RED + "[B]/[!] " + RESET + " Ruangan Berisi Boss");
        printBoxLeft("");
        printBoxLeft(BOLD + BRIGHT_YELLOW + "4. Fog of War & Wandering Boss");
        printBoxLeft(BRIGHT_WHITE + "   - Ruangan yang belum dikunjungi tertutup kabut [?].");
        printBoxLeft(BRIGHT_WHITE + "   - Wandering Boss berpatroli di ruangan non-safe (Secara Random).");
        printBoxLeft(BRIGHT_WHITE + "   - Radar BFS memberi peringatan [!] jika Boss berjarak <= 2 langkah.");
        printBottomBorder();
        pause(scanner);
    }

    // Menampilkan informasi proyek, struktur data, dan tim pengembang
    public static void showCredits(Scanner scanner) {
        System.out.println();
        printTopBorder();
        printBoxCenter(BOLD + BRIGHT_YELLOW + "TENTANG GAME & KREDIT TIM");
        printMidBorder();
        printBoxLeft(BRIGHT_WHITE + "Mata Kuliah : " + BRIGHT_WHITE + "Algoritma & Struktur Data (ASD) - Kelas D");
        printBoxLeft(BRIGHT_WHITE + "Departemen  : " + BRIGHT_WHITE + "Departemen Sistem Informasi");
        printBoxLeft(BRIGHT_WHITE + "Semester    : " + BRIGHT_WHITE + "Semester 3 - Gasal 2026/2027");
        printMidBorder();
        printBoxLeft(BOLD + BRIGHT_GREEN + "Tim Pengembang (Group 10):");
        printBoxLeft(BRIGHT_WHITE + "   - Favian Alana Husein      " + GRAY + "(5026251077)");
        printBoxLeft(BRIGHT_WHITE + "   - Destin Yoga Aghniansyah  " + GRAY + "(5026251100)");
        printBoxLeft(BRIGHT_WHITE + "   - Muh. Husein Aqillah      " + GRAY + "(5026251101)");
        printBoxLeft(BRIGHT_WHITE + "   - Lucky Thierry Maulana Irham Attalla    " + GRAY + "(5026251150)");
        printMidBorder();
        printBoxLeft(BOLD + BRIGHT_YELLOW + "Struktur Data & Algoritma:");
        printBoxLeft(
                "   - " + BRIGHT_CYAN + "Hybrid Grid-Graph (DFS & BFS)" + GRAY + " -> Peta, Navigasi & Radar Boss");
        printBoxLeft("   - " + BRIGHT_PURPLE + "BST Inventory & Drop Table" + GRAY + "    -> Penyimpanan & Loot Item");
        printBoxLeft("   - " + BRIGHT_YELLOW + "Merge Sort" + GRAY + "         -> Sorting Inventory");
        printBottomBorder();
        pause(scanner);
    }
}