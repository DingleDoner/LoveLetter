package loveletter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import loveletter.bot.BotFactory;
import loveletter.bot.BotStrategy;
import loveletter.bot.Move;
import loveletter.io.GameFileStorage;
import loveletter.logic.Game;
import loveletter.logic.GameException;
import loveletter.logic.GameSnapshot;
import loveletter.model.CardFactory;
import loveletter.model.CharacterCard;
import loveletter.model.Player;
import loveletter.model.PlayerKind;

/** Plain Java test runner (no dependencies). Exit code 1 if any test fails. */
public class GameTests {
    private interface TestCase { void run() throws Exception; }

    private static int failed = 0;

    public static void main(String[] args) {
        run("Guard: correct guess eliminates target", () -> {
            Game g = game(0, p("A", 1, 4), p("B", 5), p("C", 3));
            g.playCard(card(1), find(g, "B"), 5);
            check(find(g, "B").isEliminated());
        });
        run("Guard: wrong guess changes nothing", () -> {
            Game g = game(0, p("A", 1, 4), p("B", 5), p("C", 3));
            g.playCard(card(1), find(g, "B"), 6);
            check(!find(g, "B").isEliminated());
        });
        run("Baron: lower card is eliminated", () -> {
            Game g = game(0, p("A", 3, 6), p("B", 2), p("C", 4));
            g.playCard(card(3), find(g, "B"), 0);
            check(find(g, "B").isEliminated() && !find(g, "A").isEliminated());
        });
        run("Handmaid protects from targeting", () -> {
            Game g = game(0, p("A", 4, 6), p("B", 1), p("C", 3));
            g.playCard(card(4), null, 0);
            List<Player> targets = g.getValidTargets(g.getCurrentPlayer(), card(1));
            check(!targets.contains(find(g, "A")) && targets.contains(find(g, "C")));
        });
        run("Countess is forced with King", () -> {
            Game g = game(0, p("A", 7, 6), p("B", 2), p("C", 3));
            check(g.getPlayableCards(find(g, "A")).size() == 1);
            boolean rejected = false;
            try { g.playCard(card(6), find(g, "B"), 0); } catch (GameException e) { rejected = true; }
            check(rejected);
            check(find(g, "A").getHand().size() == 2); // rejected move changed nothing
        });
        run("Princess discard eliminates the player", () -> {
            Game g = game(0, p("A", 8, 2), p("B", 5), p("C", 3));
            g.playCard(card(8), null, 0);
            check(find(g, "A").isEliminated());
        });
        run("Prince makes target discard the Princess", () -> {
            Game g = game(0, p("A", 5, 4), p("B", 8), p("C", 3));
            g.playCard(card(5), find(g, "B"), 0);
            check(find(g, "B").isEliminated());
        });
        run("King swaps hands", () -> {
            Game g = game(0, p("A", 6, 2), p("B", 7), p("C", 3));
            g.playCard(card(6), find(g, "B"), 0);
            check(find(g, "A").getHand().get(0).getValue() == 7 && find(g, "B").getHand().get(0).getValue() == 2);
        });
        run("Invalid setup is rejected", () -> {
            expectGameException(() -> new Game(List.of("A", "a"), new java.util.Random()));
            expectGameException(() -> new Game(List.of("A", " "), new java.util.Random()));
            expectGameException(() -> new Game(List.of("Solo"), new java.util.Random()));
        });
        run("Save and load keeps state (Unicode names)", () -> {
            Game g = game(0, p("Ёлка|=Ä", 1, 4), p("B", 5), p("C", 3));
            g.playCard(card(1), find(g, "B"), 5);
            Path file = Files.createTempFile("ll-test", ".lls");
            GameFileStorage.save(g, file);
            Game loaded = GameFileStorage.load(file);
            check(loaded.getPlayers().get(0).getName().equals("Ёлка|=Ä"));
            check(loaded.getPlayers().get(1).isEliminated());
            check(loaded.getCurrentPlayer().getName().equals(g.getCurrentPlayer().getName()));
            check(loaded.getDeckSize() == g.getDeckSize());
            Files.delete(file);
        });
        run("Malformed and inconsistent files are rejected", () -> {
            Path file = Files.createTempFile("ll-test", ".lls");
            Files.writeString(file, "garbage");
            expectGameException(() -> GameFileStorage.load(file));
            Files.writeString(file, "LOVELETTER 1\nround=abc\n");
            expectGameException(() -> GameFileStorage.load(file));
            Game g = game(0, p("A", 1, 4), p("B", 5), p("C", 3));
            GameFileStorage.save(g, file);
            Files.writeString(file, Files.readString(file).replace("deck=", "deck=1,"));
            expectGameException(() -> GameFileStorage.load(file)); // one Guard too many
            expectGameException(() -> GameFileStorage.load(file.resolveSibling("missing.lls")));
            Files.delete(file);
        });
        run("Round ends when the deck is empty; highest card wins", () -> {
            Game g = new Game(List.of("A", "B", "C"), new java.util.Random(1));
            int guard = 0;
            while (!g.isRoundOver() && guard++ < 100) {
                Player current = g.getCurrentPlayer();
                CharacterCard play = g.getPlayableCards(current).get(0);
                Player target = null;
                List<Player> targets = g.getValidTargets(current, play);
                if (!targets.isEmpty()) target = targets.get(0);
                g.playCard(play, target, 2);
            }
            check(g.isRoundOver() && !g.getWinners().isEmpty());
            check(g.getWinners().get(0).getTokens() == 1);
        });

        run("Custom token goal and player kinds survive save/load", () -> {
            Game g = new Game(List.of("A", "B", "C"),
                    List.of(PlayerKind.HUMAN, PlayerKind.BOT_EASY, PlayerKind.BOT_SMART), 3, new java.util.Random(7));
            Path file = Files.createTempFile("ll-test", ".lls");
            GameFileStorage.save(g, file);
            Game loaded = GameFileStorage.load(file);
            check(loaded.getTokensToWin() == 3);
            check(loaded.getPlayers().get(1).getKind() == PlayerKind.BOT_EASY);
            check(loaded.getPlayers().get(2).getKind() == PlayerKind.BOT_SMART);
            Files.delete(file);
        });
        run("Invalid token goal is rejected", () -> {
            expectGameException(() -> new Game(List.of("A", "B"), List.of(PlayerKind.HUMAN, PlayerKind.HUMAN), 0, new java.util.Random()));
            expectGameException(() -> new Game(List.of("A", "B"), List.of(PlayerKind.HUMAN, PlayerKind.HUMAN), 11, new java.util.Random()));
            expectGameException(() -> new Game(List.of("A", "B"), List.of(PlayerKind.HUMAN), 5, new java.util.Random()));
        });
        run("Unseen cards exclude own hand and public discards", () -> {
            Game g = game(0, p("A", 1, 4), p("B", 5), p("C", 3));
            g.playCard(card(1), find(g, "B"), 6); // Guard goes to the discard pile
            int[] unseen = g.countUnseenCards(find(g, "A"));
            check(unseen[1] == 4);  // 5 copies - 1 discarded (A no longer holds a Guard)
            check(unseen[4] == 1);  // 2 copies - 1 in hand
            check(unseen[8] == 1);
        });
        run("Bots always make legal moves and finish rounds", () -> {
            for (int seed = 0; seed < 60; seed++) {
                int count = 2 + seed % 3;
                List<String> names = new ArrayList<>();
                List<PlayerKind> kinds = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    names.add("P" + i);
                    kinds.add(i % 2 == 0 ? PlayerKind.BOT_SMART : PlayerKind.BOT_EASY);
                }
                Game g = new Game(names, kinds, 2, new java.util.Random(seed));
                int moves = 0;
                while (!g.isMatchOver()) {
                    if (g.isRoundOver()) g.startNextRound();
                    Player current = g.getCurrentPlayer();
                    BotStrategy bot = BotFactory.create(current.getKind(), new java.util.Random(seed + moves));
                    Move move = bot.chooseMove(g, current);
                    g.playCard(move.card(), move.target(), move.guess());
                    check(++moves < 2000);
                }
            }
        });
        run("Smart bot never plays the Princess on purpose", () -> {
            for (int i = 0; i < 40; i++) {
                Game g = game(0, new Player("Bot", PlayerKind.BOT_SMART, 0,
                        List.of(card(8), card(2)), List.of(), false, false), p("B", 5), p("C", 3));
                Move move = BotFactory.create(PlayerKind.BOT_SMART, new java.util.Random(i)).chooseMove(g, g.getCurrentPlayer());
                check(move.card().getValue() == 2);
            }
        });

