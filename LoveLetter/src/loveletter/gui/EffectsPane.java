package loveletter.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.Timer;
import loveletter.model.CharacterCard;

/**
 * Transparent layer above the whole game for animations: flying cards, thrown objects, confetti and
 * small notifications. It ignores the mouse, so everything below stays clickable.
 */
public class EffectsPane extends JComponent {
    /** One running animation. */
    private interface Effect {
        void paint(Graphics2D g, long now, int width, int height);

        boolean isDone(long now);

        default void onFinish() { }
    }

    private final List<Effect> effects = new ArrayList<>();
    private final Timer timer = new Timer(16, e -> step());
    private final Random random = new Random();

    public EffectsPane() {
        setOpaque(false);
    }

    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    private void add(Effect effect) {
        effects.add(effect);
        timer.start();
    }

    private void step() {
        long now = System.nanoTime();
        List<Effect> done = new ArrayList<>();
        for (Effect e : effects) {
            if (e.isDone(now)) done.add(e);
        }
        effects.removeAll(done);
        for (Effect e : done) e.onFinish(); // may add new effects
        if (effects.isEmpty()) timer.stop();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Gfx.create(g0);
        long now = System.nanoTime();
        for (Effect e : new ArrayList<>(effects)) e.paint(g, now, getWidth(), getHeight());
        g.dispose();
    }

    private static double elapsedMs(long start, long now) {
        return (now - start) / 1_000_000.0;
    }

    // ---------- public API ----------

    /** Flies a card face up from one place to another; {@code onArrive} runs when it lands. */
    public void flyCard(CharacterCard card, Point from, Dimension fromSize, Point to, Dimension toSize,
                        int durationMs, Runnable onArrive) {
        add(new CardFlight(card, from, fromSize, to, toSize, durationMs, onArrive));
    }

    /** Throws an object; it leaves a splat when it lands. */
    public void throwProjectile(Projectile type, Point from, Point to) {
        throwProjectile(type, from, to, null);
    }

    /** Like {@link #throwProjectile(Projectile, Point, Point)}, and runs {@code onLand} when the object hits. */
    public void throwProjectile(Projectile type, Point from, Point to, Runnable onLand) {
        Point2D control = from.equals(to)
                ? new Point2D.Double(from.x, from.y - 160)
                : new Point2D.Double((from.x + to.x) / 2.0 + 150, (from.y + to.y) / 2.0 - 60);
        add(new ProjectileFlight(type, from, control, to, onLand));
    }

    /** A speech bubble pointing at the given spot. {@code below} puts the bubble under the spot. */
    public void bubble(Point anchor, boolean below, String text, Color color) {
        add(new Bubble(anchor, below, text, color));
    }

    public void confetti() {
        add(new Confetti(getWidth(), random));
    }

    public void toast(String text) {
        add(new Toast(text));
    }

    // ---------- effects ----------

    private final class CardFlight implements Effect {
        private final CharacterCard card;
        private final Point2D from;
        private final Point2D to;
        private final Dimension fromSize;
        private final Dimension toSize;
        private final int duration;
        private final Runnable onArrive;
        private final long start = System.nanoTime();

        CardFlight(CharacterCard card, Point from, Dimension fromSize, Point to, Dimension toSize, int duration, Runnable onArrive) {
            this.card = card;
            this.from = from;
            this.to = to;
            this.fromSize = fromSize;
            this.toSize = toSize;
            this.duration = duration;
            this.onArrive = onArrive;
        }

        @Override
        public void paint(Graphics2D g0, long now, int width, int height) {
            double t = Gfx.ease(elapsedMs(start, now) / duration);
            double x = from.getX() + (to.getX() - from.getX()) * t;
            double y = from.getY() + (to.getY() - from.getY()) * t - Math.sin(Math.PI * t) * 50;
            double w = fromSize.width + (toSize.width - fromSize.width) * t;
            double h = fromSize.height + (toSize.height - fromSize.height) * t;
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(x, y);
            g.rotate(Math.sin(t * Math.PI) * 0.12);
            g.translate(-w / 2, -h / 2);
            CardPainter.paintCard(g, (int) w, (int) h, card, true, t < 0.9, false);
            g.dispose();
        }

        @Override public boolean isDone(long now) { return elapsedMs(start, now) >= duration; }
        @Override public void onFinish() { onArrive.run(); }
    }

    private final class ProjectileFlight implements Effect {
        private static final int DURATION = 850;
        private final Projectile type;
        private final Point2D from;
        private final Point2D control;
        private final Point2D to;
        private final Runnable onLand;
        private final long start = System.nanoTime();

