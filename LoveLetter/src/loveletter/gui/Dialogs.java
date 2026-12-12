package loveletter.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Builders for the content of in-game dialogs, so every screen looks the same. */
public final class Dialogs {
    private Dialogs() { }

    /** Title on top, body in the middle and a row of buttons at the bottom. */
    public static JPanel panel(String title, JComponent body, JComponent... buttons) {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setOpaque(false);
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(Theme.display(Font.BOLD, 28f));
        heading.setForeground(Theme.GOLD_LIGHT);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        if (buttons.length > 0) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
            row.setOpaque(false);
            for (JComponent b : buttons) row.add(b);
            panel.add(row, BorderLayout.SOUTH);
        }
        return panel;
    }

    /** A wrapped, centered paragraph. The text is escaped, so player names are safe. */
    public static JLabel text(String text) {
        JLabel label = new JLabel("<html><div style='text-align:center;width:380px'>"
                + Theme.escape(text).replace("\n", "<br>") + "</div></html>", SwingConstants.CENTER);
        label.setFont(Theme.ui(Font.PLAIN, 15f));
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel bigText(String text, Color color) {
        JLabel label = new JLabel("<html><div style='text-align:center;width:380px'>"
                + Theme.escape(text).replace("\n", "<br>") + "</div></html>", SwingConstants.CENTER);
        label.setFont(Theme.display(Font.BOLD, 22f));
        label.setForeground(color);
        return label;
    }

    /** Several components stacked vertically (centered, natural height) with spacing. */
    public static JPanel column(int gap, JComponent... parts) {
        JPanel column = new JPanel();
        column.setLayout(new javax.swing.BoxLayout(column, javax.swing.BoxLayout.Y_AXIS));
        column.setOpaque(false);
        for (int i = 0; i < parts.length; i++) {
            parts[i].setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
            if (i > 0) column.add(javax.swing.Box.createVerticalStrut(gap));
            column.add(parts[i]);
        }
        return column;
    }

    /** A simple styled table: header row plus one row of cells per entry. */
    public static JPanel table(String[] headers, List<Object[]> rows, List<Color> rowColors) {
        JPanel grid = new JPanel(new GridLayout(rows.size() + 1, headers.length, 6, 8));
        grid.setOpaque(false);
        for (String header : headers) {
            JLabel label = new JLabel(header, SwingConstants.CENTER);
            label.setFont(Theme.ui(Font.BOLD, 12f));
            label.setForeground(Theme.MUTED);
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.withAlpha(Theme.GOLD, 90)));
            grid.add(label);
        }
        for (int r = 0; r < rows.size(); r++) {
            Object[] row = rows.get(r);
            for (int c = 0; c < row.length; c++) {
                JLabel label = new JLabel(String.valueOf(row[c]), SwingConstants.CENTER);
                label.setFont(Theme.ui(c == 0 ? Font.BOLD : Font.PLAIN, 16f));
                label.setForeground(c == 0 ? rowColors.get(r) : Theme.TEXT);
                grid.add(label);
            }
        }
        return grid;
    }
}
