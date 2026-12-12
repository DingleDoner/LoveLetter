package loveletter.gui;

import java.io.ByteArrayOutputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

/**
 * Sound effects generated in code (no audio files needed). If the computer has no audio output
 * the sounds are silently skipped.
 */
public final class Sfx {
    public enum Sound { CLICK, CARD, FLIP, WHOOSH, SPLAT, OUT, PING, WIN }

    private static final float RATE = 22050f;
    private static final Map<Sound, byte[]> CACHE = new EnumMap<>(Sound.class);
    private static volatile boolean muted;
    private static volatile boolean unavailable;

    private Sfx() { }

    public static boolean isMuted() { return muted; }

    public static void setMuted(boolean value) { muted = value; }

    /** Plays a sound in the background. Never throws. */
    public static void play(Sound sound) {
        if (muted || unavailable) return;
        byte[] data;
        synchronized (CACHE) {
            data = CACHE.computeIfAbsent(sound, Sfx::synthesize);
        }
        Thread thread = new Thread(() -> playBytes(data), "sfx");
        thread.setDaemon(true);
        thread.start();
    }

    private static void playBytes(byte[] data) {
        try {
            AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);
            Clip clip = AudioSystem.getClip();
            clip.open(format, data, 0, data.length);
            clip.addLineListener(e -> {
                if (e.getType() == LineEvent.Type.STOP) clip.close();
            });
            clip.start();
        } catch (Exception e) {
            unavailable = true; // no sound card, headless machine, or the device is busy
        }
    }

    private static byte[] synthesize(Sound sound) {
        return switch (sound) {
            case CLICK -> tone(1100, 700, 40, 0.22, 0.1);
            case CARD -> tone(520, 240, 80, 0.35, 0.35);
            case FLIP -> tone(350, 950, 110, 0.28, 0.05);
            case WHOOSH -> tone(250, 1400, 260, 0.2, 0.55);
            case SPLAT -> tone(180, 60, 240, 0.5, 0.85);
            case OUT -> tone(520, 140, 430, 0.33, 0.1);
            case PING -> concat(tone(880, 880, 90, 0.25, 0), tone(1320, 1320, 150, 0.25, 0));
            case WIN -> concat(tone(523, 523, 130, 0.3, 0), tone(659, 659, 130, 0.3, 0),
                    tone(784, 784, 130, 0.3, 0), tone(1046, 1046, 380, 0.3, 0));
        };
    }

    /** A short sound that glides from one pitch to another, mixed with some noise, fading out. */
    private static byte[] tone(double startHz, double endHz, int ms, double volume, double noise) {
        int n = (int) (RATE * ms / 1000);
        byte[] out = new byte[n * 2];
        Random random = new Random(7);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            phase += 2 * Math.PI * (startHz + (endHz - startHz) * t) / RATE;
            double envelope = Math.min(1, i / (RATE * 0.004)) * Math.pow(1 - t, 1.6);
            double value = (Math.sin(phase) * (1 - noise) + (random.nextDouble() * 2 - 1) * noise) * envelope * volume;
            short sample = (short) (value * 32767);
            out[2 * i] = (byte) sample;
            out[2 * i + 1] = (byte) (sample >> 8);
        }
        return out;
    }

    private static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        for (byte[] part : parts) stream.write(part, 0, part.length);
        return stream.toByteArray();
    }
}
