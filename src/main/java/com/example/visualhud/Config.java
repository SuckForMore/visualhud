package com.example.visualhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    // худ
    public boolean targetHud = true, armorHud = true, effectsHud = true, watermark = true;
    public int targetStyle = 0, armorStyle = 0, effectsStyle = 0, watermarkStyle = 0, watermarkFont = 0;
    public float targetScale = 1f, armorScale = 1f, effectsScale = 1f, watermarkScale = 1f;
    public String watermarkText = "ijdwthyou";
    public boolean wmTime = true, wmFps = true;
    public int accent = 0xB04CFF, hudAlpha = 176;
    // позиции (-1 = по умолчанию)
    public int targetX = -1, targetY = -1, armorX = -1, armorY = -1;
    public int effectsX = -1, effectsY = -1, wmX = -1, wmY = -1;

    // эффект удара
    public boolean aura = true, affectMobs = false;
    public int auraStyle = 0, auraColor1 = 0xB04CFF, auraColor2 = 0x35E0FF;
    public float auraSeconds = 1.5f, auraSize = 1f, auraSpeed = 1f, lineWidth = 3f;
    // выделение врага
    public boolean hitBox = true;
    public int boxStyle = 0, boxColor = 0xFFFFFF;
    public float boxSeconds = 1f;

    // руки и анимации
    public boolean hands = false;
    public float handSide = 0f, handHeight = 0f, handDistance = 0f, handScale = 1f;
    public int swingStyle = 0;
    public float swingSlow = 1f;

    // экран
    public boolean customFov = false, stretch = false, hideScoreboard = false;
    public int fov = 100, aspect = 0, windowPreset = 0;

    // разное
    public boolean streamer = false;
    public String fakeName = "Player";
    public boolean middlePearl = false;
    public int menuStyle = 0;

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
        swingStyle = 0;
        swingSlow = 1f;
    }

    public void resetPositions() {
        targetX = targetY = armorX = armorY = effectsX = effectsY = wmX = wmY = -1;
        targetScale = armorScale = effectsScale = watermarkScale = 1f;
    }
}
