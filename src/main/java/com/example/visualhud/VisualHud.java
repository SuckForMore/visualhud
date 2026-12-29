package com.example.visualhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class VisualHud implements ClientModInitializer {
    // ===== Настройки =====
    private static final int TARGET_KEEP_TICKS = 60;   // сколько держится таргет худ (60 = 3 сек)
    private static final int AURA_TICKS = 30;          // длительность ауры (30 = 1.5 сек)
    private static final int PARTICLE_LIFE = 3;        // длина "хвоста" ауры в тиках
    private static final int COLOR_A = 0xB04CFF;       // фиолетовый
    private static final int COLOR_B = 0x35E0FF;       // голубой

    private PlayerEntity target;
    private int targetTicks;
    private final Map<PlayerEntity, Integer> auras = new HashMap<>(); // игрок -> возраст ауры

    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof PlayerEntity victim && !player.isSpectator()) {
                setTarget(victim);
                auras.put(victim, 0);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        HudElementRegistry.addLast(Identifier.of("visualhud", "hud"), this::render);
    }

    private void setTarget(PlayerEntity player) {
        target = player;
        targetTicks = TARGET_KEEP_TICKS;
    }

    private void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            target = null;
            auras.clear();
            return;
        }
        if (client.isPaused()) return;

        if (client.targetedEntity instanceof PlayerEntity looked && !looked.isInvisible()) {
            setTarget(looked);
        } else if (targetTicks > 0) {
            targetTicks--;
        }
        if (target != null && (targetTicks <= 0 || !isPresent(client, target))) {
            target = null;
        }

        Iterator<Map.Entry<PlayerEntity, Integer>> it = auras.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<PlayerEntity, Integer> entry = it.next();
            int age = entry.getValue();
            // последние частицы доживают ещё PARTICLE_LIFE тиков
            if (age >= AURA_TICKS - PARTICLE_LIFE || !isPresent(client, entry.getKey())) {
                it.remove();
                continue;
            }
            spawnAura(client, entry.getKey(), age);
            entry.setValue(age + 1);
        }
    }

    private boolean isPresent(MinecraftClient client, PlayerEntity player) {
        return player.isAlive() && client.world.getEntityById(player.getId()) == player;
    }

    /** Две спирали вокруг игрока и кольцо под ногами. */
    private void spawnAura(MinecraftClient client, PlayerEntity player, int age) {
        double height = player.getHeight();
        for (int strand = 0; strand < 2; strand++) {
            int color = strand == 0 ? COLOR_A : COLOR_B;
            for (int i = 0; i < 4; i++) {
                double t = age + i / 4.0;
                double angle = t * 0.55 + strand * Math.PI;
                double y = (t % 14) / 14.0 * height;
                dust(client, color, 0.8f,
                        player.getX() + Math.cos(angle) * 0.7,
                        player.getY() + y,
                        player.getZ() + Math.sin(angle) * 0.7);
            }
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8 + age * 0.15;
            dust(client, i % 2 == 0 ? COLOR_A : COLOR_B, 0.5f,
                    player.getX() + Math.cos(angle) * 0.9,
                    player.getY() + 0.05,
                    player.getZ() + Math.sin(angle) * 0.9);
        }
    }

    private void dust(MinecraftClient client, int color, float size, double x, double y, double z) {
        Particle particle = client.particleManager.addParticle(
                new DustParticleEffect(color, size), x, y, z, 0, 0, 0);
        if (particle != null) particle.setMaxAge(PARTICLE_LIFE);
    }

    // ===== Отрисовка HUD =====
    private void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        drawArmor(ctx, client);
        if (target != null) drawTarget(ctx, client, target);
    }

    private void drawTarget(DrawContext ctx, MinecraftClient client, PlayerEntity player) {
        int w = 150, h = 62;
        int x = ctx.getScaledWindowWidth() / 2 + 20;
        int y = ctx.getScaledWindowHeight() / 2 + 14;

        ctx.fill(x, y, x + w, y + h, 0xB0101018);
        ctx.fill(x, y, x + w, y + 2, 0xFF000000 | COLOR_A);

        ctx.drawTextWithShadow(client.textRenderer,
                client.textRenderer.trimToWidth(player.getName().getString(), w - 12),
                x + 6, y + 7, 0xFFFFFFFF);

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
        ctx.fill(x + 6, y + 29, x + 6 + (int) ((w - 12) * ratio), y + 34, durabilityColor(ratio));

        drawHand(ctx, client, player.getMainHandStack(), x + 6, y + 40, w - 12);
    }

    private void drawHand(DrawContext ctx, MinecraftClient client, ItemStack stack, int x, int y, int width) {
        if (stack.isEmpty()) {
            ctx.drawTextWithShadow(client.textRenderer, "Рука пустая", x, y + 4, 0xFF999999);
            return;
        }
        ctx.drawItem(stack, x, y);
        String name = stack.getName().getString();
        if (stack.getCount() > 1) name = stack.getCount() + "x " + name;
        ctx.drawTextWithShadow(client.textRenderer,
                client.textRenderer.trimToWidth(name, width - 20), x + 20, y + 4, 0xFFFFFFFF);
    }

    /** Прочность своей брони слева по центру экрана. */
    private void drawArmor(DrawContext ctx, MinecraftClient client) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int x = 6;
        int y = ctx.getScaledWindowHeight() / 2 - 40;

        for (EquipmentSlot slot : slots) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;

            ctx.fill(x - 2, y - 2, x + 76, y + 18, 0x90101018);
            ctx.drawItem(stack, x, y);

            if (stack.isDamageable()) {
                int left = stack.getMaxDamage() - stack.getDamage();
                float ratio = (float) left / stack.getMaxDamage();
                ctx.drawTextWithShadow(client.textRenderer, String.valueOf(left), x + 22, y + 2,
                        durabilityColor(ratio));
                ctx.fill(x + 22, y + 12, x + 72, y + 14, 0xFF303038);
                ctx.fill(x + 22, y + 12, x + 22 + (int) (50 * ratio), y + 14, durabilityColor(ratio));
            }
            y += 22;
        }
    }

    private static int durabilityColor(float ratio) {
        if (ratio > 0.5f) return 0xFF55FF66;
        if (ratio > 0.25f) return 0xFFFFD84A;
        return 0xFFFF4A4A;
    }
}
