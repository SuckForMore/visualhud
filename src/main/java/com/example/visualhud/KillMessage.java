package com.example.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

/** Своя фраза после убийства: считаются те, кого ты бил в ближнем бою в последние секунды. */
public final class KillMessage {
    public static final String[] WHERE = {"В чат сервера", "Только мне"};
    private static final int REMEMBER_TICKS = 100;

    private record Hit(LivingEntity victim, int left) {}

    private static final Map<Integer, Hit> HITS = new HashMap<>();
    private static long lastSent;
    public static String last = "";

    private KillMessage() {}

    public static void hit(LivingEntity victim) {
        if (!victim.isDead()) HITS.put(victim.getId(), new Hit(victim, REMEMBER_TICKS));
    }

    public static void clear() {
        HITS.clear();
    }

    public static void tick(MinecraftClient client) {
        if (HITS.isEmpty()) return;
        var iterator = HITS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Hit hit = entry.getValue();
            if (hit.victim.isDead()) {
                iterator.remove();
                send(client, hit.victim.getName().getString());
            } else if (hit.left <= 0 || hit.victim.isRemoved()) {
                iterator.remove();
            } else {
                entry.setValue(new Hit(hit.victim, hit.left - 1));
            }
        }
    }

    private static void send(MinecraftClient client, String name) {
        Config c = Config.INSTANCE;
        long now = System.currentTimeMillis();
        if (!c.killMessage || now - lastSent < 2000) return;
        String text = c.killText.replace("{name}", name).strip();
        while (text.startsWith("/")) text = text.substring(1);
        if (text.isEmpty()) return;
        if (text.length() > 200) text = text.substring(0, 200);
        lastSent = now;
        last = text;
        if (c.killWhere == 1) client.player.sendMessage(Text.literal(text), false);
        else client.player.networkHandler.sendChatMessage(text);
    }
}
