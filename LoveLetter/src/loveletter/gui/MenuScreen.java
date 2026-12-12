package loveletter.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Shape;
import java.awt.Dimension;
import java.awt.RadialGradientPaint;
import java.awt.BasicStroke;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

/** The title screen with the game logo and the main buttons. */
public class MenuScreen extends JPanel {
    private final PillButton continueButton;
    private final PillButton newButton;
    private final Timer sky = new Timer(60, e -> {
        if (isShowing()) repaint();
    });

    public MenuScreen(Runnable onContinue, Runnable onNew, Runnable onLoad, Runnable onCards, Runnable onQuit) {
        super(new GridBagLayout());
        setOpaque(true);
        continueButton = button("Continue", PillButton.Style.PRIMARY, onContinue);
        newButton = button("New game", PillButton.Style.PRIMARY, onNew);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(7, 0, 7, 0);
        add(new LogoView(), c);
        add(continueButton, c);
        add(newButton, c);
        add(button("Load from file", PillButton.Style.SECONDARY, onLoad), c);
        add(button("Cards guide", PillButton.Style.SECONDARY, onCards), c);
        add(button("Quit", PillButton.Style.SECONDARY, onQuit), c);
        JLabel footer = new JLabel("2\u20134 players on one device \u00B7 play against bots \u00B7 save and continue anytime");
        footer.setFont(Theme.ui(Font.PLAIN, 12f));
        footer.setForeground(Theme.MUTED);
        c.insets = new Insets(26, 0, 0, 0);
        add(footer, c);
        sky.start();
    }

    private static PillButton button(String text, PillButton.Style style, Runnable action) {
        PillButton b = new PillButton(text, style);
        b.setMinWidth(300);
        b.addActionListener(e -> action.run());
        return b;
    }

    public void setContinueVisible(boolean visible) {
        continueButton.setVisible(visible);
        newButton.setStyle(visible ? PillButton.Style.SECONDARY : PillButton.Style.PRIMARY);
        revalidate();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Gfx.create(g0);
        Gfx.paintBackground(g, getWidth(), getHeight(), true);
        g.dispose();
    }

    /** The envelope with a wax heart seal and the game title. */
    private static class LogoView extends JComponent {
        LogoView() {
            setPreferredSize(new Dimension(640, 250));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = Gfx.create(g0);
            double cx = getWidth() / 2.0;
            paintEnvelope(g, cx, 74);
            paintTitle(g, cx);
            g.dispose();
        }

        private void paintEnvelope(Graphics2D g0, double cx, double cy) {
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(cx, cy);
            g.rotate(-0.07);
            RoundRectangle2D body = new RoundRectangle2D.Double(-68, -42, 136, 88, 10, 10);
            Gfx.shadow(g, body, 8);
            g.setPaint(new GradientPaint(0, -42, new Color(0xFFF6DC), 0, 46, new Color(0xE3C98F)));
            g.fill(body);
            g.setStroke(new BasicStroke(1.5f));
            g.setColor(new Color(0x8A6A2A));
            g.draw(body);
            g.setColor(Theme.withAlpha(new Color(0x8A6A2A), 140));
            g.drawLine(-68, 46, -14, 4);
            g.drawLine(68, 46, 14, 4);
            Path2D flap = new Path2D.Double();
            flap.moveTo(-68, -42);
            flap.lineTo(0, 12);
            flap.lineTo(68, -42);
            flap.closePath();
            g.setPaint(new GradientPaint(0, -42, new Color(0xFFEFC4), 0, 12, new Color(0xE9D197)));
            g.fill(flap);
            g.setColor(new Color(0x8A6A2A));
            g.draw(flap);
            g.setPaint(new RadialGradientPaint(-4, 6, 24, new float[] {0f, 1f},
                    new Color[] {new Color(0xFF5A6E), new Color(0x9E1030)}));
            g.fill(new java.awt.geom.Ellipse2D.Double(-21, -11, 42, 42));
            g.setColor(new Color(0x6E0A20));
            g.draw(new java.awt.geom.Ellipse2D.Double(-21, -11, 42, 42));
            g.setColor(new Color(255, 190, 200, 235));
            g.fill(Gfx.heartPath(0, 11, 22));
            g.dispose();
            Gfx.sparkle(g0, cx - 100, cy - 26, 9, new Color(255, 240, 200, 230));
            Gfx.sparkle(g0, cx + 108, cy - 38, 6, new Color(255, 240, 200, 200));
            Gfx.sparkle(g0, cx + 92, cy + 36, 8, new Color(255, 240, 200, 210));
        }

        private void paintTitle(Graphics2D g, double cx) {
            Font font = Theme.display(Font.BOLD, 68f).deriveFont(Map.of(TextAttribute.TRACKING, 0.07f));
            TextLayout layout = new TextLayout("LOVE LETTER", font, g.getFontRenderContext());
            double x = cx - layout.getAdvance() / 2.0;
            double y = 190;
            Shape outline = layout.getOutline(AffineTransform.getTranslateInstance(x, y));
            g.setColor(new Color(0, 0, 0, 120));
            g.fill(AffineTransform.getTranslateInstance(0, 5).createTransformedShape(outline));
            for (int i = 4; i >= 1; i--) {
                g.setColor(Theme.withAlpha(Theme.GOLD, 14 + (5 - i) * 4));
                g.setStroke(new BasicStroke(i * 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(outline);
            }
            g.setPaint(new GradientPaint(0, (float) (y - 60), new Color(0xFFF1C2), 0, (float) y, new Color(0xD79A2B)));
            g.fill(outline);
            g.setStroke(new BasicStroke(1.3f));
            g.setColor(new Color(0x6B4A0B));
            g.draw(outline);

            Font sub = Theme.ui(Font.PLAIN, 14f).deriveFont(Map.of(TextAttribute.TRACKING, 0.3f));
            g.setFont(sub);
            g.setColor(Theme.MUTED);
            String text = "A GAME OF RISK AND DEDUCTION";
            g.drawString(text, (float) (cx - g.getFontMetrics().stringWidth(text) / 2.0), 226);
        }
    }
}
