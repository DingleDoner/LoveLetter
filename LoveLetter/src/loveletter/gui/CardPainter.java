package loveletter.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import loveletter.model.CharacterCard;

/** Draws card faces with illustrated emblems, card backs and small value chips using Java2D. */
public final class CardPainter {
    public static final int WIDTH = 170;
    public static final int HEIGHT = 250;

    private static final Shape BODY = new RoundRectangle2D.Double(4, 4, WIDTH - 8, HEIGHT - 8, 18, 18);
    private static final Color GOLD_TOP = new Color(0xFFEBB0);
    private static final Color GOLD_BOTTOM = new Color(0xC8891A);
    private static final Color OUTLINE = new Color(0x5A3B06);

    private CardPainter() { }

    /** Paints a whole card scaled to fit the given size. */
    public static void paintCard(Graphics2D g0, int width, int height, CharacterCard card, boolean faceUp,
                                 boolean glow, boolean dimmed) {
        Graphics2D g = Gfx.create(g0);
        double scale = Math.min(width / (double) WIDTH, height / (double) HEIGHT);
        g.translate((width - WIDTH * scale) / 2, (height - HEIGHT * scale) / 2);
        g.scale(scale, scale);
        Gfx.shadow(g, new RoundRectangle2D.Double(6, 6, WIDTH - 12, HEIGHT - 12, 18, 18), 5);
        if (glow) paintGlow(g);
        if (faceUp) paintFront(g, card);
        else paintBack(g);
        if (dimmed) {
            g.setColor(new Color(6, 8, 22, 150));
            g.fill(BODY);
        }
        g.dispose();
    }

