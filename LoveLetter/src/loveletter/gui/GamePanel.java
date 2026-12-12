package loveletter.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.OverlayLayout;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import loveletter.bot.BotFactory;
import loveletter.bot.DeductionBot;
import loveletter.bot.Move;
import loveletter.io.GameFileStorage;
import loveletter.logic.Game;
import loveletter.logic.GameException;
import loveletter.logic.MatchStats;
import loveletter.model.CardFactory;
import loveletter.model.CharacterCard;
import loveletter.model.Outcome;
import loveletter.model.Player;
import loveletter.model.PlayerKind;

/**
 * Controller of the whole UI: title screen, table, in-game dialogs and animations.
 * All rules live in {@link Game}; this class collects input and shows results.
 * Hot seat: with several humans the hand stays face down until "Reveal my cards" is pressed.
 */
public class GamePanel extends JPanel {
    public static final Path DEFAULT_SAVE = Path.of(System.getProperty("user.home"), ".loveletter", "savegame.lls");

    private static final String MENU = "menu";
    private static final String GAME = "game";
    private static final int BOT_DELAY_MS = 1100;

    private enum Mode { NONE, PICK_TARGET, THROW }

    private enum ActionKind { NONE, REVEAL, CANCEL, NEXT_ROUND, NEW_GAME }

    // ----- game state -----
    private Game game;               // null while the title screen is shown
    private Path currentFile;
    private boolean dirty;
    private MatchStats stats = new MatchStats();
    private NewGameSettings lastSettings;
    private String lastAction = "";
    private int viewerIndex;         // whose hand is shown at the bottom
    private boolean singleHuman;     // one human: hand is always visible, no passing the device
    private boolean revealed;        // multi-human: current player has revealed the hand
    private boolean busy;            // a card is flying or a result is being shown
    private boolean suppressRoundOverlay;
    private Mode mode = Mode.NONE;
    private CharacterCard pendingCard;
    private Projectile armed;
    private ActionKind actionKind = ActionKind.NONE;
    private final Random random = new Random();

    // ----- timers -----
    private final Timer botTimer = new Timer(BOT_DELAY_MS, e -> botMove());
    private final Timer revealTimer = new Timer(350, e -> revealHand());
    private final Timer roundOverTimer = new Timer(900, e -> showRoundOverlay());
    private final Timer pulseTimer = new Timer(33, e -> animateSeats());
    private final Timer hintTimer = new Timer(5000, e -> clearHint());

    // ----- layers and screens -----
    private final EffectsPane effects = new EffectsPane();
    private final OverlayPane overlay = new OverlayPane();
    private final CardLayout2 screens = new CardLayout2();
    private final MenuScreen menu;

    // ----- table widgets -----
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel opponentsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
    private final JPanel viewerHolder = new JPanel(new GridBagLayout());
    private final JPanel handPanel = new JPanel(new GridLayout(1, 0, 14, 0));
    private final JLabel promptLabel = new JLabel(" ", SwingConstants.CENTER);
    private final PillButton actionButton = new PillButton("", PillButton.Style.PRIMARY);
    private final StageView stage = new StageView();
    private final TrackerView tracker = new TrackerView();
    private final Map<Projectile, IconButton> throwButtons = new EnumMap<>(Projectile.class);
    private final List<SeatView> seats = new ArrayList<>();
    private final List<CardView> handViews = new ArrayList<>();
    private final Map<Player, List<SeatView.Stain>> stains = new HashMap<>();
    private ShakePanel gameScreen;
    private IconButton soundButton;

