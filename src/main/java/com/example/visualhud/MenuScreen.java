package com.example.visualhud;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    public static final String[] MENU_STYLES = {"Боковая", "Вкладки", "Шторка"};
    public static final String[] TABS = {"Combat", "PvE", "HUD", "Visual", "World", "Misc", "Theme"};
    public static final String[] WEATHER = {"Как на сервере", "Ясно", "Дождь", "Снег"};
    public static final String[] CROSSHAIRS = {"Обычный", "Точка", "Крест", "Круг", "Уголок"};
    public static final String[] SWINGS = {"Обычный", "Вращение", "Рубящий", "Выпад", "Вниз", "Оборот"};
    public static final String[] ASPECTS = {"4:3", "5:4", "16:10", "1:1", "21:9"};
    public static final float[] ASPECT_VALUES = {4f / 3, 5f / 4, 16f / 10, 1f, 21f / 9};
    private static final int[][] WINDOWS = {{1280, 720}, {1600, 900}, {1920, 1080}, {1024, 768}, {1280, 960}};
    /** Вкладки сбоку: заголовок плюс 7 строк по 20 и отступ. */
    private static final int MIN_HEIGHT = 170;
    private static final int ROW = 18, WHEEL = 40, OPTION = 14;
    public static int tab = 0;

    private enum Kind { HEADER, TOGGLE, SLIDER, DROPDOWN, COLOR, TEXT, BUTTON }

    private static final class Item {
        Kind kind;
        String label;
        Supplier<String> value;
        Runnable action;
        String[] options;
        Supplier<Integer> getI;
        Consumer<Integer> setI;
        float min, max, inc;
        Supplier<Float> getF;
        Consumer<Float> setF;
        Supplier<Integer> getC;
        Consumer<Integer> setC;
        Supplier<String> getS;
        Consumer<String> setS;
        BooleanSupplier on;
    }

    private int scroll, dropScroll, dropAnchor;
    private Item dropdown;
    private int dragHud = -1, grabX, grabY;
    private Item dragSlider, editing, picking;
    private boolean dragWheel, dragValue, binding, dragMenu;
    private double lastClickY;
    private int guideX = -1, guideY = -1;
    private float hue, sat, val;

    public MenuScreen() {
        super(Text.literal("Ijdwth"));
        Theme.reload();
    }

    // ===== Содержимое вкладок =====
    private static List<Item> items;

    private static Item add(Kind kind, String label) {
        Item i = new Item();
        i.kind = kind;
        i.label = label;
        items.add(i);
        return i;
    }

    private static void header(String label) {
        add(Kind.HEADER, label);
    }

    private static void toggle(String label, BooleanSupplier get, Runnable flip) {
        Item i = add(Kind.TOGGLE, label);
        i.on = get;
        i.action = flip;
    }

    private static void slider(String label, float min, float max, float inc, Supplier<Float> get, Consumer<Float> set) {
        Item i = add(Kind.SLIDER, label);
        i.min = min;
        i.max = max;
        i.inc = inc;
        i.getF = get;
        i.setF = set;
    }

    private static void cycle(String label, String[] names, Supplier<Integer> get, Consumer<Integer> set) {
        Item i = add(Kind.DROPDOWN, label);
        i.options = names;
        i.getI = get;
        i.setI = set;
    }

    private static void color(String label, Supplier<Integer> get, Consumer<Integer> set) {
        Item i = add(Kind.COLOR, label);
        i.getC = get;
        i.setC = set;
    }

    private static void text(String label, Supplier<String> get, Consumer<String> set) {
        Item i = add(Kind.TEXT, label);
        i.getS = get;
        i.setS = set;
    }

    private static void button(String label, Supplier<String> value, Runnable action) {
        Item i = add(Kind.BUTTON, label);
        i.value = value;
        i.action = action;
    }

    private List<Item> build() {
        Config c = Config.INSTANCE;
        items = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                header("Таргет худ");
                toggle("Включён", () -> c.targetHud, () -> c.targetHud = !c.targetHud);
                cycle("Вид", Hud.TARGET_STYLES, () -> c.targetStyle, v -> c.targetStyle = v);
                slider("Размер", 0.5f, 2.5f, 0.05f, () -> c.targetScale, v -> c.targetScale = v);
                header("Эффект при ударе");
                toggle("Эффект", () -> c.aura, () -> c.aura = !c.aura);
                cycle("Тип", Effects.STYLES, () -> c.auraStyle, v -> c.auraStyle = v);
                color("Цвет 1", () -> c.auraColor1, v -> c.auraColor1 = v);
                color("Цвет 2", () -> c.auraColor2, v -> c.auraColor2 = v);
                slider("Секунды", 0.5f, 5f, 0.1f, () -> c.auraSeconds, v -> c.auraSeconds = v);
                slider("Размер эффекта", 0.5f, 2f, 0.05f, () -> c.auraSize, v -> c.auraSize = v);
                slider("Скорость", 0.2f, 3f, 0.1f, () -> c.auraSpeed, v -> c.auraSpeed = v);
                slider("Толщина линий", 1f, 8f, 0.5f, () -> c.lineWidth, v -> c.lineWidth = v);
                header("Метка на враге");
                toggle("Метка", () -> c.hitBox, () -> c.hitBox = !c.hitBox);
                cycle("Вид метки", Effects.BOXES, () -> c.boxStyle, v -> c.boxStyle = v);
                color("Цвет метки", () -> c.boxColor, v -> c.boxColor = v);
                slider("Время метки", 0.5f, 5f, 0.1f, () -> c.boxSeconds, v -> c.boxSeconds = v);
                slider("Размер значка", 0.5f, 2f, 0.05f, () -> c.markerSize, v -> c.markerSize = v);
                header("Бой");
                toggle("Серия ударов", () -> c.combo, () -> c.combo = !c.combo);
                toggle("Перл на колёсико", () -> c.middlePearl, () -> c.middlePearl = !c.middlePearl);
                header("Прицел");
                cycle("Форма", CROSSHAIRS, () -> c.crosshair, v -> c.crosshair = v);
                color("Цвет прицела", () -> c.crossColor, v -> c.crossColor = v);
                slider("Размер прицела", 0.5f, 3f, 0.1f, () -> c.crossSize, v -> c.crossSize = v);
            }
            case 1 -> {
                header("Мобы");
                toggle("Эффекты и худ на мобах", () -> c.affectMobs, () -> c.affectMobs = !c.affectMobs);
                header("Выживание");
                toggle("Предупреждения", () -> c.warnings, () -> c.warnings = !c.warnings);
                toggle("Счётчики предметов", () -> c.counters, () -> c.counters = !c.counters);
                slider("Размер счётчиков", 0.5f, 2.5f, 0.05f, () -> c.countScale, v -> c.countScale = v);
                header("Инфо-панель");
                toggle("Показывать", () -> c.infoHud, () -> c.infoHud = !c.infoHud);
                toggle("Координаты", () -> c.showCoords, () -> c.showCoords = !c.showCoords);
                toggle("Пинг", () -> c.showPing, () -> c.showPing = !c.showPing);
                slider("Размер панели", 0.5f, 2.5f, 0.05f, () -> c.infoScale, v -> c.infoScale = v);
            }
            case 2 -> {
                header("Расстановка");
                toggle("Магнит к осям", () -> c.snap, () -> c.snap = !c.snap);
                button("Позиции и размеры", () -> "Сброс", c::resetPositions);
                slider("Плотность фона", 0, 255, 5, () -> (float) c.hudAlpha, v -> c.hudAlpha = Math.round(v));
                header("Прочность брони");
                toggle("Броня", () -> c.armorHud, () -> c.armorHud = !c.armorHud);
                cycle("Вид брони", Hud.ARMOR_STYLES, () -> c.armorStyle, v -> c.armorStyle = v);
                slider("Размер брони", 0.5f, 2.5f, 0.05f, () -> c.armorScale, v -> c.armorScale = v);
                header("Эффекты зелий");
                toggle("Зелья", () -> c.effectsHud, () -> c.effectsHud = !c.effectsHud);
                cycle("Вид зелий", Hud.EFFECT_STYLES, () -> c.effectsStyle, v -> c.effectsStyle = v);
                slider("Размер зелий", 0.5f, 2.5f, 0.05f, () -> c.effectsScale, v -> c.effectsScale = v);
                header("Клавиши и CPS");
                toggle("Панель", () -> c.keystrokes, () -> c.keystrokes = !c.keystrokes);
                toggle("Клавиши WASD", () -> c.wasd, () -> c.wasd = !c.wasd);
                toggle("Счётчик CPS", () -> c.cps, () -> c.cps = !c.cps);
                slider("Размер клавиш", 0.5f, 2.5f, 0.05f, () -> c.keysScale, v -> c.keysScale = v);
                header("Ватермарк");
                toggle("Ватермарк", () -> c.watermark, () -> c.watermark = !c.watermark);
                cycle("Стиль", Hud.WM_STYLES, () -> c.watermarkStyle, v -> c.watermarkStyle = v);
                cycle("Шрифт", Hud.FONT_NAMES, () -> c.watermarkFont, v -> c.watermarkFont = v);
                text("Текст", () -> c.watermarkText, v -> c.watermarkText = v);
                toggle("Время", () -> c.wmTime, () -> c.wmTime = !c.wmTime);
                toggle("FPS", () -> c.wmFps, () -> c.wmFps = !c.wmFps);
                slider("Размер текста", 0.5f, 2.5f, 0.05f, () -> c.watermarkScale, v -> c.watermarkScale = v);
            }
            case 3 -> {
                header("Модели игроков");
                cycle("Качество моделей", Models.QUALITY, () -> c.modelQuality, v -> c.modelQuality = v);
                cycle("Моя модель", Models.NAMES, () -> c.myModel, v -> c.myModel = v);
                cycle("Другие игроки", Models.NAMES, () -> c.otherModel, v -> c.otherModel = v);
                header("Шляпы");
                cycle("Шляпа", Hats.NAMES, () -> c.hat, v -> c.hat = v);
                color("Цвет шляпы", () -> c.hatColor, v -> c.hatColor = v);
                toggle("И на других", () -> c.hatOthers, () -> c.hatOthers = !c.hatOthers);
                header("Нож в руке");
                toggle("Нож", () -> c.knife, () -> c.knife = !c.knife);
                toggle("Только с оружием", () -> c.knifeWeaponOnly, () -> c.knifeWeaponOnly = !c.knifeWeaponOnly);
                cycle("Модель ножа", Knife.NAMES, () -> c.knifeType, v -> c.knifeType = v);
                cycle("Окраска", Knife.FINISHES, () -> c.knifeFinish, v -> c.knifeFinish = v);
                color("Цвет лезвия", () -> c.knifeColor, v -> c.knifeColor = v);
                color("Второй цвет", () -> c.knifeColor2, v -> c.knifeColor2 = v);
                button("Прокрутить (клавиша V)", () -> "Крутить", () -> {
                    Knife.inspect();
                    close();
                });
                header("Положение рук");
                toggle("Своё положение", () -> c.hands, () -> c.hands = !c.hands);
                slider("Руки в стороны", -1f, 1f, 0.05f, () -> c.handSide, v -> c.handSide = v);
                slider("Ниже / выше", -1f, 1f, 0.05f, () -> c.handHeight, v -> c.handHeight = v);
                slider("Дистанция", -0.5f, 1.5f, 0.05f, () -> c.handDistance, v -> c.handDistance = v);
                slider("Размер рук", 0.3f, 2f, 0.05f, () -> c.handScale, v -> c.handScale = v);
                cycle("Анимация удара", SWINGS, () -> c.swingStyle, v -> c.swingStyle = v);
                slider("Замедление", 0.5f, 3f, 0.1f, () -> c.swingSlow, v -> c.swingSlow = v);
                button("Руки и анимация", () -> "Сброс", c::resetHands);
                header("Jump circle");
                toggle("Круг от прыжка", () -> c.jumpCircle, () -> c.jumpCircle = !c.jumpCircle);
                cycle("Вариант", Scenery.CIRCLES, () -> c.jumpStyle, v -> c.jumpStyle = v);
                cycle("Движение", Scenery.JUMP_MODES, () -> c.jumpMode, v -> c.jumpMode = v);
                color("Цвет круга", () -> c.jumpColor, v -> c.jumpColor = v);
                slider("Радиус", 0.5f, 3f, 0.1f, () -> c.jumpRadius, v -> c.jumpRadius = v);
                slider("Длится, сек", 0.4f, 3f, 0.1f, () -> c.jumpSeconds, v -> c.jumpSeconds = v);
                header("Trails");
                toggle("След за мной", () -> c.trail, () -> c.trail = !c.trail);
                cycle("Тип следа", Scenery.TRAILS, () -> c.trailStyle, v -> c.trailStyle = v);
                color("Цвет следа", () -> c.trailColor, v -> c.trailColor = v);
                slider("Длина, сек", 0.5f, 5f, 0.1f, () -> c.trailSeconds, v -> c.trailSeconds = v);
                header("Трейсеры");
                toggle("Стрелы и перлы", () -> c.tracers, () -> c.tracers = !c.tracers);
                color("Цвет трейсера", () -> c.tracerColor, v -> c.tracerColor = v);
            }
            case 4 -> {
                header("Время и погода");
                toggle("Своё время суток", () -> c.customTime, () -> c.customTime = !c.customTime);
                slider("Время суток, ч", 0f, 23.5f, 0.5f, () -> c.timeHours, v -> c.timeHours = v);
                cycle("Погода", WEATHER, () -> c.weather, v -> c.weather = v);
                header("Свет");
                toggle("Fullbright", () -> c.fullbright, () -> c.fullbright = !c.fullbright);
                header("Туман");
                toggle("Свой туман", () -> c.fog, () -> c.fog = !c.fog);
                cycle("Окраска тумана", Fog.COLOR_MODES, () -> c.fogColorMode, v -> c.fogColorMode = v);
                color("Цвет тумана", () -> c.fogColor, v -> c.fogColor = v);
                color("Второй цвет тумана", () -> c.fogColor2, v -> c.fogColor2 = v);
                slider("Скорость перелива", 0.2f, 5f, 0.1f, () -> c.fogSpeed, v -> c.fogSpeed = v);
                slider("Плотность", 0.1f, 1f, 0.05f, () -> c.fogDensity, v -> c.fogDensity = v);
                slider("Начало (доля)", 0f, 0.9f, 0.05f, () -> c.fogStart, v -> c.fogStart = v);
                slider("Дальность", 8f, 256f, 4f, () -> c.fogDistance, v -> c.fogDistance = v);
                toggle("Красить небо", () -> c.fogSky, () -> c.fogSky = !c.fogSky);
                header("Появление чанков");
                toggle("ChunkAnimator", () -> c.chunkAnim, () -> c.chunkAnim = !c.chunkAnim);
                cycle("Откуда", ChunkAnim.MODES, () -> c.chunkMode, v -> c.chunkMode = v);
                slider("Анимация, сек", 0.2f, 3f, 0.1f, () -> c.chunkSeconds, v -> c.chunkSeconds = v);
                slider("Смещение, блоки", 4f, 64f, 4f, () -> c.chunkDepth, v -> c.chunkDepth = v);
                header("Частицы с неба");
                toggle("Падающие частицы", () -> c.skyParticles, () -> c.skyParticles = !c.skyParticles);
                cycle("Форма частиц", Scenery.SKY, () -> c.skyShape, v -> c.skyShape = v);
                color("Цвет частиц", () -> c.skyColor, v -> c.skyColor = v);
                slider("Частота, шт/с", 5f, 150f, 5f, () -> c.skyRate, v -> c.skyRate = v);
                slider("Разброс, блоки", 4f, 24f, 1f, () -> c.skyRadius, v -> c.skyRadius = v);
                slider("Живут, сек", 1f, 10f, 0.5f, () -> c.skySeconds, v -> c.skySeconds = v);
                slider("Скорость падения", 0.2f, 5f, 0.1f, () -> c.skySpeed, v -> c.skySpeed = v);
                slider("Размер частиц", 0.3f, 3f, 0.1f, () -> c.skySize, v -> c.skySize = v);
            }
            case 5 -> {
                header("Удобства");
                toggle("Автоспринт", () -> c.autoSprint, () -> c.autoSprint = !c.autoSprint);
                header("Фраза после убийства");
                toggle("Писать фразу", () -> c.killMessage, () -> c.killMessage = !c.killMessage);
                text("Текст ({name})", () -> c.killText, v -> c.killText = v);
                cycle("Куда", KillMessage.WHERE, () -> c.killWhere, v -> c.killWhere = v);
                header("Команды");
                button("Бинды команд", () -> "Открыть", () -> client.setScreen(new BindsScreen(this)));
                header("Музыка (Spotify, BetterSoundCloud)");
                toggle("Трек на экране", () -> c.musicHud, () -> c.musicHud = !c.musicHud);
                slider("Размер плашки", 0.5f, 2.5f, 0.05f, () -> c.musicScale, v -> c.musicScale = v);
                toggle("Плеер по Escape", () -> c.musicPause, () -> c.musicPause = !c.musicPause);
                header("Discord RPC");
                toggle("Статус в Discord", () -> c.discord, () -> c.discord = !c.discord);
                if (Social.DEFAULT_APP_ID.isEmpty()) {
                    text("Application ID", () -> c.discordAppId, v -> c.discordAppId = v.replaceAll("[^0-9]", ""));
                }
                text("Текст статуса", () -> c.discordText, v -> c.discordText = v);
                toggle("Писать трек", () -> c.discordMusic, () -> c.discordMusic = !c.discordMusic);
                toggle("Обложка (поиск в iTunes)", () -> c.discordCover, () -> c.discordCover = !c.discordCover);
                button("Состояние", () -> Social.discordStatus, () -> { });
                header("Приближение (клавиша C)");
                toggle("Зум", () -> c.zoom, () -> c.zoom = !c.zoom);
                cycle("Режим", Zoom.MODES, () -> c.zoomMode, v -> {
                    c.zoomMode = v;
                    Zoom.level = 0;
                });
                slider("Кратность (плавный)", 2f, 10f, 0.5f, () -> c.zoomFactor, v -> c.zoomFactor = v);
                slider("Ступени (кратный)", 1, 4, 1, () -> (float) c.zoomSteps, v -> c.zoomSteps = Math.round(v));
                header("Угол обзора");
                toggle("Свой FOV", () -> c.customFov, () -> c.customFov = !c.customFov);
                slider("FOV", 30, 150, 1, () -> (float) c.fov, v -> c.fov = Math.round(v));
                header("Экран");
                toggle("Растянутый экран", () -> c.stretch, () -> c.stretch = !c.stretch);
                cycle("Формат", ASPECTS, () -> c.aspect, v -> c.aspect = v);
                String[] names = new String[WINDOWS.length];
                for (int i = 0; i < names.length; i++) names[i] = WINDOWS[i][0] + "x" + WINDOWS[i][1];
                cycle("Разрешение окна", names, () -> c.windowPreset, v -> c.windowPreset = v);
                button("Размер окна", () -> "Применить", () -> {
                    int[] size = WINDOWS[Math.floorMod(c.windowPreset, WINDOWS.length)];
                    if (!client.getWindow().isFullscreen()) client.getWindow().setWindowedSize(size[0], size[1]);
                });
                toggle("Убрать scoreboard", () -> c.hideScoreboard, () -> c.hideScoreboard = !c.hideScoreboard);
                header("Стример-мод");
                toggle("Скрывать мой ник", () -> c.streamer, () -> {
                    c.streamer = !c.streamer;
                    client.inGameHud.getChatHud().reset(); // перерисовать старые сообщения
                });
                text("Ник вместо моего", () -> c.fakeName, v -> c.fakeName = v);
            }
            default -> {
                header("Меню");
                cycle("Стиль меню", Theme.names(), () -> c.menuTheme, v -> c.menuTheme = v);
                cycle("Расположение", MENU_STYLES, () -> c.menuStyle, v -> c.menuStyle = v);
                toggle("Плавающее окно", () -> c.menuFloat, () -> c.menuFloat = !c.menuFloat);
                slider("Высота окна", MIN_HEIGHT, 320f, 10f, () -> c.menuHeight, v -> c.menuHeight = v);
                button("Окно на место", () -> "Сброс", () -> c.menuDX = c.menuDY = 0);
                color("Цвет темы", () -> c.accent, v -> c.accent = v);
                button("Клавиша меню", () -> binding ? "Нажми клавишу..."
                        : VisualHud.menuKey.getBoundKeyLocalizedText().getString(), () -> binding = true);
                button("Вернуть правый Shift", () -> "Сброс", () -> bind(InputUtil.Type.KEYSYM
                        .createFromCode(GLFW.GLFW_KEY_RIGHT_SHIFT)));
            }
        }
        return items;
    }

    private void bind(InputUtil.Key key) {
        VisualHud.menuKey.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
        binding = false;
    }

    // ===== Геометрия =====
    private int style() {
        return Math.floorMod(Config.INSTANCE.menuStyle, MENU_STYLES.length);
    }

    private Theme theme() {
        return Theme.get(Config.INSTANCE.menuTheme);
    }

    /** Ширина картинки рядом с окном, 0 если у стиля её нет или не хватает места. */
    private int artWidth() {
        if (theme().art(client) == null) return 0;
        int window = style() == 0 ? 310 : style() == 1 ? 290 : 216;
        int free = Math.min(110, width - window - 4);
        return free >= 50 ? free : 0;
    }

    /** x, y, w, h всего окна меню. */
    private int[] window() {
        Config c = Config.INSTANCE;
        int tall = Math.max(MIN_HEIGHT, Math.round(c.menuHeight));
        int h = Math.min(height - 16, tall);
        int[] r = switch (style()) {
            case 0 -> new int[]{(width - 310 - artWidth()) / 2, (height - h) / 2, 310, h};
            case 1 -> new int[]{(width - 290 - artWidth()) / 2, (height - h) / 2, 290, h};
            default -> new int[]{width - 216, 0, 216, c.menuFloat ? Math.min(height, tall) : height};
        };
        if (c.menuFloat) {
            // можно увести почти за край, но заголовок всегда остаётся на экране
            r[0] = Math.max(60 - r[2], Math.min(r[0] + c.menuDX, width - 60));
            r[1] = Math.max(0, Math.min(r[1] + c.menuDY, height - 20));
        }
        return r;
    }

    /** x, y, w, h списка настроек. */
    private int[] list() {
        int[] w = window();
        return switch (style()) {
            case 0 -> new int[]{w[0] + 66, w[1] + 20, w[2] - 72, w[3] - 28};
            case 1 -> new int[]{w[0] + 6, w[1] + 40, w[2] - 12, w[3] - 48};
            default -> new int[]{w[0] + 6, w[1] + 76, w[2] - 12, w[3] - 84};
        };
    }

    private int[] tabRect(int i) {
        int[] w = window();
        return switch (style()) {
            case 0 -> new int[]{w[0] + 4, w[1] + 20 + i * 20, 58, 18};
            case 1 -> new int[]{w[0] + 5 + i * ((w[2] - 10) / TABS.length), w[1] + 20, (w[2] - 10) / TABS.length, 18};
            default -> new int[]{w[0] + 5 + (i % 3) * 69, w[1] + 20 + (i / 3) * 18, 68, 16};
        };
    }

    /** Центр строки с таким названием на открытой вкладке (для автотеста). */
    public int[] centerOf(String label) {
        List<Item> all = build();
        int[] l = list();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).label.equals(label)) return new int[]{l[0] + l[2] - 60, l[1] - scroll + i * ROW + ROW / 2};
        }
        return null;
    }

    public int[] titlePoint() {
        int[] w = window();
        return new int[]{w[0] + w[2] / 2, w[1] + 8};
    }

    public int[] pickerCenter() {
        int[] p = picker();
        return new int[]{p[0] + 48, p[1] + 48};
    }

    /** x, y, w, h открытого выпадающего списка. */
    private int[] dropRect() {
        int[] l = list();
        int visible = Math.min(dropdown.options.length, 8);
        int h = visible * OPTION + 4, w = 112;
        int y = dropAnchor + ROW - 1;
        if (y + h > height - 2) y = Math.max(2, dropAnchor - h + 1);
        return new int[]{l[0] + l[2] - w, y, w, h};
    }

    private int[] picker() {
        int[] w = window();
        return new int[]{w[0] + w[2] / 2 - 60, w[1] + Math.max(4, w[3] / 2 - 62), 120, 124};
    }

    private static boolean inside(double mx, double my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    // ===== Отрисовка =====
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // без затемнения: видно руки, FOV и эффекты
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int accent;
        Hud.all(ctx, client, null, true);
        for (int[] b : Hud.BOUNDS) if (b[2] > 0) outline(ctx, b[0], b[1], b[2], b[3], 0x70FFFFFF);

        if (guideX >= 0) ctx.fill(guideX, 0, guideX + 1, height, 0xC0FFE040);
        if (guideY >= 0) ctx.fill(0, guideY, width, guideY + 1, 0xC0FFE040);

        // меню должно быть над значками предметов худа; пока тащим худ, меню не мешает
        ctx.createNewRootLayer();
        if (dragHud >= 0) return;

        Theme theme = theme();
        accent = theme.accent();
        int[] w = window(), l = list();
        theme.panel(ctx, w[0], w[1], w[2], w[3]);
        ctx.drawTextWithShadow(textRenderer, Hud.font("Ijdwth"), w[0] + 10, w[1] + 7, accent);
        drawArt(ctx, theme, w);

        for (int i = 0; i < TABS.length; i++) {
            int[] r = tabRect(i);
            boolean active = i == tab;
            if (active || inside(mouseX, mouseY, r)) {
                theme.shape(ctx, r[0], r[1], r[2], r[3], active ? (accent & 0x00FFFFFF) | 0x70000000 : 0x30FFFFFF, 0.5f);
            }
            ctx.drawCenteredTextWithShadow(textRenderer, TABS[i], r[0] + r[2] / 2, r[1] + 5,
                    active ? 0xFFFFFFFF : 0xFFAAAAAA);
        }

        List<Item> list = build();
        scroll = Math.max(0, Math.min(scroll, list.size() * ROW - l[3]));
        ctx.enableScissor(l[0], l[1], l[0] + l[2], l[1] + l[3]);
        int y = l[1] - scroll;
        for (Item item : list) {
            drawItem(ctx, item, l[0], y, l[2], accent, mouseX, mouseY);
            y += ROW;
        }
        ctx.disableScissor();

        if (dropdown != null) drawDropdown(ctx, theme, mouseX, mouseY);
        if (picking != null) drawPicker(ctx, accent);
    }

    private void drawArt(DrawContext ctx, Theme theme, int[] w) {
        int size = artWidth();
        if (size == 0) return;
        Theme.Art art = theme.art(client);
        int h = Math.min(size * art.height() / art.width(), height - 4);
        int artW = h * art.width() / art.height();
        int x = style() == 2 ? w[0] - artW - 2 : w[0] + w[2];
        int y = style() == 2 ? w[1] + w[3] - h - 2 : Math.min(height - h - 2, w[1] + w[3] - h);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, art.id(), x, y, 0, 0, artW, h,
                art.width(), art.height(), art.width(), art.height());
    }

    private void drawDropdown(DrawContext ctx, Theme theme, int mx, int my) {
        ctx.createNewRootLayer();
        int[] r = dropRect();
        theme.panel(ctx, r[0], r[1], r[2], r[3]);
        int visible = Math.min(dropdown.options.length, 8);
        dropScroll = Math.max(0, Math.min(dropScroll, dropdown.options.length - visible));
        int selected = Math.floorMod(dropdown.getI.get(), dropdown.options.length);
        for (int i = 0; i < visible; i++) {
            int index = i + dropScroll, y = r[1] + 2 + i * OPTION;
            if (mx >= r[0] && mx < r[0] + r[2] && my >= y && my < y + OPTION) {
                ctx.fill(r[0] + 2, y, r[0] + r[2] - 2, y + OPTION, 0x40FFFFFF);
            }
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(dropdown.options[index], r[2] - 10),
                    r[0] + 6, y + 3, index == selected ? theme.accent() : 0xFFDDDDDD);
        }
    }

    private void drawItem(DrawContext ctx, Item item, int x, int y, int w, int accent, int mx, int my) {
        if (item.kind == Kind.HEADER) {
            ctx.drawTextWithShadow(textRenderer, item.label, x + 4, y + 7, accent);
            ctx.fill(x + 8 + textRenderer.getWidth(item.label), y + 11, x + w - 4, y + 12, 0x40FFFFFF);
            return;
        }
        ctx.fill(x, y + 1, x + w, y + ROW - 1, mx >= x && mx < x + w && my >= y && my < y + ROW ? 0x28FFFFFF : 0x12FFFFFF);
        ctx.drawTextWithShadow(textRenderer, item.label, x + 5, y + 5, 0xFFDDDDDD);
        int right = x + w - 5;
        switch (item.kind) {
            case TOGGLE -> {
                boolean on = item.on.getAsBoolean();
                ctx.fill(right - 22, y + 4, right, y + 14, on ? accent : 0xFF44444C);
                int knob = on ? right - 10 : right - 20;
                ctx.fill(knob, y + 5, knob + 8, y + 13, 0xFFFFFFFF);
            }
            case SLIDER -> {
                float v = item.getF.get();
                float ratio = (v - item.min) / (item.max - item.min);
                int sx = x + w - 92;
                ctx.fill(sx, y + 8, sx + 56, y + 10, 0xFF44444C);
                ctx.fill(sx, y + 8, sx + (int) (56 * ratio), y + 10, accent);
                ctx.fill(sx + (int) (54 * ratio), y + 5, sx + (int) (54 * ratio) + 3, y + 13, 0xFFFFFFFF);
                String s = item.inc >= 1 ? String.valueOf(Math.round(v)) : String.format("%.2f", v);
                ctx.drawTextWithShadow(textRenderer, s, right - textRenderer.getWidth(s), y + 5, 0xFFFFFFFF);
            }
            case DROPDOWN -> {
                String value = item.options[Math.floorMod(item.getI.get(), item.options.length)];
                value = textRenderer.trimToWidth(value, 92);
                ctx.fill(right - 110, y + 3, right + 2, y + 15, 0x50000000);
                ctx.drawTextWithShadow(textRenderer, value, right - 106, y + 5, accent);
                // стрелка вниз
                for (int i = 0; i < 4; i++) ctx.fill(right - 8 + i, y + 7 + i, right - 1 - i, y + 8 + i, 0xFFDDDDDD);
            }
            case COLOR -> {
                ctx.fill(right - 22, y + 4, right, y + 14, 0xFF000000 | item.getC.get());
                outline(ctx, right - 22, y + 4, 22, 10, 0xFFFFFFFF);
            }
            case TEXT -> {
                String s = item.getS.get();
                if (editing != null && editing.label.equals(item.label)) s += "_";
                int room = w - textRenderer.getWidth(item.label) - 16;
                while (textRenderer.getWidth(s) > room && !s.isEmpty()) s = s.substring(1);
                ctx.drawTextWithShadow(textRenderer, s, right - textRenderer.getWidth(s), y + 5, accent);
            }
            default -> {
                String s = item.value.get();
                ctx.drawTextWithShadow(textRenderer, s, right - textRenderer.getWidth(s), y + 5, accent);
            }
        }
    }

    private void drawPicker(DrawContext ctx, int accent) {
        ctx.createNewRootLayer();
        int[] p = picker();
        ctx.fill(p[0], p[1], p[0] + p[2], p[1] + p[3], 0xFF16161E);
        outline(ctx, p[0], p[1], p[2], p[3], accent);
        int cx = p[0] + 48, cy = p[1] + 48;
        for (int dy = -WHEEL; dy < WHEEL; dy += 2) {
            for (int dx = -WHEEL; dx < WHEEL; dx += 2) {
                double d = Math.sqrt((dx + 1) * (dx + 1) + (dy + 1) * (dy + 1));
                if (d > WHEEL) continue;
                float h = (float) (Math.atan2(dy + 1, dx + 1) / (Math.PI * 2));
                ctx.fill(cx + dx, cy + dy, cx + dx + 2, cy + dy + 2,
                        0xFF000000 | Colors.hsv(h, (float) (d / WHEEL), val));
            }
        }
        int mx = cx + (int) (Math.cos(hue * Math.PI * 2) * sat * WHEEL);
        int my = cy + (int) (Math.sin(hue * Math.PI * 2) * sat * WHEEL);
        outline(ctx, mx - 3, my - 3, 6, 6, val > 0.5f ? 0xFF000000 : 0xFFFFFFFF);

        // яркость
        for (int i = 0; i < 80; i++) {
            ctx.fill(p[0] + 98, p[1] + 8 + i, p[0] + 112, p[1] + 9 + i, 0xFF000000 | Colors.hsv(hue, sat, 1 - i / 79f));
        }
        int vy = p[1] + 8 + (int) ((1 - val) * 79);
        ctx.fill(p[0] + 96, vy, p[0] + 114, vy + 1, 0xFFFFFFFF);

        ctx.fill(p[0] + 8, p[1] + 96, p[0] + 58, p[1] + 116, 0xFF000000 | picking.getC.get());
        ctx.drawCenteredTextWithShadow(textRenderer, "Готово", p[0] + 88, p[1] + 102, 0xFFFFFFFF);
    }

    private static void outline(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    // ===== Мышь и клавиатура =====
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (binding) {
            bind(InputUtil.Type.MOUSE.createFromCode(click.button()));
            return true;
        }
        if (click.button() != 0) return false;
        editing = null;

        if (dropdown != null) {
            int[] r = dropRect();
            if (inside(mx, my, r)) {
                int index = dropScroll + (int) ((my - r[1] - 2) / OPTION);
                if (index >= 0 && index < dropdown.options.length) dropdown.setI.accept(index);
                Config.save();
            }
            dropdown = null;
            return true;
        }

        if (picking != null) {
            int[] p = picker();
            if (!inside(mx, my, p) || inside(mx, my, new int[]{p[0] + 62, p[1] + 94, 54, 24})) {
                picking = null;
                Config.save();
            } else if (mx >= p[0] + 94 && my < p[1] + 92) {
                dragValue = true;
                pickAt(mx, my);
            } else if (Math.hypot(mx - p[0] - 48, my - p[1] - 48) <= WHEEL + 3) {
                dragWheel = true;
                pickAt(mx, my);
            }
            return true;
        }

        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, tabRect(i))) {
                tab = i;
                scroll = 0;
                dropdown = null;
                return true;
            }
        }

        int[] l = list();
        if (inside(mx, my, l)) {
            List<Item> list = build();
            int index = (int) ((my - l[1] + scroll) / ROW);
            lastClickY = my;
            if (index >= 0 && index < list.size()) clickItem(list.get(index), mx, l);
            Config.save();
            return true;
        }
        int[] w = window();
        if (Config.INSTANCE.menuFloat && inside(mx, my, new int[]{w[0], w[1], w[2], 19})) {
            dragMenu = true;
            grabX = (int) mx - w[0];
            grabY = (int) my - w[1];
            return true;
        }
        if (inside(mx, my, w)) return true;

        for (int i = 0; i < Hud.BOUNDS.length; i++) {
            int[] b = Hud.BOUNDS[i];
            if (b[2] > 0 && inside(mx, my, b)) {
                dragHud = i;
                grabX = (int) mx - b[0];
                grabY = (int) my - b[1];
                return true;
            }
        }
        return false;
    }

    private void clickItem(Item item, double mx, int[] l) {
        switch (item.kind) {
            case TOGGLE, BUTTON -> item.action.run();
            case SLIDER -> {
                dragSlider = item;
                slide(mx);
            }
            case DROPDOWN -> {
                dropdown = item;
                dropAnchor = l[1] + (int) ((lastClickY - l[1] + scroll) / ROW) * ROW - scroll;
                dropScroll = Math.floorMod(item.getI.get(), item.options.length) - 3;
            }
            case COLOR -> {
                picking = item;
                float[] hsv = Colors.toHsv(item.getC.get());
                hue = hsv[0];
                sat = hsv[1];
                val = hsv[2];
            }
            case TEXT -> editing = item;
            default -> { }
        }
    }

    private void slide(double mx) {
        int[] l = list();
        float ratio = (float) Math.max(0, Math.min(1, (mx - (l[0] + l[2] - 92)) / 56));
        float v = dragSlider.min + ratio * (dragSlider.max - dragSlider.min);
        v = Math.round(v / dragSlider.inc) * dragSlider.inc;
        dragSlider.setF.accept(Math.round(v * 100) / 100f);
    }

    private void pickAt(double mx, double my) {
        int[] p = picker();
        if (dragWheel) {
            double dx = mx - p[0] - 48, dy = my - p[1] - 48;
            hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1);
            sat = (float) Math.min(1, Math.hypot(dx, dy) / WHEEL);
            if (val < 0.15f) val = 1f;
        } else if (dragValue) {
            val = (float) Math.max(0, Math.min(1, 1 - (my - p[1] - 8) / 79));
        }
        picking.setC.accept(Colors.hsv(hue, sat, val));
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (picking != null) {
            if (dragWheel || dragValue) pickAt(click.x(), click.y());
            return true;
        }
        if (dragSlider != null) {
            slide(click.x());
            return true;
        }
        if (dragMenu) {
            Config c = Config.INSTANCE;
            int[] w = window();
            // смещение копится от положения по умолчанию
            c.menuDX += (int) click.x() - grabX - w[0];
            c.menuDY += (int) click.y() - grabY - w[1];
            return true;
        }
        if (dragHud >= 0) {
            Config c = Config.INSTANCE;
            int w = Hud.BOUNDS[dragHud][2], h = Hud.BOUNDS[dragHud][3];
            int x = Math.max(0, Math.min((int) click.x() - grabX, width - w));
            int y = Math.max(0, Math.min((int) click.y() - grabY, height - h));
            guideX = guideY = -1;
            if (c.snap) {
                int[] sx = snap(x, w, width, 0);
                int[] sy = snap(y, h, height, 1);
                x = sx[0];
                guideX = sx[1];
                y = sy[0];
                guideY = sy[1];
            }
            switch (dragHud) {
                case Hud.TARGET -> { c.targetX = x; c.targetY = y; }
                case Hud.ARMOR -> { c.armorX = x; c.armorY = y; }
                case Hud.EFFECTS -> { c.effectsX = x; c.effectsY = y; }
                case Hud.KEYS -> { c.keysX = x; c.keysY = y; }
                case Hud.INFO -> { c.infoX = x; c.infoY = y; }
                case Hud.COUNT -> { c.countX = x; c.countY = y; }
                case Hud.MUSIC -> { c.musicX = x; c.musicY = y; }
                default -> { c.wmX = x; c.wmY = y; }
            }
            return true;
        }
        return false;
    }

    /** Возвращает {позиция, линия-подсказка}: края, центр экрана и оси других элементов. */
    private int[] snap(int pos, int size, int screen, int axis) {
        List<int[]> targets = new ArrayList<>(); // {позиция, линия}
        targets.add(new int[]{4, 4});
        targets.add(new int[]{screen - size - 4, screen - 4});
        targets.add(new int[]{(screen - size) / 2, screen / 2});  // по центру
        targets.add(new int[]{screen / 2 - size, screen / 2});    // край к центру
        targets.add(new int[]{screen / 2, screen / 2});
        for (int i = 0; i < Hud.BOUNDS.length; i++) {
            int[] b = Hud.BOUNDS[i];
            if (i == dragHud || b[2] == 0) continue;
            int start = b[axis], length = b[axis + 2];
            targets.add(new int[]{start, start});
            targets.add(new int[]{start + length - size, start + length});
            targets.add(new int[]{start + (length - size) / 2, start + length / 2});
        }
        int[] best = {pos, -1};
        int distance = 7;
        for (int[] t : targets) {
            if (t[0] >= 0 && t[0] <= screen - size && Math.abs(t[0] - pos) < distance) {
                distance = Math.abs(t[0] - pos);
                best = new int[]{t[0], t[1]};
            }
        }
        return best;
    }

    @Override
    public boolean mouseReleased(Click click) {
        guideX = guideY = -1;
        dragHud = -1;
        dragMenu = false;
        dragSlider = null;
        dragWheel = dragValue = false;
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (dropdown != null) dropScroll -= (int) Math.signum(vertical);
        else scroll -= (int) (vertical * ROW);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (binding) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) binding = false;
            else bind(InputUtil.fromKeyCode(input));
            return true;
        }
        if (editing != null) {
            String s = editing.getS.get();
            if (input.key() == GLFW.GLFW_KEY_BACKSPACE && !s.isEmpty()) editing.setS.accept(s.substring(0, s.length() - 1));
            if (input.isPaste()) {
                String pasted = s + client.keyboard.getClipboard().replace("\n", " ").strip();
                editing.setS.accept(pasted.substring(0, Math.min(60, pasted.length())));
            }
            if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_ESCAPE) {
                editing = null;
                client.inGameHud.getChatHud().reset();
                Config.save();
            }
            return true;
        }
        if (VisualHud.menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (editing == null || !input.isValidChar()) return false;
        String s = editing.getS.get();
        if (s.length() < 60) editing.setS.accept(s + input.asString());
        return true;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