        ProjectileFlight(Projectile type, Point2D from, Point2D control, Point2D to, Runnable onLand) {
            this.onLand = onLand;
            this.type = type;
            this.from = from;
            this.control = control;
            this.to = to;
        }

        @Override
        public void paint(Graphics2D g0, long now, int width, int height) {
            double t = Math.min(1, elapsedMs(start, now) / DURATION);
            double u = 1 - t;
            double x = u * u * from.getX() + 2 * u * t * control.getX() + t * t * to.getX();
            double y = u * u * from.getY() + 2 * u * t * control.getY() + t * t * to.getY();
            double radius = 14 + 12 * Math.sin(Math.PI * t);
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(new Color(0, 0, 0, 50));
            g.fill(new Ellipse2D.Double(x - radius * 0.8, y + radius * 1.1 + 14 * Math.sin(Math.PI * t), radius * 1.6, radius * 0.5));
            AffineTransform at = AffineTransform.getTranslateInstance(x, y);
            at.rotate(t * Math.PI * 6);
            g.transform(at);
            type.paint(g, radius);
            g.dispose();
        }

        @Override public boolean isDone(long now) { return elapsedMs(start, now) >= DURATION; }
        @Override
        public void onFinish() {
            add(new Splat(type, to, random));
            if (onLand != null) onLand.run();
        }
    }

    private static final class Splat implements Effect {
        private static final int DURATION = 2300;
        private final Projectile type;
        private final Point2D at;
        private final long start = System.nanoTime();
        private final double[][] blobs = new double[16][3];

        Splat(Projectile type, Point2D at, Random random) {
            this.type = type;
            this.at = at;
            for (double[] blob : blobs) {
                double angle = random.nextDouble() * Math.PI * 2;
                double dist = random.nextDouble() * 46;
                blob[0] = Math.cos(angle) * dist;
                blob[1] = Math.sin(angle) * dist * 0.6;
                blob[2] = 5 + random.nextDouble() * 12;
            }
        }

