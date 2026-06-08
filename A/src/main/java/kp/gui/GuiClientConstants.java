package kp.gui;

import java.awt.*;

/**
 * GUI client constants.
 */
public class GuiClientConstants {
    public static final String TITLE = "GUI Client";
    public static final String APP_ICON = "/images/icon.gif";
    //  find employees using semantic occupation approximation
    public static final String FIND_EMPLOYEES_BY_OCCUPATION_TITLE = "Find Employees by Occupation";
    public static final String FIND_EMPLOYEES_NEAR_CITY_TITLE = "Find Employees near City";
    public static final String FIND_EMPLOYEES_BY_GENDER_TITLE = "Find Employees by Gender";
    public static final Dimension WINDOW_DIMENSION = new Dimension(600, 900);
    public static final String QUERY_BUTTON_LABEL = "<html><font color=#bb0000>Run Query</font>";
    public static final Dimension QUERY_BUTTON_DIMENSION = new Dimension(68, 22);
    /*
    Java's Color.GREEN is #00FF00 (Lime)
    Color.YELLOW predefined in Swing
    Color.LIGHT_GRAY Predefined in Swing
     */
    public static final Color ALICE_BLUE = Color.decode("#F0F8FF");
    public static final Color BISQUE = Color.decode("#FFE4C4");
    public static final Color BROWN = Color.decode("#A52A2A"); // 'redBrown'
    public static final Color CHOCOLATE = Color.decode("#D2691E");
    public static final Color CORNSILK = Color.decode("#FFF8DC");
    public static final Color GOLD = Color.decode("#FFD700");
    public static final Color HONEYDEW = Color.decode("#F0FFF0");
    public static final Color LAVENDER = Color.decode("#E6E6FA");
    public static final Color LIGHT_CYAN = Color.decode("#E0FFFF");
    public static final Color LIGHT_YELLOW = Color.decode("#FFFFE0");
    public static final Color MISTY_ROSE = Color.decode("#FFE4E1");
    public static final Color OLIVE = Color.decode("#808000");
    public static final Color ORANGE_DARK = Color.decode("#FF5C00");
    public static final Color SADDLE_BROWN = Color.decode("#8B4513");
    public static final Color SALMON = Color.decode("#FA8072");
    public static final Color SIENNA = Color.decode("#A0522D");
    public static final Color VIOLET = Color.decode("#EE82EE");

    /**
     * Private constructor to prevent instantiation.
     */
    private GuiClientConstants() {
        throw new IllegalStateException("Utility class");
    }
}
