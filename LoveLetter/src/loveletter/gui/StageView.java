package loveletter.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.JComponent;
import loveletter.model.CharacterCard;

/** The middle of the table: the deck, set-aside cards and the latest action. */
public class StageView extends JComponent {
    private String banner = "";
    private String prompt;
    private int deckSize;
    private List<CharacterCard> setAside = List.of();

    public StageView() {
        setOpaque(false);
    }

    public void update(String banner, String prompt, int deckSize, List<CharacterCard> setAside) {
        this.banner = banner == null ? "" : banner.trim();
        this.prompt = prompt;
        this.deckSize = deckSize;
        this.setAside = List.copyOf(setAside);
        repaint();
    }

    public Point getDeckCenter() {
        return new Point(getWidth() / 2, getHeight() / 2 + 10);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Gfx.create(g0);
        int w = getWidth();
        int h = getHeight();

        // the table surface
        RoundRectangle2D table = new RoundRectangle2D.Double(10, 2, w - 20, h - 6, 46, 46);
        g.setPaint(new GradientPaint(0, 0, new Color(0x145066), 0, h, new Color(0x0A2236)));
        g.fill(table);
        g.setStroke(new BasicStroke(2f));
        g.setColor(Theme.withAlpha(Theme.GOLD, 90));
        g.draw(table);
        g.setStroke(new BasicStroke(1f));
        g.setColor(Theme.withAlpha(Theme.GOLD, 35));
        g.draw(new RoundRectangle2D.Double(20, 12, w - 40, h - 26, 38, 38));
        // faint heart watermark
        g.setColor(new Color(255, 255, 255, 10));
        g.fill(Gfx.heartPath(w / 2.0, h / 2.0 + 6, Math.min(h * 0.9, 240)));

        // deck pile
        int cardH = (int) Math.max(70, Math.min(h * 0.58, 150));
        int cardW = (int) (cardH * CardPainter.WIDTH / (double) CardPainter.HEIGHT);
        Point c = getDeckCenter();
        int layers = Math.max(1, Math.min(5, deckSize / 2 + 1));
        for (int i = layers - 1; i >= 0; i--) {
            Graphics2D layer = (Graphics2D) g.create();
            layer.translate(c.x - cardW / 2 - i * 1.5, c.y - cardH / 2 - i * 2.0);
            CardPainter.paintCard(layer, cardW, cardH, null, false, false, false);
            layer.dispose();
        }
        if (deckSize > 0) {
            g.setColor(new Color(0x0B1230));
            g.fill(new Ellipse2D.Double(c.x + cardW / 2.0 - 16, c.y + cardH / 2.0 - 16, 32, 32));
            g.setColor(Theme.GOLD);
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Ellipse2D.Double(c.x + cardW / 2.0 - 16, c.y + cardH / 2.0 - 16, 32, 32));
            g.setFont(Theme.ui(Font.BOLD, 14f));
            g.setColor(Theme.GOLD_LIGHT);
            Gfx.centerText(g, String.valueOf(deckSize), new Rectangle2D.Double(c.x + cardW / 2.0 - 16, c.y + cardH / 2.0 - 16, 32, 32));
        }
        g.setFont(Theme.ui(Font.BOLD, 11f));
        g.setColor(Theme.MUTED);
        Gfx.centerText(g, "DECK", new Rectangle2D.Double(c.x - 40, c.y + cardH / 2.0 + 6, 80, 16));

        // set-aside cards (two-player rule)
        if (!setAside.isEmpty()) {
            int x = c.x + cardW / 2 + 60;
            g.setFont(Theme.ui(Font.BOLD, 11f));
            g.setColor(Theme.MUTED);
            g.drawString("SET ASIDE", x, c.y - 24);
            for (int i = 0; i < setAside.size(); i++) {
                CardPainter.paintChip(g, x + i * 30, c.y - 14, 26, 36, setAside.get(i).getValue(), false);
            }
        }

        // banner or prompt on top
        String text = prompt != null ? prompt : banner;
        if (!text.isEmpty()) {
            g.setFont(Theme.ui(prompt != null ? Font.BOLD : Font.PLAIN, 15f));
            String shown = Gfx.fit(g, text, w - 120);
            int tw = g.getFontMetrics().stringWidth(shown);
            RoundRectangle2D pill = new RoundRectangle2D.Double((w - tw - 44) / 2.0, 20, tw + 44, 36, 36, 36);
            if (prompt != null) {
                for (int i = 3; i >= 1; i--) {
                    g.setColor(Theme.withAlpha(Theme.GOLD, (int) (18 + Gfx.pulse() * 22)));
                    g.setStroke(new BasicStroke(i * 3f));
                    g.draw(pill);
                }
            }
            Gfx.glass(g, pill, prompt != null ? Theme.GOLD : Theme.withAlpha(Color.WHITE, 50));
            g.setColor(prompt != null ? Theme.GOLD_LIGHT : Theme.TEXT);
            Gfx.centerText(g, shown, pill.getBounds2D());
        }
        g.dispose();
    }
}
