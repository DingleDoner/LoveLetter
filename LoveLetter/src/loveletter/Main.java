package loveletter;

import javax.swing.SwingUtilities;
import loveletter.gui.MainFrame;
import loveletter.gui.Theme;

/** Entry point. Built and tested with JDK 17 or newer. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame().setVisible(true);
        });
    }
}
