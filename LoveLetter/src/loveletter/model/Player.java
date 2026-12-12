package loveletter.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A participant. State is private; changes go through validated methods. */
public class Player {
    public static final int MAX_HAND_SIZE = 2;

    private final String name;
    private final PlayerKind kind;
    private int tokens;
    private final List<CharacterCard> hand = new ArrayList<>();
    private final List<CharacterCard> discards = new ArrayList<>();
    private boolean eliminated;
    private boolean protectedByHandmaid;

    public Player(String name) {
        this(name, PlayerKind.HUMAN);
    }

    public Player(String name, PlayerKind kind) {
        this(name, kind, 0, List.of(), List.of(), false, false);
    }

    /** Convenience constructor for a human player with a given state. */
    public Player(String name, int tokens, List<CharacterCard> hand, List<CharacterCard> discards,
                  boolean eliminated, boolean protectedByHandmaid) {
        this(name, PlayerKind.HUMAN, tokens, hand, discards, eliminated, protectedByHandmaid);
    }

    /** Full constructor, used when restoring a saved game. */
    public Player(String name, PlayerKind kind, int tokens, List<CharacterCard> hand,
                  List<CharacterCard> discards, boolean eliminated, boolean protectedByHandmaid) {
        if (kind == null) throw new IllegalArgumentException("Player kind must not be null.");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Player name must not be empty.");
        if (tokens < 0) throw new IllegalArgumentException("Tokens must not be negative.");
        if (hand.size() > MAX_HAND_SIZE) throw new IllegalArgumentException("A hand holds at most 2 cards.");
        this.name = name.trim();
        this.kind = kind;
        this.tokens = tokens;
        this.hand.addAll(hand);
        this.discards.addAll(discards);
        this.eliminated = eliminated;
        this.protectedByHandmaid = protectedByHandmaid;
    }

    public String getName() { return name; }
    public PlayerKind getKind() { return kind; }
    public int getTokens() { return tokens; }
    public boolean isEliminated() { return eliminated; }
    public boolean isProtected() { return protectedByHandmaid; }
    public List<CharacterCard> getHand() { return Collections.unmodifiableList(hand); }
    public List<CharacterCard> getDiscards() { return Collections.unmodifiableList(discards); }

    public int getHandValue() { return hand.isEmpty() ? 0 : hand.get(0).getValue(); }

    public int getDiscardSum() { return discards.stream().mapToInt(CharacterCard::getValue).sum(); }

    public void receive(CharacterCard card) {
        if (hand.size() >= MAX_HAND_SIZE) throw new IllegalStateException(name + " already holds two cards.");
        hand.add(card);
    }

    /** Moves a card from the hand to the public discard pile. */
    public void playFromHand(CharacterCard card) {
        if (!hand.remove(card)) throw new IllegalArgumentException("The card is not in " + name + "'s hand.");
        discards.add(card);
    }

    /** Discards the whole hand (Prince effect) and returns the discarded card. */
    public CharacterCard discardHand() {
        if (hand.isEmpty()) throw new IllegalStateException(name + " has no card to discard.");
        CharacterCard card = hand.remove(0);
        discards.add(card);
        return card;
    }

    public void eliminate() {
        discards.addAll(hand);
        hand.clear();
        eliminated = true;
        protectedByHandmaid = false;
    }

    public void swapHandWith(Player other) {
        List<CharacterCard> mine = new ArrayList<>(hand);
        hand.clear();
        hand.addAll(other.hand);
        other.hand.clear();
        other.hand.addAll(mine);
    }

    public void setProtected(boolean value) { protectedByHandmaid = value; }

    public void addToken() { tokens++; }

    public void resetForRound() {
        hand.clear();
        discards.clear();
        eliminated = false;
        protectedByHandmaid = false;
    }

    @Override public String toString() { return name; }
}
