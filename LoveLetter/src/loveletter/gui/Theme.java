package loveletter.gui;

import java.awt.Color;
import java.awt.Font;
import javax.swing.UIManager;

/** Colors and fonts shared by every screen. */
public final class Theme {
    public static final Color BG = new Color(0x080D1B);
    public static final Color BG_MID = new Color(0x16254B);
    public static final Color PANEL = new Color(0x131B33);
    public static final Color GOLD = new Color(0xE9B949);
    public static final Color GOLD_LIGHT = new Color(0xFFE6A3);
    public static final Color GOLD_DARK = new Color(0x8E6A1C);
    public static final Color TEXT = new Color(0xF3F0E8);
    public static final Color MUTED = new Color(0x93A0BD);
    public static final Color DANGER = new Color(0xE5484D);
    public static final Color SUCCESS = new Color(0x3DD68C);
    public static final Color CYAN = new Color(0x5CE1FF);

    private static final Color[] PLAYER_COLORS = {
        new Color(0xF5B84B), new Color(0x4DB6FF), new Color(0xFF6B9A), new Color(0x6EE7A8)
    };
    private static final Color[] CARD_COLORS = {
        Color.GRAY,
        new Color(0x3E5C8A), // 1 Guard
        new Color(0x6B4FA0), // 2 Priest
        new Color(0x9A5A2A), // 3 Baron
        new Color(0x24897C), // 4 Handmaid
        new Color(0x2F5BC7), // 5 Prince
        new Color(0xA42A3D), // 6 King
        new Color(0xA8348A), // 7 Countess
        new Color(0xD0679E)  // 8 Princess
    };

    private Theme() { }

    public static Color playerColor(int index) { return PLAYER_COLORS[index % PLAYER_COLORS.length]; }

    public static Color cardColor(int value) { return CARD_COLORS[value]; }

    /** Clean sans-serif for interface text. */
    public static Font ui(int style, float size) {
        return new Font(Font.SANS_SERIF, style, 12).deriveFont(size);
    }

    /** Serif for titles and card names. */
    public static Font display(int style, float size) {
        return new Font(Font.SERIF, style, 12).deriveFont(size);
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /** Uses the system look and feel for the few native parts (the file chooser). */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // The default look and feel is fine as a fallback.
        }
    }

    /** Escapes text so player names cannot inject HTML into labels. */
    public static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
