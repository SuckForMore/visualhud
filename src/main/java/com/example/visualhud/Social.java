package com.example.visualhud;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Музыка и Discord в отдельном потоке, чтобы игра не подвисала. */
public final class Social {
    /** Общий Application ID мода: если он задан, игрокам ничего вводить не нужно. */
    public static final String DEFAULT_APP_ID = "1588932648116551773";

    public static volatile String discordStatus = "Выключен";
    /** Громкость плеера в процентах, -1 если ещё неизвестна. */
    public static volatile int volumeLevel = -1;
    private static volatile int volumeWanted = -1;

    private static final ScheduledExecutorService WORKER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "ijdwth-social");
        thread.setDaemon(true);
        return thread;
    });
    private static final long STARTED = System.currentTimeMillis() / 1000;
    private static final Map<String, String> COVERS = new HashMap<>();
    private static DiscordIpc discord;
    private static String sent = "", appId = "";

    private Social() {}

    public static void start() {
        WORKER.scheduleWithFixedDelay(Social::update, 2, 3, TimeUnit.SECONDS);
    }

    public static void stop() {
        NowPlaying.stop();
    }

    public static void media(int key) {
        if (!Media.WINDOWS) {
            message("Управление музыкой работает только в Windows");
            return;
        }
        WORKER.execute(() -> guard(() -> Media.key(key)));
    }

    /** Ползунок: запоминаем желаемое значение, в поток уходит только последнее. */
    public static void setVolume(int percent) {
        volumeLevel = volumeWanted = Math.max(0, Math.min(100, percent));
        if (!Media.WINDOWS) return;
        WORKER.execute(() -> guard(() -> {
            int wanted = volumeWanted;
            volumeWanted = -1;
            if (wanted >= 0 && Media.setVolume(wanted / 100f) < 0) message("Плеер не найден");
        }));
    }

    public static void volume(float step) {
        if (!Media.WINDOWS) {
            message("Управление музыкой работает только в Windows");
            return;
        }
        WORKER.execute(() -> guard(() -> {
            int percent = Media.volume(step);
            if (percent >= 0) volumeLevel = percent;
            message(percent < 0 ? "Плеер не найден: запусти Spotify или BetterSoundCloud" : "Громкость плеера: " + percent + "%");
        }));
    }

    private static void guard(Runnable action) {
        try {
            action.run();
        } catch (Throwable e) {
            message("Ошибка плеера: " + e.getMessage());
        }
    }

    private static void message(String text) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {
            if (client.player != null) client.player.sendMessage(Text.literal(text), true);
        });
    }

    private static void update() {
        Config c = Config.INSTANCE;
        boolean wanted = c.musicHud || c.musicPause || c.discord && c.discordMusic;
        try {
            if (Media.WINDOWS) {
                if (wanted) NowPlaying.start("spotify|soundcloud");
                else if (NowPlaying.running()) NowPlaying.stop();
                if (wanted && volumeWanted < 0) {
                    int percent = Media.volume(0);
                    if (percent >= 0) volumeLevel = percent;
                }
            }
        } catch (Throwable ignored) {
            // без PowerShell просто не будет трека
        }
        try {
            String id = DEFAULT_APP_ID.isEmpty() ? c.discordAppId.strip() : DEFAULT_APP_ID;
            if (!c.discord || id.isEmpty() || !id.equals(appId)) disconnect();
            appId = id;
            if (!c.discord) {
                discordStatus = "Выключен";
                return;
            }
            if (id.isEmpty()) {
                discordStatus = "Нужен Application ID";
                return;
            }
            if (discord == null) discord = new DiscordIpc(id);
            String details = c.discordText.length() < 2 ? "Minecraft" : c.discordText;
            var track = NowPlaying.get();
            String state = "", image = "";
            if (c.discordMusic && track != null && track.playing()) {
                state = "♫ " + track.text();
                if (state.length() > 120) state = state.substring(0, 120);
                if (c.discordCover) image = coverUrl(track);
            }
            String key = details + state + image;
            if (!key.equals(sent)) {
                discord.activity(details, state, STARTED, image);
                sent = key;
            }
            discordStatus = "Подключён";
        } catch (Throwable e) {
            discordStatus = "Нет связи с Discord";
            disconnect();
        }
    }

    /** Discord берёт картинку только по ссылке, поэтому ищем обложку трека в каталоге iTunes. */
    private static String coverUrl(NowPlaying.Track track) {
        return COVERS.computeIfAbsent(track.text(), key -> {
            try {
                String term = URLEncoder.encode(track.artist() + " " + track.title(), StandardCharsets.UTF_8);
                HttpRequest request = HttpRequest.newBuilder(URI.create(
                        "https://itunes.apple.com/search?media=music&entity=song&limit=5&term=" + term))
                        .timeout(Duration.ofSeconds(4)).build();
                String body = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()
                        .send(request, HttpResponse.BodyHandlers.ofString()).body();
                for (var element : JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("results")) {
                    JsonObject song = element.getAsJsonObject();
                    // чужую обложку лучше не ставить
                    if (similar(song.get("trackName").getAsString(), track.title())) {
                        return song.get("artworkUrl100").getAsString().replace("100x100", "512x512");
                    }
                }
            } catch (Exception ignored) {
            }
            return "";
        });
    }

    private static boolean similar(String a, String b) {
        String x = a.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", ""), y = b.toLowerCase().replaceAll("[^\\p{L}\\p{N}]", "");
        return !x.isEmpty() && !y.isEmpty() && (x.contains(y) || y.contains(x));
    }

    private static void disconnect() {
        sent = "";
        if (discord == null) return;
        try {
            discord.close();
        } catch (Exception ignored) {
        }
        discord = null;
    }
}
