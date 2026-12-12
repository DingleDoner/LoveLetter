package loveletter.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import loveletter.logic.Game;
import loveletter.model.CharacterCard;
import loveletter.model.Player;

/** One player's place at the table: avatar, name, token hearts, hand size and public discards. */
public class SeatView extends JComponent {
    public enum Highlight { NONE, TARGET, THROW }

    /** A splat left by a thrown object; position is a fraction of the seat's size. */
    public record Stain(Color color, double x, double y, double radius) { }

    private static final int CHIP_W = 20;
    private static final int CHIP_H = 28;
    private static final int CHIP_Y = 72;

    private final Player player;
    private final Game game;
    private final int colorIndex;
    private final List<ActionListener> listeners = new ArrayList<>();
    private Highlight highlight = Highlight.NONE;
    private boolean showHand = true;
    private List<Stain> stains = List.of();

    public SeatView(Player player, Game game, int colorIndex) {
        this.player = player;
        this.game = game;
        this.colorIndex = colorIndex;
        setPreferredSize(new Dimension(300, 118));
        setOpaque(false);
        addMouseListener(new ClickHandler());
    }

    public Player getPlayer() { return player; }

    public void addActionListener(ActionListener listener) { listeners.add(listener); }

    /** The viewer's own hand is shown big at the bottom, so the viewer's seat hides the small card backs. */
    public void setShowHand(boolean showHand) { this.showHand = showHand; }

    public void setStains(List<Stain> stains) {
        this.stains = List.copyOf(stains);
        repaint();
    }

