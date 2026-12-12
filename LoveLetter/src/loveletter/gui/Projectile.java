package loveletter.gui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Things you can throw at a friend. Purely for fun: throwing never changes the game. */
public enum Projectile {
    TOMATO("Tomato", "a tomato", "SPLAT!", new Color(0xD62828)),
    SNOWBALL("Snowball", "a snowball", "POOF!", new Color(0xDDF2FF)),
    PIE("Cream pie", "a cream pie", "SPLORCH!", new Color(0xFFF3D6));

    private final String label;
    private final String withArticle;
    private final String splatWord;
    private final Color splatColor;

    Projectile(String label, String withArticle, String splatWord, Color splatColor) {
        this.label = label;
        this.withArticle = withArticle;
        this.splatWord = splatWord;
        this.splatColor = splatColor;
    }

    public String getWithArticle() { return withArticle; }
    public String getSplatWord() { return splatWord; }
    public Color getSplatColor() { return splatColor; }

    @Override
    public String toString() { return label; }

    /** Draws the flying object centered on (0, 0) with the given radius. */
    public void paint(Graphics2D g, double r) {
        switch (this) {
            case TOMATO -> paintTomato(g, r);
            case SNOWBALL -> paintSnowball(g, r);
            case PIE -> paintPie(g, r);
        }
    }

    private static void paintTomato(Graphics2D g, double r) {
        g.setPaint(new RadialGradientPaint((float) (-r * 0.3), (float) (-r * 0.35), (float) (r * 1.5),
                new float[] {0f, 0.6f, 1f}, new Color[] {new Color(0xFF7B7B), new Color(0xD62828), new Color(0x8E1018)}));
        g.fill(new Ellipse2D.Double(-r, -r * 0.88, r * 2, r * 1.8));
        g.setColor(new Color(255, 255, 255, 140));
        g.fill(new Ellipse2D.Double(-r * 0.55, -r * 0.6, r * 0.45, r * 0.25));
        // green leaves
        Path2D leaves = new Path2D.Double();
        int points = 5;
        for (int i = 0; i < points * 2; i++) {
            double rad = i % 2 == 0 ? r * 0.62 : r * 0.2;
            double a = -Math.PI / 2 + i * Math.PI / points;
            double x = Math.cos(a) * rad;
            double y = -r * 0.82 + Math.sin(a) * rad * 0.5;
            if (i == 0) leaves.moveTo(x, y);
            else leaves.lineTo(x, y);
        }
        leaves.closePath();
        g.setColor(new Color(0x2D9A3F));
        g.fill(leaves);
        g.setColor(new Color(0x1B6B2A));
        g.fillRect((int) Math.round(-r * 0.07), (int) Math.round(-r * 1.15), (int) Math.max(2, r * 0.14), (int) Math.max(3, r * 0.35));
    }

    private static void paintSnowball(Graphics2D g, double r) {
        g.setPaint(new RadialGradientPaint((float) (-r * 0.3), (float) (-r * 0.3), (float) (r * 1.4),
                new float[] {0f, 0.7f, 1f}, new Color[] {Color.WHITE, new Color(0xE3F3FF), new Color(0x9CC7E8)}));
        g.fill(new Ellipse2D.Double(-r, -r, r * 2, r * 2));
        g.setColor(new Color(255, 255, 255, 200));
        g.fill(new Ellipse2D.Double(r * 0.3, r * 0.1, r * 0.25, r * 0.25));
        g.fill(new Ellipse2D.Double(-r * 0.6, r * 0.3, r * 0.2, r * 0.2));
    }

    private static void paintPie(Graphics2D g, double r) {
        g.setPaint(new GradientPaint(0, (float) -r, new Color(0xE2B777), 0, (float) r, new Color(0xA8743A)));
        g.fill(new Ellipse2D.Double(-r, -r, r * 2, r * 2));
        g.setPaint(new RadialGradientPaint(0, (float) (-r * 0.1), (float) (r * 0.9),
                new float[] {0f, 1f}, new Color[] {Color.WHITE, new Color(0xFFF3D6)}));
        g.fill(new Ellipse2D.Double(-r * 0.78, -r * 0.78, r * 1.56, r * 1.56));
        g.setColor(new Color(0xC1121F));
        g.fill(new Ellipse2D.Double(-r * 0.2, -r * 0.35, r * 0.4, r * 0.4));
    }
}
