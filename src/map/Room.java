package map;

import java.util.ArrayList;
import java.util.List;

public class Room {

    // Room Types
    public static final String START = "START";
    public static final String EMPTY = "EMPTY";
    public static final String MONSTER = "MONSTER";
    public static final String TREASURE = "TREASURE";
    public static final String SHOP = "SHOP";
    public static final String CAMPFIRE = "CAMPFIRE";
    public static final String BOSS = "BOSS";
    public static final String EXIT = "EXIT";

    // Attributes
    public int id;
    public int row;
    public int col;
    public String type;
    public boolean isCleared;
    public List<Integer> neighbors;

    public Room(int id, int row, int col, String type) {
        this.id = id;
        this.row = row;
        this.col = col;
        this.type = type;
        this.isCleared = false;
        this.neighbors = new ArrayList<>();
    }

    public boolean isSafe() {
        return SHOP.equals(type) || CAMPFIRE.equals(type);
    }

    public String getCode() {
        return String.format("R%02d", id);
    }

    public String getSymbol() {
        switch (type) {
            case START:
                return "[S]";
            case EMPTY:
                return "[.]";
            case MONSTER:
                return "[M]";
            case TREASURE:
                return "[T]";
            case SHOP:
                return "[$]";
            case CAMPFIRE:
                return "[C]";
            case BOSS:
                return "[B]";
            case EXIT:
                return "[E]";
            default:
                return "[?]";
        }
    }
}
