package com.example.visualhud;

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
    public static final String[] TABS = {"Худ", "Удар", "Враг", "Руки", "Экран", "Разное"};
    public static final String[] SWINGS = {"Обычный", "Вращение", "Рубящий", "Выпад", "Вниз", "Оборот"};
    public static final String[] ASPECTS = {"4:3", "5:4", "16:10", "1:1", "21:9"};
    public static final float[] ASPECT_VALUES = {4f / 3, 5f / 4, 16f / 10, 1f, 21f / 9};
    private static final int[][] WINDOWS = {{1280, 720}, {1600, 900}, {1920, 1080}, {1024, 768}, {1280, 960}};
    private static final int ROW = 18, WHEEL = 40;
    public static int tab = 0;

    private enum Kind { HEADER, TOGGLE, SLIDER, CYCLE, COLOR, TEXT, BUTTON }

    private static final class Item {
        Kind kind;
        String label;
        Supplier<String> value;
        Runnable action;
        Consumer<Integer> step;
        float min, max, inc;
        Supplier<Float> getF;
        Consumer<Float> setF;
        Supplier<Integer> getC;
        Consumer<Integer> setC;
        Supplier<String> getS;
        Consumer<String> setS;
        BooleanSupplier on;
    }

    private int scroll;
    private int dragHud = -1, grabX, grabY;
    private Item dragSlider, editing, picking;
    private boolean dragWheel, dragValue, binding;
    private float hue, sat, val;

    public MenuScreen() {
        super(Text.literal("Visual HUD"));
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
        Item i = add(Kind.CYCLE, label);
        i.value = () -> names[Math.floorMod(get.get(), names.length)];
        i.step = d -> set.accept(Math.floorMod(get.get() + d, names.length));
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
                header("Прочность брони");
                toggle("Включена", () -> c.armorHud, () -> c.armorHud = !c.armorHud);
                cycle("Вид", Hud.ARMOR_STYLES, () -> c.armorStyle, v -> c.armorStyle = v);
                slider("Размер", 0.5f, 2.5f, 0.05f, () -> c.armorScale, v -> c.armorScale = v);
                header("Эффекты зелий");
                toggle("Включены", () -> c.effectsHud, () -> c.effectsHud = !c.effectsHud);
                cycle("Вид", Hud.EFFECT_STYLES, () -> c.effectsStyle, v -> c.effectsStyle = v);
                slider("Размер", 0.5f, 2.5f, 0.05f, () -> c.effectsScale, v -> c.effectsScale = v);
                header("Ватермарк");
                toggle("Включён", () -> c.watermark, () -> c.watermark = !c.watermark);
                cycle("Вид", Hud.WM_STYLES, () -> c.watermarkStyle, v -> c.watermarkStyle = v);
                cycle("Шрифт", Hud.FONT_NAMES, () -> c.watermarkFont, v -> c.watermarkFont = v);
                text("Текст", () -> c.watermarkText, v -> c.watermarkText = v);
                toggle("Время", () -> c.wmTime, () -> c.wmTime = !c.wmTime);
                toggle("FPS", () -> c.wmFps, () -> c.wmFps = !c.wmFps);
                slider("Размер", 0.5f, 2.5f, 0.05f, () -> c.watermarkScale, v -> c.watermarkScale = v);
                header("Общее");
                color("Цвет темы", () -> c.accent, v -> c.accent = v);
                slider("Плотность фона", 0, 255, 5, () -> (float) c.hudAlpha, v -> c.hudAlpha = Math.round(v));
                button("Позиции и размеры", () -> "Сброс", c::resetPositions);
            }
            case 1 -> {
                header("Эффект при ударе");
                toggle("Включён", () -> c.aura, () -> c.aura = !c.aura);
                cycle("Эффект", Effects.STYLES, () -> c.auraStyle, v -> c.auraStyle = v);
                color("Цвет 1", () -> c.auraColor1, v -> c.auraColor1 = v);
                color("Цвет 2", () -> c.auraColor2, v -> c.auraColor2 = v);
                slider("Секунды", 0.5f, 5f, 0.1f, () -> c.auraSeconds, v -> c.auraSeconds = v);
                slider("Размер", 0.5f, 2f, 0.05f, () -> c.auraSize, v -> c.auraSize = v);
                slider("Скорость", 0.2f, 3f, 0.1f, () -> c.auraSpeed, v -> c.auraSpeed = v);
                slider("Толщина линий", 1f, 8f, 0.5f, () -> c.lineWidth, v -> c.lineWidth = v);
                toggle("Работать и на мобах", () -> c.affectMobs, () -> c.affectMobs = !c.affectMobs);
            }
            case 2 -> {
                header("Выделение ударенного");
                toggle("Включено", () -> c.hitBox, () -> c.hitBox = !c.hitBox);
                cycle("Вид", Effects.BOXES, () -> c.boxStyle, v -> c.boxStyle = v);
                color("Цвет", () -> c.boxColor, v -> c.boxColor = v);
                slider("Секунды", 0.5f, 5f, 0.1f, () -> c.boxSeconds, v -> c.boxSeconds = v);
                header("Сквозь стены не видно");
            }
            case 3 -> {
                header("Положение рук");
                toggle("Включено", () -> c.hands, () -> c.hands = !c.hands);
                slider("Руки в стороны", -1f, 1f, 0.05f, () -> c.handSide, v -> c.handSide = v);
                slider("Ниже / выше", -1f, 1f, 0.05f, () -> c.handHeight, v -> c.handHeight = v);
                slider("Дистанция", -0.5f, 1.5f, 0.05f, () -> c.handDistance, v -> c.handDistance = v);
                slider("Размер", 0.3f, 2f, 0.05f, () -> c.handScale, v -> c.handScale = v);
                header("Анимация удара");
                cycle("Анимация", SWINGS, () -> c.swingStyle, v -> c.swingStyle = v);
                slider("Замедление", 0.5f, 3f, 0.1f, () -> c.swingSlow, v -> c.swingSlow = v);
                button("Руки и анимация", () -> "Сброс", c::resetHands);
            }
            case 4 -> {
                header("Угол обзора");
                toggle("Свой FOV", () -> c.customFov, () -> c.customFov = !c.customFov);
                slider("FOV", 30, 150, 1, () -> (float) c.fov, v -> c.fov = Math.round(v));
                header("Растянутый экран");
                toggle("Включён", () -> c.stretch, () -> c.stretch = !c.stretch);
                cycle("Формат", ASPECTS, () -> c.aspect, v -> c.aspect = v);
                header("Окно (не в полном экране)");
                String[] names = new String[WINDOWS.length];
                for (int i = 0; i < names.length; i++) names[i] = WINDOWS[i][0] + "x" + WINDOWS[i][1];
                cycle("Разрешение", names, () -> c.windowPreset, v -> c.windowPreset = v);
                button("Размер окна", () -> "Применить", () -> {
                    int[] s = WINDOWS[Math.floorMod(c.windowPreset, WINDOWS.length)];
                    if (!client.getWindow().isFullscreen()) client.getWindow().setWindowedSize(s[0], s[1]);
                });
                header("Интерфейс");
                toggle("Убрать scoreboard", () -> c.hideScoreboard, () -> c.hideScoreboard = !c.hideScoreboard);
            }
            default -> {
                header("Стример-мод");
                toggle("Скрывать мой ник", () -> c.streamer, () -> {
                    c.streamer = !c.streamer;
                    client.inGameHud.getChatHud().reset(); // перерисовать старые сообщения
                });
                text("Ник вместо моего", () -> c.fakeName, v -> c.fakeName = v);
                header("Перл");
                toggle("Перл на колёсико", () -> c.middlePearl, () -> c.middlePearl = !c.middlePearl);
                header("Меню");
                cycle("Вид меню", MENU_STYLES, () -> c.menuStyle, v -> c.menuStyle = v);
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

    /** x, y, w, h всего окна меню. */
    private int[] window() {
        int h = Math.min(height - 16, 220);
        return switch (style()) {
            case 0 -> new int[]{(width - 310) / 2, (height - h) / 2, 310, h};
            case 1 -> new int[]{(width - 250) / 2, (height - h) / 2, 250, h};
            default -> new int[]{width - 216, 0, 216, height};
        };
    }

    /** x, y, w, h списка настроек. */
    private int[] list() {
        int[] w = window();
        return switch (style()) {
            case 0 -> new int[]{w[0] + 66, w[1] + 20, w[2] - 70, w[3] - 34};
            case 1 -> new int[]{w[0] + 4, w[1] + 40, w[2] - 8, w[3] - 54};
            default -> new int[]{w[0] + 4, w[1] + 58, w[2] - 8, w[3] - 72};
        };
    }

    private int[] tabRect(int i) {
        int[] w = window();
        return switch (style()) {
            case 0 -> new int[]{w[0] + 4, w[1] + 20 + i * 20, 58, 18};
            case 1 -> new int[]{w[0] + 4 + i * ((w[2] - 8) / TABS.length), w[1] + 20, (w[2] - 8) / TABS.length, 18};
            default -> new int[]{w[0] + 4 + (i % 3) * 69, w[1] + 20 + (i / 3) * 18, 68, 16};
        };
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
        int accent = 0xFF000000 | Config.INSTANCE.accent;
        Hud.all(ctx, client, null, true);
        for (int[] b : Hud.BOUNDS) if (b[2] > 0) outline(ctx, b[0], b[1], b[2], b[3], 0x70FFFFFF);

        // меню должно быть над значками предметов худа
        ctx.createNewRootLayer();

        int[] w = window(), l = list();
        ctx.fill(w[0], w[1], w[0] + w[2], w[1] + w[3], 0xEE0E0E16);
        outline(ctx, w[0], w[1], w[2], w[3], accent);
        ctx.drawTextWithShadow(textRenderer, Hud.font("Visual HUD"), w[0] + 8, w[1] + 6, accent);

        for (int i = 0; i < TABS.length; i++) {
            int[] r = tabRect(i);
            boolean active = i == tab;
            if (active || inside(mouseX, mouseY, r)) {
                ctx.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], active ? (0x60000000 | Config.INSTANCE.accent) : 0x30FFFFFF);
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
        ctx.drawCenteredTextWithShadow(textRenderer, "Колесо: листать. Худ тащи мышкой",
                w[0] + w[2] / 2, w[1] + w[3] - 11, 0xFF777777);

        if (picking != null) drawPicker(ctx, accent);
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
            case CYCLE -> {
                String s = "< " + item.value.get() + " >";
                ctx.drawTextWithShadow(textRenderer, s, right - textRenderer.getWidth(s), y + 5, accent);
            }
            case COLOR -> {
                ctx.fill(right - 22, y + 4, right, y + 14, 0xFF000000 | item.getC.get());
                outline(ctx, right - 22, y + 4, 22, 10, 0xFFFFFFFF);
            }
            case TEXT -> {
                String s = item.getS.get();
                if (editing != null && editing.label.equals(item.label)) s += "_";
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
                return true;
            }
        }

        int[] l = list();
        if (inside(mx, my, l)) {
            List<Item> list = build();
            int index = (int) ((my - l[1] + scroll) / ROW);
            if (index >= 0 && index < list.size()) clickItem(list.get(index), mx, l);
            Config.save();
            return true;
        }
        if (inside(mx, my, window())) return true;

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
            case CYCLE -> {
                int valueWidth = textRenderer.getWidth("< " + item.value.get() + " >");
                // клик по левой стрелке листает назад
                boolean back = mx >= l[0] + l[2] - 5 - valueWidth && mx < l[0] + l[2] - 5 - valueWidth + 12;
                item.step.accept(back ? -1 : 1);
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
        if (dragHud >= 0) {
            Config c = Config.INSTANCE;
            int x = Math.max(0, Math.min((int) click.x() - grabX, width - Hud.BOUNDS[dragHud][2]));
            int y = Math.max(0, Math.min((int) click.y() - grabY, height - Hud.BOUNDS[dragHud][3]));
            switch (dragHud) {
                case Hud.TARGET -> { c.targetX = x; c.targetY = y; }
                case Hud.ARMOR -> { c.armorX = x; c.armorY = y; }
                case Hud.EFFECTS -> { c.effectsX = x; c.effectsY = y; }
                default -> { c.wmX = x; c.wmY = y; }
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragHud = -1;
        dragSlider = null;
        dragWheel = dragValue = false;
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll -= (int) (vertical * ROW);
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
        if (s.length() < 16) editing.setS.accept(s + input.asString());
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