    public GamePanel() {
        setLayout(new OverlayLayout(this));
        menu = new MenuScreen(this::continueGame, this::newGame, this::loadGame, this::showCardGuide, this::exitApplication);
        screens.add(menu, MENU);
        screens.add(createGameScreen(), GAME);
        add(effects);
        add(overlay);
        add(screens.holder());

        botTimer.setRepeats(false);
        revealTimer.setRepeats(false);
        roundOverTimer.setRepeats(false);
        hintTimer.setRepeats(false);
        pulseTimer.start();

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "escape");
        getActionMap().put("escape", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { onEscape(); }
        });
        refresh();
    }

    /** Small helper around CardLayout so screens can be switched by name. */
    private static final class CardLayout2 {
        private final java.awt.CardLayout layout = new java.awt.CardLayout();
        private final JPanel holder = new JPanel(layout);

        void add(JComponent screen, String name) { holder.add(screen, name); }
        void show(String name) { layout.show(holder, name); }
        JPanel holder() { return holder; }
    }

    // ---------- building the table screen ----------

    private JPanel createGameScreen() {
        ShakePanel screen = new ShakePanel(new BorderLayout(0, 4));
        gameScreen = screen;
        screen.add(createTopBar(), BorderLayout.NORTH);

        JPanel middle = new JPanel(new BorderLayout(0, 6));
        middle.setOpaque(false);
        opponentsRow.setOpaque(false);
        opponentsRow.setBorder(new EmptyBorder(4, 0, 0, 0));
        opponentsRow.setPreferredSize(new Dimension(300, 126));
        stage.setPreferredSize(new Dimension(300, 190));
        middle.add(opponentsRow, BorderLayout.NORTH);
        middle.add(stage, BorderLayout.CENTER);
        middle.setBorder(new EmptyBorder(0, 14, 0, 14));
        screen.add(middle, BorderLayout.CENTER);
        screen.add(createBottom(), BorderLayout.SOUTH);
        return screen;
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(10, 18, 2, 14));
        JLabel title = new JLabel("LOVE LETTER");
        title.setFont(Theme.display(Font.BOLD, 22f).deriveFont(Map.of(java.awt.font.TextAttribute.TRACKING, 0.1f)));
        title.setForeground(Theme.GOLD);
        statusLabel.setFont(Theme.ui(Font.PLAIN, 14f));
        statusLabel.setForeground(Theme.TEXT);

        IconButton hint = new IconButton(IconButton.HINT, 38, "Ask the smart bot for a hint");
        IconButton chat = new IconButton(IconButton.CHAT, 38, "Say something");
        soundButton = new IconButton(Sfx.isMuted() ? IconButton.SOUND_OFF : IconButton.SOUND_ON, 38, "Sound on/off");
        hint.addActionListener(e -> showHint());
        chat.addActionListener(e -> openEmotePicker());
        soundButton.addActionListener(e -> {
            Sfx.setMuted(!Sfx.isMuted());
            soundButton.setIcon(Sfx.isMuted() ? IconButton.SOUND_OFF : IconButton.SOUND_ON);
        });
        IconButton cards = new IconButton(IconButton.CARDS, 38, "Cards guide");
        IconButton log = new IconButton(IconButton.LOG, 38, "Event log");
        IconButton statsButton = new IconButton(IconButton.STATS, 38, "Statistics");
        IconButton menuButton = new IconButton(IconButton.MENU, 38, "Menu");
        cards.addActionListener(e -> showCardGuide());
        log.addActionListener(e -> showLog());
        statsButton.addActionListener(e -> showStats());
        menuButton.addActionListener(e -> openPauseMenu());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        buttons.setOpaque(false);
        buttons.add(hint);
        buttons.add(chat);
        buttons.add(soundButton);
        buttons.add(cards);
        buttons.add(log);
        buttons.add(statsButton);
        buttons.add(menuButton);

        bar.add(title, BorderLayout.WEST);
        bar.add(statusLabel, BorderLayout.CENTER);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    private JPanel createBottom() {
        promptLabel.setFont(Theme.display(Font.BOLD, 21f));
        actionButton.addActionListener(new ActionButtonListener());
        actionButton.setVisible(false);
        JPanel promptRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        promptRow.setOpaque(false);
        promptRow.add(promptLabel);
        promptRow.add(actionButton);

        handPanel.setOpaque(false);
        JPanel handHolder = new JPanel(new GridBagLayout());
        handHolder.setOpaque(false);
        handHolder.add(handPanel, new GridBagConstraints());

        viewerHolder.setOpaque(false);
        viewerHolder.setPreferredSize(new Dimension(320, 120));

        JPanel side = new JPanel(new GridBagLayout());
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(320, 120));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(2, 0, 2, 0);
        side.add(tracker, c);
        JLabel mischief = new JLabel("THROW SOMETHING AT A FRIEND");
        mischief.setFont(Theme.ui(Font.BOLD, 10.5f));
        mischief.setForeground(Theme.MUTED);
        side.add(mischief, c);
        JPanel throwRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        throwRow.setOpaque(false);
        for (Projectile p : Projectile.values()) {
            IconButton b = new IconButton(IconButton.of(p), 44, "Throw " + p.toString().toLowerCase() + " (then click a player)");
            b.addActionListener(e -> toggleThrow(p));
            throwButtons.put(p, b);
            throwRow.add(b);
        }
        side.add(throwRow, c);

        JPanel handRow = new JPanel(new BorderLayout());
        handRow.setOpaque(false);
        JPanel west = new JPanel(new GridBagLayout());
        west.setOpaque(false);
        west.setPreferredSize(new Dimension(320, 120));
        west.add(viewerHolder, new GridBagConstraints());
        handRow.add(west, BorderLayout.WEST);
        handRow.add(handHolder, BorderLayout.CENTER);
        handRow.add(side, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout(0, 0));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(0, 14, 8, 14));
        bottom.add(promptRow, BorderLayout.NORTH);
        bottom.add(handRow, BorderLayout.CENTER);
        return bottom;
    }

    // ---------- showing the state ----------

    private void refresh() {
        updateTitle();
        if (game == null) {
            menu.setContinueVisible(Files.exists(DEFAULT_SAVE));
            screens.show(MENU);
            return;
        }
        screens.show(GAME);
        updateViewer();
        rebuildSeats();
        rebuildHand();
        statusLabel.setText("Round " + game.getRound() + "   \u00B7   First to " + game.getTokensToWin()
                + " \u2665   \u00B7   Deck " + game.getDeckSize());
        updateStage();
        updateAction();
        if (game.isRoundOver()) scheduleRoundOverlay();
        else scheduleBotTurn();
    }

    private void updateTitle() {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window instanceof Frame frame) {
            String file = currentFile == null ? "" : " - " + currentFile.getFileName();
            frame.setTitle("Love Letter" + (game == null ? "" : file + (dirty ? " *" : "")));
        }
    }

    private Player viewer() { return game.getPlayers().get(viewerIndex); }

    private boolean isViewersTurn() {
        return !game.isRoundOver() && game.getCurrentPlayer() == viewer();
    }

    /** The bottom seat belongs to the human whose turn it is; during bot turns it stays with the last human. */
    private void updateViewer() {
        List<Player> players = game.getPlayers();
        singleHuman = players.stream().filter(p -> !p.getKind().isBot()).count() == 1;
        Player current = game.getCurrentPlayer();
        if (!current.getKind().isBot()) {
            viewerIndex = players.indexOf(current);
        } else if (players.get(viewerIndex).getKind().isBot()) {
            for (int i = 0; i < players.size(); i++) {
                if (!players.get(i).getKind().isBot()) {
                    viewerIndex = i;
                    break;
                }
            }
        }
    }

    private void rebuildSeats() {
        seats.clear();
        opponentsRow.removeAll();
        viewerHolder.removeAll();
        int n = game.getPlayers().size();
        for (int k = 1; k < n; k++) opponentsRow.add(makeSeat((viewerIndex + k) % n));
        SeatView own = makeSeat(viewerIndex);
        own.setShowHand(false);
        viewerHolder.add(own, new GridBagConstraints());
        updateSeatHighlights();
        opponentsRow.revalidate();
        opponentsRow.repaint();
        viewerHolder.revalidate();
        viewerHolder.repaint();
    }

    private SeatView makeSeat(int index) {
        SeatView seat = new SeatView(game.getPlayers().get(index), game, index);
        seat.addActionListener(new SeatClickListener());
        seat.setStains(stains.getOrDefault(seat.getPlayer(), List.of()));
        seats.add(seat);
        return seat;
    }

    private void updateSeatHighlights() {
        List<Player> targets = mode == Mode.PICK_TARGET
                ? game.getValidTargets(game.getCurrentPlayer(), pendingCard) : List.of();
        for (SeatView seat : seats) {
            SeatView.Highlight h = SeatView.Highlight.NONE;
            if (mode == Mode.PICK_TARGET && targets.contains(seat.getPlayer())) h = SeatView.Highlight.TARGET;
            else if (mode == Mode.THROW) h = SeatView.Highlight.THROW;
            seat.setHighlight(h);
        }
    }

    private void rebuildHand() {
        Player viewer = viewer();
        boolean myTurn = isViewersTurn();
        boolean humanViewer = !viewer.getKind().isBot();
        // face down while the device is being passed, or while a single human's new card is "drawn"
        boolean faceDown = !singleHuman && !(myTurn && revealed && humanViewer);
        boolean autoReveal = singleHuman && myTurn;
        revealTimer.stop();
        handPanel.removeAll();
        handViews.clear();
        for (CharacterCard card : viewer.getHand()) {
            CardView view = new CardView(card, !faceDown && !autoReveal);
            view.setClickable(false);
            view.addActionListener(new PlayCardListener(card));
            handViews.add(view);
            handPanel.add(view);
        }
        if (viewer.getHand().isEmpty()) {
            JLabel out = new JLabel("You are out of this round", SwingConstants.CENTER);
            out.setFont(Theme.display(Font.ITALIC, 20f));
            out.setForeground(Theme.MUTED);
            out.setPreferredSize(new Dimension(380, 270));
            handPanel.add(out);
        }
        boolean showFaces = !faceDown && humanViewer;
        tracker.setShown(showFaces || autoReveal);
        tracker.setCounts(game.countUnseenCards(viewer));
        if (autoReveal) revealTimer.restart();
        else if (myTurn && !faceDown) applyPlayable();
        handPanel.revalidate();
        handPanel.repaint();
    }

    /** Dims cards that may not be played (Countess rule) and makes the others clickable. */
    private void applyPlayable() {
        List<CharacterCard> playable = game.getPlayableCards(viewer());
        for (CardView view : handViews) {
            boolean canPlay = playable.contains(view.getCard()) && !busy && mode != Mode.THROW;
            view.setClickable(canPlay);
            view.setDimmed(!playable.contains(view.getCard()));
        }
    }

    private void revealHand() {
        if (game == null || game.isRoundOver() || !isViewersTurn()) return;
        revealed = true;
        Sfx.play(Sfx.Sound.FLIP);
        for (CardView view : handViews) view.flipToFront();
        applyPlayable();
        tracker.setShown(true);
        updateStage();
        updateAction();
    }

    private void updateStage() {
        List<Player> players = game.getPlayers();
        String prompt = null;
        if (mode == Mode.PICK_TARGET) prompt = "Choose a target for " + pendingCard.getName() + "  \u2014  click a glowing player";
        else if (mode == Mode.THROW) prompt = "Click a player to throw " + armed.getWithArticle();
        stage.update(lastAction, prompt, game.getDeckSize(), game.getFaceUpRemoved());

        Player current = game.getCurrentPlayer();
        int index = players.indexOf(current);
        String text;
        if (game.isRoundOver()) text = "Round over";
        else if (current.getKind().isBot()) text = current.getName() + " is thinking\u2026";
        else if (singleHuman) text = isViewersTurn() ? "Your turn \u2014 choose a card" : "Waiting\u2026";
        else if (!revealed) text = "Pass the device to " + current.getName();
        else text = current.getName() + ", choose a card to play";
        promptLabel.setText(text);
        promptLabel.setForeground(game.isRoundOver() ? Theme.GOLD_LIGHT : Theme.playerColor(index));
    }

    private void updateAction() {
        ActionKind kind = ActionKind.NONE;
        if (game != null) {
            if (game.isRoundOver()) {
                if (!overlay.isOpen()) kind = game.isMatchOver() ? ActionKind.NEW_GAME : ActionKind.NEXT_ROUND;
            } else if (mode == Mode.PICK_TARGET) {
                kind = ActionKind.CANCEL;
            } else if (!singleHuman && isViewersTurn() && !revealed && !viewer().getKind().isBot()) {
                kind = ActionKind.REVEAL;
            }
        }
        actionKind = kind;
        actionButton.setVisible(kind != ActionKind.NONE);
        switch (kind) {
            case REVEAL -> { actionButton.setText("Reveal my cards"); actionButton.setStyle(PillButton.Style.PRIMARY); }
            case CANCEL -> { actionButton.setText("Cancel"); actionButton.setStyle(PillButton.Style.SECONDARY); }
            case NEXT_ROUND -> { actionButton.setText("Next round"); actionButton.setStyle(PillButton.Style.PRIMARY); }
            case NEW_GAME -> { actionButton.setText("New game"); actionButton.setStyle(PillButton.Style.PRIMARY); }
            default -> { }
        }
    }

    private void animateSeats() {
        for (SeatView seat : seats) {
            if (seat.needsAnimation()) seat.repaint();
        }
        if (mode != Mode.NONE) stage.repaint();
    }

    // ---------- playing a card ----------

    /** A human clicked a card in the hand. */
    private void onCardChosen(CharacterCard card) {
        if (busy || overlay.isOpen() || game.isRoundOver()) return;
        cancelMode();
        Player actor = game.getCurrentPlayer();
        if (card.getTargetRule().requiresTarget()) {
            if (game.getValidTargets(actor, card).isEmpty()) {
                confirmAction("No target", "Nobody can be targeted right now.\nThe card is discarded without effect.",
                        "Play it anyway", () -> startPlay(actor, card, null, 0));
                return;
            }
            mode = Mode.PICK_TARGET;
            pendingCard = card;
            updateSeatHighlights();
            updateStage();
            updateAction();
        } else if (card.eliminatesWhenDiscarded()) {
            confirmAction("Discard the Princess?", "If you discard the Princess you are out of this round.",
                    "Discard it", () -> startPlay(actor, card, null, 0));
        } else {
            startPlay(actor, card, null, 0);
        }
    }

    /** A highlighted seat was clicked: either as a card target or as the target of a thrown object. */
    private void onSeatClicked(Player clicked) {
        if (busy || overlay.isOpen()) return;
        if (mode == Mode.PICK_TARGET) {
            Player actor = game.getCurrentPlayer();
            CharacterCard card = pendingCard;
            cancelMode();
            if (card.needsGuess()) {
                openGuessPicker(clicked, guess -> startPlay(actor, card, clicked, guess));
            } else {
                startPlay(actor, card, clicked, 0);
            }
        } else if (mode == Mode.THROW) {
            throwProjectile(armed, game.getCurrentPlayer(), clicked, false);
        }
    }

    private void botMove() {
        if (game == null || game.isRoundOver() || busy || overlay.isOpen()) return;
        Player bot = game.getCurrentPlayer();
        if (!bot.getKind().isBot()) return;
        Move move = BotFactory.create(bot.getKind(), random).chooseMove(game, bot);
        if (random.nextInt(100) < 18) say(bot, Taunts.pick(Taunts.THINK, random));
        startPlay(bot, move.card(), move.target(), move.guess());
    }

    /** Flies the card to the player's discard pile, then applies the move. */
    private void startPlay(Player actor, CharacterCard card, Player target, int guess) {
        busy = true;
        Sfx.play(Sfx.Sound.CARD);
        for (CardView v : handViews) v.setClickable(false);
        SeatView seat = seatFor(actor);
        Point from;
        Dimension fromSize;
        CardView view = actor == viewer() ? viewFor(card) : null;
        if (view != null) {
            from = SwingUtilities.convertPoint(view, view.getWidth() / 2, view.getHeight() / 2, effects);
            fromSize = new Dimension(view.getWidth() - 16, view.getHeight() - 20);
            view.setVisible(false);
        } else {
            from = anchor(seat);
            fromSize = new Dimension(60, 88);
        }
        Point to = SwingUtilities.convertPoint(seat, seat.getDiscardAnchor(), effects);
        effects.flyCard(card, from, fromSize, to, new Dimension(34, 50), 560, () -> applyPlay(actor, card, target, guess));
    }

    private void applyPlay(Player actor, CharacterCard card, Player target, int guess) {
        List<Player> aliveBefore = game.getPlayers().stream().filter(p -> !p.isEliminated()).toList();
        Outcome outcome;
        try {
            outcome = game.playCard(card, target, guess);
        } catch (GameException ex) {
            busy = false;
            refresh();
            showMessage("Move rejected", ex.getMessage());
            return;
        }
        dirty = true;
        List<Player> casualties = aliveBefore.stream().filter(Player::isEliminated).toList();
        stats.recordPlay(actor.getName(), (int) casualties.stream().filter(p -> p != actor).count());
        lastAction = outcome.publicMessage();
        revealed = false;

        Runnable finish = () -> {
            busy = false;
            refresh();
            gameScreen.validate(); // seats were just rebuilt: lay them out so bubbles and throws find their positions
            funReactions(actor, card, casualties);
            // bots who were knocked out by someone else get angry
            for (Player victim : casualties) {
                if (victim != actor && victim.getKind().isBot()) throwProjectile(Projectile.TOMATO, victim, actor, true);
            }
        };
        if (outcome.hasPrivateMessage() && !actor.getKind().isBot()) {
            PillButton ok = button("Got it", PillButton.Style.PRIMARY, () -> {
                overlay.close();
                finish.run();
            });
            JPanel body = Dialogs.column(14, Dialogs.text(outcome.publicMessage()),
                    Dialogs.bigText(outcome.privateMessage(), Theme.GOLD_LIGHT));
            overlay.open(Dialogs.panel("Secret information", body, ok), null);
        } else {
            finish.run();
        }
    }

    private SeatView seatFor(Player player) {
        for (SeatView s : seats) {
            if (s.getPlayer() == player) return s;
        }
        throw new IllegalStateException("No seat for " + player);
    }

    private CardView viewFor(CharacterCard card) {
        for (CardView v : handViews) {
            if (v.isVisible() && v.getCard().equals(card)) return v;
        }
        return null;
    }

    private Point anchor(SeatView seat) {
        return SwingUtilities.convertPoint(seat, seat.getWidth() / 2, seat.getHeight() / 2, effects);
    }

    private void cancelMode() {
        mode = Mode.NONE;
        pendingCard = null;
        armed = null;
        for (IconButton b : throwButtons.values()) b.setSelected(false);
        if (game != null) {
            updateSeatHighlights();
            updateStage();
            updateAction();
            if (isViewersTurn() && revealedOrSingle()) applyPlayable();
        }
    }

    private boolean revealedOrSingle() { return singleHuman || revealed; }

    private void onEscape() {
        if (overlay.isOpen()) overlay.escape();
        else if (mode != Mode.NONE) cancelMode();
    }

    // ---------- guessing (Guard) ----------

    private void openGuessPicker(Player target, java.util.function.IntConsumer onPick) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        row.setOpaque(false);
        for (int v = CardFactory.LOWEST_VALUE + 1; v <= CardFactory.HIGHEST_VALUE; v++) {
            int value = v;
            CardView view = new CardView(CardFactory.create(v), true);
            view.setPreferredSize(new Dimension(118, 186));
            view.addActionListener(e -> {
                closeOverlay();
                onPick.accept(value);
            });
            row.add(view);
        }
        PillButton cancel = button("Cancel", PillButton.Style.SECONDARY, this::closeOverlay);
        JPanel body = Dialogs.column(10, Dialogs.text("What is " + target.getName() + " holding? A wrong guess does nothing."), row);
        overlay.open(Dialogs.panel("Guess a card", body, cancel), this::closeOverlay);
    }

    // ---------- throwing things (just for fun) ----------

    private void toggleThrow(Projectile p) {
        if (game == null) return;
        boolean wasArmed = mode == Mode.THROW && armed == p;
        cancelMode();
        if (wasArmed) return;
        mode = Mode.THROW;
        armed = p;
        throwButtons.get(p).setSelected(true);
        updateSeatHighlights();
        updateStage();
        applyPlayable();
    }

    /** Pure fun: logs a line and plays an animation. The game state is not changed. */
    private void throwProjectile(Projectile type, Player thrower, Player target, boolean angry) {
        String victim = target == thrower ? "themselves" : target.getName();
        game.addLogNote(thrower + (angry ? " angrily throws " : " throws ") + type.getWithArticle() + " at " + victim + "!");
        stats.recordThrow(thrower.getName(), target.getName());
        Point to = anchor(seatFor(target));
        Point from = target == thrower ? new Point(to.x - 240, to.y - 90) : anchor(seatFor(thrower));
        Sfx.play(Sfx.Sound.WHOOSH);
        Game thisGame = game;
        effects.throwProjectile(type, from, to, () -> {
            if (game != thisGame) return; // a different game was started while the object was flying
            Sfx.play(Sfx.Sound.SPLAT);
            addStains(target, type);
            gameScreen.shake(240, 5);
            if (target.getKind().isBot() && target != thrower && random.nextInt(100) < 65) {
                say(target, Taunts.pick(Taunts.PROTEST, random));
            }
        });
    }

    /** Leaves splats on the player's seat until the round ends. */
    private void addStains(Player target, Projectile type) {
        List<SeatView.Stain> list = stains.computeIfAbsent(target, k -> new ArrayList<>());
        for (int i = 0; i < 7; i++) {
            Color varied = Theme.mix(type.getSplatColor(), i % 2 == 0 ? Color.WHITE : Color.BLACK, random.nextDouble() * 0.2);
            list.add(new SeatView.Stain(varied, 0.12 + random.nextDouble() * 0.76, 0.12 + random.nextDouble() * 0.76,
                    4 + random.nextDouble() * 10));
        }
        if (list.size() > 45) list.subList(0, list.size() - 45).clear();
        for (SeatView seat : seats) {
            if (seat.getPlayer() == target) seat.setStains(list);
        }
    }

    // ---------- fun: reactions, speech bubbles, hints ----------

    /** Sounds, screen shake, toasts and bot chatter after a card was played. */
    private void funReactions(Player actor, CharacterCard card, List<Player> casualties) {
        boolean kill = casualties.stream().anyMatch(p -> p != actor);
        if (!casualties.isEmpty()) {
            Sfx.play(Sfx.Sound.OUT);
            gameScreen.shake(450, 9);
        }
        if (card.needsGuess() && kill) effects.toast("Bullseye! Correct guess");
        else if (card.eliminatesWhenDiscarded()) effects.toast("Heartbreak\u2026 the Princess is gone");
        else if (card.getValue() == 5 && kill) effects.toast("Royal blunder!");

        if (actor.getKind().isBot() && kill && random.nextInt(100) < 80) say(actor, Taunts.pick(Taunts.GLOAT, random));
        for (Player victim : casualties) {
            if (victim.getKind().isBot() && random.nextInt(100) < 85) say(victim, Taunts.pick(Taunts.GROAN, random));
        }
        if (card.getValue() == 4 && actor.getKind().isBot() && random.nextInt(100) < 50) {
            say(actor, Taunts.pick(Taunts.SAFE, random));
        }
        if (!game.isRoundOver() && !singleHuman && !game.getCurrentPlayer().getKind().isBot()) Sfx.play(Sfx.Sound.PING);
    }

    private SeatView findSeat(Player player) {
        for (SeatView s : seats) {
            if (s.getPlayer() == player) return s;
        }
        return null;
    }

    /** Shows a speech bubble next to the player's seat. */
    private void say(Player player, String text) {
        SeatView seat = findSeat(player);
        if (seat == null || !seat.isShowing() && seat.getWidth() == 0) return;
        boolean below = seat.getParent() == opponentsRow;
        Point p = below
                ? SwingUtilities.convertPoint(seat, seat.getWidth() / 2, seat.getHeight() - 10, effects)
                : SwingUtilities.convertPoint(seat, seat.getWidth() / 2, 8, effects);
        effects.bubble(p, below, text, Theme.playerColor(game.getPlayers().indexOf(player)));
    }

    private void openEmotePicker() {
        if (game == null || overlay.isOpen()) return;
        String[] phrases = {"Nice play!", "Oops!", "Hmm\u2026", "Good game!", "Not my card!", "Mercy!"};
        JPanel grid = new JPanel(new GridLayout(2, 3, 10, 10));
        grid.setOpaque(false);
        for (String phrase : phrases) {
            PillButton b = button(phrase, PillButton.Style.SECONDARY, () -> {
                closeOverlay();
                sayAsViewer(phrase);
            });
            b.setMinWidth(150);
            grid.add(b);
        }
        overlay.open(Dialogs.panel("Say something", grid, button("Close", PillButton.Style.SECONDARY, this::closeOverlay)),
                this::closeOverlay);
    }

    private void sayAsViewer(String phrase) {
        Player me = viewer();
        say(me, phrase);
        List<Player> bots = game.getPlayers().stream().filter(p -> p != me && p.getKind().isBot() && !p.isEliminated()).toList();
        if (bots.isEmpty() || random.nextInt(100) >= 60) return;
        Player answering = bots.get(random.nextInt(bots.size()));
        Game thisGame = game;
        Timer reply = new Timer(1100, e -> {
            if (game == thisGame) say(answering, Taunts.pick(Taunts.REPLY, random));
        });
        reply.setRepeats(false);
        reply.start();
    }

    /** The smart bot suggests a move: the card glows and a bubble explains it. */
    private void showHint() {
        if (game == null || busy || overlay.isOpen()) return;
        if (!isViewersTurn() || viewer().getKind().isBot() || !(singleHuman || revealed)) {
            effects.toast("Hints are available on your turn");
            return;
        }
        Move move = new DeductionBot(random).chooseMove(game, viewer());
        StringBuilder text = new StringBuilder("Try ").append(move.card().getName());
        if (move.target() != null) text.append(" on ").append(move.target() == viewer() ? "yourself" : move.target().getName());
        if (move.guess() > 0) text.append(", guess ").append(CardFactory.create(move.guess()).getName());
        clearHint();
        for (CardView view : handViews) {
            if (view.getCard().equals(move.card())) {
                view.setHinted(true);
                break;
            }
        }
        say(viewer(), text.toString());
        hintTimer.restart();
    }

    private void clearHint() {
        for (CardView view : handViews) view.setHinted(false);
    }

    /** The table screen. Can shake for a moment (when someone is knocked out or hit by a tomato). */
    private static final class ShakePanel extends JPanel {
        private long start;
        private int duration;
        private int amplitude;
        private final Timer timer = new Timer(16, e -> repaint());

        ShakePanel(LayoutManager layout) {
            super(layout);
        }

        void shake(int ms, int amp) {
            start = System.nanoTime();
            duration = ms;
            amplitude = amp;
            timer.restart();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = Gfx.create(g0);
            Gfx.paintBackground(g, getWidth(), getHeight(), false);
            g.dispose();
        }

        @Override
        public void paint(Graphics g0) {
            double t = (System.nanoTime() - start) / 1_000_000.0;
            if (!timer.isRunning() || t >= duration) {
                timer.stop();
                super.paint(g0);
                return;
            }
            double decay = 1 - t / duration;
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(Theme.BG);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.translate(Math.sin(t * 0.09) * amplitude * decay, Math.cos(t * 0.13) * amplitude * decay * 0.6);
            super.paint(g);
            g.dispose();
        }
    }

    // ---------- bots ----------

    private void scheduleBotTurn() {
        if (game == null || game.isRoundOver() || busy || overlay.isOpen() || botTimer.isRunning()
                || !game.getCurrentPlayer().getKind().isBot()) {
            return;
        }
        botTimer.restart();
    }

    // ---------- round and match end ----------

    private void scheduleRoundOverlay() {
        if (suppressRoundOverlay || overlay.isOpen()) return;
        roundOverTimer.restart();
    }

    private void showRoundOverlay() {
        if (game == null || !game.isRoundOver() || overlay.isOpen()) return;
        boolean match = game.isMatchOver();
        List<Player> winners = match ? game.getMatchWinners() : game.getWinners();
        String names = String.join(" & ", winners.stream().map(Player::getName).toList());

        JPanel cards = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        cards.setOpaque(false);
        for (int i = 0; i < game.getPlayers().size(); i++) {
            Player p = game.getPlayers().get(i);
            if (p.isEliminated()) continue;
            CardView view = new CardView(p.getHand().get(0), true);
            view.setClickable(false);
            view.setPreferredSize(new Dimension(128, 200));
            boolean won = game.getWinners().contains(p);
            JLabel name = new JLabel((won ? "\u2605 " : "") + p.getName(), SwingConstants.CENTER);
            name.setFont(Theme.ui(Font.BOLD, 15f));
            name.setForeground(won ? Theme.GOLD_LIGHT : Theme.playerColor(i));
            JPanel box = new JPanel(new BorderLayout(0, 2));
            box.setOpaque(false);
            box.add(view, BorderLayout.CENTER);
            box.add(name, BorderLayout.SOUTH);
            cards.add(box);
        }
        JPanel body = Dialogs.column(12,
                Dialogs.bigText(match ? names + " wins the match!" : names + (winners.size() > 1 ? " win the round" : " wins the round"), Theme.GOLD_LIGHT),
                cards);
        if (match) {
            overlay.open(Dialogs.panel("Victory!", body,
                    button("New game", PillButton.Style.PRIMARY, () -> { closeOverlay(); newGame(); }),
                    button("Main menu", PillButton.Style.SECONDARY, () -> { closeOverlay(); backToMenu(); })), null);
            updateAction();
            Sfx.play(Sfx.Sound.WIN);
            effects.confetti();
        } else {
            overlay.open(Dialogs.panel("Round " + game.getRound() + " complete", body,
                    button("Next round", PillButton.Style.PRIMARY, this::startNextRound),
                    button("View table", PillButton.Style.SECONDARY, () -> {
                        suppressRoundOverlay = true;
                        closeOverlay();
                    })), null);
            updateAction();
        }
    }

    private void startNextRound() {
        overlay.close();
        try {
            game.startNextRound();
            dirty = true;
            lastAction = "";
            suppressRoundOverlay = false;
            revealed = false;
            stains.clear();
            refresh();
        } catch (GameException ex) {
            showMessage("Cannot continue", ex.getMessage());
        }
    }

    // ---------- menus and dialogs ----------

    private PillButton button(String text, PillButton.Style style, Runnable action) {
        PillButton b = new PillButton(text, style);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void closeOverlay() {
        overlay.close();
        updateAction();
        scheduleBotTurn();
        if (game != null && game.isRoundOver()) scheduleRoundOverlay();
    }

    private void showMessage(String title, String text) {
        overlay.open(Dialogs.panel(title, Dialogs.text(text), button("OK", PillButton.Style.PRIMARY, this::closeOverlay)),
                this::closeOverlay);
    }

    private void confirmAction(String title, String text, String confirmLabel, Runnable onConfirm) {
        overlay.open(Dialogs.panel(title, Dialogs.text(text),
                button(confirmLabel, PillButton.Style.PRIMARY, () -> { overlay.close(); onConfirm.run(); }),
                button("Cancel", PillButton.Style.SECONDARY, this::closeOverlay)), this::closeOverlay);
    }

    private void openPauseMenu() {
        if (game == null || busy) return;
        PillButton[] items = {
            wide("Resume", PillButton.Style.PRIMARY, this::closeOverlay),
            wide("Save game", PillButton.Style.SECONDARY, () -> { closeOverlay(); save(false); }),
            wide("Save to file\u2026", PillButton.Style.SECONDARY, () -> { closeOverlay(); save(true); }),
            wide("Load from file\u2026", PillButton.Style.SECONDARY, () -> { closeOverlay(); loadGame(); }),
            wide("New game", PillButton.Style.SECONDARY, () -> { closeOverlay(); newGame(); }),
            wide("Main menu", PillButton.Style.SECONDARY, () -> { closeOverlay(); backToMenu(); }),
        };
        overlay.open(Dialogs.panel("Paused", Dialogs.column(10, items)), this::closeOverlay);
    }

    private PillButton wide(String text, PillButton.Style style, Runnable action) {
        PillButton b = button(text, style, action);
        b.setMinWidth(320);
        return b;
    }

    private void showStats() {
        if (game == null) return;
        List<Object[]> rows = new ArrayList<>();
        List<Color> colors = new ArrayList<>();
        for (int i = 0; i < game.getPlayers().size(); i++) {
            Player p = game.getPlayers().get(i);
            rows.add(new Object[] {p.getName(), p.getTokens() + " \u2665", stats.get(p.getName(), MatchStats.Stat.CARDS_PLAYED),
                stats.get(p.getName(), MatchStats.Stat.ELIMINATIONS), stats.get(p.getName(), MatchStats.Stat.THROWN),
                stats.get(p.getName(), MatchStats.Stat.HIT)});
            colors.add(Theme.playerColor(i));
        }
        JPanel table = Dialogs.table(new String[] {"PLAYER", "HEARTS", "CARDS PLAYED", "ELIMINATIONS", "THROWN", "HIT BY"}, rows, colors);
        JLabel note = new JLabel("Counted since this game was started or loaded", SwingConstants.CENTER);
        note.setFont(Theme.ui(Font.ITALIC, 12f));
        note.setForeground(Theme.MUTED);
        overlay.open(Dialogs.panel("Statistics", Dialogs.column(14, table, note),
                button("Close", PillButton.Style.PRIMARY, this::closeOverlay)), this::closeOverlay);
    }

    private void showLog() {
        if (game == null) return;
        JTextArea area = new JTextArea(String.join("\n", game.getLog()));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(Theme.TEXT);
        area.setFont(Theme.ui(Font.PLAIN, 14f));
        area.setCaretPosition(area.getDocument().getLength());
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(560, 300));
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.withAlpha(Theme.GOLD, 90)));
        overlay.open(Dialogs.panel("What happened", scroll, button("Close", PillButton.Style.PRIMARY, this::closeOverlay)),
                this::closeOverlay);
    }

    private void showCardGuide() {
        JPanel grid = new JPanel(new GridLayout(2, 4, 10, 10));
        grid.setOpaque(false);
        for (int v = CardFactory.LOWEST_VALUE; v <= CardFactory.HIGHEST_VALUE; v++) {
            CardView view = new CardView(CardFactory.create(v), true);
            view.setClickable(false);
            view.setPreferredSize(new Dimension(148, 226));
            JLabel copies = new JLabel("\u00D7" + CardFactory.copiesOf(v) + " in the deck", SwingConstants.CENTER);
            copies.setFont(Theme.ui(Font.PLAIN, 12f));
            copies.setForeground(Theme.MUTED);
            JPanel cell = new JPanel(new BorderLayout());
            cell.setOpaque(false);
            cell.add(view, BorderLayout.CENTER);
            cell.add(copies, BorderLayout.SOUTH);
            grid.add(cell);
        }
        JPanel body = Dialogs.column(8, grid,
                Dialogs.text("Last player standing wins the round, or the highest card when the deck runs out."));
        overlay.open(Dialogs.panel("The cards", body, button("Close", PillButton.Style.PRIMARY, this::closeOverlay)),
                this::closeOverlay);
    }

    // ---------- game and file commands ----------

    private void newGame() {
        guardUnsaved(() -> {
            SetupForm form = new SetupForm(lastSettings, settings -> {
                lastSettings = settings;
                try {
                    startGame(settings);
                    closeOverlay();
                    return null;
                } catch (GameException ex) {
                    return ex.getMessage();
                }
            }, this::closeOverlay);
            overlay.open(form.getContent(), this::closeOverlay);
        });
    }

    /** Starts a new match; the current game is replaced only if the settings are valid. */
    public void startGame(NewGameSettings settings) throws GameException {
        Game fresh = new Game(settings.names(), settings.kinds(), settings.tokensToWin(), new Random());
        game = fresh;
        resetSession();
        dirty = true;
        currentFile = null;
        refresh();
    }

    private void resetSession() {
        stats = new MatchStats();
        stains.clear();
        lastAction = "";
        revealed = false;
        busy = false;
        suppressRoundOverlay = false;
        viewerIndex = 0;
        cancelMode();
        botTimer.stop();
        roundOverTimer.stop();
    }

    private void continueGame() {
        try {
            loadFromFile(DEFAULT_SAVE);
        } catch (IOException | GameException ex) {
            showMessage("Cannot load", "The saved game could not be loaded:\n" + ex.getMessage());
        }
    }

    private void loadGame() {
        guardUnsaved(() -> {
            Path file = chooseFile(false);
            if (file == null) return;
            try {
                loadFromFile(file);
            } catch (IOException | GameException ex) {
                showMessage("Cannot load", "The game could not be loaded:\n" + ex.getMessage());
            }
        });
    }

    /** Loads a saved game. The current game stays untouched if loading fails. */
    public void loadFromFile(Path file) throws IOException, GameException {
        Game loaded = GameFileStorage.load(file);
        game = loaded;
        resetSession();
        currentFile = file;
        dirty = false;
        refresh();
    }

    private boolean save(boolean chooseNewFile) {
        if (game == null) return false;
        Path target = currentFile != null ? currentFile : DEFAULT_SAVE;
        if (chooseNewFile) {
            target = chooseFile(true);
            if (target == null) return false;
        }
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            GameFileStorage.save(game, target);
        } catch (IOException ex) {
            showMessage("Save failed", "The game could not be saved:\n" + ex.getMessage());
            return false;
        }
        currentFile = target;
        dirty = false;
        updateTitle();
        effects.toast("Game saved");
        return true;
    }

    private Path chooseFile(boolean forSave) {
        File start = currentFile != null && currentFile.getParent() != null
                ? currentFile.getParent().toFile() : new File(System.getProperty("user.home"));
        JFileChooser chooser = new JFileChooser(start);
        chooser.setFileFilter(new FileNameExtensionFilter("Love Letter saves (*.lls)", "lls"));
        int result = forSave ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return null;
        Path path = chooser.getSelectedFile().toPath();
        if (forSave && !path.getFileName().toString().toLowerCase().endsWith(".lls")) {
            path = path.resolveSibling(path.getFileName() + ".lls");
        }
        return path;
    }

    /** Runs the action now, or after asking what to do with unsaved changes. */
    private void guardUnsaved(Runnable proceed) {
        if (game == null || !dirty) {
            proceed.run();
            return;
        }
        PillButton saveButton = button("Save", PillButton.Style.PRIMARY, () -> {
            overlay.close();
            if (save(false)) proceed.run();
        });
        PillButton discard = button("Discard", PillButton.Style.DANGER, () -> {
            overlay.close();
            proceed.run();
        });
        PillButton cancel = button("Cancel", PillButton.Style.SECONDARY, this::closeOverlay);
        overlay.open(Dialogs.panel("Unsaved changes", Dialogs.text("The current game has unsaved changes."),
                saveButton, discard, cancel), this::closeOverlay);
    }

    private void backToMenu() {
        guardUnsaved(() -> {
            game = null;
            resetSession();
            refresh();
        });
    }

    /** Called by the window's close button and the Quit button. */
    public void exitApplication() {
        botTimer.stop();
        guardUnsaved(() -> {
            Window window = SwingUtilities.getWindowAncestor(this);
            if (window != null) window.dispose();
        });
        if (!overlay.isOpen()) scheduleBotTurn();
    }
    
    @Override
    public boolean isOptimizedDrawingEnabled() {
    return false; // the layers overlap, so repaint them together, in order
    }

    // ---------- event handlers ----------

    /** Handles a click on a card in the player's hand. */
    private class PlayCardListener implements ActionListener {
        private final CharacterCard card;

        PlayCardListener(CharacterCard card) {
            this.card = card;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            onCardChosen(card);
        }
    }

    /** Handles a click on a highlighted player seat. */
    private class SeatClickListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            onSeatClicked(((SeatView) e.getSource()).getPlayer());
        }
    }

    /** Handles the big button above the hand: reveal, cancel, next round or new game. */
    private class ActionButtonListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (actionKind) {
                case REVEAL -> revealHand();
                case CANCEL -> cancelMode();
                case NEXT_ROUND -> startNextRound();
                case NEW_GAME -> newGame();
                default -> { }
            }
        }
    }
}
