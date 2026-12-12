package loveletter.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import loveletter.logic.Game;
import loveletter.model.PlayerKind;

/** The "New game" screen: number of players, names, who is a bot and the token goal. */
public class SetupForm {
    private static final String[] BOT_NAMES = {"", "Merlin", "Morgana", "Oberon"};

    private JPanel content;
    private final Stepper playerCount;
    private final Stepper tokens;
    private final List<Row> rows = new ArrayList<>();
    private final JLabel errorLabel = new JLabel(" ", SwingConstants.CENTER);

    /**
     * @param onStart receives the settings and returns an error message, or null if the game was started
     */
    public SetupForm(NewGameSettings previous, Function<NewGameSettings, String> onStart, Runnable onCancel) {
        int startCount = previous == null ? 2 : previous.names().size();
        playerCount = new Stepper(Game.MIN_PLAYERS, Game.MAX_PLAYERS, startCount);
        tokens = new Stepper(1, Game.MAX_TOKENS_TO_WIN,
                previous == null ? Game.defaultTokensToWin(startCount) : previous.tokensToWin());

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.gridy = 0;
        c.gridx = 0;
        c.anchor = GridBagConstraints.EAST;
        grid.add(label("Players"), c);
        c.gridx = 1;
        c.anchor = GridBagConstraints.WEST;
        grid.add(playerCount, c);
        c.gridy = 1;
        c.gridx = 0;
        c.anchor = GridBagConstraints.EAST;
        grid.add(label("Hearts to win"), c);
        c.gridx = 1;
        c.anchor = GridBagConstraints.WEST;
        grid.add(tokens, c);

        for (int i = 0; i < Game.MAX_PLAYERS; i++) {
            boolean has = previous != null && i < previous.names().size();
            PlayerKind kind = has ? previous.kinds().get(i) : (i == 1 ? PlayerKind.BOT_SMART : PlayerKind.HUMAN);
            String name = has ? previous.names().get(i) : (kind.isBot() ? BOT_NAMES[i] : "Player " + (i + 1));
            Row row = new Row(i, name, kind);
            rows.add(row);
        }
        JPanel rowsPanel = Dialogs.column(8, rows.toArray(new JComponent[0]));
        playerCount.setOnChange(() -> {
            tokens.setValue(Game.defaultTokensToWin(playerCount.getValue()), false);
            updateRows();
        });
        updateRows();

        errorLabel.setFont(Theme.ui(Font.BOLD, 13f));
        errorLabel.setForeground(Theme.DANGER);

        PillButton start = new PillButton("Start game", PillButton.Style.PRIMARY);
        PillButton cancel = new PillButton("Cancel", PillButton.Style.SECONDARY);
        start.addActionListener(e -> {
            String error = onStart.apply(readSettings());
            errorLabel.setText(error == null ? " " : error);
        });
        cancel.addActionListener(e -> onCancel.run());

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(grid, BorderLayout.NORTH);
        body.add(rowsPanel, BorderLayout.CENTER);
        body.add(errorLabel, BorderLayout.SOUTH);
        content = Dialogs.panel("New game", body, start, cancel);
    }

    public JPanel getContent() { return content; }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.ui(Font.BOLD, 15f));
        label.setForeground(Theme.MUTED);
        return label;
    }

    private void updateRows() {
        for (int i = 0; i < rows.size(); i++) rows.get(i).setVisible(i < playerCount.getValue());
        if (content != null) { // not yet built while the form is being constructed
            content.revalidate();
            content.repaint();
        }
    }

    private NewGameSettings readSettings() {
        List<String> names = new ArrayList<>();
        List<PlayerKind> kinds = new ArrayList<>();
        for (int i = 0; i < playerCount.getValue(); i++) {
            names.add(rows.get(i).field.getText());
            kinds.add(rows.get(i).kind);
        }
        return new NewGameSettings(names, kinds, tokens.getValue());
    }

    /** One player: avatar preview, name field and a button that cycles human / easy bot / smart bot. */
    private static class Row extends JPanel {
        private final StyledField field;
        private final PillButton kindButton;
        private PlayerKind kind;

        Row(int index, String name, PlayerKind initialKind) {
            super(new BorderLayout(14, 0));
            setOpaque(false);
            kind = initialKind;
            field = new StyledField(name);
            kindButton = new PillButton(kind.toString(), PillButton.Style.SECONDARY);
            kindButton.setMinWidth(150);
            JComponent avatar = new JComponent() {
                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = Gfx.create(g0);
                    Gfx.avatar(g, getWidth() / 2.0, getHeight() / 2.0, 22, field.getText().trim(),
                            Theme.playerColor(index), kind.isBot());
                    g.dispose();
                }
            };
            avatar.setPreferredSize(new Dimension(56, 56));
            field.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { avatar.repaint(); }
                @Override public void removeUpdate(DocumentEvent e) { avatar.repaint(); }
                @Override public void changedUpdate(DocumentEvent e) { avatar.repaint(); }
            });
            kindButton.addActionListener(e -> {
                PlayerKind[] all = PlayerKind.values();
                kind = all[(kind.ordinal() + 1) % all.length];
                kindButton.setText(kind.toString());
                avatar.repaint();
            });
            add(avatar, BorderLayout.WEST);
            add(field, BorderLayout.CENTER);
            add(kindButton, BorderLayout.EAST);
        }
    }

    /** A dark rounded text field that matches the rest of the game. */
    private static class StyledField extends JTextField {
        StyledField(String text) {
            super(text, 14);
            setOpaque(false);
            setForeground(Theme.TEXT);
            setCaretColor(Theme.GOLD);
            setSelectionColor(Theme.withAlpha(Theme.GOLD, 110));
            setFont(Theme.ui(Font.PLAIN, 17f));
            setBorder(new EmptyBorder(11, 18, 11, 18));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = Gfx.create(g0);
            java.awt.geom.RoundRectangle2D shape = new java.awt.geom.RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, getHeight(), getHeight());
            g.setColor(new java.awt.Color(6, 10, 30, 220));
            g.fill(shape);
            g.setColor(hasFocus() ? Theme.GOLD : Theme.withAlpha(Theme.GOLD, 90));
            g.setStroke(new java.awt.BasicStroke(1.4f));
            g.draw(shape);
            g.dispose();
            super.paintComponent(g0);
        }
    }
}
