import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Random;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.control.VolumeControl;

public class SoundManager implements Runnable {
    // Флаг для сборки Lite-версии (скрипт ставит false и не кладёт .amr в JAR)
    public static final boolean ENABLE_SOUND = true;

    // ID звуковых эффектов
    public static final int SND_CLICK   = 0;  // [MIDI] Клик в меню / хотбар
    public static final int SND_STEP    = 1;  // [MIDI] Шаг игрока
    public static final int SND_DIG     = 2;  // [MIDI] Процесс копания
    public static final int SND_PLACE   = 3;  // [MIDI] Установка блока
    public static final int SND_BREAK   = 4;  // [MIDI] Блок сломан
    public static final int SND_HIT     = 5;  // [MIDI] Удар по мобу
    public static final int SND_HURT    = 6;  // [MIDI] Урон игроку / падение
    public static final int SND_PICKUP  = 7;  // [MIDI] Подбор предмета / опыт
    public static final int SND_EAT     = 8;  // [MIDI] Еда
    public static final int SND_CRAFT   = 9;  // [MIDI] Крафт / верстак / печь
    public static final int SND_SPLASH  = 10; // [MIDI] Прыжок в воду / лаву
    public static final int SND_SWIM    = 11; // [MIDI] Гребок при плавании
    public static final int SND_CHICKEN = 12; // [AMR] Курица (/fx/chicken.amr)
    public static final int SND_PIG     = 13; // [AMR] Свинья (/fx/pig.amr)
    public static final int SND_ZOMBIE  = 14; // [AMR] Зомби (/fx/zonbie.amr)
    public static final int SND_DOOR    = 15; // [AMR] Дверь / люк (/fx/chicken.amr с 0.2 сек)
    public static final int SND_PORTAL  = 16; // [MIDI] Портал / победа / смерть

    public static boolean enabled = true;
    public static int volume = 85; // Громкость 0..100

    private static Player currentPlayer = null;
    private static final Random rng = new Random();
    private static long lastPlayTime = 0;

    // Очередь фонового потока (чтобы не фризить кадры на Nokia S40)
    private static final Object lock = new Object();
    private static String pendingRes = null;
    private static long pendingStartMicros = 0;
    private static byte[] pendingMidi = null;
    private static boolean threadStarted = false;

    // Шаблон 1-нотного MIDI (37 байт): MThd (14) + MTrk (23, payload 15 = 0x0F)
    private static final byte[] MIDI_TEMPLATE = {
        0x4D, 0x54, 0x68, 0x64, 0x00, 0x00, 0x00, 0x06, 0x00, 0x00, 0x00, 0x01, 0x00, 0x60,
        0x4D, 0x54, 0x72, 0x6B, 0x00, 0x00, 0x00, 0x0F,
        0x00, (byte) 0xC0, 0x00,
        0x00, (byte) 0x90, 0x3C, 0x64,
        0x18,
        (byte) 0x80, 0x3C, 0x00,
        0x00, (byte) 0xFF, 0x2F, 0x00
    };

    public static void play(int soundId) {
        if (!ENABLE_SOUND) return;
        play(soundId, 0);
    }

    public static void play(int soundId, int pitchOffset) {
        if (!ENABLE_SOUND || !enabled) return;

        long now = System.currentTimeMillis();
        if (now - lastPlayTime < 45 && soundId != SND_PORTAL) return;
        lastPlayTime = now;

        // 1. Звуки из папки /fx/ (.amr)
        String amrPath = null;
        long startMicros = 0;
        switch (soundId) {
            case SND_CHICKEN: amrPath = "/fx/chicken.amr"; break;
            case SND_PIG:     amrPath = "/fx/pig.amr"; break;
            case SND_ZOMBIE:  amrPath = "/fx/zonbie.amr"; break;
            case SND_DOOR:
                amrPath = "/fx/chicken.amr";
                startMicros = 200000L; // Старт с 0.2 секунды (200 000 мкс)
                break;
        }

        if (amrPath != null) {
            enqueue(amrPath, startMicros, null);
            return;
        }

        // 2. Остальные эффекты через лёгкий MIDI в памяти
        boolean isDrum = false;
        int instrument = 0;
        int note = 60;
        int vel = 100;
        int ticks = 8;

        switch (soundId) {
            case SND_CLICK:
                instrument = 115; // Woodblock
                note = 76;
                vel = 80;
                ticks = 4;
                break;
            case SND_STEP:
                isDrum = true;
                note = 39 + rng.nextInt(3);
                vel = 45;
                ticks = 5;
                break;
            case SND_DIG:
                isDrum = true;
                note = 40 + rng.nextInt(4);
                vel = 65;
                ticks = 5;
                break;
            case SND_PLACE:
                instrument = 115;
                note = 52 + rng.nextInt(4) - 2;
                vel = 95;
                ticks = 8;
                break;
            case SND_BREAK:
                isDrum = true;
                note = 37 + rng.nextInt(5);
                vel = 115;
                ticks = 11;
                break;
            case SND_HIT:
                isDrum = true;
                note = 36;
                vel = 115;
                ticks = 9;
                break;
            case SND_HURT:
                instrument = 81;
                note = 38 + rng.nextInt(3);
                vel = 115;
                ticks = 14;
                break;
            case SND_PICKUP:
                instrument = 13;
                note = 81 + rng.nextInt(4);
                vel = 90;
                ticks = 6;
                break;
            case SND_EAT:
                isDrum = true;
                note = 42 + rng.nextInt(3);
                vel = 85;
                ticks = 5;
                break;
            case SND_CRAFT:
                instrument = 14;
                note = 72;
                vel = 95;
                ticks = 14;
                break;
            case SND_SPLASH:
                instrument = 122;
                note = 58 + rng.nextInt(6);
                vel = 95;
                ticks = 22;
                break;
            case SND_SWIM:
                instrument = 122;
                note = 48 + rng.nextInt(5);
                vel = 55;
                ticks = 10;
                break;
            case SND_PORTAL:
                instrument = 88;
                note = 60;
                vel = 105;
                ticks = 90;
                break;
            default:
                return;
        }

        if (!isDrum && pitchOffset != 0) note += pitchOffset;
        if (note < 1) note = 1;
        if (note > 127) note = 127;

        byte[] data = new byte[MIDI_TEMPLATE.length];
        System.arraycopy(MIDI_TEMPLATE, 0, data, 0, MIDI_TEMPLATE.length);

        int ch = isDrum ? 9 : 0;
        data[23] = (byte) (0xC0 | ch);
        data[24] = (byte) (instrument & 0x7F);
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
        while (ENABLE_SOUND) {
            String resToPlay = null;
            long startToPlay = 0;
            byte[] midiToPlay = null;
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
            if (vc != null) {
                vc.setLevel(volume);
            }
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
