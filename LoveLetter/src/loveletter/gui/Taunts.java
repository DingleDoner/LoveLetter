package loveletter.gui;

import java.util.Random;

/** Lines the computer players say. */
final class Taunts {
    static final String[] GLOAT = {"Gotcha!", "Too easy.", "Out you go!", "Did you see that coming?", "Better luck next time!"};
    static final String[] GROAN = {"Noooo!", "Not fair!", "I'll remember this\u2026", "Ouch!", "You got me!"};
    static final String[] SAFE = {"Can't touch me!", "Safe and sound.", "Try me now."};
    static final String[] THINK = {"Hmm\u2026", "Let me think\u2026", "Interesting\u2026", "Choices, choices\u2026"};
    static final String[] REPLY = {"Ha! Good one.", "Same to you!", "Bring it on!", "We'll see.", "Heh."};
    static final String[] PROTEST = {"Hey!", "Watch it!", "Rude!", "Seriously?!", "My hair!"};

    private Taunts() { }

    static String pick(String[] lines, Random random) {
        return lines[random.nextInt(lines.length)];
    }
}
