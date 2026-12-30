import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Random;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.control.VolumeControl;

public class SoundManager implements Runnable {
    // Флаг для сборки Lite-версии (скрипт ставит false и не кладёт .amr в JAR)
    public static final boolean ENABLE_SOUND = true;

    public static final int SND_CLICK   = 0;
    public static final int SND_STEP    = 1;
    public static final int SND_DIG     = 2;
    public static final int SND_PLACE   = 3;
    public static final int SND_BREAK   = 4;
    public static final int SND_HIT     = 5;
    public static final int SND_HURT    = 6;
    public static final int SND_PICKUP  = 7;
    public static final int SND_EAT     = 8;
    public static final int SND_CRAFT   = 9;
    public static final int SND_SPLASH  = 10;
    public static final int SND_SWIM    = 11;
    public static final int SND_CHICKEN = 12;
    public static final int SND_PIG     = 13;
    public static final int SND_ZOMBIE  = 14;
    public static final int SND_DOOR    = 15;
    public static final int SND_PORTAL  = 16;

    public static boolean enabled = true;
    public static int volume = 85;

    private static Player currentPlayer = null;
    private static final Random rng = new Random();
    private static long lastPlayTime = 0;

    // Таймеры и состояние звуков (полностью вырезаются в Lite при ENABLE_SOUND == false)
    private static long lastStepTime = 0L;
    private static long lastDigTime = 0L;
    private static long lastSwimTime = 0L;
    private static long lastMobAmbTime = 0L;
    private static boolean wasInLiquid = false;

    private static final Object lock = new Object();
    private static String pendingRes = null;
    private static long pendingStartMicros = 0;
    private static byte[] pendingMidi = null;
    private static boolean threadStarted = false;

    private static final byte[] MIDI_TEMPLATE = {
        0x4D, 0x54, 0x68, 0x64, 0x00, 0x00, 0x00, 0x06, 0x00, 0x00, 0x00, 0x01, 0x00, 0x60,
        0x4D, 0x54, 0x72, 0x6B, 0x00, 0x00, 0x00, 0x0F,
        0x00, (byte) 0xC0, 0x00,
        0x00, (byte) 0x90, 0x3C, 0x64,
        0x18,
        (byte) 0x80, 0x3C, 0x00,
        0x00, (byte) 0xFF, 0x2F, 0x00
    };

    // По 5 байт на звук: instrument (-1 = drum), baseNote, randRange, vel, ticks
    private static final byte[] SND_PROPS = {
        115, 76, 0,  80,  4, // CLICK
         -1, 39, 3,  45,  5, // STEP
         -1, 40, 4,  65,  5, // DIG
        115, 50, 4,  95,  8, // PLACE
         -1, 37, 5, 115, 11, // BREAK
         -1, 36, 0, 115,  9, // HIT
         81, 38, 3, 115, 14, // HURT
         13, 81, 4,  90,  6, // PICKUP
         -1, 42, 3,  85,  5, // EAT
         14, 72, 0,  95, 14, // CRAFT
        122, 58, 6,  95, 22, // SPLASH
        122, 48, 5,  55, 10, // SWIM
          0,  0, 0,   0,  0, // CHICKEN (AMR)
          0,  0, 0,   0,  0, // PIG (AMR)
          0,  0, 0,   0,  0, // ZOMBIE (AMR)
          0,  0, 0,   0,  0, // DOOR (AMR)
         88, 60, 0, 105, 90  // PORTAL
    };

    private static final String[] AMR_PATHS = {
        "/fx/chicken.amr", "/fx/pig.amr", "/fx/zombie.amr"
    };

    public static void resetState() {
        if (!ENABLE_SOUND) return;
        wasInLiquid = false;
    }

    public static void tickMove(boolean inLiquidNow, boolean inWater, boolean movedHoriz,
                                boolean onGround, boolean isFlying, boolean crouching, boolean jumpKey) {
        if (!ENABLE_SOUND) return;
        if (inLiquidNow && !wasInLiquid) play(SND_SPLASH);
        wasInLiquid = inLiquidNow;
        if (movedHoriz && onGround && !isFlying && !inLiquidNow) {
            long now = System.currentTimeMillis();
            if (now - lastStepTime >= (crouching ? 450L : 380L)) {
                lastStepTime = now;
                play(SND_STEP);
            }
        } else if (inWater && (movedHoriz || jumpKey)) {
            long now = System.currentTimeMillis();
            if (now - lastSwimTime >= 470L) {
                lastSwimTime = now;
                play(SND_SWIM);
            }
        }
    }

    public static void playDig() {
        if (!ENABLE_SOUND) return;
        long now = System.currentTimeMillis();
        if (now - lastDigTime >= 220L) {
            lastDigTime = now;
            play(SND_DIG);
        }
    }

    public static void playMobHit(int mobType) {
        if (!ENABLE_SOUND) return;
        if (mobType == Mob.TYPE_CHICKEN) play(SND_CHICKEN, 2);
        else if (mobType == Mob.TYPE_PIG) play(SND_PIG, 2);
        else if (mobType == Mob.TYPE_ZOMBIE) play(SND_ZOMBIE, 2);
        else play(SND_HIT);
    }

