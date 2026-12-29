package com.example.visualhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public class VisualHud implements ClientModInitializer {
    private static final int TARGET_KEEP_TICKS = 60;
    public static KeyBinding menuKey;

    private PlayerEntity target;
    private int targetTicks;
    private final Map<PlayerEntity, Integer> hits = new HashMap<>(); // игрок -> тиков после удара

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualhud.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof PlayerEntity victim && !player.isSpectator()) {
                setTarget(victim);
                hits.put(victim, 0);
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
        while (menuKey.wasPressed()) {
            if (client.currentScreen == null && client.player != null) client.setScreen(new MenuScreen());
        }
        if (client.world == null || client.player == null) {
            target = null;
            hits.clear();
            return;
        }
        if (client.isPaused()) return;

        if (client.targetedEntity instanceof PlayerEntity looked && !looked.isInvisible()) {
            setTarget(looked);
        } else if (targetTicks > 0) {
            targetTicks--;
        }
        if (target != null && (targetTicks <= 0 || !isPresent(client, target))) target = null;

        Config c = Config.INSTANCE;
        hits.entrySet().removeIf(entry -> {
            PlayerEntity player = entry.getKey();
            int age = entry.getValue();
            if (!isPresent(client, player) || (age >= c.auraTicks && age >= c.boxTicks)) return true;
            if (c.aura && age < c.auraTicks) Effects.aura(client, player, age);
            if (c.hitBox && age < c.boxTicks && !player.isInvisible()) Effects.box(client, player);
            entry.setValue(age + 1);
            return false;
        });
    }

    private boolean isPresent(MinecraftClient client, PlayerEntity player) {
        return player.isAlive() && client.world.getEntityById(player.getId()) == player;
    }

    private void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        // в меню худ рисует само меню
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof MenuScreen) return;
        Config c = Config.INSTANCE;
        if (c.watermark) Hud.watermark(ctx, client);
        if (c.armorHud) Hud.armor(ctx, client, false);
        if (c.targetHud) Hud.target(ctx, client, target, false);
    }
}
