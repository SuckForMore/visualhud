package com.example.visualhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    private static final int W = 210, ROW = 16;
    private static final String[] TABS = {"Функции", "Эффекты", "Руки"};
    private static int tab = 0;

    private record Row(Supplier<String> label, Supplier<String> value, Runnable prev, Runnable next) {}

    private int dragging = 0; // 1 = броня, 2 = таргет худ
    private int grabX, grabY;
    private int targetLeft, targetTop, armorLeft, armorTop;

    public MenuScreen() {
        super(Text.literal("Visual HUD"));
    }

    private List<Row> rows() {
        Config c = Config.INSTANCE;
        List<Row> rows = new ArrayList<>();
        if (tab == 0) {
            toggle(rows, "Таргет худ", () -> c.targetHud, () -> c.targetHud = !c.targetHud);
            toggle(rows, "Прочность брони", () -> c.armorHud, () -> c.armorHud = !c.armorHud);
            toggle(rows, "Аура при ударе", () -> c.aura, () -> c.aura = !c.aura);
            toggle(rows, "Рамка на враге", () -> c.hitBox, () -> c.hitBox = !c.hitBox);
            toggle(rows, "Настройка рук", () -> c.hands, () -> c.hands = !c.hands);
            toggle(rows, "Ватермарк", () -> c.watermark, () -> c.watermark = !c.watermark);
            button(rows, "Позиции худа", "Сброс", () -> c.armorX = c.armorY = c.targetX = c.targetY = -1);
        } else if (tab == 1) {
            cycle(rows, "Эффект", () -> Effects.STYLES[Math.floorMod(c.auraStyle, Effects.STYLES.length)],
                    d -> c.auraStyle = Math.floorMod(c.auraStyle + d, Effects.STYLES.length));
            cycle(rows, "Цвет", () -> Effects.COLOR_NAMES[Math.floorMod(c.auraColor, Effects.COLOR_NAMES.length)],
                    d -> c.auraColor = Math.floorMod(c.auraColor + d, Effects.COLOR_NAMES.length));
            cycle(rows, "Длительность", () -> c.auraTicks / 20f + " c",
                    d -> c.auraTicks = Math.max(10, Math.min(100, c.auraTicks + d * 10)));
            cycle(rows, "Цвет рамки", () -> Effects.BOX_NAMES[Math.floorMod(c.boxColor, Effects.BOX_NAMES.length)],
                    d -> c.boxColor = Math.floorMod(c.boxColor + d, Effects.BOX_NAMES.length));
            cycle(rows, "Время рамки", () -> c.boxTicks / 20f + " c",
                    d -> c.boxTicks = Math.max(10, Math.min(100, c.boxTicks + d * 10)));
        } else {
            toggle(rows, "Включено", () -> c.hands, () -> c.hands = !c.hands);
            cycle(rows, "Ближе / дальше вбок", () -> format(c.handSide), d -> c.handSide = step(c.handSide, d, -1f, 1f));
            cycle(rows, "Ниже / выше", () -> format(c.handHeight), d -> c.handHeight = step(c.handHeight, d, -1f, 1f));
            cycle(rows, "Дистанция", () -> format(c.handDistance), d -> c.handDistance = step(c.handDistance, d, -0.5f, 1.5f));
            cycle(rows, "Размер", () -> format(c.handScale), d -> c.handScale = step(c.handScale, d, 0.3f, 2f));
            button(rows, "Настройки рук", "Сброс", c::resetHands);
        }
        return rows;
    }

    private static float step(float value, int dir, float min, float max) {
        float v = Math.round((value + dir * 0.05f) * 100) / 100f;
        return Math.max(min, Math.min(max, v));
    }

    private static String format(float v) {
        return String.format("%.2f", v);
    }

    private static void toggle(List<Row> rows, String label, Supplier<Boolean> get, Runnable flip) {
        rows.add(new Row(() -> label, () -> get.get() ? "ВКЛ" : "ВЫКЛ", null, flip));
    }

    private static void button(List<Row> rows, String label, String value, Runnable action) {
        rows.add(new Row(() -> label, () -> value, null, action));
    }

    private static void cycle(List<Row> rows, String label, Supplier<String> value, java.util.function.IntConsumer change) {
        rows.add(new Row(() -> label, value, () -> change.accept(-1), () -> change.accept(1)));
    }

    private int panelX() {
        return (width - W) / 2;
    }

    private int panelY() {
        return Math.max(26, height / 2 - 85);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // без затемнения и размытия, чтобы видеть руки и эффекты
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        int x = panelX(), y = panelY(), accent = 0xFF000000 | Effects.mainColor();

        targetLeft = Hud.targetX(ctx);
        targetTop = Hud.targetY(ctx);
        armorLeft = Hud.armorX(ctx);
        armorTop = Hud.armorY(ctx);

        if (c.watermark) Hud.watermark(ctx, client);

        ctx.fill(x, y, x + W, y + 166, 0xE0101018);
        ctx.fill(x, y, x + W, y + 2, accent);

        int tabW = W / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + i * tabW;
            if (i == tab) ctx.fill(tx, y + 2, tx + tabW, y + 20, 0x40FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, TABS[i], tx + tabW / 2, y + 7,
                    i == tab ? accent : 0xFFAAAAAA);
        }

        int ry = y + 24;
        for (Row row : rows()) {
            if (inside(mouseX, mouseY, x, ry, W, ROW)) ctx.fill(x + 2, ry, x + W - 2, ry + ROW, 0x30FFFFFF);
            ctx.drawTextWithShadow(textRenderer, row.label().get(), x + 8, ry + 4, 0xFFFFFFFF);
            String value = row.value().get();
            int color = value.equals("ВКЛ") ? 0xFF55FF66 : value.equals("ВЫКЛ") ? 0xFFFF5555 : accent;
            ctx.drawCenteredTextWithShadow(textRenderer, value, x + W - 46, ry + 4, color);
            if (row.prev() != null) {
                ctx.drawTextWithShadow(textRenderer, "<", x + W - 86, ry + 4, 0xFFFFFFFF);
                ctx.drawTextWithShadow(textRenderer, ">", x + W - 12, ry + 4, 0xFFFFFFFF);
            }
            ry += ROW;
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Худ можно перетаскивать мышкой", x + W / 2, y + 152, 0xFF888888);

        // худ рисуется поверх меню, чтобы его всегда можно было схватить
        if (c.targetHud) {
            Hud.target(ctx, client, null, true);
            outline(ctx, targetLeft, targetTop, Hud.TARGET_W, Hud.TARGET_H);
        }
        if (c.armorHud) {
            Hud.armor(ctx, client, true);
            outline(ctx, armorLeft, armorTop, Hud.ARMOR_W, Hud.ARMOR_H);
        }
    }

    private static void outline(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + 1, 0x90FFFFFF);
        ctx.fill(x, y + h - 1, x + w, y + h, 0x90FFFFFF);
        ctx.fill(x, y, x + 1, y + h, 0x90FFFFFF);
        ctx.fill(x + w - 1, y, x + w, y + h, 0x90FFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return false;
        double mx = click.x(), my = click.y();
        Config c = Config.INSTANCE;

        if (c.armorHud && inside(mx, my, armorLeft, armorTop, Hud.ARMOR_W, Hud.ARMOR_H)) {
            dragging = 1;
            grabX = (int) mx - armorLeft;
            grabY = (int) my - armorTop;
            return true;
        }
        if (c.targetHud && inside(mx, my, targetLeft, targetTop, Hud.TARGET_W, Hud.TARGET_H)) {
            dragging = 2;
            grabX = (int) mx - targetLeft;
            grabY = (int) my - targetTop;
            return true;
        }

        int x = panelX(), y = panelY();
        if (inside(mx, my, x, y, W, 20)) {
            tab = Math.min(TABS.length - 1, (int) ((mx - x) / (W / TABS.length)));
            return true;
        }
        int ry = y + 24;
        for (Row row : rows()) {
            if (inside(mx, my, x, ry, W, ROW)) {
                // у переключателей кликается вся строка, у значений: левая стрелка назад, остальное вперёд
                if (row.prev() != null && mx >= x + W - 92 && mx < x + W - 72) row.prev().run();
                else row.next().run();
                Config.save();
                return true;
            }
            ry += ROW;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        int nx = Math.max(0, (int) click.x() - grabX);
        int ny = Math.max(0, (int) click.y() - grabY);
        if (dragging == 1) {
            Config.INSTANCE.armorX = Math.min(nx, width - Hud.ARMOR_W);
            Config.INSTANCE.armorY = Math.min(ny, height - Hud.ARMOR_H);
        } else if (dragging == 2) {
            Config.INSTANCE.targetX = Math.min(nx, width - Hud.TARGET_W);
            Config.INSTANCE.targetY = Math.min(ny, height - Hud.TARGET_H);
        }
        return dragging != 0;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != 0) Config.save();
        dragging = 0;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (VisualHud.menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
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
