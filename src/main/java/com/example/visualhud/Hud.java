package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class Hud {
    public static final String[] TARGET_STYLES = {"Полный", "Компактный", "Минимал"};
    public static final String[] ARMOR_STYLES = {"Столбик", "В ряд", "Проценты"};
    public static final String[] EFFECT_STYLES = {"Список", "Значки"};
    public static final String[] WM_STYLES = {"Панель", "Плашки", "Радуга", "Без фона", "Рамка"};
    public static final String[] FONT_NAMES = {"Средневековый", "Готический", "Кельтский", "Пиксельный", "Обычный"};
    private static final String[] FONT_IDS = {"medieval", "gothic", "uncial", "pixel"};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static final int TARGET = 0, ARMOR = 1, EFFECTS = 2, MARK = 3;
    /** x, y, ширина, высота каждого элемента на экране: для перетаскивания в меню. */
    public static final int[][] BOUNDS = new int[4][4];

    private Hud() {}

    public static void all(DrawContext ctx, MinecraftClient client, LivingEntity target, boolean preview) {
        Config c = Config.INSTANCE;
        for (int[] b : BOUNDS) b[2] = b[3] = 0;
        if (c.watermark) watermark(ctx, client);
        if (c.armorHud) armor(ctx, client, preview);
        if (c.effectsHud) effects(ctx, client, preview);
        if (c.targetHud) target(ctx, client, target == null && preview ? client.player : target);
    }

    /** Запоминает границы и сдвигает матрицу в левый верхний угол элемента с его масштабом. */
    private static void begin(DrawContext ctx, int id, int x, int y, int w, int h, float scale) {
        int sw = Math.round(w * scale), sh = Math.round(h * scale);
        x = Math.max(0, Math.min(x, ctx.getScaledWindowWidth() - sw));
        y = Math.max(0, Math.min(y, ctx.getScaledWindowHeight() - sh));
        BOUNDS[id] = new int[]{x, y, sw, sh};
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
    }

    private static void end(DrawContext ctx) {
        ctx.getMatrices().popMatrix();
    }

    private static int bg() {
        return (Config.INSTANCE.hudAlpha << 24) | 0x101018;
    }

    private static int accent() {
        return 0xFF000000 | Config.INSTANCE.accent;
    }

    private static void panel(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, bg());
    }

    private static void str(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, color);
    }

    private static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    private static int barColor(float ratio) {
        if (ratio > 0.5f) return 0xFF55FF66;
        if (ratio > 0.25f) return 0xFFFFD84A;
        return 0xFFFF4A4A;
    }

    private static void bar(DrawContext ctx, int x, int y, int w, int h, float ratio, int color) {
        ctx.fill(x, y, x + w, y + h, 0xFF303038);
        ctx.fill(x, y, x + (int) (w * ratio), y + h, color);
    }

    // ===== Ватермарк =====
    public static Text font(String s) {
        int i = Math.floorMod(Config.INSTANCE.watermarkFont, FONT_NAMES.length);
        if (i >= FONT_IDS.length) return Text.literal(s);
        return Text.literal(s).setStyle(Style.EMPTY.withFont(
                new StyleSpriteSource.Font(Identifier.of("visualhud", FONT_IDS[i]))));
    }

    private static void watermark(DrawContext ctx, MinecraftClient client) {
        Config c = Config.INSTANCE;
        List<String> parts = new ArrayList<>();
        parts.add(c.watermarkText);
        if (c.wmTime) parts.add(LocalTime.now().format(TIME));
        if (c.wmFps) parts.add(client.getCurrentFps() + " FPS");

        int[] widths = new int[parts.size()];
        int total = 0;
        for (int i = 0; i < widths.length; i++) {
            widths[i] = client.textRenderer.getWidth(font(parts.get(i)));
            total += widths[i] + 14;
        }
        int style = Math.floorMod(c.watermarkStyle, WM_STYLES.length);
        begin(ctx, MARK, c.wmX < 0 ? 4 : c.wmX, c.wmY < 0 ? 4 : c.wmY, total, 18, c.watermarkScale);

        if (style == 0 || style == 2) {
            panel(ctx, 0, 0, total, 18);
            ctx.fill(0, 17, total, 18, accent());
        } else if (style == 4) {
            panel(ctx, 0, 0, total, 18);
            ctx.fill(0, 0, total, 1, accent());
            ctx.fill(0, 17, total, 18, accent());
            ctx.fill(0, 0, 1, 18, accent());
            ctx.fill(total - 1, 0, total, 18, accent());
        }

        int x = 0;
        for (int i = 0; i < widths.length; i++) {
            if (style == 1) {
                panel(ctx, x + 1, 0, widths[i] + 12, 18);
                ctx.fill(x + 1, 0, x + 3, 18, accent());
            }
            if (style == 2) {
                int cx = x + 7;
                String s = parts.get(i);
                for (int k = 0; k < s.length(); k++) {
                    Text ch = font(String.valueOf(s.charAt(k)));
                    float hue = ((System.currentTimeMillis() % 4000) / 4000f + cx / 220f) % 1f;
                    ctx.drawTextWithShadow(client.textRenderer, ch, cx, 5, 0xFF000000 | Colors.hsv(hue, 0.7f, 1f));
                    cx += client.textRenderer.getWidth(ch);
                }
            } else {
                ctx.drawTextWithShadow(client.textRenderer, font(parts.get(i)), x + 7, 5,
                        i == 0 ? accent() : 0xFFFFFFFF);
            }
            x += widths[i] + 14;
        }
        end(ctx);
    }

    // ===== Таргет худ =====
    private static void target(DrawContext ctx, MinecraftClient client, LivingEntity e) {
        if (e == null) return;
        Config c = Config.INSTANCE;
        int style = Math.floorMod(c.targetStyle, TARGET_STYLES.length);
        int w = style == 0 ? 150 : style == 1 ? 120 : 110;
        int h = style == 0 ? 62 : style == 1 ? 32 : 24;
        int x = c.targetX < 0 ? ctx.getScaledWindowWidth() / 2 + 20 : c.targetX;
        int y = c.targetY < 0 ? ctx.getScaledWindowHeight() / 2 + 14 : c.targetY;
        begin(ctx, TARGET, x, y, w, h, c.targetScale);

        float health = e.getHealth();
        float max = Math.max(1f, e.getMaxHealth());
        float ratio = Math.min(1f, Math.max(0f, health / max));
        String name = client.textRenderer.trimToWidth(e.getName().getString(), w - (style == 0 ? 12 : 40));
        ItemStack stack = e.getMainHandStack();

        if (style == 0) {
            panel(ctx, 0, 0, w, h);
            ctx.fill(0, 0, w, 2, accent());
            str(ctx, name, 6, 7, 0xFFFFFFFF);
            String hp = String.format("HP %.1f / %.0f", health, max);
            if (e.getAbsorptionAmount() > 0) hp += String.format("  +%.1f", e.getAbsorptionAmount());
            str(ctx, hp, 6, 18, 0xFFDDDDDD);
            String armor = "Бр " + e.getArmor();
            str(ctx, armor, w - 6 - width(armor), 18, 0xFFAAC8FF);
            bar(ctx, 6, 29, w - 12, 5, ratio, barColor(ratio));
            if (stack.isEmpty()) {
                str(ctx, "Рука пустая", 6, 44, 0xFF999999);
            } else {
                ctx.drawItem(stack, 6, 40);
                String item = (stack.getCount() > 1 ? stack.getCount() + "x " : "") + stack.getName().getString();
                str(ctx, client.textRenderer.trimToWidth(item, w - 32), 26, 44, 0xFFFFFFFF);
            }
        } else if (style == 1) {
            panel(ctx, 0, 0, w, h);
            ctx.fill(0, 0, 2, h, accent());
            if (!stack.isEmpty()) ctx.drawItem(stack, 6, 8);
            str(ctx, name, 27, 5, 0xFFFFFFFF);
            String hp = String.format("%.1f", health + e.getAbsorptionAmount());
            str(ctx, hp, w - 4 - width(hp), 17, barColor(ratio));
            bar(ctx, 27, 19, w - 58, 5, ratio, accent());
        } else {
            str(ctx, name, 2, 2, 0xFFFFFFFF);
            String hp = String.format("%.1f", health);
            str(ctx, hp, w - 2 - width(hp), 2, barColor(ratio));
            bar(ctx, 2, 14, w - 4, 4, ratio, accent());
            if (!stack.isEmpty()) str(ctx, client.textRenderer.trimToWidth(stack.getName().getString(), w), 2, 20, 0xFFBBBBBB);
        }
        end(ctx);
    }

    // ===== Броня =====
    private static void armor(DrawContext ctx, MinecraftClient client, boolean preview) {
        Config c = Config.INSTANCE;
        ItemStack[] samples = {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = client.player.getEquippedStack(SLOTS[i]);
            if (stack.isEmpty() && preview) stack = samples[i];
            if (!stack.isEmpty()) items.add(stack);
        }
        if (items.isEmpty()) return;

        int style = Math.floorMod(c.armorStyle, ARMOR_STYLES.length);
        int cellW = style == 0 ? 78 : style == 1 ? 30 : 52;
        int cellH = style == 1 ? 30 : style == 0 ? 22 : 18;
        int w = style == 1 ? cellW * items.size() : cellW;
        int h = style == 1 ? cellH : cellH * items.size();
        int x = c.armorX < 0 ? 6 : c.armorX;
        int y = c.armorY < 0 ? ctx.getScaledWindowHeight() / 2 - 40 : c.armorY;
        begin(ctx, ARMOR, x, y, w, h, c.armorScale);

        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int cx = style == 1 ? i * cellW : 0;
            int cy = style == 1 ? 0 : i * cellH;
            int left = stack.isDamageable() ? stack.getMaxDamage() - stack.getDamage() : 0;
            float ratio = stack.isDamageable() ? (float) left / stack.getMaxDamage() : 1f;
            panel(ctx, cx, cy, cellW - 1, cellH - 1);
            if (style == 0) {
                ctx.drawItem(stack, cx + 2, cy + 2);
                if (stack.isDamageable()) {
                    str(ctx, String.valueOf(left), cx + 24, cy + 4, barColor(ratio));
                    bar(ctx, cx + 24, cy + 14, 50, 2, ratio, barColor(ratio));
                }
            } else if (style == 1) {
                ctx.drawItem(stack, cx + 7, cy + 2);
                if (stack.isDamageable()) {
                    String s = String.valueOf(left);
                    str(ctx, s, cx + (cellW - width(s)) / 2, cy + 19, barColor(ratio));
                }
            } else {
                ctx.drawItem(stack, cx + 1, cy);
                str(ctx, Math.round(ratio * 100) + "%", cx + 21, cy + 5, barColor(ratio));
            }
        }
        end(ctx);
    }

    // ===== Зелья =====
    private static void effects(DrawContext ctx, MinecraftClient client, boolean preview) {
        Config c = Config.INSTANCE;
        List<StatusEffectInstance> list = new ArrayList<>(client.player.getStatusEffects());
        if (list.isEmpty() && !preview) return;
        int style = Math.floorMod(c.effectsStyle, EFFECT_STYLES.length);
        int rows = Math.max(1, list.size());
        int w = style == 0 ? 130 : 30 * rows;
        int h = style == 0 ? 22 * rows : 32;
        int x = c.effectsX < 0 ? ctx.getScaledWindowWidth() - 140 : c.effectsX;
        int y = c.effectsY < 0 ? 40 : c.effectsY;
        begin(ctx, EFFECTS, x, y, w, h, c.effectsScale);

        if (list.isEmpty()) {
            panel(ctx, 0, 0, w, h - 1);
            str(ctx, "Зелья", 6, 7, 0xFFAAAAAA);
        }
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance effect = list.get(i);
            Identifier icon = InGameHud.getEffectTexture(effect.getEffectType());
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            if (style == 0) {
                int cy = i * 22;
                panel(ctx, 0, cy, w, 21);
                ctx.fill(0, cy, 2, cy + 21, accent());
                ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, icon, 4, cy + 1, 18, 18);
                String name = effect.getEffectType().value().getName().getString();
                if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
                str(ctx, client.textRenderer.trimToWidth(name, w - 28), 26, cy + 2, 0xFFFFFFFF);
                str(ctx, time, 26, cy + 11, 0xFFAAAAAA);
            } else {
                int cx = i * 30;
                panel(ctx, cx, 0, 29, 31);
                ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, icon, cx + 5, 2, 18, 18);
                str(ctx, time, cx + (29 - width(time)) / 2, 22, 0xFFFFFFFF);
            }
        }
        end(ctx);
    }
}
