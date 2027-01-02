package com.example.visualhud;

import com.sun.jna.Function;
import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

import java.util.List;
import java.util.UUID;

/**
 * Управление плеером в Windows: медиаклавиши, название трека из заголовка окна
 * и громкость именно плеера в микшере Windows. Не зависит от Minecraft.
 */
public final class Media {
    public static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase().startsWith("win");
    public static final int PLAY = 0xB3, NEXT = 0xB0, PREVIOUS = 0xB1;
    private static final List<String> PLAYERS = List.of("spotify.exe", "bettersoundcloud.exe", "soundcloud.exe",
            "soundcloud-rpc.exe");

    private interface User32 extends StdCallLibrary {
        void keybd_event(byte key, byte scan, int flags, Pointer extra);

        boolean EnumWindows(WindowProc callback, Pointer data);

        int GetWindowTextW(Pointer window, char[] text, int max);

        int GetWindowThreadProcessId(Pointer window, IntByReference pid);

        boolean IsWindowVisible(Pointer window);

        interface WindowProc extends StdCallCallback {
            boolean callback(Pointer window, Pointer data);
        }
    }

    private interface Ole32 extends Library {
        int CoInitializeEx(Pointer reserved, int flags);

        int CoCreateInstance(Pointer clsid, Pointer outer, int context, Pointer iid, PointerByReference out);
    }

    private static User32 user32;

    private Media() {}

    private static User32 user32() {
        if (user32 == null) user32 = Native.load("user32", User32.class);
        return user32;
    }

    public static void key(int code) {
        if (!WINDOWS) return;
        user32().keybd_event((byte) code, (byte) 0, 1, null);
        user32().keybd_event((byte) code, (byte) 0, 3, null);
    }

    private static String processName(int pid) {
        String path = ProcessHandle.of(pid).flatMap(p -> p.info().command()).orElse("");
        return path.substring(path.lastIndexOf('\\') + 1).toLowerCase();
    }

    /** Название играющего трека или пустая строка. */
    public static String nowPlaying() {
        if (!WINDOWS) return "";
        String[] found = {""};
        user32().EnumWindows((window, data) -> {
            if (!user32().IsWindowVisible(window)) return true;
            IntByReference pid = new IntByReference();
            user32().GetWindowThreadProcessId(window, pid);
            String process = processName(pid.getValue());
            if (!PLAYERS.contains(process)) return true;
            char[] buffer = new char[256];
            int length = user32().GetWindowTextW(window, buffer, buffer.length);
            String title = track(process, new String(buffer, 0, Math.max(0, length)));
            if (title.isEmpty()) return true;
            found[0] = title;
            return false;
        }, null);
        return found[0];
    }

    /** Отсеивает заголовки, которые не являются названием трека. */
    static String track(String process, String title) {
        String t = title.strip();
        // Spotify пишет «Исполнитель - Трек» только пока музыка играет
        if (process.startsWith("spotify")) return t.contains(" - ") ? t : "";
        String lower = t.toLowerCase();
        if (lower.isEmpty() || lower.startsWith("bettersoundcloud") || lower.startsWith("soundcloud")
                || lower.startsWith("stream ") || lower.startsWith("discover") || lower.startsWith("your library")) {
            return "";
        }
        return t;
    }

    private static Pointer guid(String text) {
        UUID id = UUID.fromString(text);
        long high = id.getMostSignificantBits(), low = id.getLeastSignificantBits();
        Memory memory = new Memory(16);
        memory.setInt(0, (int) (high >>> 32));
        memory.setShort(4, (short) (high >>> 16));
        memory.setShort(6, (short) high);
        for (int i = 0; i < 8; i++) memory.setByte(8 + i, (byte) (low >>> (56 - 8 * i)));
        return memory;
    }

    /** Вызов метода COM по номеру в таблице виртуальных функций. */
    private static int call(Pointer object, int index, Object... args) {
        Pointer method = object.getPointer(0).getPointer((long) index * Native.POINTER_SIZE);
        Object[] all = new Object[args.length + 1];
        all[0] = object;
        System.arraycopy(args, 0, all, 1, args.length);
        return Function.getFunction(method, Function.ALT_CONVENTION).invokeInt(all);
    }

    private static void release(Pointer object) {
        if (object != null) call(object, 2);
    }

    private static Pointer query(Pointer object, String iid) {
        PointerByReference out = new PointerByReference();
        return call(object, 0, guid(iid), out) == 0 ? out.getValue() : null;
    }

    /**
     * Меняет громкость плеера на step (например 0.1 или -0.1).
     * Возвращает новую громкость в процентах или -1, если плеер не найден.
     */
    public static int volume(float step) {
        return level(value -> value + step, step != 0);
    }

    /** Ставит громкость плеера (0..1). */
    public static int setVolume(float target) {
        return level(value -> target, true);
    }

    private static int level(java.util.function.UnaryOperator<Float> change, boolean write) {
        if (!WINDOWS) return -1;
        Ole32 ole32 = Native.load("ole32", Ole32.class);
        ole32.CoInitializeEx(null, 0);
        Pointer enumerator = null, device = null, manager = null, sessions = null;
        int result = -1;
        try {
            PointerByReference out = new PointerByReference();
            if (ole32.CoCreateInstance(guid("BCDE0395-E52F-467C-8E3D-C4579291692E"), null, 23,
                    guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), out) != 0) return -1;
            enumerator = out.getValue();
            if (call(enumerator, 4, 0, 1, out) != 0) return -1; // устройство вывода по умолчанию
            device = out.getValue();
            if (call(device, 3, guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), 23, null, out) != 0) return -1;
            manager = out.getValue();
            if (call(manager, 5, out) != 0) return -1;
            sessions = out.getValue();
            IntByReference count = new IntByReference();
            if (call(sessions, 3, count) != 0) return -1;
            for (int i = 0; i < count.getValue(); i++) {
                if (call(sessions, 4, i, out) != 0) continue;
                Pointer control = out.getValue();
                Pointer control2 = query(control, "bfb7ff88-7239-4fc9-8fa2-07c950be9c6d");
                IntByReference pid = new IntByReference();
                if (control2 != null && call(control2, 14, pid) >= 0 && PLAYERS.contains(processName(pid.getValue()))) {
                    Pointer volume = query(control, "87CE5498-68D6-44E5-9215-6DA47EF883D8");
                    if (volume != null) {
                        Memory level = new Memory(4);
                        if (call(volume, 4, level) == 0) {
                            float value = level.getFloat(0);
                            if (write) {
                                value = Math.max(0, Math.min(1, change.apply(value)));
                                call(volume, 3, value, null);
                            }
                            result = Math.round(value * 100);
                        }
                        release(volume);
                    }
                }
                release(control2);
                release(control);
            }
            return result;
        } finally {
            release(sessions);
            release(manager);
            release(device);
            release(enumerator);
        }
    }
}
