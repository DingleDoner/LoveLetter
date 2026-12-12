package loveletter.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/** A round glass button with a vector icon. Can be toggled on (shows a glowing ring). */
public class IconButton extends JComponent {
    /** Draws an icon centered at the origin inside a square of the given size. */
    public interface Icon {
        void paint(Graphics2D g, double size);
    }

    public static final Icon MENU = (g, s) -> {
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -1; i <= 1; i++) g.drawLine((int) (-s * 0.28), (int) (i * s * 0.22), (int) (s * 0.28), (int) (i * s * 0.22));
    };
    public static final Icon STATS = (g, s) -> {
        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) (-s * 0.25), (int) (s * 0.25), (int) (-s * 0.25), (int) (s * 0.02));
        g.drawLine(0, (int) (s * 0.25), 0, (int) (-s * 0.22));
        g.drawLine((int) (s * 0.25), (int) (s * 0.25), (int) (s * 0.25), (int) (-s * 0.06));
    };
    public static final Icon LOG = (g, s) -> {
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -1; i <= 1; i++) {
            g.fill(new Ellipse2D.Double(-s * 0.3, i * s * 0.22 - 1.6, 3.2, 3.2));
            g.drawLine((int) (-s * 0.14), (int) (i * s * 0.22), (int) (s * 0.3), (int) (i * s * 0.22));
        }
    };
    public static final Icon CARDS = (g, s) -> {
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.rotate(-0.25);
        g.drawRoundRect((int) (-s * 0.28), (int) (-s * 0.28), (int) (s * 0.38), (int) (s * 0.52), 4, 4);
        g.rotate(0.5);
        g.drawRoundRect((int) (-s * 0.1), (int) (-s * 0.26), (int) (s * 0.38), (int) (s * 0.52), 4, 4);
    };

    public static final Icon SOUND_ON = (g, s) -> {
        double u = s / 40;
        Path2D speaker = new Path2D.Double();
        speaker.moveTo(-10 * u, -4.5 * u);
        speaker.lineTo(-5 * u, -4.5 * u);
        speaker.lineTo(1 * u, -10 * u);
        speaker.lineTo(1 * u, 10 * u);
        speaker.lineTo(-5 * u, 4.5 * u);
        speaker.lineTo(-10 * u, 4.5 * u);
        speaker.closePath();
        g.fill(speaker);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(-3 * u, -7 * u, 14 * u, 14 * u, -50, 100, Arc2D.OPEN));
        g.draw(new Arc2D.Double(-4 * u, -12 * u, 24 * u, 24 * u, -50, 100, Arc2D.OPEN));
    };
    public static final Icon SOUND_OFF = (g, s) -> {
        double u = s / 40;
        Path2D speaker = new Path2D.Double();
        speaker.moveTo(-10 * u, -4.5 * u);
        speaker.lineTo(-5 * u, -4.5 * u);
        speaker.lineTo(1 * u, -10 * u);
        speaker.lineTo(1 * u, 10 * u);
        speaker.lineTo(-5 * u, 4.5 * u);
        speaker.lineTo(-10 * u, 4.5 * u);
        speaker.closePath();
        g.fill(speaker);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) (5 * u), (int) (-5 * u), (int) (13 * u), (int) (5 * u));
        g.drawLine((int) (13 * u), (int) (-5 * u), (int) (5 * u), (int) (5 * u));
    };
    public static final Icon CHAT = (g, s) -> {
        double u = s / 40;
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D bubble = new Path2D.Double();
        bubble.append(new RoundRectangle2D.Double(-12 * u, -10 * u, 24 * u, 16 * u, 8 * u, 8 * u), false);
        g.draw(bubble);
        Path2D tail = new Path2D.Double();
        tail.moveTo(-5 * u, 6 * u);
        tail.lineTo(-8 * u, 12 * u);
        tail.lineTo(1 * u, 6 * u);
        g.draw(tail);
        for (int i = -1; i <= 1; i++) g.fill(new Ellipse2D.Double(i * 6 * u - 1.6, -3 * u - 1.6, 3.2, 3.2));
    };
    public static final Icon HINT = (g, s) -> {
        double u = s / 40;
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Double(-8 * u, -13 * u, 16 * u, 16 * u));
        g.drawLine((int) (-4 * u), (int) (6 * u), (int) (4 * u), (int) (6 * u));
        g.drawLine((int) (-3 * u), (int) (10 * u), (int) (3 * u), (int) (10 * u));
        g.drawLine(0, (int) (-18 * u), 0, (int) (-16 * u));
        g.drawLine((int) (-13 * u), (int) (-13 * u), (int) (-11 * u), (int) (-11 * u));
        g.drawLine((int) (13 * u), (int) (-13 * u), (int) (11 * u), (int) (-11 * u));
    };

    /** Icon showing one of the throwable objects. */
    public static Icon of(Projectile projectile) {
        return (g, s) -> projectile.paint(g, s * 0.3);
    }

    private Icon icon;
    private final List<ActionListener> listeners = new ArrayList<>();
    private boolean hover;
    private boolean pressed;
    private boolean selected;
    private final int diameter;

    public IconButton(Icon icon, int diameter, String tooltip) {
        this.icon = icon;
        this.diameter = diameter;
        setToolTipText(tooltip);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setOpaque(false);
        addMouseListener(new ClickHandler());
    }

    public void addActionListener(ActionListener listener) { listeners.add(listener); }

    public void setIcon(Icon icon) {
        this.icon = icon;
        repaint();
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() { return new Dimension(diameter + 8, diameter + 8); }

    @Override
    public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Gfx.create(g0);
        double d = diameter - (pressed ? 2 : 0);
        double x = (getWidth() - d) / 2;
        double y = (getHeight() - d) / 2;
        Ellipse2D circle = new Ellipse2D.Double(x, y, d, d);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive(isEnabled() ? 1f : 0.4f));
        if (selected) {
            for (int i = 4; i >= 1; i--) {
                g.setColor(Theme.withAlpha(Theme.GOLD, 30 + (5 - i) * 10));
                g.setStroke(new BasicStroke(i * 3f));
                g.draw(circle);
            }
        }
        g.setPaint(new java.awt.GradientPaint(0, (float) y, hover ? new Color(0x3A4C80) : new Color(0x2A3969),
                0, (float) (y + d), new Color(0x161F44)));
        g.fill(circle);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(selected ? Theme.GOLD_LIGHT : Theme.withAlpha(Theme.GOLD, 150));
        g.draw(circle);
        g.translate(getWidth() / 2.0, getHeight() / 2.0);
        g.setColor(Theme.GOLD_LIGHT);
        icon.paint(g, d);
        g.dispose();
    }

    private void fire() {
        Sfx.play(Sfx.Sound.CLICK);
        ActionEvent event = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "icon");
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
