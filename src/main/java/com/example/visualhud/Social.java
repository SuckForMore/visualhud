package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Музыка и Discord в отдельном потоке, чтобы игра не подвисала. */
public final class Social {
    public static volatile String track = "";
    public static volatile String discordStatus = "Выключен";

    private static final ScheduledExecutorService WORKER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "ijdwth-social");
        thread.setDaemon(true);
        return thread;
    });
    private static final long STARTED = System.currentTimeMillis() / 1000;
    private static DiscordIpc discord;
    private static String sent = "", appId = "";

    private Social() {}

    public static void start() {
        WORKER.scheduleWithFixedDelay(Social::update, 2, 5, TimeUnit.SECONDS);
    }

    public static void media(int key) {
        if (!Media.WINDOWS) {
            message("Управление музыкой работает только в Windows");
            return;
        }
        WORKER.execute(() -> guard(() -> {
            Media.key(key);
            message(key == Media.NEXT ? "⏭ Следующий трек" : key == Media.PREVIOUS ? "⏮ Предыдущий трек" : "⏯ Пауза / пуск");
        }));
    }

    public static void volume(float step) {
        if (!Media.WINDOWS) {
            message("Управление музыкой работает только в Windows");
            return;
        }
        WORKER.execute(() -> guard(() -> {
            int percent = Media.volume(step);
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
        try {
            track = c.musicHud || c.discord && c.discordMusic ? Media.nowPlaying() : "";
        } catch (Throwable e) {
            track = "";
        }
        try {
            String id = c.discordAppId.strip();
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
            String state = c.discordMusic && !track.isEmpty() ? "♫ " + track : "";
            if (state.length() > 120) state = state.substring(0, 120);
            if (!(details + state).equals(sent)) {
                discord.activity(details, state, STARTED);
                sent = details + state;
            }
            discordStatus = "Подключён";
        } catch (Throwable e) {
            discordStatus = "Нет связи с Discord";
            disconnect();
        }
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
