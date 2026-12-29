package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class Hud {
    public static final int TARGET_W = 150, TARGET_H = 62, ARMOR_W = 78, ARMOR_H = 86;
    private static final Style FANTASY = Style.EMPTY.withFont(
            new StyleSpriteSource.Font(Identifier.of("visualhud", "fantasy")));
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private Hud() {}

    public static Text fantasy(String s) {
        return Text.literal(s).setStyle(FANTASY);
    }

    public static int armorX(DrawContext ctx) {
        int x = Config.INSTANCE.armorX < 0 ? 6 : Config.INSTANCE.armorX;
        return clamp(x, ctx.getScaledWindowWidth() - ARMOR_W);
    }

    public static int armorY(DrawContext ctx) {
        int y = Config.INSTANCE.armorY < 0 ? ctx.getScaledWindowHeight() / 2 - 40 : Config.INSTANCE.armorY;
        return clamp(y, ctx.getScaledWindowHeight() - ARMOR_H);
    }

    public static int targetX(DrawContext ctx) {
        int x = Config.INSTANCE.targetX < 0 ? ctx.getScaledWindowWidth() / 2 + 20 : Config.INSTANCE.targetX;
        return clamp(x, ctx.getScaledWindowWidth() - TARGET_W);
    }

    public static int targetY(DrawContext ctx) {
        int y = Config.INSTANCE.targetY < 0 ? ctx.getScaledWindowHeight() / 2 + 14 : Config.INSTANCE.targetY;
        return clamp(y, ctx.getScaledWindowHeight() - TARGET_H);
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(v, max));
    }

    public static void watermark(DrawContext ctx, MinecraftClient client) {
        Text name = fantasy("ijdwthyou");
        Text info = fantasy(LocalTime.now().format(TIME) + "  |  " + client.getCurrentFps() + " FPS");
        int nameW = client.textRenderer.getWidth(name);
        int w = nameW + client.textRenderer.getWidth(info) + 24;
        int color = 0xFF000000 | Effects.mainColor();
        ctx.fill(4, 4, 4 + w, 21, 0xB0101018);
        ctx.fill(4, 20, 4 + w, 21, color);
        ctx.drawTextWithShadow(client.textRenderer, name, 10, 8, color);
        ctx.fill(15 + nameW, 7, 16 + nameW, 18, 0x80FFFFFF);
        ctx.drawTextWithShadow(client.textRenderer, info, 22 + nameW, 8, 0xFFFFFFFF);
    }

    /** preview = true: рисуется в меню, даже если цели нет. */
    public static void target(DrawContext ctx, MinecraftClient client, PlayerEntity player, boolean preview) {
        if (player == null && preview) player = client.player;
        if (player == null) return;
        int w = TARGET_W, x = targetX(ctx), y = targetY(ctx);

        ctx.fill(x, y, x + w, y + TARGET_H, 0xB0101018);
        ctx.fill(x, y, x + w, y + 2, 0xFF000000 | Effects.mainColor());
        ctx.drawTextWithShadow(client.textRenderer,
                client.textRenderer.trimToWidth(player.getName().getString(), w - 12), x + 6, y + 7, 0xFFFFFFFF);

        float health = player.getHealth();
        float max = Math.max(1f, player.getMaxHealth());
        float ratio = Math.min(1f, Math.max(0f, health / max));
        String hp = String.format("HP %.1f / %.0f", health, max);
        if (player.getAbsorptionAmount() > 0) hp += String.format("  +%.1f", player.getAbsorptionAmount());
        ctx.drawTextWithShadow(client.textRenderer, hp, x + 6, y + 18, 0xFFDDDDDD);
        String armor = "Бр " + player.getArmor();
        ctx.drawTextWithShadow(client.textRenderer, armor,
                x + w - 6 - client.textRenderer.getWidth(armor), y + 18, 0xFFAAC8FF);

        ctx.fill(x + 6, y + 29, x + w - 6, y + 34, 0xFF303038);
        ctx.fill(x + 6, y + 29, x + 6 + (int) ((w - 12) * ratio), y + 34, barColor(ratio));

        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty()) {
            ctx.drawTextWithShadow(client.textRenderer, "Рука пустая", x + 6, y + 44, 0xFF999999);
            return;
        }
        ctx.drawItem(stack, x + 6, y + 40);
        String name = stack.getName().getString();
        if (stack.getCount() > 1) name = stack.getCount() + "x " + name;
        ctx.drawTextWithShadow(client.textRenderer,
                client.textRenderer.trimToWidth(name, w - 32), x + 26, y + 44, 0xFFFFFFFF);
    }

    public static void armor(DrawContext ctx, MinecraftClient client, boolean preview) {
        int x = armorX(ctx) + 2;
        int y = armorY(ctx) + 2;
        ItemStack[] samples = {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};

        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = client.player.getEquippedStack(SLOTS[i]);
            if (stack.isEmpty()) {
                if (!preview) continue;
                stack = samples[i];
            }
            ctx.fill(x - 2, y - 2, x + 76, y + 18, 0x90101018);
            ctx.drawItem(stack, x, y);
            if (stack.isDamageable()) {
                int left = stack.getMaxDamage() - stack.getDamage();
                float ratio = (float) left / stack.getMaxDamage();
                ctx.drawTextWithShadow(client.textRenderer, String.valueOf(left), x + 22, y + 2, barColor(ratio));
                ctx.fill(x + 22, y + 12, x + 72, y + 14, 0xFF303038);
                ctx.fill(x + 22, y + 12, x + 22 + (int) (50 * ratio), y + 14, barColor(ratio));
            }
            y += 22;
        }
    }

    private static int barColor(float ratio) {
        if (ratio > 0.5f) return 0xFF55FF66;
        if (ratio > 0.25f) return 0xFFFFD84A;
        return 0xFFFF4A4A;
    }
}
