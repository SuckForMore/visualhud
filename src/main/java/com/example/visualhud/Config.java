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

    public float markerSize = 1f;

    // pvp / pve
    public boolean keystrokes = false, infoHud = false, showCoords = true, showPing = true;
    public boolean counters = false, combo = false, warnings = false, zoom = false;
    public boolean wasd = true, cps = true, snap = true;
    public int zoomMode = 0, zoomSteps = 3;

    // мир
    public boolean fog = false, customTime = false, skyParticles = false;
    public int fogColor = 0x9070C0, weather = 0, skyShape = 0, skyColor = 0xFFFFFF;
    public float fogDistance = 48f, timeHours = 12f, skyRate = 30f, skyRadius = 10f, skySeconds = 4f, skySpeed = 1.2f, skySize = 1f;

    // косметика
    public boolean jumpCircle = false, trail = false, tracers = false, hatOthers = false;
    public boolean knife = false, knifeWeaponOnly = true;
    public int jumpStyle = 0, jumpColor = 0xB04CFF, trailStyle = 0, trailColor = 0x35E0FF, tracerColor = 0xFFD040;
    public int hat = 0, hatColor = 0xE0283C, myModel = 0, otherModel = 0, knifeType = 0, knifeColor = 0xB8BEC8;
    public float trailSeconds = 1.5f;
    public int jumpMode = 0, knifeFinish = 0, knifeColor2 = 0x7040FF;
    public float jumpSeconds = 1.1f, jumpRadius = 1.4f;

    // туман
    public int fogColorMode = 0, fogColor2 = 0x35E0FF;
    public float fogDensity = 0.85f, fogStart = 0.2f, fogSpeed = 1f;
    public boolean fogSky = true;

    // куски мира
    public boolean chunkAnim = false;
    public int chunkMode = 0;
    public float chunkSeconds = 0.8f, chunkDepth = 24f;

    // окно меню
    public boolean menuFloat = true;
    public int menuDX = 0, menuDY = 0;
    public float menuHeight = 220f;

    // музыка и Discord
    public boolean musicHud = false, discord = false, discordMusic = true;
    public String discordAppId = "", discordText = "Ijdwth DLC Minecraft 1.21.11";
    public int musicX = -1, musicY = -1;
    public float musicScale = 1f;
    public boolean musicPause = true, discordCover = true;
    public boolean autoSprint = false, fullbright = false, killMessage = false;
    public String killText = "GG, {name}!";
    public int killWhere = 0, modelQuality = 1;
    public java.util.List<Binds.Bind> binds = new java.util.ArrayList<>();

    /** Часы на обычных часах -> время суток в игре (0 тиков = 6 утра). */
    public long dayTime() {
        return (long) (((timeHours + 18) % 24) * 1000);
    }
    public float keysScale = 1f, infoScale = 1f, countScale = 1f, zoomFactor = 4f, crossSize = 1f;
    public int keysX = -1, keysY = -1, infoX = -1, infoY = -1, countX = -1, countY = -1;
    public int crosshair = 0, crossColor = 0x00FF88;

    // разное
    public int menuTheme = 1;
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
        keysX = keysY = infoX = infoY = countX = countY = -1;
        keysScale = infoScale = countScale = 1f;
        musicX = musicY = -1;
        musicScale = 1f;
    }
}