    /** Small colored tile with the card value, used for discard piles and the card tracker. */
    public static void paintChip(Graphics2D g0, int x, int y, int w, int h, int value, boolean dim) {
        Graphics2D g = Gfx.create(g0);
        Color base = Theme.cardColor(value);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive(dim ? 0.3f : 1f));
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, h, 7, 7);
        g.setPaint(new GradientPaint(x, y, Theme.mix(base, Color.WHITE, 0.25), x, y + h, Theme.mix(base, Color.BLACK, 0.55)));
        g.fill(shape);
        g.setPaint(new GradientPaint(x, y, Theme.GOLD_LIGHT, x, y + h, Theme.GOLD_DARK));
        g.setStroke(new BasicStroke(1.3f));
        g.draw(shape);
        g.setFont(Theme.display(Font.BOLD, h * 0.5f));
        g.setColor(new Color(0xFFF4D2));
        Gfx.centerText(g, String.valueOf(value), new Rectangle2D.Double(x, y, w, h));
        g.dispose();
    }

    // ---------- card front ----------

    private static void paintFront(Graphics2D g, CharacterCard card) {
        int value = card.getValue();
        Color base = Theme.cardColor(value);

        g.setPaint(new GradientPaint(0, 0, Theme.mix(base, Color.WHITE, 0.12), 0, HEIGHT, Theme.mix(base, new Color(0x070A18), 0.78)));
        g.fill(BODY);
        Shape oldClip = g.getClip();
        g.clip(BODY);
        g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 55), WIDTH, HEIGHT * 0.5f, new Color(255, 255, 255, 0)));
        g.fill(BODY);
        g.setClip(oldClip);

        paintFrame(g);
        paintArtWindow(g, value, base);
        paintValueBadge(g, value);
        paintBanner(g, card.getName());
        paintDescription(g, card.getDescription());
    }

    private static void paintFrame(Graphics2D g) {
        g.setStroke(new BasicStroke(3f));
        g.setPaint(new GradientPaint(0, 0, GOLD_TOP, WIDTH, HEIGHT, Theme.GOLD_DARK));
        g.draw(BODY);
        g.setStroke(new BasicStroke(0.9f));
        g.setColor(Theme.withAlpha(Theme.GOLD_LIGHT, 110));
        g.draw(new RoundRectangle2D.Double(9, 9, WIDTH - 18, HEIGHT - 18, 12, 12));
    }

    private static void paintValueBadge(Graphics2D g, int value) {
        double cx = 30;
        double cy = 29;
        g.setPaint(new RadialGradientPaint((float) cx, (float) (cy - 4), 18, new float[] {0f, 1f},
                new Color[] {new Color(0x2B3566), new Color(0x0D1230)}));
        g.fill(new Ellipse2D.Double(cx - 16, cy - 16, 32, 32));
        g.setStroke(new BasicStroke(2f));
        g.setPaint(new GradientPaint(0, (float) (cy - 16), GOLD_TOP, 0, (float) (cy + 16), GOLD_BOTTOM));
        g.draw(new Ellipse2D.Double(cx - 16, cy - 16, 32, 32));
        g.setFont(Theme.display(Font.BOLD, 21f));
        g.setColor(Theme.GOLD_LIGHT);
        Gfx.centerText(g, String.valueOf(value), new Rectangle2D.Double(cx - 16, cy - 16, 32, 32));
        Gfx.heart(g, WIDTH - 30, 29, 18, true);
    }

    /** The picture frame: a glowing scene with sun rays and the character's emblem in the middle. */
    private static void paintArtWindow(Graphics2D g, int value, Color base) {
        RoundRectangle2D window = new RoundRectangle2D.Double(16, 50, WIDTH - 32, 110, 14, 14);
        double cx = WIDTH / 2.0;
        double cy = 105;

        g.setPaint(new GradientPaint(0, 50, Theme.mix(base, Color.WHITE, 0.35), 0, 160, Theme.mix(base, Color.BLACK, 0.6)));
        g.fill(window);
        Shape oldClip = g.getClip();
        g.clip(window);
        // sun rays
        g.setColor(new Color(255, 255, 255, 34));
        for (int i = 0; i < 16; i++) {
            double a1 = i * Math.PI / 8;
            double a2 = a1 + Math.PI / 16;
            Path2D ray = new Path2D.Double();
            ray.moveTo(cx, cy);
            ray.lineTo(cx + Math.cos(a1) * 120, cy + Math.sin(a1) * 120);
            ray.lineTo(cx + Math.cos(a2) * 120, cy + Math.sin(a2) * 120);
            ray.closePath();
            g.fill(ray);
        }
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, 70, new float[] {0f, 1f},
                new Color[] {new Color(255, 245, 210, 190), new Color(255, 245, 210, 0)}));
        g.fill(window);

        // emblem with a soft dark shadow underneath
        Graphics2D e = (Graphics2D) g.create();
        e.translate(cx, cy);
        e.scale(0.92, 0.92);
        paintEmblem(e, value, base);
        e.dispose();
        g.setClip(oldClip);

        g.setStroke(new BasicStroke(2.2f));
        g.setPaint(new GradientPaint(0, 50, GOLD_TOP, 0, 160, GOLD_BOTTOM));
        g.draw(window);
    }

    private static void paintBanner(Graphics2D g, String name) {
        RoundRectangle2D ribbon = new RoundRectangle2D.Double(20, 168, WIDTH - 40, 26, 13, 13);
        g.setPaint(new GradientPaint(0, 168, new Color(0x1A2250), 0, 194, new Color(0x090D24)));
        g.fill(ribbon);
        g.setStroke(new BasicStroke(1.3f));
        g.setColor(Theme.withAlpha(Theme.GOLD, 220));
        g.draw(ribbon);
        Font font = Theme.display(Font.BOLD, 14f).deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
        g.setFont(font);
        g.setColor(Theme.GOLD_LIGHT);
        Gfx.centerText(g, name.toUpperCase(), new Rectangle2D.Double(20, 168, WIDTH - 40, 26));
    }

    private static void paintDescription(Graphics2D g, String text) {
        g.setFont(Theme.ui(Font.PLAIN, 10.5f));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(0xF1EEFA));
        float y = 208;
        for (String line : wrap(text, fm, WIDTH - 44)) {
            g.drawString(line, (WIDTH - fm.stringWidth(line)) / 2f, y);
            y += 12.5f;
        }
    }

    private static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    // ---------- emblems (drawn around the origin, about 90 x 90) ----------

    private static void paintEmblem(Graphics2D g, int value, Color base) {
        // soft shadow disc so the gold stands out from the scene
        g.setPaint(new RadialGradientPaint(0, 4, 56, new float[] {0f, 1f},
                new Color[] {new Color(0, 0, 0, 90), new Color(0, 0, 0, 0)}));
        g.fill(new Ellipse2D.Double(-56, -52, 112, 112));
        switch (value) {
            case 1 -> guard(g, base);
            case 2 -> priest(g, base);
            case 3 -> baron(g);
            case 4 -> handmaid(g);
            case 5 -> crown(g, base, false);
            case 6 -> crown(g, base, true);
            case 7 -> countess(g, base);
            default -> princess(g);
        }
    }

    private static void gold(Graphics2D g, Shape shape) {
        Rectangle2D b = shape.getBounds2D();
        g.setPaint(new GradientPaint(0, (float) b.getY(), GOLD_TOP, 0, (float) (b.getY() + b.getHeight()), GOLD_BOTTOM));
        g.fill(shape);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private static void gem(Graphics2D g, double x, double y, double r, Color color) {
        g.setPaint(new RadialGradientPaint((float) (x - r * 0.3), (float) (y - r * 0.3), (float) (r * 1.5), new float[] {0f, 1f},
                new Color[] {Theme.mix(color, Color.WHITE, 0.7), Theme.mix(color, Color.BLACK, 0.3)}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1f));
        g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    private static void guard(Graphics2D g, Color base) {
        Path2D shield = new Path2D.Double();
        shield.moveTo(-29, -36);
        shield.lineTo(29, -36);
        shield.lineTo(29, 0);
        shield.curveTo(29, 20, 14, 32, 0, 42);
        shield.curveTo(-14, 32, -29, 20, -29, 0);
        shield.closePath();
        gold(g, shield);
        Shape inner = AffineTransform.getScaleInstance(0.8, 0.8).createTransformedShape(shield);
        g.setPaint(new GradientPaint(0, -29, Theme.mix(base, Color.WHITE, 0.25), 0, 34, Theme.mix(base, Color.BLACK, 0.6)));
        g.fill(inner);
        g.setColor(Theme.withAlpha(Theme.GOLD_LIGHT, 200));
        g.setStroke(new BasicStroke(1f));
        g.draw(inner);

        Path2D blade = new Path2D.Double();
        blade.moveTo(0, -34);
        blade.lineTo(6, -25);
        blade.lineTo(6, 10);
        blade.lineTo(-6, 10);
        blade.lineTo(-6, -25);
        blade.closePath();
        gold(g, blade);
        gold(g, new RoundRectangle2D.Double(-17, 9, 34, 7, 4, 4));
        gold(g, new RoundRectangle2D.Double(-3.5, 15, 7, 15, 3, 3));
        gold(g, new Ellipse2D.Double(-5, 29, 10, 10));
    }

    private static void priest(Graphics2D g, Color base) {
        Path2D eye = new Path2D.Double();
        eye.moveTo(-44, 4);
        eye.quadTo(0, -40, 44, 4);
        eye.quadTo(0, 44, -44, 4);
        eye.closePath();
        g.setPaint(new GradientPaint(0, -20, new Color(0xFFFCEC), 0, 26, new Color(0xE6D49E)));
        g.fill(eye);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(eye);
        g.setPaint(new RadialGradientPaint(0, 4, 19, new float[] {0f, 1f},
                new Color[] {Theme.mix(base, Color.WHITE, 0.6), Theme.mix(base, Color.BLACK, 0.55)}));
        g.fill(new Ellipse2D.Double(-19, -15, 38, 38));
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new Ellipse2D.Double(-19, -15, 38, 38));
        g.setColor(new Color(0x0E0A22));
        g.fill(new Ellipse2D.Double(-8, -4, 16, 16));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(-7, -8, 8, 8));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 7; i++) {
            double a = -Math.PI * (0.16 + 0.68 * i / 6.0);
            g.setColor(i % 2 == 0 ? GOLD_TOP : Theme.GOLD);
            g.drawLine((int) (Math.cos(a) * 44), (int) (4 + Math.sin(a) * 40), (int) (Math.cos(a) * 54), (int) (4 + Math.sin(a) * 50));
        }
    }

    private static void baron(Graphics2D g) {
        gold(g, new RoundRectangle2D.Double(-3.5, -34, 7, 72, 5, 5));
        Path2D base = new Path2D.Double();
        base.moveTo(-24, 40);
        base.lineTo(24, 40);
        base.lineTo(16, 30);
        base.lineTo(-16, 30);
        base.closePath();
        gold(g, base);
        gold(g, new Ellipse2D.Double(-7, -44, 14, 14));
        g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(OUTLINE);
        g.drawLine(-40, -24, 40, -24);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setPaint(new GradientPaint(0, -28, GOLD_TOP, 0, -20, GOLD_BOTTOM));
        g.drawLine(-40, -24, 40, -24);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 40;
            g.setStroke(new BasicStroke(1.6f));
            g.setColor(Theme.GOLD_LIGHT);
            g.drawLine((int) x, -24, (int) x - 17, 8);
            g.drawLine((int) x, -24, (int) x + 17, 8);
            Path2D pan = new Path2D.Double();
            pan.moveTo(x - 22, 8);
            pan.quadTo(x, 32, x + 22, 8);
            pan.closePath();
            gold(g, pan);
        }
    }

    private static void handmaid(Graphics2D g) {
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x1F5E3A));
        Path2D stem = new Path2D.Double();
        stem.moveTo(0, 10);
        stem.curveTo(-6, 22, 6, 32, 0, 46);
        g.draw(stem);
        g.setStroke(new BasicStroke(1.2f));
        for (int side = -1; side <= 1; side += 2) {
            AffineTransform old = g.getTransform();
            g.translate(side * 13, 28 + (side > 0 ? 6 : 0));
            g.rotate(side * 0.7);
            g.setPaint(new GradientPaint(0, -6, new Color(0x5BC27F), 0, 6, new Color(0x1F7A47)));
            g.fill(new Ellipse2D.Double(-12, -5, 24, 10));
            g.setColor(new Color(0x14482B));
            g.draw(new Ellipse2D.Double(-12, -5, 24, 10));
            g.setTransform(old);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3;
            gold(g, new Ellipse2D.Double(Math.cos(a) * 17 - 14, -10 + Math.sin(a) * 17 - 14, 28, 28));
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.9;
            gold(g, new Ellipse2D.Double(Math.cos(a) * 8 - 10, -10 + Math.sin(a) * 8 - 10, 20, 20));
        }
        gold(g, new Ellipse2D.Double(-6, -16, 12, 12));
    }

    private static void crown(Graphics2D g, Color base, boolean king) {
        double s = king ? 1.0 : 0.88;
        Graphics2D c = (Graphics2D) g.create();
        c.scale(s, s);
        c.translate(0, king ? 4 : 8);
        Path2D body = new Path2D.Double();
        if (king) {
            body.moveTo(-40, 22);
            body.lineTo(-46, -18);
            body.lineTo(-25, 2);
            body.lineTo(-13, -28);
            body.lineTo(0, 0);
            body.lineTo(13, -28);
            body.lineTo(25, 2);
            body.lineTo(46, -18);
            body.lineTo(40, 22);
        } else {
            body.moveTo(-32, 22);
            body.lineTo(-37, -16);
            body.lineTo(-15, 4);
            body.lineTo(0, -26);
            body.lineTo(15, 4);
            body.lineTo(37, -16);
            body.lineTo(32, 22);
        }
        body.closePath();
        gold(c, body);
        double half = king ? 42 : 34;
        gold(c, new RoundRectangle2D.Double(-half, 16, half * 2, 16, 6, 6));
        if (king) {
            gem(c, -46, -21, 5.5, new Color(0xFFF1B8));
            gem(c, -13, -31, 5.5, new Color(0xFFF1B8));
            gem(c, 13, -31, 5.5, new Color(0xFFF1B8));
            gem(c, 46, -21, 5.5, new Color(0xFFF1B8));
            gem(c, 0, -8, 6.5, new Color(0xD9304C));
            gem(c, -24, 24, 4.5, new Color(0xD9304C));
            gem(c, 0, 24, 6, new Color(0x3C7BFF));
            gem(c, 24, 24, 4.5, new Color(0xD9304C));
        } else {
            gem(c, -37, -19, 4.5, new Color(0xFFF1B8));
            gem(c, 0, -29, 5, new Color(0xFFF1B8));
            gem(c, 37, -19, 4.5, new Color(0xFFF1B8));
            gem(c, 0, 24, 5.5, Theme.mix(base, Color.WHITE, 0.3));
        }
        c.dispose();
    }

    private static void countess(Graphics2D g, Color base) {
        double px = 0;
        double py = 34;
        double radius = 68;
        Arc2D fan = new Arc2D.Double(px - radius, py - radius, radius * 2, radius * 2, 26, 128, Arc2D.PIE);
        g.setPaint(new GradientPaint(0, -34, Theme.mix(base, Color.WHITE, 0.82), 0, 34, Theme.mix(base, Color.WHITE, 0.45)));
        g.fill(fan);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(fan);
        g.setStroke(new BasicStroke(1.3f));
        g.setColor(Theme.withAlpha(Theme.GOLD_DARK, 220));
        for (int i = 0; i <= 8; i++) {
            double a = Math.toRadians(26 + 128 * i / 8.0);
            g.drawLine((int) px, (int) py, (int) (px + Math.cos(a) * radius), (int) (py - Math.sin(a) * radius));
        }
        g.draw(new Arc2D.Double(px - 46, py - 46, 92, 92, 26, 128, Arc2D.OPEN));
        for (int i = 0; i <= 8; i++) {
            double a = Math.toRadians(26 + 128 * i / 8.0);
            gem(g, px + Math.cos(a) * (radius - 3), py - Math.sin(a) * (radius - 3), 3.6, new Color(0xFFE6A3));
        }
        gold(g, new Ellipse2D.Double(-7, 27, 14, 14));
        g.setColor(Theme.GOLD_LIGHT);
        g.setStroke(new BasicStroke(1.6f));
        g.drawLine(0, 41, 0, 52);
        gem(g, 0, 54, 3.6, Theme.mix(base, Color.WHITE, 0.4));
    }

    private static void princess(Graphics2D g) {
        Ellipse2D band = new Ellipse2D.Double(-25, 0, 50, 46);
        g.setStroke(new BasicStroke(10f));
        g.setColor(OUTLINE);
        g.draw(band);
        g.setStroke(new BasicStroke(7f));
        g.setPaint(new GradientPaint(0, 0, GOLD_TOP, 0, 46, GOLD_BOTTOM));
        g.draw(band);

        Path2D gem = new Path2D.Double();
        gem.moveTo(-14, -38);
        gem.lineTo(14, -38);
        gem.lineTo(26, -20);
        gem.lineTo(0, 8);
        gem.lineTo(-26, -20);
        gem.closePath();
        g.setPaint(new GradientPaint(0, -38, Color.WHITE, 0, 8, new Color(0x7ECFFF)));
        g.fill(gem);
        g.setColor(new Color(0x2F6A94));
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(gem);
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(255, 255, 255, 200));
        g.drawLine(-26, -20, 26, -20);
        g.drawLine(-9, -20, 0, 8);
        g.drawLine(9, -20, 0, 8);
        g.drawLine(-14, -38, -9, -20);
        g.drawLine(14, -38, 9, -20);
        g.drawLine(-14, -38, 0, -20);
        g.drawLine(14, -38, 0, -20);
        // sparkles
        sparkle(g, 30, -36, 9);
        sparkle(g, -32, -26, 6);
        sparkle(g, 34, -6, 5);
    }

    private static void sparkle(Graphics2D g, double x, double y, double r) {
        Path2D s = new Path2D.Double();
        s.moveTo(x, y - r);
        s.quadTo(x, y, x + r, y);
        s.quadTo(x, y, x, y + r);
        s.quadTo(x, y, x - r, y);
        s.quadTo(x, y, x, y - r);
        g.setColor(new Color(255, 255, 255, 235));
        g.fill(s);
    }

    // ---------- card back ----------

    private static void paintBack(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x233A78), 0, HEIGHT, new Color(0x0B1230)));
        g.fill(BODY);
        Shape oldClip = g.getClip();
        g.clip(new RoundRectangle2D.Double(13, 13, WIDTH - 26, HEIGHT - 26, 10, 10));
        g.setStroke(new BasicStroke(0.8f));
        g.setColor(Theme.withAlpha(Theme.GOLD, 45));
        for (int i = -HEIGHT; i < WIDTH + HEIGHT; i += 16) {
            g.drawLine(i, 0, i + HEIGHT, HEIGHT);
            g.drawLine(i, 0, i - HEIGHT, HEIGHT);
        }
        g.setClip(oldClip);
        paintFrame(g);

        double cx = WIDTH / 2.0;
        double cy = HEIGHT / 2.0;
        g.setPaint(new RadialGradientPaint((float) cx, (float) cy, 56, new float[] {0f, 1f},
                new Color[] {new Color(0x34508F), new Color(0x0E1636)}));
        g.fill(new Ellipse2D.Double(cx - 50, cy - 50, 100, 100));
        g.setPaint(new GradientPaint(0, (float) (cy - 50), GOLD_TOP, 0, (float) (cy + 50), GOLD_BOTTOM));
        g.setStroke(new BasicStroke(2.2f));
        g.draw(new Ellipse2D.Double(cx - 50, cy - 50, 100, 100));
        g.setStroke(new BasicStroke(0.9f));
        g.draw(new Ellipse2D.Double(cx - 43, cy - 43, 86, 86));
        Path2D heart = Gfx.heartPath(cx, cy + 2, 54);
        g.setPaint(new GradientPaint(0, (float) (cy - 26), GOLD_TOP, 0, (float) (cy + 28), GOLD_BOTTOM));
        g.fill(heart);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.4f));
        g.draw(heart);
        sparkle(g, cx + 16, cy - 20, 6);
        for (int[] p : new int[][] {{0, -74}, {0, 74}, {-48, -92}, {48, 92}}) {
            sparkle(g, cx + p[0], cy + p[1], 5);
        }
    }

    private static void paintGlow(Graphics2D g) {
        for (int i = 5; i >= 1; i--) {
            g.setStroke(new BasicStroke(i * 4f));
            g.setColor(new Color(0xF2, 0xC1, 0x4E, 22 + (6 - i) * 9));
            g.draw(BODY);
        }
    }
}
