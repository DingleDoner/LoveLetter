package loveletter.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import loveletter.model.CardFactory;
import loveletter.model.CardSource;
import loveletter.model.CharacterCard;
import loveletter.model.Outcome;
import loveletter.model.Player;
import loveletter.model.PlayerKind;
import loveletter.model.TargetRule;

/**
 * Rules and state of a Love Letter match (classic 16-card deck, 2-4 players).
 * Contains no Swing code, so it can be tested directly.
 */
public class Game implements CardSource {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int MAX_NAME_LENGTH = 20;
    public static final int MAX_TOKENS_TO_WIN = 10;

    private final List<Player> players;
    private final int tokensToWin;
    private final Random random;
    private final List<String> log = new ArrayList<>();
    private final List<CharacterCard> deck = new ArrayList<>();
    private final List<CharacterCard> faceUpRemoved = new ArrayList<>();
    private final List<Player> winners = new ArrayList<>();
    private CharacterCard faceDownRemoved;
    private int round;
    private int currentIndex;
    private boolean roundOver;
    private boolean matchOver;

    /** Starts a match with human players and the default number of tokens. */
    public Game(List<String> names, Random random) throws GameException {
        this(names, defaultKinds(names), defaultTokensToWin(names == null ? 0 : names.size()), random);
    }

    /** Starts a new match. Throws if the names, player kinds or token goal are invalid. */
    public Game(List<String> names, List<PlayerKind> kinds, int tokensToWin, Random random) throws GameException {
        this(random, createPlayers(names, kinds, tokensToWin), tokensToWin);
        startRound(0);
    }

    private Game(Random random, List<Player> players, int tokensToWin) {
        this.players = players;
        this.random = random;
        this.tokensToWin = tokensToWin;
    }

    // ---------- setup and validation ----------

    public static int defaultTokensToWin(int playerCount) {
        return switch (playerCount) {
            case 2 -> 7;
            case 3 -> 5;
            default -> 4;
        };
    }

    private static void checkNames(List<String> names) throws GameException {
        if (names == null || names.size() < MIN_PLAYERS || names.size() > MAX_PLAYERS) {
            throw new GameException("The game needs 2 to 4 players.");
        }
        Set<String> seen = new HashSet<>();
        for (String raw : names) {
            String name = raw == null ? "" : raw.trim();
            if (name.isEmpty()) throw new GameException("Player names must not be empty.");
            if (name.length() > MAX_NAME_LENGTH) {
                throw new GameException("Player names must have at most " + MAX_NAME_LENGTH + " characters.");
            }
            if (!seen.add(name.toLowerCase())) throw new GameException("Duplicate player name: " + name);
        }
    }

    private static List<PlayerKind> defaultKinds(List<String> names) {
        return names == null ? List.of() : Collections.nCopies(names.size(), PlayerKind.HUMAN);
    }

    private static void checkTokensToWin(int tokensToWin) throws GameException {
        if (tokensToWin < 1 || tokensToWin > MAX_TOKENS_TO_WIN) {
            throw new GameException("Tokens to win must be between 1 and " + MAX_TOKENS_TO_WIN + ".");
        }
    }