    public static void playZombieBurn(Random r) {
        if (!ENABLE_SOUND) return;
        if (r.nextInt(2) == 0) play(SND_ZOMBIE, 2);
    }

    public static void tickMobAmbient(int mobType, float distSq, Random r) {
        if (!ENABLE_SOUND) return;
        int snd = -1, chance = 0;
        if ((mobType == Mob.TYPE_CHICKEN || mobType == Mob.TYPE_PIG) && distSq <= 64f) {
            snd = (mobType == Mob.TYPE_CHICKEN) ? SND_CHICKEN : SND_PIG;
            chance = (mobType == Mob.TYPE_CHICKEN) ? 120 : 140;
        } else if (mobType == Mob.TYPE_ZOMBIE && distSq <= 81f) {
            snd = SND_ZOMBIE;
            chance = (distSq <= 25f) ? 75 : 130;
        }
        if (snd != -1 && r.nextInt(chance) == 0) {
            long now = System.currentTimeMillis();
            if (now - lastMobAmbTime >= 1500L) {
                lastMobAmbTime = now;
                play(snd);
            }
        }
    }

    public static void play(int soundId) {
        if (!ENABLE_SOUND) return;
        play(soundId, 0);
    }

    public static void play(int soundId, int pitchOffset) {
        if (!ENABLE_SOUND || !enabled || soundId < 0 || soundId > SND_PORTAL) return;

        long now = System.currentTimeMillis();
        if (now - lastPlayTime < 45 && soundId != SND_PORTAL) return;
        lastPlayTime = now;

        if (soundId >= SND_CHICKEN && soundId <= SND_DOOR) {
            boolean isDoor = (soundId == SND_DOOR);
            enqueue(AMR_PATHS[isDoor ? 0 : (soundId - SND_CHICKEN)], isDoor ? 200000L : 0L, null);
            return;
        }

        int off = soundId * 5;
        int inst = SND_PROPS[off];
        boolean isDrum = (inst < 0);
        int note = SND_PROPS[off + 1];
        int randRange = SND_PROPS[off + 2];
        if (randRange > 0) note += rng.nextInt(randRange);
        int vel = SND_PROPS[off + 3];
        int ticks = SND_PROPS[off + 4];

        if (!isDrum && pitchOffset != 0) note += pitchOffset;
        if (note < 1) note = 1;
        if (note > 127) note = 127;

        byte[] data = new byte[MIDI_TEMPLATE.length];
        System.arraycopy(MIDI_TEMPLATE, 0, data, 0, MIDI_TEMPLATE.length);

        int ch = isDrum ? 9 : 0;
        data[23] = (byte) (0xC0 | ch);
        data[24] = (byte) (isDrum ? 0 : (inst & 0x7F));
        data[26] = (byte) (0x90 | ch);
        data[27] = (byte) note;
        data[28] = (byte) vel;
        data[29] = (byte) ticks;
        data[30] = (byte) (0x80 | ch);
        data[31] = (byte) note;

        enqueue(null, 0, data);
    }

    private static void enqueue(String resPath, long startMicros, byte[] midiData) {
        synchronized (lock) {
            if (!threadStarted) {
                threadStarted = true;
                new Thread(new SoundManager()).start();
            }
            pendingRes = resPath;
            pendingStartMicros = startMicros;
            pendingMidi = midiData;
            lock.notify();
        }
    }

    public void run() {
        if (!ENABLE_SOUND) return;
        while (true) {
            String resToPlay;
            long startToPlay;
            byte[] midiToPlay;
            synchronized (lock) {
                while (pendingRes == null && pendingMidi == null) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                resToPlay = pendingRes;
                startToPlay = pendingStartMicros;
                midiToPlay = pendingMidi;
                pendingRes = null;
                pendingStartMicros = 0;
                pendingMidi = null;
            }
            playNow(resToPlay, startToPlay, midiToPlay);
        }
    }

    private static synchronized void playNow(String resPath, long startMicros, byte[] midiData) {
        stopPlayer();
        try {
            if (resPath != null) {
                InputStream is = SoundManager.class.getResourceAsStream(resPath);
                if (is == null) return;
                currentPlayer = Manager.createPlayer(is, "audio/amr");
            } else if (midiData != null) {
                currentPlayer = Manager.createPlayer(new ByteArrayInputStream(midiData), "audio/midi");
            } else {
                return;
            }

            currentPlayer.realize();
            if (startMicros > 0) {
                try {
                    currentPlayer.prefetch();
                    currentPlayer.setMediaTime(startMicros);
                } catch (Exception e) {
                }
            }

            VolumeControl vc = (VolumeControl) currentPlayer.getControl("VolumeControl");
            if (vc != null) vc.setLevel(volume);
            currentPlayer.start();
        } catch (Exception e) {
        }
    }

    private static synchronized void stopPlayer() {
        if (currentPlayer != null) {
            try {
                currentPlayer.stop();
                currentPlayer.close();
            } catch (Exception e) {
            }
            currentPlayer = null;
        }
    }

    public static void stop() {
        if (!ENABLE_SOUND) return;
        synchronized (lock) {
            pendingRes = null;
            pendingStartMicros = 0;
            pendingMidi = null;
        }
        stopPlayer();
    }
}
