package com.example.visualhud;

import net.minecraft.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Кого и сколько тиков назад ударили. */
public final class Fx {
    public static final Map<LivingEntity, Integer> HITS = new HashMap<>();

    private Fx() {}

    /** ARGB заливки для чамсов или 0, если красить не нужно. */
    public static int chams(LivingEntity e) {
        Config c = Config.INSTANCE;
        if (!c.hitBox || Math.floorMod(c.boxStyle, Effects.BOXES.length) != 5) return 0;
        Integer age = HITS.get(e);
        if (age == null || age >= c.boxSeconds * 20) return 0;
        return 0xFF000000 | c.boxColor;
    }
}
