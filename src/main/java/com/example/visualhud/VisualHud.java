package com.example.visualhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.world.ClientWorld;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class VisualHud implements ClientModInitializer {
    private static final int TARGET_KEEP_TICKS = 60;
    public static KeyBinding menuKey, zoomKey, inspectKey;
    private static KeyBinding playKey, nextKey, previousKey, louderKey, quieterKey;

    private int combo, comboTicks, comboTarget;

    private LivingEntity target;
    private int targetTicks;
    private boolean middleWasDown;

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualhud.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualhud.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyBinding.Category.MISC));

        inspectKey = key("inspect", GLFW.GLFW_KEY_V);
        playKey = key("play", GLFW.GLFW_KEY_UNKNOWN);
        nextKey = key("next", GLFW.GLFW_KEY_UNKNOWN);
        previousKey = key("previous", GLFW.GLFW_KEY_UNKNOWN);
        louderKey = key("louder", GLFW.GLFW_KEY_UNKNOWN);
        quieterKey = key("quieter", GLFW.GLFW_KEY_UNKNOWN);
        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> ChunkAnim.forget(chunk.getPos().x, chunk.getPos().z));
        Social.start();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Social.stop());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (Config.INSTANCE.musicPause && screen instanceof GameMenuScreen pause && pause.shouldShowMenu()) {
                var buttons = Screens.getButtons(screen);
                int y = height - PlayerWidget.H - 4;
                // если плеер налезает на кнопки паузы, приподнимаем их
                int over = buttons.stream().mapToInt(b -> b.getY() + b.getHeight()).max().orElse(0) + 3 - y;
                if (over > 0) buttons.forEach(b -> b.setY(b.getY() - over));
                buttons.add(new PlayerWidget((width - PlayerWidget.W) / 2, y));
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity victim && wanted(victim) && !player.isSpectator()) {
                setTarget(victim);
                combo = comboTarget == victim.getId() ? combo + 1 : 1;
                comboTarget = victim.getId();
                comboTicks = 60;
                Fx.HITS.put(victim, 0);
                if (victim instanceof PlayerEntity) KillMessage.hit(victim);
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer<?> playerRenderer) helper.register(new ModelFeature(playerRenderer));
        });
        HudElementRegistry.addLast(Identifier.of("visualhud", "hud"), this::render);
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualhud." + name, InputUtil.Type.KEYSYM, code, KeyBinding.Category.MISC));
    }

    private static boolean wanted(LivingEntity e) {
        return e instanceof PlayerEntity || Config.INSTANCE.affectMobs;
    }

    private void setTarget(LivingEntity e) {
        target = e;
        targetTicks = TARGET_KEEP_TICKS;
    }

    private void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            if (client.currentScreen == null && client.player != null) client.setScreen(new MenuScreen());
        }
        if (client.world == null || client.player == null) {
            target = null;
            Fx.HITS.clear();
            Scenery.clear();
            ChunkAnim.clear();
            KillMessage.clear();
            return;
        }
        pearl(client);
        while (zoomKey.wasPressed()) Zoom.press();
        Binds.tick(client);
        sprint(client);
        while (inspectKey.wasPressed()) Knife.inspect();
        while (playKey.wasPressed()) Social.media(Media.PLAY);
        while (nextKey.wasPressed()) Social.media(Media.NEXT);
        while (previousKey.wasPressed()) Social.media(Media.PREVIOUS);
        while (louderKey.wasPressed()) Social.volume(0.1f);
        while (quieterKey.wasPressed()) Social.volume(-0.1f);
        if (client.isPaused()) return;
        Scenery.tick(client);
        KillMessage.tick(client);
        if (Config.INSTANCE.customTime && client.world.getLevelProperties() instanceof ClientWorld.Properties properties) {
            properties.setTimeOfDay(Config.INSTANCE.dayTime());
        }
        // серия сбрасывается, если ударили тебя или прошло 3 секунды
        if (client.player.hurtTime > 0 || (comboTicks > 0 && --comboTicks == 0)) combo = 0;

        if (client.targetedEntity instanceof LivingEntity looked && wanted(looked) && !looked.isInvisible()) {
            setTarget(looked);
        } else if (targetTicks > 0) {
            targetTicks--;
        }
        if (target != null && (targetTicks <= 0 || !isPresent(client, target))) target = null;

        Config c = Config.INSTANCE;
        Fx.HITS.entrySet().removeIf(entry -> {
            LivingEntity e = entry.getKey();
            int age = entry.getValue();
            if (!isPresent(client, e) || (age >= c.auraSeconds * 20 && age >= c.boxSeconds * 20)) return true;
            if (c.aura && age < c.auraSeconds * 20) Effects.vanillaTick(client, e, age);
            entry.setValue(age + 1);
            return false;
        });
    }

    public static void drawWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        Config c = Config.INSTANCE;
        float progress = client.getRenderTickCounter().getTickProgress(false);
        if (client.player != null) Scenery.draw(client, progress);
        Fx.HITS.forEach((e, ticks) -> {
            if (e.isInvisible()) return;
            float age = Math.max(0, ticks - 1 + progress);
            float auraLife = c.auraSeconds * 20, boxLife = c.boxSeconds * 20;
            if (c.aura && age < auraLife) Effects.draw(e, progress, age, auraLife);
            if (c.hitBox && age < boxLife) Effects.box(e, progress, age, boxLife);
        });
    }

    /** Бежим, пока зажата клавиша вперёд. Те же ограничения, что и у обычного бега. */
    private void sprint(MinecraftClient client) {
        var p = client.player;
        if (!Config.INSTANCE.autoSprint || client.currentScreen != null) return;
        if (client.options.forwardKey.isPressed() && !p.isSneaking() && !p.isUsingItem() && !p.horizontalCollision
                && p.getHungerManager().getFoodLevel() > 6 && !p.hasStatusEffect(StatusEffects.BLINDNESS)) {
            p.setSprinting(true);
        }
    }

    /** Бросок эндер-жемчуга по нажатию колёсика: из левой руки или хотбара. */
    private void pearl(MinecraftClient client) {
        boolean down = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        boolean pressed = down && !middleWasDown;
        middleWasDown = down;
        if (pressed && client.currentScreen == null) throwPearl(client);
    }

    public static void throwPearl(MinecraftClient client) {
        if (!Config.INSTANCE.middlePearl || client.player.isSpectator()) return;
        if (client.player.getOffHandStack().isOf(Items.ENDER_PEARL)) {
            client.interactionManager.interactItem(client.player, Hand.OFF_HAND);
            client.player.swingHand(Hand.OFF_HAND);
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (!client.player.getInventory().getStack(slot).isOf(Items.ENDER_PEARL)) continue;
            int previous = client.player.getInventory().getSelectedSlot();
            client.player.getInventory().setSelectedSlot(slot);
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
            client.player.getInventory().setSelectedSlot(previous);
            return;
        }
    }

    private boolean isPresent(MinecraftClient client, LivingEntity e) {
        return e.isAlive() && client.world.getEntityById(e.getId()) == e;
    }

    private void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        // в меню худ рисует само меню
        if (client.player == null || client.options.hudHidden || client.currentScreen instanceof MenuScreen) return;
        Hud.all(ctx, client, target, false);
        Hud.overlay(ctx, client, combo);
    }
}
