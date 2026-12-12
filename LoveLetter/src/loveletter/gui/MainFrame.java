package loveletter.gui;

import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;

/** The window: just the game panel. Closing asks about unsaved changes. */
public class MainFrame extends JFrame {
    public MainFrame() {
        super("Love Letter");
        GamePanel panel = new GamePanel();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { panel.exitApplication(); }
        });
        setContentPane(panel);
        setSize(1180, 820);
        setMinimumSize(new Dimension(1000, 720));
        setLocationRelativeTo(null);
    }
}
