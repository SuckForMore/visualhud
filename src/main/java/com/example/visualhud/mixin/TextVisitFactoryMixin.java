package com.example.visualhud.mixin;

import com.example.visualhud.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Стример-мод: подменяет твой ник во всём тексте на экране. */
@Mixin(TextVisitFactory.class)
public class TextVisitFactoryMixin {
    @ModifyVariable(method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String visualhud$hideName(String text) {
        Config c = Config.INSTANCE;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!c.streamer || client == null || client.getSession() == null) return text;
        String name = client.getSession().getUsername();
        return name.isEmpty() ? text : text.replace(name, c.fakeName);
    }
}