    public void setHighlight(Highlight highlight) {
        this.highlight = highlight;
        setCursor(highlight == Highlight.NONE ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        repaint();
    }

    private boolean isActiveTurn() {
        return !game.isRoundOver() && game.getCurrentPlayer() == player;
    }

    /** True if the seat has a pulsing outline that needs regular repaints. */
    public boolean needsAnimation() {
        return isActiveTurn() || highlight != Highlight.NONE;
    }

    /** Where the next discarded card lands, in this component's coordinates. */
    public Point getDiscardAnchor() {
        int slot = Math.min(player.getDiscards().size(), 8);
        return new Point(20 + slot * (CHIP_W + 3) + CHIP_W / 2, CHIP_Y + CHIP_H / 2);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Gfx.create(g0);
        int w = getWidth();
        int h = getHeight();
        boolean out = player.isEliminated();
        Color color = Theme.playerColor(colorIndex);
        RoundRectangle2D box = new RoundRectangle2D.Double(6, 6, w - 12, h - 14, 24, 24);

        g.setComposite(java.awt.AlphaComposite.SrcOver.derive(out ? 0.55f : 1f));
        Gfx.shadow(g, box, 6);
        Color border = Theme.withAlpha(Color.WHITE, 40);
        if (highlight != Highlight.NONE) {
            Color glow = highlight == Highlight.TARGET ? Theme.CYAN : new Color(0xFF8A4C);
            paintGlow(g, box, glow);
            border = glow;
        } else if (isActiveTurn()) {
            paintGlow(g, box, Theme.GOLD);
            border = Theme.GOLD;
        }
        Gfx.glass(g, box, border);

        // avatar, name and hearts
        Gfx.avatar(g, 42, 40, 25, player.getName(), color, player.getKind().isBot());
        g.setFont(Theme.ui(Font.BOLD, 16f));
        g.setColor(out ? Theme.MUTED : Theme.TEXT);
        g.drawString(Gfx.fit(g, player.getName(), w - 170), 78, 34);
        g.setFont(Theme.ui(Font.PLAIN, 11f));
        g.setColor(Theme.MUTED);
        g.drawString(player.getKind().isBot() ? player.getKind().toString().toUpperCase() : "PLAYER", 78, 49);
        int goal = game.getTokensToWin();
        double step = Math.min(18, (w - 170) / (double) goal);
        for (int i = 0; i < goal; i++) {
            Gfx.heart(g, 84 + i * step, 62, 13, i < player.getTokens());
        }

        // hand: face-down cards on the right
        int cards = showHand ? player.getHand().size() : 0;
        for (int i = 0; i < cards; i++) {
            Graphics2D c = (Graphics2D) g.create();
            AffineTransform at = AffineTransform.getTranslateInstance(w - 52 - i * 20, 14);
            at.rotate(Math.toRadians(-7 + i * 14), 14, 20);
            c.transform(at);
            CardPainter.paintCard(c, 30, 44, null, false, false, false);
            c.dispose();
        }

        // public discards
        int x = 20;
        for (CharacterCard card : player.getDiscards()) {
            CardPainter.paintChip(g, x, CHIP_Y, CHIP_W, CHIP_H, card.getValue(), false);
            x += CHIP_W + 3;
        }
        if (player.getDiscards().isEmpty()) {
            g.setFont(Theme.ui(Font.ITALIC, 11f));
            g.setColor(Theme.withAlpha(Theme.MUTED, 150));
            g.drawString("no discards yet", 22, CHIP_Y + 18);
        }
        if (player.isProtected()) paintBadge(g, w - 20, CHIP_Y + 14, "PROTECTED", new Color(0x4DB6FF));

        if (!stains.isEmpty()) {
            Graphics2D s = (Graphics2D) g.create();
            s.clip(box);
            for (Stain stain : stains) {
                s.setColor(Theme.withAlpha(stain.color(), 135));
                s.fill(new java.awt.geom.Ellipse2D.Double(stain.x() * w - stain.radius(), stain.y() * h - stain.radius() * 0.8,
                        stain.radius() * 2, stain.radius() * 1.6));
            }
            s.dispose();
        }

        if (out) {
            Graphics2D s = (Graphics2D) g.create();
            s.setComposite(java.awt.AlphaComposite.SrcOver);
            s.rotate(Math.toRadians(-8), w / 2.0, h / 2.0);
            s.setFont(Theme.display(Font.BOLD, 34f));
            s.setColor(Theme.withAlpha(Theme.DANGER, 220));
            s.setStroke(new BasicStroke(3f));
            s.draw(new RoundRectangle2D.Double(w / 2.0 - 52, h / 2.0 - 25, 104, 46, 10, 10));
            Gfx.centerText(s, "OUT", new Rectangle2D.Double(w / 2.0 - 52, h / 2.0 - 25, 104, 46));
            s.dispose();
        }
        g.dispose();
    }

    private void paintGlow(Graphics2D g, RoundRectangle2D box, Color color) {
        double pulse = Gfx.pulse();
        for (int i = 4; i >= 1; i--) {
            g.setColor(Theme.withAlpha(color, (int) (22 + pulse * 22 + (5 - i) * 8)));
            g.setStroke(new BasicStroke(i * 3f));
            g.draw(box);
        }
    }

    private void paintBadge(Graphics2D g, int rightX, int centerY, String text, Color color) {
        g.setFont(Theme.ui(Font.BOLD, 10.5f));
        int tw = g.getFontMetrics().stringWidth(text);
        RoundRectangle2D pill = new RoundRectangle2D.Double(rightX - tw - 22, centerY - 10, tw + 22, 20, 20, 20);
        g.setColor(Theme.withAlpha(color, 50));
        g.fill(pill);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(pill);
        g.drawString(text, rightX - tw - 6, centerY + 4);
        g.fill(new java.awt.geom.Ellipse2D.Double(rightX - tw - 18, centerY - 3, 6, 6));
    }

    private void fire() {
        ActionEvent event = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, player.getName());
        for (ActionListener l : new ArrayList<>(listeners)) l.actionPerformed(event);
    }

    private class ClickHandler extends MouseAdapter {
        @Override
        public void mouseReleased(MouseEvent e) {
            if (highlight != Highlight.NONE && contains(e.getPoint())) fire();
        }
    }
}
