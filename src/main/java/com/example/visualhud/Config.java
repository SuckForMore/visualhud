package com.example.visualhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean targetHud = true;
    public boolean armorHud = true;
    public boolean aura = true;
    public boolean hitBox = true;
    public boolean hands = false;
    public boolean watermark = true;

    public int auraStyle = 0;
    public int auraColor = 0;
    public int auraTicks = 30;
    public int boxColor = 0;
    public int boxTicks = 20;

    public float handSide = 0f;
    public float handHeight = 0f;
    public float handDistance = 0f;
    public float handScale = 1f;

    // -1 = позиция по умолчанию
    public int armorX = -1, armorY = -1, targetX = -1, targetY = -1;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Config INSTANCE = new Config();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("visualhud.json");
    }

    public static void load() {
        try {
            if (Files.exists(file())) {
                Config loaded = GSON.fromJson(Files.readString(file()), Config.class);
                if (loaded != null) INSTANCE = loaded;
            }
        } catch (Exception e) {
            System.err.println("[VisualHud] не удалось прочитать конфиг: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(INSTANCE));
        } catch (Exception e) {
            System.err.println("[VisualHud] не удалось сохранить конфиг: " + e);
        }
    }

    public void resetHands() {
        handSide = handHeight = handDistance = 0f;
        handScale = 1f;
    }
}
