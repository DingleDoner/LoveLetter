package loveletter.io;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import loveletter.logic.Game;
import loveletter.logic.GameException;
import loveletter.logic.GameSnapshot;
import loveletter.model.CardFactory;
import loveletter.model.CharacterCard;
import loveletter.model.Player;
import loveletter.model.PlayerKind;

/**
 * Saves and loads a game as UTF-8 text:
 * first line "LOVELETTER 2", then "key=value" lines. Cards are stored as comma-separated values (1-8).
 * Player line: player=name|tokens|eliminated|protected|hand|discards|kind (the name is URL-encoded, so any
 * Unicode text and characters like '|' or '=' are safe).
 */
public final class GameFileStorage {
    private static final String HEADER = "LOVELETTER 2";

    private GameFileStorage() { }

    public static void save(Game game, Path file) throws IOException {
        GameSnapshot s = game.toSnapshot();
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        sb.append("tokensToWin=").append(s.tokensToWin()).append('\n');
        sb.append("round=").append(s.round()).append('\n');
        sb.append("current=").append(s.currentIndex()).append('\n');
        sb.append("roundOver=").append(s.roundOver()).append('\n');
        sb.append("matchOver=").append(s.matchOver()).append('\n');
        sb.append("removed=").append(s.faceDown() == null ? "-1" : String.valueOf(s.faceDown().getValue())).append('\n');
        sb.append("faceUp=").append(cardsToText(s.faceUp())).append('\n');
        sb.append("deck=").append(cardsToText(s.deck())).append('\n');
        sb.append("winners=").append(String.join(",", s.winnerIndexes().stream().map(String::valueOf).toList())).append('\n');
        for (Player p : s.players()) {
            sb.append("player=").append(URLEncoder.encode(p.getName(), StandardCharsets.UTF_8))
                    .append('|').append(p.getTokens())
                    .append('|').append(p.isEliminated())
                    .append('|').append(p.isProtected())
                    .append('|').append(cardsToText(p.getHand()))
                    .append('|').append(cardsToText(p.getDiscards()))
                    .append('|').append(p.getKind().name()).append('\n');
        }

        // Write a temporary file first, so a failed write never destroys the last valid save.
        Path dir = file.toAbsolutePath().getParent();
        Path temp = Files.createTempFile(dir, "loveletter-", ".tmp");
        try {
            Files.writeString(temp, sb.toString(), StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Loads into a new Game object; the caller's current game is untouched if anything fails. */
    public static Game load(Path file) throws IOException, GameException {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new GameException("The file does not exist: " + file);
        } catch (CharacterCodingException e) {
            throw new GameException("The file is not valid UTF-8 text.");
        }
        if (lines.isEmpty() || !lines.get(0).trim().equals(HEADER)) {
            throw new GameException("Unknown or unsupported file format.");
        }

        Map<String, String> values = new HashMap<>();
        List<Player> players = new ArrayList<>();
        try {
            for (String line : lines.subList(1, lines.size())) {
                if (line.isBlank()) continue;
                int eq = line.indexOf('=');
                if (eq < 0) throw new GameException("Malformed line in save file: " + line);
                String key = line.substring(0, eq);
                String value = line.substring(eq + 1);
                if (key.equals("player")) players.add(parsePlayer(value));
                else values.put(key, value);
            }
            int removed = Integer.parseInt(get(values, "removed"));
            GameSnapshot snapshot = new GameSnapshot(
                    players,
                    parseCards(get(values, "deck")),
                    removed == -1 ? null : CardFactory.create(removed),
                    parseCards(get(values, "faceUp")),
                    Integer.parseInt(get(values, "tokensToWin")),
                    Integer.parseInt(get(values, "round")),
                    Integer.parseInt(get(values, "current")),
                    parseBoolean(get(values, "roundOver")),
                    parseBoolean(get(values, "matchOver")),
                    parseInts(get(values, "winners")));
            return Game.restore(snapshot);
        } catch (IllegalArgumentException e) { // also covers NumberFormatException
            throw new GameException("Malformed save file: " + e.getMessage());
        }
    }

    // ---------- helpers ----------

    private static String cardsToText(List<CharacterCard> cards) {
        return String.join(",", cards.stream().map(c -> String.valueOf(c.getValue())).toList());
    }

    private static String get(Map<String, String> values, String key) throws GameException {
        String value = values.get(key);
        if (value == null) throw new GameException("The save file is missing the entry '" + key + "'.");
        return value;
    }

    private static Player parsePlayer(String text) {
        String[] parts = text.split("\\|", -1);
        if (parts.length != 7) throw new IllegalArgumentException("a player line has the wrong number of fields");
        return new Player(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), PlayerKind.valueOf(parts[6]),
                Integer.parseInt(parts[1]), parseCards(parts[4]), parseCards(parts[5]),
                parseBoolean(parts[2]), parseBoolean(parts[3]));
    }

    private static List<CharacterCard> parseCards(String text) {
        List<CharacterCard> cards = new ArrayList<>();
        for (int value : parseInts(text)) cards.add(CardFactory.create(value));
        return cards;
    }

    private static List<Integer> parseInts(String text) {
        List<Integer> result = new ArrayList<>();
        if (text.isBlank()) return result;
        for (String part : text.split(",", -1)) result.add(Integer.parseInt(part.trim()));
        return result;
    }

    private static boolean parseBoolean(String text) {
        if (text.equals("true")) return true;
        if (text.equals("false")) return false;
        throw new IllegalArgumentException("'" + text + "' is not true or false");
    }
}
