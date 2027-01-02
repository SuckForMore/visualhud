package com.example.visualhud;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;

/** Текущий трек из системного медиаплеера Windows (через встроенный PowerShell). Не зависит от Minecraft. */
public final class NowPlaying {
    public record Track(String title, String artist, boolean playing, int position, int length, String cover,
                        long at) {
        public String text() {
            return artist.isEmpty() ? title : artist + " — " + title;
        }

        /** Позиция с учётом времени, прошедшего после последнего обновления. */
        public double seconds() {
            double s = position + (playing ? (System.currentTimeMillis() - at) / 1000.0 : 0);
            return length > 0 ? Math.min(s, length) : s;
        }
    }

    private static volatile Track current;
    private static Process process;

    private NowPlaying() {}

    public static Track get() {
        return current;
    }

    /** Для проверок без Windows. */
    public static void set(Track track) {
        current = track;
    }

    public static boolean running() {
        return process != null && process.isAlive();
    }

    public static synchronized void start(String match) throws IOException {
        if (running()) return;
        Path dir = Files.createTempDirectory("ijdwth");
        Path script = dir.resolve("nowplaying.ps1");
        try (InputStream in = NowPlaying.class.getResourceAsStream("/ijdwth/nowplaying.ps1")) {
            if (in == null) throw new IOException("нет скрипта");
            byte[] bytes = in.readAllBytes();
            byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
            Files.write(script, bom);
            Files.write(script, bytes, java.nio.file.StandardOpenOption.APPEND);
        }
        ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                "-ExecutionPolicy", "Bypass", "-File", script.toString(), "-dir", dir.toString(),
                "-parent", Long.toString(ProcessHandle.current().pid()), "-match", match);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        process = builder.start();
        Process started = process;
        Thread reader = new Thread(() -> {
            try (BufferedReader lines = new BufferedReader(
                    new InputStreamReader(started.getInputStream(), StandardCharsets.UTF_8))) {
                for (String line = lines.readLine(); line != null; line = lines.readLine()) current = parse(line);
            } catch (IOException ignored) {
            }
            current = null;
        }, "ijdwth-nowplaying");
        reader.setDaemon(true);
        reader.start();
    }

    public static synchronized void stop() {
        if (process != null) process.destroy();
        process = null;
        current = null;
    }

    private static String decode(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }

    static Track parse(String line) {
        String[] p = line.split("\t", -1);
        if (p.length < 7 || !p[0].equals("track")) return null;
        try {
            String title = decode(p[1]);
            if (title.isBlank()) return null;
            return new Track(title, decode(p[2]), p[3].equals("1"), Integer.parseInt(p[4]), Integer.parseInt(p[5]),
                    decode(p[6]), System.currentTimeMillis());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
