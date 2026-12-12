package loveletter.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/** A rounded game-style button with hover and pressed states. */
public class PillButton extends JComponent {
    public enum Style { PRIMARY, SECONDARY, DANGER }

    private Style style;
    private final List<ActionListener> listeners = new ArrayList<>();
    private String text;
    private boolean hover;
    private boolean pressed;
    private int minWidth = 120;

    public PillButton(String text, Style style) {
        this.text = text;
        this.style = style;
        setFont(Theme.ui(Font.BOLD, 15f));
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        addMouseListener(new ClickHandler());
        setOpaque(false);
    }

    public void setText(String text) {
        this.text = text;
        revalidate();
        repaint();
    }

    public void addActionListener(ActionListener listener) { listeners.add(listener); }

    public void setStyle(Style style) {
        this.style = style;
        repaint();
    }

    public void setMinWidth(int minWidth) {
        this.minWidth = minWidth;
        revalidate();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(Math.max(minWidth, fm.stringWidth(text) + 56), 46);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Gfx.create(g0);
        int w = getWidth() - 4;
        int h = getHeight() - 8;
        int y = pressed ? 3 : 1;
        RoundRectangle2D shape = new RoundRectangle2D.Double(2, y, w, h, h, h);
        float fade = isEnabled() ? 1f : 0.4f;
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive(fade));
        Gfx.shadow(g, shape, 4);

        Color top;
        Color bottom;
        Color textColor;
        Color border;
        switch (style) {
            case PRIMARY -> {
                top = hover ? new Color(0xFFEDB8) : new Color(0xFFE08A);
                bottom = hover ? new Color(0xE9B33C) : new Color(0xD9A12F);
                textColor = new Color(0x2B1C02);
                border = new Color(0xFFF3CE);
            }
            case DANGER -> {
                top = hover ? new Color(0xFF7A7F) : new Color(0xF0585E);
                bottom = new Color(0xB82A33);
                textColor = Color.WHITE;
                border = new Color(0xFFB3B6);
            }
            default -> {
                top = hover ? new Color(0x3A4C80) : new Color(0x2A3969);
                bottom = hover ? new Color(0x1F2D5A) : new Color(0x18234A);
                textColor = Theme.GOLD_LIGHT;
                border = Theme.withAlpha(Theme.GOLD, 150);
            }
        }
        g.setPaint(new GradientPaint(0, y, top, 0, y + h, bottom));
        g.fill(shape);
        g.setPaint(new GradientPaint(0, y, Theme.withAlpha(Color.WHITE, 70), 0, y + h * 0.55f, Theme.withAlpha(Color.WHITE, 0)));
        g.fill(shape); // top gloss
        g.setColor(border);
        g.draw(shape);

        g.setFont(getFont());
        g.setColor(textColor);
        Gfx.centerText(g, text, new java.awt.geom.Rectangle2D.Double(2, y, w, h));
        g.dispose();
    }

    private void fire() {
        Sfx.play(Sfx.Sound.CLICK);
        ActionEvent event = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, text);
        for (ActionListener l : new ArrayList<>(listeners)) l.actionPerformed(event);
    }

    private class ClickHandler extends MouseAdapter {
        @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
        @Override public void mouseExited(MouseEvent e) { hover = false; pressed = false; repaint(); }
        @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }

        @Override
        public void mouseReleased(MouseEvent e) {
            boolean click = pressed && isEnabled() && contains(e.getPoint());
            pressed = false;
            repaint();
            if (click) fire();
        }
    }
}
