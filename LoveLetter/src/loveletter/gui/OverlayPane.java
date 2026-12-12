package loveletter.gui;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * In-game replacement for dialog windows: dims the table and shows one panel in the middle.
 * While open it swallows all mouse input, so nothing underneath can be clicked.
 */
public class OverlayPane extends JPanel {
    private final GlassCard card = new GlassCard();
    private Runnable onEscape;

    public OverlayPane() {
        super(new GridBagLayout());
        setOpaque(false);
        add(card, new GridBagConstraints());
        addMouseListener(new MouseAdapter() { });
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() { });
        setVisible(false);
    }

    /** Shows the content. {@code onEscape} runs when Esc is pressed (null means Esc does nothing). */
    public void open(JComponent content, Runnable onEscape) {
        this.onEscape = onEscape;
        card.removeAll();
        card.add(content, BorderLayout.CENTER);
        setVisible(true);
        revalidate();
        repaint();
    }

    public void close() {
        setVisible(false);
        card.removeAll();
        onEscape = null;
    }

    public boolean isOpen() { return isVisible(); }

    public void escape() {
        if (onEscape != null) onEscape.run();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        g0.setColor(new Color(3, 5, 14, 195));
        g0.fillRect(0, 0, getWidth(), getHeight());
    }

    /** The rounded glass panel that holds the dialog content. */
    private static class GlassCard extends JPanel {
        GlassCard() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(28, 38, 28, 38));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = Gfx.create(g0);
            RoundRectangle2D shape = new RoundRectangle2D.Double(10, 10, getWidth() - 20, getHeight() - 20, 32, 32);
            Gfx.shadow(g, shape, 10);
            g.setColor(new Color(0x0C1228)); // solid base so the screen behind never shows through
            g.fill(shape);
            Gfx.glass(g, shape, Theme.withAlpha(Theme.GOLD, 170));
            g.setColor(Theme.withAlpha(Theme.GOLD, 40));
            g.draw(new RoundRectangle2D.Double(16, 16, getWidth() - 32, getHeight() - 32, 26, 26));
            g.dispose();
        }
    }
}