        System.out.println(failed == 0 ? "All tests passed." : failed + " test(s) FAILED.");
        System.exit(failed == 0 ? 0 : 1);
    }

    // ---------- helpers ----------

    private static void run(String name, TestCase test) {
        try {
            test.run();
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  -> " + t);
        }
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("check failed");
    }

    private static void expectGameException(TestCase test) throws Exception {
        try {
            test.run();
        } catch (GameException expected) {
            return;
        }
        throw new AssertionError("GameException expected");
    }

    private static CharacterCard card(int value) { return CardFactory.create(value); }

    private static Player p(String name, int... handValues) {
        List<CharacterCard> hand = new ArrayList<>();
        for (int v : handValues) hand.add(card(v));
        return new Player(name, 0, hand, List.of(), false, false);
    }

    private static Player find(Game g, String name) {
        return g.getPlayers().stream().filter(p -> p.getName().equals(name)).findFirst().orElseThrow();
    }

    /** Builds a 3-player game in a chosen state; all cards not used in hands form the deck. */
    private static Game game(int current, Player... players) throws GameException {
        int[] left = new int[CardFactory.HIGHEST_VALUE + 1];
        for (int v = 1; v <= CardFactory.HIGHEST_VALUE; v++) left[v] = CardFactory.copiesOf(v);
        for (Player pl : players) for (CharacterCard c : pl.getHand()) left[c.getValue()]--;
        List<CharacterCard> deck = new ArrayList<>();
        for (int v = 1; v <= CardFactory.HIGHEST_VALUE; v++) for (int i = 0; i < left[v]; i++) deck.add(card(v));
        return Game.restore(new GameSnapshot(List.of(players), deck, null, List.of(), 5, 1, current,
                false, false, List.of()));
    }
}