    private static List<Player> createPlayers(List<String> names, List<PlayerKind> kinds, int tokensToWin)
            throws GameException {
        checkNames(names);
        checkTokensToWin(tokensToWin);
        if (kinds == null || kinds.size() != names.size() || kinds.stream().anyMatch(java.util.Objects::isNull)) {
            throw new GameException("Every player needs a kind (human or bot).");
        }
        List<Player> list = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) list.add(new Player(names.get(i), kinds.get(i)));
        return list;
    }

    // ---------- round flow ----------

    private void startRound(int starterIndex) {
        round++;
        deck.clear();
        faceUpRemoved.clear();
        winners.clear();
        deck.addAll(CardFactory.createStandardDeck());
        Collections.shuffle(deck, random);
        faceDownRemoved = takeTop();
        if (players.size() == 2) {
            for (int i = 0; i < 3; i++) faceUpRemoved.add(takeTop());
        }
        for (Player p : players) {
            p.resetForRound();
            p.receive(takeTop());
        }
        roundOver = false;
        currentIndex = starterIndex;
        log.add("--- Round " + round + " begins. " + getCurrentPlayer() + " starts. ---");
        beginTurn();
    }

    private CharacterCard takeTop() {
        return deck.remove(deck.size() - 1);
    }

    /** The current player's protection ends and they draw a card (only if they have not drawn yet). */
    private void beginTurn() {
        Player player = getCurrentPlayer();
        if (player.getHand().size() == 1) {
            player.setProtected(false);
            player.receive(takeTop());
        }
    }

    @Override
    public CharacterCard drawReplacement() {
        if (!deck.isEmpty()) return takeTop();
        if (faceDownRemoved != null) {
            CharacterCard card = faceDownRemoved;
            faceDownRemoved = null;
            return card;
        }
        throw new IllegalStateException("No cards left to draw.");
    }

    public void startNextRound() throws GameException {
        if (!roundOver || matchOver) throw new GameException("The next round cannot be started now.");
        startRound(players.indexOf(winners.get(0)));
    }

    // ---------- queries used by the GUI ----------

    public List<Player> getValidTargets(Player actor, CharacterCard card) {
        List<Player> result = new ArrayList<>();
        TargetRule rule = card.getTargetRule();
        if (rule.requiresTarget()) {
            for (Player p : players) {
                if (rule.isValidTarget(actor, p)) result.add(p);
            }
        }
        return result;
    }

    /** All cards the player may play; only the Countess if the Countess rule applies. */
    public List<CharacterCard> getPlayableCards(Player player) {
        List<CharacterCard> hand = player.getHand();
        if (hand.size() == 2) {
            if (hand.get(0).mustBePlayedWith(hand.get(1))) return List.of(hand.get(0));
            if (hand.get(1).mustBePlayedWith(hand.get(0))) return List.of(hand.get(1));
        }
        return new ArrayList<>(hand);
    }

    // ---------- playing a card ----------

    /**
     * Plays a card for the current player. Everything is validated first, so a rejected
     * move leaves the game unchanged.
     */
    public Outcome playCard(CharacterCard card, Player target, int guess) throws GameException {
        if (roundOver) throw new GameException("The round is over. Start the next round first.");
        Player actor = getCurrentPlayer();
        if (actor.getHand().size() != Player.MAX_HAND_SIZE) {
            throw new GameException("The current player has not drawn a card yet.");
        }
        if (card == null || !actor.getHand().contains(card)) {
            throw new GameException("That card is not in the current player's hand.");
        }
        if (!getPlayableCards(actor).contains(card)) {
            throw new GameException("The Countess must be played when you also hold the King or the Prince.");
        }
        List<Player> targets = getValidTargets(actor, card);
        if (card.getTargetRule().requiresTarget() && !targets.isEmpty()) {
            if (target == null) throw new GameException("Choose a target for " + card.getName() + ".");
            if (!targets.contains(target)) {
                throw new GameException(target + " cannot be targeted (eliminated, protected or not allowed).");
            }
            if (card.needsGuess() && (guess <= CardFactory.LOWEST_VALUE || guess > CardFactory.HIGHEST_VALUE)) {
                throw new GameException("Guess a card from 2 to 8 (the Guard cannot be named).");
            }
        } else if (target != null) {
            throw new GameException("This card cannot target anyone right now.");
        }

        actor.playFromHand(card);
        Outcome outcome = card.play(actor, target, guess, this);
        log.add(outcome.publicMessage());
        finishTurn();
        return outcome;
    }

    private void finishTurn() {
        long active = players.stream().filter(p -> !p.isEliminated()).count();
        if (active <= 1 || deck.isEmpty()) {
            endRound();
            return;
        }
        do {
            currentIndex = (currentIndex + 1) % players.size();
        } while (getCurrentPlayer().isEliminated());
        beginTurn();
    }

    private void endRound() {
        roundOver = true;
        Comparator<Player> strength = Comparator.comparingInt(Player::getHandValue)
                .thenComparingInt(Player::getDiscardSum);
        List<Player> active = players.stream().filter(p -> !p.isEliminated()).toList();
        Player best = active.stream().max(strength).orElseThrow();
        winners.clear();
        for (Player p : active) {
            if (strength.compare(p, best) == 0) winners.add(p);
        }
        for (Player p : winners) p.addToken();
        log.add("Round " + round + " is over. Winner: " + names(winners) + ".");
        matchOver = players.stream().anyMatch(p -> p.getTokens() >= tokensToWin);
        if (matchOver) log.add("MATCH OVER. Winner: " + names(getMatchWinners()) + "!");
    }

    private static String names(List<Player> list) {
        return String.join(", ", list.stream().map(Player::getName).toList());
    }

    // ---------- getters ----------

    public List<Player> getPlayers() { return Collections.unmodifiableList(players); }
    public Player getCurrentPlayer() { return players.get(currentIndex); }
    public int getDeckSize() { return deck.size(); }
    public List<CharacterCard> getFaceUpRemoved() { return Collections.unmodifiableList(faceUpRemoved); }
    public int getRound() { return round; }
    public int getTokensToWin() { return tokensToWin; }
    public boolean isRoundOver() { return roundOver; }
    public boolean isMatchOver() { return matchOver; }
    public List<Player> getWinners() { return Collections.unmodifiableList(winners); }
    public List<String> getLog() { return Collections.unmodifiableList(log); }

    /** Counts per card value (index 1-8) that the viewer cannot see: deck, removed card and other hands. */
    public int[] countUnseenCards(Player viewer) {
        int[] counts = new int[CardFactory.HIGHEST_VALUE + 1];
        for (int v = CardFactory.LOWEST_VALUE; v <= CardFactory.HIGHEST_VALUE; v++) counts[v] = CardFactory.copiesOf(v);
        for (CharacterCard c : viewer.getHand()) counts[c.getValue()]--;
        for (Player p : players) {
            for (CharacterCard c : p.getDiscards()) counts[c.getValue()]--;
        }
        for (CharacterCard c : faceUpRemoved) counts[c.getValue()]--;
        return counts;
    }

    /** Adds a free-text line to the event log (used for side events such as thrown tomatoes). */
    public void addLogNote(String message) {
        log.add(message);
    }

    public List<Player> getMatchWinners() {
        if (!matchOver) return List.of();
        int max = players.stream().mapToInt(Player::getTokens).max().orElse(0);
        return players.stream().filter(p -> p.getTokens() == max).toList();
    }

    // ---------- save / restore ----------

    public GameSnapshot toSnapshot() {
        return new GameSnapshot(List.copyOf(players), List.copyOf(deck), faceDownRemoved,
                List.copyOf(faceUpRemoved), tokensToWin, round, currentIndex, roundOver, matchOver,
                winners.stream().map(players::indexOf).toList());
    }

    /** Builds a game from loaded data after checking that the data is consistent. */
    public static Game restore(GameSnapshot s) throws GameException {
        List<Player> players = s.players();
        checkNames(players.stream().map(Player::getName).toList());
        checkTokensToWin(s.tokensToWin());
        Game game = new Game(new Random(), new ArrayList<>(players), s.tokensToWin());

        if (s.round() < 1) throw new GameException("Invalid round number.");
        if (s.currentIndex() < 0 || s.currentIndex() >= players.size()) throw new GameException("Invalid current player.");
        if (s.faceUp().size() != (players.size() == 2 ? 3 : 0)) throw new GameException("Invalid number of face-up cards.");
        checkCardCounts(s);

        int active = 0;
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.getTokens() > game.tokensToWin) throw new GameException("Invalid token count for " + p + ".");
            int handSize = p.getHand().size();
            if (p.isEliminated()) {
                if (handSize != 0) throw new GameException(p + " is eliminated but still holds a card.");
            } else {
                active++;
                if (handSize < 1) throw new GameException(p + " has no card.");
                if (handSize == 2 && (i != s.currentIndex() || s.roundOver())) {
                    throw new GameException(p + " holds two cards outside their turn.");
                }
            }
        }
        boolean tokensReached = players.stream().anyMatch(p -> p.getTokens() >= game.tokensToWin);
        if (tokensReached != s.matchOver()) throw new GameException("Inconsistent match state.");

        if (s.roundOver()) {
            if (s.winnerIndexes().isEmpty()) throw new GameException("A finished round needs a winner.");
            for (int index : s.winnerIndexes()) {
                if (index < 0 || index >= players.size()) throw new GameException("Invalid winner.");
                game.winners.add(players.get(index));
            }
        } else {
            if (active < 2) throw new GameException("A running round needs at least two active players.");
            if (s.deck().isEmpty()) throw new GameException("A running round needs cards in the deck.");
            if (!s.winnerIndexes().isEmpty() || s.matchOver()) throw new GameException("Inconsistent round state.");
            if (players.get(s.currentIndex()).isEliminated()) throw new GameException("The current player is eliminated.");
        }

        game.deck.addAll(s.deck());
        game.faceUpRemoved.addAll(s.faceUp());
        game.faceDownRemoved = s.faceDown();
        game.round = s.round();
        game.currentIndex = s.currentIndex();
        game.roundOver = s.roundOver();
        game.matchOver = s.matchOver();
        game.log.add("Game loaded. Round " + game.round + ".");
        if (!game.roundOver) game.beginTurn();
        return game;
    }

    private static void checkCardCounts(GameSnapshot s) throws GameException {
        int[] counts = new int[CardFactory.HIGHEST_VALUE + 1];
        List<CharacterCard> all = new ArrayList<>(s.deck());
        all.addAll(s.faceUp());
        if (s.faceDown() != null) all.add(s.faceDown());
        for (Player p : s.players()) {
            all.addAll(p.getHand());
            all.addAll(p.getDiscards());
        }
        for (CharacterCard c : all) counts[c.getValue()]++;
        for (int v = CardFactory.LOWEST_VALUE; v <= CardFactory.HIGHEST_VALUE; v++) {
            if (counts[v] != CardFactory.copiesOf(v)) {
                throw new GameException("The card counts do not match the standard deck (card " + v + ").");
            }
        }
    }
}
