package loveletter.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/** Small Java2D helpers used by all custom-painted components. */
public final class Gfx {
    private static final double[][] STARS = new double[110][4]; // x%, y%, size, phase

    static {
        Random random = new Random(11);
        for (double[] s : STARS) {
            s[0] = random.nextDouble();
            s[1] = random.nextDouble();
            s[2] = 0.8 + random.nextDouble() * 1.8;
            s[3] = random.nextDouble() * Math.PI * 2;
        }
    }

    private Gfx() { }

    public static Graphics2D create(java.awt.Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    /** A value between 0 and 1 that slowly breathes; used for glowing outlines. */
    public static double pulse() {
        return 0.5 + 0.5 * Math.sin(System.nanoTime() / 1_000_000_000.0 * 4.0);
    }

    /** Deep blue night with a soft light in the middle, a dark vignette and twinkling stars. */
    public static void paintBackground(Graphics2D g, int w, int h, boolean twinkle) {
        g.setPaint(new GradientPaint(0, 0, Theme.BG, 0, h, new Color(0x0D1630)));
        g.fillRect(0, 0, w, h);
        float radius = (float) Math.max(w, h) * 0.75f;
        g.setPaint(new RadialGradientPaint(w / 2f, h * 0.42f, radius, new float[] {0f, 1f},
                new Color[] {Theme.withAlpha(Theme.BG_MID, 235), Theme.withAlpha(Theme.BG, 0)}));
        g.fillRect(0, 0, w, h);
        double t = twinkle ? System.nanoTime() / 1_000_000_000.0 : 0;
        for (double[] s : STARS) {
            double a = 0.35 + 0.35 * (twinkle ? Math.sin(t * 1.3 + s[3]) : Math.sin(s[3]));
            g.setColor(new Color(255, 240, 210, (int) (255 * Math.max(0.05, a))));
            double r = s[2];
            g.fill(new Ellipse2D.Double(s[0] * w - r / 2, s[1] * h - r / 2, r, r));
        }
        g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, (float) Math.hypot(w, h) * 0.55f, new float[] {0.55f, 1f},
                new Color[] {new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
        g.fillRect(0, 0, w, h);
    }

    /** A translucent dark panel with a subtle highlight and border. */
    public static void glass(Graphics2D g, Shape shape, Color border) {
        Rectangle2D b = shape.getBounds2D();
        g.setPaint(new GradientPaint(0, (float) b.getY(), new Color(0x22, 0x30, 0x58, 215),
                0, (float) (b.getY() + b.getHeight()), new Color(0x10, 0x18, 0x34, 230)));
        g.fill(shape);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(border);
        g.draw(shape);
    }

    /** Soft drop shadow made of a few widening translucent strokes. */
    public static void shadow(Graphics2D g, RoundRectangle2D r, int spread) {
        for (int i = spread; i >= 1; i--) {
            g.setColor(new Color(0, 0, 0, 10 + (spread - i) * 3));
            g.setStroke(new BasicStroke(i * 2f));
            g.draw(new RoundRectangle2D.Double(r.getX(), r.getY() + spread / 2.0, r.getWidth(), r.getHeight(),
                    r.getArcWidth(), r.getArcHeight()));
        }
    }

    public static Path2D heartPath(double cx, double cy, double size) {
        double s = size / 2;
        Path2D p = new Path2D.Double();
        p.moveTo(cx, cy + 0.9 * s);
        p.curveTo(cx - 1.25 * s, cy + 0.05 * s, cx - 1.0 * s, cy - 0.85 * s, cx - 0.4 * s, cy - 0.85 * s);
        p.curveTo(cx - 0.1 * s, cy - 0.85 * s, cx, cy - 0.62 * s, cx, cy - 0.45 * s);
        p.curveTo(cx, cy - 0.62 * s, cx + 0.1 * s, cy - 0.85 * s, cx + 0.4 * s, cy - 0.85 * s);
        p.curveTo(cx + 1.0 * s, cy - 0.85 * s, cx + 1.25 * s, cy + 0.05 * s, cx, cy + 0.9 * s);
        p.closePath();
        return p;
    }

    public static void heart(Graphics2D g, double cx, double cy, double size, boolean filled) {
        Path2D heart = heartPath(cx, cy, size);
        if (filled) {
            g.setPaint(new GradientPaint((float) cx, (float) (cy - size / 2), new Color(0xFF7C8F),
                    (float) cx, (float) (cy + size / 2), new Color(0xD42A4B)));
            g.fill(heart);
            g.setColor(new Color(0x8F1230));
        } else {
            g.setColor(new Color(255, 255, 255, 22));
            g.fill(heart);
            g.setColor(new Color(255, 255, 255, 90));
        }
        g.setStroke(new BasicStroke(1.2f));
        g.draw(heart);
    }

    /** Round avatar with the player's initial. */
    public static void avatar(Graphics2D g, double cx, double cy, double r, String name, Color color, boolean bot) {
        g.setPaint(new RadialGradientPaint((float) (cx - r * 0.3), (float) (cy - r * 0.4), (float) (r * 1.6),
                new float[] {0f, 1f}, new Color[] {Theme.mix(color, Color.WHITE, 0.35), Theme.mix(color, Color.BLACK, 0.45)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(Theme.withAlpha(Color.WHITE, 170));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        String initial = name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
        g.setFont(Theme.display(Font.BOLD, (float) (r * 1.15)));
        g.setColor(Color.WHITE);
        centerText(g, initial, new Rectangle2D.Double(cx - r, cy - r, r * 2, r * 2));
        if (bot) {
            double br = r * 0.42;
            double bx = cx + r * 0.72;
            double by = cy + r * 0.72;
            g.setColor(new Color(0x101830));
            g.fill(new Ellipse2D.Double(bx - br, by - br, br * 2, br * 2));
            g.setColor(Theme.CYAN);
            g.setStroke(new BasicStroke(1.4f));
            g.draw(new Ellipse2D.Double(bx - br, by - br, br * 2, br * 2));
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine((int) (bx - br * 0.45), (int) (by + br * 0.1), (int) (bx + br * 0.45), (int) (by + br * 0.1));
            g.fill(new Ellipse2D.Double(bx - br * 0.5, by - br * 0.4, br * 0.28, br * 0.28));
            g.fill(new Ellipse2D.Double(bx + br * 0.22, by - br * 0.4, br * 0.28, br * 0.28));
        }
    }

    public static void centerText(Graphics2D g, String text, Rectangle2D area) {
        FontMetrics fm = g.getFontMetrics();
        float x = (float) (area.getX() + (area.getWidth() - fm.stringWidth(text)) / 2);
        float y = (float) (area.getY() + (area.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        g.drawString(text, x, y);
    }

    /** Shortens text with an ellipsis so that it fits the width. */
    public static String fit(Graphics2D g, String text, int maxWidth) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) return text;
        String t = text;
        while (t.length() > 1 && fm.stringWidth(t + "\u2026") > maxWidth) t = t.substring(0, t.length() - 1);
        return t + "\u2026";
    }

    public static void sparkle(Graphics2D g, double x, double y, double r, Color color) {
        Path2D s = new Path2D.Double();
        s.moveTo(x, y - r);
        s.quadTo(x, y, x + r, y);
        s.quadTo(x, y, x, y + r);
        s.quadTo(x, y, x - r, y);
        s.quadTo(x, y, x, y - r);
        g.setColor(color);
        g.fill(s);
    }

    public static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }
}
