package loveletter.gui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.Timer;
import loveletter.model.CharacterCard;

/** A clickable card. Can start face down and flip to its face with a turning animation. */
public class CardView extends JComponent {
    private static final int FLIP_MS = 420;
    private static final int INSET = 8;
    private static final int LIFT = 12;

    private final CharacterCard card;
    private final List<ActionListener> listeners = new ArrayList<>();
    private boolean showingFront;
    private boolean clickable = true;
    private boolean dimmed;
    private boolean hover;
    private boolean hinted;
    private boolean flipping;
    private double flipProgress;
    private long flipStart;
    private final Timer flipTimer = new Timer(15, e -> stepFlip());

    public CardView(CharacterCard card, boolean faceUp) {
        this.card = card;
        this.showingFront = faceUp;
        setPreferredSize(new Dimension(CardPainter.WIDTH + 2 * INSET, CardPainter.HEIGHT + LIFT + INSET));
        setMinimumSize(new Dimension(110, 160));
        setOpaque(false);
        addMouseListener(new HoverHandler());
        updateTooltip();
    }

    public CharacterCard getCard() { return card; }

    public void addActionListener(ActionListener listener) { listeners.add(listener); }

    public void setClickable(boolean clickable) {
        this.clickable = clickable;
        updateCursor();
        repaint();
    }

    /** Highlights the card as the recommended move. */
    public void setHinted(boolean hinted) {
        this.hinted = hinted;
        repaint();
    }

    public void setDimmed(boolean dimmed) {
        this.dimmed = dimmed;
        repaint();
    }

    /** Turns the card face up with an animation. Does nothing if it is already face up. */
    public void flipToFront() {
        if (showingFront || flipping) return;
        flipping = true;
        flipProgress = 0;
        flipStart = System.nanoTime();
        flipTimer.start();
    }

    private void stepFlip() {
        flipProgress = (System.nanoTime() - flipStart) / 1_000_000.0 / FLIP_MS;
        if (flipProgress >= 1) {
            flipProgress = 1;
            flipping = false;
            showingFront = true;
            flipTimer.stop();
            updateTooltip();
            updateCursor();
        }
        repaint();
    }

    private void updateTooltip() {
        setToolTipText(showingFront ? card.getDescription() : null);
    }

    private void updateCursor() {
        setCursor(showingFront && clickable ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        boolean front = showingFront;
        double scaleX = 1;
        if (flipping) {
            scaleX = Math.max(0.03, Math.abs(1 - 2 * flipProgress));
            front = flipProgress >= 0.5;
        }
        boolean raised = (hover && clickable && showingFront) || (hinted && showingFront);
        g.translate(getWidth() / 2.0, 0);
        g.scale(scaleX, 1);
        g.translate(-getWidth() / 2.0, 0);
        g.translate(INSET, raised ? 0 : LIFT);
        CardPainter.paintCard(g, getWidth() - 2 * INSET, getHeight() - LIFT - INSET, card, front, raised, dimmed);
        g.dispose();
    }

    private void fire() {
        ActionEvent event = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "card");
        for (ActionListener listener : new ArrayList<>(listeners)) listener.actionPerformed(event);
    }

    /** Hover lift and click handling. */
    private class HoverHandler extends MouseAdapter {
        @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
        @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (showingFront && clickable && !flipping && contains(e.getPoint())) fire();
        }
    }
}
