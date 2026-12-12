package loveletter.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import loveletter.model.CardFactory;

/** Shows how many copies of each card the viewer has not seen yet (helps deduction). */
public class TrackerView extends JComponent {
    private int[] counts = new int[CardFactory.HIGHEST_VALUE + 1];
    private boolean shown = true;

    public TrackerView() {
        setPreferredSize(new Dimension(230, 118));
        setOpaque(false);
        setToolTipText("Copies of each card that are still hidden from you (deck and other hands)");
    }

    /** Hidden while the hand is face down, but it keeps its place so the layout does not jump. */
    public void setShown(boolean shown) {
        this.shown = shown;
        repaint();
    }

    public void setCounts(int[] counts) {
        this.counts = counts.clone();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        if (!shown) return;
        Graphics2D g = Gfx.create(g0);
        RoundRectangle2D box = new RoundRectangle2D.Double(4, 4, getWidth() - 8, getHeight() - 8, 20, 20);
        Gfx.glass(g, box, Theme.withAlpha(Color.WHITE, 40));
        g.setFont(Theme.ui(Font.BOLD, 10.5f));
        g.setColor(Theme.MUTED);
        g.drawString("NOT YET SEEN", 18, 24);
        for (int v = CardFactory.LOWEST_VALUE; v <= CardFactory.HIGHEST_VALUE; v++) {
            int col = (v - 1) % 4;
            int row = (v - 1) / 4;
            int x = 18 + col * 51;
            int y = 32 + row * 40;
            CardPainter.paintChip(g, x, y, 22, 30, v, counts[v] == 0);
            g.setFont(Theme.ui(Font.BOLD, 13f));
            g.setColor(counts[v] == 0 ? Theme.withAlpha(Theme.MUTED, 140) : Theme.TEXT);
            g.drawString("\u00D7" + counts[v], x + 25, y + 20);
        }
        g.dispose();
    }

}