        @Override
        public void paint(Graphics2D g0, long now, int width, int height) {
            double age = elapsedMs(start, now) / DURATION;
            double grow = Math.min(1, elapsedMs(start, now) / 160);
            float alpha = (float) (age < 0.6 ? 1 : Math.max(0, 1 - (age - 0.6) / 0.4));
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(alpha * 0.9f));
            g.setColor(type.getSplatColor());
            for (double[] blob : blobs) {
                double r = blob[2] * grow;
                g.fill(new Ellipse2D.Double(at.getX() + blob[0] * grow - r, at.getY() + blob[1] * grow - r, r * 2, r * 1.6));
            }
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(alpha));
            g.setFont(Theme.display(Font.BOLD | Font.ITALIC, 28f));
            FontMetrics fm = g.getFontMetrics();
            String word = type.getSplatWord();
            float x = (float) (at.getX() - fm.stringWidth(word) / 2.0);
            float y = (float) (at.getY() - 34 - 24 * age);
            g.setColor(new Color(0, 0, 0, 170));
            g.drawString(word, x + 2, y + 2);
            g.setColor(Color.WHITE);
            g.drawString(word, x, y);
            g.dispose();
        }

        @Override public boolean isDone(long now) { return elapsedMs(start, now) >= DURATION; }
    }

    private static final class Confetti implements Effect {
        private static final int DURATION = 4200;
        private static final Color[] COLORS = {
            new Color(0xFFD166), new Color(0xFF6B9A), new Color(0x4DB6FF), new Color(0x6EE7A8), new Color(0xFFFFFF)
        };
        private final double[][] pieces = new double[160][7]; // x, y0, vx, vy, size, spin, color
        private final long start = System.nanoTime();

        Confetti(int width, Random random) {
            for (double[] p : pieces) {
                p[0] = random.nextDouble() * Math.max(1, width);
                p[1] = -random.nextDouble() * 300;
                p[2] = (random.nextDouble() - 0.5) * 120;
                p[3] = 160 + random.nextDouble() * 260;
                p[4] = 5 + random.nextDouble() * 7;
                p[5] = (random.nextDouble() - 0.5) * 14;
                p[6] = random.nextInt(COLORS.length);
            }
        }

        @Override
        public void paint(Graphics2D g0, long now, int width, int height) {
            double t = elapsedMs(start, now) / 1000.0;
            float alpha = (float) Math.max(0, Math.min(1, (DURATION / 1000.0 - t) / 0.8));
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive(alpha));
            for (double[] p : pieces) {
                double x = p[0] + p[2] * t + Math.sin(t * 3 + p[0]) * 18;
                double y = p[1] + p[3] * t;
                Graphics2D c = (Graphics2D) g.create();
                c.translate(x, y);
                c.rotate(p[5] * t);
                c.scale(1, Math.cos(t * 6 + p[0]));
                c.setColor(COLORS[(int) p[6]]);
                c.fill(new java.awt.geom.Rectangle2D.Double(-p[4] / 2, -p[4] / 4, p[4], p[4] / 2));
                c.dispose();
            }
            g.dispose();
        }

        @Override public boolean isDone(long now) { return elapsedMs(start, now) >= DURATION; }
    }

    private static final class Bubble implements Effect {
        private static final int DURATION = 2800;
        private final Point2D anchor;
        private final boolean below;
        private final String text;
        private final Color color;
        private final long start = System.nanoTime();

        Bubble(Point anchor, boolean below, String text, Color color) {
            this.anchor = anchor;
            this.below = below;
            this.text = text;
            this.color = color;
        }

        @Override
        public void paint(Graphics2D g0, long now, int width, int height) {
            double ms = elapsedMs(start, now);
            double fade = Math.max(0, Math.min(1, Math.min(ms / 180, (DURATION - ms) / 400)));
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) fade));
            g.setFont(Theme.ui(Font.BOLD, 14f));
            int tw = g.getFontMetrics().stringWidth(text);
            double w = tw + 30;
            double h = 34;
            double x = Math.max(8, Math.min(width - w - 8, anchor.getX() - w / 2));
            double rise = (1 - fade) * 8;
            double y = below ? anchor.getY() + 12 + rise : anchor.getY() - 12 - h - rise;
            RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, 18, 18);
            double tx = Math.max(x + 16, Math.min(x + w - 16, anchor.getX()));
            java.awt.geom.Path2D tail = new java.awt.geom.Path2D.Double();
            if (below) {
                tail.moveTo(tx - 8, y + 1);
                tail.lineTo(tx, y - 10);
                tail.lineTo(tx + 8, y + 1);
            } else {
                tail.moveTo(tx - 8, y + h - 1);
                tail.lineTo(tx, y + h + 10);
                tail.lineTo(tx + 8, y + h - 1);
            }
            tail.closePath();
            Gfx.shadow(g, shape, 4);
            g.setColor(new Color(0xFBF7EC));
            g.fill(shape);
            g.fill(tail);
            g.setColor(color);
            g.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g.draw(shape);
            g.setColor(new Color(0xFBF7EC));
            g.fill(new java.awt.geom.Rectangle2D.Double(tx - 7, below ? y - 1 : y + h - 3, 14, 4));
            g.setColor(color);
            if (below) {
                g.drawLine((int) tx - 8, (int) y, (int) tx, (int) y - 10);
                g.drawLine((int) tx, (int) y - 10, (int) tx + 8, (int) y);
            } else {
                g.drawLine((int) tx - 8, (int) (y + h), (int) tx, (int) (y + h + 10));
                g.drawLine((int) tx, (int) (y + h + 10), (int) tx + 8, (int) (y + h));
            }
            g.setColor(new Color(0x1B1F3A));
            g.drawString(text, (float) (x + 15), (float) (y + h / 2 + 5));
            g.dispose();
        }

        @Override public boolean isDone(long now) { return elapsedMs(start, now) >= DURATION; }
    }

    private static final class Toast implements Effect {
        private static final int DURATION = 2400;
        private final String text;
        private final long start = System.nanoTime();

        Toast(String text) {
            this.text = text;
        }

        @Override
        public void paint(Graphics2D g0, long now, int width, int height) {
            double ms = elapsedMs(start, now);
            double fade = Math.min(1, Math.min(ms / 200, (DURATION - ms) / 400));
            Graphics2D g = (Graphics2D) g0.create();
            g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.max(0, fade)));
            g.setFont(Theme.ui(Font.BOLD, 15f));
            int tw = g.getFontMetrics().stringWidth(text);
            RoundRectangle2D pill = new RoundRectangle2D.Double((width - tw - 56) / 2.0, 74 - (1 - fade) * 14, tw + 56, 40, 40, 40);
            Gfx.shadow(g, pill, 5);
            Gfx.glass(g, pill, Theme.SUCCESS);
            g.setColor(Theme.SUCCESS);
            g.fill(new Ellipse2D.Double(pill.getX() + 16, pill.getCenterY() - 4, 8, 8));
            g.setColor(Theme.TEXT);
            g.drawString(text, (float) (pill.getX() + 34), (float) (pill.getCenterY() + 5));
            g.dispose();
        }

        @Override public boolean isDone(long now) { return elapsedMs(start, now) >= DURATION; }
    }
}
